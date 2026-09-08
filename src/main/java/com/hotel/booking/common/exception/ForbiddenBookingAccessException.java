package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenBookingAccessException extends ApiException {
    public ForbiddenBookingAccessException() {
        super(HttpStatus.FORBIDDEN, "Ban khong co quyen xem/thao tac booking nay");
    }
}