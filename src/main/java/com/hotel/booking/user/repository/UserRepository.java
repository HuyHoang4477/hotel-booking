package com.hotel.booking.user.repository;


import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    @Query("SELECT u FROM User u JOIN FETCH u.role LEFT JOIN FETCH u.assignedHotel WHERE u.email = :email")
    Optional<User> findByEmailWithDetails(@Param("email") String email);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM User u JOIN FETCH u.role LEFT JOIN FETCH u.assignedHotel ORDER BY u.createAt DESC")
    List<User> findAllWithDetails();

    @Query("SELECT u FROM User u JOIN FETCH u.role LEFT JOIN FETCH u.assignedHotel WHERE u.role.name = :roleName ORDER BY u.createAt DESC")
    List<User> findByRoleName(RoleName roleName);
}
