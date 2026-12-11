package com.hotelhub.refund;

import com.hotelhub.model.Booking;
import com.hotelhub.model.Money;
import java.time.LocalDate;

public final class GoldRefundPolicy implements RefundPolicy {
    @Override
    public Money amount(Booking booking, LocalDate today) {
        return booking.total();
    }
}
