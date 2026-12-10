# Final requirements audit

Audited against the instructor's `HotelHub_Final_Project.pdf` and the original starter archive. The agreed scope covers Parts A, B, and C and Appendix A.

| Assignment section | Status | Evidence |
| --- | --- | --- |
| Part A, legacy diagnosis | Verified | Compiled 8 legacy source files and ran the original demo. Reproduced six defect observations. The diagnosis covers 14 issues, all five SOLID principles, and three original examples with implemented remedies. |
| Part B1, rooms and guests | Verified | Loaded the original 8 rooms, including maintenance room 302. Factory and room tests exercise parser defaults and duplicate rejection. Guest email is validated and phone is optional. L3, L7, and L8 pass. |
| Part B1, availability and lifecycle | Verified | The stay range is checkout-exclusive. Pending bookings reserve dates, maintenance blocks booking, and dirty rooms block arrival. State classes enforce payment, check-in date, no-show, and legal transitions. L1–L6 and the lifecycle tests pass. |
| Part B1, pricing | Verified | Single, Double, and Suite charges and all three extras run through exact decimal arithmetic. Standard and Ramadan use the required factors, VAT, and one final HALF_UP rounding. P1–P5 match the PDF. |
| Part B1, payments and refunds | Verified | Original SDK signatures, configured provider, runtime selection, receipt-based routing, exact boundaries, refund date bands, Gold override, and declined payments are covered by Y1–Y3, R1–R5, and two additional SDK tests. |
| Part B1, notifications and housekeeping | Verified | Email, optional SMS, checkout task creation, cleaning, and audit are separate observers or services. L5–L7 and the observer tests pass. |
| Part B1, monthly reports | Verified with agreed interpretations | Only CONFIRMED, CHECKED_IN, and CHECKED_OUT contribute. Room-nights are clipped to the selected month. Gross revenue belongs to the check-in month and refunds to the processing month. Report tests and the menu/export smoke check pass. |
| Part B2, class diagram | Verified against code | Overview and package detail diagrams render. The application classes, records, interfaces, abstract classes, and enums are represented. Dependencies, composition, aggregation, associations, inheritance, and realization appear with important visibility and multiplicities. |
| Part B2, student design checkpoint | Student evidence pending | The owner reviewed the draft and supplied three interpretations. The team still needs to record its actual UML contributions and any instructor checkpoint or feedback. |
| Part C1, Java and SOLID constraints | Verified | Java 17, constructor injection, repository interfaces, in-memory implementations, immutable value objects, unmodifiable listings, custom failures, and injected clocks. Room types, booking states, and payment providers use polymorphism or registries. |
| Part C2, required patterns | Verified | Factory Method, Builder, Strategy, Decorator, Adapter, State, and Observer are present in source and mapped in the design document. |
| Part C3, console | Verified | Main menu, all three roles, report export, error feedback, and the acceptance entry point were executed. The JAR also supports a noninteractive acceptance run. |
| Part C4, pattern justification | Prepared | Each pattern has a class diagram, its motivation, alternative, and trade-offs in Markdown and in the PDF. |
| Part C5, Command | Verified | Four commands and two history stacks record successful execution, undo, and redo. A refund and completed cleaning can block undo. U1–U3 and the command tests pass. |
| Part C6, teamwork and Git | Student evidence pending | The team supplies the shared repository URL, authentic feature branches, meaningful commits, pull requests, and peer reviews. |
| Sections 6–7, deliverables, discussion and integrity | Prepared for team review | Build and run instructions, test evidence, PDF, contribution form, AI usage record, and discussion guide are available. Students confirm their individual contributions and permitted use of generated code and complete the live discussion. |
| Appendix A, 24 scenarios | Verified | All 24 passed from the runnable JAR and main menu. The full observed output is recorded in the test results. |

The follow-up [console audit](MANUAL_TEST_RESULTS.md) verified every menu option and the Appendix A entry points after fixing the booking prompt, invalid report month, and stale cancellation redo. All 31 JUnit tests passed on the rebuilt JAR's source.

## Interpretation and limitations

- The PDF leaves three operational choices open. The owner approved the reporting status filter, report month attribution, and refusal to undo completed cleaning. The architecture document records these choices.
- The formula and Appendix A values agree. There were no failing tests or acceptance scenarios in the final run.
- Data, audit entries, and command history are in memory. Notifications and payments use the required console and starter SDK simulations.
- The first clean build in offline mode lacked two cached Maven Clean plugin dependencies. The online `mvn clean package` downloaded them and succeeded.
