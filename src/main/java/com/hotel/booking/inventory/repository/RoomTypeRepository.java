package com.hotel.booking.inventory.repository;

import com.hotel.booking.inventory.entity.RoomType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    @Query("SELECT rt FROM RoomType rt JOIN FETCH rt.hotel WHERE rt.hotel.id = :hotelId")
    List<RoomType> findByHotelId(@Param("hotelId") Long hotelId);

    @Query("SELECT rt FROM RoomType rt JOIN FETCH rt.hotel")
    List<RoomType> findAllWithHotel();
}
