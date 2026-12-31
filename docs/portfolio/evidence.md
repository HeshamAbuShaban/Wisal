# Evidence Log — وِصال (raw, dated)

Raw, reproducible evidence for the portfolio. Every entry states **what was run**
and **the date it was run**. Never add an entry here that was not observed.

Legend: ✅ verified · ⚠️ unverified · 🚧 internal goal

---

## 2026-12-28 — polish round, borderless secondary actions, push to main

- Commits on `main`: `31e5f0b` (location picker, map polish, docs), `42deb65` (About rows, interactive logo, optional map detail), `8b15f07` (About wording/team order, contributions collapse, governorate tint), `caf8993` (borderless secondary buttons and form fields). Pushed to `https://github.com/HeshamAbuShaban/Wisal` (`5ca4166..caf8993 main -> main`).
- `./gradlew testDebugUnitTest assembleDebug --console=plain` from the repo root: BUILD SUCCESSFUL; 188 tests in 37 files, 0 failures (test XML count).
- Emulator API 36, demo mode, light and dark: login/register fields are filled and borderless; map «الاتجاهات» secondary button has no outline; status sheet seat +/− buttons and note field have no outline; review suggestion chips keep a border only when selected; governorate tint and «المحافظات» chip work (tap selects/clears).
- Not verified: physical phone `35d5637e` (not connected), TalkBack, live server flows.
- Portfolio refreshed: `Wisal-Portfolio-DRAFT-2026-12-28.pdf` (27 pages, A4, TOC checked against rendered pages).
- Signing key not created or used (Hisham's decision); release APKs remain unsigned.

---

## 2026-12-15 — build, tests, backend

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result:

```
BUILD SUCCESSFUL in 55s
46 actionable tasks: 3 executed, 43 up-to-date
```

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 22 |
| failures + errors | 0 |
| skipped | 0 |

Test classes (4 files, all passing):

- `core/model/ModelsTest` — Arabic normalization, filters, staleness rules
- `core/util/TimeTextTest` — Arabic time plurals
- `core/network/MappersTest` — defensive DTO → domain mapping with Arabic defaults
- `data/DemoWisalRepositoryTest` — demo repository mutations

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 14,387 KB (≈ 14 MB) |
| Variant | debug, debug signing |
| minSdk / target | 24 / 36 |

### Backend snapshot

| Endpoint | Result (2026-12-15) |
|---|---|
| `GET https://wisal.midad.xyz/api/v1/health` | HTTP 503, `status: degraded`, `database: disconnected`, `version: 1.0.0` |
| `GET https://wisal.midad.xyz/api/v1/places` | HTTP 500 |

**Consequence:** real-mode flows remain ⚠️ UNVERIFIED. Only the demo path has been
exercised. Do not claim real-mode testing anywhere in the portfolio until a table
above shows `database: connected` and a successful `/places` response.

---

## 2026-12-16 — build, tests, backend (after session hardening)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result:

```
BUILD SUCCESSFUL in 2m 10s
48 actionable tasks: 11 executed, 37 up-to-date
```

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 41 |
| failures + errors | 0 |
| skipped | 0 |

Test classes (8 files, all passing):

- `core/model/ModelsTest` — Arabic normalization, filters, staleness rules (6)
- `core/util/TimeTextTest` — Arabic time plurals (6)
- `core/network/MappersTest` — defensive DTO → domain mapping (5)
- `core/network/SessionRefreshTest` — refresh failure → `SessionExpiredException`; successful refresh retries (6)
- `core/storage/cache/CacheMappersTest` — cache row ↔ domain round trips (5)
- `data/DemoWisalRepositoryTest` — demo repository mutations (5)
- `data/DemoCachePersistenceTest` — demo favorites/contributions survive restart (4)
- `ui/SessionExpiryTest` — expiry transition to Auth with message once; no-op when logged out/demo (4)

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |
| minSdk / target | 24 / 36 |

### Backend snapshot

| Endpoint | Result (2026-12-16) |
|---|---|
| `GET https://wisal.midad.xyz/api/v1/health` | HTTP 503, `status: degraded`, `database: disconnected`, `version: 1.0.0` |

**Consequence:** real-mode flows remain ⚠️ UNVERIFIED. The session-expiry path is covered by
unit tests against a fake network only; it has not been run on a device or against the server.

---

## 2026-12-16 — build, tests, backend (after «بيانات محفوظة» cached-places banner)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 54 |
| failures + errors | 0 |
| skipped | 0 |

New test classes (all passing):

- `data/CacheFallbackTest` — network success, failure with cache, failure without cache, expired session never falls back (4)
- `data/RemoteCacheFallbackTest` — fake offline network: saved places/detail served and flagged, no cache → error, expired session not hidden by saved data (4)
- `ui/CachedDataBannerTest` — shown only in real mode after a cached answer, hidden on fresh data, hidden after dismissal, never in demo mode (5)

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

### Backend snapshot

| Endpoint | Result (2026-12-16 01:13 UTC) |
|---|---|
| `GET https://wisal.midad.xyz/api/v1/health` | HTTP 503, `status: degraded`, `database: disconnected`, `version: 1.0.0` |

**Consequence:** real-mode flows remain ⚠️ UNVERIFIED. The cache fallback and the banner are covered
by unit tests against a fake offline network only; the banner has not been seen on a device,
because the backend database is still disconnected.

---

## 2026-12-16 — build, tests, backend (after pagination + pull-to-refresh)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 66 |
| failures + errors | 0 |
| skipped | 0 |

New and updated test classes (all passing):

- `ui/PlacePagingTest` — fresh page order and duplicate removal, a page is complete without a usable
  cursor, append below existing items without duplicates, cursor kept when more pages exist,
  load-more blocked in demo mode and while loading / while a page is in flight (6)
- `data/RemotePlacePagingTest` — fake OkHttp network: first page requests `limit=20` without a cursor
  and keeps `nextCursor`, next page sends `cursor=cursor-2` and completes the list, failed later page
  is not replaced by the saved list, first-page failure still falls back to saved places as one
  complete page (4)
- `data/CacheFallbackTest` — added: a later-page failure never falls back to the saved list (5)
- `data/DemoWisalRepositoryTest` — added: demo list is one complete page with no cursor (6)

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

### Backend snapshot

| Endpoint | Result (2026-12-16 01:29 UTC) |
|---|---|
| `GET https://wisal.midad.xyz/api/v1/health` | `status: degraded`, `database: disconnected`, `version: 1.0.0` (body timestamp 2026-12-15T23:43Z) |
| `GET https://wisal.midad.xyz/api/v1/places?limit=3` | no HTTP status returned within 10 s (curl code `000`, timeout/connection) |

**Consequence:** real-mode pagination remains ⚠️ UNVERIFIED. The cursor flow is covered by unit tests
against a fake network only. Pull-to-refresh and the «تحميل المزيد» footer have not been seen on a
device, because the backend database is still disconnected and no emulator is available here.

---

## 2026-12-16 — build, tests, backend (after split review sub-scores)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 72 |
| failures + errors | 0 |
| skipped | 0 |

New and updated test classes (all passing):

- `core/model/ReviewRulesTest` — valid scores pass, overall score checked, each sub-score checked
  separately with its own Arabic message (3)
- `data/RemoteReviewTest` — fake OkHttp network: review POST body carries distinct
  `rating` / `internetSpeed` / `quietness` / `electricityReliability` values; an invalid draft is
  rejected before any network call (2)
- `data/DemoWisalRepositoryTest` — review stores the three sub-scores on the local review; an
  out-of-range sub-score is rejected with the Arabic message (7)

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

### Backend snapshot

| Endpoint | Result (2026-12-16 01:39 UTC) |
|---|---|
| `GET https://wisal.midad.xyz/api/v1/health` | `status: degraded`, `database: disconnected`, `version: 1.0.0` (body timestamp 2026-12-16T01:39Z) |

**Consequence:** real-mode review submission remains ⚠️ UNVERIFIED. The request payload is covered
by a unit test against a fake network only; the new review sheet has not been seen on a device.

---

## 2026-12-16 — build, tests (after instrumented smoke test)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin
```

Result: `BUILD SUCCESSFUL` (exit code 0).

| Metric | Value |
|---|---|
| JVM unit tests | 72 |
| failures + errors | 0 |
| skipped | 0 |
| instrumented tests compiled | 1 (`SmokeFlowTest`) |

`SmokeFlowTest` (launch → demo login → open first place → toggle favorite) compiles but has **not**
been executed: no emulator or device is available in this environment. `PlaceCard` gained one
`testTag("place-card")` so the test can pick the first card without depending on data order.

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

---

## Verified runtime evidence (from the previous work session)

- Demo flow exercised end to end on an emulator (API 36), no crash:
  demo login → home → filters → map (clustered markers + cluster sheet) → detail →
  status update → review → favorites → contribute a place → profile → logout →
  real-mode login screen (health pill shows «وضع محدود»).
- Light and dark themes checked visually; hero surfaces switched to
  `primaryContainer` in dark mode after a contrast fix.
- 12 screenshots captured at a consistent size in `docs/screenshots/` (01–12).

---

## Pending evidence (not yet available)

| Item | Status | Note |
|---|---|---|
| Supervisor's written answer on the training entity | ⚠️ | blocks the cover page entity field |
| Working repository / APK link checked in incognito | ⚠️ | must open without Hisham's account |
| Weekly log with dates and hours | ⚠️ | only from Hisham's confirmed records |
| Real-mode flow against a healthy backend | ⚠️ | waiting on the database |
| Screen recording (60–90 s) of the demo flow | 🚧 | planned, in `docs/ROADMAP.md` |
| College logo asset for the cover header | ⚠️ | must come from the official college file |

---

## How to regenerate this log

```bash
./gradlew testDebugUnitTest assembleDebug
ls -l app/build/outputs/apk/debug/app-debug.apk
curl -s https://wisal.midad.xyz/api/v1/health
curl -s -o /dev/null -w '%{http_code}\n' https://wisal.midad.xyz/api/v1/places
```

Do not commit screenshots or files that contain credentials, tokens, or
`local.properties` content.

---

## 2026-12-19 — build, tests (after offline status-report queue)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 80 |
| failures + errors | 0 |
| skipped | 0 |

New test class (all passing):

- `data/RemoteStatusQueueTest` — fake OkHttp network: network failure on `submitStatus` stores the
  report (placeId, electricity, internet, seats, note, createdAt) and returns `Queued`; a 400
  validation answer fails and is not queued; an expired session (401 with failed refresh) fails and
  is not queued; a successful flush posts the queued report once and deletes it, and a repeat flush
  sends nothing; two queued reports are sent oldest first; a flush with the network still down keeps
  every report; an expired session during flush stops and keeps the report; `StatusQueuePolicy`
  accepts only `NETWORK_ERROR` (8 tests)
- `data/DemoWisalRepositoryTest` — updated: demo `submitStatus` returns `Sent` and never queues (7)

Room schema change: `WisalDatabase` version 1 → 2 adds the `pending_status_reports` table through
`MIGRATION_1_2`. The migration is registered in `AppContainer`; destructive fallback is not enabled.

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

### Backend snapshot

Not rechecked in this session. Last recorded check (2026-12-16 01:39 UTC):
`status: degraded`, `database: disconnected`, `version: 1.0.0`.

**Consequence:** the offline queue, its flush, the Room migration and the «قيد الإرسال» badge have
not been seen on a device or against the live API. They are covered by unit tests against a fake
network and an in-memory cache only. The Room migration itself has not been executed on a device or
emulator in this environment.

---

## 2026-12-20 — build, tests (after queue ownership and retry-policy fix)

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 90 |
| failures + errors | 0 |
| skipped | 0 |

New and updated tests (`data/RemoteStatusQueueTest`, now 18 tests):

- a report queued by user A is not sent and not counted after user B signs in on the same device;
  when A signs in again, A's report is sent
- pending counts are filtered per account
- a network failure without a signed-in user returns the original failure and stores nothing
- a queued row with a blank owner is never sent
- 400/403/404/422 delete that report and continue with the next one; 404 covered as a separate flow
- 429 and 5xx keep the report and stop the pass (no further reports attempted)
- an account change in the middle of a pass stops the rest of the pass
- `StatusQueuePolicy.flushAction` separates permanent rejections from temporary failures
- existing queue tests updated for `ownerUserId` and re-run

Room schema change: `WisalDatabase` version 2 → 3 adds `ownerUserId` to `pending_status_reports`
through `MIGRATION_2_3` (`ALTER TABLE ... ADD COLUMN ownerUserId TEXT NOT NULL DEFAULT ''`) and
deletes rows written before ownership existed. Both migrations are registered in `AppContainer`;
destructive fallback is not enabled.

UI copy change: the queued badge now reads «بانتظار الإرسال (n)», and a permanently rejected report
shows «تعذّر إرسال أحد التقارير المحفوظة.» once.

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 19,710,202 bytes (≈ 19.2 MB) |
| Variant | debug, debug signing |

### Device smoke test

Device: `35d5637e`, model `M2102J20SG` (product `vayu_tr`), Android API 33, USB.

Command (repo root):

```
./gradlew connectedDebugAndroidTest
```

Result: `BUILD SUCCESSFUL`. 1 test on `M2102J20SG - 13`, 0 failures, 0 errors, 0 skipped:
`ps.wisal.app.SmokeFlowTest.demoLoginOpenFirstPlaceAndToggleFavorite` passed (3.007 s).

- The first attempt failed before running any test (0 tests started, `device '35d5637e' not found`:
the phone dropped off USB mid-run and came back with a new transport id). The retry passed.
- After the test Gradle uninstalled the app; the debug APK was reinstalled for the manual pass and
left installed on the phone.
- `adb logcat -d` after the run: no `FATAL` crash and no Room/SQLite error from `ps.wisal.app`.

### Manual pass on the same device

1. Launched `ps.wisal.app` and signed in to demo mode.
2. Opened home, map, the first place detail, and the review sheet.
3. The review sheet shows all four rating scales: التقييم العام، سرعة الإنترنت، الهدوء،
   استقرار الكهرباء. The review was not submitted.
4. Screenshots saved outside the repo: `01-launch.png`,
   `02-home-demo.png`, `03-map.png`, `04-place-detail.png`, `05-review-sheet.png`.
5. No `FATAL` crash and no Room/SQLite error in logcat for the app process.

The v1→v2→v3 migration was not tested on the device: Room opens only after a real login and the
backend database is disconnected; no fake session was injected.

### Backend snapshot

Rechecked 2026-12-20 00:42 local (2026-12-19 22:42 UTC), `GET https://wisal.midad.xyz/api/v1/health`:
`status: degraded`, `database: disconnected`, `version: 1.0.0`.

**Consequence:** the owner-scoped queue, the 4xx/5xx flush policy, the v1→v2→v3 migrations and the
«بانتظار الإرسال» badge have not been seen on a device or against the live API. They are covered by
unit tests against a fake network and an in-memory cache only. The Room migration itself has not
been executed on a device or emulator in this environment. The demo flow (home, map, place detail,
review sheet with four rating scales) was seen on a device on 2026-12-20.

---

## 2026-12-21 (UTC) — reliability fixes, real-mode completion, design rollout, migrations, smoke tests

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result: `BUILD SUCCESSFUL` (exit code 0).

Test result XML (`app/build/test-results/testDebugUnitTest/`), aggregated:

| Metric | Value |
|---|---|
| tests | 129 |
| test files | 27 |
| failures + errors | 0 |
| skipped | 0 |

Reliability changes covered by the 10 new tests:

- `core/model/HealthTest` — healthy → «متصل», degraded database → «وضع محدود», unreachable → «تعذّر الاتصال»
- `data/RemoteHealthTest` — a 503 health payload is kept as degraded; a network failure fails the call
- `data/RemoteWriteNullDataTest` — favorite toggle, status report, confirm, review and suggest place accept a `data:null` success body; reads still reject it
- `data/CacheIsolationTest` — demo rows are invisible to the real cache scope; offline real repositories never fall back to demo rows

### Connected tests (instrumented)

Command (repo root, emulator `api36`, Android 16):

```
./gradlew connectedDebugAndroidTest
```

Result: `BUILD SUCCESSFUL`. 5 tests, 0 failures, 0 skipped:
`demoLoginOpenFirstPlaceAndToggleFavorite`, `demoSearchFiltersPlaces`, `demoQuickFilterAndClear`,
`demoFirstPlaceOpensStatusSheetAndCloses`, `demoContributeRejectsEmptyName`.

### APK

| Item | Value |
|---|---|
| Path | `app/build/outputs/apk/debug/app-debug.apk` |
| Size | 63,204,258 bytes (≈ 60.3 MiB) |
| Variant | debug, debug signing |

### Backend snapshot

`GET https://wisal.midad.xyz/api/v1/health` → `200`, `status: ok`, `database: connected`
(server timestamp `2026-12-21T20:50:28Z`).

### Real-mode checks on emulator API 36 (test user account)

- logout returned to Auth with «تم تسجيل الخروج.»; login again reached Home with the user's name
- contributions: the API returned 8 places and 0 status reports for the account; the profile listed them
- confirm status on a place with an hour-old report: «آخر تحديث الآن», «تأكيدان», «بيانات حديثة»
- suggest place: the clearly named test suggestion «مكتبة اختبار وِصال» was accepted («تم استلام اقتراح المكان وإرساله للمراجعة.») and appeared in that account's contributions as pending moderation
- offline detail: cached place shown with «بيانات محفوظة» and the stale-data warning
- offline queue: airplane mode → report queued, badge «بانتظار الإرسال (1)» → airplane mode off → queue flushed automatically (pending rows 0; server reported `reportedAt 2026-12-21T21:30:41Z`, electricity/internet available)

### Room migrations and cache isolation on device

- Built an old APK from commit `e8efdd8` (schema v1), installed it, entered demo mode (8 places seeded), then installed the current APK over it. The app opened without a crash and the DB ended at `user_version = 4` with the `origin` columns and composite primary keys; demo rows were under `origin = demo` (8 places, 3 contributions).
- Switching to real mode and signing in kept the demo rows and added `real|7` places; real Home showed the 7 real places. No demo rows appeared in real mode.
- The 3 → 4 step (installed v3 DB → current APK) was also observed: `user_version = 4`, empty cache tables after the one-time clear, real data reloaded.

### Design and accessibility

- All `docs/screenshots/` recaptured from emulator API 36 (13 files: 01–12 plus `13-register.png`), light and dark.
- Layout bounds check: no clickable target under 44 dp on Home, Detail, Profile, Contribute and Map.
- 200% font scale checked on Login, Home and Detail; the Detail favorite pill was fixed so «احفظ» stays on one line.

### Not done

- TalkBack spoken walkthrough on a device.
- Numeric contrast audit (only token review).
- Live pagination (`nextCursor`): only 7 approved places, below the page size.
- Physical-device re-run (phone was not checked this session).

**Consequence:** the reliability fixes, real-mode flows, migrations, cache isolation, design rollout and
smoke tests above are ✅ VERIFIED on emulator API 36 on 2026-12-21. TalkBack and live pagination remain
⚠️ UNVERIFIED.

---

## 2026-12-22 — v1.0.0 completion round (emulator API 36, emulator time UTC+2)

### Build and tests

```
./gradlew testDebugUnitTest assembleDebug
BUILD SUCCESSFUL
158 tests in 32 classes, 0 failures, 0 skipped

./gradlew assembleRelease
BUILD SUCCESSFUL
app/build/outputs/apk/release/app-release-unsigned.apk   44,611,582 bytes (≈ 42.5 MiB, R8 + shrinkResources)

app/build/outputs/apk/debug/app-debug.apk                57,746,654 bytes (≈ 55.1 MiB)

./gradlew connectedDebugAndroidTest   (app data cleared first)
5 tests, 0 failures, 0 errors on emulator API 36
```

### New unit test classes (2026-12-22)

- `core/storage/SecretCipherTest` — AES-256-GCM round trip, legacy plaintext read, missing/corrupt key
- `ui/theme/ContrastTest` — 36 light/dark pairs ≥ 4.5:1 (WCAG AA); `Clay` token darkened to `#A3541F`
- `data/RemoteLivePayloadsTest` — review `author`, status-history reporter/flags, favorite `isUnavailable`, pagination cursor
- `data/RemoteReviewQueueTest`, `data/DemoReviewTest` — offline review queue, edit/delete, 409 drop

### Real-mode checks on emulator API 36 (2026-12-21/22, test user accounts)

- registered a new QA account from the Register screen, auto-login, 7 live places listed
- force-stop and relaunch: session restored; `shared_prefs/wisal_session.xml` has `access_token`, `refresh_token`, `user` all prefixed `v1:`
- favorites: add on Home, appears in Favorites tab (response parsed with `isUnavailable`)
- detail: «سجل تحديثات الحالة» shows reporter names and تأكيد/منتهي badges; review authors shown from `author` («Wisal QA Test», «أحمد - مطور مستقل»)
- review: POST saved (count shown, «تقييمك/تعديل/حذف»), PATCH edit 5→4 stars («تم تحديث تقييمك.»), DELETE removed («تم حذف تقييمك.»، count restored)
- filters: 18 areas from `meta/constants` (رفح، بيت لاهيا، …)
- offline review queue: airplane mode → review on «مركز المعرفة - دير البلح» → snackbar «تم حفظ تقييمك وسيُرسل عند عودة الاتصال.» + «تقييم بانتظار الإرسال (1)» → airplane off → auto-send, badge clears, review shows «الآن», then deleted from the app
- Room on device after installing over v4: `user_version = 5`, `reviews` and `pending_reviews` tables and `isUnavailable` column present, `pending_reviews = 0`
- report-place sheet: exercised in demo mode only (no report written to production)

### Live API recheck (2026-12-22)

- `GET /api/v1/health` → 200 `ok`
- `GET /api/v1/meta/constants` → 200, 18 areas
- `GET /api/v1/places?limit=2` → 200, `hasMore=true`, `nextCursor` worked for the following page
- `GET /api/v1/places/{id}/status-reports` → 200, `reporter`, `reportedAt`, `isConfirmation`, `isExpired`
- `GET /api/v1/places/{id}/reviews` → 200, `author` and `ratingSummary` sub-averages

### Screenshots and docs

- `docs/screenshots/` refreshed on emulator API 36 (2026-12-22): 01–14, light and dark; `14-status-history.png` added; `13-register.png` now used in the portfolio.
- `docs/portfolio/portfolio.html`, `README.md`, `START_HERE.md`, `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/ROADMAP.md`, `CHANGELOG.md` updated to the 2026-12-22 state.

### Not done (still unverified)

- TalkBack spoken walkthrough on a device.
- `nextCursor` pagination inside the app (only via API with `limit=2`).
- «بيانات محفوظة» banner on a device (unit-tested only).
- live `POST reports` on production.
- release APK signed with Hisham's keystore.
- physical phone `35d5637e` (API 33) not rechecked this session.

---

## 2026-12-23 — offline drafts/queues, and app size

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

Result: both `BUILD SUCCESSFUL`. Test XML aggregated: 164 tests in 33 files, 0 failures, 0 errors,
0 skipped. New class: `data/RemotePendingQueueTest` (6 tests: queued suggestion/report payloads,
owner isolation, flush once, 422 drop, pending list). `ui/map/WisalMapDataTest` now also checks the
Gaza camera bounds. `connectedDebugAndroidTest` was not re-run on 2026-12-23.

### APK (per-ABI, 2026-12-23)

| Item | Value |
|---|---|
| `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` | ≈26 MB (was 56 MB universal) |
| `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk` | ≈23 MB |
| `app/build/outputs/apk/debug/app-x86_64-debug.apk` | ≈26 MB |
| `app/build/outputs/apk/release/app-arm64-v8a-release-unsigned.apk` | ≈14 MB (was 44.6 MB universal) |
| `app/build/outputs/apk/release/app-armeabi-v7a-release-unsigned.apk` | ≈11 MB |
| `app/build/outputs/apk/release/app-x86_64-release-unsigned.apk` | ≈14 MB |
| Variant | version 1.0.0 / 2, minSdk 24 / target 36; release unsigned (R8 + resource shrink) |

Cause of the old size: MapLibre native libraries (`libmaplibre.so` ≈8–11.5 MB) shipped for four
ABIs in one APK (≈42 MB). Splits remove the three unused copies; `useLegacyPackaging = false` keeps
the chosen library mapped from the APK instead of copied into app storage.

### Physical phone `35d5637e` (M2102J20SG, Android 13 / API 33, 2026-12-23)

- Installed `app-arm64-v8a-debug.apk` over the previous v5 install. `wisal-cache.db`
  `user_version` went 5 → 6; `pending_place_suggestions` and `pending_reports` tables exist; rows kept
  (places 15 across demo/real, contributions 6, reviews 6). Logcat showed no app crash.
- App data after install: `run-as ps.wisal.app du -sk .` = 5145 KB (≈5.1 MB), of which
  `files/mbgl-offline.db` is 4.8 MB and `databases/wisal-cache.db` 68 KB.
- Suggestion draft: opened «حسابي» → «اقترح», typed a test name, pressed Back, force-stopped the app,
  relaunched, opened «حسابي» → «اقترح»; the typed name was restored from
  `shared_prefs/wisal_drafts.xml` (keyed by account id). The test draft was removed afterwards.
- «بانتظار الإرسال» UI: one synthetic pending suggestion row (inserted into the debug app's Room
  table while the app was stopped; removed afterwards) was shown in «حسابي» under the heading
  «بانتظار الإرسال» with kind «اقتراح مكان», title, area/category and the «بانتظار الإرسال» badge.
- The phone could not reach the API during this pass («تعذّر الاتصال بالخادم» banner), so no live
  suggestion/report was queued or flushed on it; the live flush of those two queues is covered by
  unit tests only.
- Map cache cap (16 MB) and Gaza camera bounds were built and installed. After the reinstall the
  «الخريطة» tab opened on the phone with 7 places and the OpenFreeMap/OSM attribution, no crash in
  logcat; panning limits and the 16 MB cache cap were not measured visually on the device.

### Docs

- `README.md` (size table, per-ABI install, draft/queue rows, scope note), `START_HERE.md`,
  `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/ROADMAP.md`, `docs/HANDOFF_PROMPT.md`, `CHANGELOG.md`.

---

## 2026-12-24 — UI polish rounds, TalkBack check, screenshots, GitHub guide

### TalkBack check (emulator API 36, demo mode)

- Enabled TalkBack (`com.google.android.marvin.talkback`) on the emulator and started the app
  (`pm clear` then launch). The app opened in demo mode, the green focus rectangle appeared,
  and logcat showed no `FATAL EXCEPTION`. TalkBack was switched off afterwards.
- Dumped the accessibility tree (`uiautomator dump`) for Auth, Home, Map, Detail, Favorites,
  Profile, Contribute and the filter sheet, and checked each clickable node for a label and a
  minimum size (48 dp ≈ 126 px at density 420).
  - Icon buttons (back, favorite, refresh, add) and the bottom tabs expose Arabic labels.
  - Gap 1: the demo-mode switch in «حسابي» and the «متاح الآن» switch in the filter sheet were
    46–52 dp clickable switches with no spoken label (the row text was not merged).
  - Gap 2: form titles are separate text above each field (`WisalTextField`, search box), so
    the field itself had no accessible label.
  - Note: clipped peeks of the next LazyColumn item above the bottom bar (3–39 dp tall) were
    ignored as not reachable controls.
- Fixes made on `feat/ui-polish-round-2` (2026-12-24): both switch rows are now
  `Modifier.toggleable(role = Role.Switch)` rows with the inner `Switch(onCheckedChange = null)`;
  `WisalTextField` and the Home search field set `contentDescription` to their title.
  Verified with the same dump: the switch nodes are now one checkable row each
  (`[53,1741][1027,1907]` Profile, `[53,2007][1027,2161]` filter sheet).
- Not done: a full spoken walkthrough by ear on a physical phone.

### UI polish round 1 (branch `feat/ui-polish-round-1`, 5 commits; merged into `main`)

- Shared soft card shell (`WisalCard`, `softCardBorder/Shadow`), quiet `StatusPill`, rebuilt
  Profile, borderless fields and area picker, offline notice `OfflineNotice`, reworked Map
  selection panel with «عرض التفاصيل» + «الاتجاهات».
- Showcase: `docs/showcase/round-1/` (Home, Profile, Favorites, Detail, Contribute, Auth, Map).

### UI polish round 2 (branch `feat/ui-polish-round-2`, 2 commits; merged into `main`)

- Auth: removed the three-column feature strip and the intro paragraphs on demo/login/register
  cards. Filter sheet: removed its subtitle. Pending queue rows: removed the repeated
  «بانتظار الإرسال» badge. Detail loading: uses the shared `SkeletonCard`.
- Build + tests: `ANDROID_HOME=… ./gradlew testDebugUnitTest assembleDebug` → `BUILD SUCCESSFUL`
  in 3m 22s, 164 tests in 33 files, 0 failures.
- On emulator API 36 (demo mode): Auth, Profile and the filter sheet viewed after the build,
  no crash. Detail loading skeleton not captured (demo loads too fast).
- Showcase: `docs/showcase/round-2/` (`01-auth-*`, `02-profile-*`, `03-filters-*`, before/after).

### Main branch docs (commit `de889ac`, local)

- `docs/screenshots/` refreshed with the round-1 look for all 14 main screens plus
  `home-before-after.png` (captured on emulator API 36, 2026-12-24).
- `docs/GITHUB.md` (branches, APK builds, signing, releases, CI) and
  `.github/workflows/android.yml` (unit tests + debug build; release APKs when secrets exist).
  The workflow has not run on GitHub yet.
- `legacy` branch created at `6719f99` as a frozen copy of the old `main`.
- `docs/DESIGN.md`: TalkBack findings recorded; round-2 section added on the round-2 branch.

### UI polish round 3 (branch `feat/ui-polish-round-3`, 2 commits; merged into `main`)

- Home banner: one sentence («5 أماكن فيها كهرباء أو إنترنت») with the freshness meter and plain
  counts; list header subtitle «في قطاع غزة» when unfiltered.
- `QuickFilterRow` and `CategoryFilterRow` now use `FlowRow` so every chip is visible (no hidden
  horizontal scroll); filter sheet area uses the borderless `AreaPicker` dropdown with «كل المناطق».
- Build + tests green (164 tests in 33 files). On emulator API 36 (demo mode): Home, Favorites,
  filter sheet and the area menu viewed after the build, no crash.
- Showcase: `docs/showcase/round-3/`.

### Merge into main

- `feat/ui-polish-round-3` merged into `main` (`--no-ff`); rounds 1–3 are now the active app
  state on `main`. Feature branches stay in the history as-is. Not merged: none.

### Portfolio document

- `docs/portfolio/portfolio.html` updated to the 2026-12-24 state (tests 164/33, per-ABI APKs,
  Room v6, four offline queues, UI rounds 1–3, TalkBack check and fixes) and rendered to PDF.

## 2026-12-24 — UI polish round 1 (Home sample)

Branch: `feat/ui-polish-round-1` (created from `6719f99`; later merged into `main`).

### Build + unit tests

Command (repo root):

```
./gradlew testDebugUnitTest assembleDebug
```

Result:
- BUILD SUCCESSFUL (2m 11s); `testDebugUnitTest` passed (164 tests in 33 files, unchanged because the round touches UI only); debug APKs rebuilt per ABI.

### Home screen sample

- Files changed: `app/src/main/java/ps/wisal/app/ui/screens/HomeScreen.kt`, `app/src/main/java/ps/wisal/app/ui/components/Inputs.kt` (Home-only `SearchField`, filter button, chips) and `app/src/main/java/ps/wisal/app/ui/components/Common.kt` (Home-only `SkeletonCard`). Shared `StatusPill`, `PlaceArtwork`, `PlaceCard` are untouched, so Detail and the other screens keep their current look until approval.
- Design passes (unslop order): flat teal hero without gradient or column dividers; borderless cards with a 1 dp soft neutral shadow in light and a 0.55-alpha hairline in dark; flat category-tint artwork; quiet status icon + text instead of pills on Home cards; borderless 56 dp search field and filter button; filled unselected chips; shorter hero copy; header greeting replaced by the tagline «مساحات العمل والخدمات في غزة»; search placeholder «ابحث عن مكان في غزة».
- Second pass after feedback that the first result was only slightly better: segmented freshness meter (one segment per place, up to 12), hero count reads «5 أماكن فيها كهرباء أو إنترنت», faint Wisal arc in the category tile, centered card artwork, 18 sp list header, seats hidden when not reported, matching skeleton. Rebuilt and recaptured in the same session (light and dark, fresh demo data: 5 of 8 fresh, 8 places); before/after in `docs/showcase/round-1/` (`01-home-before.png`, `01-home-after.png`, `01-home-after-dark.png`, `01-home-before-after.png`).
- Not verified: instrumented smoke tests (`connectedDebugAndroidTest`) were not re-run after this change; TalkBack not checked; other screens not changed.


## 2026-12-24 — UI polish round 1 rollout (all screens, critic pass)

Branch: `feat/ui-polish-round-1` (same branch; later merged into `main`).

### Build + unit tests

- `./gradlew testDebugUnitTest assembleDebug` ran three times during the rollout; last result BUILD SUCCESSFUL, `testDebugUnitTest` passed (164 tests in 33 files, unchanged because the work is UI only).
- Files changed: `WisalUiState.kt`, `WisalViewModel.kt` (`online`/`offline` from `ConnectivityManager`, public `clearPlaceDraft()`), `WisalApp.kt` (snackbar style, `onClearDraft`), `components/Common.kt` (`WisalCard`, `SectionHeading`, `softCardBorder`/`softCardShadow`, quiet `StatusPill`, neutral service tiles), `components/PlaceCard.kt` (flat arc artwork, rebuilt `PlaceCard`/`CompactPlaceCard`), `components/Inputs.kt` (`WisalTextField`, borderless `AreaPicker`), `screens/ProfileScreen.kt` (rebuilt), `FavoritesScreen.kt`, `DetailScreen.kt`, `ContributeScreen.kt`, `HomeScreen.kt` (`animateItem()`), `AuthScreen.kt`, `AboutScreen.kt`.

### What was checked on the device

- Emulator API 36, demo mode, fresh install (`pm clear`): Home, Profile (light + dark, top and bottom), Favorites, Detail, Contribute (empty and with a saved draft restored after relaunch), Auth — all captured and viewed, no crash.
- Profile: identity card shows reputation (14), one stats card (1 أماكن مقترحة, 1 تحديثات حالة, 0 تقييمات, 2 مفضلة), three grouped contributions with «منشور» / «قيد المراجعة» dots, settings card, «تسجيل الخروج» at the bottom.
- Contribute draft state: typing «Maktaba» in the name field shows the strip «المسودة محفوظة على هذا الجهاز» with «مسح المسودة» above the keyboard; after relaunch the draft was restored with the strip already visible.
- Self-critique pass: first captures showed the duplicate favorite chip in Detail and a loose gap before «مساهماتي»; both fixed and recaptured. The area picker was still outlined against the new borderless text fields; restyled to match.
- Showcase saved in `docs/showcase/round-1/` (`02-profile-*`, `03-favorites-*`, `04-detail-*`, `05-contribute-draft-after.png`, `06-auth-after.png`).

### Not verified

- Offline banner and «بانتظار الإرسال» rows in real mode (needs a signed-in real account with no network); `online`/`offline` came from the connectivity callback and is untested live here.
- TalkBack, `connectedDebugAndroidTest`, the Map tab (blank in the emulator GL check; MapScreen was not changed beyond the shared compact card), and the physical phone `35d5637e`.


## 2026-12-25 — UI polish round 4 (dark design system, chips, login priority, CI)

Branch: `feat/ui-polish-round-4`.

### Build + unit tests

- `./gradlew testDebugUnitTest assembleDebug` (with `WISAL_DEMO_MODE=false`, the new default): BUILD SUCCESSFUL, 164 tests in 33 files.
- `ContrastTest`: dark pairs updated to the new tonal ramp (`#111815` background, `#1B2521` cards, `#25312C` sheet cards, `#2B3A34` nested tiles) plus light nested-tile pairs; all ≥ 4.5:1.
- Changed: `Theme.kt`, `Common.kt` (no dark card border, `controlSurfaceColor`/`controlBorder`, tonal tiles), `Inputs.kt` (compact chip, single-row `QuickFilterRow`, borderless search/filter), `HomeScreen.kt`, `PlaceCard.kt`, `DetailScreen.kt`, `ContributeScreen.kt`, `AboutScreen.kt`, `MapScreen.kt`, `AuthScreen.kt`, `WisalUiState.kt` (demo default false), `app/build.gradle.kts` (`WISAL_DEMO_MODE` default false), `SmokeFlowTest.kt`, `.github/workflows/android.yml`, docs.

### What was checked on the devices

- Emulator API 36, fresh install (`pm clear`), network on: login card, badge «متصل», no demo link.
- Same emulator with airplane mode on, relaunched: banner «لا يوجد اتصال الآن» + «تجربة محلية»; tapping it opens the demo card («ابدأ التجربة»), then Home.
- Demo mode light + dark: Home with one compact chip row (all six chips visible), dark cards with no strokes; dark Favorites, Profile and filter sheet viewed; no crash in `logcat -b crash`.
- Phone `35d5637e` (dark), arm64 debug APK from `main` + round 4 installed as update; Home shows the tonal dark design and the single chip row; screenshot saved to `docs/showcase/round-4/`.

### Not verified

- TalkBack walkthrough, instrumented `connectedDebugAndroidTest` re-run (label handling updated for «تجربة محلية»), Detail/Contribute/Map inspected in dark only through shared components, real-server login on this build, first GitHub Actions run (repo still local).


## 2026-12-25 — UI polish round 5 (contributions state, draft handling, primary depth)

Branch: `feat/ui-polish-round-5`.

- Build + tests: `./gradlew testDebugUnitTest assembleDebug` — BUILD SUCCESSFUL, 172 tests in 34 files (new `ContributionStatusTest`: pending/approved/rejected/hidden synonyms, type-based defaults, unknown value; `MappersTest`: review/status/place contribution mapping, rejection reason).
- Changed: `Models.kt` (`ContributionStatus`, `contributionStatusOf`), `Mappers.kt`, `dto/Dtos.kt`, `RemoteWisalRepository.kt` (contributions cache + fallback + optional reviews), `PlaceCache.kt` (`replaceContributions`), `ProfileScreen.kt` (tinted status pill), `ContributeScreen.kt` (inline validation, restore banner, clear dialog), `Inputs.kt` (`WisalTextField` error slot), `HomeScreen.kt` (panel gradient + arc watermark), docs.
- Phone `35d5637e` (dark): new APK installed; Home panel viewed with the gradient and arc; Profile in real mode showed «لا مساهمات بعد» because the phone could not resolve `wisal.midad.xyz` at that time (ping: unknown host) — the list is served from the API; the offline fallback cache was added after this run.
- Emulator API 36 (demo mode): Profile pills and Contribute states checked and captured in `docs/showcase/round-5/`.
- Not verified: real-mode contributions mapping against a live account (no account credentials in the workspace; phone offline), TalkBack.


## 2026-12-25 — GitHub publish, CI fix, portfolio and bundle refresh

- Token held only in `~/.config/gh_token.txt` (permissions fixed from 644 to 600); never printed or committed.
- Public repo created: https://github.com/HeshamAbuShaban/Wisal; default branch set to `main` after the first push order (API PATCH). Pushed `main`, `legacy` and `feat/ui-polish-round-1` … `round-5`.
- CI run 1 (feat/ui-polish-round-5, 57e9b9e) and run 2 (main, 9c973fa): failed at `Set up Android SDK` — `android-actions/setup-android@v3` requested the removed `tools` package (`Failed to find package 'tools'`).
- CI run 3 (main, 04fb64c): SDK setup and build/tests passed (BUILD SUCCESSFUL in 3m 43s), but `Upload debug APKs` failed: `if-no-files-found: warning` is invalid for `actions/upload-artifact@v4` (valid: warn/error/ignore).
- CI run 4 (main, f22712d, run 51702479241): SUCCESS. `testDebugUnitTest assembleDebug` passed, 4 debug APKs built and uploaded as artifact `wisal-debug-apks`; release job skipped (not a tag).
- Not verified: `v*` tag release path (would publish a GitHub Release), and real-mode «مساهماتي» badges on a live account.


## 2026-12-25 — portfolio refreshed for rounds 4–5 and repo link

- `docs/portfolio/portfolio.html` updated: five UI rounds, dark tonal system, login-first/demo fallback, client-side contribution states, draft UX, 172 tests in 34 files, public repo link, 3 new evidence pages (`round-4/04`, `round-4/05`, `round-4/06`, `round-5/01`, `round-5/02`, `round-5/06`).
- Rendered `Wisal-Portfolio-DRAFT-2026-12-25.pdf`: 26 pages, A4; TOC page numbers checked against pdftotext per page; cover / hosting / weekly fields still open.
- College bundle refreshed: new 2026-12-25 debug APK from `main` (rounds 1–5), new PDF and updated `README.txt` / `SHA256SUMS.txt`.


## 2026-12-25 — release v1.0.0 and final portfolio/bundle

- Tag `v1.0.0` run 1 (51706770623, 7c4817c): build success, release job failed at `Publish GitHub Release` with `failed to run git: fatal: not a git repository` (release job has no checkout). Fixed by `GH_REPO` and `--repo` in `.github/workflows/android.yml`; tag moved to `39bf13d`.
- Tag `v1.0.0` run 2 (51707064643, 39bf13d): SUCCESS. Public release published: https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.0 with 4 debug APKs + `SHA256SUMS.txt`.
- `main` run 51707061557 (39bf13d): SUCCESS.
- Portfolio updated with the release link and CI status; PDF 26 pages, TOC matches pdftotext headings; pages 10/20/22 visually checked.
- College bundle refreshed to 2026-12-25 APK (27,258,725 bytes) and PDF (4,453,418 bytes); `sha256sum -c SHA256SUMS.txt` → 6/6 OK.


## 2026-12-29 — portfolio filled, WisalAdmin section, weekly log from git, release v0.2.0

- Cover filled with user-provided data: training entity `Webura`, field supervisor `صهيب البسيوني`, academic supervisor `م. فراس فؤاد محمد العجلة`, training period line and submission date `31 ديسمبر 2026` (from Hisham; still to confirm on Classroom). Exact start/end dates and hours are still not given and were not invented.
- Work Link: Google Drive placeholder removed; GitHub repo + public APK release are the work link. `wisal.midad.xyz` noted as the team live service (HTTP 200 checked on 2026-12-29).
- New independent section 8 for WisalAdmin with Introduction / Problem Statement / Work Description / Work Link and two screenshots; links: repo and release `v0.2.0` (anonymous asset download returns HTTP 200).
- Weekly log (secondary) now built from the real git history: 69 commits in Wisal and 5 in WisalAdmin until 2026-12-29, grouped into 4 periods; hours left to the signed attendance sheet.
- Rendered `Wisal-Portfolio-DRAFT-2026-12-29.pdf`: 28 pages, A4; TOC entries checked against pdftotext per page (8 → p26, 9 → p27, 10 → p28); pages 1, 11, 26, 27 visually checked.
- WisalAdmin: public repo created, CI green for `96fe9d2`, `6062739`, `91a91dc` and tag `v0.2.0`; release published with 4 debug APKs + `SHA256SUMS.txt`; Wisal 1.0.0 and WisalAdmin 0.2.0 APKs installed and opened on phone `35d5637e` (Android 13).
