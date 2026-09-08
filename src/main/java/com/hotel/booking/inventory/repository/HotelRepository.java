package com.hotel.booking.inventory.repository;

import com.hotel.booking.inventory.entity.Hotel;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    @Query("SELECT DISTINCT h FROM Hotel h LEFT JOIN FETCH h.images ORDER BY h.id ASC")
    List<Hotel> findAllWithImages();

    @Query("SELECT h FROM Hotel h LEFT JOIN FETCH h.images WHERE h.id = :id")
    Optional<Hotel> findByIdWithImages(@Param("id") Long id);
}

