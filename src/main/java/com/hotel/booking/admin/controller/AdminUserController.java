package com.hotel.booking.admin.controller;

import com.hotel.booking.admin.dto.CreateStaffRequest;
import com.hotel.booking.admin.dto.UserResponse;
import com.hotel.booking.admin.service.AdminUserService;
import com.hotel.booking.user.entity.RoleName;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Quan ly user - chi ADMIN duoc truy cap.
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) String role) {
        RoleName roleFilter = null;
        if (role != null && !role.isBlank()) {
            roleFilter = RoleName.valueOf(role);
        }
        return adminUserService.findAll(roleFilter).stream().map(UserResponse::new).toList();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return new UserResponse(adminUserService.findById(id));
    }

    @PostMapping("/staff")
    public ResponseEntity<UserResponse> createStaff(@Valid @RequestBody CreateStaffRequest request) {
        var user = adminUserService.createStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new UserResponse(user));
    }

    @PatchMapping("/{id}/toggle-lock")
    public UserResponse toggleLock(@PathVariable Long id) {
        return new UserResponse(adminUserService.toggleLock(id));
    }

    @PatchMapping("/{id}/assign-hotel")
    public UserResponse assignHotel(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long hotelId = body.get("hotelId");
        return new UserResponse(adminUserService.assignHotel(id, hotelId));
    }
}
