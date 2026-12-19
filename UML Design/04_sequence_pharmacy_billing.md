# Sequence Diagram 2 — Prescription Dispensing & Atomic Rollback

Maps to: `report/figures/uml/sequence_pharmacy_billing.png` (PDF Section 10 minimum: 2 sequence diagrams).

```mermaid
sequenceDiagram
    actor Pharmacist
    participant PhS as PharmacyService
    participant Auth as AuthService
    participant Store as DataStore
    participant BFH as BinaryFileHandler
    participant Log as ActivityLog

    Pharmacist->>PhS: dispense(prescriptionId, quantity)
    PhS->>Auth: requireAuthorization(PHARMACY, UPDATE)
    PhS->>PhS: hasSufficientStock(medicationId, quantity)

    alt Insufficient stock
        PhS-->>Pharmacist: throw IllegalArgumentException
    else Stock available
        PhS->>Store: saveAll(medications, prescriptions, dispenseRecords)
        Store->>BFH: saveAll(batch)
        BFH->>BFH: write sibling .tmp files

        alt IOException during write
            BFH->>BFH: delete .tmp files
            BFH-->>Store: throw DataPersistenceException
            Store->>Store: reload() lists (rollback)
            Store-->>Pharmacist: error shown (disk unchanged)
        else All temp files written
            BFH->>BFH: move .tmp -> .dat
            BFH-->>Store: success
            PhS->>Log: record("Prescription dispensed")
            PhS->>PhS: notifyObservers()
            PhS-->>Pharmacist: DispenseRecord
        end
    end
```
