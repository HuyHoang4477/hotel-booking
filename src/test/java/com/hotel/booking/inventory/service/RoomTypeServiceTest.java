package com.hotel.booking.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.availability.service.AvailabilityService;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.entity.RoomType;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoomTypeServiceTest {

    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private HotelService hotelService;
    @Mock private AvailabilityService availabilityService;

    @InjectMocks private RoomTypeService roomTypeService;

    private RoomType roomType;

    @BeforeEach
    void setUp() {
        Hotel hotel = Hotel.builder().name("LuxStay").address("Hanoi").active(true).build();
        hotel.setId(1L);
        roomType = RoomType.builder()
                .hotel(hotel)
                .name("Deluxe")
                .standardOccupancy(2)
                .maxOccupancy(3)
                .basePricePerNight(new BigDecimal("1200000"))
                .active(true)
                .build();
        roomType.setId(10L);
    }

    @Test
    @DisplayName("BUG-004: delete() khong hard-delete ma dat active=false de hien thi 'Het phong'")
    void delete_MarksInactiveWithoutHardDeleting() {
        when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
        when(roomTypeRepository.save(any(RoomType.class))).thenAnswer(inv -> inv.getArgument(0));

        roomTypeService.delete(10L);

        assertThat(roomType.isActive()).isFalse();
        verify(roomTypeRepository).save(roomType);
        verify(roomTypeRepository, never()).delete(any());
    }

    @Test
    @DisplayName("toggleActive() chuyen doi qua lai trang thai mo ban / het phong")
    void toggleActive_FlipsStatus() {
        when(roomTypeRepository.findById(10L)).thenReturn(Optional.of(roomType));
        when(roomTypeRepository.save(any(RoomType.class))).thenAnswer(inv -> inv.getArgument(0));

        RoomType closed = roomTypeService.toggleActive(10L);
        assertThat(closed.isActive()).isFalse();

        RoomType reopened = roomTypeService.toggleActive(10L);
        assertThat(reopened.isActive()).isTrue();
    }
}
