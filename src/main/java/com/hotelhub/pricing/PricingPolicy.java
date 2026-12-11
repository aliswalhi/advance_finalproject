package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import com.hotelhub.model.Guest;
import java.math.BigDecimal;

public interface PricingPolicy {
    BigDecimal adjust(BigDecimal subtotal, Guest guest, DateRange dates);
}
