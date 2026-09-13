package com.hotel.booking.availability.dto;

import com.hotel.booking.availability.service.AvailabilityService.RoomTypeAvailabilityResult;
import java.math.BigDecimal;
import lombok.Getter;

@Getter
public class AvailabilitySearchResponse {

    private final Long hotelId;
    private final String hotelName;
    private final Long roomTypeId;
    private final String roomTypeName;
    private final int standardOccupancy;
    private final int maxOccupancy;
    private final int availableRooms;
    private final int nights;
    private final BigDecimal pricePerNight;
    private final BigDecimal totalPrice;
    private final String imageUrl;

    public AvailabilitySearchResponse(RoomTypeAvailabilityResult r) {
        this.hotelId = r.hotelId();
        this.hotelName = r.hotelName();
        this.roomTypeId = r.roomTypeId();
        this.roomTypeName = r.roomTypeName();
        this.standardOccupancy = r.standardOccupancy();
        this.maxOccupancy = r.maxOccupancy();
        this.availableRooms = r.minAvailableRooms();
        this.nights = r.nights();
        this.pricePerNight = r.pricePerNight();
        this.totalPrice = r.totalPrice();
        this.imageUrl = r.imageUrl();
    }
}