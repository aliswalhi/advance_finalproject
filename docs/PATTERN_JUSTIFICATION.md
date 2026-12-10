# Pattern justification

Each section gives the problem, participating classes, an alternative implementation, and the trade-offs. The arrows in the small diagrams follow the same relationships as [the full class diagram](../README.md#external-submission-files).

## Factory Method

The room loader reads room types from a file. A registered factory supplies the right product and keeps construction details out of the parser.

**Participants.** RoomLoader, RoomFactory, SingleRoomFactory, DoubleRoomFactory, SuiteRoomFactory, SingleRoom, DoubleRoom, SuiteRoom.

**Without the pattern.** The loader would branch on every type to invoke its constructor.

**Trade-offs.** A new room type needs its own creation method and a registration in Main. The extra factory classes are worthwhile because the parser stays stable.

```plantuml
@startuml
class DoubleRoom
class DoubleRoomFactory
abstract class RoomFactory
class RoomLoader
class SingleRoom
class SingleRoomFactory
class SuiteRoom
class SuiteRoomFactory
RoomLoader o-- RoomFactory
RoomFactory <|-- SingleRoomFactory
RoomFactory <|-- DoubleRoomFactory
RoomFactory <|-- SuiteRoomFactory
SingleRoomFactory ..> SingleRoom : creates
DoubleRoomFactory ..> DoubleRoom : creates
SuiteRoomFactory ..> SuiteRoom : creates
@enduml
```

## Builder

A booking has required data and optional extras. The builder names each input and checks completeness before it returns a Booking.

**Participants.** BookingBuilder, Booking, BookingExtras, BookingService.

**Without the pattern.** Callers would pass a long constructor argument list and could easily exchange similar arguments or repeat validation.

**Trade-offs.** Fluent methods read naturally. A builder is mutable while the user fills it in, so build still validates the final input.

```plantuml
@startuml
class Booking
class BookingBuilder
class BookingExtras
class BookingService
BookingService ..> BookingBuilder : validates and builds
BookingBuilder ..> Booking : creates
BookingBuilder --> BookingExtras : collects
@enduml
```

## Strategy

Pricing and refunds are independent policies. The manager can replace the pricing policy while saved bookings retain their quotes. Refund strategies handle the standard date bands and the Gold exception.

**Participants.** PricingService, PricingPolicy, StandardPricingPolicy, RamadanPricingPolicy, RefundService, RefundPolicy, StandardRefundPolicy, GoldRefundPolicy.

**Without the pattern.** The pricing and cancellation services would each contain a growing set of policy branches.

**Trade-offs.** Policy classes can be tested in isolation and changed independently. Main must register and choose the applicable policies.

```plantuml
@startuml
class GoldRefundPolicy
interface PricingPolicy
class PricingService
class RamadanPricingPolicy
interface RefundPolicy
class RefundService
class StandardPricingPolicy
class StandardRefundPolicy
PricingService --> PricingPolicy
PricingPolicy <|.. StandardPricingPolicy
PricingPolicy <|.. RamadanPricingPolicy
RefundService o-- RefundPolicy
RefundPolicy <|.. StandardRefundPolicy
RefundPolicy <|.. GoldRefundPolicy
@enduml
```

## Decorator

Extras can be combined in any order. Each decorator wraps a PriceCalculator and adds its fee to the delegated subtotal.

**Participants.** PriceCalculator, RoomPriceCalculator, ExtraDecorator, ExtraBedDecorator, AirportPickupDecorator, LateCheckoutDecorator.

**Without the pattern.** The subtotal method would contain every optional surcharge or separate code for every combination.

**Trade-offs.** Adding a fee leaves existing calculators alone. Reading a total may require following several small wrapper calls.

```plantuml
@startuml
class AirportPickupDecorator
class ExtraBedDecorator
abstract class ExtraDecorator
class LateCheckoutDecorator
interface PriceCalculator
class RoomPriceCalculator
PriceCalculator <|.. RoomPriceCalculator
PriceCalculator <|.. ExtraDecorator
ExtraDecorator --> PriceCalculator : wraps
ExtraDecorator <|-- ExtraBedDecorator
ExtraDecorator <|-- AirportPickupDecorator
ExtraDecorator <|-- LateCheckoutDecorator
@enduml
```

## Adapter

The SDKs disagree on amounts, declines, and transaction references. The booking workflow uses one gateway contract. The stored receipt routes each refund to its original provider.

**Participants.** PaymentGateway, PayFastAdapter, GlobalPayAdapter, PayFastClient, GlobalPayGateway, PaymentService, PaymentReceipt.

**Without the pattern.** The booking service would handle cents, SDK error codes, checked exceptions, and provider-specific refund calls directly.

**Trade-offs.** Vendor differences stay in the adapters. A provider API change still requires updating and retesting its adapter.

```plantuml
@startuml
class GlobalPayAdapter
class GlobalPayGateway
class PayFastAdapter
class PayFastClient
interface PaymentGateway
PaymentGateway <|.. PayFastAdapter
PaymentGateway <|.. GlobalPayAdapter
PayFastAdapter --> PayFastClient
GlobalPayAdapter --> GlobalPayGateway
@enduml
```

## State

Allowed booking actions change as a guest pays, arrives, leaves, cancels, or fails to arrive. Each state supplies its permitted transitions and the next state.

**Participants.** Booking, BookingState, PendingState, ConfirmedState, CheckedInState, CheckedOutState, CancelledState, NoShowState.

**Without the pattern.** Each booking operation would branch over status values and repeat rejection rules.

**Trade-offs.** Transition rules live beside the affected state. Tracing a full stay requires following several classes.

```plantuml
@startuml
class Booking
interface BookingState
class CancelledState
class CheckedInState
class CheckedOutState
class ConfirmedState
class NoShowState
class PendingState
Booking --> BookingState
BookingState <|.. PendingState
BookingState <|.. ConfirmedState
BookingState <|.. CheckedInState
BookingState <|.. CheckedOutState
BookingState <|.. CancelledState
BookingState <|.. NoShowState
@enduml
```

## Observer

Booking changes need email, optional SMS, an audit entry, and sometimes a cleaning task. The service publishes one event for independent subscribers.

**Participants.** BookingEventPublisher, BookingEvent, BookingObserver, EmailObserver, SmsObserver, HousekeepingObserver, AuditObserver.

**Without the pattern.** Booking operations would call each listener directly and change whenever a new listener was added.

**Trade-offs.** Adding a listener only requires registration in Main. Synchronous observers should stay small and avoid failing after a state change.

```plantuml
@startuml
class AuditObserver
class BookingEventPublisher
interface BookingObserver
class EmailObserver
class HousekeepingObserver
class SmsObserver
BookingEventPublisher o-- BookingObserver
BookingObserver <|.. EmailObserver
BookingObserver <|.. SmsObserver
BookingObserver <|.. HousekeepingObserver
BookingObserver <|.. AuditObserver
@enduml
```

## Command

Receptionist operations need undo and redo without repeating payments or paid refunds. The history keeps command objects and moves them only after a successful action.

**Participants.** Command, CommandHistory, CreateBookingCommand, BookingChangeCommand, CheckInCommand, CheckOutCommand, CancelBookingCommand.

**Without the pattern.** The menu would remember which operation ran and use a branch for each action's reversal.

**Trade-offs.** Each inverse operation has a clear home. Commands keep snapshots and must refuse a reversal when the current booking or room no longer matches.

```plantuml
@startuml
abstract class BookingChangeCommand
class CancelBookingCommand
class CheckInCommand
class CheckOutCommand
interface Command
class CommandHistory
class CreateBookingCommand
CommandHistory o-- Command
Command <|.. CreateBookingCommand
Command <|.. BookingChangeCommand
BookingChangeCommand <|-- CheckInCommand
BookingChangeCommand <|-- CheckOutCommand
BookingChangeCommand <|-- CancelBookingCommand
@enduml
```
