package com.hotelhub.command;

import com.hotelhub.model.Booking;
import com.hotelhub.model.Money;
import com.hotelhub.service.BookingService;

public final class CancelBookingCommand extends BookingChangeCommand {
    private Money refund = Money.ZERO;

    public CancelBookingCommand(BookingService service, String bookingId) {
        super(service, bookingId, "cancel");
    }

    @Override
    protected void apply() {
        refund = service.cancel(bookingId);
    }

    @Override
    protected void reverse(Booking.Snapshot before, Booking.Snapshot after) {
        service.undoCancel(bookingId, before, after);
    }

    public Money refund() {
        return refund;
    }
}
