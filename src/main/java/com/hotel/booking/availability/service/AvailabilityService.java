package com.hotel.booking.availability.service;

import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.OutOfStockException;
import com.hotel.booking.config.AvailabilityProperties;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trung tam cua Phan he Ma tran Phong trong (muc 2.2) va la noi hien thuc
 * hoa lop khoa du lieu chong Race Condition (muc 2.4 - lop Pessimistic Lock
 * o DB, dung cho luc confirm booking that su, khac voi Redis soft-lock 10
 * phut se lam o buoc Booking & Locking).
 */
@Service
public class AvailabilityService {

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
     * "horizon" (vd 365 ngay ke tu hom nay), dua tren so dong Room hien co
     * trong bang `room`. Goi ham nay moi khi Admin them/xoa mot Room.
     *
     * - Ngay chua co du lieu -> tao moi voi total=available=soLuongPhongHienTai
     * - Ngay da co du lieu -> dieu chinh total theo delta, available cong/tru
     *   theo dung delta do (khong dam den phan da bi dat/giu cho)
     */
    @Transactional
    public void syncCapacityForRoomType(Long roomTypeId) {
        RoomType roomType = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new IllegalArgumentException("RoomType khong ton tai: " + roomTypeId));

        long currentRoomCount = roomRepository.countByRoomTypeId(roomTypeId);
        LocalDate from = LocalDate.now();
        LocalDate to = from.plusDays(availabilityProperties.getInitHorizonDays());

        List<RoomAvailability> existing =
                availabilityRepository.findByRoomTypeIdAndDateBetweenOrderByDate(roomTypeId, from, to);

        var existingByDate = existing.stream()
                .collect(java.util.stream.Collectors.toMap(RoomAvailability::getDate, ra -> ra));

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
     * Tim cac RoomType con du phong trong toan bo khoang [checkIn, checkOut).
     * KHONG khoa du lieu (read-only) - chi phuc vu hien thi ket qua tim kiem,
     * so luong co the thay doi giua luc search va luc guest bam "Giu phong".
     */
    @Transactional(readOnly = true)
    public List<RoomTypeAvailabilityResult> search(Long hotelId, LocalDate checkIn, LocalDate checkOut,
                                                   int guests, int roomsRequested) {
        validateDateRange(checkIn, checkOut);

        List<RoomType> candidates = hotelId != null
                ? roomTypeRepository.findByHotelId(hotelId)
                : roomTypeRepository.findAll();

        return candidates.stream()
                .filter(rt -> rt.getMaxOccupancy() >= guests)
                .map(rt -> evaluate(rt, checkIn, checkOut, roomsRequested))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private RoomTypeAvailabilityResult evaluate(RoomType roomType, LocalDate checkIn, LocalDate checkOut,
                                                int roomsRequested) {
        long expectedDays = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        List<RoomAvailability> rows = availabilityRepository
                .findByRoomTypeIdAndDateBetweenOrderByDate(roomType.getId(), checkIn, checkOut.minusDays(1));

        // Thieu du lieu (chua duoc sync/khoi tao het horizon) -> coi nhu khong the ban de an toan
        if (rows.size() != expectedDays) {
            return null;
        }

        int minAvailable = rows.stream().mapToInt(RoomAvailability::getAvailableCount).min().orElse(0);
        if (minAvailable < roomsRequested) {
            return null;
        }

        BigDecimal pricePerNight = roomType.getBasePricePerNight() != null
                ? roomType.getBasePricePerNight()
                : BigDecimal.ZERO;
        BigDecimal totalPrice = pricePerNight.multiply(BigDecimal.valueOf(expectedDays));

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
     * Tru kho THAT SU (dung khi confirm booking, sau khi thanh toan thanh
     * cong - se noi voi BookingService o buoc sau). Dung Pessimistic Lock
     * (SELECT ... FOR UPDATE) de dam bao dung 1 request thanh cong khi
     * nhieu request cung tranh chap phong cuoi cung - day la phan demo
     * trong tam cua toan bo he thong (muc 2.4 / muc 9 tai lieu thiet ke).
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
     * Cung dung Pessimistic Lock de tranh cong don sai khi hoan kho dong thoi
     * voi 1 request reserve() khac dang chay.
     */
    @Transactional
    public void release(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, int quantity) {
        validateDateRange(checkIn, checkOut);

        List<RoomAvailability> rows = availabilityRepository.lockForUpdate(roomTypeId, checkIn, checkOut);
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
        if (checkIn.isBefore(LocalDate.now())) {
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