package com.hotelhub;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.command.CommandHistory;
import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.factory.RoomLoader;
import com.hotelhub.factory.SingleRoomFactory;
import com.hotelhub.model.Booking;
import com.hotelhub.model.BookingExtras;
import com.hotelhub.model.BookingStatus;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Email;
import com.hotelhub.model.Guest;
import com.hotelhub.model.Membership;
import com.hotelhub.model.Money;
import com.hotelhub.model.RoomStatus;
import com.hotelhub.model.SingleRoom;
import com.hotelhub.notification.AuditLog;
import com.hotelhub.payment.PaymentReceipt;
import com.hotelhub.repository.InMemoryBookingRepository;
import com.hotelhub.service.BookingAvailability;
import com.hotelhub.ui.ConsoleInput;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class AliEdgeCasesTest {
    private static final LocalDate ARRIVAL = LocalDate.of(2027, 3, 10);
    private static final DateRange STAY = new DateRange(ARRIVAL, ARRIVAL.plusDays(3));
    private static final Guest GUEST = new Guest("Lina", new Email("lina@example.com"), "", Membership.REGULAR);

    @Test
    void roomLoaderReportsUnknownTypeAndInvalidStatusWithLineNumbers() {
        var loader = new RoomLoader(Map.of("SINGLE", new SingleRoomFactory()));
        var type = assertThrows(HotelException.class, () -> loader.load(new StringReader("# inventory\nTWIN;201")));
        var status = assertThrows(HotelException.class, () -> loader.load(new StringReader("SINGLE;101;CLEAN")));
        assertTrue(type.getMessage().startsWith("rooms.txt line 2: Unknown room type TWIN."));
        assertTrue(status.getMessage().startsWith("rooms.txt line 1:"));
    }

    @Test
    void builderCarriesExtrasAndRejectsBlankBookingId() {
        var extras = new BookingExtras(true, true, true, "Quiet room");
        var builder = new BookingBuilder().guest(GUEST).room(new SingleRoom("101", RoomStatus.AVAILABLE))
                .dates(STAY).extras(extras);
        var booking = builder.build("B1", Money.ZERO);
        assertEquals(BookingStatus.PENDING, booking.status());
        assertEquals(extras, booking.extras());
        assertThrows(HotelException.class, () -> builder.build(" ", Money.ZERO));
    }

    @Test
    void rejectsInvalidLifecycleTransitionsWithoutChangingStateOrRoom() {
        var booking = booking("B1", "101");
        assertThrows(InvalidStateTransitionException.class, booking::checkOut);
        assertThrows(InvalidStateTransitionException.class, () -> booking.markNoShow(ARRIVAL));
        assertEquals(BookingStatus.PENDING, booking.status());

        confirm(booking);
        assertThrows(InvalidStateTransitionException.class, () -> confirm(booking));
        assertThrows(InvalidStateTransitionException.class, booking::checkOut);
        assertThrows(InvalidStateTransitionException.class, () -> booking.markNoShow(ARRIVAL.minusDays(1)));
        booking.room().changeStatus(RoomStatus.DIRTY);
        assertThrows(RoomNotAvailableException.class, () -> booking.checkIn(ARRIVAL));
        assertEquals(BookingStatus.CONFIRMED, booking.status());
        assertEquals(RoomStatus.DIRTY, booking.room().status());

        booking.room().changeStatus(RoomStatus.AVAILABLE);
        booking.checkIn(ARRIVAL);
        assertThrows(InvalidStateTransitionException.class, () -> booking.cancel(Optional.empty()));
        booking.checkOut();
        assertThrows(InvalidStateTransitionException.class, booking::checkOut);
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        assertEquals(RoomStatus.DIRTY, booking.room().status());
    }

    @Test
    void cancellationAndNoShowReleaseOnlyTheReservedRoomAndDates() {
        var repository = new InMemoryBookingRepository();
        var availability = new BookingAvailability(repository);
        var pending = booking("B1", "101");
        var confirmed = booking("B2", "102");
        confirm(confirmed);
        repository.save(pending);
        repository.save(confirmed);

        var overlap = new DateRange(ARRIVAL.plusDays(1), ARRIVAL.plusDays(4));
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(pending.room(), overlap, null));
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(confirmed.room(), overlap, null));
        assertDoesNotThrow(() -> availability.requireAvailable(new SingleRoom("103", RoomStatus.AVAILABLE), overlap, null));

        pending.cancel(Optional.empty());
        assertDoesNotThrow(() -> availability.requireAvailable(pending.room(), overlap, null));
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(confirmed.room(), overlap, null));
        confirmed.markNoShow(ARRIVAL.plusDays(1));
        assertDoesNotThrow(() -> availability.requireAvailable(confirmed.room(), overlap, null));
        assertTrue(confirmed.refund().isEmpty());
        assertThrows(InvalidStateTransitionException.class, () -> confirmed.cancel(Optional.empty()));
    }

    @Test
    void emptyUndoAndRedoRejectTheActionWithoutAuditEntries() {
        var audit = new AuditLog(Clock.systemUTC());
        var history = new CommandHistory(audit);
        assertThrows(UndoNotAllowedException.class, history::undo);
        assertThrows(UndoNotAllowedException.class, history::redo);
        assertTrue(audit.entries().isEmpty());
    }

    @Test
    void consoleInputRejectsBlankAndInvalidDatesAndKeepsReading() {
        try (var scanner = new Scanner("\n2027-02-30\n2027-03-10\n");
             var output = new PrintStream(new ByteArrayOutputStream())) {
            var input = new ConsoleInput(scanner, output);
            assertThrows(HotelException.class, () -> input.required("Value: "));
            assertThrows(HotelException.class, () -> input.date("Date: "));
            assertEquals(ARRIVAL, input.date("Date: "));
        }
    }

    @Test
    void nullPaymentReceiptMustBeRejectedBeforeConfirmation() {
        var booking = booking("B1", "101");
        assertAll(
                () -> assertThrows(HotelException.class, () -> booking.confirm(null)),
                () -> assertEquals(BookingStatus.PENDING, booking.status()),
                () -> assertTrue(booking.payment().isEmpty())
        );
    }

    @Test
    void nullCancellationArgumentMustBeRejectedBeforeChangingState() {
        var booking = booking("B1", "101");
        assertAll(
                () -> assertThrows(HotelException.class, () -> booking.cancel(null)),
                () -> assertEquals(BookingStatus.PENDING, booking.status()),
                () -> assertTrue(booking.reservesDates())
        );
    }

    private static Booking booking(String id, String roomNumber) {
        return new BookingBuilder().guest(GUEST).room(new SingleRoom(roomNumber, RoomStatus.AVAILABLE))
                .dates(STAY).build(id, Money.ZERO);
    }

    private static void confirm(Booking booking) {
        booking.confirm(new PaymentReceipt("PAYFAST", booking.id(), Optional.empty(), booking.total()));
    }
}
