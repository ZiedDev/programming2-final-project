# UML Design — Mermaid Diagrams

All diagrams in this folder are written in **Mermaid** Markdown, sized cleanly to meet the **minimum requirements of `Prog-II-Final_Project-Fall2026.pdf` (Section 10)**, and synchronized with the Medicare Java codebase.

| Markdown File | UML Category (PDF Min) | Exported PNG(s) for LaTeX Report |
|---|---|---|
| `01_use_case.md` | Use Case Diagram (Actors + ≥ 3 use cases) | `report/figures/uml/use_case.png` |
| `02_class_diagram.md` | Class Diagram (5 isolated high-res components) | `report/figures/uml/class_1_roles_users.png`<br>`report/figures/uml/class_2_clinical_scheduling.png`<br>`report/figures/uml/class_3_billing.png`<br>`report/figures/uml/class_4_storage.png`<br>`report/figures/uml/class_5_services_ui.png` |
| `03_sequence_booking_consultation.md` | Sequence Diagram 1 (≥ 2 required) | `report/figures/uml/sequence_booking_consultation.png` |
| `04_sequence_pharmacy_billing.md` | Sequence Diagram 2 (≥ 2 required) | `report/figures/uml/sequence_pharmacy_billing.png` |
| `05_activity_patient_journey.md` | Activity Diagram (≥ 1 required) | `report/figures/uml/activity_patient_journey.png` |
| `06_state_lifecycles.md` | State Diagram — `AppointmentStatus` (≥ 1 required) | `report/figures/uml/state_lifecycles.png` |

## Re-Exporting PNGs

Paste any Mermaid block into https://mermaid.live (or run `@mermaid-js/mermaid-cli`) and save to `report/figures/uml/<target>.png`.
