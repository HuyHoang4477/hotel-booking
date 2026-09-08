package com.hotel.booking.report.controller;

import com.hotel.booking.report.dto.OccupancyReportResponse;
import com.hotel.booking.report.service.ReportGroupBy;
import com.hotel.booking.report.service.ReportService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Bao cao Ty le lap day - chi ADMIN duoc xem (muc 6.1 ma tran vai tro),
 * phuc vu ra quyet dinh chien luoc gia, khong phai du lieu van hanh hang
 * ngay nen khong mo cho STAFF.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/occupancy")
    public OccupancyReportResponse occupancy(
            @RequestParam Long hotelId,
            @RequestParam(defaultValue = "MONTH") ReportGroupBy groupBy,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.occupancyReport(hotelId, groupBy, from, to);
    }
}