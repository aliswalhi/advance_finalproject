package com.hotelhub;

import com.hotelhub.model.*;
import com.hotelhub.pricing.*;
import com.hotelhub.refund.GoldRefundPolicy;
import com.hotelhub.refund.StandardRefundPolicy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingTest {
    private Guest guest(Membership membership) {
        return new Guest("Guest", new Email("guest@example.com"), "", membership);
    }

    @Test
    void standardPricingCombinesSummerLongStayGoldAndExtrasWithoutIntermediateRounding() {
        LocalDate date = LocalDate.of(2027, 7, 1);
        var pricing = new PricingService(new StandardPricingPolicy());
        Money total = pricing.quote(new SuiteRoom("301", RoomStatus.AVAILABLE), guest(Membership.GOLD),
                new DateRange(date, date.plusDays(8)), new BookingExtras(false, true, true, ""));
        assertEquals(new BigDecimal("1702.56"), total.amount());
    }

    @Test
    void ramadanReplacesStandardDiscountsAndSpecialRequestsAreFree() {
        LocalDate date = LocalDate.of(2027, 2, 15);
        var pricing = new PricingService(new RamadanPricingPolicy());
        Money total = pricing.quote(new DoubleRoom("201", RoomStatus.AVAILABLE), guest(Membership.GOLD),
                new DateRange(date, date.plusDays(3)), new BookingExtras(false, false, false, "Quiet room"));
        assertEquals(new BigDecimal("266.22"), total.amount());
    }

    @Test
    void decoratorOrderDoesNotChangeTheSubtotal() {
        LocalDate date = LocalDate.of(2027, 3, 10);
        var dates = new DateRange(date, date.plusDays(2));
        var base = new RoomPriceCalculator(new SingleRoom("101", RoomStatus.AVAILABLE));
        var first = new ExtraBedDecorator(new AirportPickupDecorator(new LateCheckoutDecorator(base)));
        var second = new LateCheckoutDecorator(new ExtraBedDecorator(new AirportPickupDecorator(base)));
        assertEquals(new BigDecimal("175"), first.calculate(dates));
        assertEquals(first.calculate(dates), second.calculate(dates));
    }

    @Test
    void refundBoundariesUseTheStoredPriceAndRoundOnce() {
        LocalDate date = LocalDate.of(2027, 3, 10);
        Booking booking = new Booking("B1", guest(Membership.REGULAR), new SingleRoom("101", RoomStatus.AVAILABLE),
                new DateRange(date, date.plusDays(1)), BookingExtras.NONE, new Money(new BigDecimal("75.01")));
        var standard = new StandardRefundPolicy();
        assertEquals(booking.total(), standard.amount(booking, date.minusDays(7)));
        assertEquals(new BigDecimal("37.51"), standard.amount(booking, date.minusDays(6)).amount());
        assertEquals(new BigDecimal("37.51"), standard.amount(booking, date.minusDays(2)).amount());
        assertEquals(Money.ZERO, standard.amount(booking, date.minusDays(1)));
        assertEquals(booking.total(), new GoldRefundPolicy().amount(booking, date));
    }
}
