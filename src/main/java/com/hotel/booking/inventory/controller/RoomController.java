package com.hotel.booking.inventory.controller;

import com.hotel.booking.inventory.dto.CreateRoomRequest;
import com.hotel.booking.inventory.dto.RoomResponse;
import com.hotel.booking.inventory.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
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
}