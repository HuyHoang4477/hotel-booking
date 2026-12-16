package com.hotel.booking.inventory.service;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.dto.CreateRoomRequest;
import com.hotel.booking.inventory.dto.UpdateRoomRequest;
import com.hotel.booking.inventory.entity.Room;
import com.hotel.booking.inventory.entity.RoomStatus;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeService roomTypeService;
    private final AvailabilityService availabilityService;

    public RoomService(RoomRepository roomRepository, RoomTypeService roomTypeService,
                       AvailabilityService availabilityService) {
        this.roomRepository = roomRepository;
        this.roomTypeService = roomTypeService;
        this.availabilityService = availabilityService;
    }

    @Transactional
    public Room create(CreateRoomRequest request) {
        RoomType roomType = roomTypeService.findById(request.getRoomTypeId());

        Room room = Room.builder()
                .roomType(roomType)
                .roomNumber(request.getRoomNumber().trim())
                .floor(request.getFloor())
                .status(RoomStatus.AVAILABLE)
                .build();
        room = roomRepository.save(room);

        // Them 1 phong vat ly -> dong bo lai tong capacity trong Availability Matrix
        // (muc 2.1: them Room moi phai lam moi Availability - xem AvailabilityService.syncCapacityForRoomType)
        availabilityService.syncCapacityForRoomType(roomType.getId());

        return room;
    }

    @Transactional
    public Room update(Long id, UpdateRoomRequest request) {
        Room room = findById(id);
        room.setRoomNumber(request.getRoomNumber().trim());
        room.setFloor(request.getFloor());
        return roomRepository.save(room);
    }

    @Transactional
    public Room updateStatus(Long id, RoomStatus status) {
        Room room = findById(id);
        RoomStatus previousStatus = room.getStatus();
        room.setStatus(status);
        Room saved = roomRepository.save(room);

        if ((previousStatus == RoomStatus.MAINTENANCE) != (status == RoomStatus.MAINTENANCE)) {
            availabilityService.syncCapacityForRoomType(room.getRoomType().getId());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Room> findByRoomType(Long roomTypeId) {
        return roomRepository.findByRoomTypeId(roomTypeId);
    }

    @Transactional(readOnly = true)
    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
    }
}