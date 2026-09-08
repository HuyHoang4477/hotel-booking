package com.hotel.booking.booking.entity;

public enum BookingStatus {
    /** Vua Hold, dang cho thanh toan trong 10 phut */
    PENDING_PAYMENT,
    /** Thanh toan thanh cong */
    CONFIRMED,
    /** Khach da nhan phong */
    CHECKED_IN,
    /** Khach da tra phong */
    CHECKED_OUT,
    /** Bi huy boi khach/staff */
    CANCELLED,
    /** Het han giu cho (10 phut) ma khong thanh toan */
    EXPIRED
}