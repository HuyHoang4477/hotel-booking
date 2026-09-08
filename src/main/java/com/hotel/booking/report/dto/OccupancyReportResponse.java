package com.hotel.booking.report.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class OccupancyReportResponse {
    private Long hotelId;
    private String hotelName;
    private String groupBy;
    private LocalDate from;
    private LocalDate to;
    private List<OccupancyPeriodDto> periods;
}