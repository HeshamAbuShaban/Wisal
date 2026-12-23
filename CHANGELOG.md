# Changelog

## Unreleased — 2026-12-24

- UI round 1 (branch `feat/ui-polish-round-1`, Home sample): borderless cards with a soft shadow in light and a hairline in dark, flat category artwork, quiet status text instead of pills on Home cards, borderless filled search and filter chips, flat hero, shorter copy and a non-greeting header.
- UI round 1 refinement: segmented freshness meter (one segment per place), hero count reads «5 أماكن فيها كهرباء أو إنترنت», faint Wisal arc in the category tile, centered card artwork, calmer 18 sp list header, seats hidden when not reported, and the Home skeleton matches the new card.
- Docs: `docs/showcase/round-1/` holds the Home before/after (light and dark); `docs/DESIGN.md` records the round-1 rules.

## Unreleased — 2026-12-23

- Offline: place suggestions and place reports are queued per account when the network is down and sent when the connection returns (Room v6: `pending_place_suggestions`, `pending_reports`; same drop/keep rules as the status queue).
- Contribute: the suggestion form keeps a per-account device draft and restores it after leaving the screen or restarting the app; it is cleared after send or queue.
- Profile: «بانتظار الإرسال» lists all unsent status reports, reviews, suggestions and reports for the signed-in account.
- Size: APKs are split per CPU architecture (no universal APK) and native libraries are not extracted on install; release arm64 ≈14 MB (was 44.6 MB) and debug arm64 ≈26 MB (was 56 MB).
- Map: camera is bounded to the Gaza Strip and the MapLibre ambient tile cache is capped at 16 MB.
- Dark theme: raised dark background/surface steps and warmed text while keeping WCAG AA contrast (38 pairs in `ContrastTest`).
- Tests: 164 unit tests in 33 files (new `RemotePendingQueueTest`).

## 1.0.0 — 2026-12-22 (field-training release, debug signed)

- Reviews: read the live `author` object, show review owners and let them edit or delete their own review (`PATCH`/`DELETE reviews/{id}`).
- Favorites: surface `isUnavailable` items in the favorites list and keep the flag in the cache.
- Place detail: show the public status history (`GET places/{id}/status-reports`) and a place report action (`POST reports`).
- Meta: filter areas come from `GET meta/constants` in real mode, with the local list as fallback.
- Offline: reviews written without a network are queued per account and sent when the connection returns.
- Account: session tokens and the cached profile are encrypted with an Android Keystore (AES-256-GCM) key.
- Demo: reviews are stored in the Room cache and survive process death; the favorites footer no longer claims data is lost on close.
- Build: release build enables R8 minification and resource shrinking, and accepts signing keys from `local.properties`/environment.
- Tests: unit tests cover the new payloads, review queue, review edits in demo and keystore fallback.

## 0.1.0 — 2026-12-15 (field-training starter)

- First complete Android client: demo and real modes, Arabic-first RTL design, MapLibre map with schematic fallback, Room cache, session expiry, pagination, offline status queue, unit and instrumented smoke tests.
