package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import java.math.BigDecimal;

public interface PriceCalculator {
    BigDecimal calculate(DateRange dates);
}
