package com.hotel.booking.common.exception;


import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends ApiException{
    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Email hoac mat khau khong dung");
    }

    public InvalidCredentialsException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
