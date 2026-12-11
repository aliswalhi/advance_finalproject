package com.hotelhub.refund;

import com.hotelhub.model.Booking;
import com.hotelhub.model.Money;
import java.time.LocalDate;

public interface RefundPolicy {
    Money amount(Booking booking, LocalDate today);
}
