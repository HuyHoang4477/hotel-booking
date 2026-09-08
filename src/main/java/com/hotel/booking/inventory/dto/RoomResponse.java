package com.hotel.booking.inventory.dto;

import com.hotel.booking.inventory.entity.Room;
import lombok.Getter;

@Getter
public class RoomResponse {
    private final Long id;
    private final Long roomTypeId;
    private final String roomNumber;
    private final Integer floor;
    private final String status;

    public RoomResponse(Room room) {
        this.id = room.getId();
        this.roomTypeId = room.getRoomType().getId();
        this.roomNumber = room.getRoomNumber();
        this.floor = room.getFloor();
        this.status = room.getStatus().name();
    }
}