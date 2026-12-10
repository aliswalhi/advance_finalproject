package com.hotelhub;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.factory.DoubleRoomFactory;
import com.hotelhub.factory.RoomLoader;
import com.hotelhub.model.*;
import com.hotelhub.repository.InMemoryBookingRepository;
import com.hotelhub.service.BookingAvailability;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RoomBookingTest {
    private final LocalDate day = LocalDate.of(2027, 3, 10);
    private final Guest guest = new Guest("Lina", new Email("lina@example.com"), "", Membership.REGULAR);

    @Test
    void loaderUsesRegisteredFactoryAndDefaultsStatus() throws Exception {
        RoomLoader loader = new RoomLoader(Map.of("DOUBLE", new DoubleRoomFactory()));
        var rooms = loader.load(new StringReader("# rooms\nDOUBLE;201\nDOUBLE;202;MAINTENANCE"));
        assertEquals(RoomStatus.AVAILABLE, rooms.get(0).status());
        assertEquals(RoomStatus.MAINTENANCE, rooms.get(1).status());
        assertThrows(HotelException.class, () -> loader.load(new StringReader("DOUBLE;201\nDOUBLE;201")));
    }

    @Test
    void builderRequiresGuestRoomAndDates() {
        assertThrows(HotelException.class, () -> new BookingBuilder().build("B1", Money.ZERO));
    }

    @Test
    void rejectsOverlapAndMaintenanceButAllowsBackToBackStays() {
        Room room = new DoubleRoom("201", RoomStatus.AVAILABLE);
        DateRange firstStay = new DateRange(day, day.plusDays(3));
        var bookings = new InMemoryBookingRepository();
        bookings.save(new BookingBuilder().guest(guest).room(room).dates(firstStay).build("B1", Money.ZERO));
        BookingAvailability availability = new BookingAvailability(bookings);
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(
                room, new DateRange(day.plusDays(2), day.plusDays(5)), null));
        assertDoesNotThrow(() -> availability.requireAvailable(
                room, new DateRange(day.plusDays(3), day.plusDays(5)), null));
        room.changeStatus(RoomStatus.MAINTENANCE);
        assertThrows(RoomNotAvailableException.class, () -> availability.requireAvailable(
                room, new DateRange(day.plusDays(3), day.plusDays(5)), null));
    }
}
