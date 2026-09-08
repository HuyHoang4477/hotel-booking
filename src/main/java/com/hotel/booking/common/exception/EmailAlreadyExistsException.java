package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends ApiException{
    public EmailAlreadyExistsException(String email) {
        super(HttpStatus.CONFLICT, "Email da duoc dang ky: " + email);
    }
}
