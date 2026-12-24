# Roadmap

Ordered by field-training value, not by technical novelty. Ship evidence first; refactor only when it unblocks something.

## Done (foundation)

- [x] Gradle/Compose project, package `ps.wisal.app`, minSdk 24 / target 36.
- [x] Wisal identity: palette, bundled IBM Plex Sans Arabic, logo, light/dark.
- [x] Domain models, Arabic search normalization, filters, staleness rules.
- [x] DTOs + defensive mappers + OpenAPI snapshot.
- [x] OkHttp client with envelope parsing, Bearer auth, refresh-on-401, Arabic errors.
- [x] Session and settings stores.
- [x] Repository contract, demo repository with local mutations, remote repository.
- [x] ViewModel + state model + custom navigation + bottom bar.
- [x] Screens: Auth, Home, Map (MapLibre; schematic offline fallback), Detail, Favorites, Profile, Contribute, About.
- [x] Components: cards, pills, tiles, banners, skeletons, empty states, filter sheet.
- [x] Unit tests (models, time, mappers, demo repository).
- [x] `assembleDebug` + `testDebugUnitTest` green.

## Now — evidence and honesty (next 3 days)

- [x] Run the APK on an emulator (API 36); demo flow exercised end-to-end, no crashes; dark theme fixed for contrast.
- [x] Capture screenshots at a consistent size (14 in `docs/screenshots/`, light + dark; refreshed 2026-12-22, added `14-status-history.png`).
- [x] Recheck `/health` and `/places`; recorded: 2026-12-14 degraded / HTTP 500; rechecked 2026-12-21: 200 `ok` / `database: connected` (recheck each session).
- [x] Git initialized; starter committed.
- [ ] Record a 60–90 second screen capture of the demo flow for the portfolio.
- [ ] Send the written approval request to the supervisor (see `FIELD_TRAINING_CONTEXT.md`) — **highest priority; blocks the portfolio cover**.
- [x] Build the portfolio skeleton in `docs/portfolio/` from the official structure (`portfolio.html`, 22 A4 pages, print-ready; evidence in `evidence.md`, updated to 2026-12-22 facts). Remaining: fill placeholders (entity, links, weekly log), render PDF.

## Week 1 — reliability

- [x] Add Room: `places`, `favorites`, `contributions` behind a `PlaceCache` interface (v1 schema, mapper tests).
- [x] Persist demo favorites/contributions/status across process death (Room cache; seed guarded by "cache has places").
- [x] Read cached places in remote mode behind a visible "بيانات محفوظة" banner (deliberately not done silently).
- [x] Handle expired refresh token: clear session and return to Auth with an Arabic message.
- [x] Add pagination: load more on scroll using `nextCursor`.
- [x] Add pull-to-refresh on Home/Favorites.
- [x] Split review sub-scores (internet speed, quietness, electricity reliability) in the UI.
- [x] Instrumented smoke tests: 5 tests in `SmokeFlowTest` (favorite toggle, Arabic search, quick filter + clear, status sheet open/close, contribute empty-name validation). First single test passed on device API 33 on 2026-12-20; all 5 passed on emulator API 36 on 2026-12-21.
- [x] Real-mode verification (2026-12-21, emulator API 36, real account): registration + auto-login, profile, places list/detail, favorites add/remove, status report, review, favorite toggle; logcat clean. Favorites response wrapper parsed correctly and covered by `RemoteFavoritesTest`.
- [x] Real-mode remaining (2026-12-21, emulator API 36, test user account): confirm status («آخر تحديث الآن», «تأكيدان»), logout → login again, contributions (8 places, 0 status reports), suggest place (test suggestion «مكتبة اختبار وِصال» pending moderation), offline queue flush on network return (queued in airplane mode, flushed automatically, server `reportedAt` updated). Room migrations 1→2→3→4 executed on the emulator from an old v1 APK; cache isolation verified (demo and real rows in separate scopes).
- [x] Reliability fixes (2026-12-21): demo/real cache scoping (Room v4), `data:null` write responses accepted, health 503 degraded payload kept with distinct «وضع محدود» / «تعذّر الاتصال» copy, queue flush on pull-to-refresh and when the network returns; 10 new unit tests (129 total in 27 files).
- [ ] Baseline profile or Macrobenchmark only if time allows; not required for the course.

## Week 2 — product depth

