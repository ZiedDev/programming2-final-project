# Medicare — Smart Hospital Management System

**Medicare** is a desktop Smart Hospital Management System built with **Java 21**, **JavaFX 21**, and **Maven**. It supports daily hospital operations—patients, doctors & departments, appointments, live waiting-room queue, consultations, pharmacy inventory & prescriptions, billing, and dashboard analytics—using role-based access control (RBAC) across five roles (**Administrator**, **Receptionist**, **Doctor**, **Pharmacist**, and **Accountant**) and local file-based binary persistence with atomic staging and rollback.

---

## Team Members

| Student Name | Student ID |
|---|---|
| Zied Refeat Abbass Ahmed Mohamed | `10177` |
| Hesham Ahmed Abdelaal Ali | `10062` |
| Yassin Ahmed Mohamed Kamel Ali | `10296` |
| Omar Mohamed Aly Elsherbiny | `10223` |

---

## Prerequisites

- **Java Development Kit (JDK) 21 LTS** (e.g., Eclipse Temurin 21 or Oracle JDK 21). Make sure `JAVA_HOME` points to JDK 21 (`maven.compiler.release = 21`). Prefer JDK 21 to avoid JavaFX 21 runtime warnings on newer JDKs.
- **No global Maven installation required:** the repository bundles the Maven Wrapper (`mvnw.cmd` on Windows, `./mvnw` on macOS/Linux).
- **Internet access on first run** so Maven can download dependencies into the local `.m2` cache:
  - JavaFX `21.0.6` (`javafx-controls`, `javafx-fxml`)
  - Ikonli JavaFX `12.4.0` (Fluent UI icon pack)
  - JUnit Jupiter `5.12.1`

---

## Setup & Run Instructions

Run all terminal commands from the **repository root directory** (the folder containing `pom.xml`, `mvnw`, and `mvnw.cmd`).

### 1. Clone the repository

```bash
git clone <repository-url>
cd programming2-final-project
```

### 2. Run the application

**Windows (PowerShell or Command Prompt):**
```powershell
.\mvnw.cmd javafx:run
```

**macOS / Linux:**
```bash
chmod +x mvnw   # first time only, if needed
./mvnw javafx:run
```

### 3. Build only (verify compilation without launching the GUI)

```powershell
# Windows
.\mvnw.cmd clean compile

# macOS / Linux
./mvnw clean compile
```


## Default Login Credentials

On first startup (when `data/users.dat` does not exist), `AuthService` automatically seeds one Administrator account:

- **Username:** `admin`
- **Password:** `admin123`

From the **Users** page, the Administrator can create accounts for the other roles (*Receptionist*, *Doctor*, *Pharmacist*, and *Accountant*).

### Optional: Load realistic demo data (`SeedData`)

To wipe `data/` and populate realistic sample users, departments, doctors, medications, patients, a completed consultation, and an active waiting queue, run `src/main/java/com/medicare/SeedData.java` (either from your IDE via `SeedData.main()`, or from the repository root):

```powershell
# Windows
.\mvnw.cmd compile exec:java "-Dexec.mainClass=com.medicare.SeedData"

# macOS / Linux
./mvnw compile exec:java -Dexec.mainClass=com.medicare.SeedData
```

Demo accounts created by `SeedData`:

| Username | Password | Role | Notes |
|---|---|---|---|
| `admin` | `admin123` | Administrator | Full access |
| `dr.karim` | `doc123` | Doctor | Linked to Dr. Karim Mansour (Cardiology) |
| `dr.nadia` | `doc123` | Doctor | Linked to Dr. Nadia El-Sayed (Neurology) |
| `pharmacist` | `pharm123` | Pharmacist | Pharmacy & inventory management |
| `reception` | `rec123` | Receptionist | Patients, appointments & queue |
| `accountant` | `acc123` | Accountant | Billing & invoices |

---

## Project Structure

```text
programming2-final-project/
├── pom.xml                               # Maven build & JavaFX 21 configuration
├── mvnw / mvnw.cmd                       # Bundled Maven Wrapper
├── src/main/java/
│   ├── module-info.java                  # JPMS module descriptor
│   └── com/medicare/
│       ├── Launcher.java                 # IDE-friendly entry point
│       ├── Main.java                     # JavaFX Application entry point
│       ├── SeedData.java                 # Optional demo data generator
│       ├── Models/                       # Domain models (Users, Roles, Clinical, Scheduling, Pharmacy, Billing)
│       ├── Services/                     # Business logic, RBAC, Observer, Proxy & Facade services
│       ├── Storage/                      # Strategy persistence layer (StorageHandler, BinaryFileHandler, DataStore<T>)
│       ├── Exceptions/                   # Custom DataPersistenceException
│       └── ui/                           # JavaFX controllers, reusable components, forms & theme
├── src/main/resources/com/medicare/
│   ├── fxml/                             # Declarative FXML views & tabs
│   └── styles/                           # Modular CSS stylesheets (main.css, component/page CSS)
├── UML Design/                           # Mermaid UML diagrams & index
└── report/                               # Modular LaTeX technical report & compiled main.pdf
```

---

## Documentation & UML

- **Technical Report (PDF):** [`report/main.pdf`](report/main.pdf)
- **UML Diagrams (Mermaid):** [`UML Design/README.md`](UML%20Design/README.md)

