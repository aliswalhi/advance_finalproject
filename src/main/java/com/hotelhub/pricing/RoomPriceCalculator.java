package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import com.hotelhub.model.Room;
import java.math.BigDecimal;

public final class RoomPriceCalculator implements PriceCalculator {
    private final Room room;

    public RoomPriceCalculator(Room room) {
        this.room = room;
    }

    @Override
    public BigDecimal calculate(DateRange dates) {
        return room.nightlyCharge().multiply(BigDecimal.valueOf(dates.nights())).add(room.bookingCharge());
    }
}
