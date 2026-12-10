package com.hotelhub.model;

import java.math.BigDecimal;

public final class DoubleRoom extends Room {
    public DoubleRoom(String number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public String type() {
        return "DOUBLE";
    }

    @Override
    public BigDecimal nightlyCharge() {
        return BigDecimal.valueOf(80 + 10);
    }

    @Override
    public BigDecimal bookingCharge() {
        return BigDecimal.ZERO;
    }
}
