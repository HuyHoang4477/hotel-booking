package com.hotel.booking.notification.event;

/**
 * Phat ra khi 1 Booking chuyen sang CONFIRMED (sau khi thanh toan thanh
 * cong). Dung record + ApplicationEventPublisher (khong dung Kafka/queue
 * that) - du cho quy mo 1 ung dung monolith nhu he thong nay (muc 13.4).
 */
public record BookingConfirmedEvent(Long bookingId) {
}