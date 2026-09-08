package com.hotel.booking.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.booking")
public class BookingProperties {

    /** So phut giu cho (Redis lock + Booking PENDING_PAYMENT) truoc khi tu dong het han */
    private long holdDurationMinutes = 10;

    /** Chu ky (giay) BookingExpirationScheduler quet booking het han */
    private long expirationScanIntervalSeconds = 60;
}