package com.hotel.booking.auth;

import com.hotel.booking.auth.dto.AuthResponse;
import com.hotel.booking.auth.dto.ChangePasswordRequest;
import com.hotel.booking.auth.dto.ForgotPasswordRequest;
import com.hotel.booking.auth.dto.LoginRequest;
import com.hotel.booking.auth.dto.MessageResponse;
import com.hotel.booking.auth.dto.OtpSendRequest;
import com.hotel.booking.auth.dto.OtpVerifyRequest;
import com.hotel.booking.auth.dto.ProfileResponse;
import com.hotel.booking.auth.dto.RefreshRequest;
import com.hotel.booking.auth.dto.RegisterRequest;
import com.hotel.booking.auth.dto.ResetPasswordRequest;
import com.hotel.booking.auth.dto.UpdateProfileRequest;
import com.hotel.booking.security.CustomUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @org.springframework.web.bind.annotation.GetMapping("/me")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public SessionResponse me(@org.springframework.security.core.annotation.AuthenticationPrincipal
                             com.hotel.booking.security.CustomUserPrincipal principal) {
        var user = principal.getUser();
        return new SessionResponse(user.getId(), user.getEmail(), user.getRole().getName().name(),
                user.getAssignedHotel() == null ? null : user.getAssignedHotel().getId());
    }

    public record SessionResponse(Long userId, String email, String role, Long assignedHotelId) {}

    @PostMapping("/register")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Dang ky thanh cong, vui long kiem tra email de lay ma OTP xac thuc"));
    }

    @PostMapping("/otp/send")
    public ResponseEntity<MessageResponse> resendOtp(@Valid @RequestBody OtpSendRequest request) {
        authService.resendOtp(request.getEmail());
        return ResponseEntity.ok(new MessageResponse("Da gui lai ma OTP (neu tai khoan ton tai va chua xac thuc)"));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<MessageResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        authService.verifyRegistrationOtp(request.getEmail(), request.getOtpCode());
        return ResponseEntity.ok(new MessageResponse("Xac thuc tai khoan thanh cong, ban co the dang nhap"));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(new MessageResponse(
                "Neu email ton tai va dang hoat dong, ma OTP dat lai mat khau da duoc gui"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(new MessageResponse("Dat lai mat khau thanh cong, ban co the dang nhap"));
    }

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getUserId()));
    }

    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProfileResponse> updateProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(principal.getUserId(), request));
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MessageResponse> changePassword(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(principal.getUserId(), request);
        return ResponseEntity.ok(new MessageResponse("Doi mat khau thanh cong"));
    }
}
