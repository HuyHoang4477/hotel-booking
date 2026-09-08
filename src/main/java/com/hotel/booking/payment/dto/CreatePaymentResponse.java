package com.hotel.booking.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CreatePaymentResponse {
    private Long paymentId;
    private String transactionRef;
    private String paymentUrl;
}