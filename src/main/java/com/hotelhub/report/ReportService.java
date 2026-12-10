package com.hotelhub.report;

import com.hotelhub.model.Booking;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Money;
import com.hotelhub.refund.RefundReceipt;
import com.hotelhub.repository.BookingRepository;
import com.hotelhub.repository.RoomRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

public final class ReportService {
    private final BookingRepository bookings;
    private final RoomRepository rooms;

    public ReportService(BookingRepository bookings, RoomRepository rooms) {
        this.bookings = bookings;
        this.rooms = rooms;
    }

    public MonthlyReport monthly(YearMonth month) {
        DateRange monthDates = new DateRange(month.atDay(1), month.plusMonths(1).atDay(1));
        long capacity = (long) rooms.findAll().size() * month.lengthOfMonth();
        long nights = 0;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        for (Booking booking : bookings.findAll()) {
            if (booking.countsInReport()) {
                nights += booking.dates().nightsWithin(monthDates);
                if (YearMonth.from(booking.dates().checkIn()).equals(month)) {
                    gross = gross.add(booking.total().amount());
                }
            }
            RefundReceipt refund = booking.refund().orElse(null);
            if (refund != null && YearMonth.from(refund.processedOn()).equals(month)) {
                refunds = refunds.add(refund.amount().amount());
            }
        }
        BigDecimal occupancy = capacity == 0 ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(nights).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(capacity), 2, RoundingMode.HALF_UP);
        return new MonthlyReport(month, nights, capacity, occupancy,
                new Money(gross), new Money(refunds), new Money(gross.subtract(refunds)));
    }
}
