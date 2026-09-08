package com.hotel.booking.report.service;

import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.repository.HotelRepository;
import com.hotel.booking.report.dto.OccupancyPeriodDto;
import com.hotel.booking.report.dto.OccupancyReportResponse;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bao cao Ty le lap day (Occupancy Rate Analytics) - diem cong theo yeu cau
 * de bai / muc "Yeu cau dau ra" trong file goc, giup quan ly dua ra chien
 * luoc gia phu hop.
 *
 * occupancy_rate(ky) = tong (total_count - available_count) / tong total_count
 * cong don tren toan bo cac ngay va toan bo RoomType thuoc hotel, trong pham
 * vi ky do (thang/quy/nam).
 */
@Service
public class ReportService {

    private final HotelRepository hotelRepository;
    private final RoomAvailabilityRepository availabilityRepository;

    public ReportService(HotelRepository hotelRepository, RoomAvailabilityRepository availabilityRepository) {
        this.hotelRepository = hotelRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Transactional(readOnly = true)
    public OccupancyReportResponse occupancyReport(Long hotelId, ReportGroupBy groupBy, LocalDate from, LocalDate to) {
        if (!to.isAfter(from)) {
            throw new InvalidDateRangeException("'to' phai sau 'from'");
        }
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));

        List<RoomAvailability> rows = availabilityRepository
                .findByRoomType_Hotel_IdAndDateBetweenOrderByDate(hotelId, from, to);

        // Cong don theo tung ky (giu thu tu thoi gian bang LinkedHashMap + sort key truoc khi gop)
        Map<String, long[]> accumulator = new LinkedHashMap<>(); // key -> [totalRoomNights, bookedRoomNights]
        rows.stream()
                .sorted(Comparator.comparing(RoomAvailability::getDate))
                .forEach(ra -> {
                    String key = periodKey(ra.getDate(), groupBy);
                    long[] acc = accumulator.computeIfAbsent(key, k -> new long[2]);
                    acc[0] += ra.getTotalCount();
                    acc[1] += (ra.getTotalCount() - ra.getAvailableCount());
                });

        List<OccupancyPeriodDto> periods = accumulator.entrySet().stream()
                .map(e -> {
                    long total = e.getValue()[0];
                    long booked = e.getValue()[1];
                    double rate = total == 0 ? 0.0 : (booked * 100.0) / total;
                    return new OccupancyPeriodDto(e.getKey(), total, booked, Math.round(rate * 100) / 100.0);
                })
                .toList();

        return new OccupancyReportResponse(hotel.getId(), hotel.getName(), groupBy.name(), from, to, periods);
    }

    private String periodKey(LocalDate date, ReportGroupBy groupBy) {
        return switch (groupBy) {
            case MONTH -> String.format("%04d-%02d", date.getYear(), date.getMonthValue());
            case QUARTER -> String.format("%04d-Q%d", date.getYear(), ((date.getMonthValue() - 1) / 3) + 1);
            case YEAR -> String.valueOf(date.getYear());
        };
    }
}