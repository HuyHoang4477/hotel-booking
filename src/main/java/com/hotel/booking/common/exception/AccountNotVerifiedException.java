package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class AccountNotVerifiedException extends ApiException {
    public AccountNotVerifiedException(){
        super(HttpStatus.FORBIDDEN, "Tai khoan chua xac thu OTP qua email");
    }
}
