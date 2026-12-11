package com.hotelhub.state;

import com.hotelhub.model.BookingStatus;

public final class CheckedOutState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.CHECKED_OUT;
    }

    @Override
    public boolean countsInReport() {
        return true;
    }
}
