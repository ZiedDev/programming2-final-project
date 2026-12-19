# Class Diagrams — Medicare Smart Hospital Management System

Split into **5 isolated connected components** so each diagram can be exported individually at high resolution and printed clearly in `report/main.pdf`.

---

## 1. Roles, Factory & Users (`class_1_roles_users.png`)

```mermaid
classDiagram
    direction TB

    class Role {
        <<abstract>>
        -String name
        -Map permissions
        +hasPermission(Route, Action) boolean
    }
    class AdministratorRole
    class DoctorRole
    class ReceptionistRole
    class PharmacistRole
    class AccountantRole
    Role <|-- AdministratorRole
    Role <|-- DoctorRole
    Role <|-- ReceptionistRole
    Role <|-- PharmacistRole
    Role <|-- AccountantRole

    class RoleFactory {
        +createRole(String)$ Role
        +getValidRoles()$ List~String~
    }
    RoleFactory ..> Role : creates

    class User {
        -String id
        -String username
        -Role role
        -boolean active
        +getRole() Role
    }
    User "1" *-- "1" Role : composes
```

---

## 2. Clinical & Scheduling Models (`class_2_clinical_scheduling.png`)

```mermaid
classDiagram
    direction TB

    class Appointment {
        -String ID
        -String patientID
        -String doctorID
        -LocalDateTime dateTime
        -AppointmentStatus status
    }
    class Patient {
        -String ID
        -String name
        -String phone
        -MedicalFile medicalFile
        +setPhone(String) void
    }
    class MedicalFile {
        -List~String~ allergies
        -String medicalHistory
    }
    class Doctor {
        -String ID
        -String name
        -WorkingSchedule workingSchedule
        -int consultationFee
    }
    class WorkingSchedule {
        -Set~DayOfWeek~ workingDays
        -LocalTime startTime
        -LocalTime endTime
    }

    Appointment "*" --> "1" Patient : patientID
    Appointment "*" --> "1" Doctor : doctorID
    Patient "1" *-- "1" MedicalFile : composes
    Doctor "1" *-- "1" WorkingSchedule : composes
```

---

## 3. Billing Models (`class_3_billing.png`)

```mermaid
classDiagram
    direction TB

    class Payment {
        -String ID
        -String invoiceID
        -double amount
    }
    class Invoice {
        -String ID
        -InvoiceState invoiceState
        -List~InvoiceItem~ invoiceItems
        +getTotalAmount() double
    }
    class InvoiceItem {
        -String name
        -double price
    }

    Payment "*" --> "1" Invoice : pays
    Invoice "1" *-- "1..*" InvoiceItem : composes
```

---

## 4. Storage Layer — Strategy & Generics (`class_4_storage.png`)

```mermaid
classDiagram
    direction TB

    class DataStore~T~ {
        -String filePath
        -StorageHandler handler
        +load() List~T~
        +saveAll(Map)$ void
    }
    class StorageHandler {
        <<interface>>
        +save(String, List) void
        +load(String) List
        +saveAll(Map) void
    }
    class BinaryFileHandler {
        +saveAll(Map) void
        +load(String) List
    }
    class DataPersistenceException {
        <<exception>>
    }

    DataStore o-- StorageHandler : strategy
    StorageHandler <|.. BinaryFileHandler
    BinaryFileHandler ..> DataPersistenceException : throws
```

---

## 5. Services, Patterns & Core UI (`class_5_services_ui.png`)

```mermaid
classDiagram
    direction TB

    class UserManagement {
        <<interface>>
        +register(String, String, Role) void
        +updateRole(String, Role) void
    }
    class ProtectedUserService {
        -UserService realService
        -AuthService authService
    }
    class UserService {
        -DataStore~User~ userDataStore
    }
    class AuthService {
        -User currentUser
        +login(String, String) void
        +requireAuthorization(Route, Action) void
    }
    class ObservableService {
        <<abstract>>
        -List~Runnable~ observers
        +subscribe(Runnable) void
        +unsubscribe(Runnable) void
        #notifyObservers() void
    }
    class PatientService {
        +registerPatient(Patient) void
    }
    class PharmacyService {
        +dispense(String, int) DispenseRecord
    }
    class BillingService {
        +recordPayment(String, double, String) Payment
    }
    class ReportService {
        +getDashboardStats() DashboardStats
    }
    class PageController {
        <<abstract>>
        #AppContext context
        +onInit(AppContext) void
        +onShow() void
        +onHide() void
    }
    class PatientsController

    UserManagement <|.. UserService
    UserManagement <|.. ProtectedUserService
    ProtectedUserService o-- UserService : delegates
    ProtectedUserService o-- AuthService : checks RBAC

    ObservableService <|-- UserService
    ObservableService <|-- PatientService
    ObservableService <|-- PharmacyService

    ReportService o-- PatientService : facade
    ReportService o-- BillingService : facade

    PageController <|-- PatientsController
    PatientsController ..> PatientService : uses
```
