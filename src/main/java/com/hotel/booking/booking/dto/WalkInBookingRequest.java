package com.hotel.booking.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO cho staff tao booking walk-in tai quay. Tuong tu HoldBookingRequest
 * nhung them guestUserId (tai khoan cua khach).
 */
@Getter
@Setter
public class WalkInBookingRequest {

    @NotNull(message = "roomTypeId khong duoc de trong")
    private Long roomTypeId;

    @NotNull(message = "checkIn khong duoc de trong")
    private LocalDate checkIn;

    @NotNull(message = "checkOut khong duoc de trong")
    private LocalDate checkOut;

    @NotNull
    @Min(value = 1, message = "guestCount phai >= 1")
    private Integer guestCount;

    @NotNull(message = "guestUserId khong duoc de trong")
    private Long guestUserId;

    /** Convert sang HoldBookingRequest de tai su dung logic trong BookingService */
    public HoldBookingRequest toHoldRequest() {
        HoldBookingRequest r = new HoldBookingRequest();
        r.setRoomTypeId(roomTypeId);
        r.setCheckIn(checkIn);
        r.setCheckOut(checkOut);
        r.setGuestCount(guestCount);
        return r;
    }
}
