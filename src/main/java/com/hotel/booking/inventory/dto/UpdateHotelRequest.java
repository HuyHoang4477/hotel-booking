package com.hotel.booking.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateHotelRequest {

    @NotBlank(message = "Ten khach san khong duoc de trong")
    @Size(max = 200)
    private String name;

    @NotBlank(message = "Dia chi khong duoc de trong")
    @Size(max = 300)
    private String address;

    @Size(max = 20)
    private String phone;

    private Boolean active;
}
