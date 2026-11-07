package com.hotel.booking.booking.service;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.booking.dto.HoldBookingRequest;
import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.common.exception.DuplicateHoldRequestException;
import com.hotel.booking.common.exception.ForbiddenBookingAccessException;
import com.hotel.booking.common.exception.InvalidBookingStateException;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.config.BookingProperties;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import com.hotel.booking.notification.event.BookingConfirmedEvent;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.repository.UserRepository;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dieu phoi luong dat phong theo dung 2 lop chong Race Condition o muc 2.4 &
 * muc 7.1 tai lieu thiet ke:
 *
 *   1) RoomLockService (Redis, soft-lock 10 phut)  -> chan double-submit cua CHINH user do
 *   2) AvailabilityService.reserve() (Postgres, Pessimistic Lock FOR UPDATE)
 *        -> nguon su that duy nhat quyet dinh ai thanh cong khi tranh chap phong cuoi cung
 *
 * Kho duoc TRU NGAY tai buoc hold() (khong doi den confirm()) de dam bao
 * trong luc khach dien thong tin thanh toan, khong ai khac co the "cuop"
 * mat phong do. Neu het han 10 phut ma chua thanh toan, kho duoc hoan lai
 * boi BookingExpirationScheduler.
 */
@Service
public class BookingService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter CODE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BookingRepository bookingRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final RoomLockService roomLockService;
    private final BookingProperties bookingProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final Counter holdSuccessCounter;
    private final Counter holdOutOfStockCounter;

    public BookingService(BookingRepository bookingRepository, RoomTypeRepository roomTypeRepository,
                          UserRepository userRepository, AvailabilityService availabilityService,
                          RoomLockService roomLockService, BookingProperties bookingProperties,
                          ApplicationEventPublisher eventPublisher, MeterRegistry meterRegistry) {
        this.bookingRepository = bookingRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.roomLockService = roomLockService;
        this.bookingProperties = bookingProperties;
        this.eventPublisher = eventPublisher;
        // Metrics theo doi ty le thanh cong/het phong cua buoc Hold - muc 10 tai lieu thiet ke.
        // Xem tai /actuator/metrics/booking.hold.success (hoac .outofstock), hoac qua Prometheus.
        this.holdSuccessCounter = meterRegistry.counter("booking.hold.success");
        this.holdOutOfStockCounter = meterRegistry.counter("booking.hold.outofstock");
    }

    @Timed(value = "booking.hold.duration", description = "Thoi gian xu ly 1 request Hold booking")
    @Transactional
    public Booking hold(Long userId, HoldBookingRequest request) {
        if (!request.getCheckOut().isAfter(request.getCheckIn())) {
            throw new InvalidDateRangeException("checkOut phai sau checkIn");
        }

        RoomType roomType = roomTypeRepository.findById(request.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", request.getRoomTypeId()));

        if (request.getGuestCount() > roomType.getMaxOccupancy()) {
            throw new InvalidBookingStateException(
                    "So khach vuot qua suc chua toi da (" + roomType.getMaxOccupancy() + ") cua loai phong nay");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        // Lop 1: Redis soft-lock - chan chinh user nay bam giu phong nhieu lan cho cung 1 slot
        boolean lockAcquired = roomLockService.tryAcquire(
                roomType.getId(), request.getCheckIn(), request.getCheckOut(), userId);
        if (!lockAcquired) {
            throw new DuplicateHoldRequestException();
        }

        try {
            // Lop 2 (TRONG TAM): tru kho that su bang Pessimistic Lock - day la buoc
            // duy nhat quyet dinh thanh/bai khi nhieu request tranh chap phong cuoi cung.
            availabilityService.reserve(roomType.getId(), request.getCheckIn(), request.getCheckOut(), 1);
        } catch (RuntimeException ex) {
            // Reserve that bai (het phong) -> nha lock Redis ngay, khong giu "cho" vo ich
            roomLockService.release(roomType.getId(), request.getCheckIn(), request.getCheckOut(), userId);
            holdOutOfStockCounter.increment();
            throw ex;
        }

        long nights = ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        BigDecimal totalPrice = roomType.getBasePricePerNight().multiply(BigDecimal.valueOf(nights));

        Booking booking = Booking.builder()
                .code(generateUniqueCode())
                .user(user)
                .roomType(roomType)
                .checkIn(request.getCheckIn())
                .checkOut(request.getCheckOut())
                .guestCount(request.getGuestCount())
                .totalPrice(totalPrice)
                .status(BookingStatus.PENDING_PAYMENT)
                .holdExpiresAt(Instant.now().plusSeconds(bookingProperties.getHoldDurationMinutes() * 60))
                .build();

        Booking saved = bookingRepository.save(booking);
        holdSuccessCounter.increment();
        return saved;
    }

    /**
     * Xac nhan booking sau khi thanh toan thanh cong. O buoc nay CHUA tru
     * them kho (da tru tai hold()) - chi chuyen trang thai. Trong buoc tich
     * hop VNPay tiep theo, method nay se duoc PaymentService goi tu trong
     * xu ly IPN thay vi goi truc tiep tu Controller nhu hien tai.
     */
    @Transactional
    public Booking confirm(Long bookingId, Long userId) {
        Booking booking = getOwnedBooking(bookingId, userId);

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidBookingStateException("Booking khong o trang thai cho thanh toan");
        }
        if (booking.getHoldExpiresAt() != null && booking.getHoldExpiresAt().isBefore(Instant.now())) {
            throw new InvalidBookingStateException("Phien giu cho da het han, vui long dat lai");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        roomLockService.release(booking.getRoomType().getId(), booking.getCheckIn(), booking.getCheckOut(), userId);
        booking = bookingRepository.save(booking);

        // Phat event SAU khi da save - listener dung @TransactionalEventListener(AFTER_COMMIT)
        // nen chi thuc su chay khi transaction nay commit thanh cong (muc 13.4 tai lieu thiet ke).
        eventPublisher.publishEvent(new BookingConfirmedEvent(booking.getId()));
        return booking;
    }

    @Transactional
    public Booking cancel(Long bookingId, Long currentUserId, boolean isStaffOrAdmin) {
        Booking booking = bookingRepository.findLockedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));

        if (!isStaffOrAdmin && !booking.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenBookingAccessException();
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new InvalidBookingStateException("Booking o trang thai nay khong the huy");
        }

        availabilityService.release(
                booking.getRoomType().getId(), booking.getCheckIn(), booking.getCheckOut(), 1);
        roomLockService.release(
                booking.getRoomType().getId(), booking.getCheckIn(), booking.getCheckOut(), booking.getUser().getId());

        booking.setStatus(BookingStatus.CANCELLED);
        return bookingRepository.save(booking);
    }

    @Transactional(readOnly = true)
    public List<Booking> myBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreateAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Booking getById(Long bookingId, Long currentUserId, boolean isStaffOrAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        if (!isStaffOrAdmin && !booking.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenBookingAccessException();
        }
        return booking;
    }

    /**
     * Staff xac nhan khach nhan phong - chuyen tu CONFIRMED sang CHECKED_IN.
     */
    @Transactional
    public Booking checkIn(Long bookingId) {
        Booking booking = bookingRepository.findLockedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new InvalidBookingStateException("Chi booking CONFIRMED moi duoc check-in");
        }
        booking.setStatus(BookingStatus.CHECKED_IN);
        return bookingRepository.save(booking);
    }

    /**
     * Staff xac nhan khach tra phong - chuyen tu CHECKED_IN sang CHECKED_OUT.
     */
    @Transactional
    public Booking checkOut(Long bookingId) {
        Booking booking = bookingRepository.findLockedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new InvalidBookingStateException("Chi booking CHECKED_IN moi duoc check-out");
        }
        booking.setStatus(BookingStatus.CHECKED_OUT);
        return bookingRepository.save(booking);
    }

    /**
     * Staff tao booking walk-in tai quay - CONFIRMED ngay (khong can hold/payment online).
     * Kho availability van bi tru de dam bao nhat quan.
     */
    @Transactional
    public Booking walkIn(HoldBookingRequest request, Long staffUserId, Long guestUserId) {
        if (!request.getCheckOut().isAfter(request.getCheckIn())) {
            throw new InvalidDateRangeException("checkOut phai sau checkIn");
        }

        RoomType roomType = roomTypeRepository.findById(request.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", request.getRoomTypeId()));

        if (request.getGuestCount() > roomType.getMaxOccupancy()) {
            throw new InvalidBookingStateException(
                    "So khach vuot qua suc chua toi da (" + roomType.getMaxOccupancy() + ") cua loai phong nay");
        }

        User guest = userRepository.findById(guestUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User (guest)", guestUserId));
        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User (staff)", staffUserId));

        // Tru kho - giong nhu hold() nhung KHONG can Redis lock (vi staff lam truc tiep)
        availabilityService.reserve(roomType.getId(), request.getCheckIn(), request.getCheckOut(), 1);

        long nights = ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        BigDecimal totalPrice = roomType.getBasePricePerNight().multiply(BigDecimal.valueOf(nights));

        Booking booking = Booking.builder()
                .code(generateUniqueCode())
                .user(guest)
                .roomType(roomType)
                .checkIn(request.getCheckIn())
                .checkOut(request.getCheckOut())
                .guestCount(request.getGuestCount())
                .totalPrice(totalPrice)
                .status(BookingStatus.CONFIRMED)
                .createdByStaff(staff)
                .build();

        return bookingRepository.save(booking);
    }

    private Booking getOwnedBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findLockedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        if (!booking.getUser().getId().equals(userId)) {
            throw new ForbiddenBookingAccessException();
        }
        return booking;
    }

    private String generateUniqueCode() {
        String code;
        do {
            code = "BK" + CODE_DATE_FORMAT.format(java.time.LocalDate.now())
                    + String.format("%04d", RANDOM.nextInt(10_000));
        } while (bookingRepository.existsByCode(code));
        return code;
    }
}
