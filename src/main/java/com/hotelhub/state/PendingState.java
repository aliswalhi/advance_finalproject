package com.hotelhub.state;

import com.hotelhub.model.BookingStatus;

public final class PendingState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.PENDING;
    }

    @Override
    public BookingState pay() {
        return new ConfirmedState();
    }

    @Override
    public BookingState cancel() {
        return new CancelledState();
    }

    @Override
    public boolean reservesDates() {
        return true;
    }
}
