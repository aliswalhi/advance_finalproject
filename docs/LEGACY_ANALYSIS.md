# HotelHub legacy analysis

This Part A review uses the original [legacy-hotel sources](../HotelHub_Starter/legacy-hotel/) and the execution steps in the [starter README](../HotelHub_Starter/README.md).

## Baseline

The eight legacy Java files compiled with Java 17.0.18, and `Main` exited successfully. The demo booked three rooms, printed an availability error for the second Double, cancelled the Single, wrote `report.txt` for the two remaining bookings, and cleaned room 101. The MySQL and SMTP lines came from local simulations. The demo stayed in a temporary directory so the source folder would stay clean.

Separate probes reproduced six observations. A maintenance room threw on a normal price lookup, the housekeeping implementation threw on a method it inherited from the shared interface, and an invalid email was accepted. A comma in the guest name caused the cancellation notice to go to the wrong address and reported a refund of 0.50. One mock database instance could modify another through the returned table. An initial probe expected the comma to trigger an exception during cancellation. The corrected probe checks the two incorrect outputs that actually occurred.

## Design problems

| # | File and method | Problem | Principle or smell | Consequence |
| --- | --- | --- | --- | --- |
| 1 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L27), `bookRoom` | Finds a room, applies pricing, stores the booking, sends an email and formats a receipt in one method. | Single Responsibility Principle | A change to email or receipt formatting sends developers into the same method as availability and pricing. |
| 2 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L18), constructor and `bookRoom` | The manager hard-codes room creation and branches on room type to add breakfast or suite charges. | Open/Closed Principle | Adding a room type requires editing existing manager code in multiple places. |
| 3 | [MaintenanceRoom.java](../HotelHub_Starter/legacy-hotel/MaintenanceRoom.java#L8) and [Room.java](../HotelHub_Starter/legacy-hotel/Room.java#L15), `getPrice` and `setPrice` | A `Room` exposes ordinary price access and mutation. Its maintenance subtype throws for both operations. | Liskov Substitution Principle | Code using the base type needs a subtype guard. `bookRoom` uses `instanceof` to skip maintenance rooms. |
| 4 | [HotelService.java](../HotelHub_Starter/legacy-hotel/HotelService.java#L7) and [HousekeepingStaff.java](../HotelHub_Starter/legacy-hotel/HousekeepingStaff.java#L10), `bookRoom`, `cancelBooking`, `generateMonthlyReport`, and `sendPromotionalEmails` | The shared interface requires booking, reporting, and marketing operations from a class that only cleans rooms. | Interface Segregation Principle | Two methods throw and two quietly do nothing, although callers see all of them on the same interface. |
| 5 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L15), field initializers used by `bookRoom` and `cancelBooking` | The manager constructs its own `MySqlDatabase` and `EmailSender`. | Dependency Inversion Principle | Tests and callers cannot replace persistence or notifications without changing the manager. |
| 6 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L74), `bookRoom`, `cancelBooking`, `generateMonthlyReport`, and `isBooked` | A booking is stored as a comma-separated string. Readers rely on numeric field positions. | Primitive obsession | The name `Baker, Sam` shifts positions. Cancellation emails ` Sam` and calculates the refund using nights as if they were the original price. |
| 7 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L45), `bookRoom`, `cancelBooking`, and `generateMonthlyReport` | Money is calculated and persisted as `double`. Two decimals are applied only when presenting some amounts. | Floating-point arithmetic for money | The stored two-night Double total was `208.79999999999998`, while the receipt displayed 208.80. |
| 8 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L155), `bookRoom` and `isBooked` | Bookings have a night count but no check-in or checkout dates. Any booking row for a room makes it unavailable. | Missing domain model | The system cannot distinguish an overlap from a later or back-to-back stay. |
| 9 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L61), `bookRoom` | Summer pricing reads `LocalDate.now()` and uses the current month. | Hidden time dependency | A quote depends on when the program runs. The guest's check-in month cannot determine the summer adjustment. |
| 10 | [Room.java](../HotelHub_Starter/legacy-hotel/Room.java#L5) and [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L122), `cleanRoom` | The room exposes a public `clean` field. Any caller can change it without a room operation. | Broken encapsulation | The model cannot enforce a cleaning transition or keep a task in sync when the flag is changed. |
| 11 | [MySqlDatabase.java](../HotelHub_Starter/legacy-hotel/MySqlDatabase.java#L22), `selectAll` | The mock returns its static backing list directly. | Exposed mutable state | A caller can bypass `insert` and `delete`, affecting every database instance and any test sharing the process. |
| 12 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L132), `generateMonthlyReport` | The report sums every row still in the map. It takes no month and measures no occupancy. | Incomplete reporting | A report labeled monthly can include bookings from any time, and it loses the financial history of cancelled bookings. |
| 13 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L27), `bookRoom` | The method validates name and nights but passes the email straight to the sender. | Missing validation | Invalid addresses enter the booking record and notifications are sent to them. |
| 14 | [HotelManager.java](../HotelHub_Starter/legacy-hotel/HotelManager.java#L108), `cancelBooking` | The refund depends on a name prefix and the length of stay. It is printed in an email without a payment transaction. | Business-rule and integration defect | The method cannot calculate a refund from notice before arrival or return money through the original provider. |

## Three original examples and implemented fixes

### 1. Keep room type and room status separate

The original `MaintenanceRoom.getPrice()` rejects an inherited operation.

```java
public double getPrice() {
    throw new IllegalStateException("Room " + number + " is under maintenance");
}
```

`SuiteRoom.nightlyCharge()` returns its normal price regardless of status. `BookingAvailability.requireAvailable()` rejects a room whose status is MAINTENANCE. `RoomBookingTest` and L3 verify the separate eligibility check.

### 2. Inject persistence and notification dependencies

The original `HotelManager` constructs both collaborators.

```java
private MySqlDatabase db = new MySqlDatabase();
private EmailSender email = new EmailSender();
```

`BookingService` receives `BookingRepository` and `BookingEventPublisher` in its constructor. `Main.setup()` supplies the in-memory repository and registers each observer. `ObserverTest` inspects captured messages and audit entries independently from the booking data.

### 3. Store a booking as structured data

The original `HotelManager.cancelBooking()` depends on three fixed field positions.

```java
String[] parts = row.split(",");
double total = Double.parseDouble(parts[4]);
int nights = Integer.parseInt(parts[3]);
```

`Booking` stores a `Guest`, `DateRange`, and immutable `Money` total. `RefundService` and its strategies read typed fields, and `EmailObserver` reads the typed guest email. Refund scenarios R1–R5 exercise the stored total. Punctuation in a guest name no longer changes which field the cancellation or email code reads.
