package com.hotel.booking.common.exception;


import org.springframework.http.HttpStatus;

public class OtpExpiredException extends ApiException {
    public OtpExpiredException() {
        super(HttpStatus.BAD_REQUEST, "Ma OTP khong ton tai hoac da het han, vui long yeu cau gui lai");
    }
}
