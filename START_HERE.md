# START HERE

You are picking up the **Android client for Wisal** (`ps.wisal.app`), built by Hisham as his field-training mobile work on a 3-person team project. This file is the orientation layer; deeper docs are in `docs/`.

## The one-paragraph context

Wisal is a web platform that helps people in Gaza find places to work/study and check community-reported electricity, internet, charging and seating. Salwa owns frontend, Marah owns UI/UX, Mohammed owns backend. Hisham owns this Android client. The app is a **complementary mobile client**, not a replacement for the web app or admin dashboard. The backend database is back: `/api/v1/health` = HTTP 200 (`status: ok`, `database: connected`) on 2026-12-21, and the core real-mode flows are now verified end-to-end on the emulator with a real account (2026-12-21). The app still defaults to a clearly labeled **demo mode** with local data.

## Current verified state (2026-12-28 UTC)

- **2026-12-28 polish:** About footer «صُنع بعناية لغزة.» and team row order (Mohammed, Salwa, Marah); «مساهماتي» collapsed to the newest 3 with «عرض الكل (N)»; optional governorate tint on the map (`GazaRegions`, «المحافظات» chip, tap to select); secondary buttons are filled and borderless in both themes (`WisalSecondaryButton`: map «الاتجاهات», picker actions, seat +/−); review chips keep a border only when selected; login/register and Detail sheet fields are filled and borderless (`wisalFieldColors()`). `./gradlew testDebugUnitTest assembleDebug` green (188 tests in 37 files); emulator API 36 light/dark checked: login fields, map secondary button, status sheet seat controls/note field. Not verified on the phone `35d5637e` (not connected).

- **Location picker (2026-12-27):** «اقترح مكاناً» now has a precise location step: a full-screen MapLibre picker with a fixed center pin, a 100 m duplicate-check ring, approved places as quiet dots, `موقعي الحالي` (runtime permission asked only on tap, platform `LocationManager`, no Play Services), and an offline fallback (retry / area centre / my location). Confirm is blocked outside Gaza and when the point clearly belongs to another area; the picker then offers a one-tap area switch. The map edge is soft: a 0.1° margin, a short hint, then the camera eases back to the nearest inside point (picker and main map). The suggestion form now requires a picked point and forwards its coordinates to `POST places` (previously the submit rebuild dropped latitude/longitude and every suggestion fell back to 34.45, 31.50). Verified on emulator API 36 in demo mode: open picker, map tiles, drag, nearby warning, area mismatch + switch, permission dialog + `موقعي الحالي`, confirm back to the form, soft edge on the main map. Unit tests: `LocationRulesTest` + mapper cases. Not verified: live `POST places` with the new coordinates, permission denial path on a physical phone.

