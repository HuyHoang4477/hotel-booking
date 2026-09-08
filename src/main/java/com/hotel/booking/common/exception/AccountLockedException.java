package com.hotel.booking.common.exception;


import org.springframework.http.HttpStatus;

public class AccountLockedException extends ApiException {
    public AccountLockedException() {
        super(HttpStatus.FORBIDDEN, "Tai khoan da bi khoa");
    }
}
