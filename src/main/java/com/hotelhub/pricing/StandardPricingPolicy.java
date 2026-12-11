package com.hotelhub.pricing;

import com.hotelhub.model.DateRange;
import com.hotelhub.model.Guest;
import java.math.BigDecimal;
import java.time.Month;

public final class StandardPricingPolicy implements PricingPolicy {
    private static final BigDecimal SUMMER_FACTOR = new BigDecimal("1.20");
    private static final BigDecimal LONG_STAY_FACTOR = new BigDecimal("0.90");

    @Override
    public BigDecimal adjust(BigDecimal subtotal, Guest guest, DateRange dates) {
        BigDecimal total = subtotal;
        Month month = dates.checkIn().getMonth();
        if (month == Month.JULY || month == Month.AUGUST) {
            total = total.multiply(SUMMER_FACTOR);
        }
        if (dates.nights() >= 7) {
            total = total.multiply(LONG_STAY_FACTOR);
        }
        return total.multiply(guest.membership().priceFactor());
    }
}
