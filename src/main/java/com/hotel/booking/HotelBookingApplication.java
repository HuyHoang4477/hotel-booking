package com.hotel.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point cua he thong dat phong khach san.
 *
 * - @EnableScheduling: can cho BookingExpirationScheduler (quet booking PENDING_PAYMENT qua han 10 phut)
 * - @EnableAsync: can cho EmailService / NotificationService gui bat dong bo, khong block request chinh
 */
@SpringBootApplication
@EnableScheduling
@EnableAsync
public class HotelBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelBookingApplication.class, args);
    }
}
