package com.hotelhub.report;

import com.hotelhub.model.Money;
import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlyReport(YearMonth month, long bookedNights, long capacity, BigDecimal occupancyPercent,
                            Money grossRevenue, Money refunds, Money revenue) {
}
