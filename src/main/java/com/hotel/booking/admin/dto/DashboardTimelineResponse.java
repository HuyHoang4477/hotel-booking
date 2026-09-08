package com.hotel.booking.admin.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DashboardTimelineResponse {
    private Long hotelId;
    private String hotelName;
    private List<RoomTypeTimelineDto> roomTypes;

    @Getter
    @AllArgsConstructor
    public static class RoomTypeTimelineDto {
        private Long roomTypeId;
        private String roomTypeName;
        private List<DayCellDto> days;
    }

    @Getter
    @AllArgsConstructor
    public static class DayCellDto {
        private LocalDate date;
        private int totalRooms;
        private int availableRooms;
        private int bookedRooms;
    }
}