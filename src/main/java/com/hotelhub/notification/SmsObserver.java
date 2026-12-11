package com.hotelhub.notification;

import java.io.PrintStream;

public final class SmsObserver implements BookingObserver {
    private final PrintStream out;

    public SmsObserver(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onEvent(BookingEvent event) {
        event.guest().phoneNumber().ifPresent(phone -> out.println("[SMS] To " + phone + " | " + event.description()));
    }
}
