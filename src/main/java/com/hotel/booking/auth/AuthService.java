package com.hotel.booking.auth;

import com.hotel.booking.auth.dto.AuthResponse;
import com.hotel.booking.auth.dto.ChangePasswordRequest;
import com.hotel.booking.auth.dto.LoginRequest;
import com.hotel.booking.auth.dto.ProfileResponse;
import com.hotel.booking.auth.dto.RegisterRequest;
import com.hotel.booking.auth.dto.ResetPasswordRequest;
import com.hotel.booking.auth.dto.UpdateProfileRequest;
import com.hotel.booking.common.exception.AccountLockedException;
import com.hotel.booking.common.exception.AccountNotVerifiedException;
import com.hotel.booking.common.exception.EmailAlreadyExistsException;
import com.hotel.booking.common.exception.InvalidCredentialsException;
import com.hotel.booking.common.exception.InvalidTokenException;
import com.hotel.booking.common.exception.ResourceNotFoundException;
import com.hotel.booking.notification.EmailService;
import com.hotel.booking.otp.OtpPurpose;
import com.hotel.booking.otp.OtpService;
import com.hotel.booking.security.JwtTokenProvider;
import com.hotel.booking.user.entity.RoleName;
import com.hotel.booking.user.entity.User;
import com.hotel.booking.user.entity.UserStatus;
import com.hotel.booking.user.repository.RoleRepository;
import com.hotel.booking.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final EmailService emailService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, OtpService otpService,
                       EmailService emailService, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.emailService = emailService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User existingUser = userRepository.findByEmail(email).orElse(null);

        if (existingUser != null && existingUser.getStatus() != UserStatus.UNVERIFIED) {
            throw new EmailAlreadyExistsException(email);
        }

        var guestRole = roleRepository.findByName(RoleName.ROLE_GUEST)
                .orElseThrow(() -> new IllegalStateException("Chua seed ROLE_GUEST trong DB"));

        User user = existingUser != null ? existingUser : User.builder()
                .email(email)
                .status(UserStatus.UNVERIFIED)
                .build();

        user.setFullName(request.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setStatus(UserStatus.UNVERIFIED);
        user.setRole(guestRole);
        userRepository.save(user);

        sendRegistrationOtp(user);
    }

    /** Gui lai OTP dang ky (co rate-limit trong OtpService) */
    public void resendOtp(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new); // khong lo thong tin email co ton tai hay khong

        if (user.getStatus() != UserStatus.UNVERIFIED) {
            // Tai khoan da active roi thi khong can OTP nua - tra loi trung lap co chu dich
            return;
        }
        sendRegistrationOtp(user);
    }

    private void sendRegistrationOtp(User user) {
        String code = otpService.generate(OtpPurpose.REGISTER, user.getEmail());
        emailService.sendOtpEmail(user.getEmail(), user.getFullName(), code);
    }

    @Transactional
    public void verifyRegistrationOtp(String rawEmail, String otpCode) {
        String email = rawEmail.trim().toLowerCase();
        otpService.verify(OtpPurpose.REGISTER, email, otpCode); // throw neu sai/het han

        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        if (user.getStatus() == UserStatus.UNVERIFIED) {
            throw new AccountNotVerifiedException();
        }
        if (user.getStatus() == UserStatus.LOCKED) {
            throw new AccountLockedException();
        }

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(String refreshToken) {
        var principal = jwtTokenProvider.parseAndValidate(refreshToken, "REFRESH");
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> new InvalidTokenException("Tai khoan khong ton tai"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidTokenException("Tai khoan khong o trang thai hoat dong");
        }

        return buildAuthResponse(user);
    }

    /**
     * Gui ma OTP dat lai mat khau. Khong tiet lo email co ton tai hay khong
     * (chong email enumeration): chi gui khi tai khoan ton tai va dang ACTIVE.
     */
    public void forgotPassword(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            return;
        }
        String code = otpService.generate(OtpPurpose.PASSWORD_RESET, user.getEmail());
        emailService.sendPasswordResetOtpEmail(user.getEmail(), user.getFullName(), code);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        otpService.verify(OtpPurpose.PASSWORD_RESET, email, request.getOtpCode());

        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);
        if (user.getStatus() == UserStatus.LOCKED) {
            throw new AccountLockedException();
        }
        if (user.getStatus() == UserStatus.UNVERIFIED) {
            throw new AccountNotVerifiedException();
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return ProfileResponse.from(user);
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setFullName(request.getFullName().trim());
        String phone = request.getPhone();
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        return ProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Mat khau hien tai khong dung");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String roleName = user.getRole().getName().name();
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roleName);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getEmail(), roleName);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(roleName)
                .assignedHotelId(user.getAssignedHotel() != null ? user.getAssignedHotel().getId() : null)
                .build();
    }
}