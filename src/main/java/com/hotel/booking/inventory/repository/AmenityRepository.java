package com.hotel.booking.inventory.repository;

import com.hotel.booking.inventory.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {
}
