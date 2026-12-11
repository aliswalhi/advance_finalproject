package com.hotelhub.pricing;

import com.hotelhub.model.BookingExtras;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Guest;
import com.hotelhub.model.Money;
import com.hotelhub.model.Room;

import java.math.BigDecimal;
import java.util.Objects;

public final class PricingService {
    private static final BigDecimal VAT_FACTOR = new BigDecimal("1.16");
    private PricingPolicy policy;

    public PricingService(PricingPolicy policy) {
        setPolicy(policy);
    }

    public void setPolicy(PricingPolicy policy) {
        this.policy = Objects.requireNonNull(policy);
    }

    public Money quote(Room room, Guest guest, DateRange dates, BookingExtras extras) {
        PriceCalculator calculator = new RoomPriceCalculator(room);
        if (extras.extraBed()) {
            calculator = new ExtraBedDecorator(calculator);
        }
        if (extras.airportPickup()) {
            calculator = new AirportPickupDecorator(calculator);
        }
        if (extras.lateCheckout()) {
            calculator = new LateCheckoutDecorator(calculator);
        }
        BigDecimal subtotal = calculator.calculate(dates);
        return new Money(policy.adjust(subtotal, guest, dates).multiply(VAT_FACTOR));
    }
}
