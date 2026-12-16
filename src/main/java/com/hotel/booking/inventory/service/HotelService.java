package com.hotel.booking.inventory.service;

import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.dto.CreateHotelRequest;
import com.hotel.booking.inventory.dto.UpdateHotelRequest;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.repository.HotelRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HotelService {

    private final HotelRepository hotelRepository;

    public HotelService(HotelRepository hotelRepository) {
        this.hotelRepository = hotelRepository;
    }

    @Transactional
    public Hotel create(CreateHotelRequest request) {
        Hotel hotel = Hotel.builder()
                .name(request.getName().trim())
                .address(request.getAddress().trim())
                .phone(request.getPhone())
                .active(true)
                .build();
        return hotelRepository.save(hotel);
    }

    @Transactional
    public Hotel update(Long id, UpdateHotelRequest request) {
        Hotel hotel = findById(id);
        hotel.setName(request.getName().trim());
        hotel.setAddress(request.getAddress().trim());
        hotel.setPhone(request.getPhone());
        if (request.getActive() != null) {
            hotel.setActive(request.getActive());
        }
        return hotelRepository.save(hotel);
    }

    @Transactional
    public void delete(Long id) {
        Hotel hotel = findById(id);
        hotel.setActive(false);
        hotelRepository.save(hotel);
    }

    /** Khoa / mo khoa khach san (khong xoa khoi he thong) */
    @Transactional
    public Hotel toggleActive(Long id) {
        Hotel hotel = findById(id);
        hotel.setActive(!Boolean.TRUE.equals(hotel.getActive()));
        return hotelRepository.save(hotel);
    }

    @Transactional(readOnly = true)
    public List<Hotel> findAll() {
        return hotelRepository.findAllWithImages();
    }

    @Transactional(readOnly = true)
    public Hotel findById(Long id) {
        return hotelRepository.findByIdWithImages(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", id));
    }
}