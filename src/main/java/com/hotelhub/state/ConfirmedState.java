package com.hotelhub.state;

import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.model.Booking;
import com.hotelhub.model.BookingStatus;
import com.hotelhub.model.RoomStatus;
import java.time.LocalDate;

public final class ConfirmedState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.CONFIRMED;
    }

    @Override
    public BookingState checkIn(Booking booking, LocalDate today) {
        if (!today.equals(booking.dates().checkIn())) {
            throw new InvalidStateTransitionException("Check-in is only allowed on " + booking.dates().checkIn() + ".");
        }
        if (booking.room().status() != RoomStatus.AVAILABLE) {
            throw new RoomNotAvailableException("Room " + booking.room().number() + " is " + booking.room().status()
                    + ". It must be AVAILABLE before check-in.");
        }
        return new CheckedInState();
    }

    @Override
    public BookingState cancel() {
        return new CancelledState();
    }

    @Override
    public BookingState markNoShow(Booking booking, LocalDate today) {
        if (today.isBefore(booking.dates().checkIn())) {
            throw new InvalidStateTransitionException("No-show is only allowed on or after check-in day.");
        }
        return new NoShowState();
    }

    @Override
    public boolean countsInReport() {
        return true;
    }

    @Override
    public boolean refundsOnCancel() {
        return true;
    }
}
