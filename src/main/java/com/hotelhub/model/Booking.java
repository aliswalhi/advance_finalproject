package com.hotelhub.model;

import com.hotelhub.exception.HotelException;
import com.hotelhub.payment.PaymentReceipt;
import com.hotelhub.refund.RefundReceipt;
import com.hotelhub.state.BookingState;
import com.hotelhub.state.PendingState;

import java.time.LocalDate;
import java.util.Optional;

public final class Booking {
    private final String id;
    private final Guest guest;
    private final Room room;
    private final DateRange dates;
    private final BookingExtras extras;
    private final Money total;
    private BookingState state = new PendingState();
    private PaymentReceipt payment;
    private RefundReceipt refund;

    public Booking(String id, Guest guest, Room room, DateRange dates, BookingExtras extras, Money total) {
        if (id == null || id.isBlank() || guest == null || room == null || dates == null || extras == null
                || total == null) {
            throw new HotelException("Booking ID, guest, room, dates, extras and total are required.");
        }
        this.id = id;
        this.guest = guest;
        this.room = room;
        this.dates = dates;
        this.extras = extras;
        this.total = total;
    }

    public String id() {
        return id;
    }

    public Guest guest() {
        return guest;
    }

    public Room room() {
        return room;
    }

    public DateRange dates() {
        return dates;
    }

    public BookingExtras extras() {
        return extras;
    }

    public Money total() {
        return total;
    }

    public boolean reservesDates() {
        return state.reservesDates();
    }

    public boolean countsInReport() {
        return state.countsInReport();
    }

    public BookingStatus status() {
        return state.status();
    }

    public Optional<PaymentReceipt> payment() {
        return Optional.ofNullable(payment);
    }

    public Optional<RefundReceipt> refund() {
        return Optional.ofNullable(refund);
    }

    public void requirePayable() {
        state.pay();
    }

    public void confirm(PaymentReceipt receipt) {
        if (receipt == null) {
            throw new HotelException("Payment receipt is required.");
        }
        state = state.pay();
        payment = receipt;
    }

    public void checkIn(LocalDate today) {
        state = state.checkIn(this, today);
        room.changeStatus(RoomStatus.OCCUPIED);
    }

    public void checkOut() {
        state = state.checkOut();
        room.changeStatus(RoomStatus.DIRTY);
    }

    public void requireCancellable() {
        state.cancel();
    }

    public boolean refundsOnCancel() {
        return state.refundsOnCancel();
    }

    public void cancel(Optional<RefundReceipt> receipt) {
        if (receipt == null) {
            throw new HotelException("Use Optional.empty() when there is no refund receipt.");
        }
        state = state.cancel();
        refund = receipt.orElse(null);
    }

    public void markNoShow(LocalDate today) {
        state = state.markNoShow(this, today);
    }

    public Snapshot snapshot() {
        return new Snapshot(this, state, payment, refund);
    }

    public void restore(Snapshot snapshot) {
        if (snapshot.booking != this) {
            throw new HotelException("The saved state belongs to a different booking.");
        }
        state = snapshot.state;
        payment = snapshot.payment;
        refund = snapshot.refund;
    }

    public static final class Snapshot {
        private final Booking booking;
        private final BookingState state;
        private final PaymentReceipt payment;
        private final RefundReceipt refund;

        private Snapshot(Booking booking, BookingState state, PaymentReceipt payment, RefundReceipt refund) {
            this.booking = booking;
            this.state = state;
            this.payment = payment;
            this.refund = refund;
        }

        public boolean matches(Booking current) {
            // Replaying a valid transition may create a new instance of the same state.
            return booking == current && state.status() == current.state.status()
                    && payment == current.payment && refund == current.refund;
        }
    }
}
