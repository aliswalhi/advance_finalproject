package com.hotelhub;

import com.hotelhub.acceptance.AcceptanceRunner;
import com.hotelhub.model.BookingStatus;
import com.hotelhub.payment.PayFastAdapter;
import com.hotelhub.ui.ConsoleInput;
import com.hotelhub.ui.ConsoleMenu;
import com.hotelhub.ui.HousekeepingMenu;
import com.hotelhub.ui.ManagerMenu;
import com.hotelhub.ui.ReceptionistMenu;
import com.hotelhub.report.ReportExporter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleRegressionTest {
    @Test
    void wrongGuestAndRoomCanBeCorrectedDuringTheSameBooking() throws Exception {
        Session session = run("""
                1
                2
                Nadia
                nadia@example.com

                REGULAR
                3
                missing@example.com
                nadia@example.com
                101 SINGLE
                101
                2027-03-10
                2027-03-13
                y
                n
                y
                Quiet room
                4
                0
                0
                """);

        assertTrue(session.output().contains("No guest is registered with missing@example.com."));
        assertTrue(session.output().contains("Unknown room number 101 SINGLE."));
        assertTrue(session.output().contains("Check-in (YYYY-MM-DD):"));
        assertTrue(session.output().contains("B1  Nadia <nadia@example.com>  Room 101"));
        var booking = session.hotel().bookings().requireBooking("B1");
        assertEquals(BookingStatus.PENDING, booking.status());
        assertEquals("255.20", booking.total().toString());
        assertEquals("Quiet room", booking.extras().specialRequests());
        assertTrue(booking.extras().extraBed());
        assertTrue(booking.extras().lateCheckout());
        assertFalse(booking.extras().airportPickup());
    }

    @Test
    void zeroReturnsFromRoomSelectionWithoutSavingABooking() throws Exception {
        Session session = run("""
                1
                2
                Nadia
                nadia@example.com

                REGULAR
                3
                nadia@example.com
                0
                4
                0
                0
                """);

        assertTrue(session.output().contains("Booking creation cancelled."));
        assertTrue(session.output().contains("No bookings."));
        assertTrue(session.hotel().bookings().listBookings().isEmpty());
    }

    @Test
    void oversizedReportMonthIsRejectedAndTheMenuStillWorks() throws Exception {
        Session session = run("""
                3
                3
                +999999999-12
                3
                2027-03
                0
                0
                """);

        assertTrue(session.output().contains("Enter a valid month as YYYY-MM."));
        assertTrue(session.output().contains("Occupancy for 2027-03: 0.00%"));
    }

    @Test
    void redoCannotRefundAnInterveningPayment() throws Exception {
        Session session = run("""
                1
                2
                Nadia
                nadia@example.com

                REGULAR
                3
                nadia@example.com
                101
                2027-03-10
                2027-03-13




                8
                B1
                10
                5
                B1
                11
                4
                0
                0
                """);

        assertTrue(session.output().contains("cannot be redone because booking B1 changed after undo."));
        var booking = session.hotel().bookings().requireBooking("B1");
        assertEquals(BookingStatus.CONFIRMED, booking.status());
        assertTrue(booking.payment().isPresent());
        assertTrue(booking.refund().isEmpty());
        assertFalse(session.hotel().audit().entries().stream().anyMatch(entry -> entry.contains("REDO cancel B1")));
    }

    private Session run(String answers) throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2027-03-01T00:00:00Z"), ZoneOffset.UTC);
        ByteArrayOutputStream transcript = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(transcript, true, StandardCharsets.UTF_8);
             Scanner scanner = new Scanner(answers)) {
            Main.Hotel hotel = Main.setup(clock, output, PayFastAdapter.ID);
            ConsoleInput input = new ConsoleInput(scanner, output);
            var receptionist = new ReceptionistMenu(input, output, hotel.rooms(), hotel.guests(), hotel.bookings(),
                    hotel.history());
            var housekeeping = new HousekeepingMenu(input, output, hotel.housekeeping());
            var manager = new ManagerMenu(input, output, hotel.pricing(), hotel.policies(), hotel.payments(),
                    hotel.reports(), new ReportExporter());
            var menu = new ConsoleMenu(input, output, receptionist, housekeeping, manager,
                    new AcceptanceRunner(Main::setup, output));
            menu.run();
            return new Session(hotel, transcript.toString(StandardCharsets.UTF_8));
        }
    }

    private record Session(Main.Hotel hotel, String output) {
    }
}
