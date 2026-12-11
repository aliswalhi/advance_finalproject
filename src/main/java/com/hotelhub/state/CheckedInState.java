package com.hotelhub.state;

import com.hotelhub.model.BookingStatus;

public final class CheckedInState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.CHECKED_IN;
    }

    @Override
    public BookingState checkOut() {
        return new CheckedOutState();
    }

    @Override
    public boolean countsInReport() {
        return true;
    }
}
