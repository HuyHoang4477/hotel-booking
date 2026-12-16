package com.hotel.booking.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.hotel.booking.admin.dto.DashboardSummaryResponse;
import com.hotel.booking.admin.dto.DashboardTimelineResponse;
import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.HotelRepository;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import com.hotel.booking.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock private HotelRepository hotelRepository;
    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private RoomAvailabilityRepository availabilityRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private AdminDashboardService dashboardService;

    @Test
    @DisplayName("getTimeline() khi to <= from -> nem InvalidDateRangeException")
    void getTimeline_InvalidDateRange_Throws() {
        LocalDate d = LocalDate.of(2026, 5, 1);
        assertThatThrownBy(() -> dashboardService.getTimeline(1L, d, d))
                .isInstanceOf(InvalidDateRangeException.class);
    }

    @Test
    @DisplayName("getTimeline() khi hotel khong ton tai -> nem ResourceNotFoundException")
    void getTimeline_HotelNotFound_Throws() {
        when(hotelRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dashboardService.getTimeline(
                99L, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 5)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getTimeline() anh xa chinh xac so phong trong va da dat theo tung ngay")
    void getTimeline_MapsAvailabilityCells() {
        Hotel hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("LuxStay Hanoi");

        RoomType deluxe = RoomType.builder().name("Deluxe King").hotel(hotel).build();
        deluxe.setId(10L);

        LocalDate from = LocalDate.of(2026, 5, 1);
        LocalDate to = LocalDate.of(2026, 5, 3);

        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(roomTypeRepository.findByHotelId(1L)).thenReturn(List.of(deluxe));
        when(availabilityRepository.findByRoomTypeIdAndDateBetweenOrderByDate(10L, from, to.minusDays(1)))
                .thenReturn(List.of(
                        RoomAvailability.builder().date(LocalDate.of(2026, 5, 2)).totalCount(8).availableCount(3).build(),
                        RoomAvailability.builder().date(LocalDate.of(2026, 5, 1)).totalCount(8).availableCount(6).build()
                ));

        DashboardTimelineResponse res = dashboardService.getTimeline(1L, from, to);

        assertThat(res.getHotelId()).isEqualTo(1L);
        assertThat(res.getHotelName()).isEqualTo("LuxStay Hanoi");
        assertThat(res.getRoomTypes()).hasSize(1);

        var days = res.getRoomTypes().get(0).getDays();
        assertThat(days).hasSize(2);
        // Phai duoc sort tang dan theo ngay
        assertThat(days.get(0).getDate()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(days.get(0).getBookedRooms()).isEqualTo(2);
        assertThat(days.get(1).getDate()).isEqualTo(LocalDate.of(2026, 5, 2));
        assertThat(days.get(1).getBookedRooms()).isEqualTo(5);
    }

    @Test
    @DisplayName("getSummary() tong hop chinh xac so lieu booking, doanh thu va tai nguyen")
    void getSummary_AggregatesMetrics() {
        when(bookingRepository.countByCreatedBetween(any(Instant.class), any(Instant.class))).thenReturn(12L);
        when(bookingRepository.count()).thenReturn(250L);
        when(bookingRepository.countByStatusAndCreatedBetween(
                eq(BookingStatus.CONFIRMED), any(Instant.class), any(Instant.class))).thenReturn(8L);
        when(bookingRepository.countByStatusAndCreatedBetween(
                eq(BookingStatus.PENDING_PAYMENT), any(Instant.class), any(Instant.class))).thenReturn(4L);
        when(bookingRepository.sumRevenueByStatusesAndCreatedBetween(any(), any(Instant.class), any(Instant.class)))
                .thenReturn(new BigDecimal("18000000"), new BigDecimal("420000000"));
        when(hotelRepository.count()).thenReturn(5L);
        when(roomRepository.count()).thenReturn(120L);
        when(userRepository.count()).thenReturn(350L);

        DashboardSummaryResponse summary = dashboardService.getSummary();

        assertThat(summary.getTotalBookingsToday()).isEqualTo(12L);
        assertThat(summary.getTotalBookingsAll()).isEqualTo(250L);
        assertThat(summary.getConfirmedBookingsToday()).isEqualTo(8L);
        assertThat(summary.getPendingBookingsToday()).isEqualTo(4L);
        assertThat(summary.getRevenueToday()).isEqualByComparingTo("18000000");
        assertThat(summary.getRevenueThisMonth()).isEqualByComparingTo("420000000");
        assertThat(summary.getTotalHotels()).isEqualTo(5L);
        assertThat(summary.getTotalRooms()).isEqualTo(120L);
        assertThat(summary.getTotalUsers()).isEqualTo(350L);
    }
}
