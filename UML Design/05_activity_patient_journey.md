# Activity Diagram — Appointment Booking, Check-In & Consultation Workflow

Maps to: `report/figures/uml/activity_patient_journey.png` (PDF Section 10 minimum: 1 important workflow).

```mermaid
flowchart TD
    Start(["Start"]) --> Login["Staff Logs In (AuthService)"]
    Login --> Book["Book Appointment (Patient, Doctor, Slot)"]
    Book --> Valid{"Within Working Hours & Free Slot?"}
    Valid -- "No" --> Err["Reject Booking & Show Error"] --> Book
    Valid -- "Yes" --> CheckIn["Check In & Assign Queue Token"]
    CheckIn --> Respond{"Patient Responds When Called?"}
    Respond -- "No" --> NoShow["Skip & Mark NO_SHOW"] --> EndNode(["End"])
    Respond -- "Yes" --> Consult["Start Consultation (IN_PROGRESS)"]
    Consult --> Notes["Record Vitals, Diagnosis & Notes"]
    Notes --> RxCheck{"Prescription Needed?"}
    RxCheck -- "Yes" --> CreateRx["Create Prescription (PENDING)"] --> Complete
    RxCheck -- "No" --> Complete["Complete Consultation (COMPLETED)"]
    Complete --> EndNode
```
