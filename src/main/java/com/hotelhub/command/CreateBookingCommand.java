package com.hotelhub.command;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.model.Booking;
import com.hotelhub.service.BookingService;

public final class CreateBookingCommand implements Command {
    private final BookingService service;
    private final BookingBuilder builder;
    private Booking booking;
    private Booking.Snapshot created;

    public CreateBookingCommand(BookingService service, BookingBuilder builder) {
        this.service = service;
        this.builder = builder;
    }

    @Override
    public void execute() {
        synchronized (service) {
            if (booking == null) {
                booking = service.create(builder);
                created = booking.snapshot();
            } else {
                service.restoreCreated(booking);
            }
        }
    }

    @Override
    public void undo() {
        service.undoCreate(booking.id(), created);
    }

    public Booking booking() {
        return booking;
    }

    @Override
    public String description() {
        return "create booking " + booking.id();
    }
}
