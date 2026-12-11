package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import java.math.BigDecimal;

public final class LateCheckoutDecorator extends ExtraDecorator {
    private static final BigDecimal FEE = BigDecimal.valueOf(25);

    public LateCheckoutDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(DateRange dates) {
        return wrapped.calculate(dates).add(FEE);
    }
}
