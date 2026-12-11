package com.hotelhub.command;

import com.hotelhub.model.Booking;
import com.hotelhub.service.BookingService;

public final class CheckOutCommand extends BookingChangeCommand {
    public CheckOutCommand(BookingService service, String bookingId) {
        super(service, bookingId, "check out");
    }

    @Override
    protected void apply() {
        service.checkOut(bookingId);
    }

    @Override
    protected void reverse(Booking.Snapshot before, Booking.Snapshot after) {
        service.undoCheckOut(bookingId, before, after);
    }
}
