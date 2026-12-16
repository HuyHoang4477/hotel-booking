package com.hotel.booking.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.admin.dto.CreateStaffRequest;
import com.hotel.booking.common.exception.EmailAlreadyExistsException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.inventory.entity.Hotel;
import com.hotel.booking.inventory.repository.HotelRepository;
import com.hotel.booking.user.entity.Role;
import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import com.hotel.booking.user.repository.RoleRepository;
import com.hotel.booking.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private HotelRepository hotelRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private AdminUserService adminUserService;

    private Role staffRole;
    private Hotel hotel;

    @BeforeEach
    void setUp() {
        staffRole = new Role();
        staffRole.setId(2L);
        staffRole.setName(RoleName.ROLE_STAFF);

        hotel = new Hotel();
        hotel.setId(5L);
        hotel.setName("LuxStay Da Nang");
    }

    @Test
    @DisplayName("findAll() loc theo role khi co roleFilter va lay tat ca khi null")
    void findAll_WithAndWithoutRoleFilter() {
        User u = User.builder().email("a@test.local").build();
        when(userRepository.findByRoleName(RoleName.ROLE_STAFF)).thenReturn(List.of(u));
        when(userRepository.findAllWithDetails()).thenReturn(List.of(u));

        assertThat(adminUserService.findAll(RoleName.ROLE_STAFF)).hasSize(1);
        assertThat(adminUserService.findAll(null)).hasSize(1);
        verify(userRepository).findByRoleName(RoleName.ROLE_STAFF);
        verify(userRepository).findAllWithDetails();
    }

    @Test
    @DisplayName("createStaff() thanh cong -> tao user ACTIVE voi ROLE_STAFF va assignedHotel")
    void createStaff_Success() {
        CreateStaffRequest req = new CreateStaffRequest();
        req.setFullName("  Tran Thi Staff  ");
        req.setEmail("  Staff@LuxStay.VN ");
        req.setPassword("StaffPass123");
        req.setPhone("0909123456");
        req.setAssignedHotelId(5L);

        when(userRepository.existsByEmail("staff@luxstay.vn")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STAFF)).thenReturn(Optional.of(staffRole));
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(hotel));
        when(passwordEncoder.encode("StaffPass123")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = adminUserService.createStaff(req);

        assertThat(created.getFullName()).isEqualTo("Tran Thi Staff");
        assertThat(created.getEmail()).isEqualTo("staff@luxstay.vn");
        assertThat(created.getPasswordHash()).isEqualTo("$2a$encoded");
        assertThat(created.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(created.getRole().getName()).isEqualTo(RoleName.ROLE_STAFF);
        assertThat(created.getAssignedHotel().getId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("createStaff() trung email -> nem EmailAlreadyExistsException")
    void createStaff_DuplicateEmail_Throws() {
        CreateStaffRequest req = new CreateStaffRequest();
        req.setEmail("exists@luxstay.vn");
        req.setAssignedHotelId(5L);

        when(userRepository.existsByEmail("exists@luxstay.vn")).thenReturn(true);

        assertThatThrownBy(() -> adminUserService.createStaff(req))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("toggleLock() chuyen doi qua lai giua ACTIVE va LOCKED")
    void toggleLock_TogglesBetweenActiveAndLocked() {
        User user = User.builder().status(UserStatus.ACTIVE).build();
        user.setId(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User locked = adminUserService.toggleLock(10L);
        assertThat(locked.getStatus()).isEqualTo(UserStatus.LOCKED);

        User unlocked = adminUserService.toggleLock(10L);
        assertThat(unlocked.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    @DisplayName("assignHotel() gan khach san moi va go khach san khi hotelId=null")
    void assignHotel_AssignAndUnassign() {
        User user = User.builder().status(UserStatus.ACTIVE).build();
        user.setId(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(hotelRepository.findById(5L)).thenReturn(Optional.of(hotel));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User assigned = adminUserService.assignHotel(10L, 5L);
        assertThat(assigned.getAssignedHotel()).isSameAs(hotel);

        User unassigned = adminUserService.assignHotel(10L, null);
        assertThat(unassigned.getAssignedHotel()).isNull();
    }

    @Test
    @DisplayName("assignHotel() voi hotel khong ton tai -> nem ResourceNotFoundException")
    void assignHotel_HotelNotFound_Throws() {
        User user = User.builder().status(UserStatus.ACTIVE).role(staffRole).build();
        user.setId(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(hotelRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminUserService.assignHotel(10L, 999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("BUG-017: toggleLock() chan Admin tu khoa chinh minh va assignHotel() chan non-STAFF")
    void guardrails_SelfLockAndNonStaffAssignRejected() {
        assertThatThrownBy(() -> adminUserService.toggleLock(10L, 10L))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);

        Role guestRole = new Role();
        guestRole.setName(RoleName.ROLE_GUEST);
        User guest = User.builder().status(UserStatus.ACTIVE).role(guestRole).build();
        guest.setId(20L);
        when(userRepository.findById(20L)).thenReturn(Optional.of(guest));

        assertThatThrownBy(() -> adminUserService.assignHotel(20L, 5L))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
}
