# Manual console verification

Verified 10 December 2026 with Java 17.0.18 and Maven 3.9.11.

- **189 final console checkpoints passed** across nine menu sessions and one noninteractive JAR run. Four separate baseline probes reproduced the original behavior.
- **3 confirmed application defects fixed.** The usual successful booking path was verified before the changes.
- **31 JUnit tests passed**, with zero failures, errors, or skips. This includes four new console regressions and the 27 existing tests.
- **24 of 24 Appendix A scenarios passed** through main-menu option 4 and through the packaged JAR's `--acceptance` argument.

## Build verification

The in-place clean build failed because a running HotelHub process held the original JAR open. Maven built an isolated copy of the same source successfully, and the rebuilt JAR was copied to `target/hotelhub-verified.jar`. The running console was left open.

Maven ran `clean package` on all 92 production sources and 11 test source files with **BUILD SUCCESS**. That verification used the generated file `target/hotelhub-verified.jar`.

SHA-256: `A92BEB00718E7A3AA07F64F7E4C43E7F16B266A96E80A98682AF752C8B245183`.

The delivered JAR's changed class entries were compared with the fresh Maven class output. The source snapshot used for the build matched the workspace by SHA-256. The 12 original starter files, both compiled SDK source copies, and the packaged room resource matched the starter archive.

## Baseline findings and fixes

| Probe | Input and actual output before the fix | Root cause and fix |
| --- | --- | --- |
| Normal booking | Nadia, `nadia@example.com`, room `101`, `2027-03-10` to `2027-03-13`, extra bed and late checkout, request `Quiet room`. The app prompted for dates and extras and listed B1 at `255.20 USD`. | Valid inputs worked on the rebuilt baseline. |
| Booking form abandoned | Entered `101 SINGLE` after `nadia@example.com`. The app printed `Error: Unknown room 101 SINGLE.`, returned to Receptionist, skipped the date prompts, and List bookings printed `No bookings.` | The lookup used the entire input as an exact ID and the lookup exception unwound the form. The menu now shows registered guest emails and room numbers, retries each lookup in place, and accepts `0` to go back. |
| Oversized report month closed the console | Manager 3 with `+999999999-12` threw `DateTimeException` for year `1000000000` and exited with code 1. | Java parsed the expanded year and the reporting code advanced to the first day of the next month. The console now enforces its displayed four-digit `YYYY-MM` format before parsing. |
| Stale redo issued a refund | On `2027-03-01`, booked a March 10 Single, cancelled while pending, undid the cancellation, paid `174.00 USD`, then redid the old cancellation. PayFast refunded `174.00 USD` and the booking became CANCELLED. | Redo recaptured the current state and re-executed without comparing it with the state restored by undo. The command now checks lifecycle and payment data before replay. A paid booking stays CONFIRMED and no refund is issued. |

The reported input values were unavailable. The room lookup probe reproduced the reported sequence with a realistic mistyped room label.

## Modified application and test files

- [BookingChangeCommand.java](../src/main/java/com/hotelhub/command/BookingChangeCommand.java)
- [Booking.java](../src/main/java/com/hotelhub/model/Booking.java)
- [ConsoleInput.java](../src/main/java/com/hotelhub/ui/ConsoleInput.java)
- [ReceptionistMenu.java](../src/main/java/com/hotelhub/ui/ReceptionistMenu.java)
- [ConsoleRegressionTest.java](../src/test/java/com/hotelhub/ConsoleRegressionTest.java)

