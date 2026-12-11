package com.hotelhub.notification;

import java.io.PrintStream;

public final class EmailObserver implements BookingObserver {
    private final PrintStream out;

    public EmailObserver(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onEvent(BookingEvent event) {
        out.println("[Email] To " + event.guest().email() + " | " + event.description());
    }
}
