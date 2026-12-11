package com.hotelhub.state;

import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.model.Booking;
import com.hotelhub.model.BookingStatus;
import java.time.LocalDate;

public interface BookingState {
    BookingStatus status();

    default BookingState pay() {
        throw invalid("pay");
    }

    default BookingState checkIn(Booking booking, LocalDate today) {
        throw invalid("check in");
    }

    default BookingState checkOut() {
        throw invalid("check out");
    }

    default BookingState cancel() {
        throw invalid("cancel");
    }

    default BookingState markNoShow(Booking booking, LocalDate today) {
        throw invalid("mark no-show");
    }

    default boolean countsInReport() {
        return false;
    }

    default boolean reservesDates() {
        return countsInReport();
    }

    default boolean refundsOnCancel() {
        return false;
    }

    private InvalidStateTransitionException invalid(String action) {
        return new InvalidStateTransitionException("Cannot " + action + " while booking is " + status() + ".");
    }
}
