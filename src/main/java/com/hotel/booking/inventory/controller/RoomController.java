package com.hotel.booking.inventory.controller;

import com.hotel.booking.inventory.dto.CreateRoomRequest;
import com.hotel.booking.inventory.dto.RoomResponse;
import com.hotel.booking.inventory.dto.UpdateRoomRequest;
import com.hotel.booking.inventory.dto.UpdateRoomStatusRequest;
import com.hotel.booking.inventory.entity.RoomStatus;
import com.hotel.booking.inventory.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    // Chi ADMIN/STAFF duoc xem/quan ly danh sach phong vat ly (van hanh noi bo)
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF') and @hotelAccess.roomType(principal, #roomTypeId)")
    @GetMapping
    public List<RoomResponse> list(@RequestParam Long roomTypeId) {
        return roomService.findByRoomType(roomTypeId).stream().map(RoomResponse::new).toList();
    }

    // Chi ADMIN duoc them phong vat ly moi (muc 6.1 ma tran vai tro)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody CreateRoomRequest request) {
        var created = roomService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new RoomResponse(created));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody UpdateRoomRequest request) {
        return new RoomResponse(roomService.update(id, request));
    }

    /** STAFF va ADMIN duoc doi trang thai phong (AVAILABLE/CLEANING/MAINTENANCE...) */
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF') and @hotelAccess.room(principal, #id)")
    @PatchMapping("/{id}/status")
    public RoomResponse updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody UpdateRoomStatusRequest request) {
        RoomStatus status;
        try {
            status = RoomStatus.valueOf(request.getStatus().trim());
        } catch (IllegalArgumentException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Trang thai phong khong hop le");
        }
        return new RoomResponse(roomService.updateStatus(id, status));
    }
}
