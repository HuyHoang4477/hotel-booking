package com.hotel.booking.admin.dto;

import com.hotel.booking.user.entity.User;
import java.time.Instant;
import lombok.Getter;

@Getter
public class UserResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String status;
    private final String role;
    private final Long assignedHotelId;
    private final String assignedHotelName;
    private final Instant createdAt;

    public UserResponse(User user) {
        this.id = user.getId();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.phone = user.getPhone();
        this.status = user.getStatus().name();
        this.role = user.getRole().getName().name();
        this.assignedHotelId = user.getAssignedHotel() != null ? user.getAssignedHotel().getId() : null;
        this.assignedHotelName = user.getAssignedHotel() != null ? user.getAssignedHotel().getName() : null;
        this.createdAt = user.getCreateAt();
    }
}
