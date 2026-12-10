package com.hotelhub.model;

import java.math.BigDecimal;

public final class SingleRoom extends Room {
    public SingleRoom(String number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public String type() {
        return "SINGLE";
    }

    @Override
    public BigDecimal nightlyCharge() {
        return BigDecimal.valueOf(50);
    }

    @Override
    public BigDecimal bookingCharge() {
        return BigDecimal.ZERO;
    }
}
