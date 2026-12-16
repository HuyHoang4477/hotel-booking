package com.hotel.booking.admin.controller;

import com.hotel.booking.payment.dto.PaymentResponse;
import com.hotel.booking.payment.repository.PaymentRepository;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Danh sach thanh toan cho Admin doi soat. Chi ADMIN duoc xem (muc 6.1).
 */
@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentRepository paymentRepository;

    public AdminPaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping
    public List<PaymentResponse> list() {
        return paymentRepository.findAllWithBooking().stream().map(PaymentResponse::new).toList();
    }
}
