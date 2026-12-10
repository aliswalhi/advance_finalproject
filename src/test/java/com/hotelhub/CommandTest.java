package com.hotelhub;

import com.hotelhub.command.*;
import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class CommandTest {
    private final LocalDate day = LocalDate.of(2027, 3, 10);

    @Test
    void undoesAndRedoesMultipleOperationsAndRecreatesExactlyOneCleaningTask() {
        TestHotel hotel = new TestHotel(day);
        CommandHistory history = new CommandHistory(hotel.audit);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        history.execute(new CheckInCommand(hotel.bookings, booking.id()));
        history.execute(new CheckOutCommand(hotel.bookings, booking.id()));
        history.undo();
        assertEquals(BookingStatus.CHECKED_IN, booking.status());
        assertEquals(RoomStatus.OCCUPIED, booking.room().status());
        assertTrue(hotel.housekeeping.listTasks().isEmpty());
        history.undo();
        assertEquals(BookingStatus.CONFIRMED, booking.status());
        history.redo();
        history.redo();
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        assertEquals(RoomStatus.DIRTY, booking.room().status());
        assertEquals(1, hotel.housekeeping.listTasks().size());
        assertTrue(hotel.audit.entries().stream().anyMatch(entry -> entry.contains("REDO check out")));
    }

    @Test
    void refusedUndoLeavesCompletedCleaningAndRoomIntact() {
        TestHotel hotel = new TestHotel(day);
        CommandHistory history = new CommandHistory(hotel.audit);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        hotel.bookings.checkIn(booking.id());
        history.execute(new CheckOutCommand(hotel.bookings, booking.id()));
        hotel.housekeeping.markCleaned(booking.id());
        var error = assertThrows(UndoNotAllowedException.class, history::undo);
        assertTrue(error.getMessage().contains("already cleaned"));
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        assertEquals(RoomStatus.AVAILABLE, booking.room().status());
    }

    @Test
    void paidRefundCannotBeUndoneOrIssuedTwice() {
        TestHotel hotel = new TestHotel(day.minusDays(9));
        CommandHistory history = new CommandHistory(hotel.audit);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        history.execute(new CancelBookingCommand(hotel.bookings, booking.id()));
        assertEquals(booking.total(), booking.refund().orElseThrow().amount());
        assertThrows(UndoNotAllowedException.class, history::undo);
        assertThrows(InvalidStateTransitionException.class, () -> hotel.bookings.cancel(booking.id()));
        assertEquals(BookingStatus.CANCELLED, booking.status());
    }

    @Test
    void failedNewCommandPreservesRedoAndSuccessfulNewCommandClearsIt() {
        TestHotel hotel = new TestHotel(day);
        CommandHistory history = new CommandHistory(hotel.audit);
        Room room = new SingleRoom("101", RoomStatus.AVAILABLE);
        var first = new CreateBookingCommand(hotel.bookings, hotel.request(room, day, 3, Membership.REGULAR));
        history.execute(first);
        history.undo();
        assertThrows(RuntimeException.class, () -> history.execute(new CheckInCommand(hotel.bookings, first.booking().id())));
        history.redo();
        assertSame(first.booking(), hotel.bookings.requireBooking(first.booking().id()));
        history.undo();
        history.execute(new CreateBookingCommand(hotel.bookings, hotel.request(room, day, 3, Membership.REGULAR)));
        assertThrows(UndoNotAllowedException.class, history::redo);
    }
}
