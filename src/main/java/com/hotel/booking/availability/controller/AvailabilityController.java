package com.hotel.booking.availability.controller;

import com.hotel.booking.availability.dto.AvailabilitySearchResponse;
import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint PUBLIC (permitAll trong SecurityConfig) - khach chua dang nhap
 * van tim kiem duoc phong trong (xem ma tran vai tro muc 6.1 tai lieu
 * thiet ke: PUBLIC duoc phep tim kiem).
 */
@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/search")
    public List<AvailabilitySearchResponse> search(
            @RequestParam(required = false) Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests,
            @RequestParam(defaultValue = "1") int rooms) {

        if (guests < 1) {
            throw new InvalidDateRangeException("So khach phai >= 1");
        }
        if (rooms < 1) {
            throw new InvalidDateRangeException("So phong yeu cau phai >= 1");
        }

        return availabilityService.search(hotelId, checkIn, checkOut, guests, rooms).stream()
                .map(AvailabilitySearchResponse::new)
                .toList();
    }
}