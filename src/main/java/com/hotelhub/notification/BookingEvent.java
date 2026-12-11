package com.hotelhub.notification;

import com.hotelhub.model.BookingStatus;
import com.hotelhub.model.Guest;
import com.hotelhub.model.Room;
import java.time.Instant;
import java.util.Optional;

public record BookingEvent(String bookingId, Guest guest, Room room, Optional<BookingStatus> previous,
                           BookingStatus current, Instant occurredAt, Kind kind) {
    public enum Kind {
        CHANGE, CHECKOUT
    }

    public String description() {
        return "Booking " + bookingId + ": " + previous.map(Enum::name).orElse("CREATED") + " -> " + current;
    }
}
