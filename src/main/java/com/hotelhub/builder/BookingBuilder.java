package com.hotelhub.builder;

import com.hotelhub.exception.HotelException;
import com.hotelhub.model.Booking;
import com.hotelhub.model.BookingExtras;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Guest;
import com.hotelhub.model.Money;
import com.hotelhub.model.Room;

public final class BookingBuilder {
    private Guest guest;
    private Room room;
    private DateRange dates;
    private BookingExtras extras = BookingExtras.NONE;

    public BookingBuilder guest(Guest guest) {
        this.guest = guest;
        return this;
    }

    public BookingBuilder room(Room room) {
        this.room = room;
        return this;
    }

    public BookingBuilder dates(DateRange dates) {
        this.dates = dates;
        return this;
    }

    public BookingBuilder extras(BookingExtras extras) {
        this.extras = extras;
        return this;
    }

    public Guest guest() {
        return guest;
    }

    public Room room() {
        return room;
    }

    public DateRange dates() {
        return dates;
    }

    public BookingExtras extras() {
        return extras;
    }

    public void validate() {
        if (guest == null || room == null || dates == null || extras == null) {
            throw new HotelException("Guest, room and a valid stay are required to build a booking.");
        }
    }

    public Booking build(String id, Money total) {
        validate();
        return new Booking(id, guest, room, dates, extras, total);
    }
}
