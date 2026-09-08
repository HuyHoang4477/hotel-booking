package com.hotel.booking.inventory.dto;

import com.hotel.booking.inventory.entity.HotelImage;
import lombok.Getter;

@Getter
public class HotelImageResponse {
    private final Long id;
    private final String imageUrl;
    private final String caption;
    private final boolean primary;
    private final int displayOrder;

    public HotelImageResponse(HotelImage image) {
        this.id = image.getId();
        this.imageUrl = image.getImageUrl();
        this.caption = image.getCaption();
        this.primary = Boolean.TRUE.equals(image.getPrimary());
        this.displayOrder = image.getDisplayOrder() != null ? image.getDisplayOrder() : 0;
    }
}
