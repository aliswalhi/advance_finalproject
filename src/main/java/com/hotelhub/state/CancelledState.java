package com.hotelhub.state;

import com.hotelhub.model.BookingStatus;

public final class CancelledState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.CANCELLED;
    }
}
