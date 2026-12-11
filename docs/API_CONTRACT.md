# HotelHub API contract

These are the application entry points used by the console, acceptance runner, and tests.

## Rooms, guests, and bookings

| Entry point | Expected behavior |
| --- | --- |
| `RoomFactory.create(String number, RoomStatus status) → Room` | Create the registered room type. Room-specific methods provide the nightly and one-time charges. |
| `RoomLoader.load(Path path)` or `load(Reader source) → List<Room>` | Read `TYPE;NUMBER[;STATUS]`, skip blank and comment lines, default the status to AVAILABLE, and identify invalid entries by line number. Register a factory to add a type. |
| `DateRange(LocalDate checkIn, LocalDate checkOut)` | Require checkout after check-in. `nights()` counts dates in the range. `overlaps(DateRange)` allows two ranges to meet at an endpoint. |
| `Email(String value)` | Validate and store the address. A guest may be registered with an empty phone number. |
| `BookingService.create(BookingBuilder builder) → Booking` | Validate booking input before saving. Reject maintenance and overlapping active reservations, quote the stay, and build and save the pending booking with that total. |
| `BookingBuilder.build(String id, Money total) → Booking` | Require the guest, room, date range, and completed quote. Support the three paid extras and special requests. |

Repository contracts expose lookup and listing through narrow interfaces. Booking and housekeeping repositories support removal during undo. Listings are unmodifiable. Rooms use room numbers, guests use email addresses, and checkout tasks use their booking IDs. The receptionist rejects a duplicate guest email.

## Pricing and payments

| Entry point | Expected behavior |
| --- | --- |
| `PriceCalculator.calculate(DateRange dates) → BigDecimal` | Calculate the exact room and extras subtotal. Each extra wraps another calculator. |
| `PricingPolicy.adjust(BigDecimal subtotal, Guest guest, DateRange dates) → BigDecimal` | Apply the active policy adjustments using dates and membership. Carry the full precision to the pricing service. |
| `PricingService.quote(Room room, Guest guest, DateRange dates, BookingExtras extras) → Money` | Apply VAT and round the final total to 2 decimals using HALF_UP. `setPolicy(PricingPolicy)` affects future quotes. |
| `PaymentGateway.pay(String bookingId, Money amount) → PaymentReceipt` | Use the booking ID as an application reference. Return a receipt only after success. Translate SDK failures to an application exception. |
| `PaymentGateway.refund(PaymentReceipt receipt, Money amount)` | Translate a positive refund into the SDK operation for the original payment. Zero refunds need no SDK call. |
| `PaymentService.selectProvider(String providerId)` | Select from the injected registry. The payment service uses the configured provider on startup. |
| `RefundPolicy.amount(Booking booking, LocalDate today) → Money` | For a confirmed cancellation, calculate a refund from the stored total with HALF_UP rounding. The state determines eligibility before the refund policy runs. |

The starter SDK contract is fixed.

| SDK | Charge | Refund |
| --- | --- | --- |
| PayFast | `makeTxn(String merchantKey, long amountInCents, String currencyIso)` returns 0 for success, 402 for a non-positive amount, or 451 for an amount above 500,000 cents. | `reverseTxn(String merchantKey, long amountInCents)` returns 0 or 402. It accepts an amount and provides no provider transaction ID. |
| GlobalPay | `charge(String apiToken, BigDecimal amount, String currency, String reference)` returns a transaction ID and throws `GlobalPayException` for a non-positive amount or an amount above 3,000.00. | `refund(String apiToken, String transactionId, BigDecimal amount)` takes the original GlobalPay ID and throws `GlobalPayException` for a non-positive amount. |

## State changes and commands

| Operation | Allowed behavior |
| --- | --- |
| `BookingService.pay(String bookingId)` | PENDING only. If the charge fails, the booking remains PENDING. On success, save the payment and confirm the booking. |
| `BookingService.checkIn(String bookingId)` | CONFIRMED on its check-in date, with a room ready to use. Make the room OCCUPIED. |
| `BookingService.checkOut(String bookingId)` | CHECKED_IN only. Make the room DIRTY and publish the checkout event so housekeeping can add its task. |
| `BookingService.cancel(String bookingId) → Money` | PENDING or CONFIRMED. Calculate and process a positive refund before recording the cancellation. A failed refund surfaces as an error while the booking remains confirmed. |
| `BookingService.markNoShow(String bookingId)` | CONFIRMED on or after check-in. Release the booking without a refund. |
| `BookingEventPublisher.publish(BookingEvent event)` | Send a successful state change to the registered observers. A creation event records the initial PENDING state. |
| `HousekeepingService.markCleaned(String taskId)` | Complete the task and return the dirty room to AVAILABLE when the task still belongs to its current checkout. |
| `CommandHistory.execute(Command command)`, `undo()`, `redo()` | Apply only valid commands, record successful actions in the audit log, and keep stacks intact on failure. A successful new command clears redo. |

Commands should use checked service operations for restoring state. A checkout undo restores the booking and room together and removes that checkout's task. Checkout redo creates one task again. Refunded cancellations and stale undo operations need an application error with a reason. Creation redo should preserve the booking ID and stored quote and recheck the room's availability.

Redo of a booking-change command requires the same booking, lifecycle status, payment and refund records as before its original execution. A stale cancellation redo reports the changed booking and leaves its payment and status intact.

## Reports and acceptance

- `ReportService.monthly(YearMonth month) → MonthlyReport` calculates occupancy and revenue. The manager menu accepts a four-digit year and two-digit month in `YYYY-MM` format. `ReportExporter.export(MonthlyReport report, Path path)` writes the report text displayed by the manager. See [the agreed interpretations](ARCHITECTURE.md#agreed-interpretations) for reporting and checkout undo.
- `AcceptanceRunner.runAll() → List<ScenarioResult>` exercises the real services in isolated fixtures and prints the Appendix A IDs, expected and actual values, and a tally. Fixed clocks let the scenarios run on any day.
