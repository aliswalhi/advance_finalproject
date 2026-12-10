package com.hotelhub;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.model.*;
import com.hotelhub.payment.PayFastAdapter;
import com.hotelhub.report.ReportExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
    private final Guest guest = new Guest("Guest", new Email("guest@example.com"), "", Membership.REGULAR);

    @Test
    void countsOnlyEligibleRoomNightsAndUsesCheckInMonthForRevenue() throws Exception {
        LocalDate day = LocalDate.of(2027, 3, 30);
        Main.Hotel hotel = setup(day);
        Booking confirmed = create(hotel, "101", day, 4);
        hotel.bookings().pay(confirmed.id());
        create(hotel, "102", day, 4);
        Booking noShow = create(hotel, "103", day, 4);
        hotel.bookings().pay(noShow.id());
        hotel.bookings().markNoShow(noShow.id());

        var march = hotel.reports().monthly(YearMonth.from(day));
        var april = hotel.reports().monthly(YearMonth.of(2027, 4));
        assertEquals(2, march.bookedNights());
        assertEquals(2, april.bookedNights());
        assertEquals(8L * 31, march.capacity());
        assertEquals(new BigDecimal("0.81"), march.occupancyPercent());
        assertEquals(confirmed.total(), march.revenue());
        assertEquals(Money.ZERO, april.revenue());
    }

    @Test
    void recordsRefundInProcessingMonthAndExportsBothFigures(@TempDir Path directory) throws Exception {
        LocalDate today = LocalDate.of(2027, 1, 31);
        Main.Hotel hotel = setup(today);
        Booking booking = create(hotel, "101", LocalDate.of(2027, 2, 10), 3);
        hotel.bookings().pay(booking.id());
        hotel.bookings().cancel(booking.id());

        var january = hotel.reports().monthly(YearMonth.from(today));
        var february = hotel.reports().monthly(YearMonth.of(2027, 2));
        assertEquals(booking.total(), january.refunds());
        assertEquals(new BigDecimal("-174.00"), january.revenue().amount());
        assertEquals(0, february.bookedNights());
        assertEquals(Money.ZERO, february.revenue());
        Path export = directory.resolve("january.txt");
        new ReportExporter().export(january, export);
        String text = Files.readString(export);
        assertTrue(text.contains("Occupancy for 2027-01"));
        assertTrue(text.contains("Revenue for 2027-01: -174.00"));
    }

    private Main.Hotel setup(LocalDate day) throws Exception {
        Clock clock = Clock.fixed(day.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return Main.setup(clock, System.out, PayFastAdapter.ID);
    }

    private Booking create(Main.Hotel hotel, String roomNumber, LocalDate arrival, int nights) {
        Room room = hotel.rooms().find(roomNumber).orElseThrow();
        return hotel.bookings().create(new BookingBuilder().guest(guest).room(room)
                .dates(new DateRange(arrival, arrival.plusDays(nights))));
    }
}
