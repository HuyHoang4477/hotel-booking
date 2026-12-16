package com.hotel.booking.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.service.BookingService;
import com.hotel.booking.common.exception.InvalidBookingStateException;
import com.hotel.booking.notification.event.PaymentSuccessEvent;
import com.hotel.booking.payment.dto.CreatePaymentResponse;
import com.hotel.booking.payment.dto.VnpayIpnResponse;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.entity.PaymentMethod;
import com.hotel.booking.payment.entity.PaymentStatus;
import com.hotel.booking.payment.entity.PaymentTransactionLog;
import com.hotel.booking.payment.repository.PaymentRepository;
import com.hotel.booking.payment.repository.PaymentTransactionLogRepository;
import com.hotel.booking.security.HotelAccess;
import com.hotel.booking.user.entity.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private PaymentTransactionLogRepository transactionLogRepository;
    @Mock private BookingService bookingService;
    @Mock private HotelAccess hotelAccess;
    @Mock private VNPayGatewayService vnPayGatewayService;
    @Mock private ApplicationEventPublisher eventPublisher;

    private PaymentService paymentService;
    private User guest;
    private Booking pendingBooking;

    /** Stub TransactionManager thuc thi transaction trong bo nho de kiem thu ca rollback */
    private static class StubTransactionManager extends AbstractPlatformTransactionManager {
        boolean rolledBack = false;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            // no-op
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            // no-op
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rolledBack = true;
        }
    }

    private StubTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        transactionManager = new StubTransactionManager();
        paymentService = new PaymentService(
                paymentRepository,
                transactionLogRepository,
                bookingService,
                hotelAccess,
                vnPayGatewayService,
                eventPublisher,
                transactionManager);

        guest = User.builder().email("guest@test.local").fullName("Nguyen Van A").build();
        guest.setId(10L);

        pendingBooking = Booking.builder()
                .code("BK-20261204-0001")
                .user(guest)
                .totalPrice(new BigDecimal("1500000"))
                .status(BookingStatus.PENDING_PAYMENT)
                .holdExpiresAt(Instant.now().plusSeconds(600))
                .build();
        pendingBooking.setId(100L);
    }

    @Nested
    @DisplayName("createForBooking() - Tao giao dich thanh toan VNPay")
    class CreatePaymentTests {

        @Test
        @DisplayName("Booking PENDING_PAYMENT con han -> tao payment PENDING, ghi log va tra ve URL")
        void createForBooking_Success() {
            when(bookingService.getById(100L, 10L, false)).thenReturn(pendingBooking);
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
                Payment p = inv.getArgument(0);
                p.setId(500L);
                return p;
            });
            when(vnPayGatewayService.buildPaymentUrl(
                    eq(new BigDecimal("1500000")), anyString(), eq("Thanh toan booking BK-20261204-0001"),
                    eq("127.0.0.1"), eq(pendingBooking.getHoldExpiresAt())))
                    .thenReturn("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_TxnRef=test");

            CreatePaymentResponse res = paymentService.createForBooking(100L, 10L, "127.0.0.1");

            assertThat(res.getPaymentId()).isEqualTo(500L);
            assertThat(res.getTransactionRef()).startsWith("BK-20261204-0001-");
            assertThat(res.getPaymentUrl()).startsWith("https://sandbox.vnpayment.vn/");

            ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepository).save(paymentCaptor.capture());
            assertThat(paymentCaptor.getValue().getStatus()).isEqualTo(PaymentStatus.PENDING);
            assertThat(paymentCaptor.getValue().getMethod()).isEqualTo(PaymentMethod.VNPAY);
            verify(transactionLogRepository).save(any(PaymentTransactionLog.class));
        }

        @Test
        @DisplayName("Booking khong o trang thai PENDING_PAYMENT -> nem InvalidBookingStateException")
        void createForBooking_NotPendingPayment_Throws() {
            pendingBooking.setStatus(BookingStatus.CONFIRMED);
            when(bookingService.getById(100L, 10L, false)).thenReturn(pendingBooking);

            assertThatThrownBy(() -> paymentService.createForBooking(100L, 10L, "127.0.0.1"))
                    .isInstanceOf(InvalidBookingStateException.class);
            verify(paymentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Phien giu cho da het han -> nem InvalidBookingStateException")
        void createForBooking_ExpiredHold_Throws() {
            pendingBooking.setHoldExpiresAt(Instant.now().minusSeconds(10));
            when(bookingService.getById(100L, 10L, false)).thenReturn(pendingBooking);

            assertThatThrownBy(() -> paymentService.createForBooking(100L, 10L, "127.0.0.1"))
                    .isInstanceOf(InvalidBookingStateException.class);
            verify(paymentRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("handleIpn() - Xu ly VNPay IPN (Server-to-Server)")
    class HandleIpnTests {

        private Payment pendingPayment() {
            Payment p = Payment.builder()
                    .booking(pendingBooking)
                    .amount(new BigDecimal("1500000"))
                    .method(PaymentMethod.VNPAY)
                    .status(PaymentStatus.PENDING)
                    .transactionRef("BK-20261204-0001-1733300000000")
                    .build();
            p.setId(500L);
            return p;
        }

        @Test
        @DisplayName("Sai chu ky HMAC -> tra ve RspCode 97 va khong xac nhan booking")
        void handleIpn_InvalidSignature_Returns97() {
            Map<String, String> params = Map.of("vnp_TxnRef", "BK-1", "vnp_SecureHash", "bad");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(false);

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("97");
            verify(paymentRepository, never()).findByTransactionRef(anyString());
            verify(bookingService, never()).confirm(any(), any());
        }

        @Test
        @DisplayName("Khong tim thay giao dich -> tra ve RspCode 01")
        void handleIpn_OrderNotFound_Returns01() {
            Map<String, String> params = Map.of("vnp_TxnRef", "UNKNOWN-REF");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef("UNKNOWN-REF")).thenReturn(Optional.empty());

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("01");
            verify(bookingService, never()).confirm(any(), any());
        }

        @Test
        @DisplayName("Idempotency: giao dich da xu ly truoc do -> tra ve RspCode 02, khong confirm lan 2")
        void handleIpn_AlreadyConfirmed_Returns02() {
            Payment alreadyPaid = pendingPayment();
            alreadyPaid.setStatus(PaymentStatus.SUCCESS);

            Map<String, String> params = Map.of(
                    "vnp_TxnRef", alreadyPaid.getTransactionRef(),
                    "vnp_Amount", "150000000",
                    "vnp_ResponseCode", "00");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(alreadyPaid.getTransactionRef()))
                    .thenReturn(Optional.of(alreadyPaid));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("02");
            verify(bookingService, never()).confirm(any(), any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("Sai so tien (amount mismatch) -> tra ve RspCode 04 va khong confirm")
        void handleIpn_AmountMismatch_Returns04() {
            Payment payment = pendingPayment();
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", payment.getTransactionRef(),
                    "vnp_Amount", "100000", // khong khop 150000000
                    "vnp_ResponseCode", "00");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(payment.getTransactionRef()))
                    .thenReturn(Optional.of(payment));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("04");
            verify(bookingService, never()).confirm(any(), any());
        }

        @Test
        @DisplayName("IPN hop le voi vnp_ResponseCode=00 -> SUCCESS, confirm booking, phat event, tra RspCode 00")
        void handleIpn_ValidSuccess_ConfirmsBookingAndPublishesEvent() {
            Payment payment = pendingPayment();
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", payment.getTransactionRef(),
                    "vnp_Amount", "150000000",
                    "vnp_ResponseCode", "00",
                    "vnp_TransactionNo", "14567890");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(payment.getTransactionRef()))
                    .thenReturn(Optional.of(payment));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("00");
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
            assertThat(payment.getVnpTransactionNo()).isEqualTo("14567890");
            assertThat(payment.getPaidAt()).isNotNull();

            verify(paymentRepository).save(payment);
            verify(transactionLogRepository).save(any(PaymentTransactionLog.class));
            verify(bookingService).confirm(100L, 10L);
            verify(eventPublisher).publishEvent(new PaymentSuccessEvent(500L));
        }

        @Test
        @DisplayName("IPN hop le voi vnp_ResponseCode!=00 (khach huy) -> FAILED, khong confirm, van tra RspCode 00")
        void handleIpn_GatewayFailureCode_MarksPaymentFailedAndReturns00() {
            Payment payment = pendingPayment();
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", payment.getTransactionRef(),
                    "vnp_Amount", "150000000",
                    "vnp_ResponseCode", "24");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(payment.getTransactionRef()))
                    .thenReturn(Optional.of(payment));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("00");
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
            verify(paymentRepository).save(payment);
            verify(bookingService, never()).confirm(any(), any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("Loi bat ngo trong luc xu ly -> rollback transaction va tra ve RspCode 99")
        void handleIpn_UnexpectedException_RollsBackAndReturns99() {
            Payment payment = pendingPayment();
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", payment.getTransactionRef(),
                    "vnp_Amount", "not-a-number",
                    "vnp_ResponseCode", "00");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(payment.getTransactionRef()))
                    .thenReturn(Optional.of(payment));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("99");
            assertThat(transactionManager.rolledBack).isTrue();
            verify(bookingService, never()).confirm(any(), any());
        }

        @Test
        @DisplayName("BUG-002: IPN 00 den muon sau khi booking het han -> giu Payment SUCCESS, ghi log PAID_AFTER_EXPIRE, khong rollback")
        void handleIpn_PaidAfterExpire_PreservesPaymentRecord() {
            Payment payment = pendingPayment();
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", payment.getTransactionRef(),
                    "vnp_Amount", "150000000",
                    "vnp_ResponseCode", "00",
                    "vnp_TransactionNo", "99887766");
            when(vnPayGatewayService.verifySignature(params)).thenReturn(true);
            when(paymentRepository.findByTransactionRef(payment.getTransactionRef()))
                    .thenReturn(Optional.of(payment));
            when(bookingService.confirm(100L, 10L))
                    .thenThrow(new InvalidBookingStateException("Phien giu cho da het han"));

            VnpayIpnResponse res = paymentService.handleIpn(params);

            assertThat(res.getRspCode()).isEqualTo("00");
            assertThat(transactionManager.rolledBack).isFalse();
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
            verify(paymentRepository).save(payment);
            verify(eventPublisher, never()).publishEvent(any());
        }
    }
}
