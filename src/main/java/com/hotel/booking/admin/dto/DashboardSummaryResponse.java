package com.hotel.booking.admin.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Thong ke tong hop cho Admin Dashboard Overview - so lieu hom nay va tong.
 */
@Getter
@AllArgsConstructor
public class DashboardSummaryResponse {
    private long totalBookingsToday;
    private long totalBookingsAll;
    private long confirmedBookingsToday;
    private long pendingBookingsToday;
    private BigDecimal revenueToday;
    private BigDecimal revenueThisMonth;
    private long totalHotels;
    private long totalRooms;
    private long totalUsers;
}
