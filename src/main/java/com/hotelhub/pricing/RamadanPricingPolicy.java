package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import com.hotelhub.model.Guest;
import java.math.BigDecimal;

public final class RamadanPricingPolicy implements PricingPolicy {
    private static final BigDecimal OFFER_FACTOR = new BigDecimal("0.85");

    @Override
    public BigDecimal adjust(BigDecimal subtotal, Guest guest, DateRange dates) {
        return subtotal.multiply(OFFER_FACTOR);
    }
}
