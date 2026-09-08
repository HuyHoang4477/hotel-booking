package com.hotel.booking.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateRoomTypeRequest {

    @NotNull(message = "hotelId khong duoc de trong")
    private Long hotelId;

    @NotBlank(message = "Ten loai phong khong duoc de trong")
    @Size(max = 150)
    private String name;

    private String description;

    @NotNull
    @Min(value = 1, message = "standardOccupancy phai >= 1")
    private Integer standardOccupancy;

    @NotNull
    @Min(value = 1, message = "maxOccupancy phai >= 1")
    @Max(value = 20, message = "maxOccupancy toi da 20")
    private Integer maxOccupancy;

    @NotNull(message = "basePricePerNight khong duoc de trong")
    @DecimalMin(value = "0.0", inclusive = true, message = "basePricePerNight phai >= 0")
    private BigDecimal basePricePerNight;

    private String imageUrl;
}