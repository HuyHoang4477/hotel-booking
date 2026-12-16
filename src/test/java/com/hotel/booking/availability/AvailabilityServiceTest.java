package com.hotel.booking.availability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.availability.entity.RoomAvailability;
import com.hotel.booking.availability.repository.RoomAvailabilityRepository;
import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.common.exception.InvalidDateRangeException;
import com.hotel.booking.common.exception.OutOfStockException;
import com.hotel.booking.config.AvailabilityProperties;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * ===================================================================
 *   UNIT TEST cho AvailabilityService (Ma tran phong trong)
 * ===================================================================
 *
 *  AvailabilityService la "kho hang" cua he thong, quan ly so phong
 *  con trong theo tung ngay (Availability Matrix). Co 3 ham chinh:
 *
 *  1. search()  = Tim phong trong theo khoang ngay (READ-ONLY, KHONG lock)
 *  2. reserve() = Tru kho (voi Pessimistic Lock FOR UPDATE, day la noi
 *                 chong Race Condition THAT SU)
 *  3. release() = Hoan kho khi booking bi huy hoac het han
 *
 *  Tai sao can test rieng AvailabilityService?
 *  ────────────────────────────────────────────
 *  - Day la noi quyet dinh "ai duoc dat phong" khi tranh chap phong
 *    cuoi cung -> sai o day = mat tien/mat uy tin.
 *  - Logic tru/cong kho phai CHINH XAC, khong duoc tru qua/thieu.
 *
 *  LUU Y: Ham reserve() trong thuc te dung SELECT ... FOR UPDATE (Pessimistic
 *  Lock) de dam bao thread-safe. O day ta test LOGIC tinh toan, con viec
 *  lock that su duoc test o BookingRaceConditionIT (Integration Test).
 * ===================================================================
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock private RoomAvailabilityRepository availabilityRepository;
    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private AvailabilityProperties availabilityProperties;

    @InjectMocks private AvailabilityService availabilityService;

    private RoomType roomType;
    private LocalDate checkIn;
    private LocalDate checkOut;

    @BeforeEach
    void setUp() {
        Hotel hotel = Hotel.builder().name("Test Hotel").address("A").phone("0").active(true).build();
        hotel.setId(1L);

        roomType = RoomType.builder()
                .hotel(hotel).name("Suite").description("Desc")
                .standardOccupancy(2).maxOccupancy(3)
                .basePricePerNight(new BigDecimal("800000")).build();
        roomType.setId(10L);

        // Dat phong tu ngay 10 -> 12 (2 dem)
        checkIn = LocalDate.now().plusDays(10);
        checkOut = LocalDate.now().plusDays(12);
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: VALIDATE NGAY THANG
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Validate date range")
    class ValidateDateTests {

        @Test
        @DisplayName("checkIn = null -> nem InvalidDateRangeException")
        void checkInNull() {
            assertThatThrownBy(() -> availabilityService.reserve(10L, null, checkOut, 1))
                    .isInstanceOf(InvalidDateRangeException.class)
                    .hasMessageContaining("khong duoc de trong");
        }

        @Test
        @DisplayName("checkOut <= checkIn -> nem InvalidDateRangeException")
        void checkOutTruocCheckIn() {
            assertThatThrownBy(() -> availabilityService.reserve(10L, checkIn, checkIn, 1))
                    .isInstanceOf(InvalidDateRangeException.class)
                    .hasMessageContaining("checkOut phai sau checkIn");
        }

        @Test
        @DisplayName("checkIn o qua khu -> nem InvalidDateRangeException")
        void checkInQuaKhu() {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            assertThatThrownBy(() -> availabilityService.reserve(10L, yesterday, checkOut, 1))
                    .isInstanceOf(InvalidDateRangeException.class)
                    .hasMessageContaining("qua khu");
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: TRU KHO (reserve)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("reserve() - Tru kho phong")
    class ReserveTests {

        /**
         * Tao danh sach RoomAvailability gia cho 2 ngay (checkIn va checkIn+1).
         * Moi ngay co totalCount va availableCount tuy chinh.
         */
        private List<RoomAvailability> taoKho(int available1, int available2) {
            RoomAvailability day1 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn)
                    .totalCount(5).availableCount(available1).build();
            day1.setId(1L);

            RoomAvailability day2 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn.plusDays(1))
                    .totalCount(5).availableCount(available2).build();
            day2.setId(2L);

            return List.of(day1, day2);
        }

        @Test
        @DisplayName("Tru 1 phong thanh cong -> available giam 1 moi ngay")
        void truKhoThanhCong() {
            List<RoomAvailability> rows = taoKho(3, 3);  // Con 3 phong moi ngay

            // lockForUpdate tra ve danh sach co 2 dong (dung 2 dem)
            when(availabilityRepository.lockForUpdate(10L, checkIn, checkOut)).thenReturn(rows);

            availabilityService.reserve(10L, checkIn, checkOut, 1);

            // Kiem tra: available giam tu 3 -> 2 cho ca 2 ngay
            assertThat(rows.get(0).getAvailableCount()).isEqualTo(2);
            assertThat(rows.get(1).getAvailableCount()).isEqualTo(2);

            // Kiem tra: du lieu duoc luu lai
            verify(availabilityRepository).saveAll(rows);
        }

        @Test
        @DisplayName("Het phong o 1 trong cac ngay -> nem OutOfStockException, KHONG tru gi ca")
        void truKhoThatBai_HetPhongMotNgay() {
            // Ngay 1: con 1 phong, Ngay 2: het phong (0)
            List<RoomAvailability> rows = taoKho(1, 0);

            when(availabilityRepository.lockForUpdate(10L, checkIn, checkOut)).thenReturn(rows);

            assertThatThrownBy(() -> availabilityService.reserve(10L, checkIn, checkOut, 1))
                    .isInstanceOf(OutOfStockException.class);

            // KHONG duoc luu bat ky thay doi nao (rollback)
            // (Trong thuc te, vi throw exception nen @Transactional se rollback)
        }

        @Test
        @DisplayName("Thieu du lieu availability (chua sync) -> coi nhu het phong")
        void truKhoThatBai_ThieuDuLieu() {
            // Ky vong 2 ngay nhung chi co 1 dong -> du lieu chua duoc sync day du
            RoomAvailability day1 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn)
                    .totalCount(5).availableCount(3).build();
            day1.setId(1L);

            when(availabilityRepository.lockForUpdate(10L, checkIn, checkOut))
                    .thenReturn(List.of(day1));  // Chi 1 dong, thieu 1 ngay

            assertThatThrownBy(() -> availabilityService.reserve(10L, checkIn, checkOut, 1))
                    .isInstanceOf(OutOfStockException.class);
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: HOAN KHO (release)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("release() - Hoan kho phong")
    class ReleaseTests {

        @Test
        @DisplayName("Hoan 1 phong -> available tang 1, khong vuot qua totalCount")
        void hoanKhoThanhCong() {
            RoomAvailability day1 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn)
                    .totalCount(5).availableCount(3).build();  // 3/5 trong
            day1.setId(1L);

            RoomAvailability day2 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn.plusDays(1))
                    .totalCount(5).availableCount(5).build();  // 5/5 trong (da day)
            day2.setId(2L);

            when(availabilityRepository.lockForUpdate(10L, checkIn, checkOut))
                    .thenReturn(List.of(day1, day2));

            availabilityService.release(10L, checkIn, checkOut, 1);

            // Ngay 1: 3 + 1 = 4 (binh thuong)
            assertThat(day1.getAvailableCount()).isEqualTo(4);

            // Ngay 2: 5 + 1 = 6, NHUNG totalCount = 5
            // -> Math.min(5, 6) = 5 (khong vuot qua tong so phong)
            assertThat(day2.getAvailableCount()).isEqualTo(5);

            verify(availabilityRepository).saveAll(any());
        }

        @Test
        @DisplayName("BUG-003: Hoan kho booking co checkIn o qua khu (qua nua dem) -> chi hoan tu hom nay, khong nem loi")
        void hoanKhoQuaNuaDem_KhongLoi() {
            LocalDate today = LocalDate.now(AvailabilityService.BUSINESS_ZONE);
            LocalDate yesterday = today.minusDays(1);
            LocalDate tomorrow = today.plusDays(1);

            RoomAvailability todayRow = RoomAvailability.builder()
                    .roomType(roomType).date(today)
                    .totalCount(5).availableCount(2).build();

            when(availabilityRepository.lockForUpdate(10L, today, tomorrow))
                    .thenReturn(List.of(todayRow));

            availabilityService.release(10L, yesterday, tomorrow, 1);

            assertThat(todayRow.getAvailableCount()).isEqualTo(3);
            verify(availabilityRepository).saveAll(any());
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: TIM KIEM PHONG TRONG (search)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("search() - Tim phong trong")
    class SearchTests {

        @Test
        @DisplayName("RoomType du phong moi ngay va du occupancy -> xuat hien trong ket qua")
        void timThay() {
            RoomAvailability day1 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn)
                    .totalCount(5).availableCount(3).build();
            RoomAvailability day2 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn.plusDays(1))
                    .totalCount(5).availableCount(2).build();

            when(roomTypeRepository.findByHotelId(1L)).thenReturn(List.of(roomType));
            when(availabilityRepository.findByRoomTypeIdInAndDateBetweenOrderByDate(
                    List.of(10L), checkIn, checkOut.minusDays(1)))
                    .thenReturn(List.of(day1, day2));

            var results = availabilityService.search(1L, checkIn, checkOut, 2, 1);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).roomTypeName()).isEqualTo("Suite");
            assertThat(results.get(0).minAvailableRooms()).isEqualTo(2);  // min(3, 2) = 2
            assertThat(results.get(0).totalPrice()).isEqualByComparingTo("1600000");
        }

        @Test
        @DisplayName("BUG-004/005: Loai phong bi dong ban -> van hien thi trong ket qua voi availableRooms=0 (Het phong)")
        void loaiPhongBiDongBan_HienThiHetPhong() {
            roomType.setActive(false);
            when(roomTypeRepository.findByHotelId(1L)).thenReturn(List.of(roomType));
            when(availabilityRepository.findByRoomTypeIdInAndDateBetweenOrderByDate(
                    List.of(10L), checkIn, checkOut.minusDays(1)))
                    .thenReturn(List.of());

            var results = availabilityService.search(1L, checkIn, checkOut, 2, 1);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).minAvailableRooms()).isEqualTo(0);
        }

        @Test
        @DisplayName("BUG-013: Tim nhieu phong (rooms=2) -> tong gia nhan voi so phong")
        void timNhieuPhong_TongGiaNhanSoPhong() {
            RoomAvailability day1 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn).totalCount(5).availableCount(4).build();
            RoomAvailability day2 = RoomAvailability.builder()
                    .roomType(roomType).date(checkIn.plusDays(1)).totalCount(5).availableCount(4).build();

            when(roomTypeRepository.findByHotelId(1L)).thenReturn(List.of(roomType));
            when(availabilityRepository.findByRoomTypeIdInAndDateBetweenOrderByDate(
                    List.of(10L), checkIn, checkOut.minusDays(1)))
                    .thenReturn(List.of(day1, day2));

            var results = availabilityService.search(1L, checkIn, checkOut, 4, 2);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).totalPrice()).isEqualByComparingTo("3200000"); // 800k * 2 dem * 2 phong
        }

        @Test
        @DisplayName("So khach > maxOccupancy * rooms -> khong xuat hien (bi filter)")
        void khongTimThay_SoKhachVuotMax() {
            when(roomTypeRepository.findByHotelId(1L)).thenReturn(List.of(roomType));

            // maxOccupancy = 3, nhung tim voi 5 khach, 1 phong
            var results = availabilityService.search(1L, checkIn, checkOut, 5, 1);

            assertThat(results).isEmpty();
        }
    }
}
