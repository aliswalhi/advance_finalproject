package com.hotelhub;

import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.InvalidEmailException;
import com.hotelhub.model.DateRange;
import com.hotelhub.model.Email;
import com.hotelhub.model.Guest;
import com.hotelhub.model.Membership;
import com.hotelhub.model.Money;
import com.hotelhub.repository.InMemoryGuestRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DomainTest {
    @Test
    void dateRangesRejectEmptyAndReversedStays() {
        LocalDate date = LocalDate.of(2027, 3, 10);
        assertThrows(HotelException.class, () -> new DateRange(date, date));
        assertThrows(HotelException.class, () -> new DateRange(date, date.minusDays(1)));
    }

    @Test
    void adjacentStaysDoNotOverlapAndOnlySharedNightsAreCounted() {
        LocalDate start = LocalDate.of(2027, 3, 10);
        DateRange first = new DateRange(start, start.plusDays(3));
        assertEquals(3, first.nights());
        assertFalse(first.overlaps(new DateRange(start.plusDays(3), start.plusDays(5))));
        assertEquals(1, first.nightsWithin(new DateRange(start.plusDays(2), start.plusDays(5))));
    }

    @Test
    void invalidEmailIsRejectedAndPhoneIsOptional() {
        assertThrows(InvalidEmailException.class, () -> new Email("ahmad.mail.com"));
        Guest guest = new Guest("Lina", new Email("lina@example.com"), null, Membership.GOLD);
        assertTrue(guest.phoneNumber().isEmpty());
    }

    @Test
    void moneyRoundsHalfUp() {
        assertEquals(new BigDecimal("12.35"), new Money(new BigDecimal("12.345")).amount());
    }

    @Test
    void guestRepositoryReturnsAnUnmodifiableList() {
        var guests = new InMemoryGuestRepository();
        Guest guest = new Guest("Lina", new Email("lina@example.com"), "", Membership.GOLD);
        guests.save(guest);
        assertEquals(guest, guests.find(guest.email()).orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> guests.findAll().clear());
    }
}
