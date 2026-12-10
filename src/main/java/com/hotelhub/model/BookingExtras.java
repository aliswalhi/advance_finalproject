package com.hotelhub.model;

public record BookingExtras(boolean extraBed, boolean airportPickup, boolean lateCheckout, String specialRequests) {
    public static final BookingExtras NONE = new BookingExtras(false, false, false, "");

    public BookingExtras {
        specialRequests = specialRequests == null ? "" : specialRequests.strip();
    }
}
