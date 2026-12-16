package com.hotel.booking.availability.repository;

import com.hotel.booking.availability.entity.RoomAvailability;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomAvailabilityRepository extends JpaRepository<RoomAvailability, Long> {

    /** Doc thuong (khong khoa) - dung cho search/hien thi */
    List<RoomAvailability> findByRoomTypeIdAndDateBetweenOrderByDate(
            Long roomTypeId, LocalDate from, LocalDate to);

    /** Batch query chong N+1 cho AvailabilityService.search() */
    List<RoomAvailability> findByRoomTypeIdInAndDateBetweenOrderByDate(
            List<Long> roomTypeIds, LocalDate from, LocalDate to);

    Optional<RoomAvailability> findByRoomTypeIdAndDate(Long roomTypeId, LocalDate date);

    /** Phuc vu Admin Dashboard (Timeline) va Report (Occupancy) - gop du lieu ca hotel */
    List<RoomAvailability> findByRoomType_Hotel_IdAndDateBetweenOrderByDate(
            Long hotelId, LocalDate from, LocalDate to);

    /**
     * SELECT ... FOR UPDATE tren toan bo cac dong trong khoang ngay cua 1 RoomType.
     * Day la co che chinh chong Race Condition khi nhieu request cung
     * confirm booking cho cung 1 RoomType/ngay tai cung 1 thoi diem
     * (xem muc 2.4 tai lieu thiet ke). Phai duoc goi ben trong 1 @Transactional.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ra from RoomAvailability ra "
            + "where ra.roomType.id = :roomTypeId and ra.date >= :from and ra.date < :to "
            + "order by ra.date")
    List<RoomAvailability> lockForUpdate(
            @Param("roomTypeId") Long roomTypeId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);
}