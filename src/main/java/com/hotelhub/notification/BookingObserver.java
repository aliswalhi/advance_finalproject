package com.hotelhub.notification;

public interface BookingObserver {
    void onEvent(BookingEvent event);
}
