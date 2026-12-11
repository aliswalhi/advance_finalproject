package com.hotelhub.model;

import java.math.BigDecimal;

public final class SuiteRoom extends Room {
    public SuiteRoom(String number, RoomStatus status) {
        super(number, status);
    }

    @Override
    public String type() {
        return "SUITE";
    }

    @Override
    public BigDecimal nightlyCharge() {
        return BigDecimal.valueOf(150 + 30);
    }

    @Override
    public BigDecimal bookingCharge() {
        return BigDecimal.valueOf(25);
    }
}
