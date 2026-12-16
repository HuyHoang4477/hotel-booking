package com.hotel.booking.availability.service;

import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.OutOfStockException;
import com.hotel.booking.config.AvailabilityProperties;
import com.hotel.booking.inventory.entity.RoomStatus;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trung tam cua Phan he Ma tran Phong trong (muc 2.2) va la noi hien thuc
 * hoa lop khoa du lieu chong Race Condition (muc 2.4 - lop Pessimistic Lock
 * o DB).
 */
@Service
public class AvailabilityService {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final RoomAvailabilityRepository availabilityRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final AvailabilityProperties availabilityProperties;

    public AvailabilityService(RoomAvailabilityRepository availabilityRepository,
                               RoomTypeRepository roomTypeRepository,
                               RoomRepository roomRepository,
                               AvailabilityProperties availabilityProperties) {
        this.availabilityRepository = availabilityRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.availabilityProperties = availabilityProperties;
    }

    /**
     * Dong bo lai so luong phong (total_count) cho 1 RoomType trong toan bo
     * "horizon" (vd 365 ngay ke tu hom nay), chi dem cac phong KHONG bao tri
     * (status != MAINTENANCE).
     */
    @Transactional
    public void syncCapacityForRoomType(Long roomTypeId) {
        RoomType roomType = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new IllegalArgumentException("RoomType khong ton tai: " + roomTypeId));

        long currentRoomCount = roomRepository.countByRoomTypeIdAndStatusNot(roomTypeId, RoomStatus.MAINTENANCE);
        LocalDate from = LocalDate.now(BUSINESS_ZONE);
        LocalDate to = from.plusDays(availabilityProperties.getInitHorizonDays());

        List<RoomAvailability> existing =
                availabilityRepository.findByRoomTypeIdAndDateBetweenOrderByDate(roomTypeId, from, to);

        var existingByDate = existing.stream()
                .collect(Collectors.toMap(RoomAvailability::getDate, ra -> ra));

