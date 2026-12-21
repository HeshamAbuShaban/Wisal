# START HERE

You are picking up the **Android client for Wisal** (`ps.wisal.app`), built by Hisham as his field-training mobile work on a 3-person team project. This file is the orientation layer; deeper docs are in `docs/`.

## The one-paragraph context

Wisal is a web platform that helps people in Gaza find places to work/study and check community-reported electricity, internet, charging and seating. Salwa owns frontend, Marah owns UI/UX, Mohammed owns backend. Hisham owns this Android client. The app is a **complementary mobile client**, not a replacement for the web app or admin dashboard. The backend database is back: `/api/v1/health` = HTTP 200 (`status: ok`, `database: connected`) on 2026-12-21, and the core real-mode flows are now verified end-to-end on the emulator with a real account (2026-12-21). The app still defaults to a clearly labeled **demo mode** with local data.

## Current verified state (2026-12-21)

- `./gradlew testDebugUnitTest` passes (119 tests in 23 files); `./gradlew assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk` (debug ~63 MB including MapLibre native libraries for four ABIs).
- The demo flow was exercised on a device (API 33, 2026-12-20) with no crashes: login → home/search/filters → map → detail → confirm/update status → review → favorite → contribute → profile → logout; the instrumented smoke test passes.
- Merged Home candidate (old teal hero/artwork/pills + new ordering/freshness) built and checked on emulator API 36 on 2026-12-21, light/dark; awaiting Hisham's approval before rollout.
- Room cache v3, session-expiry handling, the owner-scoped offline status queue, pagination and pull-to-refresh are implemented and unit-tested; the offline queue and Room migrations are **not yet verified on a device**.
- **Account registration is implemented and verified** (`POST auth/register`, local `RegisterRules`, `RemoteRegisterTest`, `RegisterRulesTest`): a new account was created on the live backend from the emulator on 2026-12-21, with automatic login. Logout was not tested in real mode (it would need the account password again).
- **Real-mode verification (emulator API 36, 2026-12-21, real account):** login screen shows «متصل»; registration + auto-login; profile with real stats; places list (7 real places) and detail; favorites add / remove / re-add; status report saved (live status updated to «آخر تحديث الآن» and «بيانات حديثة»); review saved (count 1 → 2, sub-scores shown); confirm-status was refused by the server's cooldown message right after a report («لقد أرسلت تحديثاً لهذا المكان مؤخراً…»), so confirm is **not yet verified**. Logcat had no crashes. Cache mixing, `data:null` write responses, the health error copy and queue-flush triggers are still open as before.
- **Favorites response fix:** the live `GET users/me/favorites` returns items wrapped as `{favoriteId, savedAt, isUnavailable, place:{…}}`. The client had read the wrapper as a place, which showed «مكان بدون اسم». It now parses `items[].place` (`FavoritesPageDto`, `RemoteFavoritesTest`); verified on the emulator. `isUnavailable` is not surfaced in the UI yet.
- The offline status queue and Room migrations are still **not verified on a device**.
- Server recheck 2026-12-21: `/api/v1/health` = 200 `ok`, `database: connected`; `/places` = 200; `/meta/constants` = 200; live `/openapi.json` is identical to the local snapshot (48 operations). Coverage matrix in `docs/API.md`.
- Devices: emulator API 36 online; physical phone `35d5637e` (API 33) attached with app installed but offline (no network route) at last check.
- The map is now a real **open-source MapLibre map**: MapLibre Native 13.8.0 (OpenGL ES backend) with keyless OpenFreeMap vector styles and OpenStreetMap data, visible OpenFreeMap/OpenMapTiles/OSM attribution, and no location permissions. The schematic canvas is kept only as the offline/failure fallback (style/tile failure or 12 s timeout) with an Arabic error banner and «إعادة المحاولة». Verified on emulator `api36` (2026-12-20): light and dark styles, markers, marker tap → place card → detail, airplane-mode fallback, and retry back to the map.
- Existing screenshots mostly predate the redesign; `03-map.png` was refreshed for the real map on 2026-12-20, and all screenshots should be recaptured after the redesign.
- Android CLI is installed at `~/.local/bin/android`; it needs a connected device or emulator.

## What to do next

**Current priority: the Wisal Android app** — core real-mode flows are verified (2026-12-21) and registration is done; next is Hisham's approval of the Home design, remaining real-mode checks, fresh screenshots and the open reliability fixes. Portfolio, supervisor approval and submission are deferred until Hisham asks to return to them. Supervisor approval remains unconfirmed; never invent an entity name, training period or dates.

Next steps:

1. Approve/adjust the merged Home candidate, then apply the direction to shared components and remaining screens and refresh screenshots.
2. Finish real-mode checks on emulator API 36: confirm status (retry after the server cooldown), logout, contributions, suggest place, offline queue flush; then the physical device when it has network. Clear app data before switching modes to avoid cache mixing.
3. Fix issues surfaced by testing/audit as confirmed (demo/real cache separation, `data:null` write responses, health error copy, queue flush triggers).
4. Apply the same design direction to the remaining screens; recapture all `docs/screenshots/`.

Do not add alerts, photo upload, profile editing or moderation until team scope is confirmed.

## Handoff note (2026-12-21)

- A local test account exists on the live backend (created during real-mode QA). Its credentials are not in this repository; do not print or commit them.
- Commits on `main` are local only; no push.
- Re-read `docs/API.md` for the verified response shapes (favorites wrapper, registration envelope, review `user: null`).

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
