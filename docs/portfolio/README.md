# Portfolio — التدريب الميداني (source workspace)

This folder holds the source material for the official final portfolio
document. It is **not** the submitted document itself; Hisham reviews the
rendered PDF before submitting.

## Official required structure (from `field_final_requirements.pdf`)

Ordered documents: official letter → attendance sheet → company evaluation →
portfolio. The portfolio itself must be a **designed document, not a diary**:

1. Cover page — college logo in header, student data, company/entity data,
   supervisor data, consistent typography.
2. One section per project, each with: Introduction / Problem Statement /
   Work Description / Work Link.
3. Screenshots and working links throughout.
4. Page numbers, consistent fonts, no private data.

## Placeholders policy

Anything not confirmed in writing carries a visible `⚠ غير مؤكد` placeholder
and is filled only after Hisham confirms. Never invent:

- Entity/company name (waiting for the supervisor's written answer).
- Attendance, hours, dates of "training days".
- Signatures, stamps, evaluations.

## Contents

| File | Purpose |
|---|---|
| `portfolio.html` | the portfolio document source (single file, print-ready) |
| `Wisal-Portfolio-DRAFT-2026-12-25.pdf` | prior draft (26 pages, A4): UI rounds 1–5 merged into `main` |
| `Wisal-Portfolio-DRAFT-2026-12-28.pdf` | prior draft (27 pages, A4) |
| `Wisal-Portfolio-DRAFT-2026-12-29.pdf` | prior draft (28 pages, A4) from `portfolio.html`: fills Webura / field supervisor / submission date, GitHub as the work link (no Drive placeholder), adds the WisalAdmin section (p. 26) and a weekly log from the real git history (p. 27); exact training dates and signed documents still open |
| `Wisal-Portfolio-2026-12-31.pdf` | current final (28 pages, A4): corrected code/test/commit/install facts against the 2026-12-29 repo state; no DRAFT label |
| `assets/` | screenshots and evidence referenced by the document |
| `evidence.md` | raw evidence log: build output, test output, API checks |

## Workflow

1. Update this folder; never paste credentials here.
2. Render `portfolio.html` to PDF (browser print) when ready.
3. Hisham reviews, then submits himself.
