package com.hotel.booking.payment.repository;

import com.hotel.booking.payment.entity.Payment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findByTransactionRef(String transactionRef);

    Optional<Payment> findByBookingId(Long bookingId);

    @Query("SELECT p FROM Payment p JOIN FETCH p.booking ORDER BY p.createAt DESC")
    List<Payment> findAllWithBooking();
}
