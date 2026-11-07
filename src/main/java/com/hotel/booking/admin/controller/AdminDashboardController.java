package com.hotel.booking.admin.controller;

import com.hotel.booking.admin.dto.DashboardSummaryResponse;
import com.hotel.booking.admin.dto.DashboardTimelineResponse;
import com.hotel.booking.admin.service.AdminDashboardService;
import com.hotel.booking.security.CustomUserPrincipal;
import com.hotel.booking.user.entity.RoleName;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Chi STAFF/ADMIN duoc truy cap (muc 6.1 ma tran vai tro). STAFF bi gioi
 * han pham vi theo assignedHotel - khong dua vao @PreAuthorize don thuan
 * (chi kiem tra Role) ma phai kiem tra them o tang controller/service vi
 * day la phan quyen theo DU LIEU (ownership/scope), dung nguyen tac da neu
 * trong muc 6.1 "Nguyen tac trien khai phan quyen".
 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    @GetMapping("/timeline")
    public DashboardTimelineResponse timeline(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        boolean isAdmin = principal.getUser().getRole().getName() == RoleName.ROLE_ADMIN;
        if (!isAdmin) {
            var assignedHotel = principal.getUser().getAssignedHotel();
            if (assignedHotel == null || !assignedHotel.getId().equals(hotelId)) {
                throw new AccessDeniedException("STAFF chi duoc xem dashboard cua hotel duoc gan");
            }
        }

        return adminDashboardService.getTimeline(hotelId, from, to);
    }

    /** Thong ke tong hop cho Dashboard Overview - chi ADMIN */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/summary")
    public DashboardSummaryResponse summary() {
        return adminDashboardService.getSummary();
    }
}