package com.hotelhub.notification;

import java.util.List;

public final class BookingEventPublisher {
    private final List<BookingObserver> observers;

    public BookingEventPublisher(List<BookingObserver> observers) {
        this.observers = List.copyOf(observers);
    }

    public void publish(BookingEvent event) {
        for (BookingObserver observer : observers) {
            observer.onEvent(event);
        }
    }
}
