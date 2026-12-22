# Changelog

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
