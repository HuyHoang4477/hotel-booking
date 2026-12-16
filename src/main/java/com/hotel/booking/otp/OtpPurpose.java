package com.hotel.booking.otp;

/**
 * Cac "purpose" cua OTP - cho phep tai su dung OtpService cho nhieu muc
 * dich khac nhau (dang ky, xac thuc huy booking gia tri lon o buoc sau...)
 * ma khong dung chung 1 namespace key trong Redis.
 */
public final class OtpPurpose {
    public static final String REGISTER = "register";
    public static final String PASSWORD_RESET = "password_reset";

    private OtpPurpose() {}
}
