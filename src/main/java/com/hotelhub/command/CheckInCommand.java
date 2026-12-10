package com.hotelhub.command;

import com.hotelhub.model.Booking;
import com.hotelhub.service.BookingService;

public final class CheckInCommand extends BookingChangeCommand {
    public CheckInCommand(BookingService service, String bookingId) {
        super(service, bookingId, "check in");
    }

    @Override
    protected void apply() {
        service.checkIn(bookingId);
    }

    @Override
    protected void reverse(Booking.Snapshot before, Booking.Snapshot after) {
        service.undoCheckIn(bookingId, before, after);
    }
}
