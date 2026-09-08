package com.hotel.booking.report.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class OccupancyPeriodDto {
    private String periodLabel;
    private long totalRoomNights;
    private long bookedRoomNights;
    private double occupancyRatePercent;
}