package com.hotelhub;

import com.hotelhub.acceptance.AcceptanceRunner;
import com.hotelhub.command.CommandHistory;
import com.hotelhub.exception.HotelException;
import com.hotelhub.factory.*;
import com.hotelhub.housekeeping.HousekeepingObserver;
import com.hotelhub.housekeeping.HousekeepingService;
import com.hotelhub.model.*;
import com.hotelhub.notification.*;
import com.hotelhub.payment.*;
import com.hotelhub.pricing.*;
import com.hotelhub.refund.*;
import com.hotelhub.report.ReportExporter;
import com.hotelhub.report.ReportService;
import com.hotelhub.repository.*;
import com.hotelhub.service.BookingAvailability;
import com.hotelhub.service.BookingService;
import com.hotelhub.ui.*;
import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try {
            var acceptance = new AcceptanceRunner(Main::setup, System.out);
            if (args.length == 1 && args[0].equals("--acceptance")) {
                if (acceptance.runAll().stream().anyMatch(result -> !result.passed())) {
                    System.exit(1);
                }
                return;
            }
            Clock clock = configuredClock();
            Hotel hotel = setup(clock, System.out, System.getProperty("hotelhub.provider", PayFastAdapter.ID));
            try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
                ConsoleInput input = new ConsoleInput(scanner, System.out);
                ConsoleMenu menu = new ConsoleMenu(input, System.out,
                        new ReceptionistMenu(input, System.out, hotel.rooms(), hotel.guests(), hotel.bookings(),
                                hotel.history()),
                        new HousekeepingMenu(input, System.out, hotel.housekeeping()),
                        new ManagerMenu(input, System.out, hotel.pricing(), hotel.policies(), hotel.payments(),
                                hotel.reports(), new ReportExporter()), acceptance);
                menu.run();
            }
        } catch (IOException | HotelException | DateTimeParseException e) {
            System.err.println("HotelHub could not start: " + e.getMessage());
            System.exit(1);
        }
    }

    public static Hotel setup(Clock clock, PrintStream output, String provider) throws IOException {
        var rooms = new InMemoryRoomRepository();
        var guests = new InMemoryGuestRepository();
        var bookings = new InMemoryBookingRepository();
        var housekeeping = new HousekeepingService(new InMemoryHousekeepingRepository());
        loadRooms(rooms, housekeeping);

        var policies = Map.<String, PricingPolicy>of("STANDARD", new StandardPricingPolicy(),
                "RAMADAN", new RamadanPricingPolicy());
        var pricing = new PricingService(policies.get("STANDARD"));
        var gateways = Map.<String, PaymentGateway>of(
                PayFastAdapter.ID, new PayFastAdapter(new PayFastClient(), "demo", "USD"),
                GlobalPayAdapter.ID, new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD"));
        var payments = new PaymentService(gateways, provider);
        var standardRefund = new StandardRefundPolicy();
        var refunds = new RefundService(payments, Map.of(Membership.REGULAR, standardRefund,
                Membership.SILVER, standardRefund, Membership.GOLD, new GoldRefundPolicy()));

        var audit = new AuditLog(clock);
        var events = new BookingEventPublisher(List.of(new HousekeepingObserver(housekeeping),
                new EmailObserver(output), new SmsObserver(output), new AuditObserver(audit)));
        var service = new BookingService(bookings, new BookingAvailability(bookings), pricing, payments, refunds,
                clock, events, housekeeping);

        return new Hotel(rooms, guests, service, pricing, policies, payments, housekeeping, audit,
                new CommandHistory(audit), new ReportService(bookings, rooms));
    }

    private static void loadRooms(RoomRepository rooms, HousekeepingService housekeeping) throws IOException {
        var loader = new RoomLoader(Map.of("SINGLE", new SingleRoomFactory(), "DOUBLE", new DoubleRoomFactory(),
                "SUITE", new SuiteRoomFactory()));
        var resource = Main.class.getResourceAsStream("/rooms.txt");
        if (resource == null) {
            throw new HotelException("The required rooms.txt resource is missing.");
        }
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            for (Room room : loader.load(reader)) {
                rooms.save(room);
                if (room.status() == RoomStatus.DIRTY) {
                    housekeeping.createTask("INITIAL-" + room.number(), room);
                }
            }
        }
    }

    private static Clock configuredClock() {
        ZoneId zone = ZoneId.systemDefault();
        String date = System.getProperty("hotelhub.date");
        if (date == null) {
            return Clock.system(zone);
        }
        return Clock.fixed(LocalDate.parse(date).atStartOfDay(zone).toInstant(), zone);
    }

    public record Hotel(RoomRepository rooms, GuestRepository guests, BookingService bookings, PricingService pricing,
                        Map<String, PricingPolicy> policies, PaymentService payments, HousekeepingService housekeeping,
                        AuditLog audit, CommandHistory history, ReportService reports) {
    }
}
