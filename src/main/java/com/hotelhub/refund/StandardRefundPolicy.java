package com.hotelhub.refund;

import com.hotelhub.model.Booking;
import com.hotelhub.model.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class StandardRefundPolicy implements RefundPolicy {
    private static final BigDecimal HALF = new BigDecimal("0.50");

    @Override
    public Money amount(Booking booking, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, booking.dates().checkIn());
        if (days >= 7) {
            return booking.total();
        }
        if (days >= 2) {
            return booking.total().multiply(HALF);
        }
        return Money.ZERO;
    }
}
