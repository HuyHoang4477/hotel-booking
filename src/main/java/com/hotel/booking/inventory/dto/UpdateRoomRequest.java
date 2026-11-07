package com.hotel.booking.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateRoomRequest {

    @NotBlank(message = "roomNumber khong duoc de trong")
    private String roomNumber;

    private Integer floor;
}
