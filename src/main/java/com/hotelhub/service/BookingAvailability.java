package com.hotelhub.service;

import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.model.Booking;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Room;
import com.hotelhub.model.RoomStatus;
import com.hotelhub.repository.BookingRepository;

public final class BookingAvailability {
    private final BookingRepository bookings;

    public BookingAvailability(BookingRepository bookings) {
        this.bookings = bookings;
    }

    public void requireAvailable(Room room, DateRange dates, String excludedBookingId) {
        if (room.status() == RoomStatus.MAINTENANCE) {
            throw new RoomNotAvailableException("Room " + room.number() + " is under maintenance.");
        }
        for (Booking booking : bookings.findAll()) {
            if (!booking.id().equals(excludedBookingId) && booking.reservesDates()
                    && booking.room().number().equals(room.number()) && booking.dates().overlaps(dates)) {
                throw new RoomNotAvailableException("Room " + room.number() + " is already booked for those dates.");
            }
        }
    }
}
