package com.hotelhub.refund;

import com.hotelhub.model.Money;
import java.time.LocalDate;

public record RefundReceipt(Money amount, LocalDate processedOn) {
}
