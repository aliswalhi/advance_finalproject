package com.hotelhub.state;

import com.hotelhub.model.BookingStatus;

public final class NoShowState implements BookingState {
    @Override
    public BookingStatus status() {
        return BookingStatus.NO_SHOW;
    }
}
