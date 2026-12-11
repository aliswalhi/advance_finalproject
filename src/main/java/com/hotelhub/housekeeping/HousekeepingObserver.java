package com.hotelhub.housekeeping;

import com.hotelhub.notification.BookingEvent;
import com.hotelhub.notification.BookingObserver;

public final class HousekeepingObserver implements BookingObserver {
    private final HousekeepingService housekeeping;

    public HousekeepingObserver(HousekeepingService housekeeping) {
        this.housekeeping = housekeeping;
    }

    @Override
    public void onEvent(BookingEvent event) {
        if (event.kind() == BookingEvent.Kind.CHECKOUT) {
            housekeeping.createTask(event.bookingId(), event.room());
        }
    }
}
