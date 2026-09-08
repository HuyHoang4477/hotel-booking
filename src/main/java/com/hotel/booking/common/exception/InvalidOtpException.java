package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidOtpException extends ApiException {
    public InvalidOtpException(int remainingAttempts) {
        super(HttpStatus.BAD_REQUEST, "Ma OTP khong dung, con " + remainingAttempts + " lan thu");
    }
}
