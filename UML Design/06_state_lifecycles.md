# State Diagram — Appointment Lifecycle (`AppointmentStatus`)

Maps to: `report/figures/uml/state_lifecycles.png` (PDF Section 10 minimum: 1 lifecycle state diagram).

```mermaid
stateDiagram-v2
    [*] --> BOOKED : bookAppointment()
    BOOKED --> CHECKED_IN : checkIn()
    BOOKED --> CANCELLED : cancelAppointment()
    BOOKED --> NO_SHOW : markNoShow()
    CHECKED_IN --> IN_PROGRESS : startConsultation()
    CHECKED_IN --> CANCELLED : cancelAppointment()
    CHECKED_IN --> NO_SHOW : skip() / markNoShow()
    IN_PROGRESS --> COMPLETED : completeConsultation()
    COMPLETED --> [*]
    CANCELLED --> [*]
    NO_SHOW --> [*]
```
