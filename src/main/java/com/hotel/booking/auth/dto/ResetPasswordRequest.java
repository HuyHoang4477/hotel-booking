package com.hotel.booking.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {

    @NotBlank(message = "Email khong duoc de trong")
    @Email(message = "Email khong dung dinh dang")
    private String email;

    @NotBlank(message = "Ma OTP khong duoc de trong")
    @Pattern(regexp = "^\\d{6}$", message = "OTP phai gom 6 chu so")
    private String otpCode;

    @NotBlank(message = "Mat khau moi khong duoc de trong")
    @Size(min = 8, max = 100, message = "Mat khau moi phai tu 8 ky tu tro len")
    private String newPassword;
}
