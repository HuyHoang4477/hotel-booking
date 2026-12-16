package com.hotel.booking.inventory.repository;

import com.hotel.booking.inventory.entity.Room;
import com.hotel.booking.inventory.entity.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByRoomTypeId(Long roomTypeId);
    long countByRoomTypeId(Long roomTypeId);
    long countByRoomTypeIdAndStatusNot(Long roomTypeId, RoomStatus status);
}
