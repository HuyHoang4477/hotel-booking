package com.hotel.booking.inventory.dto;

import com.hotel.booking.inventory.entity.RoomType;
import java.math.BigDecimal;
import lombok.Getter;

@Getter
public class RoomTypeResponse {
    private final Long id;
    private final Long hotelId;
    private final String hotelName;
    private final String name;
    private final String description;
    private final int standardOccupancy;
    private final int maxOccupancy;
    private final BigDecimal basePricePerNight;
    private final String imageUrl;
    private final boolean active;
    private final boolean hotelActive;

    public RoomTypeResponse(RoomType roomType) {
        this.id = roomType.getId();
        this.hotelId = roomType.getHotel().getId();
        this.hotelName = roomType.getHotel().getName();
        this.name = roomType.getName();
        this.description = roomType.getDescription();
        this.standardOccupancy = roomType.getStandardOccupancy();
        this.maxOccupancy = roomType.getMaxOccupancy();
        this.basePricePerNight = roomType.getBasePricePerNight();
        this.imageUrl = roomType.getImageUrl();
        this.active = roomType.isActive();
        this.hotelActive = !Boolean.FALSE.equals(roomType.getHotel().getActive());
    }
}