- [x] Real map (open source only, no Google key): MapLibre Native 13.8.0 (OpenGL ES backend, BSD-2-Clause) with keyless OpenFreeMap vector styles and OSM data, visible attribution, `SchematicGazaMap` offline/failure fallback with retry; verified on emulator API 36 on 2026-12-20 (light/dark styles, marker tap → place card → detail, airplane-mode fallback, retry).
- [ ] Location permission + "near me" sort, with a clear privacy note and graceful denial (not started; needs separate approval).
- [x] Account registration (`POST auth/register`) implemented and verified on the live backend (2026-12-21).
- [ ] Team scope decision: place photo upload (`photos` / `uploads`) and alerts (only with a notification policy). Confirm before building.
- [x] Design overhaul (direction in `docs/DESIGN.md`, Home approved 2026-12-21): old Home's teal status hero, artwork, tinted pills and clay warmth with the new ordering, freshness stamps and cleaner metrics; applied across Auth, Home, Map, Detail, Favorites, Profile, Contribute, About and the sheets; all `docs/screenshots/` recaptured (13 files, light + dark + register).
- [ ] Image upload for place suggestions (multipart + compression + retry).
- [ ] Nearby status alerts only if the team agrees on notification policy; otherwise leave out.
- [x] Offline queue for status reports with explicit "will send later" state.
- [x] Offline queue for reviews (Room v5 `pending_reviews`, badge «تقييم بانتظار الإرسال», auto-send on network return, 409 dropped); verified on emulator API 36 2026-12-22.
- [x] Review author from `author`, favorite `isUnavailable` in UI, status history card, owner review edit/delete, report-place sheet (`POST reports`), areas from `meta/constants` (2026-12-22).
- [ ] Moderation status polling for the user's own contributions.
- [x] Accessibility pass (2026-12-21): content-description audit, no clickable target under 44 dp on Home/Detail/Profile/Contribute/Map, 200% font scale checked on Home/Detail/Login (Detail favorite pill fixed to stay one line).
- [x] Numeric contrast audit (2026-12-22): `ContrastTest` checks 36 light/dark pairs against WCAG AA (4.5:1); `Clay` darkened to `#A3541F`.
- [ ] TalkBack spoken walkthrough on a device (not done). 2026-12-24: a TalkBack check on emulator API 36 (the app runs and focus works, accessibility tree scanned) found two label gaps to fix: the demo switch and the filter-sheet «متاح الآن» switch, and form titles not attached to their fields. See `docs/DESIGN.md`.
- [ ] Arabic copy review with a native speaker (Salwa/Marah).

## Before release (not required for field training)

- [x] Move tokens to Keystore-backed encryption (AES-256-GCM via Android Keystore, 2026-12-22).
- [x] Release build: R8 minify + resource shrink enabled, version 1.0.0/2, unsigned `app-release-unsigned.apk` builds (2026-12-22).
- [ ] Release signing with Hisham's keystore (env vars wired; key not provided yet) and baseline profile.
- [ ] Crash reporting with consent and no PII.
- [ ] Privacy policy and data-retention note.
- [ ] CI: build + unit tests + lint on every push.
- [x] Versioning and changelog (`CHANGELOG.md`, 2026-12-22).

## Explicitly not planned

- Booking, payments, subscriptions, loyalty.
- Chat between users.
- Continuous background location tracking.
- Reimplementing the admin dashboard in the app.
- Automatic guarantees of internet speed or electricity.

## Polish pass — 2026-12-23

- [x] Offline queue + flush for place suggestions (`pending_place_suggestions`) and place reports (`pending_reports`), owner-scoped, with the same 4xx-drop / 5xx-stop rules as status reports (Room v6, 6 new unit tests in `RemotePendingQueueTest`, 164 total).
- [x] Per-account place-suggestion draft saved on the device and restored after leaving the screen and after process death; verified on physical phone `35d5637e` (force-stop → relaunch).
- [x] «بانتظار الإرسال» section in «حسابي» listing unsent status, review, suggestion and report rows for the signed-in account.
- [x] APK size: ABI splits (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`; no universal APK) and `useLegacyPackaging = false`: release arm64 ≈14 MB (was 44.6 MB universal), debug arm64 ≈26 MB (was 56 MB).
- [x] Map data on phone: camera bounded to the Gaza Strip and MapLibre ambient cache capped at 16 MB (measured app data on phone ≈5.1 MB, MapLibre cache 4.8 MB).
- [x] Room v6 migration verified on physical phone over an existing v5 install: places/contributions/reviews kept.
- [ ] Verify the new pending list and a live flush of the two new queues on a device with network (repository logic is unit-tested; the phone was offline during the 2026-12-23 pass).

## QA checklist before sharing a build

- [ ] Fresh install → demo login → home loads.
- [ ] Arabic search with/without hamza works.
- [ ] Filters combine; clear resets.
- [ ] Detail status confirm and update survive navigation.
- [ ] Review appears immediately and rating count increments.
- [ ] Favorite toggles from list and detail; favorites tab agrees.
- [ ] Suggest place validates empty name/area.
- [ ] Open map: tiles load, attribution chip is visible, marker tap shows the place card and opens detail, airplane mode falls back to the schematic with a retry (emulator API 36 checked 2026-12-20).
- [ ] Logout returns to Auth; demo switch works both ways.
- [ ] Dark theme legible; RTL never mirrors the map.
- [ ] Airplane mode: demo works, real mode shows a clear Arabic error, no crash.
- [ ] Back button never exits from a detail screen unexpectedly.
