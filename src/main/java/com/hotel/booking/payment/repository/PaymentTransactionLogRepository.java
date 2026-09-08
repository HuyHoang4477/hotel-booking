package com.hotel.booking.payment.repository;

import com.hotel.booking.payment.entity.PaymentTransactionLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionLogRepository extends JpaRepository<PaymentTransactionLog, Long> {
}