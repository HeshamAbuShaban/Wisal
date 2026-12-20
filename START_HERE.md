# START HERE

You are picking up the **Android client for Wisal** (`ps.wisal.app`), built by Hisham as his field-training mobile work on a 3-person team project. This file is the orientation layer; deeper docs are in `docs/`.

## The one-paragraph context

Wisal is a web platform that helps people in Gaza find places to work/study and check community-reported electricity, internet, charging and seating. Salwa owns frontend, Marah owns UI/UX, Mohammed owns backend. Hisham owns this Android client. The app is a **complementary mobile client**, not a replacement for the web app or admin dashboard. The backend database is currently disconnected (`/api/v1/health` = `degraded`, `/places` = HTTP 500), so the app defaults to a clearly labeled **demo mode** with local data. Do not fake a working server.

## Current verified state (2026-12-20)

- `./gradlew testDebugUnitTest` passes (95 tests in 17 files); `./gradlew assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk` (debug ~63 MB including MapLibre native libraries for four ABIs).
- The demo flow was exercised on a device (API 33, 2026-12-20) with no crashes: login → home/search/filters → map → detail → confirm/update status → review → favorite → contribute → profile → logout; the instrumented smoke test passes.
- Light and dark themes verified visually; the redesign is pending approval (see `docs/DESIGN.md`).
- Room cache v3, session-expiry handling, the owner-scoped offline status queue, pagination and pull-to-refresh are implemented and unit-tested; the offline queue and Room migrations are **not yet verified on a device**.
- Remote repository and API client compile and are wired, but real-mode flows are **untested** because the server database is down.
- Server recheck 2026-12-20: `/api/v1/health` = 503 `degraded`, `database: disconnected`; `/places` = 500; `/meta/constants` = 200; live `/openapi.json` is identical to the local snapshot (48 operations). Coverage matrix in `docs/API.md`.
- The map is now a real **open-source MapLibre map**: MapLibre Native 13.8.0 (OpenGL ES backend) with keyless OpenFreeMap vector styles and OpenStreetMap data, visible OpenFreeMap/OpenMapTiles/OSM attribution, and no location permissions. The schematic canvas is kept only as the offline/failure fallback (style/tile failure or 12 s timeout) with an Arabic error banner and «إعادة المحاولة». Verified on emulator `api36` (2026-12-20): light and dark styles, markers, marker tap → place card → detail, airplane-mode fallback, and retry back to the map.
- Existing screenshots mostly predate the redesign; `03-map.png` was refreshed for the real map on 2026-12-20, and all screenshots should be recaptured after the redesign.
- Android CLI is installed at `~/.local/bin/android`; it needs a connected device or emulator.

## What to do next

**Current priority: the Wisal Android app** — the real map is done; next is the design overhaul (needs Hisham's approval of the direction in `docs/DESIGN.md`), then account registration. Portfolio, supervisor approval and submission are deferred until Hisham asks to return to them. Supervisor approval remains unconfirmed; never invent an entity name, training period or dates.

While the database is disconnected, follow the waiting-period plan (copy kept at `/home/oldbrain_exe/.opencode/plan/wisal-waiting-period.md`):

1. Keep docs current and use verified tooling (Android CLI; see `docs/API.md`, `docs/ROADMAP.md`).
2. Redesign the UI with `unslop` — the direction in `docs/DESIGN.md` needs Hisham's approval first.
3. Add account registration (`POST auth/register`; unverified against the server) and extend device QA.
4. Re-check `/api/v1/health` each session; when the database is back, switch to real-mode verification (login, reads, status report + queue flush, review, favorite, contribute, logout, Room migrations 1→2→3 on a device) before claiming anything works.

Do not add alerts, photo upload, profile editing or moderation until team scope and the database are confirmed.

## Rules

- Never submit Hisham's coursework for him; prepare files/links and leave the final submit click to him.
- Never print, commit or screenshot credentials, tokens, `.env` files or `local.properties`.
- Do not modify the backend or database. Coordinate API changes with Mohammed through the team.
- Do not copy Marah's web UI blindly; align on tokens/patterns, then adapt to Android.
- Keep demo data clearly labeled as demo. Never present demo counts as real community activity.
- Arabic UI copy, clear and low-friction. No motivational speeches.
- Prefer small, compiling commits. Run tests before claiming done.

## Field-training reality

The official deadline is **Thu 31 Dec 2026, 23:59**. The supervisor is **م. فراس فؤاد محمد العجلة** (`felejla@ucas.edu.ps`, internal 5498). Written approval that this team project counts as the field-training entity is **not confirmed**. See `docs/FIELD_TRAINING_CONTEXT.md` before writing any report claiming otherwise.

## Useful commands

```bash
./gradlew testDebugUnitTest          # unit tests
./gradlew assembleDebug              # APK
./gradlew installDebug               # install
adb shell am start -n ps.wisal.app/.MainActivity
adb exec-out screencap -p > shot.png # screenshot

# Android CLI (needs a connected device/emulator; android info lists devices)
android info
android run --help
android screen capture --annotate -o /tmp/wisal_screen.png
android layout --pretty -o /tmp/wisal_layout.json
android input tap --help            # tap/text/swipe/scroll/key selectors
android skills list                 # official Android skills catalog
```

**Android CLI verification loop (verified 2026-12-20 on emulator `api36`):**

- `android emulator start --headless api36` boots the emulator and returns when ready; `android emulator stop api36` stops it.
- `android layout --pretty -o file.json` exposes Compose text nodes as `TextView` entries with bounds (including nested children).
- `android input tap 'text=<visible label>'` works on Compose; it entered demo mode by tapping «الدخول إلى الوضع التجريبي» then «ابدأ التجربة».
- `android screen capture --annotate -o file.png` draws numbered boxes over visible elements for visual review.
