package com.hotel.booking.admin.controller;

import com.hotel.booking.admin.dto.UserResponse;
import com.hotel.booking.booking.dto.BookingResponse;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.user.entity.RoleName;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Danh sach booking cho Admin/Staff. ADMIN xem tat ca, STAFF chi xem booking
 * cua hotel duoc gan.
 */
@RestController
@RequestMapping("/api/admin/bookings")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class AdminBookingController {

    private final BookingRepository bookingRepository;

    public AdminBookingController(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public List<BookingResponse> list(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) String status) {

        boolean isAdmin = principal.getUser().getRole().getName() == RoleName.ROLE_ADMIN;

        Long scopeHotelId = hotelId;
        if (!isAdmin) {
            var assignedHotel = principal.getUser().getAssignedHotel();
            if (assignedHotel == null) throw new AccessDeniedException("STAFF chua duoc gan hotel");
            scopeHotelId = assignedHotel.getId();
        }
        BookingStatus filter = null;
        if (status != null && !status.isBlank()) {
            try { filter = BookingStatus.valueOf(status); }
            catch (IllegalArgumentException ex) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Trang thai khong hop le");
            }
        }
        final BookingStatus selectedStatus = filter;
        var rows = scopeHotelId == null ? bookingRepository.findAllWithDetails()
                : bookingRepository.findByHotelIdWithDetails(scopeHotelId);
        return rows.stream().filter(b -> selectedStatus == null || b.getStatus() == selectedStatus)
                .map(BookingResponse::new).toList();
    }
}
