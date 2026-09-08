package com.hotel.booking.payment.dto;

import com.hotel.booking.payment.entity.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;

@Getter
public class PaymentResponse {
    private final Long id;
    private final Long bookingId;
    private final String bookingCode;
    private final BigDecimal amount;
    private final String method;
    private final String status;
    private final String transactionRef;
    private final Instant paidAt;

    public PaymentResponse(Payment payment) {
        this.id = payment.getId();
        this.bookingId = payment.getBooking().getId();
        this.bookingCode = payment.getBooking().getCode();
        this.amount = payment.getAmount();
        this.method = payment.getMethod().name();
        this.status = payment.getStatus().name();
        this.transactionRef = payment.getTransactionRef();
        this.paidAt = payment.getPaidAt();
    }
}