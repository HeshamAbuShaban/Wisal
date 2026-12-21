# START HERE

You are picking up the **Android client for Wisal** (`ps.wisal.app`), built by Hisham as his field-training mobile work on a 3-person team project. This file is the orientation layer; deeper docs are in `docs/`.

## The one-paragraph context

Wisal is a web platform that helps people in Gaza find places to work/study and check community-reported electricity, internet, charging and seating. Salwa owns frontend, Marah owns UI/UX, Mohammed owns backend. Hisham owns this Android client. The app is a **complementary mobile client**, not a replacement for the web app or admin dashboard. The backend database is back: `/api/v1/health` = HTTP 200 (`status: ok`, `database: connected`) on 2026-12-21, and the core real-mode flows are now verified end-to-end on the emulator with a real account (2026-12-21). The app still defaults to a clearly labeled **demo mode** with local data.

## Current verified state (2026-12-21 UTC)

- `./gradlew testDebugUnitTest` passes (129 tests in 27 files); `./gradlew assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk` (debug ~63 MB including MapLibre native libraries for four ABIs). `./gradlew connectedDebugAndroidTest` passes 5/5 on emulator API 36 (2026-12-21).
- **Real-mode verification (emulator API 36, 2026-12-21, test user account):** login screen shows «متصل»; login and logout → login again; profile with real stats; places list (7 real places) and detail; favorites add / remove / re-add; status report saved; confirm status («آخر تحديث الآن», «تأكيدان», «بيانات حديثة»); review saved (count 1 → 2, sub-scores shown); contributions (8 places, 0 status reports for the test user); suggest place accepted (test suggestion «مكتبة اختبار وِصال» pending moderation on the live backend); offline detail shows the «بيانات محفوظة» banner; offline queue: report queued in airplane mode («بانتظار الإرسال (1)») and flushed automatically when the network returned (server `reportedAt` updated, pending rows 0). Logcat had no crashes.
- **Reliability fixes (2026-12-21):** demo and real caches are scoped separately (Room v4, composite key `(id, origin)`; `MIGRATION_3_4` drops and recreates the two cache tables once); `data:null` write responses are accepted as success; the health 503 degraded payload is kept and the UI distinguishes «وضع محدود» from «تعذّر الاتصال»; the queue flushes on pull-to-refresh and when the network returns (connectivity callback). 10 new unit tests.
- **Room migrations on device:** an old v1 APK (commit `e8efdd8`) seeded the demo cache, the current APK was installed over it, and the DB ended at `user_version = 4` with demo rows under `origin = demo`; the 3 → 4 step was also observed on an existing v3 install. Cache isolation on device: `demo|8` places + `demo|3` contributions next to `real|7` places; real Home showed the 7 real places.
- **Design:** the approved direction is applied across Auth, Home, Map, Detail, Favorites, Profile, Contribute, About and the sheets; all `docs/screenshots/` recaptured (13 files, light + dark + `13-register.png`). Accessibility: no clickable target under 44 dp on Home/Detail/Profile/Contribute/Map; 200% font scale checked on Home/Detail/Login and the Detail favorite pill fixed to stay one line.
- **Account registration is implemented and verified** (`POST auth/register`, local `RegisterRules`, `RemoteRegisterTest`, `RegisterRulesTest`): a new account was created on the live backend from the emulator on 2026-12-21, with automatic login.
- **Favorites response fix:** the live `GET users/me/favorites` returns items wrapped as `{favoriteId, savedAt, isUnavailable, place:{…}}`. The client now parses `items[].place` (`FavoritesPageDto`, `RemoteFavoritesTest`); verified on the emulator. `isUnavailable` is not surfaced in the UI yet.
- Server recheck 2026-12-21: `/api/v1/health` = 200 `ok`, `database: connected`; `/places` = 200; `/meta/constants` = 200; live `/openapi.json` is identical to the local snapshot (48 operations). Coverage matrix in `docs/API.md`.
- Devices: emulator API 36 online; physical phone `35d5637e` (API 33) not rechecked this session.
- The map is a real **open-source MapLibre map**: MapLibre Native 13.8.0 (OpenGL ES backend) with keyless OpenFreeMap vector styles and OpenStreetMap data, visible attribution, and no location permissions. The schematic canvas is kept only as the offline/failure fallback with an Arabic error banner and «إعادة المحاولة». Verified on emulator `api36` (2026-12-20).
- Android CLI is installed at `~/.local/bin/android`; it needs a connected device or emulator.

## What to do next

**Current priority: the Wisal Android app.** The backlog from the previous handoff is done (real-mode checks, reliability fixes, design rollout, fresh screenshots, smoke tests, accessibility checks, docs). Remaining candidates, in order: TalkBack spoken walkthrough on a device; pagination `nextCursor` against live data once more than one page exists; `isUnavailable` on favorite items in the UI; review queue (reports only); physical-device re-run when it has network; portfolio, supervisor approval and submission only when Hisham asks. Supervisor approval remains unconfirmed; never invent an entity name, training period or dates.

Do not add alerts, photo upload, profile editing or moderation until team scope is confirmed.

## Handoff note (2026-12-21 UTC)

- Test accounts for the live backend were provided by Hisham for QA; their credentials are not in this repository; do not print or commit them. A test suggestion «مكتبة اختبار وِصال» is pending moderation on the live backend and can be rejected by an admin.
- Commits on `main` are local only; no push.
- Re-read `docs/API.md` for the verified response shapes (favorites wrapper, registration envelope, review `user: null`, `data:null` writes, health 503 payload).
- `local.properties` no longer has the unused `WISAL_USE_DEMO_DATA` key; the build reads `WISAL_DEMO_MODE` (default `true`).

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
