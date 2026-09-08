package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class OtpMaxAttemptsExceededException extends  ApiException {
    public OtpMaxAttemptsExceededException() {
        super(HttpStatus.BAD_REQUEST, "Ban da nhap sai OTP qua so lan cho phep, vui long yeu cau gui lai ma moi");
    }
}
