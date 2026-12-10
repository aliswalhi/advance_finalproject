package com.hotelhub.service;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.exception.HotelException;
import com.hotelhub.exception.UndoNotAllowedException;
import com.hotelhub.housekeeping.HousekeepingService;
import com.hotelhub.model.Booking;
import com.hotelhub.model.BookingStatus;
import com.hotelhub.model.Money;
import com.hotelhub.model.RoomStatus;
import com.hotelhub.notification.BookingEvent;
import com.hotelhub.notification.BookingEventPublisher;
import com.hotelhub.payment.PaymentReceipt;
import com.hotelhub.payment.PaymentService;
import com.hotelhub.pricing.PricingService;
import com.hotelhub.refund.RefundReceipt;
import com.hotelhub.refund.RefundService;
import com.hotelhub.repository.BookingRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class BookingService {
    private final BookingRepository bookings;
    private final BookingAvailability availability;
    private final PricingService pricing;
    private final PaymentService payments;
    private final RefundService refunds;
    private final Clock clock;
    private final BookingEventPublisher events;
    private final HousekeepingService housekeeping;
    private int nextId = 1;

    public BookingService(BookingRepository bookings, BookingAvailability availability, PricingService pricing,
                          PaymentService payments, RefundService refunds, Clock clock, BookingEventPublisher events,
                          HousekeepingService housekeeping) {
        this.bookings = bookings;
        this.availability = availability;
        this.pricing = pricing;
        this.payments = payments;
        this.refunds = refunds;
        this.clock = clock;
        this.events = events;
        this.housekeeping = housekeeping;
    }

    public synchronized Booking create(BookingBuilder builder) {
        builder.validate();
        availability.requireAvailable(builder.room(), builder.dates(), null);
        Money total = pricing.quote(builder.room(), builder.guest(), builder.dates(), builder.extras());
        Booking booking = builder.build("B" + nextId++, total);
        bookings.save(booking);
        publish(booking, null, BookingEvent.Kind.CHANGE);
        return booking;
    }

    public synchronized void pay(String bookingId) {
        Booking booking = requireBooking(bookingId);
        BookingStatus previous = booking.status();
        booking.requirePayable();
        PaymentReceipt receipt = payments.pay(booking.id(), booking.total());
        booking.confirm(receipt);
        publish(booking, previous, BookingEvent.Kind.CHANGE);
    }

    public synchronized void checkIn(String bookingId) {
        Booking booking = requireBooking(bookingId);
        BookingStatus previous = booking.status();
        booking.checkIn(LocalDate.now(clock));
        publish(booking, previous, BookingEvent.Kind.CHANGE);
    }

    public synchronized void checkOut(String bookingId) {
        Booking booking = requireBooking(bookingId);
        BookingStatus previous = booking.status();
        booking.checkOut();
        publish(booking, previous, BookingEvent.Kind.CHECKOUT);
    }

    public synchronized Money cancel(String bookingId) {
        Booking booking = requireBooking(bookingId);
        BookingStatus previous = booking.status();
        booking.requireCancellable();
        Optional<RefundReceipt> refund = Optional.empty();
        if (booking.refundsOnCancel()) {
            refund = refunds.process(booking, booking.payment().orElseThrow(), LocalDate.now(clock));
        }
        booking.cancel(refund);
        publish(booking, previous, BookingEvent.Kind.CHANGE);
        return refund.map(RefundReceipt::amount).orElse(Money.ZERO);
    }

    public synchronized void markNoShow(String bookingId) {
        Booking booking = requireBooking(bookingId);
        BookingStatus previous = booking.status();
        booking.markNoShow(LocalDate.now(clock));
        publish(booking, previous, BookingEvent.Kind.CHANGE);
    }

    public Booking requireBooking(String bookingId) {
        return bookings.find(bookingId).orElseThrow(() -> new HotelException("Unknown booking " + bookingId + "."));
    }

    public List<Booking> listBookings() {
        return bookings.findAll();
    }

    public synchronized void undoCreate(String id, Booking.Snapshot after) {
        requireUndoable(id, after);
        bookings.remove(id);
    }

    public synchronized void restoreCreated(Booking booking) {
        if (bookings.find(booking.id()).isPresent()) {
            throw new UndoNotAllowedException("That booking is already stored.");
        }
        availability.requireAvailable(booking.room(), booking.dates(), null);
        bookings.save(booking);
        publish(booking, null, BookingEvent.Kind.CHANGE);
    }

    public synchronized void undoCheckIn(String id, Booking.Snapshot before, Booking.Snapshot after) {
        Booking booking = requireUndoable(id, after);
        if (booking.room().status() != RoomStatus.OCCUPIED) {
            throw new UndoNotAllowedException("Check-in cannot be undone because the room status has changed.");
        }
        booking.room().changeStatus(RoomStatus.AVAILABLE);
        restore(booking, before);
    }

    public synchronized void undoCheckOut(String id, Booking.Snapshot before, Booking.Snapshot after) {
        Booking booking = requireUndoable(id, after);
        housekeeping.removeForCheckoutUndo(id);
        booking.room().changeStatus(RoomStatus.OCCUPIED);
        restore(booking, before);
    }

    public synchronized void undoCancel(String id, Booking.Snapshot before, Booking.Snapshot after) {
        Booking booking = requireUndoable(id, after);
        if (booking.refund().isPresent()) {
            throw new UndoNotAllowedException("Cancellation cannot be undone because the refund has already been paid.");
        }
        availability.requireAvailable(booking.room(), booking.dates(), id);
        restore(booking, before);
    }

    private Booking requireUndoable(String id, Booking.Snapshot after) {
        Booking booking = requireBooking(id);
        if (!after.matches(booking)) {
            throw new UndoNotAllowedException("The booking changed after this command and cannot be undone.");
        }
        return booking;
    }

    private void restore(Booking booking, Booking.Snapshot before) {
        BookingStatus previous = booking.status();
        booking.restore(before);
        publish(booking, previous, BookingEvent.Kind.CHANGE);
    }

    private void publish(Booking booking, BookingStatus previous, BookingEvent.Kind kind) {
        events.publish(new BookingEvent(booking.id(), booking.guest(), booking.room(), Optional.ofNullable(previous),
                booking.status(), clock.instant(), kind));
    }
}
