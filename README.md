# وِصال — Android

The Android client for **Wisal**, a community platform for finding workspaces, internet, electricity and charging points in Gaza. This repository is Hisham's mobile track inside the Wisal team project and his field-training artifact. It is **not** a replacement for the Wisal web app or the admin dashboard.

> **Status:** version 1.0.0, field-training build (latest change 2026-12-29). The app opens on the real login by default and keeps a local **demo mode** as an offline fallback. The real backend (`https://wisal.midad.xyz/api/v1/`) is wired and verified on an emulator (2026-12-21/22): login/logout, registration, places, detail, favorites, status report, confirm, review add/edit/delete, status history, place report, contributions, suggest place, and the four offline queues (status, review, suggestion, report) with per-account drafts. In the 2026-12-28/29 pass: «عن وِصال» copy, collapsible «مساهماتي», optional governorate tint on the map, borderless secondary buttons and fields in both themes, and the map detail chip hidden in dark theme where it had no effect. The latest debug APK was installed and opened on a physical Android 13 phone on 2026-12-29. The companion moderation app lives in https://github.com/HeshamAbuShaban/WisalAdmin.
>
> Verification: `./gradlew testDebugUnitTest` = 188 tests / 0 failures in 37 files (2026-12-28); `./gradlew connectedDebugAndroidTest` = 5/5 on emulator API 36 (2026-12-22); `assembleDebug` and `assembleRelease` (R8, unsigned, per-ABI APKs) succeed. Session tokens are encrypted with Android Keystore (AES-256-GCM). See `CHANGELOG.md`, `START_HERE.md`, `docs/DESIGN.md` and `docs/portfolio/evidence.md`.
>
> **Scope:** the admin/moderation dashboard stays on the web (Mohammed's area). This Android app is a community client only and has no admin screens by design.

---

## Quick start

Requirements: JDK 17+, Android SDK with platform 36, an emulator or device.

```bash
# Build the debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on the running emulator/device (Gradle picks the ABI for you)
./gradlew installDebug
# or install the APK that matches the device CPU
adb install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk   # most phones
adb install -r app/build/outputs/apk/debug/app-x86_64-debug.apk      # x86_64 emulator
```

Open the project in any editor. The app has no IDE-specific files; Android Studio is optional.

## Configuration

`local.properties` (gitignored) or Gradle properties:

```properties
sdk.dir=/path/to/Android/Sdk
WISAL_API_BASE_URL=https://wisal.midad.xyz/api/v1/
WISAL_DEMO_MODE=false
```

- `WISAL_DEMO_MODE=false` is the default: the app starts on the real login and never suggests demo mode while the connection works.
- When the device or server is unreachable, the login card shows one offline hint with a **تجربة محلية** action that opens demo mode (local data, no network calls). You can still switch demo mode on or off from **حسابي**.
- Set `WISAL_DEMO_MODE=true` only to start straight on the demo card (demos and instrumented smoke tests).
- The real API is Arabic-first, JWT Bearer, envelope `{ success, data, error, meta }`.

Do not commit test accounts, tokens or `local.properties`.

## What works

| Area | Demo | Real server |
|---|---|---|
| Login / logout / session restore (encrypted tokens) | demo guest | verified 2026-12-21/22 |
| Account registration | — | verified 2026-12-21/22 |
| Place list + Arabic search + filters (areas from `meta/constants`) | yes | verified 2026-12-22 (7 real places, 18 areas) |
| Place details, live status, confirmations, status history | yes | verified 2026-12-22 |
| Favorites (with «لم يعد متاحاً» notice) | Room-backed | verified 2026-12-22 |
| Status report | local (Room-backed) | verified 2026-12-21 |
| Review add / edit / delete | local (Room-backed), updates aggregates | verified 2026-12-22 |
| Report inaccurate place info | demo feedback | wired to `POST reports`; offline reports queue and flush (live call not exercised on production) |
| Offline status queue + flush | applies immediately in demo | verified 2026-12-21 |
| Offline review queue + flush | applies immediately in demo | verified 2026-12-22 (airplane mode → badge → auto-send → delete) |
| Suggest a place | local pending contribution | verified 2026-12-21; offline suggestions queue and flush (unit-tested 2026-12-23) |
| Suggestion form draft | saved per account on device, restored after restart | verified 2026-12-23 on physical phone (force-stop and relaunch) |
| Pending list in «حسابي» | — | reads the signed-in account's unsent status, review, suggestion and report rows |
| Profile stats + contributions | computed locally | verified 2026-12-21 |
| Open-source map (MapLibre + OpenFreeMap) | yes; schematic fallback offline | works with returned coordinates |
| RTL + dark theme (WCAG AA contrast test) | yes | yes |

Known gaps: near-me sort (the location permission is used only inside the place-location picker), push/nearby alerts, image/avatar upload, profile editing, admin/moderation screens (deliberately left to the web dashboard), a full TalkBack spoken walkthrough by ear on a physical phone (audit on emulator API 36 done 2026-12-24; the two label fixes are in round 2), pagination `nextCursor` inside the app (only 7 live places; checked via API with `limit=2`), release APK signing (config ready, needs Hisham's keystore), a manual «discard queued item» action. Room cache (v6, demo and real rows in separate scopes, reviews and four offline queues), session-expiry handling, encrypted session, per-account drafts, pagination and pull-to-refresh are implemented. The design direction in `docs/DESIGN.md` is applied and the curated gallery `docs/screenshots/` is numbered 01–16 (see **Screenshots** below). UI polish rounds 1–6 are merged into `main`, with before/after images in `docs/showcase/round-1/` … `round-6/`. The repo is public at https://github.com/HeshamAbuShaban/Wisal (default branch `main`, GitHub Actions green on 2026-12-28/29), and release `v1.0.1` (latest, 2026-12-29) carries 4 debug APKs and `SHA256SUMS.txt`: https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.1 (old `v1.0.0` from 2026-12-25 is kept for history). See `docs/ROADMAP.md`.

## Screenshots

Curated captures live in `docs/screenshots/` and are numbered in reading order.
Latest refresh: 2026-12-28 (emulator API 36, demo and real modes, light and dark).
The before/after history of each UI round is in `docs/showcase/` (round links below).

| # | File | Screen |
|---|---|---|
| 01 | [`01-auth-demo.png`](docs/screenshots/01-auth-demo.png) | Login and demo entry |
| 02 | [`02-home.png`](docs/screenshots/02-home.png) | Home: places, freshness and filters |
| 03 | [`03-map.png`](docs/screenshots/03-map.png) | Map: places, selection card and attribution |
| 04 | [`04-detail.png`](docs/screenshots/04-detail.png) | Place details, services and reviews |
| 05 | [`05-status-sheet.png`](docs/screenshots/05-status-sheet.png) | Status update sheet (borderless seat controls and note field) |
| 06 | [`06-review.png`](docs/screenshots/06-review.png) | Review form (sub-scores) |
| 07 | [`07-favorites.png`](docs/screenshots/07-favorites.png) | Favorites |
| 08 | [`08-contribute.png`](docs/screenshots/08-contribute.png) | Suggest a place (validated form) |
| 09 | [`09-profile.png`](docs/screenshots/09-profile.png) | Profile: stats, contributions and settings |
| 10 | [`10-filters.png`](docs/screenshots/10-filters.png) | Filters sheet |
| 11 | [`11-dark-home.png`](docs/screenshots/11-dark-home.png) | Dark theme — Home |
| 12 | [`12-real-login.png`](docs/screenshots/12-real-login.png) | Real mode — online login |
| 13 | [`13-register.png`](docs/screenshots/13-register.png) | Register account |
| 14 | [`14-status-history.png`](docs/screenshots/14-status-history.png) | Status history |
| 15 | [`15-about.png`](docs/screenshots/15-about.png) | About Wisal: team order and closing line |
| 16 | [`16-map-region.png`](docs/screenshots/16-map-region.png) | Map: governorate tint and «المحافظات» chip |

UI polish history (each folder has a `README.md` and its own numbered captures):

- [`docs/showcase/round-1/`](docs/showcase/round-1) — calm surfaces, Profile rebuild, draft and offline feedback.
- [`docs/showcase/round-2/`](docs/showcase/round-2) — lean pass on Auth, Profile and filters.
- [`docs/showcase/round-3/`](docs/showcase/round-3) — Home banner and wrapping chip rows.
- [`docs/showcase/round-4/`](docs/showcase/round-4) — dark tonal system, login-first, per-ABI APKs.
- [`docs/showcase/round-5/`](docs/showcase/round-5) — contribution states, inline errors, draft recovery.
- [`docs/showcase/round-6/`](docs/showcase/round-6) — borderless secondary actions and fields, dark map chips.

The portfolio document is in `docs/portfolio/` (source `portfolio.html` and the latest rendered PDF).

## App size

MapLibre ships a native library of about 11 MB for each CPU architecture. The app now builds **one APK per ABI** instead of one universal APK that carried all four copies (the old universal release was 44.6 MB and the debug APK 56 MB).

| APK (2026-12-23) | arm64-v8a (most phones) | armeabi-v7a | x86 / x86_64 (emulators) |
|---|---|---|---|
| debug | ≈26 MB | ≈23 MB | ≈26 MB |
| release (R8, unsigned) | ≈14 MB | ≈11 MB | ≈14 MB |

The native libraries stay inside the APK and are mapped from it (`useLegacyPackaging = false`), so installing does not copy them into app storage a second time. On the map side the app covers Gaza only: the camera target is bounded to the Gaza Strip and the ambient tile cache is capped at 16 MB, so map data on the phone stops growing at that limit (measured app data on the physical phone: about 5.1 MB, of which 4.8 MB is the MapLibre cache).

## Release build

`./gradlew assembleRelease` produces per-ABI unsigned APKs in `app/build/outputs/apk/release/` (R8 + resource shrinking), for example `app-arm64-v8a-release-unsigned.apk` (≈14 MB). To sign it, set `WISAL_RELEASE_STORE_FILE`, `WISAL_RELEASE_STORE_PASSWORD`, `WISAL_RELEASE_KEY_ALIAS` and `WISAL_RELEASE_KEY_PASSWORD` in the environment or `local.properties`; never commit the keystore or passwords.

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
│   ├── storage/             SessionStore, SettingsStore, PlaceDraftStore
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
9. [`docs/GITHUB.md`](docs/GITHUB.md) — branches, APK builds, signing, releases and CI

## Source material

- `docs/source/Wisal_Project.pdf` — original 7-page team brief
- `docs/source/openapi.json` — backend contract snapshot (2026-12-14)
- `docs/licenses/IBMPlexSansArabic-OFL.txt` — font license
- `docs/licenses/MapLibre-BSD-2-Clause.txt` — MapLibre Native license
- `docs/licenses/OpenStreetMap-ODbL.txt` — map data attribution and licenses
