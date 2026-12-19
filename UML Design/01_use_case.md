# Use Case Diagram — Medicare Smart Hospital Management System

Maps to: `report/figures/uml/use_case.png` (PDF Section 10 minimum: actors + 3+ meaningful use cases).

```mermaid
flowchart LR
    Admin["Administrator"]
    Receptionist["Receptionist"]
    Doctor["Doctor"]
    Pharmacist["Pharmacist"]
    Accountant["Accountant"]

    subgraph System["Medicare Hospital Management System"]
        UC_Auth(["Authenticate & Authorize"])
        UC_Users(["Manage Users & Roles"])
        UC_Patients(["Manage Patients"])
        UC_Appt(["Book Appointments & Check In"])
        UC_Consult(["Conduct Consultation"])
        UC_Pharmacy(["Dispense Medication & Manage Stock"])
        UC_Billing(["Manage Invoices & Payments"])
        UC_Reports(["View Dashboard & Reports"])
    end

    Admin --> UC_Users
    Admin --> UC_Patients
    Admin --> UC_Reports

    Receptionist --> UC_Patients
    Receptionist --> UC_Appt

    Doctor --> UC_Consult
    Doctor --> UC_Reports

    Pharmacist --> UC_Pharmacy

    Accountant --> UC_Billing
    Accountant --> UC_Reports

    UC_Users -.->|"&laquo;include&raquo;"| UC_Auth
    UC_Patients -.->|"&laquo;include&raquo;"| UC_Auth
    UC_Appt -.->|"&laquo;include&raquo;"| UC_Auth
    UC_Consult -.->|"&laquo;include&raquo;"| UC_Auth
    UC_Pharmacy -.->|"&laquo;include&raquo;"| UC_Auth
    UC_Billing -.->|"&laquo;include&raquo;"| UC_Auth
```
