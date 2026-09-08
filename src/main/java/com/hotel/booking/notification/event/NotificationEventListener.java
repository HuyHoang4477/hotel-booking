package com.hotel.booking.notification.event;

import com.hotel.booking.notification.NotificationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * QUAN TRONG: dung @TransactionalEventListener(phase = AFTER_COMMIT) thay vi
 * @EventListener thuong - dam bao chi gui email/Zalo SAU KHI transaction
 * goc (vd BookingService.confirm() hoac PaymentService.handleIpn()) da
 * commit thanh cong xuong DB. Neu dung @EventListener thuong, co the gui
 * email xac nhan cho 1 booking ma sau do transaction lai bi rollback (vi
 * du loi khac xay ra trong cung transaction) - gay sai lech du lieu.
 */
@Component
public class NotificationEventListener {

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        notificationService.sendBookingConfirmed(event.bookingId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSuccess(PaymentSuccessEvent event) {
        notificationService.sendPaymentSuccess(event.paymentId());
    }
}