package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class OtpResendCooldownException extends ApiException {
    public OtpResendCooldownException(long secondsRemaining) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Vui long doi " + secondsRemaining + " giay truoc khi yeu cau gui lai OTP");
    }
}
