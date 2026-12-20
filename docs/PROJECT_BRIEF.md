# Project Brief — Wisal

Source: `docs/source/Wisal_Project.pdf` (7-page team brief) and the current backend OpenAPI snapshot. This page is the engineering summary; the PDF remains the authority for team scope.

## Problem

In Gaza, knowing whether a place has electricity, internet, seats or a quiet workspace is hard and time-sensitive. Information is scattered across social posts and word of mouth, and it goes stale quickly. Wisal gathers community-reported status in one place so a student or remote worker can decide **before** travelling.

## Product

A web platform plus this Android client:

- Search and browse places by area, category and service.
- Open-source map (MapLibre/OpenFreeMap) / list of places.
- Place details: address, services, community live status (electricity, internet, seats), freshness, confirmations, reviews.
- Community status updates with a visible timestamp and stale-data warning.
- Suggest a new place; it enters moderation.
- Favorites and personal contribution history.
- Optional nearby status alerts (planned, not built).
- Admin dashboard and moderation (web team; out of scope for this client).

## Users

| User | Need |
|---|---|
| Student / remote worker | A place that works today: power, internet, seats, calm |
| Community contributor | Quickly report status and be recognized |
| Moderator / admin | Review suggested places and reports (web) |

## Out of scope (from the brief)

- Booking or reservations
- Payments or paid subscriptions
- Loyalty programs
- Automatic speed/quality guarantees
- Continuous background location tracking
- Chat between users
- Replacing the web app or admin dashboard

## Team

| Person | Role |
|---|---|
| Salwa Mohammed Al-Shuraihi | Frontend (web) |
| Marah Shalil | UI/UX |
| Mohammed Hussam Al-Agha | Backend / API |
| Hisham | Android client (this repository), field-training track |

## Why an Android client

The web platform is the source of truth. The Android app adds:

- A mobile-first, Arabic-first RTL experience.
- Quick status checks and contributions on the go.
- A portfolio-grade demonstration of Android engineering for the field-training requirement.

It shares the same API and identity. It does **not** fork product rules or moderation logic.

## Success criteria for this stage

1. A new person can build, run, and understand the app from `README.md` in under 15 minutes.
2. Demo mode tells the full product story without a server.
3. Real mode is honestly wired and fails safely while the backend is degraded.
4. The UI carries a distinct Wisal identity and passes basic accessibility/RTL checks.
5. The field-training portfolio can cite real artifacts: code, tests, API contract, screenshots, decisions, limitations.

## Non-negotiables

- Arabic-first copy.
- No claims of guaranteed service availability.
- Freshness and community nature of data are always visible.
- No hidden tracking, no credential leakage.
- Coordination with the team before changing shared contracts.
