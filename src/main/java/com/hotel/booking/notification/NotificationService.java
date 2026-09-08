package com.hotel.booking.notification;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.notification.entity.NotificationChannel;
import com.hotel.booking.notification.entity.NotificationLog;
import com.hotel.booking.notification.entity.NotificationStatus;
import com.hotel.booking.notification.entity.NotificationType;
import com.hotel.booking.notification.repository.NotificationLogRepository;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.repository.PaymentRepository;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dieu phoi kenh gui thong bao (Email/Zalo) va ghi lai NotificationLog -
 * muc 13.4 tai lieu thiet ke.
 *
 * Hien tai luon uu tien EMAIL (User chua co truong "kenh uu tien"); phan
 * chon kenh theo tuy chinh nguoi dung va co che fallback (Zalo loi -> thu
 * lai qua Email) duoc de lai comment ro trong sendBookingConfirmed() nhu
 * mot diem mo rong sau nay.
 *
 * Cac method public deu @Async - duoc goi tu NotificationEventListener
 * (sau khi transaction goc da COMMIT), nen KHONG lam cham request cua
 * nguoi dung du SMTP/Zalo co cham den may.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final EmailService emailService;
    private final ZaloNotificationService zaloNotificationService;
    private final com.hotel.booking.config.ZaloProperties zaloProperties;

    public NotificationService(BookingRepository bookingRepository, PaymentRepository paymentRepository,
                               NotificationLogRepository notificationLogRepository, EmailService emailService,
                               ZaloNotificationService zaloNotificationService,
                               com.hotel.booking.config.ZaloProperties zaloProperties) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.emailService = emailService;
        this.zaloNotificationService = zaloNotificationService;
        this.zaloProperties = zaloProperties;
    }

    @Async("mailExecutor")
    @Transactional
    public void sendBookingConfirmed(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            log.warn("NotificationService: khong tim thay booking id={} de gui thong bao", bookingId);
            return;
        }

        var user = booking.getUser();
        String content = "Xac nhan booking " + booking.getCode() + " tai " + booking.getRoomType().getHotel().getName();
        NotificationStatus status;
        try {
            emailService.sendBookingConfirmationEmail(
                    user.getEmail(), user.getFullName(), booking.getCode(),
                    booking.getRoomType().getHotel().getName(), booking.getRoomType().getName(),
                    booking.getCheckIn(), booking.getCheckOut());
            status = NotificationStatus.SENT;
        } catch (Exception ex) {
            log.error("Gui email xac nhan booking that bai, bookingId={}: {}", bookingId, ex.getMessage(), ex);
            status = NotificationStatus.FAILED;
        }
        saveLog(user.getId(), bookingId, NotificationChannel.EMAIL, NotificationType.BOOKING_CONFIRM, content, status);

        // Diem mo rong: neu status == FAILED va user co so dien thoai, co the fallback
        // sang Zalo o day bang zaloNotificationService.sendZns(...) roi ghi them 1 dong log
        // NotificationChannel.ZALO tuong ung - chua bat mac dinh de tranh gui trung 2 kenh.
    }

    @Async("mailExecutor")
    @Transactional
    public void sendPaymentSuccess(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null) {
            log.warn("NotificationService: khong tim thay payment id={} de gui thong bao", paymentId);
            return;
        }

        Booking booking = payment.getBooking();
        var user = booking.getUser();
        String content = "Thanh toan thanh cong " + payment.getAmount() + " VND cho booking " + booking.getCode();
        NotificationStatus status;
        try {
            emailService.sendPaymentSuccessEmail(user.getEmail(), user.getFullName(), booking.getCode(), payment.getAmount());
            status = NotificationStatus.SENT;
        } catch (Exception ex) {
            log.error("Gui email xac nhan thanh toan that bai, paymentId={}: {}", paymentId, ex.getMessage(), ex);
            status = NotificationStatus.FAILED;
        }
        saveLog(user.getId(), booking.getId(), NotificationChannel.EMAIL, NotificationType.PAYMENT_SUCCESS, content, status);

        // Vi du goi Zalo song song voi Email (mac dinh dang tat - xem ZaloProperties.enabled).
        // Khi bat that, day la minh chung cho "dieu phoi da kenh" o muc 13.4 tai lieu thiet ke.
        boolean zaloSuccess = zaloNotificationService.sendZns(
                user.getPhone(), zaloProperties.getPaymentSuccessTemplateId(),
                Map.of("booking_code", booking.getCode(), "amount", payment.getAmount().toString()));
        saveLog(user.getId(), booking.getId(), NotificationChannel.ZALO, NotificationType.PAYMENT_SUCCESS,
                content, zaloSuccess ? NotificationStatus.SENT : NotificationStatus.FAILED);
    }

    private void saveLog(Long userId, Long bookingId, NotificationChannel channel, NotificationType type,
                         String content, NotificationStatus status) {
        notificationLogRepository.save(NotificationLog.builder()
                .userId(userId)
                .bookingId(bookingId)
                .channel(channel)
                .type(type)
                .content(content)
                .status(status)
                .build());
    }
}