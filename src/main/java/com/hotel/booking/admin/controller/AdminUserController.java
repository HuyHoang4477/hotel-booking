package com.hotel.booking.admin.controller;

import com.hotel.booking.admin.dto.CreateStaffRequest;
import com.hotel.booking.admin.dto.UserResponse;
import com.hotel.booking.admin.service.AdminUserService;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.user.entity.RoleName;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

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

    public record AssignHotelRequest(Long hotelId) {}

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) String role) {
        RoleName roleFilter = null;
        if (role != null && !role.isBlank()) {
            try {
                roleFilter = RoleName.valueOf(role.trim());
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vai tro khong hop le");
            }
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
    public UserResponse toggleLock(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable Long id) {
        Long currentAdminId = principal != null ? principal.getUserId() : null;
        return new UserResponse(adminUserService.toggleLock(id, currentAdminId));
    }

    @PatchMapping("/{id}/assign-hotel")
    public UserResponse assignHotel(@PathVariable Long id, @RequestBody AssignHotelRequest body) {
        Long hotelId = body != null ? body.hotelId() : null;
        return new UserResponse(adminUserService.assignHotel(id, hotelId));
    }
}
