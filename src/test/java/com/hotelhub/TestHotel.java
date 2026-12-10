package com.hotelhub;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.housekeeping.HousekeepingObserver;
import com.hotelhub.housekeeping.HousekeepingService;
import com.hotelhub.model.*;
import com.hotelhub.notification.*;
import com.hotelhub.payment.*;
import com.hotelhub.pricing.PricingService;
import com.hotelhub.pricing.StandardPricingPolicy;
import com.hotelhub.refund.GoldRefundPolicy;
import com.hotelhub.refund.RefundService;
import com.hotelhub.refund.StandardRefundPolicy;
import com.hotelhub.repository.InMemoryBookingRepository;
import com.hotelhub.repository.InMemoryHousekeepingRepository;
import com.hotelhub.service.BookingAvailability;
import com.hotelhub.service.BookingService;
import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

final class TestHotel {
    final InMemoryBookingRepository repository = new InMemoryBookingRepository();
    final PaymentService payments = new PaymentService(Map.of(
            PayFastAdapter.ID, new PayFastAdapter(new PayFastClient(), "demo", "USD"),
            GlobalPayAdapter.ID, new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD")), PayFastAdapter.ID);
    final BookingService bookings;
    final HousekeepingService housekeeping = new HousekeepingService(new InMemoryHousekeepingRepository());
    final ByteArrayOutputStream messages = new ByteArrayOutputStream();
    final AuditLog audit;

    TestHotel(LocalDate today) {
        var standard = new StandardRefundPolicy();
        var refunds = new RefundService(payments, Map.of(
                Membership.REGULAR, standard, Membership.SILVER, standard, Membership.GOLD, new GoldRefundPolicy()));
        var pricing = new PricingService(new StandardPricingPolicy());
        Clock clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        var out = new PrintStream(messages);
        audit = new AuditLog(clock);
        var events = new BookingEventPublisher(List.of(
                new HousekeepingObserver(housekeeping), new EmailObserver(out), new SmsObserver(out), new AuditObserver(audit)));
        bookings = new BookingService(repository, new BookingAvailability(repository), pricing, payments, refunds,
                clock, events, housekeeping);
    }

    BookingBuilder request(Room room, LocalDate start, int nights, Membership membership) {
        return new BookingBuilder().room(room)
                .guest(new Guest("Guest", new Email("guest@example.com"), "", membership))
                .dates(new DateRange(start, start.plusDays(nights)));
    }

    Booking single(LocalDate start) {
        return bookings.create(request(new SingleRoom("101", RoomStatus.AVAILABLE), start, 3, Membership.REGULAR));
    }
}
