package com.hotel.booking.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HoldBookingRequest {

    @NotNull(message = "roomTypeId khong duoc de trong")
    private Long roomTypeId;

    @NotNull
    @FutureOrPresent(message = "checkIn khong duoc o qua khu")
    private LocalDate checkIn;

    @NotNull
    @Future(message = "checkOut phai o tuong lai")
    private LocalDate checkOut;

    @NotNull
    @Min(value = 1, message = "guestCount phai >= 1")
    @Max(value = 20, message = "guestCount toi da 20")
    private Integer guestCount;

    @Min(value = 1, message = "roomCount phai >= 1")
    @Max(value = 10, message = "roomCount toi da 10")
    private Integer roomCount = 1;
}