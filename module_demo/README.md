# Ali module demonstration

This directory demonstrates a retrospective separation of the completed HotelHub project. The original Java and tests retain their original content. Shared inputs retain their original project-relative paths. The runner stages a selected subset into a new temporary Maven workspace and prints the location of its Surefire reports. It uses Maven from PATH or the installed IntelliJ Maven fallback. Use Java 17 or later.

## Run in PowerShell

```powershell
Set-Location -LiteralPath 'C:\Users\alisw\OneDrive\Desktop\HotelHub_Ali_Modules'
powershell -NoProfile -File .\module_demo\run.ps1
```

## Independently demonstrated

- Factory Method loads the original room resource through the registered factories. The room and guest repositories store and retrieve their real objects.
- Builder creates a booking, and booking availability blocks overlapping and maintenance-room stays while allowing an adjacent stay.
- State enforces check-in and check-out, no-show, and unpaid cancellation. The state demonstration supplies an existing payment receipt type as an input and exercises real booking transitions. Booking snapshots restore the saved booking state.
- Command History executes, undoes, and redoes a test marker and records each action in the original audit log. The marker exercises the invoker without encoding booking rules.

The runner passed **10 tests**. Five are the original `DomainTest` cases and five are demonstration tests.

## Cross-module boundaries

Full `BookingService` orchestration needs Omar's pricing, payment, refund, notification, and housekeeping services. The original booking commands, receptionist interface, and checkout undo or redo across housekeeping run in integration. The standalone runner uses three byte-identical peer types under `peer/` for payment and refund receipts and audit logging.

# Integration verification

The temporary integrated workspace at `C:\Users\alisw\AppData\Local\Temp\HotelHub-StudentVerification-879debaf66134a41821631448b32f2a6\HotelHub_Integrated` was assembled from the two student directories. Integration excluded both `module_demo` directories and deduplicated eight byte-identical shared paths.

| Check | Result |
| --- | --- |
| Original files recovered | 129 of 129 matched by SHA-256 |
| Original Java files | 113 of 113 matched byte for byte |
| Maven clean package | Success |
| Existing JUnit tests | 31 passed in 10 suites, zero failures, errors, or skips |
| JAR acceptance command | 24 of 24 passed |
| Console option 4 | 24 of 24 passed |
| Comparison with the previous verified build | All 100 compiled class entries, the room resource, the JAR manifest, and all 24 expected and actual scenario results matched |

The Ali demonstration suite passed 10 standalone tests. The Omar demonstration suite passed 9 standalone tests. Those suites run in their own temporary Maven workspaces and remain outside the integrated production project.

All 318 original files, including the Git index and refs, retained their content and modification times. All original paths, file hashes, and directory timestamps matched the initial snapshot. The Shared directory also matched its initial snapshot. The operation used no Git commands.
