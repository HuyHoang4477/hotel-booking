package com.hotel.booking.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.repository.HotelRepository;
import com.hotel.booking.report.dto.OccupancyReportResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private HotelRepository hotelRepository;
    @Mock private RoomAvailabilityRepository availabilityRepository;

    @InjectMocks private ReportService reportService;

    private Hotel hotel;

    @BeforeEach
    void setUp() {
        hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("LuxStay Saigon");
    }

    private RoomAvailability availability(LocalDate date, int total, int available) {
        return RoomAvailability.builder()
                .date(date)
                .totalCount(total)
                .availableCount(available)
                .build();
    }

    @Test
    @DisplayName("Khoang ngay khong hop le (to <= from) -> nem InvalidDateRangeException")
    void occupancyReport_InvalidDateRange_Throws() {
        LocalDate date = LocalDate.of(2026, 6, 1);

        assertThatThrownBy(() -> reportService.occupancyReport(1L, ReportGroupBy.MONTH, date, date))
                .isInstanceOf(InvalidDateRangeException.class);
    }

    @Test
    @DisplayName("Khong tim thay hotel -> nem ResourceNotFoundException")
    void occupancyReport_HotelNotFound_Throws() {
        when(hotelRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.occupancyReport(
                99L, ReportGroupBy.MONTH, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Gop theo MONTH tinh dung tong phong-dem, da dat va ty le lap day")
    void occupancyReport_GroupByMonth_CalculatesCorrectRate() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 28);

        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(availabilityRepository.findByRoomType_Hotel_IdAndDateBetweenOrderByDate(1L, from, to))
                .thenReturn(List.of(
                        availability(LocalDate.of(2026, 1, 10), 10, 4), // 6 booked
                        availability(LocalDate.of(2026, 1, 11), 10, 6), // 4 booked -> Jan: 10/20 = 50%
                        availability(LocalDate.of(2026, 2, 5), 10, 7)   // 3 booked -> Feb: 3/10 = 30%
                ));

        OccupancyReportResponse res = reportService.occupancyReport(1L, ReportGroupBy.MONTH, from, to);

        assertThat(res.getHotelId()).isEqualTo(1L);
        assertThat(res.getHotelName()).isEqualTo("LuxStay Saigon");
        assertThat(res.getGroupBy()).isEqualTo("MONTH");
        assertThat(res.getPeriods()).hasSize(2);
        assertThat(res.getPeriods().get(0).getPeriodLabel()).isEqualTo("2026-01");
        assertThat(res.getPeriods().get(0).getTotalRoomNights()).isEqualTo(20);
        assertThat(res.getPeriods().get(0).getBookedRoomNights()).isEqualTo(10);
        assertThat(res.getPeriods().get(0).getOccupancyRatePercent()).isEqualTo(50.0);

        assertThat(res.getPeriods().get(1).getPeriodLabel()).isEqualTo("2026-02");
        assertThat(res.getPeriods().get(1).getOccupancyRatePercent()).isEqualTo(30.0);
    }

    @Test
    @DisplayName("Gop theo QUARTER va YEAR chinh xac, xu ly truong hop totalCount=0")
    void occupancyReport_GroupByQuarterAndZeroTotal() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);

        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(availabilityRepository.findByRoomType_Hotel_IdAndDateBetweenOrderByDate(1L, from, to))
                .thenReturn(List.of(
                        availability(LocalDate.of(2026, 1, 15), 3, 2), // Q1: 1/3 = 33.33%
                        availability(LocalDate.of(2026, 4, 15), 0, 0)  // Q2: 0/0 = 0.0%
                ));

        OccupancyReportResponse quarterRes = reportService.occupancyReport(1L, ReportGroupBy.QUARTER, from, to);
        assertThat(quarterRes.getPeriods()).hasSize(2);
        assertThat(quarterRes.getPeriods().get(0).getPeriodLabel()).isEqualTo("2026-Q1");
        assertThat(quarterRes.getPeriods().get(0).getOccupancyRatePercent()).isEqualTo(33.33);
        assertThat(quarterRes.getPeriods().get(1).getPeriodLabel()).isEqualTo("2026-Q2");
        assertThat(quarterRes.getPeriods().get(1).getOccupancyRatePercent()).isEqualTo(0.0);

        OccupancyReportResponse yearRes = reportService.occupancyReport(1L, ReportGroupBy.YEAR, from, to);
        assertThat(yearRes.getPeriods()).hasSize(1);
        assertThat(yearRes.getPeriods().get(0).getPeriodLabel()).isEqualTo("2026");
        assertThat(yearRes.getPeriods().get(0).getOccupancyRatePercent()).isEqualTo(33.33);
    }
}
