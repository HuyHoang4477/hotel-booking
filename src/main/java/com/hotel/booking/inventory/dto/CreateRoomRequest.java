package com.hotel.booking.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateRoomRequest {

    @NotNull(message = "roomTypeId khong duoc de trong")
    private Long roomTypeId;

    @NotBlank(message = "roomNumber khong duoc de trong")
    private String roomNumber;

    private Integer floor;
}