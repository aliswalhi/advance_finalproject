# HotelHub requirements checklist

This checklist follows the instructor's `HotelHub_Final_Project.pdf` and the supplied brief. The PDF is the primary source for Parts A, B, and C, including Appendix A and the academic integrity rules. Part D is outside the assignment scope.

## Phase 1. Legacy code analysis

- [x] Read the instructor's PDF and compare it with the brief.
- [x] Inspect the starter ZIP. Preserve the original `legacy-hotel`, `payment-sdk`, `rooms.txt`, and README under [HotelHub_Starter](../HotelHub_Starter/). The archive contains no Maven skeleton for the new application.
- [x] Compile and run the legacy application using the starter instructions. Record the demo outputs and independently reproduce six legacy behaviors.
- [x] Document 14 issues in [LEGACY_ANALYSIS.md](LEGACY_ANALYSIS.md). Each entry includes its source location, problem, principle or smell, and consequence. All five SOLID principles are covered.
- [x] Include three short original code examples and explain their implemented fixes.
- [x] Verify those three fixes against the implemented code and tests in Part C.
- [x] Read the supplied brief and inspect the workspace and the available Mermaid class diagram.

Java 17.0.18 compiled all eight legacy and two SDK source files. Legacy `Main` exited successfully and generated a two-booking report. Six separate assertions reproduced legacy defects. SHA-256 checks verified the 12 extracted starter files against the archive. Maven 3.9.11 starts with Java 17.

### Assignment details clarified by the PDF

- Part B requires the draft at the instructor's design checkpoint. The class diagram must show the patterns with stereotypes or notes and reflect student design work.
- Part C6 requires each student to work on feature branches, make small meaningful commits, and use pull requests reviewed by another teammate.
- Section 6 requires a Git repository link and a PDF design document in the final submission. The live discussion lasts 15–20 minutes and includes individual questions and possibly a small code change.
- Section 7 permits declared AI use for learning and debugging. The students need to understand and explain the code, record their actual contributions, and disclose their actual AI use.
- Part B1 gives GOLD members a full refund when cancelling a confirmed booking. Appendix A case R4 applies this even one day before check-in.

## Phase 2. Architecture, UML, and project structure

