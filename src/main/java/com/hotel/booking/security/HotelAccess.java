package com.hotel.booking.security;

import com.hotel.booking.booking.entity.Booking;
import com.hotel.booking.booking.repository.BookingRepository;
import com.hotel.booking.inventory.repository.RoomRepository;
import com.hotel.booking.inventory.repository.RoomTypeRepository;
import com.hotel.booking.user.entity.RoleName;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("hotelAccess")
@Transactional(readOnly = true)
public class HotelAccess {
    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final RoomTypeRepository roomTypes;
    public HotelAccess(BookingRepository bookings, RoomRepository rooms, RoomTypeRepository roomTypes) {
        this.bookings = bookings; this.rooms = rooms; this.roomTypes = roomTypes;
    }
    private boolean hotel(CustomUserPrincipal p, Long hotelId) {
        return p.getUser().getRole().getName() == RoleName.ROLE_ADMIN ||
                (p.getUser().getRole().getName() == RoleName.ROLE_STAFF &&
                 p.getUser().getAssignedHotel() != null && p.getUser().getAssignedHotel().getId().equals(hotelId));
    }
    public boolean booking(CustomUserPrincipal p, Long id) {
        return bookings.findById(id).map(booking -> canAccessBooking(p, booking)).orElse(false);
    }

    public boolean canAccessBooking(CustomUserPrincipal principal, Booking booking) {
        if (principal.getUser().getRole().getName() == RoleName.ROLE_GUEST) {
            return booking.getUser().getId().equals(principal.getUserId());
        }
        return hotel(principal, booking.getRoomType().getHotel().getId());
    }
    public boolean room(CustomUserPrincipal p, Long id) {
        return rooms.findById(id).map(r -> hotel(p, r.getRoomType().getHotel().getId())).orElse(false);
    }
    public boolean roomType(CustomUserPrincipal p, Long id) {
        return roomTypes.findById(id).map(r -> hotel(p, r.getHotel().getId())).orElse(false);
    }
}
