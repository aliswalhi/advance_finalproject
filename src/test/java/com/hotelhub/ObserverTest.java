package com.hotelhub;

import com.hotelhub.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ObserverTest {
    private final LocalDate day = LocalDate.of(2027, 3, 10);

    @Test
    void checkOutCreatesOneTaskAndCleaningReturnsTheRoomToAvailable() {
        TestHotel hotel = new TestHotel(day);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        hotel.bookings.checkIn(booking.id());
        hotel.bookings.checkOut(booking.id());
        hotel.housekeeping.createTask(booking.id(), booking.room());
        assertEquals(1, hotel.housekeeping.listTasks().size());
        assertEquals(4, hotel.audit.entries().size());
        hotel.housekeeping.markCleaned(booking.id());
        assertEquals(RoomStatus.AVAILABLE, booking.room().status());
        assertTrue(hotel.housekeeping.findTask(booking.id()).orElseThrow().completed());
    }

    @Test
    void smsRequiresAPhoneWhileEmailAlwaysReceivesTheEvent() {
        TestHotel hotel = new TestHotel(day);
        Booking noPhone = hotel.single(day);
        hotel.bookings.pay(noPhone.id());
        assertTrue(hotel.messages.toString().contains("[Email]"));
        assertFalse(hotel.messages.toString().contains("[SMS]"));
        Guest phone = new Guest("Lina", new Email("lina@example.com"), "5551234", Membership.SILVER);
        Booking withPhone = hotel.bookings.create(hotel.request(noPhone.room(), day.plusDays(3), 1, Membership.SILVER)
                .guest(phone));
        hotel.bookings.pay(withPhone.id());
        assertTrue(hotel.messages.toString().contains("[SMS] To 5551234"));
    }
}
