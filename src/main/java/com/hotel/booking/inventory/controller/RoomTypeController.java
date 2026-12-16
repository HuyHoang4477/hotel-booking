package com.hotel.booking.inventory.controller;

import com.hotel.booking.inventory.dto.CreateRoomTypeRequest;
import com.hotel.booking.inventory.dto.RoomTypeResponse;
import com.hotel.booking.inventory.dto.UpdateRoomTypeRequest;
import com.hotel.booking.inventory.service.RoomTypeService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/room-types")
public class RoomTypeController {

    private final RoomTypeService roomTypeService;

    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @GetMapping
    public List<RoomTypeResponse> list(@RequestParam(required = false) Long hotelId) {
        return roomTypeService.findByHotel(hotelId).stream().map(RoomTypeResponse::new).toList();
    }

    @GetMapping("/{id}")
    public RoomTypeResponse get(@PathVariable Long id) {
        return new RoomTypeResponse(roomTypeService.findById(id));
    }

    // Chi ADMIN duoc tao RoomType (muc 6.1 ma tran vai tro)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<RoomTypeResponse> create(@Valid @RequestBody CreateRoomTypeRequest request) {
        var created = roomTypeService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new RoomTypeResponse(created));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public RoomTypeResponse update(@PathVariable Long id, @Valid @RequestBody UpdateRoomTypeRequest request) {
        return new RoomTypeResponse(roomTypeService.update(id, request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomTypeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/toggle-active")
    public RoomTypeResponse toggleActive(@PathVariable Long id) {
        return new RoomTypeResponse(roomTypeService.toggleActive(id));
    }
}