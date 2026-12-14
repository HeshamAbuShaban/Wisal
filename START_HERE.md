# START HERE

You are picking up the **Android client for Wisal** (`ps.wisal.app`), built by Hisham as his field-training mobile work on a 3-person team project. This file is the orientation layer; deeper docs are in `docs/`.

## The one-paragraph context

Wisal is a web platform that helps people in Gaza find places to work/study and check community-reported electricity, internet, charging and seating. Salwa owns frontend, Marah owns UI/UX, Mohammed owns backend. Hisham owns this Android client. The app is a **complementary mobile client**, not a replacement for the web app or admin dashboard. The backend database is currently disconnected (`/api/v1/health` = `degraded`, `/places` = HTTP 500), so the app defaults to a clearly labeled **demo mode** with local data. Do not fake a working server.

## Current verified state (2026-12-15)

- `./gradlew testDebugUnitTest` passes.
- `./gradlew assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk`.
- Demo flow is complete and was exercised on an emulator (API 36) with no crashes: login → home/search/filters → map (clustered markers) → detail → confirm/update status → review → favorite → contribute → profile → logout.
- Light and dark themes verified visually; hero surfaces adapt for dark contrast.
- Screenshots for the portfolio are in `docs/screenshots/01..12`.
- Git is initialized; the whole starter is the first commit.
- Remote repository and API client compile and are wired, but real-mode flows are **untested** because the server database is down.
- The map is a deliberate **schematic** canvas, not Google Maps. The UI says so.

## What to do next

The app foundation is done; the binding constraint is course paperwork, then evidence, then reliability. Follow `docs/HANDOFF_PROMPT.md` (the mission brief). In order:

1. **Unblock the field-training entity**: has Hisham sent the written approval request to م. فراس? (Draft in `docs/FIELD_TRAINING_CONTEXT.md`.) Wait for the written answer before any cover page names an entity.
2. **Build the portfolio skeleton** (`docs/portfolio/`) with the official structure and the existing screenshots; fill placeholders as answers arrive.
3. **Reliability work as scoped commits**: Room caching, session hardening, pagination, review sub-scores, one instrumented smoke test.
4. **Re-check the real API** each session; only test real-mode flows when the database is connected. Until then real mode stays labeled unverified.
5. **Improve the map** only if the team agrees on a provider/key; do not hardcode a key.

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
```
