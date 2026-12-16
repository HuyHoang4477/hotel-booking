package com.hotel.booking.booking.repository;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findLockedById(@Param("id") Long id);

    @Query("SELECT b FROM Booking b JOIN FETCH b.roomType rt JOIN FETCH rt.hotel WHERE b.user.id = :userId ORDER BY b.createAt DESC")
    List<Booking> findByUserIdOrderByCreateAtDesc(@Param("userId") Long userId);

    Optional<Booking> findByCode(String code);

    boolean existsByCode(String code);

    /** Dung cho BookingExpirationScheduler - quet cac hold da qua han 10 phut ma chua thanh toan */
    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, Instant threshold);

    /** Admin: tat ca bookings, sap xep moi nhat truoc */
    @Query("SELECT b FROM Booking b JOIN FETCH b.roomType rt JOIN FETCH rt.hotel JOIN FETCH b.user ORDER BY b.createAt DESC")
    List<Booking> findAllWithDetails();

    /** Admin/Staff: booking theo hotel */
    @Query("SELECT b FROM Booking b JOIN FETCH b.roomType rt JOIN FETCH rt.hotel JOIN FETCH b.user WHERE rt.hotel.id = :hotelId ORDER BY b.createAt DESC")
    List<Booking> findByHotelIdWithDetails(@Param("hotelId") Long hotelId);

    /** Admin: booking theo status */
    @Query("SELECT b FROM Booking b JOIN FETCH b.roomType rt JOIN FETCH rt.hotel JOIN FETCH b.user WHERE b.status = :status ORDER BY b.createAt DESC")
    List<Booking> findByStatusWithDetails(@Param("status") BookingStatus status);

    /** Dashboard: dem booking theo ngay tao */
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.createAt >= :from AND b.createAt < :to")
    long countByCreatedBetween(@Param("from") Instant from, @Param("to") Instant to);

    /** Dashboard: dem booking confirmed hom nay */
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = :status AND b.createAt >= :from AND b.createAt < :to")
    long countByStatusAndCreatedBetween(@Param("status") BookingStatus status,
                                        @Param("from") Instant from, @Param("to") Instant to);

    /** Dashboard: tong doanh thu theo khoang thoi gian (chi booking CONFIRMED tro len) */
    @Query("SELECT COALESCE(SUM(b.totalPrice), 0) FROM Booking b WHERE b.status IN :statuses AND b.createAt >= :from AND b.createAt < :to")
    java.math.BigDecimal sumRevenueByStatusesAndCreatedBetween(@Param("statuses") List<BookingStatus> statuses,
                                                               @Param("from") Instant from, @Param("to") Instant to);
}
