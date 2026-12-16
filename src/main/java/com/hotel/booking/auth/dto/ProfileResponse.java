package com.hotel.booking.auth.dto;

import com.hotel.booking.user.entity.User;

public record ProfileResponse(
        Long userId,
        String fullName,
        String email,
        String phone,
        String role,
        String status,
        Long assignedHotelId,
        String assignedHotelName
) {
    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().getName().name(),
                user.getStatus().name(),
                user.getAssignedHotel() != null ? user.getAssignedHotel().getId() : null,
                user.getAssignedHotel() != null ? user.getAssignedHotel().getName() : null
        );
    }
}
