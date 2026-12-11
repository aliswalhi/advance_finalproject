# HotelHub architecture

The implementation follows the reviewed architecture and the issues found in [the legacy code](LEGACY_ANALYSIS.md). See the [API contract](API_CONTRACT.md) for the entry points and the [PlantUML class diagram](../README.md#external-submission-files) for the class relationships.

## Project layout

| Location | Responsibility |
| --- | --- |
| `HotelHub_Starter/` | Untouched copy of the legacy sources, SDK sources, room file, and starter instructions. |
| `src/main/java/com/hotelhub/` | Implement the new console application with Java 17. |
| `src/main/java/com/thirdparty/` | Include unmodified SDK sources as directed by the starter README and check them against the archive. |
| `src/main/resources/rooms.txt` | Package an unchanged copy of the starter room file for application startup. |
| `src/test/java/com/hotelhub/` | Keep JUnit 5 tests separate from the console acceptance runner. |
| `docs/` | Keep the design, evidence, and contribution and AI usage records. |

Use the usual Maven source layout. Keep the original `rooms.txt` as the input for startup. `Main` creates repositories, clocks, SDK clients, adapters, services, and observers. The other classes receive their dependencies through constructors. An acceptance run should get a fresh app setup with an adjustable date and captured output so it cannot alter a user's console session.

## How the parts fit together

| Package | Main responsibility |
| --- | --- |
| `model`, `builder`, `factory` | Guest, booking, room, value objects, booking construction, and loading room types through registered factories. |
| `pricing`, `refund`, `payment` | Policy and extra calculations, cancellation refund rules, and translation between HotelHub and the SDKs. |
| `service`, `state`, `repository` | Business operations, permitted transitions, and in-memory storage behind interfaces. |
| `notification`, `housekeeping`, `command` | Event listeners, cleaning tasks, and audited undo and redo. |
| `report`, `ui`, `acceptance`, `exception` | Monthly results, role menus, Appendix A scenarios, and application errors. |

The menus gather inputs and call services. `BookingService` checks room eligibility and overlapping dates, asks `PricingService` for a quote, and uses `BookingBuilder` to construct the booking. Date ranges include the check-in date and exclude the checkout date. The quote is stored as an immutable monetary value. It is reused for payment, refunds, and reports.

The pending state allows payment. Confirm only after the active gateway accepts the charge and a receipt is stored. Each receipt identifies the original provider. PayFast returns a status code with no transaction identifier, so the application uses the booking ID as its own payment reference. GlobalPay returns a provider transaction identifier that must be kept for its refund API. Only the adapters translate the vendor responses.

The state objects decide which actions are currently legal. The service supplies the date from the injected clock, runs permitted payment and refund operations, and publishes events after the change succeeds. An event for initial creation gives the guest and audit log the first step required by scenario L5. The SMS listener sends a message only when the guest supplied a phone number. The housekeeping listener creates the checkout task.

Each undoable command holds only the information needed to reverse its own change. The history moves a command between stacks after a successful action. Undo checks the expected state and any room changes since checkout. Before redo, a booking-change command checks that the original state and payment and refund records still match. This keeps a cancellation of an unpaid booking from issuing a refund after an intervening payment. A failed command leaves the stacks intact. Once a refund has been issued, the corresponding cancellation cannot be reversed.

## Pattern participants

| Pattern | Participants |
| --- | --- |
| Factory Method | `RoomFactory`, `SingleRoomFactory`, `DoubleRoomFactory`, `SuiteRoomFactory`, and the registry used by `RoomLoader`. |
| Builder | `BookingBuilder` and `Booking`. |
| Strategy | `PricingPolicy`, `StandardPricingPolicy`, `RamadanPricingPolicy`, `RefundPolicy`, `StandardRefundPolicy`, and `GoldRefundPolicy`. |
| Decorator | `PriceCalculator`, `RoomPriceCalculator`, `ExtraDecorator`, and the three extras. |
| Adapter | `PaymentGateway`, `PayFastAdapter`, and `GlobalPayAdapter`. |
| State | `BookingState` and one implementation per `BookingStatus`. |
| Observer | `BookingEventPublisher`, `BookingObserver`, `EmailObserver`, `SmsObserver`, `HousekeepingObserver`, and `AuditObserver`. |
| Command | `Command`, `CommandHistory`, `BookingChangeCommand`, `CreateBookingCommand`, `CheckInCommand`, `CheckOutCommand`, and `CancelBookingCommand`. |

## Agreed interpretations

The project owner approved the Phase 2 design and supplied these interpretations for cases the PDF leaves open.

1. **Occupancy** counts only room-nights inside the selected month from CONFIRMED, CHECKED_IN, and CHECKED_OUT bookings. PENDING, CANCELLED, and NO_SHOW do not contribute.
2. **Revenue** assigns the stored totals of CONFIRMED, CHECKED_IN, and CHECKED_OUT bookings to the month of check-in. Refunds reduce revenue in the month when they were processed. A refund can make a month's figure negative.
3. **Checkout undo** is refused after housekeeping completes that checkout's task. The explanation must tell the receptionist that the room has already been cleaned.