- [ ] Record the individual students' design contributions and instructor checkpoint evidence.
- [x] Draft [ARCHITECTURE.md](ARCHITECTURE.md), [API_CONTRACT.md](API_CONTRACT.md), and [CLASS_DIAGRAM.puml](../README.md#external-submission-files) before business logic.
- [x] Agree on package boundaries, names, ownership, method signatures, and exception behavior.
- [x] Show classes, abstract classes, interfaces, enums, important members and visibility, packages, multiplicities, and association, aggregation, composition, inheritance, realization, and dependency. Use an overview and details if needed.
- [x] Inspect the original SDK and verify Appendix A inputs before finalizing the design.

The Java 17 regression check compiled all ten starter Java files again, and the legacy demo still produced the expected two-booking report. The proposed diagrams rendered before implementation. The final overview and twelve detail views were checked against the code in Phase 12.

### Design notes

- The diagram's room-factory registry lets the loader resolve a room type from the input. A `DateRange` with an exclusive checkout date lets consecutive bookings share an endpoint.
- The diagram stores a booking's total and a provider identifier on its receipt. Those two values support stable prices and refunds through the original provider after the manager switches settings.
- Undo needs operation-specific checks. For example, a checkout snapshot alone cannot tell whether another guest has since checked into the room. The checkout undo checks its current snapshot and refuses if the cleaning task was completed.
- Where a service receives a dependency in its constructor and stores it, show an association in the final UML. The final diagrams show shared rooms and guests and per-booking receipts and cleaning tasks.

## Phase 3. Domain models, value objects, and repositories

Maven compiled 20 Java sources. Five JUnit tests passed, covering validation, money, date boundaries, and repository listings. Guest email serves as the repository key.

- [x] Reuse any supplied skeleton. Configure Java 17, Maven, JUnit 5, and simple `com.hotelhub` packages for the in-memory console app.
- [x] Implement immutable `Money`, `DateRange`, and `Email`. Use `BigDecimal` for money and return unmodifiable collections.
- [x] Validate guest name and email, support an optional phone number, and support REGULAR, SILVER, and GOLD memberships.
- [x] Use constructor injection, focused repository interfaces, in-memory implementations, encapsulated fields, and meaningful exceptions. Put concrete infrastructure wiring in `Main`.

## Phase 4. Factory Method and Builder

Maven compiled 31 Java sources. Eight JUnit tests passed. The room loader uses the registered factory for each type. The availability check treats checkout dates as exclusive and keeps maintenance rooms out of booking.

- [x] Create Single, Double, and Suite rooms through Factory Method. Load the original `TYPE;NUMBER[;STATUS]` file using a registry that can accept a new room factory without modifying the loader.
- [x] Support AVAILABLE, OCCUPIED, DIRTY, and MAINTENANCE. Prevent booking maintenance rooms.
- [x] Build bookings with a guest, a room, and an ordered date range. Support extra bed, airport pickup, late checkout, and special requests.
- [x] Calculate nights and reject overlaps for the same room. Allow a new stay to begin on a prior stay's checkout date. Store the quote on each booking.

## Phase 5. Strategy and Decorator

Maven compiled 44 Java sources. Twelve JUnit tests passed. Pricing applies the strategy and VAT to the exact subtotal and rounds once. Extra decorators add independent charges, and refund strategies use the stored total.

- [x] Calculate Single at 50 per night, Double at 80 plus 10 breakfast per night, and Suite at 150 plus 30 butler per night and 25 welcome basket per stay.
- [x] Apply Standard adjustments in order. Apply July/August factor 1.20, seven-night factor 0.90, and membership factors 1.00, 0.95, and 0.90 for REGULAR, SILVER, and GOLD respectively, then apply VAT factor 1.16.
- [x] Apply Ramadan factor 0.85 and VAT factor 1.16. Use two-decimal HALF_UP rounding at the final total in both pricing strategies.
- [x] Combine `PriceCalculator` decorators in any order. Extra bed costs 15 per night, pickup costs 20 once, and late checkout costs 25 once. Special requests are free text.
- [x] Switch strategies at runtime and verify that stored bookings retain their original totals.
- [x] Apply refund strategies to the stored total using the injected `Clock`. Standard refunds are 100% at seven or more days, 50% at two to six days, and 0% below two days. GOLD members receive 100% on confirmed cancellation. Pending and no-show bookings receive zero. Round refunds to two decimals with HALF_UP.

## Phase 6. Adapter and payment processing

Maven compiled 54 Java sources. Fourteen JUnit tests passed. Both real SDK limits and a GlobalPay refund after switching to PayFast were verified. The SDK source files were extracted unchanged.

- [x] Inspect the unmodified SDK. Implement `PaymentGateway` adapters for `PayFastClient` and `GlobalPayGateway` with their actual signatures, types, limits, and error behavior.
- [x] Choose a provider from configuration at startup and switch providers at runtime. Store the successful receipt and use its original provider for refunds.
- [x] Translate SDK errors into application errors. Confirm a booking only after successful payment, leave declined bookings pending, and guard against repeated charges and refunds.

## Phase 7. State and booking lifecycle

Maven compiled 64 Java sources. Eighteen JUnit tests passed. Separate state classes enforce transitions, and the clock drives check-in, no-show, and cancellation timing. A declined charge leaves the state and receipt unchanged.

- [x] Delegate lifecycle rules to separate classes for PENDING, CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED, and NO_SHOW. Use meaningful transition errors.
- [x] Confirm on successful payment. Use the injected `Clock` for confirmed check-in on the correct day and for no-show on or after the check-in date.
- [x] Reject check-in while the room is dirty. Mark it occupied on check-in and dirty on checkout.
- [x] Allow eligible pending and confirmed cancellations. Process applicable confirmed refunds through the original provider.
- [x] Review application code for prohibited `instanceof` checks and room-type, booking-status, or payment-provider branch chains.

## Phase 8. Observer and housekeeping

Maven compiled 73 Java sources. Twenty JUnit tests passed. A checkout event creates one task. Email, optional SMS, and audit receive booking events independently.

- [x] Publish booking state changes to email, SMS, housekeeping, and audit observers. Send SMS only when the guest supplies a number. Use console notification implementations.
- [x] Create one cleaning task per checkout. List tasks and let housekeeping mark a room clean and AVAILABLE.

## Phase 9. Command and undo/redo

Maven compiled 81 Java sources. Twenty-four JUnit tests passed. Checkout undo and redo restore the room, booking, and task together. Completed cleaning and paid refunds block undo with an explanation.

- [x] Implement create, check-in, checkout, and cancellation commands and multi-level command history. Audit execution, undo, and redo.
- [x] Restore CHECKED_IN and OCCUPIED and remove the checkout task on undo. Restore CHECKED_OUT and DIRTY and recreate exactly one task on redo.
- [x] Refuse undo of a cancellation with a paid refund and explain the refusal. Verify history stays consistent on failure and that a successful new command clears redo.

## Phase 10. Console menus and monthly reports

Maven compiled 90 Java sources. Twenty-six JUnit tests passed. A scripted session checked 16 console outputs across all three roles and produced a report with 1.21% occupancy and 174.00 USD for March 2027.

- [x] Main menu offers Receptionist, Housekeeping, Manager, Run acceptance scenarios, and Exit.
- [x] Receptionist can list rooms, create guests and bookings, list bookings, take payment, check in and out, cancel, mark no-show, undo, and redo.
- [x] Housekeeping can list tasks and mark rooms clean.
- [x] Manager can switch pricing and payment settings, view occupancy and revenue for a selected month, and export a text report.
- [x] Occupancy divides booked nights in the month by rooms times days in the month. Verify stays crossing months and document how the official rules count statuses, allocate revenue across months, and account for refunds.
- [x] Verify clear validation and navigation in every menu.

## Phase 11. Acceptance scenarios and automated tests

- [x] Review the inputs and expected results in PDF Appendix A. Independent decimal calculations match the listed amounts in P1–P4 and Y2. P5 requires checking the stored P2 price after a switch.
- [x] Run P1–P5, Y1–Y3, R1–R5, L1–L8, and U1–U3 through real application logic.
- [x] Print each scenario's ID, description, expected result, actual result, and PASS or FAIL, plus totals. Use isolated data and fixed clocks where needed.
- [x] Add JUnit 5 coverage for invalid dates and email, overlap and adjacent stays, declined payments, original-provider refunds, dirty check-in, invalid transitions, multiple undo/redo operations, and duplicate housekeeping tasks.

Maven compiled 92 Java sources. Twenty-seven JUnit tests passed. All 24 Appendix A scenarios passed from both the menu and command line.

## Phase 12. Final UML and documentation

- [x] Reconcile UML and API documentation with the implementation. All 92 production types are represented. PlantUML rendered the overview and twelve detail views.
- [x] In [PATTERN_JUSTIFICATION.md](PATTERN_JUSTIFICATION.md), explain each pattern with actual classes, a small UML diagram, an alternative, and its trade-offs.
- [x] Prepare the README, test results, contribution form, AI usage record, discussion guide, and [PDF design document](../README.md#external-submission-files). Render and inspect all 22 PDF pages.
- [x] Add a clean `.gitignore`. Record the official teamwork requirements in the audit.
- [x] Build and start the app, exercise every menu including report export, compare the starter copies with the ZIP, and verify the JUnit and acceptance results.
- [x] Audit Parts A–C and Appendix A against the instructor's PDF. See [REQUIREMENTS_AUDIT.md](REQUIREMENTS_AUDIT.md) for evidence and open student requirements.
- [ ] The students provide their actual individual contributions, Git repository link, and teammate reviews, and complete the discussion.

At the end of each phase, record compilation, relevant tests, compatibility with earlier phases, fixes made, and evidence against the instructor's requirements. Explain what the phase does in plain English.
