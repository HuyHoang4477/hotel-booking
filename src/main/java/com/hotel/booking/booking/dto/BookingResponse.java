package com.hotel.booking.booking.dto;

import com.hotel.booking.booking.entity.Booking;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;

@Getter
public class BookingResponse {

    private final Long id;
    private final String code;
    private final Long roomTypeId;
    private final String roomTypeName;
    private final String hotelName;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int guestCount;
    private final int roomCount;
    private final BigDecimal totalPrice;
    private final String status;
    private final Instant holdExpiresAt;

    public BookingResponse(Booking booking) {
        this.id = booking.getId();
        this.code = booking.getCode();
        this.roomTypeId = booking.getRoomType().getId();
        this.roomTypeName = booking.getRoomType().getName();
        this.hotelName = booking.getRoomType().getHotel().getName();
        this.checkIn = booking.getCheckIn();
        this.checkOut = booking.getCheckOut();
        this.guestCount = booking.getGuestCount();
        this.roomCount = booking.getRoomCount() != null ? booking.getRoomCount() : 1;
        this.totalPrice = booking.getTotalPrice();
        this.status = booking.getStatus().name();
        this.holdExpiresAt = booking.getHoldExpiresAt();
    }
}