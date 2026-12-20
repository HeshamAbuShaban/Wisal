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
- [x] Screens: Auth, Home, Map (schematic), Detail, Favorites, Profile, Contribute, About.
- [x] Components: cards, pills, tiles, banners, skeletons, empty states, filter sheet.
- [x] Unit tests (models, time, mappers, demo repository).
- [x] `assembleDebug` + `testDebugUnitTest` green.

## Now — evidence and honesty (next 3 days)

- [x] Run the APK on an emulator (API 36); demo flow exercised end-to-end, no crashes; dark theme fixed for contrast.
- [x] Capture screenshots at a consistent size (12 in `docs/screenshots/`, light + dark).
- [x] Recheck `/health` and `/places`; recorded: 2026-12-14 degraded / HTTP 500 (recheck each session).
- [x] Git initialized; starter committed.
- [ ] Record a 60–90 second screen capture of the demo flow for the portfolio.
- [ ] Send the written approval request to the supervisor (see `FIELD_TRAINING_CONTEXT.md`) — **highest priority; blocks the portfolio cover**.
- [x] Build the portfolio skeleton in `docs/portfolio/` from the official structure (`portfolio.html`, 21 A4 pages, print-ready; evidence in `evidence.md`). Remaining: fill placeholders (entity, links, weekly log), render PDF.

## Week 1 — reliability

- [x] Add Room: `places`, `favorites`, `contributions` behind a `PlaceCache` interface (v1 schema, mapper tests).
- [x] Persist demo favorites/contributions/status across process death (Room cache; seed guarded by "cache has places").
- [x] Read cached places in remote mode behind a visible "بيانات محفوظة" banner (deliberately not done silently).
- [x] Handle expired refresh token: clear session and return to Auth with an Arabic message.
- [x] Add pagination: load more on scroll using `nextCursor`.
- [x] Add pull-to-refresh on Home/Favorites.
- [x] Split review sub-scores (internet speed, quietness, electricity reliability) in the UI.
- [x] Instrumented smoke test: launch → demo login → open first place → favorite (run on device API 33 on 2026-12-20; passed).
- [ ] Real-mode verification on a healthy backend and fresh screenshots of the new screens (blocked: database disconnected, no emulator).
- [ ] Baseline profile or Macrobenchmark only if time allows; not required for the course.

## Week 2 — product depth

- [ ] Real map (open source only, no Google key): default candidate MapLibre Native Android (BSD-2; OSM vector tiles via keyless provider such as OpenFreeMap; attribution required; larger APK due to native libs); fallback osmdroid (Apache-2.0, small, raster OSM tiles, respect tile usage policy). Keep the schematic canvas only as an offline/failure fallback; coordinate with the team; never commit a key.
- [ ] Location permission + "near me" sort, with a clear privacy note and graceful denial (map phase, separate approval).
- [ ] Team scope decision: account registration (`POST auth/register`), place photo upload (`photos` / `uploads`), and alerts (only with a notification policy). Confirm before building.
- [ ] Design overhaul with `unslop` (direction in `docs/DESIGN.md`, pending Hisham's approval): neutral surfaces, one accent, calm typography, live-status/freshness as the signature moment.
- [ ] Image upload for place suggestions (multipart + compression + retry).
- [ ] Nearby status alerts only if the team agrees on notification policy; otherwise leave out.
- [x] Offline queue for status reports with explicit "will send later" state.
- [ ] Offline queue for reviews (not implemented; reports only).
- [ ] Moderation status polling for the user's own contributions.
- [ ] Accessibility pass: TalkBack labels, 200% font scale, contrast.
- [ ] Arabic copy review with a native speaker (Salwa/Marah).

## Before release (not required for field training)

- [ ] Move tokens to EncryptedSharedPreferences/Keystore.
- [ ] Release signing, minify, shrink resources, baseline profile.
- [ ] Crash reporting with consent and no PII.
- [ ] Privacy policy and data-retention note.
- [ ] CI: build + unit tests + lint on every push.
- [ ] Versioning and changelog.

## Explicitly not planned

- Booking, payments, subscriptions, loyalty.
- Chat between users.
- Continuous background location tracking.
- Reimplementing the admin dashboard in the app.
- Automatic guarantees of internet speed or electricity.

## QA checklist before sharing a build

- [ ] Fresh install → demo login → home loads.
- [ ] Arabic search with/without hamza works.
- [ ] Filters combine; clear resets.
- [ ] Detail status confirm and update survive navigation.
- [ ] Review appears immediately and rating count increments.
- [ ] Favorite toggles from list and detail; favorites tab agrees.
- [ ] Suggest place validates empty name/area.
- [ ] Logout returns to Auth; demo switch works both ways.
- [ ] Dark theme legible; RTL never mirrors the map.
- [ ] Airplane mode: demo works, real mode shows a clear Arabic error, no crash.
- [ ] Back button never exits from a detail screen unexpectedly.
