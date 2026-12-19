# CareFlow — Smart Hospital Management System (GUI)

A modern, dual-theme (**Porcelain Light** & **Obsidian Dark**) **Java 21 Swing + custom Java2D** desktop GUI built on top of the unmodified `Smart-Hospital-Management-System` backend.

> **Zero Backend Modifications:** Every file inside `Smart-Hospital-Management-System/` (source code, CSV placeholders, UML diagrams, and compiled classes) and the original zip archive are completely untouched. All GUI source files live in `gui/src/com/hospital/ui/` and runtime CSV persistence uses `gui/data/`.

## How to Run

### Option 1 — One-Click (Windows)
Double-click **`run.bat`** (or run `.\run.bat` from PowerShell / Command Prompt in `d:\prog_gui`).

### Option 2 — Manual CLI (`javac` + `java`, JDK 21)
```powershell
$b = (Get-ChildItem "Smart-Hospital-Management-System/src/main/java" -Recurse -Filter "*.java").FullName
$g = (Get-ChildItem "gui/src" -Recurse -Filter "*.java").FullName
($b + $g) | ForEach-Object { '"' + ($_ -replace '\\','/') + '"' } | Set-Content "gui/sources.txt" -Encoding ASCII
mkdir gui/out -Force | Out-Null
javac -encoding UTF-8 -d gui/out "@gui/sources.txt"
java -cp gui/out com.hospital.ui.Main
```

## Demo Login Credentials (auto-seeded on first launch)
| Role | Username | Password |
| :--- | :--- | :--- |
| Administrator | `admin` | `1234` |
| Doctor | `doctor` | `1234` |
| Receptionist | `reception` | `1234` |
| Pharmacist | `pharmacist` | `1234` |
| Accountant | `accountant` | `1234` |

*(The login screen also includes one-click Quick Role Login chips for fast testing!)*

## Included Modules (`com.hospital.ui`)
- **LoginFrame** — Split-screen hero with live animated ECG pulse waveform, real system stats, show/hide password toggle, shake feedback on invalid credentials, and quick role chips.
- **DashboardPanel** — 4 KPI cards (`Patients Today`, `Appointments`, `Waiting Queue`, `Revenue Today` in `EGP`), weekly grouped bar chart, 7-day revenue area chart, live activity timeline, today's schedule table, and pharmacy low-stock watchlist.
- **PatientsPanel** — Live search/filter/sort/pagination (`PatientDirectoryService` + `PatientFilter`), register/edit/deactivate modals, and full patient history summary modal.
- **AppointmentsPanel** — Interactive **Doctor Schedule Grid** (calendar view) + **List View**, booking with live `getAvailableSlots()`, rescheduling, check-in to queue, and cancellation enforcing Appointment State Pattern rules.
- **QueuePanel** — Live 4-metric strip, **Table & 3-lane Kanban Board**, dynamic **Strategy Pattern switcher** (`Urgency Triage` / `FIFO` / `Appointment Slot`), Call Next, Start, No-Response, and Complete actions.
- **ConsultationsPanel** — Active patient banner + `Complete Visit` button, Patient Summary (allergies + previous visits), 2×2 Vital Signs cards, diagnosis & notes, lab test requests, and prescription builder executed atomically.
- **PharmacyPanel** — Medication inventory table with stock status pills (`In Stock`, `Low Stock`, `Out of Stock`), `+ Add Stock`, new medication creation, prescription dispensing (full & partial fulfillment), live `LowStockEvent` toast alerts, and dispense history.
- **BillingPanel** — Invoice list + split Invoice Detail view (items, subtotal, discount, total, paid, remaining balance, `Process Payment`, payment history) and invoice generator using `HospitalBackendFacade`, charge adapters, and price decorators.
- **ReportsPanel** — Date/patient/sort-filtered billing reports (`ReportService`), KPI totals, status donut chart, **CSV export**, and live **Activity Audit Log**.
- **AdminPanel** — Manage doctors, departments, staff users, and view the full **Role–Permission RBAC Matrix**.
