package com.hotel.booking.auth;

import com.hotel.booking.security.*;
import com.hotel.booking.user.entity.*;
import com.hotel.booking.inventory.entity.*;
import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.booking.service.BookingService;
import com.hotel.booking.common.exception.ForbiddenBookingAccessException;
import com.hotel.booking.inventory.repository.*;
import com.hotel.booking.payment.entity.Payment;
import com.hotel.booking.payment.repository.PaymentRepository;
import com.hotel.booking.payment.repository.PaymentTransactionLogRepository;
import com.hotel.booking.payment.service.PaymentService;
import com.hotel.booking.payment.service.VNPayGatewayService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class SecurityRegressionTest {
    private User staff() {
        Role role = new Role(); role.setName(RoleName.ROLE_STAFF);
        Hotel hotel = new Hotel(); hotel.setId(1L);
        User user = User.builder().email("staff@test.local").role(role).status(UserStatus.ACTIVE).assignedHotel(hotel).build();
        user.setId(7L); return user;
    }

    @Test
    void staffCannotAccessAnotherHotelsBooking() {
        var bookings = mock(BookingRepository.class);
        var access = new HotelAccess(bookings, mock(RoomRepository.class), mock(RoomTypeRepository.class));
        Hotel hotel = new Hotel(); hotel.setId(2L);
        Booking booking = Booking.builder().roomType(RoomType.builder().hotel(hotel).build()).build();
        when(bookings.findById(9L)).thenReturn(Optional.of(booking));
        assertThat(access.booking(new CustomUserPrincipal(staff()), 9L)).isFalse();
        hotel.setId(1L);
        assertThat(access.booking(new CustomUserPrincipal(staff()), 9L)).isTrue();
    }

    @Test
    void staffCanOnlyViewPaymentsForAssignedHotel() {
        var payments = mock(PaymentRepository.class);
        var access = new HotelAccess(mock(BookingRepository.class), mock(RoomRepository.class), mock(RoomTypeRepository.class));
        var service = new PaymentService(payments, mock(PaymentTransactionLogRepository.class),
                mock(BookingService.class), access, mock(VNPayGatewayService.class),
                mock(ApplicationEventPublisher.class), mock(PlatformTransactionManager.class));
        Hotel otherHotel = new Hotel();
        otherHotel.setId(2L);
        Booking booking = Booking.builder().roomType(RoomType.builder().hotel(otherHotel).build()).build();
        Payment payment = Payment.builder().booking(booking).build();
        when(payments.findById(9L)).thenReturn(Optional.of(payment));
        var principal = new CustomUserPrincipal(staff());

        assertThatThrownBy(() -> service.getById(9L, principal))
                .isInstanceOf(ForbiddenBookingAccessException.class);
        otherHotel.setId(1L);
        assertThat(service.getById(9L, principal)).isSameAs(payment);
    }

    @Test
    void lockedUserWithValidTokenRemainsUnauthenticated() throws Exception {
        var tokens = mock(JwtTokenProvider.class);
        var users = mock(CustomUserDetailsService.class);
        User user = staff(); user.setStatus(UserStatus.LOCKED);
        when(tokens.parseAndValidate("valid", "ACCESS"))
                .thenReturn(new JwtTokenProvider.JwtPrincipal(7L, user.getEmail(), "ROLE_STAFF"));
        when(users.loadUserByUsername(user.getEmail())).thenReturn(new CustomUserPrincipal(user));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid");
        SecurityContextHolder.clearContext();
        try {
            new JwtAuthenticationFilter(tokens, users).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        } finally { SecurityContextHolder.clearContext(); }
    }
}
