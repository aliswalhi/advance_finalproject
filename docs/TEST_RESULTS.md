# Test results

Verification performed on 10 December 2026 with Microsoft OpenJDK 17.0.18 and Maven 3.9.11.

The follow-up [manual console verification](MANUAL_TEST_RESULTS.md) records 189 passing checkpoints, three fixes, and four new JUnit regressions.

## Build and console

- `mvn clean package` completed with BUILD SUCCESS in an isolated copy of the current workspace. Maven compiled 92 production sources and 11 test source files. The verified JAR was copied to `target/hotelhub-verified.jar` while an open console held the default JAR.
- All three console roles passed a scripted smoke test with 16 checked outputs. It included invalid email, rejected pending check-in, checkout undo and redo, cleaning, rejected undo after cleaning, no-show, cancellation, both manager switches, and report export.
- The exported March 2027 report recorded three booked room-nights out of 248 (1.21%) and 174.00 USD in revenue.
- The runnable JAR started with GlobalPay configured, loaded the eight original rooms, and ran all 24 acceptance cases through both entry points.
- The initial offline clean build lacked cached Maven dependencies. The online clean package command succeeded.
- SHA-256 verified all 12 starter files and the three copied runtime files against the archive.

## JUnit 5

| Test class | Tests | Failed | Errors | Skipped |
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

## Appendix A acceptance

Expected and observed fields were captured from the packaged application's acceptance runner.

| ID | Scenario | Expected | Observed | Result |
| --- | --- | --- | --- | --- |
| P1 | Regular Single, three nights from March 10 | 174.00 | 174.00 | PASS |
| P2 | Silver Double, two nights from November 5 with extra bed | 231.42 | 231.42 | PASS |
| P3 | Gold Suite, eight nights from July 1 with pickup and late checkout | 1702.56 | 1702.56 | PASS |
| P4 | Ramadan Double, three nights from February 15 | 266.22 | 266.22 | PASS |
| P5 | Switch to Ramadan after creating P2 | before=231.42, after=231.42 | before=231.42, after=231.42 | PASS |
| Y1 | Pay for P1 through PayFast | CONFIRMED, PAYFAST | CONFIRMED, PAYFAST | PASS |
| Y2 | GlobalPay declines a 20-night November Suite | 3784.50, PENDING, limit explained=true | 3784.50, PENDING, limit explained=true | PASS |
| Y3 | Switch to PayFast and retry the GlobalPay decline | declined first=true, CONFIRMED, PAYFAST | declined first=true, CONFIRMED, PAYFAST | PASS |
| R1 | Cancel paid P1 nine days before check-in | CANCELLED, 174.00 | CANCELLED, 174.00 | PASS |
| R2 | Cancel paid P1 four days before check-in | CANCELLED, 87.00 | CANCELLED, 87.00 | PASS |
| R3 | Cancel paid P1 one day before check-in | CANCELLED, 0.00 | CANCELLED, 0.00 | PASS |
| R4 | Cancel paid Gold P3 one day before check-in | CANCELLED, 1702.56 | CANCELLED, 1702.56 | PASS |
| R5 | Cancel an unpaid pending booking | CANCELLED, 0.00 | CANCELLED, 0.00 | PASS |
| L1 | Room 201 overlap with the March 10 to 13 booking | overlap rejected | overlap rejected | PASS |
| L2 | Room 201 is booked again on the previous checkout date | PENDING | PENDING | PASS |
| L3 | Book room 302 under maintenance | maintenance rejected | maintenance rejected | PASS |
| L4 | Check in a pending booking | invalid transition, PENDING | invalid transition, PENDING | PASS |
| L5 | Book, pay, check in, and check out with notifications and audit | CHECKED_OUT, DIRTY, tasks=1, email=4, sms=4, audit=4 | CHECKED_OUT, DIRTY, tasks=1, email=4, sms=4, audit=4 | PASS |
| L6 | Housekeeping completes the checkout task | AVAILABLE, completed=true | AVAILABLE, completed=true | PASS |
| L7 | Confirm a guest without a phone number | CONFIRMED, email=1, sms=0 | CONFIRMED, email=1, sms=0 | PASS |
| L8 | Create a guest with ahmad.mail.com as the email | invalid email rejected | invalid email rejected | PASS |
| U1 | Undo checkout before housekeeping cleans | CHECKED_IN, OCCUPIED, tasks=0 | CHECKED_IN, OCCUPIED, tasks=0 | PASS |
| U2 | Redo checkout after undo | CHECKED_OUT, DIRTY, tasks=1 | CHECKED_OUT, DIRTY, tasks=1 | PASS |
| U3 | Undo a cancellation after its refund was paid | CANCELLED, 174.00, refund reason shown=true | CANCELLED, 174.00, refund reason shown=true | PASS |

**Total: 24 passed, 0 failed.**
