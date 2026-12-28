# SmartPark: Requirements (Phase 0)

## Users
| User | Can do |
|---|---|
| Admin | Manage operator accounts, capacity and fee rules; see history and daily reports |
| Operator | Log in, view slots, park, search, check out, issue receipts |
| Customer | No login; receives a slot number and a receipt |

## Functional requirements
- FR-01 Role-based login: Admin-managed Operator accounts, hashed credentials, role-restricted screens.
- FR-02 Live slot map: every bay shown as Empty, Car or Bike with plate.
- FR-03 Vehicle entry: Indian plate validation, no duplicates or invalid types, automatic bay and IST time.
- FR-04 Exit and receipt: one exit timestamp, fee from rules, payment mode recorded, slot freed.
- FR-05 Configurable fees: Admin changes rate rules (vehicle type, rounding unit, cap) without editing code.
- FR-06 Search and history: find parked vehicles and see completed visits.
- FR-07 Daily reports: occupancy %, vehicle counts and earnings for Admin.
- FR-08 Safe errors: clear messages for bad input, full lot, duplicate plate or missing record.

## Non-functional requirements
- Data survives restarts (SQL database).
- Passwords are hashed; Admin and Operator access is checked.
- Money uses BigDecimal; the clock is read once per exit.
- Separate model, service, repository and UI layers, with JUnit tests.
- Browser screens usable without training.

## Later
Multiple floors, monthly passes, reservations, QR exit tickets, simulated online payment, plate reading from photos, peak-hour prediction.

## Flow
```mermaid
flowchart TD
    L[Log in] --> R{Correct?}
    R -- No --> E1[Error message] --> L
    R -- Yes --> M[Slot map]
    M --> P[Check in] --> V{Valid, not duplicate, slot free?}
    V -- No --> E2[Error message] --> M
    V -- Yes --> S[Assign bay and save entry time] --> M
    M --> X[Check out] --> F{Plate found?}
    F -- No --> E3[Error message] --> M
    F -- Yes --> C[Calculate fee] --> Y[Record payment] --> T[Receipt and free slot] --> M
```
