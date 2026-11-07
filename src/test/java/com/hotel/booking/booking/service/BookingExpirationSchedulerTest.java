package com.hotel.booking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.entity.BookingStatus;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.user.entity.Role;
import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * ===================================================================
 *   UNIT TEST cho BookingExpirationScheduler
 * ===================================================================
 *
 *  Scheduler nay chay dinh ky (mac dinh moi 60s) de quet cac booking
 *  PENDING_PAYMENT da qua han giu cho 10 phut -> chuyen trang thai
 *  EXPIRED va hoan kho phong ve Availability Matrix.
 *
 *  Tai sao test scheduler?
 *  ───────────────────────
 *  - Dam bao khong bi "roi" kho khi khach khong thanh toan.
 *  - Dam bao khong bi EXPIRED nhung booking da kip thanh toan (CONFIRMED)
 *    xong truoc khi scheduler chay toi.
 *
 *  Luu y: test nay KHONG test lich trinh chay (moi 60s). Chi test logic
 *  cua ham releaseExpiredHolds() va releaseOne(). Lich trinh la phan
 *  cua Spring Framework, khong can test lai.
 * ===================================================================
 */
@ExtendWith(MockitoExtension.class)
class BookingExpirationSchedulerTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private AvailabilityService availabilityService;
    @Mock private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @InjectMocks private BookingExpirationScheduler scheduler;

    // Du lieu mau
    private Hotel hotel;
    private RoomType roomType;
    private User guest;

    @BeforeEach
    void setUp() {
        hotel = Hotel.builder().name("Test Hotel").address("A").phone("0").active(true).build();
        hotel.setId(1L);

        roomType = RoomType.builder().hotel(hotel).name("Standard").description("Desc")
                .standardOccupancy(2).maxOccupancy(3)
                .basePricePerNight(new BigDecimal("300000")).build();
        roomType.setId(10L);

        Role guestRole = new Role();
        guestRole.setId(1L);
        guestRole.setName(RoleName.ROLE_GUEST);

        guest = User.builder().fullName("Guest").email("g@t.com").passwordHash("h")
                .status(UserStatus.ACTIVE).role(guestRole).build();
        guest.setId(100L);
    }

    @Test
    @DisplayName("Khong co booking het han -> khong lam gi ca")
    void khongCoBookingHetHan() {
        when(bookingRepository.findByStatusAndHoldExpiresAtBefore(
                eq(BookingStatus.PENDING_PAYMENT), any(Instant.class)))
                .thenReturn(List.of());  // danh sach rong

        scheduler.releaseExpiredHolds();

        // Khong co gi de xu ly
        verify(availabilityService, never()).release(anyLong(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("Co 2 booking het han -> hoan kho cho tung cai mot")
    void coBookingHetHan_HoanKhoThanhCong() {
        Booking b1 = taoBookingHetHan(1L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7));
        Booking b2 = taoBookingHetHan(2L, LocalDate.now().plusDays(8), LocalDate.now().plusDays(9));

        when(bookingRepository.findByStatusAndHoldExpiresAtBefore(
                eq(BookingStatus.PENDING_PAYMENT), any(Instant.class)))
                .thenReturn(List.of(b1, b2));

        // releaseOne() goi findById de kiem tra lai trang thai trong transaction rieng
        when(bookingRepository.findLockedById(1L)).thenReturn(Optional.of(b1));
        when(bookingRepository.findLockedById(2L)).thenReturn(Optional.of(b2));

        scheduler.releaseExpiredHolds();

        // Kho duoc hoan lai cho ca 2 booking
        verify(availabilityService).release(10L, b1.getCheckIn(), b1.getCheckOut(), 1);
        verify(availabilityService).release(10L, b2.getCheckIn(), b2.getCheckOut(), 1);

        // Trang thai chuyen sang EXPIRED va duoc save
        assertThat(b1.getStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(b2.getStatus()).isEqualTo(BookingStatus.EXPIRED);
    }

    @Test
    @DisplayName("releaseOne() - Booking da kip CONFIRMED -> khong hoan kho (tranh xung dot)")
    void releaseOne_BookingDaConfirmed_KhongHoanKho() {
        Booking booking = taoBookingHetHan(3L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7));
        booking.setStatus(BookingStatus.CONFIRMED);  // Da kip thanh toan truoc scheduler!

        when(bookingRepository.findLockedById(3L)).thenReturn(Optional.of(booking));

        scheduler.releaseOne(3L);

        // KHONG duoc hoan kho vi da CONFIRMED roi
        verify(availabilityService, never()).release(anyLong(), any(), any(), anyInt());
        // Trang thai KHONG bi thay doi
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("releaseOne() - Booking khong ton tai -> bo qua (an toan)")
    void releaseOne_BookingKhongTonTai_BoQua() {
        when(bookingRepository.findLockedById(404L)).thenReturn(Optional.empty());

        // Khong throw exception, chi bo qua
        scheduler.releaseOne(404L);

        verify(availabilityService, never()).release(anyLong(), any(), any(), anyInt());
    }

    /** Helper: Tao booking PENDING_PAYMENT da qua han 10 phut */
    private Booking taoBookingHetHan(Long id, LocalDate checkIn, LocalDate checkOut) {
        Booking booking = Booking.builder()
                .code("BK-EXP-" + id)
                .user(guest)
                .roomType(roomType)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .guestCount(2)
                .totalPrice(new BigDecimal("600000"))
                .status(BookingStatus.PENDING_PAYMENT)
                .holdExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES))  // Da het han 5 phut truoc
                .build();
        booking.setId(id);
        return booking;
    }
}
