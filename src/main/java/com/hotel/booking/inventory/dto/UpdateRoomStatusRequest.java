package com.hotel.booking.inventory.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateRoomStatusRequest {

    @NotNull(message = "status khong duoc de trong")
    private String status;
}
