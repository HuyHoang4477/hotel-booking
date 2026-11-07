package com.hotel.booking.booking.controller;

import com.hotel.booking.booking.dto.BookingResponse;
import com.hotel.booking.booking.dto.HoldBookingRequest;
import com.hotel.booking.booking.dto.WalkInBookingRequest;
import com.hotel.booking.booking.service.BookingService;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.user.entity.RoleName;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Ma tran vai tro muc 6.1: GUEST giu cho cho chinh minh
    @PreAuthorize("hasRole('GUEST')")
    @PostMapping("/hold")
    public ResponseEntity<BookingResponse> hold(@AuthenticationPrincipal CustomUserPrincipal principal,
                                                @Valid @RequestBody HoldBookingRequest request) {
        var booking = bookingService.hold(principal.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new BookingResponse(booking));
    }

    /**
     * Legacy demo endpoint is disabled. Online confirmation is performed
     * internally by PaymentService after verifying the VNPay IPN.
     */
    @PreAuthorize("denyAll()")
    @PostMapping("/{id}/confirm")
    public BookingResponse confirm(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable Long id) {
        return new BookingResponse(bookingService.confirm(id, principal.getUserId()));
    }

    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN') and @hotelAccess.booking(principal, #id)")
    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable Long id) {
        boolean isStaffOrAdmin = principal.getUser().getRole().getName() == RoleName.ROLE_STAFF
                || principal.getUser().getRole().getName() == RoleName.ROLE_ADMIN;
        return new BookingResponse(bookingService.cancel(id, principal.getUserId(), isStaffOrAdmin));
    }

    /** Staff/Admin check-in khach - chuyen CONFIRMED -> CHECKED_IN */
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') and @hotelAccess.booking(principal, #id)")
    @PostMapping("/{id}/check-in")
    public BookingResponse checkIn(@PathVariable Long id) {
        return new BookingResponse(bookingService.checkIn(id));
    }

    /** Staff/Admin check-out khach - chuyen CHECKED_IN -> CHECKED_OUT */
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') and @hotelAccess.booking(principal, #id)")
    @PostMapping("/{id}/check-out")
    public BookingResponse checkOut(@PathVariable Long id) {
        return new BookingResponse(bookingService.checkOut(id));
    }

    /** Staff tao booking walk-in tai quay */
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN') and @hotelAccess.roomType(principal, #request.roomTypeId)")
    @PostMapping("/walk-in")
    public ResponseEntity<BookingResponse> walkIn(@AuthenticationPrincipal CustomUserPrincipal principal,
                                                  @Valid @RequestBody WalkInBookingRequest request) {
        var booking = bookingService.walkIn(request.toHoldRequest(), principal.getUserId(), request.getGuestUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new BookingResponse(booking));
    }

    @PreAuthorize("hasRole('GUEST')")
    @GetMapping("/me")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return bookingService.myBookings(principal.getUserId()).stream().map(BookingResponse::new).toList();
    }

    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN') and @hotelAccess.booking(principal, #id)")
    @GetMapping("/{id}")
    public BookingResponse getById(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable Long id) {
        boolean isStaffOrAdmin = principal.getUser().getRole().getName() == RoleName.ROLE_STAFF
                || principal.getUser().getRole().getName() == RoleName.ROLE_ADMIN;
        return new BookingResponse(bookingService.getById(id, principal.getUserId(), isStaffOrAdmin));
    }
}
