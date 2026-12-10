package com.hotelhub.command;

import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.model.Booking;
import com.hotelhub.service.BookingService;

abstract class BookingChangeCommand implements Command {
    protected final BookingService service;
    protected final String bookingId;
    private final String action;
    private Booking.Snapshot before;
    private Booking.Snapshot after;

    protected BookingChangeCommand(BookingService service, String bookingId, String action) {
        this.service = service;
        this.bookingId = bookingId;
        this.action = action;
    }

    @Override
    public final void execute() {
        synchronized (service) {
            Booking booking = service.requireBooking(bookingId);
            if (before != null && !before.matches(booking)) {
                throw new UndoNotAllowedException("This command cannot be redone because booking " + bookingId
                        + " changed after undo.");
            }
            Booking.Snapshot original = booking.snapshot();
            apply();
            before = original;
            after = booking.snapshot();
        }
    }

    @Override
    public final void undo() {
        reverse(before, after);
    }

    @Override
    public final String description() {
        return action + " " + bookingId;
    }

    protected abstract void apply();
    protected abstract void reverse(Booking.Snapshot before, Booking.Snapshot after);
}
