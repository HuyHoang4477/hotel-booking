package com.hotel.booking.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OtpVerifyRequest {

    @NotBlank
    @Email(message = "Email khong dung dinh dang")
    private String email;

    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "OTP phai gom 6 chu so")
    private String otpCode;
}