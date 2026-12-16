package com.hotel.booking.user.entity;


import com.hotel.booking.common.BaseEntity;
import com.hotel.booking.inventory.entity.Hotel;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "phone", length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /*Chi dung cho STAFF. GUEST/ADMIN de null */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_hotel_id")
    private Hotel assignedHotel;

}
