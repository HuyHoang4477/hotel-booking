package com.hotel.booking.payment.service;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.service.BookingService;
import com.hotel.booking.common.exception.ForbiddenBookingAccessException;
import com.hotel.booking.common.exception.InvalidBookingStateException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.notification.event.PaymentSuccessEvent;
import com.hotel.booking.payment.dto.CreatePaymentResponse;
import com.hotel.booking.payment.dto.VnpayIpnResponse;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.entity.PaymentMethod;
import com.hotel.booking.payment.entity.PaymentStatus;
import com.hotel.booking.payment.entity.PaymentTransactionLog;
import com.hotel.booking.payment.repository.PaymentRepository;
import com.hotel.booking.payment.repository.PaymentTransactionLogRepository;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.security.HotelAccess;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dieu phoi luong thanh toan VNPay - muc 12.2 tai lieu thiet ke.
 *
 * QUAN TRONG: IPN (Server-to-Server) la nguon xac nhan DUY NHAT dang tin cay
 * de chot giao dich, KHONG PHAI Return URL (nguoi dung co the dong trinh
 * duyet, mat mang truoc khi trinh duyet kip redirect ve Return URL).
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionLogRepository transactionLogRepository;
    private final BookingService bookingService;
    private final HotelAccess hotelAccess;
    private final VNPayGatewayService vnPayGatewayService;
    private final ApplicationEventPublisher eventPublisher;
    private final org.springframework.transaction.support.TransactionTemplate transactions;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentTransactionLogRepository transactionLogRepository,
                          BookingService bookingService,
                          HotelAccess hotelAccess,
                          VNPayGatewayService vnPayGatewayService,
                          ApplicationEventPublisher eventPublisher,
                          org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.paymentRepository = paymentRepository;
        this.transactionLogRepository = transactionLogRepository;
        this.bookingService = bookingService;
        this.hotelAccess = hotelAccess;
        this.vnPayGatewayService = vnPayGatewayService;
        this.eventPublisher = eventPublisher;
        this.transactions = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
    }

    @Transactional
    public CreatePaymentResponse createForBooking(Long bookingId, Long userId, String clientIp) {
        // getById voi isStaffOrAdmin=false -> tu dong kiem tra booking phai thuoc ve chinh userId nay
        Booking booking = bookingService.getById(bookingId, userId, false);

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidBookingStateException("Booking khong o trang thai cho thanh toan");
        }
        if (booking.getHoldExpiresAt() != null && booking.getHoldExpiresAt().isBefore(Instant.now())) {
            throw new InvalidBookingStateException("Phien giu cho da het han, vui long dat lai");
        }

        String txnRef = booking.getCode() + "-" + System.currentTimeMillis();

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(booking.getTotalPrice())
                .method(PaymentMethod.VNPAY)
                .status(PaymentStatus.PENDING)
                .transactionRef(txnRef)
                .build();
        payment = paymentRepository.save(payment);

        String orderInfo = "Thanh toan booking " + booking.getCode();
        String paymentUrl = vnPayGatewayService.buildPaymentUrl(
                payment.getAmount(), txnRef, orderInfo, clientIp, booking.getHoldExpiresAt());

        transactionLogRepository.save(PaymentTransactionLog.builder()
                .payment(payment)
                .requestPayload("VNPay payment created: " + txnRef)
                .build());

        return new CreatePaymentResponse(payment.getId(), txnRef, paymentUrl);
    }

    /**
     * Xu ly IPN tu VNPay. LUON tra ve VnpayIpnResponse (khong bao gio de
     * exception thoat ra ngoai) vi VNPay chi hieu dung dinh dang RspCode -
     * neu server tra ve HTTP 500/loi khac dinh dang, VNPay se coi la that
     * bai va tiep tuc goi lai IPN nhieu lan.
     */
    public VnpayIpnResponse handleIpn(Map<String, String> params) {
        try {
            return transactions.execute(tx -> processIpn(params));
        } catch (RuntimeException ex) {
            log.error("VNPay IPN transaction failed", ex);
            return VnpayIpnResponse.of("99", "Unknown error");
        }
    }

    private VnpayIpnResponse processIpn(Map<String, String> params) {
        try {
            if (!vnPayGatewayService.verifySignature(params)) {
                log.warn("VNPay IPN: chu ky khong hop le");
                return VnpayIpnResponse.of("97", "Invalid signature");
            }

            String txnRef = params.get("vnp_TxnRef");
            Payment payment = paymentRepository.findByTransactionRef(txnRef).orElse(null);
            if (payment == null) {
                return VnpayIpnResponse.of("01", "Order not found");
            }

            // Idempotency: VNPay co the goi IPN lai nhieu lan cho cung 1 giao dich.
            // Neu da xu ly roi thi bao "da xac nhan", TUYET DOI khong confirm() lan 2.
            if (payment.getStatus() != PaymentStatus.PENDING) {
                return VnpayIpnResponse.of("02", "Order already confirmed");
            }

            long expectedAmount = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
            long receivedAmount = Long.parseLong(params.get("vnp_Amount"));
            if (expectedAmount != receivedAmount) {
                log.warn("VNPay IPN: sai so tien, expected={}, received={}", expectedAmount, receivedAmount);
                return VnpayIpnResponse.of("04", "Invalid amount");
            }

            transactionLogRepository.save(PaymentTransactionLog.builder()
                    .payment(payment)
                    .ipnPayload("VNPay IPN verified for payment " + payment.getId())
                    .build());

            String responseCode = params.get("vnp_ResponseCode");
            if ("00".equals(responseCode)) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setPaidAt(Instant.now());
                payment.setVnpTransactionNo(params.get("vnp_TransactionNo"));
                paymentRepository.save(payment);

                // Chuyen Booking sang CONFIRMED - KHONG tru them kho vi da tru tai buoc hold().
                // Neu booking da het han/huy trong luc khach thanh toan muon tai VNPay,
                // KHONG duoc rollback ban ghi Payment=SUCCESS (khach da bi tru tien that);
                // ghi nhan log doi soat de Admin xu ly thu cong hoac hoan tien.
                try {
                    bookingService.confirm(payment.getBooking().getId(), payment.getBooking().getUser().getId());
                    eventPublisher.publishEvent(new PaymentSuccessEvent(payment.getId()));
                } catch (InvalidBookingStateException ex) {
                    log.error("CANH BAO DOI SOAT: Payment {} thanh cong tai VNPay nhung Booking {} khong the confirm: {}",
                            payment.getId(), payment.getBooking().getCode(), ex.getMessage());
                    transactionLogRepository.save(PaymentTransactionLog.builder()
                            .payment(payment)
                            .ipnPayload("PAID_AFTER_EXPIRE: " + ex.getMessage())
                            .build());
                }
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
            }

            // VNPay quy dinh: du giao dich thanh cong hay that bai, chi can server
            // XU LY DUOC IPN (khong loi ha tang) thi PHAI tra RspCode=00 de VNPay
            // ngung goi lai. Trang thai that/gia cua don hang da duoc luu o tren.
            return VnpayIpnResponse.of("00", "Confirm Success");

        } catch (Exception ex) {
            log.error("Loi khong mong doi khi xu ly VNPay IPN: {}", ex.getMessage(), ex);
            throw new IllegalStateException("IPN processing failed", ex);
        }
    }

    @Transactional(readOnly = true)
    public Payment getById(Long paymentId, CustomUserPrincipal principal) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (!hotelAccess.canAccessBooking(principal, payment.getBooking())) {
            throw new ForbiddenBookingAccessException();
        }
        return payment;
    }
}
