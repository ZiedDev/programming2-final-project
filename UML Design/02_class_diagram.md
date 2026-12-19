# Class Diagram — Medicare Smart Hospital Management System

Maps to: `report/figures/uml/class_diagram.png` (PDF Section 10: classes, interfaces, attributes, relevant methods, inheritance, associations, aggregation, composition, multiplicities, and dependencies).

```mermaid
classDiagram
    direction TB

    %% --- Roles & Users (Factory + Composition) ---
    class Role {
        <<abstract>>
        -String name
        -Map permissions
        +hasPermission(Route, Action) boolean
    }
    class AdministratorRole
    class DoctorRole
    class ReceptionistRole
    Role <|-- AdministratorRole
    Role <|-- DoctorRole
    Role <|-- ReceptionistRole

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

    %% --- Core Domain Models ---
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
    Patient "1" *-- "1" MedicalFile : composes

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
    Doctor "1" *-- "1" WorkingSchedule : composes

    class Appointment {
        -String ID
        -String patientID
        -String doctorID
        -LocalDateTime dateTime
        -AppointmentStatus status
    }
    Appointment "*" --> "1" Patient : patientID
    Appointment "*" --> "1" Doctor : doctorID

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
    class Payment {
        -String ID
        -String invoiceID
        -double amount
    }
    Invoice "1" *-- "1..*" InvoiceItem : composes
    Payment "*" --> "1" Invoice : pays

    %% --- Storage Layer (Strategy + Generics) ---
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
    class DataStore~T~ {
        -String filePath
        -StorageHandler handler
        +load() List~T~
        +saveAll(Map)$ void
    }
    class DataPersistenceException {
        <<exception>>
    }
    StorageHandler <|.. BinaryFileHandler
    DataStore o-- StorageHandler : strategy
    BinaryFileHandler ..> DataPersistenceException : throws

    %% --- Services & Patterns (Observer, Proxy, Facade) ---
    class ObservableService {
        <<abstract>>
        -List~Runnable~ observers
        +subscribe(Runnable) void
        +unsubscribe(Runnable) void
        #notifyObservers() void
    }
    class UserManagement {
        <<interface>>
        +register(String, String, Role) void
        +updateRole(String, Role) void
    }
    class UserService {
        -DataStore~User~ userDataStore
    }
    class ProtectedUserService {
        -UserService realService
        -AuthService authService
    }
    class AuthService {
        -User currentUser
        +login(String, String) void
        +requireAuthorization(Route, Action) void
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

    ObservableService <|-- UserService
    ObservableService <|-- PatientService
    ObservableService <|-- PharmacyService
    UserManagement <|.. UserService
    UserManagement <|.. ProtectedUserService
    ProtectedUserService o-- UserService : delegates
    ProtectedUserService o-- AuthService : checks RBAC
    ReportService o-- PatientService : facade
    ReportService o-- BillingService : facade

    %% --- Core UI ---
    class PageController {
        <<abstract>>
        #AppContext context
        +onInit(AppContext) void
        +onShow() void
        +onHide() void
    }
    class PatientsController
    PageController <|-- PatientsController
```
