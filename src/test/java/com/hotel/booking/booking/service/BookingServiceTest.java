package com.hotel.booking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.booking.dto.HoldBookingRequest;
import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.common.exception.DuplicateHoldRequestException;
import com.hotel.booking.common.exception.ForbiddenBookingAccessException;
import com.hotel.booking.common.exception.InvalidBookingStateException;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.OutOfStockException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.config.BookingProperties;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.entity.PaymentMethod;
import com.hotel.booking.payment.entity.PaymentStatus;
import com.hotel.booking.payment.repository.PaymentRepository;
import com.hotel.booking.user.entity.Role;
import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import com.hotel.booking.user.repository.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/**
 * ===================================================================
 *   UNIT TEST cho BookingService (nghiep vu trong tam cua he thong)
 * ===================================================================
 *
 *  BookingService la trai tim cua toan bo ung dung voi 3 luong chinh:
 *  1. hold()    = Giu phong tam thoi (10 phut cho thanh toan)
 *  2. confirm() = Xac nhan booking sau khi thanh toan thanh cong
 *  3. cancel()  = Huy booking (boi khach hoac staff/admin)
 *
 *  BookingService dieu phoi NHIEU service khac:
 *  ─ RoomLockService (Redis)       -> chong click nhieu lan
 *  ─ AvailabilityService (Postgres) -> tru/hoan kho phong
 *  ─ BookingRepository             -> luu booking vao DB
 *
 *  Day la Unit Test -> tat ca dependency deu bi MOCK.
 *  Test Race Condition that su duoc viet o file BookingRaceConditionIT.java
 *  (Integration Test voi Testcontainers).
 * ===================================================================
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    // ─── Mock tat ca dependency ─────────────────────────────────
    @Mock private BookingRepository bookingRepository;
    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private UserRepository userRepository;
    @Mock private AvailabilityService availabilityService;
    @Mock private RoomLockService roomLockService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private PaymentRepository paymentRepository;

    // BookingService can MeterRegistry that (khong mock duoc Counter.increment())
    // -> dung SimpleMeterRegistry (in-memory, nhe, khong can spring)
    private MeterRegistry meterRegistry;

    private BookingService bookingService;

    // ─── Du lieu dung chung ─────────────────────────────────────
    private Hotel hotel;
    private RoomType roomType;
    private User guest;
    private BookingProperties bookingProperties;

    @BeforeEach
    void setUp() {
        // Cau hinh giu cho 10 phut
        bookingProperties = new BookingProperties();
        bookingProperties.setHoldDurationMinutes(10);

        meterRegistry = new SimpleMeterRegistry();

        // Tao BookingService bang tay (vi co MeterRegistry khong dung @InjectMocks duoc)
        bookingService = new BookingService(
                bookingRepository, roomTypeRepository, userRepository,
                availabilityService, roomLockService, bookingProperties,
                eventPublisher, paymentRepository, meterRegistry);

        // Tao du lieu mau
        hotel = Hotel.builder().name("Test Hotel").address("123 Test St").phone("0900000000").active(true).build();
        hotel.setId(1L);

        roomType = RoomType.builder()
                .hotel(hotel)
                .name("Deluxe")
                .description("Phong Deluxe dep")
                .standardOccupancy(2)
                .maxOccupancy(4)
                .basePricePerNight(new BigDecimal("500000"))
                .build();
        roomType.setId(10L);

        Role guestRole = new Role();
        guestRole.setId(1L);
        guestRole.setName(RoleName.ROLE_GUEST);

        guest = User.builder()
                .fullName("Khach Test")
                .email("khach@test.com")
                .passwordHash("hash")
                .status(UserStatus.ACTIVE)
                .role(guestRole)
                .build();
        guest.setId(100L);
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: GIU PHONG (hold)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("hold() - Giu phong tam thoi")
    class HoldTests {

        /** Tao request mau cho cac test case hold */
        private HoldBookingRequest taoRequest() {
            HoldBookingRequest request = new HoldBookingRequest();
            request.setRoomTypeId(10L);
            request.setCheckIn(LocalDate.now().plusDays(10));
            request.setCheckOut(LocalDate.now().plusDays(12));
            request.setGuestCount(2);
            return request;
        }

        @Test
        @DisplayName("Giu phong thanh cong -> tao booking PENDING_PAYMENT, tinh gia dung")
        void giuPhongThanhCong() {
            HoldBookingRequest request = taoRequest();

            // ARRANGE: thiet lap tat ca mock can thiet
            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(roomLockService.tryAcquire(10L, request.getCheckIn(), request.getCheckOut(), 100L))
                    .thenReturn(true);  // Redis lock thanh cong
            when(bookingRepository.existsByCode(any())).thenReturn(false);
            when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
                Booking b = invocation.getArgument(0);
                b.setId(999L);
                return b;
            });

            // ACT
            Booking result = bookingService.hold(100L, request);

            // ASSERT
            assertThat(result.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
            assertThat(result.getGuestCount()).isEqualTo(2);
            assertThat(result.getUser().getId()).isEqualTo(100L);
            assertThat(result.getRoomType().getId()).isEqualTo(10L);

            // Kiem tra tinh gia: 500,000 VND * 2 dem = 1,000,000 VND
            assertThat(result.getTotalPrice()).isEqualByComparingTo(new BigDecimal("1000000"));

            // Kiem tra: holdExpiresAt duoc set (khoang 10 phut ke tu bay gio)
            assertThat(result.getHoldExpiresAt()).isNotNull();
            assertThat(result.getHoldExpiresAt()).isAfter(Instant.now());

            // Kiem tra: kho da bi tru 1 phong
            verify(availabilityService).reserve(10L, request.getCheckIn(), request.getCheckOut(), 1);
        }

        @Test
        @DisplayName("checkOut truoc/bang checkIn -> nem InvalidDateRangeException")
        void giuPhongThatBai_NgayKhongHopLe() {
            HoldBookingRequest request = taoRequest();
            request.setCheckOut(request.getCheckIn());  // checkOut = checkIn -> loi

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(InvalidDateRangeException.class);

            // Khong duoc goi bat ky service nao phia sau
            verify(roomTypeRepository, never()).findById(anyLong());
        }

        @Test
        @DisplayName("RoomType khong ton tai -> nem ResourceNotFoundException")
        void giuPhongThatBai_RoomTypeKhongTonTai() {
            HoldBookingRequest request = taoRequest();

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("So khach vuot max_occupancy -> nem InvalidBookingStateException")
        void giuPhongThatBai_SoKhachVuotGioiHan() {
            HoldBookingRequest request = taoRequest();
            request.setGuestCount(10);  // maxOccupancy = 4, nhung request 10 khach

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(InvalidBookingStateException.class);
        }

        /**
         * LOP 1 CHONG TRUNG: Redis soft-lock that bai (user bam 2 lan lien tiep)
         * -> nem DuplicateHoldRequestException, KHONG tru kho.
         */
        @Test
        @DisplayName("User click giu phong 2 lan -> DuplicateHoldRequestException")
        void giuPhongThatBai_ClickNhieuLan() {
            HoldBookingRequest request = taoRequest();

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(roomLockService.tryAcquire(10L, request.getCheckIn(), request.getCheckOut(), 100L))
                    .thenReturn(false);  // Redis lock that bai -> da co lock

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(DuplicateHoldRequestException.class);

            // KHONG duoc tru kho khi lock that bai
            verify(availabilityService, never()).reserve(anyLong(), any(), any(), anyInt());
        }

        /**
         * LOP 2 CHONG TRUNG: Da vuot qua Redis lock nhung kho het phong (da bi
         * nguoi khac dat truoc) -> hoan lai Redis lock ngay lap tuc, khong giu vo ich.
         */
        @Test
        @DisplayName("Het phong (OutOfStock) -> hoan Redis lock, khong tao booking")
        void giuPhongThatBai_HetPhong_HoanLockRedis() {
            HoldBookingRequest request = taoRequest();

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(roomLockService.tryAcquire(10L, request.getCheckIn(), request.getCheckOut(), 100L))
                    .thenReturn(true);  // Redis lock thanh cong
            // NHUNG kho het phong:
            doThrow(new OutOfStockException(10L, request.getCheckIn()))
                    .when(availabilityService).reserve(10L, request.getCheckIn(), request.getCheckOut(), 1);

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(OutOfStockException.class);

            // Phai HOAN LAI Redis lock khi het phong
            verify(roomLockService).release(10L, request.getCheckIn(), request.getCheckOut(), 100L);

            // KHONG duoc tao booking
            verify(bookingRepository, never()).save(any());
        }

        @Test
        @DisplayName("BUG-004/005: Khach san hoac loai phong bi khoa -> chan dat phong")
        void giuPhongThatBai_KhachSanHoacLoaiPhongBiKhoa() {
            HoldBookingRequest request = taoRequest();
            roomType.setActive(false);
            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(InvalidBookingStateException.class);

            roomType.setActive(true);
            hotel.setActive(false);
            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(InvalidBookingStateException.class);
        }

        @Test
        @DisplayName("BUG-011: Loi khi save DB sau reserve() -> van phai nha Redis lock")
        void giuPhongThatBai_LoiSaveDb_NhaRedisLock() {
            HoldBookingRequest request = taoRequest();
            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(roomLockService.tryAcquire(10L, request.getCheckIn(), request.getCheckOut(), 100L))
                    .thenReturn(true);
            when(bookingRepository.existsByCode(any())).thenReturn(false);
            when(bookingRepository.save(any(Booking.class))).thenThrow(new RuntimeException("DB timeout"));

            assertThatThrownBy(() -> bookingService.hold(100L, request))
                    .isInstanceOf(RuntimeException.class);

            verify(roomLockService).release(10L, request.getCheckIn(), request.getCheckOut(), 100L);
        }

        @Test
        @DisplayName("BUG-013: Dat nhieu phong (roomCount=2) -> tru dung 2 phong va tinh gia x2")
        void giuNhieuPhong_TinhGiaVaTruKhoDung() {
            HoldBookingRequest request = taoRequest();
            request.setRoomCount(2);
            request.setGuestCount(4);

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(roomLockService.tryAcquire(10L, request.getCheckIn(), request.getCheckOut(), 100L))
                    .thenReturn(true);
            when(bookingRepository.existsByCode(any())).thenReturn(false);
            when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

            Booking result = bookingService.hold(100L, request);

            assertThat(result.getRoomCount()).isEqualTo(2);
            assertThat(result.getTotalPrice()).isEqualByComparingTo(new BigDecimal("2000000"));
            verify(availabilityService).reserve(10L, request.getCheckIn(), request.getCheckOut(), 2);
        }

        @Test
        @DisplayName("BUG-021: walkIn() tao giao dich Payment CASH va phat BookingConfirmedEvent")
        void walkIn_TaoPaymentCashVaPhatEvent() {
            HoldBookingRequest request = taoRequest();
            User staff = User.builder().email("staff@test.com").build();
            staff.setId(200L);

            when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
            when(userRepository.findById(100L)).thenReturn(Optional.of(guest));
            when(userRepository.findById(200L)).thenReturn(Optional.of(staff));
            when(bookingRepository.existsByCode(any())).thenReturn(false);
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
                Booking b = inv.getArgument(0);
                b.setId(555L);
                return b;
            });

            Booking result = bookingService.walkIn(request, 200L, 100L);

            assertThat(result.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
            ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepository).save(paymentCaptor.capture());
            assertThat(paymentCaptor.getValue().getMethod()).isEqualTo(PaymentMethod.CASH);
            assertThat(paymentCaptor.getValue().getStatus()).isEqualTo(PaymentStatus.SUCCESS);
            verify(eventPublisher).publishEvent(new com.hotel.booking.notification.event.BookingConfirmedEvent(555L));
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: XAC NHAN BOOKING (confirm)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("confirm() - Xac nhan booking sau thanh toan")
    class ConfirmTests {

        private Booking taoBookingPending() {
            Booking booking = Booking.builder()
                    .code("BK202609100001")
                    .user(guest)
                    .roomType(roomType)
                    .checkIn(LocalDate.now().plusDays(10))
                    .checkOut(LocalDate.now().plusDays(12))
                    .guestCount(2)
                    .totalPrice(new BigDecimal("1000000"))
                    .status(BookingStatus.PENDING_PAYMENT)
                    .holdExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))  // con han
                    .build();
            booking.setId(999L);
            return booking;
        }

        @Test
        @DisplayName("Xac nhan thanh cong -> trang thai chuyen sang CONFIRMED")
        void xacNhanThanhCong() {
            Booking booking = taoBookingPending();

            when(bookingRepository.findLockedById(999L)).thenReturn(Optional.of(booking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

            Booking result = bookingService.confirm(999L, 100L);

            assertThat(result.getStatus()).isEqualTo(BookingStatus.CONFIRMED);

            // Redis lock duoc giai phong
            verify(roomLockService).release(
                    roomType.getId(), booking.getCheckIn(), booking.getCheckOut(), 100L);

            // Event BookingConfirmedEvent duoc phat (de gui email xac nhan)
            verify(eventPublisher).publishEvent(new com.hotel.booking.notification.event.BookingConfirmedEvent(999L));
        }

        @Test
        @DisplayName("Booking da qua han giu cho -> nem InvalidBookingStateException")
        void xacNhanThatBai_HetHanGiuCho() {
            Booking booking = taoBookingPending();
            booking.setHoldExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));  // DA HET HAN

            when(bookingRepository.findLockedById(999L)).thenReturn(Optional.of(booking));

            assertThatThrownBy(() -> bookingService.confirm(999L, 100L))
                    .isInstanceOf(InvalidBookingStateException.class);
        }

        @Test
        @DisplayName("Booking khong thuoc user nay -> nem ForbiddenBookingAccessException")
        void xacNhanThatBai_KhongPhaiBienNguoiDung() {
            Booking booking = taoBookingPending();

            when(bookingRepository.findLockedById(999L)).thenReturn(Optional.of(booking));

            // userId = 999 (khong phai 100 - chu booking)
            assertThatThrownBy(() -> bookingService.confirm(999L, 999L))
                    .isInstanceOf(ForbiddenBookingAccessException.class);
        }

        @Test
        @DisplayName("Booking da CONFIRMED -> khong the confirm lai")
        void xacNhanThatBai_DaConfirmRoi() {
            Booking booking = taoBookingPending();
            booking.setStatus(BookingStatus.CONFIRMED);  // Da confirm roi

            when(bookingRepository.findLockedById(999L)).thenReturn(Optional.of(booking));

            assertThatThrownBy(() -> bookingService.confirm(999L, 100L))
                    .isInstanceOf(InvalidBookingStateException.class);
        }

        @Test
        @DisplayName("BUG-002: confirm() khong duoc danh dau rollback-only cho InvalidBookingStateException de PaymentService giu ban ghi SUCCESS")
        void confirm_KhongRollbackOuterTransactionKhiInvalidBookingState() throws NoSuchMethodException {
            var method = BookingService.class.getMethod("confirm", Long.class, Long.class);
            var tx = method.getAnnotation(org.springframework.transaction.annotation.Transactional.class);
            assertThat(tx).isNotNull();
            assertThat(tx.noRollbackFor()).contains(InvalidBookingStateException.class);
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: HUY BOOKING (cancel)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("cancel() - Huy booking")
    class CancelTests {

        private Booking taoBookingConfirmed() {
            Booking booking = Booking.builder()
                    .code("BK202609100002")
                    .user(guest)
                    .roomType(roomType)
                    .checkIn(LocalDate.now().plusDays(10))
                    .checkOut(LocalDate.now().plusDays(12))
                    .guestCount(2)
                    .totalPrice(new BigDecimal("1000000"))
                    .status(BookingStatus.CONFIRMED)
                    .build();
            booking.setId(888L);
            return booking;
        }

        @Test
        @DisplayName("Khach tu huy booking CONFIRMED cua minh -> CANCELLED + hoan kho")
        void huyThanhCong_BoiKhach() {
            Booking booking = taoBookingConfirmed();

            when(bookingRepository.findLockedById(888L)).thenReturn(Optional.of(booking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

            Booking result = bookingService.cancel(888L, 100L, false);  // false = khong phai staff/admin

            // Trang thai chuyen sang CANCELLED
            assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);

            // Kho duoc hoan lai 1 phong
            verify(availabilityService).release(
                    roomType.getId(), booking.getCheckIn(), booking.getCheckOut(), 1);

            // Redis lock cung duoc giai phong
            verify(roomLockService).release(
                    roomType.getId(), booking.getCheckIn(), booking.getCheckOut(), 100L);
        }

        @Test
        @DisplayName("Staff/Admin huy booking cua khach khac -> cho phep")
        void huyThanhCong_BoiStaff() {
            Booking booking = taoBookingConfirmed();

            when(bookingRepository.findLockedById(888L)).thenReturn(Optional.of(booking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

            // userId = 999 (KHONG PHAI chu booking), nhung isStaffOrAdmin = true
            Booking result = bookingService.cancel(888L, 999L, true);

            assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        }

        @Test
        @DisplayName("Khach huy booking cua nguoi KHAC -> nem ForbiddenBookingAccessException")
        void huyThatBai_KhongPhaiChuBooking() {
            Booking booking = taoBookingConfirmed();

            when(bookingRepository.findLockedById(888L)).thenReturn(Optional.of(booking));

            // userId = 999, KHONG phai staff/admin, va KHONG phai chu booking (100L)
            assertThatThrownBy(() -> bookingService.cancel(888L, 999L, false))
                    .isInstanceOf(ForbiddenBookingAccessException.class);
        }

        @Test
        @DisplayName("Huy booking da CANCELLED hoac EXPIRED -> nem InvalidBookingStateException")
        void huyThatBai_TrangThaiKhongHopLe() {
            Booking booking = taoBookingConfirmed();
            booking.setStatus(BookingStatus.EXPIRED);  // Da het han

            when(bookingRepository.findLockedById(888L)).thenReturn(Optional.of(booking));

            assertThatThrownBy(() -> bookingService.cancel(888L, 100L, false))
                    .isInstanceOf(InvalidBookingStateException.class);

            // KHONG duoc hoan kho cho booking da expired
            verify(availabilityService, never()).release(anyLong(), any(), any(), anyInt());
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: XEM BOOKING (getById, myBookings)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getById() & myBookings() - Xem booking")
    class GetBookingTests {

        @Test
        @DisplayName("Chu booking xem chi tiet -> tra ve booking dung")
        void xemChiTiet_ChuBooking() {
            Booking booking = Booking.builder()
                    .user(guest).roomType(roomType).code("BK1").status(BookingStatus.CONFIRMED)
                    .checkIn(LocalDate.now().plusDays(5)).checkOut(LocalDate.now().plusDays(7))
                    .guestCount(2).totalPrice(new BigDecimal("1000000")).build();
            booking.setId(777L);

            when(bookingRepository.findById(777L)).thenReturn(Optional.of(booking));

            Booking result = bookingService.getById(777L, 100L, false);

            assertThat(result.getId()).isEqualTo(777L);
            assertThat(result.getCode()).isEqualTo("BK1");
        }

        @Test
        @DisplayName("Nguoi khac xem booking (khong phai staff) -> nem Forbidden")
        void xemChiTiet_NguoiKhac_KhongPhanQuyen() {
            Booking booking = Booking.builder()
                    .user(guest).roomType(roomType).code("BK2").status(BookingStatus.CONFIRMED)
                    .checkIn(LocalDate.now().plusDays(5)).checkOut(LocalDate.now().plusDays(7))
                    .guestCount(2).totalPrice(new BigDecimal("1000000")).build();
            booking.setId(777L);

            when(bookingRepository.findById(777L)).thenReturn(Optional.of(booking));

            assertThatThrownBy(() -> bookingService.getById(777L, 999L, false))
                    .isInstanceOf(ForbiddenBookingAccessException.class);
        }

        @Test
        @DisplayName("Staff xem booking bat ky -> tra ve binh thuong")
        void xemChiTiet_Staff_DuocPhep() {
            Booking booking = Booking.builder()
                    .user(guest).roomType(roomType).code("BK3").status(BookingStatus.CONFIRMED)
                    .checkIn(LocalDate.now().plusDays(5)).checkOut(LocalDate.now().plusDays(7))
                    .guestCount(2).totalPrice(new BigDecimal("1000000")).build();
            booking.setId(777L);

            when(bookingRepository.findById(777L)).thenReturn(Optional.of(booking));

            // isStaffOrAdmin = true
            Booking result = bookingService.getById(777L, 999L, true);
            assertThat(result.getId()).isEqualTo(777L);
        }

        @Test
        @DisplayName("Booking khong ton tai -> nem ResourceNotFoundException")
        void xemChiTiet_KhongTonTai() {
            when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookingService.getById(404L, 100L, false))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("Xem lich su booking cua user -> goi repository dung")
        void xemLichSuBooking() {
            Booking b1 = Booking.builder().user(guest).roomType(roomType).code("BK-A")
                    .status(BookingStatus.CONFIRMED)
                    .checkIn(LocalDate.now().plusDays(1)).checkOut(LocalDate.now().plusDays(2))
                    .guestCount(2).totalPrice(new BigDecimal("500000")).build();
            Booking b2 = Booking.builder().user(guest).roomType(roomType).code("BK-B")
                    .status(BookingStatus.CANCELLED)
                    .checkIn(LocalDate.now().plusDays(3)).checkOut(LocalDate.now().plusDays(4))
                    .guestCount(1).totalPrice(new BigDecimal("500000")).build();

            when(bookingRepository.findByUserIdOrderByCreateAtDesc(100L))
                    .thenReturn(List.of(b1, b2));

            List<Booking> result = bookingService.myBookings(100L);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getCode()).isEqualTo("BK-A");
            assertThat(result.get(1).getCode()).isEqualTo("BK-B");
        }
    }
}
