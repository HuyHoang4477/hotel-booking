package com.hotel.booking.admin.service;

import com.hotel.booking.admin.dto.CreateStaffRequest;
import com.hotel.booking.admin.dto.UserResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Quan ly user cho Admin: tao STAFF, lock/unlock, gan hotel.
 */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HotelRepository hotelRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(UserRepository userRepository, RoleRepository roleRepository,
                            HotelRepository hotelRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.hotelRepository = hotelRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<User> findAll(RoleName roleFilter) {
        if (roleFilter != null) {
            return userRepository.findByRoleName(roleFilter);
        }
        return userRepository.findAllWithDetails();
    }

    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    /**
     * Admin tao tai khoan STAFF truc tiep - khong can OTP verify.
     * Tai khoan duoc tao voi status ACTIVE ngay.
     */
    @Transactional
    public User createStaff(CreateStaffRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException(normalizedEmail);
        }

        Role staffRole = roleRepository.findByName(RoleName.ROLE_STAFF)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "ROLE_STAFF"));

        Hotel hotel = hotelRepository.findById(request.getAssignedHotelId())
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", request.getAssignedHotelId()));

        String phone = request.getPhone();
        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(phone == null || phone.isBlank() ? null : phone.trim())
                .status(UserStatus.ACTIVE)
                .role(staffRole)
                .assignedHotel(hotel)
                .build();

        return userRepository.save(user);
    }

    @Transactional
    public User toggleLock(Long userId) {
        return toggleLock(userId, null);
    }

    @Transactional
    public User toggleLock(Long userId, Long currentAdminId) {
        if (currentAdminId != null && currentAdminId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khong the tu khoa tai khoan cua chinh minh");
        }
        User user = findById(userId);
        if (user.getStatus() == UserStatus.LOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        } else {
            user.setStatus(UserStatus.LOCKED);
        }
        return userRepository.save(user);
    }

    @Transactional
    public User assignHotel(Long userId, Long hotelId) {
        User user = findById(userId);
        if (user.getRole() != null && user.getRole().getName() != RoleName.ROLE_STAFF) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chi duoc gan khach san cho tai khoan STAFF");
        }
        if (hotelId == null) {
            user.setAssignedHotel(null);
        } else {
            Hotel hotel = hotelRepository.findById(hotelId)
                    .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
            user.setAssignedHotel(hotel);
        }
        return userRepository.save(user);
    }
}