- `./gradlew testDebugUnitTest` passes (184 tests in 35 files, 2026-12-27); `./gradlew assembleDebug` produces one APK per ABI in `app/build/outputs/apk/debug/` (`app-arm64-v8a-debug.apk` ≈26 MB; the old universal debug APK was 56 MB); `./gradlew assembleRelease` produces per-ABI unsigned APKs in `app/build/outputs/apk/release/` (`app-arm64-v8a-release-unsigned.apk` ≈14 MB, R8 + resource shrinking, version 1.0.0/2; the old universal release was 44.6 MB). `./gradlew connectedDebugAndroidTest` passes 5/5 on emulator API 36 (2026-12-22; clear app data first or the app opens logged-in and the demo-entry smoke step times out).
- **Real-mode verification (emulator API 36, 2026-12-21/22, test user accounts):** health 200 `ok`, login screen shows «متصل»; registration of a new account with automatic login; session survives force-stop and `shared_prefs/wisal_session.xml` stores all three values as `v1:` ciphertext; places list (7 real places); favorites add and list; status history with reporter names and confirm/expired badges; review author names read from `author` (not null); review add (POST), edit (PATCH) and delete (DELETE) with aggregates restored; filters list 18 areas from `meta/constants`; offline review queue: airplane mode → review → snackbar «تم حفظ تقييمك وسيُرسل عند عودة الاتصال.» + badge «تقييم بانتظار الإرسال (1)» → network back → auto-send, badge clears, review appears («الآن»), then deleted. Report-a-place was exercised only in demo mode (live `POST reports` was not called on production).
- **Room v6 on device (2026-12-23, physical phone `35d5637e`, API 33):** the arm64 debug APK was installed over the v5 app; `user_version = 6`, new `pending_place_suggestions` and `pending_reports` tables exist, and places (15 rows across demo/real), contributions (6) and reviews (6) were kept. App data about 5.1 MB (MapLibre cache 4.8 MB).
- **UI polish round 1 (2026-12-24, branch `feat/ui-polish-round-1`):** started as the Home sample (`docs/showcase/round-1/01-home-before-after.png`), then rolled out to every screen after approval: shared `WisalCard` soft surfaces, quiet `StatusPill`, flat artwork with the Wisal arc, 18 sp `SectionHeading`, filled borderless fields. Profile was rebuilt from scratch (identity card with reputation, compact one-row stats card, grouped contributions with dot status, settings card with «عن وِصال» row, quiet logout, «بانتظار الإرسال» with offline banner). Favorites uses the rebuilt `PlaceCard`; Detail drops the duplicate favorite chip and uses soft cards plus a tonal confirm button; Auth/About drop the hard border; Contribute has a live draft strip with «مسح المسودة», an offline banner and animated state changes; snackbar restyled. New `online`/`offline` UI state and `clearPlaceDraft()`. Showcase: `docs/showcase/round-1/02-profile-before-after.png`, `03-favorites-before-after.png`, `04-detail-before-after.png`, `05-contribute-draft-after.png`, `06-auth-after.png`. `testDebugUnitTest assembleDebug` green (164 tests, three builds); Profile (light/dark), Favorites, Detail, Contribute with draft, Auth viewed on emulator API 36. Offline banner and pending rows in real mode, TalkBack and instrumented tests not re-run.
- **Draft + size work (2026-12-23):** the place-suggestion form keeps a per-account device draft (Room-independent SharedPreferences file `wisal_drafts`) and restores it after leaving the screen and after force-stop + relaunch on the physical phone; place suggestions and place reports now queue offline like status/review (Room v6, owner-scoped, flushed on reconnect, listed under «بانتظار الإرسال» in «حسابي»; repository tests 6 new, 164 total). APKs are split per ABI; MapLibre ambient cache is capped at 16 MB and the map camera is bounded to Gaza. Offline queue UI for suggestions/reports and the pending list were checked by unit tests; the physical phone was offline at the time, so a live flush of those two new queues was not exercised.
- **Earlier verified on 2026-12-21:** login/logout, profile stats, confirm status, suggest place (test suggestion «مكتبة اختبار وِصال» pending moderation on the live backend), offline detail «بيانات محفوظة», offline status queue flush, Room migration v1→v4 and cache isolation (`demo|…` vs `real|…`), design rollout, 44 dp targets and 200% font scale.
- **Added 2026-12-23:** per-account place-suggestion drafts, offline queue + flush for place suggestions and place reports, «بانتظار الإرسال» list in «حسابي», ABI-split APKs, 16 MB MapLibre ambient-cache cap, Gaza camera bounds, Room v6. (Dark-theme palette contrast improvements of 2026-12-22/23: `DarkColors` raised and tested with 38 pairs; `ContrastTest` passes.)
- **Added 2026-12-22:** review author mapping, favorite `isUnavailable` (card badge «لم يعد متاحاً» + Favorites banner), status-history card in Detail, owner review edit/delete, report-place sheet (`POST reports`), area options from `meta/constants`, offline review queue (Room v5), session encryption with Android Keystore (AES-256-GCM, legacy plaintext still readable), release R8 build, version 1.0.0, WCAG AA contrast test (36 pairs; `Clay` token darkened to `#A3541F`), CHANGELOG.
- **Server check 2026-12-22:** `health` 200 `ok`; `meta/constants` 18 areas; `places?limit=2` returns `hasMore=true` with a working `nextCursor`; `status-reports` returns `reporter/reportedAt/isConfirmation/isExpired`; `reviews` returns `author` and `ratingSummary` sub-averages. API coverage: 22 of 48 operations wired (all non-admin except account/avatar/photos/uploads/alerts). Matrix in `docs/API.md`.
- **Screenshots:** 16 numbered files in `docs/screenshots/` (01–16; 01/02/09 refreshed and 15–16 added on 2026-12-28; `docs/showcase/round-6/` added). `docs/portfolio/portfolio.html` and `evidence.md` updated to 2026-12-29; README has the ordered gallery.
- **Devices:** emulator API 36 online; physical phone `35d5637e` (API 33) not rechecked this session (it passed the single smoke test on 2026-12-20).
- The map is a real **open-source MapLibre map**: MapLibre Native 13.8.0 (OpenGL ES backend) with keyless OpenFreeMap vector styles and OpenStreetMap data, a visible attribution chip, and the MapLibre logo watermark hidden. The location permission is requested only inside the place-location picker. The schematic canvas is kept only as the offline/failure fallback with an Arabic error banner and retry.
- Android CLI is installed at `~/.local/bin/android`; it needs a connected device or emulator.

## What to do next

**Current priority: the Wisal Android app — v1 is complete and pushed to GitHub (`main` + `origin/main`); UI rounds 1–5 are merged, and the 2026-12-28 pass adds the About wording/order, the collapsed «مساهماتي» list, the optional governorate tint on the map and borderless secondary buttons/fields.** Commits and pushes to Hisham's own repos are allowed after tests pass; coursework submissions and new releases still wait for Hisham. Remaining: sign the per-ABI release APK with Hisham's keystore; TalkBack spoken walkthrough; check the «بيانات محفوظة» banner on a device; physical-device re-run when it has network; refresh the portfolio and submission bundle for the 2026-12-28 state; verify WisalAdmin map after admin login; admin place editing waits for a backend endpoint from Mohammed. Supervisor approval remains unconfirmed; never invent an entity name, training period or dates.

Open decisions for the team/Hisham: push/nearby alerts (no documented schema or FCM token), image/avatar upload, profile editing, moderation screens. Do not add these until scope is confirmed.

## Handoff note (2026-12-22 UTC)

- Test accounts for the live backend were provided by Hisham for QA; their credentials are not in this repository; do not print or commit them. The emulator currently has a clean app install (data cleared, demo mode default). The QA account `WisalQATest22` and the test suggestion «مكتبة اختبار وِصال» remain on the live backend; ask the admin to remove them.
- `main` is pushed to `https://github.com/HeshamAbuShaban/Wisal`; no force-push, no new release tag without Hisham.
- Re-read `docs/API.md` for the verified response shapes (favorites wrapper, registration envelope, review `author`, `status-reports`, `meta/constants`, `data:null` writes, health 503 payload).
- Connected tests assume fresh app data; run `adb shell pm clear ps.wisal.app` before `connectedDebugAndroidTest` if the app is installed and logged in.
- `local.properties` uses `sdk.dir` only; the build reads `WISAL_DEMO_MODE` (default `true`). Release signing reads `WISAL_RELEASE_STORE_FILE`, `WISAL_RELEASE_STORE_PASSWORD`, `WISAL_RELEASE_KEY_ALIAS`, `WISAL_RELEASE_KEY_PASSWORD`; without them release is unsigned.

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
