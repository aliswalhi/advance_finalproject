package com.hotelhub.model;

import com.hotelhub.exception.HotelException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record DateRange(LocalDate checkIn, LocalDate checkOut) {
    public DateRange {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new HotelException("Checkout must be after check-in.");
        }
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }

    public long nightsWithin(DateRange period) {
        if (!overlaps(period)) {
            return 0;
        }
        LocalDate start = checkIn.isAfter(period.checkIn) ? checkIn : period.checkIn;
        LocalDate end = checkOut.isBefore(period.checkOut) ? checkOut : period.checkOut;
        return ChronoUnit.DAYS.between(start, end);
    }
}
