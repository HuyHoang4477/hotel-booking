package com.hotel.booking.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Admin tao tai khoan STAFF truc tiep (khong can OTP verify).
 * Khac voi RegisterRequest cua Guest vi Admin chi dinh role va assignedHotelId.
 */
@Getter
@Setter
public class CreateStaffRequest {

    @NotBlank(message = "Ho ten khong duoc de trong")
    @Size(max = 150)
    private String fullName;

    @NotBlank(message = "Email khong duoc de trong")
    @Email(message = "Email khong hop le")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Mat khau khong duoc de trong")
    @Size(min = 6, max = 100, message = "Mat khau phai tu 6 den 100 ky tu")
    private String password;

    @Pattern(regexp = "^$|^[0-9+ ]{8,15}$", message = "So dien thoai khong hop le")
    private String phone;

    @NotNull(message = "assignedHotelId khong duoc de trong")
    private Long assignedHotelId;
}
