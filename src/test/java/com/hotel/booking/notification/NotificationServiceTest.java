package com.hotel.booking.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.config.ZaloProperties;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.notification.entity.NotificationChannel;
import com.hotel.booking.notification.entity.NotificationLog;
import com.hotel.booking.notification.entity.NotificationStatus;
import com.hotel.booking.notification.entity.NotificationType;
import com.hotel.booking.notification.repository.NotificationLogRepository;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.repository.PaymentRepository;
import com.hotel.booking.user.entity.User;
import jakarta.mail.MessagingException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private NotificationLogRepository notificationLogRepository;
    @Mock private EmailService emailService;
    @Mock private ZaloNotificationService zaloNotificationService;

    private ZaloProperties zaloProperties;
    private NotificationService notificationService;
    private Booking booking;
    private Payment payment;

    @BeforeEach
    void setUp() {
        zaloProperties = new ZaloProperties();
        zaloProperties.setPaymentSuccessTemplateId("tpl-pay-01");

        notificationService = new NotificationService(
                bookingRepository,
                paymentRepository,
                notificationLogRepository,
                emailService,
                zaloNotificationService,
                zaloProperties);

        User user = User.builder()
                .fullName("Le Thi B")
                .email("lethib@gmail.com")
                .phone("0901234567")
                .build();
        user.setId(7L);

        Hotel hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("LuxStay Phu Quoc");

        RoomType roomType = RoomType.builder().name("Ocean Suite").hotel(hotel).build();
        roomType.setId(2L);

        booking = Booking.builder()
                .code("BK-2026-8888")
                .user(user)
                .roomType(roomType)
                .checkIn(LocalDate.of(2026, 7, 1))
                .checkOut(LocalDate.of(2026, 7, 4))
                .totalPrice(new BigDecimal("4500000"))
                .build();
        booking.setId(30L);

        payment = Payment.builder()
                .booking(booking)
                .amount(new BigDecimal("4500000"))
                .build();
        payment.setId(40L);
    }

    @Test
    @DisplayName("sendBookingConfirmed() khi khong tim thay booking -> bo qua an toan")
    void sendBookingConfirmed_NotFound_DoesNothing() {
        when(bookingRepository.findById(999L)).thenReturn(Optional.empty());

        notificationService.sendBookingConfirmed(999L);

        verify(notificationLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("sendBookingConfirmed() gui email thanh cong -> ghi log EMAIL SENT")
    void sendBookingConfirmed_EmailSuccess_LogsSent() throws Exception {
        when(bookingRepository.findById(30L)).thenReturn(Optional.of(booking));

        notificationService.sendBookingConfirmed(30L);

        verify(emailService).sendBookingConfirmationEmail(
                "lethib@gmail.com", "Le Thi B", "BK-2026-8888",
                "LuxStay Phu Quoc", "Ocean Suite",
                LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 4));

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        assertThat(captor.getValue().getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.BOOKING_CONFIRM);
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("sendBookingConfirmed() email loi SMTP -> ghi log FAILED va khong nem exception")
    void sendBookingConfirmed_EmailFails_LogsFailed() throws Exception {
        when(bookingRepository.findById(30L)).thenReturn(Optional.of(booking));
        doThrow(new MessagingException("SMTP timeout")).when(emailService)
                .sendBookingConfirmationEmail(any(), any(), any(), any(), any(), any(), any());

        notificationService.sendBookingConfirmed(30L);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.FAILED);
    }

    @Test
    @DisplayName("sendPaymentSuccess() ghi log cho ca EMAIL va ZALO theo trang thai tuong ung")
    void sendPaymentSuccess_LogsBothEmailAndZalo() throws Exception {
        when(paymentRepository.findById(40L)).thenReturn(Optional.of(payment));
        when(zaloNotificationService.sendZns(eq("0901234567"), eq("tpl-pay-01"), anyMap()))
                .thenReturn(false);

        notificationService.sendPaymentSuccess(40L);

        verify(emailService).sendPaymentSuccessEmail("lethib@gmail.com", "Le Thi B", "BK-2026-8888", new BigDecimal("4500000"));

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, times(2)).save(captor.capture());
        List<NotificationLog> logs = captor.getAllValues();

        assertThat(logs.get(0).getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(logs.get(0).getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(logs.get(1).getChannel()).isEqualTo(NotificationChannel.ZALO);
        assertThat(logs.get(1).getStatus()).isEqualTo(NotificationStatus.FAILED);
    }
}
