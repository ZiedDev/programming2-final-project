# Sequence Diagram 1 — Appointment Booking & Consultation Start

Maps to: `report/figures/uml/sequence_booking_consultation.png` (PDF Section 10 minimum: 2 sequence diagrams).

```mermaid
sequenceDiagram
    actor Receptionist
    actor Doctor
    participant Auth as AuthService
    participant AS as AppointmentService
    participant QS as QueueService
    participant CS as ConsultationService
    participant Store as DataStore

    Receptionist->>AS: bookAppointment(patientId, doctorId, dateTime)
    AS->>Auth: requireAuthorization(PATIENTS, WRITE)
    alt Invalid patient or outside working hours
        AS-->>Receptionist: throw IllegalArgumentException
    else Valid slot available
        AS->>Store: save(appointments)
        AS-->>Receptionist: Appointment (BOOKED)
    end

    Receptionist->>QS: checkInAppointment(appointmentId, priority)
    QS->>Auth: requireAuthorization(PATIENTS, WRITE)
    QS->>AS: checkIn(appointmentId, queueEntryId)
    AS->>Store: save(appointments)
    QS->>Store: save(queueEntries)
    QS-->>Receptionist: QueueEntry (CHECKED_IN)

    Doctor->>QS: callNext(doctorId)
    QS->>Auth: requireAuthorization(PATIENTS, UPDATE)
    QS->>CS: startConsultation(appointmentId)
    CS->>AS: markInProgress(appointmentId, consultationId)
    CS->>Store: save(consultations)
    CS-->>Doctor: Consultation (IN_PROGRESS)
```
