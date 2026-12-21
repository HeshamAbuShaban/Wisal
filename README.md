# وِصال — Android

The Android client for **Wisal**, a community platform for finding workspaces, internet, electricity and charging points in Gaza. This repository is Hisham's mobile track inside the Wisal team project and his field-training artifact. It is **not** a replacement for the Wisal web app or the admin dashboard.

> **Status:** field-training build. The app runs end-to-end in **demo mode** with local data (the default), and the real backend (`https://wisal.midad.xyz/api/v1/`, `database: connected` on 2026-12-21) is wired and verified end-to-end on an emulator on 2026-12-21: login/logout, registration, places, detail, favorites, status report, confirm, review, contributions, suggest place and the offline queue flush when the network returns.

---

## Quick start

Requirements: JDK 17+, Android SDK with platform 36, an emulator or device.

```bash
# Build the debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on the running emulator/device
./gradlew installDebug
# or
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open the project in any editor. The app has no IDE-specific files; Android Studio is optional.

## Configuration

`local.properties` (gitignored) or Gradle properties:

```properties
sdk.dir=/path/to/Android/Sdk
WISAL_API_BASE_URL=https://wisal.midad.xyz/api/v1/
WISAL_DEMO_MODE=true
```

- `WISAL_DEMO_MODE=true` is the default. The login screen offers **ابدأ التجربة** and never calls the network.
- Set it to `false` to start in server mode. You can also switch at runtime from the login screen or **حسابي**.
- The real API is Arabic-first, JWT Bearer, envelope `{ success, data, error, meta }`.

Do not commit test accounts, tokens or `local.properties`.

## What works

| Area | Demo | Real server |
|---|---|---|
| Login / logout / session restore | demo guest | verified 2026-12-21 |
| Account registration | — | verified 2026-12-21 |
| Place list + Arabic search + filters | yes | verified 2026-12-21 (7 real places) |
| Place details, live status, confirmations | yes | verified 2026-12-21 |
| Favorites | Room-backed | verified 2026-12-21 |
| Status report + review | local (Room-backed), updates aggregates | verified 2026-12-21 |
| Offline status queue + flush | applies immediately in demo | verified 2026-12-21 (queued in airplane mode, flushed automatically when the network returned) |
| Suggest a place | local pending contribution | verified 2026-12-21 |
| Profile stats + contributions | computed locally | verified 2026-12-21 |
| Open-source map (MapLibre + OpenFreeMap) | yes; schematic fallback offline | works with returned coordinates |
| RTL + dark theme | yes | yes |

Known gaps: location permission / near-me sort, push/nearby alerts, image upload, admin/moderation screens, review queue (reports only), `isUnavailable` on favorite items not shown yet, TalkBack spoken walkthrough not done. Room cache (v4, demo and real rows in separate scopes), session-expiry handling, the offline status queue, pagination and pull-to-refresh are implemented. The design direction in `docs/DESIGN.md` is applied and the screenshots are refreshed (13 in `docs/screenshots/`). See `docs/ROADMAP.md`.

## Stack

- Kotlin 2.3.21, Jetpack Compose (BOM 2026.06.00), Material 3
- AGP 8.13.2, Gradle 8.13, JDK 17, minSdk 24, target/compile 36
- OkHttp + Gson (hand-written API layer)
- MapLibre Native Android 13.8.0 (OpenGL ES backend, BSD-2-Clause) with OpenFreeMap vector styles and OpenStreetMap data (ODbL); no Google Play Services and no API key
- Lightweight custom navigation (`Screen` sealed interface + ViewModel state)
- IBM Plex Sans Arabic (OFL), bundled

## Project layout

```
app/src/main/java/ps/wisal/app/
├── MainActivity.kt          edge-to-edge entry, forced RTL
├── WisalApplication.kt      owns AppContainer
├── core/
│   ├── AppContainer.kt      manual dependency wiring
│   ├── model/               domain models, filters, Arabic normalization
│   ├── network/             ApiClient, DTOs, defensive mappers
│   ├── storage/             SessionStore, SettingsStore
│   └── util/                Arabic time and plural formatting
├── data/                    repository contract, demo + remote implementations
└── ui/
    ├── WisalApp.kt          scaffold, bottom bar, navigation
    ├── WisalViewModel.kt    single state holder
    ├── components/          design-system pieces
    ├── map/                 WisalMapData (styles, layers, GeoJSON)
    ├── screens/             Auth, Home, Map, Detail, Favorites, Profile, Contribute, About
    └── theme/               colors, type, shapes, spacing
app/src/test/                model, mapper, time, repository and map-data tests
docs/                        brief, API, architecture, design, field training, roadmap
```

## Documentation

Read in this order:

1. [`START_HERE.md`](START_HERE.md) — orientation and current state
2. [`docs/PROJECT_BRIEF.md`](docs/PROJECT_BRIEF.md) — product scope and team
3. [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — how the code is organized
4. [`docs/API.md`](docs/API.md) — endpoints, auth, backend caveats
5. [`docs/DESIGN.md`](docs/DESIGN.md) — visual language and UI rules
6. [`docs/FIELD_TRAINING_CONTEXT.md`](docs/FIELD_TRAINING_CONTEXT.md) — course constraints
7. [`docs/ROADMAP.md`](docs/ROADMAP.md) — what to build next
8. [`docs/HANDOFF_PROMPT.md`](docs/HANDOFF_PROMPT.md) — copy-paste prompt for a new agent

## Source material

- `docs/source/Wisal_Project.pdf` — original 7-page team brief
- `docs/source/openapi.json` — backend contract snapshot (2026-12-14)
- `docs/licenses/IBMPlexSansArabic-OFL.txt` — font license
- `docs/licenses/MapLibre-BSD-2-Clause.txt` — MapLibre Native license
- `docs/licenses/OpenStreetMap-ODbL.txt` — map data attribution and licenses