        List<RoomAvailability> toSave = new java.util.ArrayList<>();
        for (LocalDate date = from; date.isBefore(to); date = date.plusDays(1)) {
            RoomAvailability ra = existingByDate.get(date);
            if (ra == null) {
                toSave.add(RoomAvailability.builder()
                        .roomType(roomType)
                        .date(date)
                        .totalCount((int) currentRoomCount)
                        .availableCount((int) currentRoomCount)
                        .build());
            } else {
                int delta = (int) currentRoomCount - ra.getTotalCount();
                if (delta != 0) {
                    int newAvailable = Math.max(0, Math.min((int) currentRoomCount, ra.getAvailableCount() + delta));
                    ra.setTotalCount((int) currentRoomCount);
                    ra.setAvailableCount(newAvailable);
                    toSave.add(ra);
                }
            }
        }
        availabilityRepository.saveAll(toSave);
    }

    /**
     * Tim kiem cac RoomType phu hop suc chua trong khoang [checkIn, checkOut).
     * Su dung batch query tranh N+1. Cac RoomType/Hotel dang bi khoa (active=false)
     * hoac het phong van duoc tra ve voi minAvailableRooms=0 de giao dien hien thi
     * trang thai "Het phong" (khong xoa an khoi danh sach).
     */
    @Transactional(readOnly = true)
    public List<RoomTypeAvailabilityResult> search(Long hotelId, LocalDate checkIn, LocalDate checkOut,
                                                   int guests, int roomsRequested) {
        validateDateRange(checkIn, checkOut);

        List<RoomType> candidates = (hotelId != null
                ? roomTypeRepository.findByHotelId(hotelId)
                : roomTypeRepository.findAllWithHotel())
                .stream()
                .filter(rt -> rt.getMaxOccupancy() * roomsRequested >= guests)
                .toList();

        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Long> roomTypeIds = candidates.stream().map(RoomType::getId).toList();
        Map<Long, List<RoomAvailability>> availabilityByRoomType = availabilityRepository
                .findByRoomTypeIdInAndDateBetweenOrderByDate(roomTypeIds, checkIn, checkOut.minusDays(1))
                .stream()
                .collect(Collectors.groupingBy(ra -> ra.getRoomType().getId()));

        return candidates.stream()
                .map(rt -> evaluate(rt, checkIn, checkOut, roomsRequested,
                        availabilityByRoomType.getOrDefault(rt.getId(), Collections.emptyList())))
                .toList();
    }

    private RoomTypeAvailabilityResult evaluate(RoomType roomType, LocalDate checkIn, LocalDate checkOut,
                                                int roomsRequested, List<RoomAvailability> rows) {
        long expectedDays = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);

        boolean sellable = roomType.isActive()
                && roomType.getHotel() != null
                && !Boolean.FALSE.equals(roomType.getHotel().getActive());

        int minAvailable;
        if (!sellable || rows.size() != expectedDays) {
            minAvailable = 0;
        } else {
            minAvailable = rows.stream().mapToInt(RoomAvailability::getAvailableCount).min().orElse(0);
        }

        BigDecimal pricePerNight = roomType.getBasePricePerNight() != null
                ? roomType.getBasePricePerNight()
                : BigDecimal.ZERO;
        BigDecimal totalPrice = pricePerNight
                .multiply(BigDecimal.valueOf(expectedDays))
                .multiply(BigDecimal.valueOf(roomsRequested));

        return new RoomTypeAvailabilityResult(
                roomType.getHotel().getId(),
                roomType.getHotel().getName(),
                roomType.getId(),
                roomType.getName(),
                roomType.getStandardOccupancy(),
                roomType.getMaxOccupancy(),
                minAvailable,
                (int) expectedDays,
                pricePerNight,
                totalPrice,
                roomType.getImageUrl());
    }

    /**
     * Tru kho THAT SU bang Pessimistic Lock (SELECT ... FOR UPDATE).
     */
    @Transactional
    public void reserve(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, int quantity) {
        validateDateRange(checkIn, checkOut);

        List<RoomAvailability> rows = availabilityRepository.lockForUpdate(roomTypeId, checkIn, checkOut);
        long expectedDays = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        if (rows.size() != expectedDays) {
            throw new OutOfStockException(roomTypeId, checkIn);
        }

        for (RoomAvailability ra : rows) {
            if (ra.getAvailableCount() < quantity) {
                throw new OutOfStockException(roomTypeId, ra.getDate());
            }
        }
        for (RoomAvailability ra : rows) {
            ra.setAvailableCount(ra.getAvailableCount() - quantity);
        }
        availabilityRepository.saveAll(rows);
    }

    /**
     * Hoan lai kho khi booking bi huy hoac het han giu cho (Session Timeout).
     * KHONG chan checkIn < today de tranh loi khi huy/het han booking qua nua dem;
     * chi hoan kho cho cac dem tu max(checkIn, today) den checkOut.
     */
    @Transactional
    public void release(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, int quantity) {
        if (checkIn == null || checkOut == null) {
            throw new InvalidDateRangeException("checkIn/checkOut khong duoc de trong");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidDateRangeException("checkOut phai sau checkIn");
        }

        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        LocalDate effectiveFrom = checkIn.isBefore(today) ? today : checkIn;
        if (!checkOut.isAfter(effectiveFrom)) {
            return;
        }

        List<RoomAvailability> rows = availabilityRepository.lockForUpdate(roomTypeId, effectiveFrom, checkOut);
        for (RoomAvailability ra : rows) {
            int newAvailable = Math.min(ra.getTotalCount(), ra.getAvailableCount() + quantity);
            ra.setAvailableCount(newAvailable);
        }
        availabilityRepository.saveAll(rows);
    }

    private void validateDateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new InvalidDateRangeException("checkIn/checkOut khong duoc de trong");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidDateRangeException("checkOut phai sau checkIn");
        }
        if (checkIn.isBefore(LocalDate.now(BUSINESS_ZONE))) {
            throw new InvalidDateRangeException("checkIn khong duoc o qua khu");
        }
    }

    public record RoomTypeAvailabilityResult(
            Long hotelId,
            String hotelName,
            Long roomTypeId,
            String roomTypeName,
            int standardOccupancy,
            int maxOccupancy,
            int minAvailableRooms,
            int nights,
            BigDecimal pricePerNight,
            BigDecimal totalPrice,
            String imageUrl) {
    }
}
