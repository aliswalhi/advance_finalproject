package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import java.math.BigDecimal;

public final class ExtraBedDecorator extends ExtraDecorator {
    private static final BigDecimal FEE = BigDecimal.valueOf(15);

    public ExtraBedDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(DateRange dates) {
        return wrapped.calculate(dates).add(FEE.multiply(BigDecimal.valueOf(dates.nights())));
    }
}
