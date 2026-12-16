package com.hotel.booking.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.HotelImage;
import com.hotel.booking.inventory.repository.HotelRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * ===================================================================
 *   UNIT TEST cho HotelService
 * ===================================================================
 *
 *  HotelService quan ly CRUD khach san:
 *  - findAll()  = Lay danh sach tat ca khach san (kem anh)
 *  - findById() = Lay chi tiet 1 khach san
 *
 *  Test nay tuong doi don gian vi logic khong phuc tap. Nhung no minh
 *  hoa CACH VIET TEST CHO SERVICE don gian - intern co the tham khao.
 * ===================================================================
 */
@ExtendWith(MockitoExtension.class)
class HotelServiceTest {

    @Mock private HotelRepository hotelRepository;

    @InjectMocks private HotelService hotelService;

    private Hotel hotel1;
    private Hotel hotel2;

    @BeforeEach
    void setUp() {
        hotel1 = Hotel.builder()
                .name("Vinpearl Resort Da Nang")
                .address("23 Truong Sa, Ngu Hanh Son, Da Nang")
                .phone("0236 3968 888")
                .active(true)
                .build();
        hotel1.setId(1L);

        hotel2 = Hotel.builder()
                .name("JW Marriott Phu Quoc")
                .address("Bai Khem, An Thoi, Phu Quoc")
                .phone("0297 3779 999")
                .active(true)
                .build();
        hotel2.setId(2L);
    }

    @Nested
    @DisplayName("findAll() - Lay danh sach khach san")
    class FindAllTests {

        @Test
        @DisplayName("Co 2 khach san -> tra ve danh sach 2 khach san")
        void findAll_Co2KhachSan() {
            when(hotelRepository.findAllWithImages()).thenReturn(List.of(hotel1, hotel2));

            List<Hotel> result = hotelService.findAll();

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getName()).isEqualTo("Vinpearl Resort Da Nang");
            assertThat(result.get(1).getName()).isEqualTo("JW Marriott Phu Quoc");
        }

        @Test
        @DisplayName("Khong co khach san nao -> tra ve danh sach rong")
        void findAll_KhongCo() {
            when(hotelRepository.findAllWithImages()).thenReturn(List.of());

            List<Hotel> result = hotelService.findAll();

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("findById() - Tim khach san theo ID")
    class FindByIdTests {

        @Test
        @DisplayName("ID ton tai -> tra ve khach san dung")
        void findById_TonTai() {
            when(hotelRepository.findByIdWithImages(1L)).thenReturn(Optional.of(hotel1));

            Hotel result = hotelService.findById(1L);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Vinpearl Resort Da Nang");
            assertThat(result.getAddress()).contains("Da Nang");
        }

        @Test
        @DisplayName("ID khong ton tai -> nem ResourceNotFoundException")
        void findById_KhongTonTai() {
            when(hotelRepository.findByIdWithImages(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> hotelService.findById(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("BUG-005: toggleActive() khoa va mo khoa khach san (khong xoa)")
        void toggleActive_KhoaVaMoKhoa() {
            when(hotelRepository.findByIdWithImages(1L)).thenReturn(Optional.of(hotel1));
            when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> inv.getArgument(0));

            Hotel locked = hotelService.toggleActive(1L);
            assertThat(locked.getActive()).isFalse();

            Hotel unlocked = hotelService.toggleActive(1L);
            assertThat(unlocked.getActive()).isTrue();
        }
    }
}
