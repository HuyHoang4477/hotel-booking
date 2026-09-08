package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;

/** Nem ra khi Redis lock cho biet user nay dang co 1 request Hold khac cho cung slot chua xu ly xong. */
public class DuplicateHoldRequestException extends ApiException {
    public DuplicateHoldRequestException() {
        super(HttpStatus.CONFLICT, "Ban dang co 1 yeu cau giu phong khac cho cung khoang ngay nay, vui long doi giay lat");
    }
}