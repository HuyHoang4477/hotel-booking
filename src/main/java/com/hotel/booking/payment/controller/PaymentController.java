package com.hotel.booking.payment.controller;

import com.hotel.booking.payment.dto.CreatePaymentResponse;
import com.hotel.booking.payment.dto.PaymentResponse;
import com.hotel.booking.payment.dto.VnpayIpnResponse;
import com.hotel.booking.payment.service.PaymentService;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.user.entity.RoleName;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PreAuthorize("hasRole('GUEST')")
    @PostMapping("/bookings/{bookingId}/create")
    public ResponseEntity<CreatePaymentResponse> create(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long bookingId,
            HttpServletRequest httpRequest) {
        String clientIp = extractClientIp(httpRequest);
        var response = paymentService.createForBooking(bookingId, principal.getUserId(), clientIp);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * VNPay redirect TRINH DUYET nguoi dung ve day (GET) sau khi thanh toan.
     * CHI dung de HIEN THI ket qua cho nguoi dung - KHONG dung de chot don
     * hang (xem ghi chu trong PaymentService.handleIpn). Endpoint nay la
     * PUBLIC (SecurityConfig) vi trinh duyet cua khach goi, khong kem JWT.
     */
    @GetMapping("/vnpay/return")
    public Map<String, String> handleReturn(@RequestParam Map<String, String> allParams) {
        String responseCode = allParams.getOrDefault("vnp_ResponseCode", "");
        String displayStatus = "00".equals(responseCode) ? "SUCCESS" : "FAILED";
        return Map.of(
                "status", displayStatus,
                "vnp_TxnRef", allParams.getOrDefault("vnp_TxnRef", ""),
                "message", "Day la trang hien thi tam thoi - trang thai chinh thuc cua booking "
                        + "duoc xac nhan qua IPN o phia server");
    }

    /**
     * VNPay SERVER goi truc tiep den day (GET, Server-to-Server) - day la
     * nguon xac nhan giao dich DUY NHAT duoc tin tuong. PUBLIC vi VNPay
     * khong gui JWT; bao mat bang xac thuc chu ky HMAC ben trong PaymentService.
     */
    @GetMapping("/vnpay/ipn")
    public VnpayIpnResponse handleIpn(@RequestParam Map<String, String> allParams) {
        return paymentService.handleIpn(allParams);
    }

    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN')")
    @GetMapping("/{id}")
    public PaymentResponse getById(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable Long id) {
        boolean isStaffOrAdmin = principal.getUser().getRole().getName() == RoleName.ROLE_STAFF
                || principal.getUser().getRole().getName() == RoleName.ROLE_ADMIN;
        return new PaymentResponse(paymentService.getById(id, principal.getUserId(), isStaffOrAdmin));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}