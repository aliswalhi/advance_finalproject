package com.hotelhub.acceptance;

import com.hotelhub.Main.Hotel;
import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.command.CancelBookingCommand;
import com.hotelhub.command.CheckOutCommand;
import com.hotelhub.exception.InvalidEmailException;
import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.PaymentException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.model.*;
import com.hotelhub.payment.GlobalPayAdapter;
import com.hotelhub.payment.PayFastAdapter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public final class AcceptanceRunner {
    private static final LocalDate MARCH_10 = LocalDate.of(2027, 3, 10);
    private static final LocalDate JULY_1 = LocalDate.of(2027, 7, 1);
    private static final LocalDate NOVEMBER_1 = LocalDate.of(2027, 11, 1);
    private static final LocalDate NOVEMBER_5 = NOVEMBER_1.plusDays(4);
    private static final BookingExtras EXTRA_BED = new BookingExtras(true, false, false, "");
    private static final BookingExtras SUITE_EXTRAS = new BookingExtras(false, true, true, "");

    private final HotelFactory factory;
    private final PrintStream out;

    public AcceptanceRunner(HotelFactory factory, PrintStream out) {
        this.factory = factory;
        this.out = out;
    }

    public List<ScenarioResult> runAll() {
        List<ScenarioResult> results = new ArrayList<>();
        pricing(results);
        payments(results);
        refunds(results);
        lifecycle(results);
        undoRedo(results);
        long passed = results.stream().filter(ScenarioResult::passed).count();
        out.printf("Acceptance summary: %d passed, %d failed, %d total.%n",
                passed, results.size() - passed, results.size());
        return List.copyOf(results);
    }

    private void pricing(List<ScenarioResult> results) {
        run(results, "P1", "Regular Single, three nights from March 10", "174.00",
                () -> p1(fresh(MARCH_10)).total().toString());
        run(results, "P2", "Silver Double, two nights from November 5 with extra bed", "231.42",
                () -> p2(fresh(NOVEMBER_5)).total().toString());
        run(results, "P3", "Gold Suite, eight nights from July 1 with pickup and late checkout", "1702.56",
                () -> p3(fresh(JULY_1)).total().toString());
        run(results, "P4", "Ramadan Double, three nights from February 15", "266.22", () -> {
            LocalDate start = LocalDate.of(2027, 2, 15);
            Fixture fixture = fresh(start);
            fixture.hotel().pricing().setPolicy(fixture.hotel().policies().get("RAMADAN"));
            return book(fixture, "201", start, 3, Membership.REGULAR, BookingExtras.NONE, "").total().toString();
        });
        run(results, "P5", "Switch to Ramadan after creating P2", "before=231.42, after=231.42", () -> {
            Fixture fixture = fresh(NOVEMBER_5);
            Booking booking = p2(fixture);
            Money before = booking.total();
            fixture.hotel().pricing().setPolicy(fixture.hotel().policies().get("RAMADAN"));
            Money after = fixture.hotel().bookings().requireBooking(booking.id()).total();
            return "before=" + before + ", after=" + after;
        });
    }

    private void payments(List<ScenarioResult> results) {
        run(results, "Y1", "Pay for P1 through PayFast", "CONFIRMED, PAYFAST", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = p1(fixture);
            fixture.hotel().bookings().pay(booking.id());
            return booking.status() + ", " + booking.payment().map(receipt -> receipt.providerId()).orElse("no receipt");
        });
        run(results, "Y2", "GlobalPay declines a 20-night November Suite", "3784.50, PENDING, limit explained=true",
                () -> {
                    Fixture fixture = fresh(NOVEMBER_1);
                    Booking booking = longSuite(fixture);
                    fixture.hotel().payments().selectProvider(GlobalPayAdapter.ID);
                    try {
                        fixture.hotel().bookings().pay(booking.id());
                        return booking.total() + ", " + booking.status() + ", accepted";
                    } catch (PaymentException e) {
                        return booking.total() + ", " + booking.status()
                                + ", limit explained=" + e.getMessage().contains("3000.00");
                    }
                });
        run(results, "Y3", "Switch to PayFast and retry the GlobalPay decline",
                "declined first=true, CONFIRMED, PAYFAST", () -> {
                    Fixture fixture = fresh(NOVEMBER_1);
                    Booking booking = longSuite(fixture);
                    fixture.hotel().payments().selectProvider(GlobalPayAdapter.ID);
                    boolean declined = false;
                    try {
                        fixture.hotel().bookings().pay(booking.id());
                    } catch (PaymentException e) {
                        declined = true;
                    }
                    fixture.hotel().payments().selectProvider(PayFastAdapter.ID);
                    fixture.hotel().bookings().pay(booking.id());
                    return "declined first=" + declined + ", " + booking.status() + ", "
                            + booking.payment().map(receipt -> receipt.providerId()).orElse("no receipt");
                });
    }

    private void refunds(List<ScenarioResult> results) {
        run(results, "R1", "Cancel paid P1 nine days before check-in", "CANCELLED, 174.00",
                () -> cancelP1(MARCH_10.minusDays(9), true));
        run(results, "R2", "Cancel paid P1 four days before check-in", "CANCELLED, 87.00",
                () -> cancelP1(MARCH_10.minusDays(4), true));
        run(results, "R3", "Cancel paid P1 one day before check-in", "CANCELLED, 0.00",
                () -> cancelP1(MARCH_10.minusDays(1), true));
        run(results, "R4", "Cancel paid Gold P3 one day before check-in", "CANCELLED, 1702.56", () -> {
            Fixture fixture = fresh(JULY_1.minusDays(1));
            Booking booking = p3(fixture);
            fixture.hotel().bookings().pay(booking.id());
            fixture.hotel().bookings().cancel(booking.id());
            return refundResult(booking);
        });
        run(results, "R5", "Cancel an unpaid pending booking", "CANCELLED, 0.00",
                () -> cancelP1(MARCH_10.minusDays(9), false));
    }

    private void lifecycle(List<ScenarioResult> results) {
        run(results, "L1", "Room 201 overlap with the March 10 to 13 booking", "overlap rejected", () -> {
            Fixture fixture = fresh(MARCH_10);
            book(fixture, "201", MARCH_10, 3, Membership.REGULAR, BookingExtras.NONE, "");
            try {
                book(fixture, "201", MARCH_10.plusDays(2), 2, Membership.REGULAR, BookingExtras.NONE, "");
                return "accepted";
            } catch (RoomNotAvailableException e) {
                return e.getMessage().contains("already booked") ? "overlap rejected" : e.getMessage();
            }
        });
        run(results, "L2", "Room 201 is booked again on the previous checkout date", "PENDING", () -> {
            Fixture fixture = fresh(MARCH_10);
            book(fixture, "201", MARCH_10, 3, Membership.REGULAR, BookingExtras.NONE, "");
            return book(fixture, "201", MARCH_10.plusDays(3), 2, Membership.REGULAR, BookingExtras.NONE, "")
                    .status().name();
        });
        run(results, "L3", "Book room 302 under maintenance", "maintenance rejected", () -> {
            Fixture fixture = fresh(MARCH_10);
            try {
                book(fixture, "302", MARCH_10, 1, Membership.REGULAR, BookingExtras.NONE, "");
                return "accepted";
            } catch (RoomNotAvailableException e) {
                return e.getMessage().contains("under maintenance") ? "maintenance rejected" : e.getMessage();
            }
        });
        run(results, "L4", "Check in a pending booking", "invalid transition, PENDING", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = p1(fixture);
            try {
                fixture.hotel().bookings().checkIn(booking.id());
                return booking.status().name();
            } catch (InvalidStateTransitionException e) {
                return "invalid transition, " + booking.status();
            }
        });
        run(results, "L5", "Book, pay, check in, and check out with notifications and audit",
                "CHECKED_OUT, DIRTY, tasks=1, email=4, sms=4, audit=4", () -> {
                    Fixture fixture = fresh(MARCH_10);
                    Booking booking = checkout(fixture);
                    long audited = fixture.hotel().audit().entries().stream()
                            .filter(entry -> entry.contains("Booking " + booking.id() + ":")).count();
                    return checkoutResult(fixture, booking) + ", email=" + fixture.notifications("[Email]")
                            + ", sms=" + fixture.notifications("[SMS]") + ", audit=" + audited;
                });
        run(results, "L6", "Housekeeping completes the checkout task", "AVAILABLE, completed=true", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = checkout(fixture);
            fixture.hotel().housekeeping().markCleaned(booking.id());
            return booking.room().status() + ", completed=" + fixture.hotel().housekeeping()
                    .findTask(booking.id()).orElseThrow().completed();
        });
        run(results, "L7", "Confirm a guest without a phone number", "CONFIRMED, email=1, sms=0", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = p1(fixture);
            fixture.messages().reset();
            fixture.hotel().bookings().pay(booking.id());
            return booking.status() + ", email=" + fixture.notifications("[Email]")
                    + ", sms=" + fixture.notifications("[SMS]");
        });
        run(results, "L8", "Create a guest with ahmad.mail.com as the email", "invalid email rejected", () -> {
            try {
                new Guest("Ahmad", new Email("ahmad.mail.com"), "", Membership.REGULAR);
                return "accepted";
            } catch (InvalidEmailException e) {
                return "invalid email rejected";
            }
        });
    }

    private void undoRedo(List<ScenarioResult> results) {
        run(results, "U1", "Undo checkout before housekeeping cleans", "CHECKED_IN, OCCUPIED, tasks=0", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = checkout(fixture);
            fixture.hotel().history().undo();
            return checkoutResult(fixture, booking);
        });
        run(results, "U2", "Redo checkout after undo", "CHECKED_OUT, DIRTY, tasks=1", () -> {
            Fixture fixture = fresh(MARCH_10);
            Booking booking = checkout(fixture);
            fixture.hotel().history().undo();
            fixture.hotel().history().redo();
            return checkoutResult(fixture, booking);
        });
        run(results, "U3", "Undo a cancellation after its refund was paid",
                "CANCELLED, 174.00, refund reason shown=true", () -> {
                    Fixture fixture = fresh(MARCH_10.minusDays(9));
                    Booking booking = p1(fixture);
                    fixture.hotel().bookings().pay(booking.id());
                    fixture.hotel().history().execute(new CancelBookingCommand(fixture.hotel().bookings(), booking.id()));
                    try {
                        fixture.hotel().history().undo();
                        return "undo accepted, " + booking.status();
                    } catch (UndoNotAllowedException e) {
                        return refundResult(booking) + ", refund reason shown="
                                + e.getMessage().contains("refund has already been paid");
                    }
                });
    }

    private String cancelP1(LocalDate today, boolean paid) throws IOException {
        Fixture fixture = fresh(today);
        Booking booking = p1(fixture);
        if (paid) {
            fixture.hotel().bookings().pay(booking.id());
        }
        fixture.hotel().bookings().cancel(booking.id());
        return refundResult(booking);
    }

    private String refundResult(Booking booking) {
        return booking.status() + ", " + booking.refund().map(refund -> refund.amount()).orElse(Money.ZERO);
    }

    private Booking checkout(Fixture fixture) {
        Booking booking = book(fixture, "101", MARCH_10, 3, Membership.REGULAR, BookingExtras.NONE, "5551234");
        fixture.hotel().bookings().pay(booking.id());
        fixture.hotel().bookings().checkIn(booking.id());
        fixture.hotel().history().execute(new CheckOutCommand(fixture.hotel().bookings(), booking.id()));
        return booking;
    }

    private String checkoutResult(Fixture fixture, Booking booking) {
        return booking.status() + ", " + booking.room().status()
                + ", tasks=" + fixture.hotel().housekeeping().listTasks().size();
    }

    private Booking p1(Fixture fixture) {
        return book(fixture, "101", MARCH_10, 3, Membership.REGULAR, BookingExtras.NONE, "");
    }

    private Booking p2(Fixture fixture) {
        return book(fixture, "201", NOVEMBER_5, 2, Membership.SILVER, EXTRA_BED, "");
    }

    private Booking p3(Fixture fixture) {
        return book(fixture, "301", JULY_1, 8, Membership.GOLD, SUITE_EXTRAS, "");
    }

    private Booking longSuite(Fixture fixture) {
        return book(fixture, "301", NOVEMBER_1, 20, Membership.REGULAR, BookingExtras.NONE, "");
    }

    private Booking book(Fixture fixture, String roomNumber, LocalDate start, int nights, Membership membership,
                         BookingExtras extras, String phone) {
        Hotel hotel = fixture.hotel();
        Room room = hotel.rooms().find(roomNumber).orElseThrow();
        Guest guest = new Guest("Test guest", new Email("guest@example.com"), phone, membership);
        BookingBuilder builder = new BookingBuilder().guest(guest).room(room)
                .dates(new DateRange(start, start.plusDays(nights))).extras(extras);
        return hotel.bookings().create(builder);
    }

    private Fixture fresh(LocalDate today) throws IOException {
        Clock clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        Hotel hotel = factory.create(clock, new PrintStream(messages, true, StandardCharsets.UTF_8), PayFastAdapter.ID);
        return new Fixture(hotel, messages);
    }

    private void run(List<ScenarioResult> results, String id, String description, String expected, Scenario scenario) {
        String actual;
        try {
            actual = scenario.run();
        } catch (IOException | RuntimeException e) {
            actual = "ERROR: " + e.getMessage();
        }
        ScenarioResult result = new ScenarioResult(id, description, expected, actual);
        results.add(result);
        out.printf("%s %s%n  Expected: %s%n  Actual:   %s%n  %s%n",
                id, description, expected, actual, result.passed() ? "PASS" : "FAIL");
    }

    @FunctionalInterface
    public interface HotelFactory {
        Hotel create(Clock clock, PrintStream out, String provider) throws IOException;
    }

    @FunctionalInterface
    private interface Scenario {
        String run() throws IOException;
    }

    private record Fixture(Hotel hotel, ByteArrayOutputStream messages) {
        long notifications(String prefix) {
            return messages.toString(StandardCharsets.UTF_8).lines().filter(line -> line.startsWith(prefix)).count();
        }
    }
}
