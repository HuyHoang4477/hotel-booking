package com.hotel.booking.common.exception;

import org.springframework.http.HttpStatus;
import java.time.LocalDate;

public class OutOfStockException extends ApiException {
    public OutOfStockException(Long roomTypeId, LocalDate date) {
        super(HttpStatus.CONFLICT,
                "Het phong loai " + roomTypeId + " vao ngay " + date + ", vui long chon ngay/loai phong khac");
    }
}