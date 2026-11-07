package com.hotel.booking.admin.service;

import com.hotel.booking.admin.dto.DashboardSummaryResponse;
import com.hotel.booking.admin.dto.DashboardTimelineResponse;
import com.hotel.booking.admin.dto.DashboardTimelineResponse.DayCellDto;
import com.hotel.booking.admin.dto.DashboardTimelineResponse.RoomTypeTimelineDto;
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
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phan he Quan tri truc quan (muc 2.5 tai lieu thiet ke) - ban rut gon:
 * hien thi timeline theo tung RoomType (chua theo tung Room vat ly cu the,
 * vi he thong hien chua gan Room vat ly vao Booking luc dat - BookingRoomAssignment
 * la diem mo rong danh cho buoc "Check-in/Check-out" sau nay). Du lieu lay
 * truc tiep tu Availability Matrix da co san, phan anh dung so phong con
 * trong/da ban theo thoi gian thuc cho tung ngay.
 */
@Service
public class AdminDashboardService {

    private final HotelRepository hotelRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final RoomAvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    public AdminDashboardService(HotelRepository hotelRepository, RoomTypeRepository roomTypeRepository,
                                 RoomRepository roomRepository, RoomAvailabilityRepository availabilityRepository,
                                 BookingRepository bookingRepository, UserRepository userRepository) {
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.availabilityRepository = availabilityRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public DashboardTimelineResponse getTimeline(Long hotelId, LocalDate from, LocalDate to) {
        if (!to.isAfter(from)) {
            throw new InvalidDateRangeException("'to' phai sau 'from'");
        }

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));

        List<RoomType> roomTypes = roomTypeRepository.findByHotelId(hotelId);

        List<RoomTypeTimelineDto> roomTypeTimelines = roomTypes.stream()
                .map(rt -> buildRoomTypeTimeline(rt, from, to))
                .toList();

        return new DashboardTimelineResponse(hotel.getId(), hotel.getName(), roomTypeTimelines);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate today = LocalDate.now(zone);
        Instant startOfDay = today.atStartOfDay(zone).toInstant();
        Instant startOfTomorrow = today.plusDays(1).atStartOfDay(zone).toInstant();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        Instant startOfMonthInstant = startOfMonth.atStartOfDay(zone).toInstant();

        long totalBookingsToday = bookingRepository.countByCreatedBetween(startOfDay, startOfTomorrow);
        long totalBookingsAll = bookingRepository.count();

        long confirmedToday = bookingRepository.countByStatusAndCreatedBetween(
                BookingStatus.CONFIRMED, startOfDay, startOfTomorrow);
        long pendingToday = bookingRepository.countByStatusAndCreatedBetween(
                BookingStatus.PENDING_PAYMENT, startOfDay, startOfTomorrow);

        List<BookingStatus> revenueStatuses = List.of(
                BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN, BookingStatus.CHECKED_OUT);

        BigDecimal revenueToday = bookingRepository.sumRevenueByStatusesAndCreatedBetween(
                revenueStatuses, startOfDay, startOfTomorrow);
        BigDecimal revenueMonth = bookingRepository.sumRevenueByStatusesAndCreatedBetween(
                revenueStatuses, startOfMonthInstant, startOfTomorrow);

        long totalHotels = hotelRepository.count();
        long totalRooms = roomRepository.count();
        long totalUsers = userRepository.count();

        return new DashboardSummaryResponse(
                totalBookingsToday, totalBookingsAll,
                confirmedToday, pendingToday,
                revenueToday, revenueMonth,
                totalHotels, totalRooms, totalUsers);
    }

    private RoomTypeTimelineDto buildRoomTypeTimeline(RoomType roomType, LocalDate from, LocalDate to) {
        List<RoomAvailability> rows = availabilityRepository
                .findByRoomTypeIdAndDateBetweenOrderByDate(roomType.getId(), from, to.minusDays(1));

        List<DayCellDto> days = rows.stream()
                .sorted(Comparator.comparing(RoomAvailability::getDate))
                .map(ra -> new DayCellDto(
                        ra.getDate(),
                        ra.getTotalCount(),
                        ra.getAvailableCount(),
                        ra.getTotalCount() - ra.getAvailableCount()))
                .toList();

        return new RoomTypeTimelineDto(roomType.getId(), roomType.getName(), days);
    }
}