package com.hotelhub.model;

import com.hotelhub.exception.HotelException;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Room {
    private final String number;
    private RoomStatus status;

    protected Room(String number, RoomStatus status) {
        if (number == null || number.isBlank()) {
            throw new HotelException("Room number is required.");
        }
        this.number = number.strip();
        this.status = Objects.requireNonNull(status, "Room status is required.");
    }

    public String number() {
        return number;
    }

    public RoomStatus status() {
        return status;
    }

    public abstract String type();

    public abstract BigDecimal nightlyCharge();

    public abstract BigDecimal bookingCharge();

    public void changeStatus(RoomStatus status) {
        this.status = Objects.requireNonNull(status, "Room status is required.");
    }
}
