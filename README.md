# HotelHub

HotelHub is an in-memory Java 17 hotel booking console. Receptionists register guests and manage stays, housekeeping staff complete cleaning tasks, and managers switch pricing and payment providers and run monthly reports.

## Build and run

Install Java 17 and Maven and confirm `mvn -version` reports the expected JDK. From this directory, run:

```sh
mvn clean package
java -jar target/hotelhub-1.0-SNAPSHOT.jar
```

The main menu's fourth option runs Appendix A. For an unattended run, use:

```sh
mvn test
java -jar target/hotelhub-1.0-SNAPSHOT.jar --acceptance
```

PayFast is the startup default. Set `hotelhub.provider` to `GLOBALPAY` to use the other SDK. The normal console uses today's date. The optional `hotelhub.date` property supplies a fixed date for a live demonstration.

```sh
java -Dhotelhub.provider=GLOBALPAY -Dhotelhub.date=2027-03-10 -jar target/hotelhub-1.0-SNAPSHOT.jar
```

In PowerShell, quote each `-D` argument if needed. SDK charges, refunds, email, and SMS are simulations. Booking data disappears when the process exits.

## Console walkthrough

1. As receptionist, create a guest and select Create booking. Use a displayed guest email and enter only the room number from the first column. If a lookup fails, correct that field in place or enter `0` to return. Enter the dates and extras, then use the booking ID shown in List bookings.
2. Pay, check in, and check out. Undo and redo checkout before the room is cleaned.
3. Open Housekeeping and complete the task named with the booking ID. An attempt to undo that checkout now explains that the room has already been cleaned.
4. As manager, select a report month in `YYYY-MM` format. To export, choose a new text-file path.

The original archive contents are in [HotelHub_Starter](HotelHub_Starter/README.md). Maven builds the code under `src/main/java` and packages the original room configuration under `src/main/resources`.

## Directory layout

```text
HotelHub/
├── README.md, CONTRIBUTION_STATEMENT.md, pom.xml, .gitignore
├── HotelHub_Starter/
│   ├── legacy-hotel/
│   ├── payment-sdk/
│   └── README.md, rooms.txt
├── src/
│   ├── main/java/com/hotelhub/   Application packages
│   ├── main/java/com/thirdparty/ Original SDK sources
│   ├── main/resources/rooms.txt
│   └── test/java/com/hotelhub/   JUnit 5 suites
└── docs/                       Analysis, audit, test evidence and AI disclosure
```

## Project documents

- [Architecture and agreed interpretations](docs/ARCHITECTURE.md) and [API contract](docs/API_CONTRACT.md)
- [Legacy analysis](docs/LEGACY_ANALYSIS.md) and [pattern justification](docs/PATTERN_JUSTIFICATION.md)
- [Test and acceptance results](docs/TEST_RESULTS.md) and [final requirements audit](docs/REQUIREMENTS_AUDIT.md)
- [Manual console verification and bug fixes](docs/MANUAL_TEST_RESULTS.md)
- [Contribution statement](CONTRIBUTION_STATEMENT.md) and [AI usage statement](docs/AI_USAGE_STATEMENT.md)

## External submission files

The Desktop folder `HotelHub_Submission` sits alongside the project and contains the design report (`HotelHub_Design.pdf`), the PlantUML class diagrams (`CLASS_DIAGRAM.puml`), and the discussion guide (`DISCUSSION_GUIDE.md`).
