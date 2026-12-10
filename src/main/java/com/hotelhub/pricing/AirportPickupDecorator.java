package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import java.math.BigDecimal;

public final class AirportPickupDecorator extends ExtraDecorator {
    private static final BigDecimal FEE = BigDecimal.valueOf(20);

    public AirportPickupDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(DateRange dates) {
        return wrapped.calculate(dates).add(FEE);
    }
}