Documentation updated for the verified behavior and results: [README](../README.md), [architecture](ARCHITECTURE.md), [API contract](API_CONTRACT.md), [test results](TEST_RESULTS.md), [requirements audit](REQUIREMENTS_AUDIT.md), [AI usage](AI_USAGE_STATEMENT.md), and the [design PDF](../README.md#external-submission-files). This manual report is new. The class diagram's types, signatures and relationships still match the implementation.

## Test method

Workflows A through E ran in separate processes by sending the recorded inputs to the real packaged console and checking each response before advancing. Session F used the exact same packaged UI classes with a temporary launcher to inject a clock whose date could advance overnight. The launcher also read the internal audit log, payment receipts, extras and tasks at exit. T01 was entered in a live PowerShell terminal.

### Session dates and coverage

| Session | Date, unless a step states otherwise | Main coverage | Checkpoints |
| --- | --- | --- | ---: |
| A | 2027-03-10 | Receptionist lifecycle, all housekeeping options, undo and redo, validation, no-show | 74 |
| B | 2027-03-01, GlobalPay configured initially | Original-provider refund, repeated cancellation, stale redo | 22 |
| C | 2027-02-01 | Pricing policy changes, overlap and adjacency, redo with saved price | 25 |
| D | 2027-11-01 | Provider selection, decline, retry, confirmation | 19 |
| E | 2027-03-01 | Cross-month occupancy and revenue, refund month, export contents, invalid month | 21 |
| F | 2027-03-10 and 2027-03-11 | Dirty room, adjacent stay, payment records, extras and audit log | 19 |
| G | 2027-03-10, acceptance fixtures have isolated dates | Main menu acceptance, isolation and JAR command | 6 |
| H | 2027-03-10 | End-of-input handling | 2 |
| T | 2027-03-10 | Live terminal reproduction and correction | 1 |

### A. Receptionist lifecycle, all housekeeping options, undo and redo, validation, no-show

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| A01 | Main menu | `launch, fixed date 2027-03-10` | `1. Receptionist`, `2. Housekeeping`, `3. Manager`, `4. Run acceptance scenarios`, `0. Exit` | `1. Receptionist`, `2. Housekeeping`, `3. Manager`, `4. Run acceptance scenarios`, `0. Exit` | PASS |
| A02 | Main invalid choice | `oops` | `Choose one of the listed options.` | `Choose one of the listed options.` | PASS |
| A03 | Main empty choice | *Enter on an empty line* | `Choose one of the listed options.` | `Choose one of the listed options.` | PASS |
| A04 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| A05 | Receptionist 1, rooms | `1` | `101  SINGLE  AVAILABLE`, `201  DOUBLE  AVAILABLE`, `301  SUITE  AVAILABLE`, `302  SUITE  MAINTENANCE` | `101  SINGLE  AVAILABLE`, `201  DOUBLE  AVAILABLE`, `301  SUITE  AVAILABLE`, `302  SUITE  MAINTENANCE` | PASS |
| A06 | Receptionist invalid option | `q` | `Choose one of the listed options.` | `Choose one of the listed options.` | PASS |
| A07 | Receptionist 10, empty history | `10` | `There is nothing to undo.` | `Error: There is nothing to undo.` | PASS |
| A08 | Receptionist 11, empty history | `11` | `There is nothing to redo.` | `Error: There is nothing to redo.` | PASS |
| A09 | Receptionist 3, no guests | `3` | `Create a guest with option 2 before booking.` | `Error: Create a guest with option 2 before booking.` | PASS |
| A10 | Receptionist 2, invalid email | `2` -> `Bad Email` -> `ahmad.mail.com` | `Enter a valid email address` | `Guest name: Guest email: Error: Enter a valid email address, such as guest@example.com.` | PASS |
| A11 | Receptionist 2, empty name | `2` -> *Enter on an empty line* | `A value is required.` | `Guest name: Error: A value is required.` | PASS |
| A12 | Receptionist 2, invalid membership | `2` -> `Pat` -> `vip@example.com` -> *Enter on an empty line* -> `VIP` | `Choose REGULAR, SILVER, or GOLD.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Error: Choose REGULAR, SILVER, or GOLD.` | PASS |
| A13 | Receptionist 2, guest with phone | `2` -> `Nadia` -> `nadia@example.com` -> `0599000001` -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| A14 | Receptionist 2, duplicate email | `2` -> `Duplicate` -> `nadia@example.com` | `A guest with that email already exists.` | `Guest name: Guest email: Error: A guest with that email already exists.` | PASS |
| A15 | Receptionist 2, guest without phone | `2` -> `Omar` -> `omar@example.com` -> *Enter on an empty line* -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| A16 | Receptionist 3, cancel at guest prompt | `3` -> `0` | `Booking creation cancelled.`, Absent: `Check-in (YYYY-MM-DD):` | `Guest email (0 to return): Booking creation cancelled.`, `Absent: Check-in (YYYY-MM-DD):` | PASS |
| A17 | Receptionist 3, cancel at room prompt | `3` -> `nadia@example.com` -> `0` | `Booking creation cancelled.`, Absent: `Check-in (YYYY-MM-DD):` | `Room number (0 to return): Booking creation cancelled.`, `Absent: Check-in (YYYY-MM-DD):` | PASS |
| A18 | Receptionist 3, invalid date | `3` -> `nadia@example.com` -> `101` -> `03/10/2027` | `Enter a valid date as YYYY-MM-DD.` | `Room number (0 to return): Check-in (YYYY-MM-DD): Error: Enter a valid date as YYYY-MM-DD.` | PASS |
| A19 | Receptionist 3, reversed dates | `3` -> `nadia@example.com` -> `101` -> `2027-03-10` -> `2027-03-09` | `Checkout must be after check-in.` | `Room number (0 to return): Check-in (YYYY-MM-DD): Checkout (YYYY-MM-DD): Error: Checkout must be after check-in.` | PASS |
| A20 | Receptionist 3, invalid extra response | `3` -> `nadia@example.com` -> `101` -> `2027-03-10` -> `2027-03-13` -> `maybe` | `Enter yes or no.` | `Room number (0 to return): Check-in (YYYY-MM-DD): Checkout (YYYY-MM-DD): Extra bed? (y/N): Error: Enter yes or no.` | PASS |
| A21 | Receptionist 4, empty after rejected forms | `4` | `No bookings.` | `No bookings.` | PASS |
| A22 | Receptionist 3, correct guest and room without restarting | `3` -> `unknown@example.com` -> `ahmad.mail.com` -> `nadia@example.com` -> `101 SINGLE` -> `ABC` -> *Enter on an empty line* -> `999` -> `101` -> `2027-03-10` -> `2027-03-13` -> `y` -> `y` -> `y` -> `Quiet room` | `Nadia <nadia@example.com>`, `Omar <omar@example.com>`, `No guest is registered with unknown@example.com.`, `Enter a valid email address`, `Unknown room number 101 SINGLE.`, `Unknown room number ABC.`, `A value is required.`, `Unknown room number 999.`, `Check-in (YYYY-MM-DD):`, `Checkout (YYYY-MM-DD):`, `Extra bed? (y/N):`, `Airport pickup? (y/N):`, `Late checkout? (y/N):`, `Special requests (optional):`, `[Email] To nadia@example.com`, `[SMS] To 0599000001`, `Booking B1 created. Total 278.40 USD.` | `Nadia <nadia@example.com>`, `Omar <omar@example.com>`, `Guest email (0 to return): Error: No guest is registered with unknown@example.com.`, `Guest email (0 to return): Error: Enter a valid email address, such as guest@example.com.`, `Room number (0 to return): Error: Unknown room number 101 SINGLE.`, `Room number (0 to return): Error: Unknown room number ABC.`, `Room number (0 to return): Error: A value is required.`, `Room number (0 to return): Error: Unknown room number 999.`, `Check-in (YYYY-MM-DD):`, `Checkout (YYYY-MM-DD):`, `Extra bed? (y/N):`, `Airport pickup? (y/N):`, `Late checkout? (y/N):`, `Special requests (optional):`, `[Email] To nadia@example.com`, `[SMS] To 0599000001 \| Booking B1: CREATED -> PENDING`, `Booking B1 created. Total 278.40 USD.` | PASS |
| A23 | Receptionist 4, pending and guest ID | `4` | `B1  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  PENDING  278.40 USD` | `B1  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  PENDING  278.40 USD` | PASS |
| A24 | Receptionist 6, pending check-in | `6` -> `B1` | `Cannot check in while booking is PENDING.` | `Booking ID (see List bookings): Error: Cannot check in while booking is PENDING.` | PASS |
| A25 | Receptionist 7, pending checkout | `7` -> `B1` | `Cannot check out while booking is PENDING.` | `Booking ID (see List bookings): Error: Cannot check out while booking is PENDING.` | PASS |
| A26 | Receptionist 5, empty booking ID | `5` -> *Enter on an empty line* | `A value is required.` | `Booking ID (see List bookings): Error: A value is required.` | PASS |
| A27 | Receptionist 5, unknown booking ID | `5` -> `B999` | `Unknown booking B999.` | `Booking ID (see List bookings): Error: Unknown booking B999.` | PASS |
| A28 | Receptionist 5, PayFast success | `5` -> `b1` | `Booking ID (see List bookings):`, `[PayFast] charged 27840 cents USD`, `PENDING -> CONFIRMED`, `Payment accepted. Booking confirmed.`, Exactly once: `[PayFast] charged` | `Booking ID (see List bookings): [PayFast] charged 27840 cents USD`, `[Email] To nadia@example.com \| Booking B1: PENDING -> CONFIRMED`, `Payment accepted. Booking confirmed.`, `[PayFast] charged occurred 1 time(s)` | PASS |
| A29 | Receptionist 5, repeated payment | `5` -> `B1` | `Cannot pay while booking is CONFIRMED.`, Absent: `[PayFast] charged`, Absent: `[GlobalPay]` | `Booking ID (see List bookings): Error: Cannot pay while booking is CONFIRMED.`, `Absent: [PayFast] charged`, `Absent: [GlobalPay]` | PASS |
| A30 | Receptionist 6, confirmed arrival | `6` -> `B1` | `CONFIRMED -> CHECKED_IN` | `Booking ID (see List bookings): [Email] To nadia@example.com \| Booking B1: CONFIRMED -> CHECKED_IN` | PASS |
| A31 | Receptionist 1, verify occupation | `1` | `101  SINGLE  OCCUPIED` | `101  SINGLE  OCCUPIED` | PASS |
| A32 | Receptionist 7, checkout | `7` -> `B1` | `CHECKED_IN -> CHECKED_OUT` | `Booking ID (see List bookings): [Email] To nadia@example.com \| Booking B1: CHECKED_IN -> CHECKED_OUT` | PASS |
| A33 | Receptionist 0, return | `0` | `HotelHub` | `HotelHub` | PASS |
| A34 | Main 2 | `2` | `Housekeeping` | `Housekeeping` | PASS |
| A35 | Housekeeping 1, task from checkout | `1` | `B1  Room 101  TO CLEAN`, Exactly once: `B1  Room 101  TO CLEAN` | `B1  Room 101  TO CLEAN`, `B1  Room 101  TO CLEAN occurred 1 time(s)` | PASS |
| A36 | Housekeeping 2, room number used as task ID | `2` -> `101` | `Unknown cleaning task 101.` | `Task ID: Error: Unknown cleaning task 101.` | PASS |
| A37 | Housekeeping 2, unknown task ID | `2` -> `Z9` | `Unknown cleaning task Z9.` | `Task ID: Error: Unknown cleaning task Z9.` | PASS |
| A38 | Housekeeping 2, blank task ID | `2` -> *Enter on an empty line* | `A value is required.` | `Task ID: Error: A value is required.` | PASS |
| A39 | Housekeeping invalid option | `five` | `Choose one of the listed options.` | `Choose one of the listed options.` | PASS |
| A40 | Housekeeping 0, return before undo | `0` | `HotelHub` | `HotelHub` | PASS |
| A41 | Main 1, return to receptionist | `1` | `Receptionist` | `Receptionist` | PASS |
| A42 | Receptionist 10, undo checkout | `10` | `CHECKED_OUT -> CHECKED_IN`, `Undo complete.` | `[Email] To nadia@example.com \| Booking B1: CHECKED_OUT -> CHECKED_IN`, `Undo complete.` | PASS |
| A43 | Receptionist 1, room restored | `1` | `101  SINGLE  OCCUPIED` | `101  SINGLE  OCCUPIED` | PASS |
| A44 | Receptionist 0, cross-role inspection | `0` | `HotelHub` | `HotelHub` | PASS |
| A45 | Main 2, cross-role inspection | `2` | `Housekeeping` | `Housekeeping` | PASS |
| A46 | Housekeeping 1, task removed | `1` | `No cleaning tasks.` | `No cleaning tasks.` | PASS |
| A47 | Housekeeping 0, return | `0` | `HotelHub` | `HotelHub` | PASS |
| A48 | Main 1, continue undo/redo | `1` | `Receptionist` | `Receptionist` | PASS |
| A49 | Receptionist 10, undo check-in | `10` | `CHECKED_IN -> CONFIRMED`, `Undo complete.` | `[Email] To nadia@example.com \| Booking B1: CHECKED_IN -> CONFIRMED`, `Undo complete.` | PASS |
| A50 | Receptionist 11, redo check-in | `11` | `CONFIRMED -> CHECKED_IN`, `Redo complete.` | `[Email] To nadia@example.com \| Booking B1: CONFIRMED -> CHECKED_IN`, `Redo complete.` | PASS |
| A51 | Receptionist 11, redo checkout | `11` | `CHECKED_IN -> CHECKED_OUT`, `Redo complete.` | `[Email] To nadia@example.com \| Booking B1: CHECKED_IN -> CHECKED_OUT`, `Redo complete.` | PASS |
| A52 | Receptionist 1, verify dirtiness | `1` | `101  SINGLE  DIRTY` | `101  SINGLE  DIRTY` | PASS |
| A53 | Receptionist 0, move to cleaning | `0` | `HotelHub` | `HotelHub` | PASS |
| A54 | Main 2, move to cleaning | `2` | `Housekeeping` | `Housekeeping` | PASS |
| A55 | Housekeeping 1, exactly one recreated task | `1` | `B1  Room 101  TO CLEAN`, Exactly once: `B1  Room 101  TO CLEAN` | `B1  Room 101  TO CLEAN`, `B1  Room 101  TO CLEAN occurred 1 time(s)` | PASS |
| A56 | Housekeeping 2, complete task | `2` -> `b1` | `Cleaning completed. Room is available.` | `Task ID: Cleaning completed. Room is available.` | PASS |
| A57 | Housekeeping 1, completed task | `1` | `B1  Room 101  COMPLETED` | `B1  Room 101  COMPLETED` | PASS |
| A58 | Housekeeping 2, reject repeated cleaning | `2` -> `B1` | `Cleaning task B1 is already complete.` | `Task ID: Error: Cleaning task B1 is already complete.` | PASS |
| A59 | Housekeeping 0, leave cleaning | `0` | `HotelHub` | `HotelHub` | PASS |
| A60 | Main 1, verify resulting status | `1` | `Receptionist` | `Receptionist` | PASS |
| A61 | Receptionist 1, cleaned room | `1` | `101  SINGLE  AVAILABLE` | `101  SINGLE  AVAILABLE` | PASS |
| A62 | Receptionist 10, refuse undo after cleaning | `10` | `Checkout cannot be undone because the room was already cleaned.` | `Error: Checkout cannot be undone because the room was already cleaned.` | PASS |
| A63 | Receptionist 7, reject repeated checkout | `7` -> `B1` | `Cannot check out while booking is CHECKED_OUT.` | `Booking ID (see List bookings): Error: Cannot check out while booking is CHECKED_OUT.` | PASS |
| A64 | Receptionist 3, no-phone guest booking | `3` -> `omar@example.com` -> `102` -> `2027-03-10` -> `2027-03-11` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `[Email] To omar@example.com`, `Booking B2 created. Total 58.00 USD.`, Absent: `[SMS]` | `[Email] To omar@example.com`, `Booking B2 created. Total 58.00 USD.`, `Absent: [SMS]` | PASS |
| A65 | Receptionist 5, no-phone confirmation | `5` -> `B2` | `[Email] To omar@example.com`, `PENDING -> CONFIRMED`, Absent: `[SMS]` | `[Email] To omar@example.com \| Booking B2: PENDING -> CONFIRMED`, `Absent: [SMS]` | PASS |
| A66 | Receptionist 9, no-show on arrival day | `9` -> `B2` | `CONFIRMED -> NO_SHOW` | `Booking ID (see List bookings): [Email] To omar@example.com \| Booking B2: CONFIRMED -> NO_SHOW` | PASS |
| A67 | Receptionist 8, no-show cannot be cancelled | `8` -> `B2` | `Cannot cancel while booking is NO_SHOW.`, Absent: `refunded` | `Booking ID (see List bookings): Error: Cannot cancel while booking is NO_SHOW.`, `Absent: refunded` | PASS |
| A68 | Receptionist 3, future arrival | `3` -> `nadia@example.com` -> `103` -> `2027-03-11` -> `2027-03-12` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B3 created.` | `Booking B3 created. Total 58.00 USD.` | PASS |
| A69 | Receptionist 5, confirm future arrival | `5` -> `B3` | `Payment accepted.` | `Payment accepted. Booking confirmed.` | PASS |
| A70 | Receptionist 6, wrong check-in day | `6` -> `B3` | `Check-in is only allowed on 2027-03-11.` | `Booking ID (see List bookings): Error: Check-in is only allowed on 2027-03-11.` | PASS |
| A71 | Receptionist 9, no-show too early | `9` -> `B3` | `No-show is only allowed on or after check-in day.` | `Booking ID (see List bookings): Error: No-show is only allowed on or after check-in day.` | PASS |
| A72 | Receptionist 4, final states | `4` | `CHECKED_OUT  278.40 USD`, `NO_SHOW  58.00 USD`, `CONFIRMED  58.00 USD` | `B1  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  CHECKED_OUT  278.40 USD`, `B2  Omar <omar@example.com>  Room 102  2027-03-10 to 2027-03-11  NO_SHOW  58.00 USD`, `B3  Nadia <nadia@example.com>  Room 103  2027-03-11 to 2027-03-12  CONFIRMED  58.00 USD` | PASS |
| A73 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| A74 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |

### B. Original-provider refund, repeated cancellation, stale redo

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| B01 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| B02 | Receptionist 2, valid guest | `2` -> `Nadia` -> `nadia@example.com` -> *Enter on an empty line* -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| B03 | Receptionist 3, future refundable booking | `3` -> `nadia@example.com` -> `101` -> `2027-03-10` -> `2027-03-13` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B1 created. Total 174.00 USD.` | `Booking B1 created. Total 174.00 USD.` | PASS |
| B04 | Receptionist 5, configured GlobalPay | `5` -> `B1` | `[GlobalPay] B1: charged 174.00 USD`, `PENDING -> CONFIRMED` | `Booking ID (see List bookings): [GlobalPay] B1: charged 174.00 USD`, `[Email] To nadia@example.com \| Booking B1: PENDING -> CONFIRMED` | PASS |
| B05 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| B06 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| B07 | Manager 2, switch to PayFast | `2` -> `PAYFAST` | `Payment provider updated.` | `Provider [GLOBALPAY, PAYFAST]: Payment provider updated.` | PASS |
| B08 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| B09 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| B10 | Receptionist 8, refund through original SDK | `8` -> `B1` | `[GlobalPay] refunded 174.00 for GP-`, `Booking cancelled. Refund 174.00 USD.`, Absent: `[PayFast] refunded`, Exactly once: `[GlobalPay] refunded` | `Booking ID (see List bookings): [GlobalPay] refunded 174.00 for GP-129705673838100`, `Booking cancelled. Refund 174.00 USD.`, `Absent: [PayFast] refunded`, `[GlobalPay] refunded occurred 1 time(s)` | PASS |
| B11 | Receptionist 8, repeated cancellation | `8` -> `B1` | `Cannot cancel while booking is CANCELLED.`, Absent: `refunded` | `Booking ID (see List bookings): Error: Cannot cancel while booking is CANCELLED.`, `Absent: refunded` | PASS |
| B12 | Receptionist 10, refuse undo with paid refund | `10` | `the refund has already been paid.`, Absent: `refunded`, Absent: `Undo complete.` | `Error: Cancellation cannot be undone because the refund has already been paid.`, `Absent: refunded`, `Absent: Undo complete.` | PASS |
| B13 | Receptionist 3, reuse released dates | `3` -> `nadia@example.com` -> `101` -> `2027-03-10` -> `2027-03-13` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B2 created. Total 174.00 USD.` | `Booking B2 created. Total 174.00 USD.` | PASS |
| B14 | Receptionist 8, unpaid cancellation | `8` -> `B2` | `Booking cancelled. Refund 0.00 USD.`, Absent: `refunded` | `Booking cancelled. Refund 0.00 USD.`, `Absent: refunded` | PASS |
| B15 | Receptionist 10, undo unpaid cancellation | `10` | `CANCELLED -> PENDING`, `Undo complete.` | `[Email] To nadia@example.com \| Booking B2: CANCELLED -> PENDING`, `Undo complete.` | PASS |
| B16 | Receptionist 11, valid redo of unchanged pending cancellation | `11` | `PENDING -> CANCELLED`, `Redo complete.`, Absent: `refunded` | `[Email] To nadia@example.com \| Booking B2: PENDING -> CANCELLED`, `Redo complete.`, `Absent: refunded` | PASS |
| B17 | Receptionist 10, undo before intervening payment | `10` | `CANCELLED -> PENDING` | `[Email] To nadia@example.com \| Booking B2: CANCELLED -> PENDING` | PASS |
| B18 | Receptionist 5, intervening successful payment | `5` -> `B2` | `[PayFast] charged 17400 cents USD` | `Booking ID (see List bookings): [PayFast] charged 17400 cents USD` | PASS |
| B19 | Receptionist 11, stale redo blocked | `11` | `cannot be redone because booking B2 changed after undo.`, Absent: `refunded`, Absent: `Redo complete.` | `Error: This command cannot be redone because booking B2 changed after undo.`, `Absent: refunded`, `Absent: Redo complete.` | PASS |
| B20 | Receptionist 4, verify separate refunded and paid bookings | `4` | `B1  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  CANCELLED  174.00 USD`, `B2  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  CONFIRMED  174.00 USD` | `B1  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  CANCELLED  174.00 USD`, `B2  Nadia <nadia@example.com>  Room 101  2027-03-10 to 2027-03-13  CONFIRMED  174.00 USD` | PASS |
| B21 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| B22 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |

### C. Pricing policy changes, overlap and adjacency, redo with saved price

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| C01 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| C02 | Receptionist 2 | `2` -> `Nadia` -> `nadia@example.com` -> *Enter on an empty line* -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| C03 | Receptionist 3, Standard Double | `3` -> `nadia@example.com` -> `201` -> `2027-02-15` -> `2027-02-18` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B1 created. Total 313.20 USD.` | `Booking B1 created. Total 313.20 USD.` | PASS |
| C04 | Receptionist 3, overlapping dates | `3` -> `nadia@example.com` -> `201` -> `2027-02-17` -> `2027-02-19` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Room 201 is already booked for those dates.` | `Room 201 is already booked for those dates.` | PASS |
| C05 | Receptionist 3, maintenance rejection | `3` -> `nadia@example.com` -> `302` -> `2027-02-15` -> `2027-02-18` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Room 302 is under maintenance.` | `Room 302 is under maintenance.` | PASS |
| C06 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| C07 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| C08 | Manager 1, invalid pricing | `1` -> `WINTER` | `Choose STANDARD or RAMADAN.` | `Pricing policy (STANDARD/RAMADAN): Error: Choose STANDARD or RAMADAN.` | PASS |
| C09 | Manager 1, Ramadan pricing | `1` -> `RAMADAN` | `Pricing policy updated.` | `Pricing policy (STANDARD/RAMADAN): Pricing policy updated.` | PASS |
| C10 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| C11 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| C12 | Receptionist 4, stored Standard price | `4` | `PENDING  313.20 USD` | `B1  Nadia <nadia@example.com>  Room 201  2027-02-15 to 2027-02-18  PENDING  313.20 USD` | PASS |
| C13 | Receptionist 3, Ramadan Double same dates | `3` -> `nadia@example.com` -> `202` -> `2027-02-15` -> `2027-02-18` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B2 created. Total 266.22 USD.` | `Booking B2 created. Total 266.22 USD.` | PASS |
| C14 | Receptionist 3, adjacent stay in room 201 | `3` -> `nadia@example.com` -> `201` -> `2027-02-18` -> `2027-02-20` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B3 created. Total 177.48 USD.` | `Booking B3 created. Total 177.48 USD.` | PASS |
| C15 | Receptionist 10, undo creation | `10` | `Undo complete.` | `Undo complete.` | PASS |
| C16 | Receptionist 4, removed booking | `4` | `PENDING  313.20 USD`, `PENDING  266.22 USD`, Absent: `B3  Nadia` | `B1  Nadia <nadia@example.com>  Room 201  2027-02-15 to 2027-02-18  PENDING  313.20 USD`, `B2  Nadia <nadia@example.com>  Room 202  2027-02-15 to 2027-02-18  PENDING  266.22 USD`, `Absent: B3  Nadia` | PASS |
| C17 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| C18 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| C19 | Manager 1, restore Standard pricing | `1` -> `STANDARD` | `Pricing policy updated.` | `Pricing policy (STANDARD/RAMADAN): Pricing policy updated.` | PASS |
| C20 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| C21 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| C22 | Receptionist 11, redo creation after policy switch | `11` | `Redo complete.` | `Redo complete.` | PASS |
| C23 | Receptionist 4, redo kept booking ID and price | `4` | `B3  Nadia <nadia@example.com>  Room 201  2027-02-18 to 2027-02-20  PENDING  177.48 USD` | `B3  Nadia <nadia@example.com>  Room 201  2027-02-18 to 2027-02-20  PENDING  177.48 USD` | PASS |
| C24 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| C25 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |

### D. Provider selection, decline, retry, confirmation

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| D01 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| D02 | Manager invalid choice | `seven` | `Choose one of the listed options.` | `Choose one of the listed options.` | PASS |
| D03 | Manager 2, unknown provider | `2` -> `OTHER` | `Unknown payment provider: OTHER.` | `Provider [GLOBALPAY, PAYFAST]: Error: Unknown payment provider: OTHER.` | PASS |
| D04 | Manager 2, switch to GlobalPay | `2` -> `GLOBALPAY` | `Payment provider updated.` | `Provider [GLOBALPAY, PAYFAST]: Payment provider updated.` | PASS |
| D05 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| D06 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| D07 | Receptionist 2 | `2` -> `Nadia` -> `nadia@example.com` -> *Enter on an empty line* -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| D08 | Receptionist 3, 20-night Suite | `3` -> `nadia@example.com` -> `301` -> `2027-11-01` -> `2027-11-21` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B1 created. Total 3784.50 USD.` | `Booking B1 created. Total 3784.50 USD.` | PASS |
| D09 | Receptionist 5, GlobalPay decline | `5` -> `B1` | `GlobalPay declined the payment because it exceeds 3000.00.`, Absent: `[GlobalPay] B1: charged` | `Booking ID (see List bookings): Error: GlobalPay declined the payment because it exceeds 3000.00.`, `Absent: [GlobalPay] B1: charged` | PASS |
| D10 | Receptionist 4, still pending | `4` | `PENDING  3784.50 USD` | `B1  Nadia <nadia@example.com>  Room 301  2027-11-01 to 2027-11-21  PENDING  3784.50 USD` | PASS |
| D11 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| D12 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| D13 | Manager 2, switch to PayFast | `2` -> `PAYFAST` | `Payment provider updated.` | `Provider [GLOBALPAY, PAYFAST]: Payment provider updated.` | PASS |
| D14 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| D15 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| D16 | Receptionist 5, retry succeeds | `5` -> `B1` | `[PayFast] charged 378450 cents USD`, `Payment accepted. Booking confirmed.` | `Booking ID (see List bookings): [PayFast] charged 378450 cents USD`, `Payment accepted. Booking confirmed.` | PASS |
| D17 | Receptionist 4, confirmed after retry | `4` | `CONFIRMED  3784.50 USD` | `B1  Nadia <nadia@example.com>  Room 301  2027-11-01 to 2027-11-21  CONFIRMED  3784.50 USD` | PASS |
| D18 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| D19 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |

### E. Cross-month occupancy and revenue, refund month, export contents, invalid month

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| E01 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| E02 | Receptionist 2 | `2` -> `Nadia` -> `nadia@example.com` -> *Enter on an empty line* -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| E03 | Receptionist 3, crossing March and April | `3` -> `nadia@example.com` -> `101` -> `2027-03-30` -> `2027-04-03` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B1 created. Total 232.00 USD.` | `Booking B1 created. Total 232.00 USD.` | PASS |
| E04 | Receptionist 5, confirm crossing stay | `5` -> `B1` | `Payment accepted.` | `Payment accepted. Booking confirmed.` | PASS |
| E05 | Receptionist 3, pending crossing stay excluded from reports | `3` -> `nadia@example.com` -> `102` -> `2027-03-30` -> `2027-04-03` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B2 created. Total 232.00 USD.` | `Booking B2 created. Total 232.00 USD.` | PASS |
| E06 | Receptionist 3, booking to refund | `3` -> `nadia@example.com` -> `301` -> `2027-04-10` -> `2027-04-11` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B3 created. Total 237.80 USD.` | `Booking B3 created. Total 237.80 USD.` | PASS |
| E07 | Receptionist 5, charge booking to refund | `5` -> `B3` | `Payment accepted.` | `Payment accepted. Booking confirmed.` | PASS |
| E08 | Receptionist 8, refund in March | `8` -> `B3` | `Booking cancelled. Refund 237.80 USD.` | `Booking cancelled. Refund 237.80 USD.` | PASS |
| E09 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| E10 | Main 3 | `3` | `Manager` | `Manager` | PASS |
| E11 | Manager 3, ordinary invalid month | `3` -> `March` | `Enter a valid month as YYYY-MM.` | `Month (YYYY-MM): Error: Enter a valid month as YYYY-MM.` | PASS |
| E12 | Manager 3, reject overflowing month | `3` -> `+999999999-12` | `Enter a valid month as YYYY-MM.`, Absent: `Exception in thread` | `Month (YYYY-MM): Error: Enter a valid month as YYYY-MM.`, `Absent: Exception in thread` | PASS |
| E13 | Manager 3, valid checkout-crossing March occupancy | `3` -> `2027-03` | `Occupancy for 2027-03: 0.81% (2 of 248 room-nights)` | `Month (YYYY-MM): Occupancy for 2027-03: 0.81% (2 of 248 room-nights)` | PASS |
| E14 | Manager 3, April occupancy | `3` -> `2027-04` | `Occupancy for 2027-04: 0.83% (2 of 240 room-nights)` | `Month (YYYY-MM): Occupancy for 2027-04: 0.83% (2 of 240 room-nights)` | PASS |
| E15 | Manager 4, revenue and March refund recognition | `4` -> `2027-03` | `Revenue for 2027-03: -5.80 USD (bookings 232.00, refunds 237.80)` | `Month (YYYY-MM): Revenue for 2027-03: -5.80 USD (bookings 232.00, refunds 237.80)` | PASS |
| E16 | Manager 4, no April gross or refund | `4` -> `2027-04` | `Revenue for 2027-04: 0.00 USD (bookings 0.00, refunds 0.00)` | `Month (YYYY-MM): Revenue for 2027-04: 0.00 USD (bookings 0.00, refunds 0.00)` | PASS |
| E17 | Manager 5, export | `5` -> `2027-03` -> `C:\Users\alisw\AppData\Local\Temp\HotelHub-QA-bd7c111c6c6c480a94f2bf0438bfae28\qa-march-report.txt` | `Report saved to C:\Users\alisw\AppData\Local\Temp\HotelHub-QA-bd7c111c6c6c480a94f2bf0438bfae28\qa-march-report.txt` | `Month (YYYY-MM): New report file: Report saved to C:\Users\alisw\AppData\Local\Temp\HotelHub-QA-bd7c111c6c6c480a94f2bf0438bfae28\qa-march-report.txt` | PASS |
| E18 | Inspect exported text file | `C:\Users\alisw\AppData\Local\Temp\HotelHub-QA-bd7c111c6c6c480a94f2bf0438bfae28\qa-march-report.txt` | `Occupancy for 2027-03: 0.81% (2 of 248 room-nights)`, `Revenue for 2027-03: -5.80 USD (bookings 232.00, refunds 237.80)` | `Occupancy for 2027-03: 0.81% (2 of 248 room-nights)`, `Revenue for 2027-03: -5.80 USD (bookings 232.00, refunds 237.80)` | PASS |
| E19 | Manager 5, refuse overwriting existing file | `5` -> `2027-04` -> `C:\Users\alisw\AppData\Local\Temp\HotelHub-QA-bd7c111c6c6c480a94f2bf0438bfae28\qa-march-report.txt` | `Could not export the report` | `Could not export the report` | PASS |
| E20 | Manager 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| E21 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |

### F. Dirty room, adjacent stay, payment records, extras and audit log

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| F01 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| F02 | Receptionist 2 | `2` -> `Nadia` -> `nadia@example.com` -> `0599000001` -> `REGULAR` | `Guest saved.` | `Guest name: Guest email: Phone (optional): Membership (REGULAR/SILVER/GOLD): Guest saved.` | PASS |
| F03 | Receptionist 3, first stay and all extras | `3` -> `nadia@example.com` -> `101` -> `2027-03-10` -> `2027-03-11` -> `y` -> `y` -> `y` -> `Near lift` | `Booking B1 created. Total 127.60 USD.` | `Booking B1 created. Total 127.60 USD.` | PASS |
| F04 | Receptionist 3, adjacent stay | `3` -> `nadia@example.com` -> `101` -> `2027-03-11` -> `2027-03-12` -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* -> *Enter on an empty line* | `Booking B2 created. Total 58.00 USD.` | `Booking B2 created. Total 58.00 USD.` | PASS |
| F05 | Receptionist 5, first payment | `5` -> `B1` | `Payment accepted.` | `Payment accepted. Booking confirmed.` | PASS |
| F06 | Receptionist 5, second payment | `5` -> `B2` | `Payment accepted.` | `Payment accepted. Booking confirmed.` | PASS |
| F07 | Receptionist 6, first arrival on March 10 | `6` -> `B1` | `CONFIRMED -> CHECKED_IN` | `Booking ID (see List bookings): [Email] To nadia@example.com \| Booking B1: CONFIRMED -> CHECKED_IN` | PASS |
| F08 | Receptionist 7, first departure on March 11 | `7` -> `B1` | `CHECKED_IN -> CHECKED_OUT` | `Booking ID (see List bookings): [Email] To nadia@example.com \| Booking B1: CHECKED_IN -> CHECKED_OUT` | PASS |
| F09 | Receptionist 6, adjacent arrival blocked by dirty room | `6` -> `B2` | `Room 101 is DIRTY.`, `It must be AVAILABLE before check-in.`, Absent: `CONFIRMED -> CHECKED_IN` | `Booking ID (see List bookings): Error: Room 101 is DIRTY. It must be AVAILABLE before check-in.`, `Absent: CONFIRMED -> CHECKED_IN` | PASS |
| F10 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| F11 | Main 2 | `2` | `Housekeeping` | `Housekeeping` | PASS |
| F12 | Housekeeping 2, clean room 101 | `2` -> `B1` | `Cleaning completed. Room is available.` | `Task ID: Cleaning completed. Room is available.` | PASS |
| F13 | Housekeeping 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| F14 | Main 1 | `1` | `Receptionist` | `Receptionist` | PASS |
| F15 | Receptionist 6, adjacent arrival allowed after cleaning | `6` -> `B2` | `CONFIRMED -> CHECKED_IN` | `Booking ID (see List bookings): [Email] To nadia@example.com \| Booking B2: CONFIRMED -> CHECKED_IN` | PASS |
| F16 | Receptionist 10, undo adjacent arrival | `10` | `CHECKED_IN -> CONFIRMED` | `[Email] To nadia@example.com \| Booking B2: CHECKED_IN -> CONFIRMED` | PASS |
| F17 | Receptionist 11, redo adjacent arrival | `11` | `CONFIRMED -> CHECKED_IN` | `[Email] To nadia@example.com \| Booking B2: CONFIRMED -> CHECKED_IN` | PASS |
| F18 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| F19 | Main 0 / Exit | `0` | `exit 0`, `AUDIT 2027-03-10T00:00:00Z Booking B1: CREATED -> PENDING`, `AUDIT 2027-03-10T00:00:00Z Booking B1: PENDING -> CONFIRMED`, `AUDIT 2027-03-10T00:00:00Z Booking B1: CONFIRMED -> CHECKED_IN`, `AUDIT 2027-03-11T00:00:00Z Booking B1: CHECKED_IN -> CHECKED_OUT`, `AUDIT 2027-03-11T00:00:00Z EXECUTE check out B1`, `AUDIT 2027-03-11T00:00:00Z UNDO check in B2`, `AUDIT 2027-03-11T00:00:00Z REDO check in B2`, `RECORD B1 CHECKED_OUT payment=PAYFAST 127.60 refund=none request=Near lift extras=true/true/true`, `RECORD B2 CHECKED_IN payment=PAYFAST 58.00`, `TASK B1 room=101 completed=true`, `ROOM 101 OCCUPIED` | `exit 0`, `AUDIT 2027-03-10T00:00:00Z Booking B1: CREATED -> PENDING`, `AUDIT 2027-03-10T00:00:00Z Booking B1: PENDING -> CONFIRMED`, `AUDIT 2027-03-10T00:00:00Z Booking B1: CONFIRMED -> CHECKED_IN`, `AUDIT 2027-03-11T00:00:00Z Booking B1: CHECKED_IN -> CHECKED_OUT`, `AUDIT 2027-03-11T00:00:00Z EXECUTE check out B1`, `AUDIT 2027-03-11T00:00:00Z UNDO check in B2`, `AUDIT 2027-03-11T00:00:00Z REDO check in B2`, `RECORD B1 CHECKED_OUT payment=PAYFAST 127.60 refund=none request=Near lift extras=true/true/true`, `RECORD B2 CHECKED_IN payment=PAYFAST 58.00 refund=none request= extras=false/false/false`, `TASK B1 room=101 completed=true`, `ROOM 101 OCCUPIED` | PASS |

### G. Main menu acceptance, isolation and JAR command

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| G01 | Main 4, 24 acceptance reports | `4` | `Acceptance summary: 24 passed, 0 failed, 24 total.`, No FAIL result line | `Acceptance summary: 24 passed, 0 failed, 24 total.`, No FAIL result line | PASS |
| G02 | Main 1 after acceptance | `1` | `Receptionist` | `Receptionist` | PASS |
| G03 | Receptionist 4, acceptance isolation | `4` | `No bookings.` | `No bookings.` | PASS |
| G04 | Receptionist 0 | `0` | `HotelHub` | `HotelHub` | PASS |
| G05 | Main 0 / Exit | `0` | `exit 0` | `exit 0` | PASS |
| G06 | Packaged JAR --acceptance | `java -jar hotelhub-1.0-SNAPSHOT.jar --acceptance` | `Acceptance summary: 24 passed, 0 failed, 24 total.`, `exit 0`, No FAIL result line | `Acceptance summary: 24 passed, 0 failed, 24 total.`, `exit 0`, No FAIL result line | PASS |

### H. End-of-input handling

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| H01 | Enter receptionist to test EOF | `1` | `Receptionist` | `Receptionist` | PASS |
| H02 | End-of-input handling | `<EOF>` | `exit 0`, `Input closed. Exiting HotelHub.` | `exit 0`, `Input closed. Exiting HotelHub.` | PASS |

### T. Live terminal reproduction and correction

| ID | Console option or check | Exact input lines | Expected | Observed | Result |
| --- | --- | --- | --- | --- | --- |
| T01 | Live PowerShell terminal, Receptionist 2, 3, 4 and Exit | `1` -> `2` -> `Lina QA` -> `lina.qa@example.com` -> *Enter on an empty line* -> `GOLD` -> `3` -> `lina.qa@example.com` -> `101 SINGLE` -> `101` -> `2027-03-10` -> `2027-03-12` -> `n` -> `y` -> `n` -> `Near the stairs` -> `4` -> `0` -> `0` | `Room correction stays on the same form`, `Check-in and extras are prompted`, `B1 is listed as pending` | `Error: Unknown room number 101 SINGLE.`, `101 led to Check-in (YYYY-MM-DD):`, `Booking B1 created. Total 125.28 USD.`, `B1  Lina QA <lina.qa@example.com>  Room 101  2027-03-10 to 2027-03-12  PENDING  125.28 USD`, `exit 0` | PASS |

## Final automated and acceptance verification

| JUnit class | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| AcceptanceTest | 1 | 0 | 0 | 0 |
| CommandTest | 4 | 0 | 0 | 0 |
| ConsoleRegressionTest | 4 | 0 | 0 | 0 |
| DomainTest | 5 | 0 | 0 | 0 |
| LifecycleTest | 4 | 0 | 0 | 0 |
| ObserverTest | 2 | 0 | 0 | 0 |
| PaymentTest | 2 | 0 | 0 | 0 |
| PricingTest | 4 | 0 | 0 | 0 |
| ReportTest | 2 | 0 | 0 | 0 |
| RoomBookingTest | 3 | 0 | 0 | 0 |
| **Total** | **31** | **0** | **0** | **0** |

The packaged JAR marked P1, P2, P3, P4, P5, Y1, Y2, Y3, R1, R2, R3, R4, R5, L1, L2, L3, L4, L5, L6, L7, L8, U1, U2, U3 as PASS. See [Test results](TEST_RESULTS.md) for the expected and actual result of every Appendix A scenario.

## Remaining limitations

The app keeps bookings, tasks, audit entries and command history in memory. Notifications and payments use the supplied simulations. The existing approval, report attribution, and undo-after-cleaning interpretations were rechecked against the assignment and the [requirements audit](REQUIREMENTS_AUDIT.md).

Exit the older HotelHub session before replacing or rebuilding the default JAR. The verified alternate JAR can run immediately.
