package com.hotel.booking.inventory.controller;

import com.hotel.booking.inventory.dto.CreateHotelRequest;
import com.hotel.booking.inventory.dto.HotelResponse;
import com.hotel.booking.inventory.dto.UpdateHotelRequest;
import com.hotel.booking.inventory.service.HotelService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hotels")
public class HotelController {

    private final HotelService hotelService;

    public HotelController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    // GET la public (xem SecurityConfig) - PUBLIC/GUEST deu xem duoc danh sach hotel
    @GetMapping
    public List<HotelResponse> list() {
        return hotelService.findAll().stream().map(HotelResponse::new).toList();
    }

    @GetMapping("/{id}")
    public HotelResponse get(@PathVariable Long id) {
        return new HotelResponse(hotelService.findById(id));
    }

    // Chi ADMIN duoc tao Hotel (muc 6.1 ma tran vai tro)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<HotelResponse> create(@Valid @RequestBody CreateHotelRequest request) {
        var created = hotelService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new HotelResponse(created));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public HotelResponse update(@PathVariable Long id, @Valid @RequestBody UpdateHotelRequest request) {
        return new HotelResponse(hotelService.update(id, request));
    }

    /** Khoa khach san (set active=false thay vi xoa) */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        hotelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Khoa / mo khoa khach san */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/toggle-active")
    public HotelResponse toggleActive(@PathVariable Long id) {
        return new HotelResponse(hotelService.toggleActive(id));
    }
}