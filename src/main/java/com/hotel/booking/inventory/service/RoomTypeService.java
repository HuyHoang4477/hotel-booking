package com.hotel.booking.inventory.service;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.dto.CreateRoomTypeRequest;
import com.hotel.booking.inventory.dto.UpdateRoomTypeRequest;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomTypeService {

    private final RoomTypeRepository roomTypeRepository;
    private final HotelService hotelService;
    private final AvailabilityService availabilityService;

    public RoomTypeService(RoomTypeRepository roomTypeRepository, HotelService hotelService,
                           AvailabilityService availabilityService) {
        this.roomTypeRepository = roomTypeRepository;
        this.hotelService = hotelService;
        this.availabilityService = availabilityService;
    }

    @Transactional
    public RoomType create(CreateRoomTypeRequest request) {
        Hotel hotel = hotelService.findById(request.getHotelId());

        RoomType roomType = RoomType.builder()
                .hotel(hotel)
                .name(request.getName().trim())
                .description(request.getDescription())
                .standardOccupancy(request.getStandardOccupancy())
                .maxOccupancy(request.getMaxOccupancy())
                .basePricePerNight(request.getBasePricePerNight())
                .imageUrl(request.getImageUrl())
                .build();
        roomType = roomTypeRepository.save(roomType);

        // Khoi tao san Availability Matrix cho ca horizon (chua co Room nao -> total=available=0,
        // se tu tang khi Admin them Room qua RoomService.create()).
        availabilityService.syncCapacityForRoomType(roomType.getId());

        return roomType;
    }

    @Transactional
    public RoomType update(Long id, UpdateRoomTypeRequest request) {
        RoomType roomType = findById(id);
        roomType.setName(request.getName().trim());
        roomType.setDescription(request.getDescription());
        roomType.setStandardOccupancy(request.getStandardOccupancy());
        roomType.setMaxOccupancy(request.getMaxOccupancy());
        roomType.setBasePricePerNight(request.getBasePricePerNight());
        roomType.setImageUrl(request.getImageUrl());
        if (request.getActive() != null) {
            roomType.setActive(request.getActive());
        }
        return roomTypeRepository.save(roomType);
    }

    /** Khong xoa cung hang phong: dat active=false de hien thi "Het phong" va bao toan du lieu lich su */
    @Transactional
    public void delete(Long id) {
        RoomType roomType = findById(id);
        roomType.setActive(false);
        roomTypeRepository.save(roomType);
    }

    @Transactional
    public RoomType toggleActive(Long id) {
        RoomType roomType = findById(id);
        roomType.setActive(!roomType.isActive());
        return roomTypeRepository.save(roomType);
    }

    @Transactional(readOnly = true)
    public List<RoomType> findByHotel(Long hotelId) {
        return hotelId != null ? roomTypeRepository.findByHotelId(hotelId) : roomTypeRepository.findAllWithHotel();
    }

    @Transactional(readOnly = true)
    public RoomType findById(Long id) {
        return roomTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", id));
    }
}