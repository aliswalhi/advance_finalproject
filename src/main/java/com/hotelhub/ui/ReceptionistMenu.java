package com.hotelhub.ui;

import com.hotelhub.builder.BookingBuilder;
import com.hotelhub.command.*;
import com.hotelhub.exception.HotelException;
import com.hotelhub.model.*;
import com.hotelhub.repository.GuestRepository;
import com.hotelhub.repository.RoomRepository;
import com.hotelhub.service.BookingService;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.Locale;

public final class ReceptionistMenu {
    private final ConsoleInput input;
    private final PrintStream out;
    private final RoomRepository rooms;
    private final GuestRepository guests;
    private final BookingService bookings;
    private final CommandHistory history;

    public ReceptionistMenu(ConsoleInput input, PrintStream out, RoomRepository rooms, GuestRepository guests,
                            BookingService bookings, CommandHistory history) {
        this.input = input;
        this.out = out;
        this.rooms = rooms;
        this.guests = guests;
        this.bookings = bookings;
        this.history = history;
    }

    public void run() {
        while (true) {
            out.println("""

                    Receptionist
                    1. List rooms
                    2. Create guest
                    3. Create booking
                    4. List bookings
                    5. Make payment
                    6. Check in
                    7. Check out
                    8. Cancel booking
                    9. Mark no-show
                    10. Undo
                    11. Redo
                    0. Return to main menu""");
            try {
                switch (input.read("Choose: ")) {
                    case "1" -> listRooms();
                    case "2" -> createGuest();
                    case "3" -> createBooking();
                    case "4" -> listBookings();
                    case "5" -> {
                        bookings.pay(bookingId());
                        out.println("Payment accepted. Booking confirmed.");
                    }
                    case "6" -> history.execute(new CheckInCommand(bookings, bookingId()));
                    case "7" -> history.execute(new CheckOutCommand(bookings, bookingId()));
                    case "8" -> cancelBooking();
                    case "9" -> bookings.markNoShow(bookingId());
                    case "10" -> {
                        history.undo();
                        out.println("Undo complete.");
                    }
                    case "11" -> {
                        history.redo();
                        out.println("Redo complete.");
                    }
                    case "0" -> {
                        return;
                    }
                    default -> out.println("Choose one of the listed options.");
                }
            } catch (HotelException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void listRooms() {
        for (Room room : rooms.findAll()) {
            out.println(room.number() + "  " + room.type() + "  " + room.status());
        }
    }

    private void createGuest() {
        String name = input.required("Guest name: ");
        Email email = new Email(input.required("Guest email: "));
        if (guests.find(email).isPresent()) {
            throw new HotelException("A guest with that email already exists.");
        }
        String phone = input.read("Phone (optional): ");
        Membership membership;
        try {
            membership = Membership.valueOf(input.required("Membership (REGULAR/SILVER/GOLD): ")
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new HotelException("Choose REGULAR, SILVER, or GOLD.");
        }
        guests.save(new Guest(name, email, phone, membership));
        out.println("Guest saved.");
    }

    private void createBooking() {
        Guest guest = chooseGuest();
        if (guest == null) {
            out.println("Booking creation cancelled.");
            return;
        }
        Room room = chooseRoom();
        if (room == null) {
            out.println("Booking creation cancelled.");
            return;
        }
        LocalDate checkIn = input.date("Check-in (YYYY-MM-DD): ");
        DateRange dates = new DateRange(checkIn, input.date("Checkout (YYYY-MM-DD): "));
        BookingExtras extras = new BookingExtras(input.yes("Extra bed? (y/N): "),
                input.yes("Airport pickup? (y/N): "), input.yes("Late checkout? (y/N): "),
                input.read("Special requests (optional): "));
        BookingBuilder builder = new BookingBuilder().guest(guest).room(room).dates(dates).extras(extras);
        CreateBookingCommand command = new CreateBookingCommand(bookings, builder);
        history.execute(command);
        Booking booking = command.booking();
        out.println("Booking " + booking.id() + " created. Total " + booking.total() + " USD.");
    }

    private Guest chooseGuest() {
        var registered = guests.findAll();
        if (registered.isEmpty()) {
            throw new HotelException("Create a guest with option 2 before booking.");
        }
        out.println("Registered guests:");
        for (Guest guest : registered) {
            out.println(guest.name() + " <" + guest.email() + ">");
        }
        while (true) {
            try {
                String email = input.required("Guest email (0 to return): ");
                if (email.equals("0")) {
                    return null;
                }
                return guests.find(new Email(email))
                        .orElseThrow(() -> new HotelException("No guest is registered with " + email + "."));
            } catch (HotelException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private Room chooseRoom() {
        out.println("Rooms (enter only the number in the first column):");
        listRooms();
        while (true) {
            try {
                String number = input.required("Room number (0 to return): ");
                if (number.equals("0")) {
                    return null;
                }
                return rooms.find(number)
                        .orElseThrow(() -> new HotelException("Unknown room number " + number + "."));
            } catch (HotelException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void listBookings() {
        var saved = bookings.listBookings();
        if (saved.isEmpty()) {
            out.println("No bookings.");
        }
        for (Booking booking : saved) {
            out.printf("%s  %s <%s>  Room %s  %s to %s  %s  %s USD%n", booking.id(), booking.guest().name(),
                    booking.guest().email(), booking.room().number(), booking.dates().checkIn(),
                    booking.dates().checkOut(), booking.status(), booking.total());
        }
    }

    private void cancelBooking() {
        CancelBookingCommand command = new CancelBookingCommand(bookings, bookingId());
        history.execute(command);
        out.println("Booking cancelled. Refund " + command.refund() + " USD.");
    }

    private String bookingId() {
        return input.required("Booking ID (see List bookings): ").toUpperCase(Locale.ROOT);
    }
}
