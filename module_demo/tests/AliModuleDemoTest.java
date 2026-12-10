package com.hotelhub;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.command.Command;
import com.hotelhub.command.CommandHistory;
import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.factory.DoubleRoomFactory;
import com.hotelhub.factory.RoomLoader;
import com.hotelhub.factory.SingleRoomFactory;
import com.hotelhub.factory.SuiteRoomFactory;
import com.hotelhub.model.*;
import com.hotelhub.notification.AuditLog;
import com.hotelhub.payment.PaymentReceipt;
import com.hotelhub.repository.InMemoryBookingRepository;
import com.hotelhub.repository.InMemoryGuestRepository;
import com.hotelhub.repository.InMemoryRoomRepository;
import com.hotelhub.service.BookingAvailability;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AliModuleDemoTest {
    private final LocalDate arrival = LocalDate.of(2027, 3, 10);
    private final Guest guest = new Guest("Demo guest", new Email("guest@example.com"), "", Membership.REGULAR);

    @Test
    void loadsRoomsThroughFactoryMethodsAndStoresAGuest() throws Exception {
        var loader = new RoomLoader(Map.of("SINGLE", new SingleRoomFactory(),
                "DOUBLE", new DoubleRoomFactory(), "SUITE", new SuiteRoomFactory()));
        var rooms = new InMemoryRoomRepository();
        var resource = getClass().getResourceAsStream("/rooms.txt");
        assertNotNull(resource);
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            loader.load(reader).forEach(rooms::save);
        }
        assertInstanceOf(SingleRoom.class, rooms.find("101").orElseThrow());
        assertInstanceOf(DoubleRoom.class, rooms.find("201").orElseThrow());
        assertInstanceOf(SuiteRoom.class, rooms.find("301").orElseThrow());
        assertEquals(RoomStatus.MAINTENANCE, rooms.find("302").orElseThrow().status());

        var guests = new InMemoryGuestRepository();
        guests.save(guest);
        assertEquals(guest, guests.find(guest.email()).orElseThrow());
        System.out.println("Factory Method and repositories: loaded the original rooms and stored a guest.");
    }

    @Test
    void buildsAndStoresBookingAndChecksAvailability() {
        var bookings = new InMemoryBookingRepository();
        var availability = new BookingAvailability(bookings);
        assertThrows(HotelException.class, () -> new BookingBuilder().validate());

        Booking booking = booking();
        availability.requireAvailable(booking.room(), booking.dates(), null);
        bookings.save(booking);
        assertSame(booking, bookings.find(booking.id()).orElseThrow());
        assertThrows(RoomNotAvailableException.class,
                () -> availability.requireAvailable(booking.room(), booking.dates(), null));
        var nextStay = new DateRange(booking.dates().checkOut(), booking.dates().checkOut().plusDays(1));
        assertDoesNotThrow(() -> availability.requireAvailable(booking.room(), nextStay, null));
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(
                new SuiteRoom("302", RoomStatus.MAINTENANCE), nextStay, null));
        System.out.println("Builder and availability: saved a booking, blocked overlap and maintenance, allowed an adjacent stay.");
    }

    @Test
    void checksInAndOutAndRestoresBookingSnapshots() {
        Booking booking = booking();
        assertThrows(InvalidStateTransitionException.class, () -> booking.checkIn(arrival));
        booking.confirm(receiptFor(booking));
        assertThrows(InvalidStateTransitionException.class, () -> booking.checkIn(arrival.plusDays(1)));
        booking.checkIn(arrival);
        assertEquals(BookingStatus.CHECKED_IN, booking.status());
        assertEquals(RoomStatus.OCCUPIED, booking.room().status());
        var beforeCheckout = booking.snapshot();

        booking.checkOut();
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        assertEquals(RoomStatus.DIRTY, booking.room().status());
        var afterCheckout = booking.snapshot();

        booking.restore(beforeCheckout);
        assertEquals(BookingStatus.CHECKED_IN, booking.status());
        booking.restore(afterCheckout);
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        System.out.println("State: checked in and out with a supplied receipt and restored the booking snapshot in both directions.");
    }

    @Test
    void permitsNoShowAndUnpaidCancellationThroughStateRules() {
        Booking confirmed = booking();
        confirmed.confirm(receiptFor(confirmed));
        confirmed.markNoShow(arrival);
        assertEquals(BookingStatus.NO_SHOW, confirmed.status());
        assertFalse(confirmed.reservesDates());

        Booking pending = booking();
        pending.cancel(Optional.empty());
        assertEquals(BookingStatus.CANCELLED, pending.status());
        assertTrue(pending.refund().isEmpty());
        System.out.println("State: no-show releases reserved dates and unpaid cancellation records no refund.");
    }

    @Test
    void exercisesTheRealCommandHistoryAndAudit() {
        var audit = new AuditLog(Clock.systemUTC());
        var history = new CommandHistory(audit);
        var markers = new ArrayList<String>();
        // A test command exercises the invoker without imitating a HotelHub booking command.
        Command marker = new Command() {
            public void execute() { markers.add("marker"); }
            public void undo() { markers.clear(); }
            public String description() { return "test marker"; }
        };
        assertThrows(UndoNotAllowedException.class, history::undo);
        history.execute(marker);
        assertEquals(List.of("marker"), markers);
        history.undo();
        assertTrue(markers.isEmpty());
        history.redo();
        assertEquals(List.of("marker"), markers);
        assertEquals(3, audit.entries().size());
        assertTrue(audit.entries().get(1).endsWith("UNDO test marker"));
        assertTrue(audit.entries().get(2).endsWith("REDO test marker"));
        System.out.println("Command: the real history executed, undid and redid a test action, with an audit entry each time.");
    }

    private Booking booking() {
        return new BookingBuilder().guest(guest).room(new SingleRoom("101", RoomStatus.AVAILABLE))
                .dates(new DateRange(arrival, arrival.plusDays(3))).build("B1", new Money(new BigDecimal("174.00")));
    }

    private PaymentReceipt receiptFor(Booking booking) {
        return new PaymentReceipt("PAYFAST", booking.id(), Optional.empty(), booking.total());
    }
}
