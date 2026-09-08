package com.hotel.booking.booking.repository;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreateAtDesc(Long userId);

    Optional<Booking> findByCode(String code);

    boolean existsByCode(String code);

    /** Dung cho BookingExpirationScheduler - quet cac hold da qua han 10 phut ma chua thanh toan */
    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, Instant threshold);
}
