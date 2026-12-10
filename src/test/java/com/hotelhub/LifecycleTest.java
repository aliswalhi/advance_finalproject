package com.hotelhub;

import com.hotelhub.exception.InvalidStateTransitionException;
import com.hotelhub.exception.PaymentException;
import com.hotelhub.exception.RoomNotAvailableException;
import com.hotelhub.model.*;
import com.hotelhub.payment.GlobalPayAdapter;
import com.hotelhub.payment.PayFastAdapter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LifecycleTest {
    private final LocalDate day = LocalDate.of(2027, 3, 10);

    @Test
    void paymentCheckInAndCheckoutUseStateRules() {
        TestHotel hotel = new TestHotel(day);
        Booking booking = hotel.single(day);
        assertThrows(InvalidStateTransitionException.class, () -> hotel.bookings.checkIn(booking.id()));
        hotel.bookings.pay(booking.id());
        assertThrows(InvalidStateTransitionException.class, () -> hotel.bookings.pay(booking.id()));
        hotel.bookings.checkIn(booking.id());
        assertEquals(RoomStatus.OCCUPIED, booking.room().status());
        hotel.bookings.checkOut(booking.id());
        assertEquals(BookingStatus.CHECKED_OUT, booking.status());
        assertEquals(RoomStatus.DIRTY, booking.room().status());
    }

    @Test
    void declinedPaymentLeavesBookingPendingAndCanBeRetried() {
        TestHotel hotel = new TestHotel(day);
        Booking booking = hotel.bookings.create(hotel.request(new SuiteRoom("301", RoomStatus.AVAILABLE),
                LocalDate.of(2027, 11, 1), 20, Membership.REGULAR));
        hotel.payments.selectProvider(GlobalPayAdapter.ID);
        assertThrows(PaymentException.class, () -> hotel.bookings.pay(booking.id()));
        assertEquals(BookingStatus.PENDING, booking.status());
        assertTrue(booking.payment().isEmpty());
        hotel.payments.selectProvider(PayFastAdapter.ID);
        hotel.bookings.pay(booking.id());
        assertEquals(BookingStatus.CONFIRMED, booking.status());
    }

    @Test
    void rejectsDirtyRoomsAndCheckInOnTheWrongDay() {
        TestHotel hotel = new TestHotel(day);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        booking.room().changeStatus(RoomStatus.DIRTY);
        assertThrows(RoomNotAvailableException.class, () -> hotel.bookings.checkIn(booking.id()));
        Booking tomorrow = hotel.single(day.plusDays(3));
        hotel.bookings.pay(tomorrow.id());
        assertThrows(InvalidStateTransitionException.class, () -> hotel.bookings.checkIn(tomorrow.id()));
    }

    @Test
    void confirmedNoShowHasNoRefundAndReleasesDates() {
        TestHotel hotel = new TestHotel(day);
        Booking booking = hotel.single(day);
        hotel.bookings.pay(booking.id());
        hotel.bookings.markNoShow(booking.id());
        assertEquals(BookingStatus.NO_SHOW, booking.status());
        assertTrue(booking.refund().isEmpty());
        assertFalse(booking.reservesDates());
        assertThrows(InvalidStateTransitionException.class, () -> hotel.bookings.cancel(booking.id()));
        assertDoesNotThrow(() -> hotel.single(day));
    }
}
