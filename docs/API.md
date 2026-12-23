# API Notes

Base URL: `https://wisal.midad.xyz/api/v1/`  
Contract snapshot: `docs/source/openapi.json` (2026-12-14). The snapshot is the source of truth until Mohammed publishes a newer one.

## Status on 2026-12-22 (live recheck)

| Check | Result |
|---|---|
| `GET /api/v1/health` | `200`, `status: ok`, `database: connected` |
| `GET /api/v1/meta/constants` | `200` — 18 `gazaAreas` (now loaded by the client for area filters) |
| `GET /api/v1/places?limit=2` | `200`, `pagination.hasMore = true`, working `nextCursor` (second page fetched) |
| `GET /api/v1/places/{id}/status-reports` | `200`, items include `reporter`, `reportedAt`, `isConfirmation`, `isExpired` |
| `GET /api/v1/places/{id}/reviews` | `200`, items include `author` (reviewer name) and `ratingSummary` sub-averages |
| Registration + login + session restore | verified 2026-12-22 on emulator API 36: new account registered, session kept after force-stop, `wisal_session.xml` values stored as `v1:` ciphertext |
| Favorites with `isUnavailable` | verified 2026-12-22: list loaded; UI shows a «لم يعد متاحاً» badge and banner |
| Review add / edit / delete | verified 2026-12-22: POST, PATCH `reviews/{id}` (5→4 stars), DELETE (count restored); author name shown from `author` |
| Offline review queue | verified 2026-12-22: airplane mode → review queued (badge «تقييم بانتظار الإرسال (1)») → network back → auto-sent → deleted |
| Area filters | verified 2026-12-22: 18 areas from `meta/constants` shown in the filter sheet |
| Report a place (`POST reports`) | wired; exercised in demo mode only, not submitted on production |

### Earlier check on 2026-12-21 (live)

| Check | Result |
|---|---|
| `GET /api/v1/health` | `200`, `status: ok`, `database: connected` (server timestamp `2026-12-21T12:59:16Z`) |
| `GET /api/v1/places?limit=1` | `200`, real place returned |
| `GET /api/v1/meta/constants` | `200` — categories, services, liveStatusValues, 18 `gazaAreas` |
| `GET /openapi.json` (live) | identical to `docs/source/openapi.json` — 48 operations, 1.0.0 |
| Registration, login, profile, places, favorites, status report, review, favorite toggle | verified end-to-end on emulator API 36 on 2026-12-21 with a real account; logcat clean |
| Confirm status | verified 2026-12-21 on the same emulator (after the earlier cooldown message cleared): «آخر تحديث الآن», «تأكيدان», «بيانات حديثة» |
| Logout → login again | verified 2026-12-21 on the emulator: logout returned to Auth with «تم تسجيل الخروج.», then the test user signed in again |
| Contributions | verified 2026-12-21: `users/me/contributions` returned 8 places and 0 status reports for the test user; all 8 were listed in «حسابي» |
| Suggest place | verified 2026-12-21: a clearly named test suggestion («مكتبة اختبار وِصال») was accepted, the success snackbar showed, and it appeared in that account's contributions with moderation pending |
| Offline queue flush | verified 2026-12-21 on the emulator: airplane mode → report queued («بانتظار الإرسال (1)») → airplane mode off → queue flushed automatically (server `reportedAt` updated, pending rows 0) |

Earlier check on 2026-12-20: `/health` was `503 degraded` (`database: disconnected`) and `/places` was `500`.
The app's real login screen now shows «متصل» (2026-12-21, emulator API 36).

**Consequence:** the database is healthy and the real-mode flows listed above are verified. The test
suggestion «مكتبة اختبار وِصال» is pending moderation on the live backend and can be rejected by an
admin. Pagination (`nextCursor`) was not exercised on live data (7 approved places, below page size).

## Offline handling for writes (2026-12-23)

- `POST places` (suggest a place) and `POST reports` (report a place) now queue on a network
  failure for a signed-in account, exactly like `POST status-reports` and `POST reviews`. Rows are
  stored per `ownerUserId` in Room v6 (`pending_place_suggestions`, `pending_reports`) and sent
  oldest first when the connection returns; 400/403/404/409/422 drop the row, 429/5xx or a network
  failure keep it and stop the pass, and an expired session stops and returns to Auth.
- A suggestion is validated locally (name and area required) before any network call, so an
  invalid draft is never queued. The suggestion form itself is saved as a device draft per account.
- The same API contract is used when a queued suggestion or report is flushed: the stored draft is
  converted with `PlaceDraft.toRequest()` and the report with `reasonType = "inaccurate"`.

## Client coverage (2026-12-22)

The OpenAPI document lists 48 operations. The Android client calls **22** of them:
`health`, `meta/constants`, `auth/login`, `auth/register`, `auth/refresh`, `auth/logout`, `users/me`,
`users/me/favorites`, `users/me/contributions`, `places` (GET list, GET detail, POST suggest),
`places/{id}/status-reports` (POST + confirm + GET history), `places/{id}/reviews` (GET + POST),
`reviews/{id}` (PATCH + DELETE), `places/{id}/favorite` (PUT + DELETE), `reports` (POST).

The other 26 are out of scope or not wired yet:
- **Admin, out of scope for Android (10):** all `admin/*` operations (web dashboard).
- **Not wired yet, non-admin (16):**
  - account: `users/me` (PATCH), `users/me/avatar` (3)
  - photos/uploads: `places/{id}/photos` (POST + DELETE), `uploads/auth`, `uploads/image` (4)
  - alerts: `devices` (3), `notification-subscriptions` (4), `notifications` (3) (10)

## Envelope

Every JSON response:

```json
{
  "success": true,
  "data": { },
  "meta": { "timestamp": "2026-12-14T10:00:00Z" },
  "error": null
}
```

Errors use `{ "success": false, "error": { "code": "...", "message": "..." } }`. The client falls back to Arabic messages when `error` is missing or malformed.

## Auth

- Login: `POST auth/login` with `identifier` (email or phone), `password`, `deviceInfo`.
- Register: `POST auth/register` with `displayName`, `email`, `phone`, `password`, `deviceInfo`; no OTP. Returns the same `data.user` + `data.tokens` envelope as login. The client validates locally first with `RegisterRules`.
- Returns `data.user` and `data.tokens { accessToken, refreshToken, ... }`.
- Authenticated calls use `Authorization: Bearer <accessToken>`.
- Refresh: `POST auth/refresh` with `{ refreshToken }`; the client retries the original request once on 401.
- Logout: `POST auth/logout` with `{ refreshToken, allDevices: false }`.
- `GET users/me` returns `{ user, stats }`.

Tokens and the cached user are stored in private preferences encrypted with AES-256-GCM via Android Keystore (`SecretCipher`, prefix `v1:`); legacy plaintext values are still read and re-encrypted on the next save. Test accounts are supplied out-of-band and must never be committed or printed.

## Verified review and status shapes (2026-12-22)

- `GET places/{id}/reviews` items include `author` (reviewer display name; `user` may be `null`). The client reads `author` first and falls back to `user`.
- `GET places/{id}/status-reports` items include `reporter`, `reportedAt`, `isConfirmation`, `isExpired`. The client renders them in the Detail «سجل تحديثات الحالة» card.
- `PATCH reviews/{id}` edits the owner's review; `DELETE reviews/{id}` removes it. A duplicate review on `POST reviews` returns HTTP 409; the offline queue drops it and continues.
- `POST reports` body: `{ targetType: "place", targetId, reasonType, details? }` (reason from the report sheet).

## Endpoints in the client API layer

| Method | Path | Auth | Client use |
|---|---|---|---|
| GET | `health` | no | login-screen status pill |
| GET | `meta/constants` | no | area options in the filter/contribute pickers (`refreshAreas`; falls back to local areas) |
| POST | `auth/login` | no | login |
| POST | `auth/register` | no | create account (real mode only) |
| POST | `auth/refresh` | no | automatic token refresh |
| POST | `auth/logout` | no | logout |
| GET | `users/me` | yes | profile + stats |
| GET | `places` | no | list, search, filters, pagination cursor |
| GET | `places/{id}` | no | detail |
| GET | `places/{id}/reviews` | no | review list (author name from `author`) |
| POST | `places/{id}/reviews` | yes | submit review (also queued offline) |
| PATCH | `reviews/{id}` | yes | edit own review |
| DELETE | `reviews/{id}` | yes | delete own review |
| POST | `places/{id}/status-reports` | yes | submit live status |
| POST | `places/{id}/status-reports/confirm` | yes | confirm current status |
| GET | `places/{id}/status-reports` | no | status history (reporter, time, confirm/expired) |
| POST | `reports` | yes | report inaccurate place info |
| PUT | `places/{id}/favorite` | yes | add favorite |
| DELETE | `places/{id}/favorite` | yes | remove favorite |
| GET | `users/me/favorites` | yes | favorites list |
| GET | `users/me/contributions` | yes | places + status reports |
| POST | `places` | yes | suggest a place |

### Favorites response (verified 2026-12-21)

`GET users/me/favorites` wraps each saved place in a favorite item:

```json
{ "favoriteId": "…", "savedAt": "…", "isUnavailable": false, "place": { "id": "…", "name": "…" } }
```

`place` is the normal place payload. The client parses `data.items[].place` (`FavoritesPageDto`) and now surfaces `isUnavailable`: the card shows a «لم يعد متاحاً» badge and the Favorites screen shows a banner listing unavailable places.

### List query parameters

`q`, `category`, `area`, `service`, `status=available`, `limit`, `cursor`.

The client sends `limit=20` (favorites `50`). Local filtering is applied again after the response.

### Pagination flow (as implemented)

1. The first page is requested without `cursor`, with the current filters (`q`, `category`, `area`,
   `service`, `status=available`). Fresh loads — first open, any filter or search change, and
   pull-to-refresh — always start again from `cursor = null` and replace the list.
2. If the response has `pagination.hasMore = true` and a non-blank `pagination.nextCursor`, the
   Home list keeps that cursor and shows «تحميل المزيد» (also triggered near the end of the list).
3. Loading more sends the same filters plus `cursor=<nextCursor>` and appends the new items below
   the current list, skipping ids already shown. The new response's `pagination` replaces the cursor.
4. The list is complete when `hasMore` is not `true` or `nextCursor` is missing/blank; no more
   requests are made.
5. A failed later page never falls back to the cached list (the user already sees the first page);
   the error is shown as a snackbar and the list stays as it was. First-page failures keep the
   «بيانات محفوظة» cache fallback and return a complete page with no cursor.
6. Favorites pass only `limit=50` and ignore the cursor, as before.
7. Demo mode has no cursor: the whole local list is returned as one complete page and no load-more
   control is shown.

## Place payload (as mapped)

```json
{
  "id": "…",
  "name": "…",
  "category": "coworking",
  "location": { "type": "Point", "coordinates": [34.448, 31.515] },
  "address": { "area": "الرمال", "landmark": "…", "details": "…" },
  "services": { "internet": true, "electricity": true, "charging": false, "workspace": true },
  "liveStatus": {
    "electricity": "available",
    "internet": "available",
    "availableSeats": 14,
    "reportedAt": "2026-12-14T09:48:00Z",
    "isStale": false,
    "confirmations": 3,
    "hasConflict": false
  },
  "rating": { "average": 4.6, "count": 12 },
  "primaryPhoto": null,
  "disclaimer": "…"
}
```

**Coordinates are GeoJSON order:** longitude, then latitude.

## Payloads sent by the client

```json
// status report
{ "electricity": "available", "internet": "unavailable", "availableSeats": 6, "note": "…" }

// review (each score is its own 1..5 input; values shown are an example)
{ "rating": 4, "internetSpeed": 2, "quietness": 5, "electricityReliability": 1, "comment": "…" }

// suggest place
{
  "name": "…",
  "description": "…",
  "category": "library",
  "location": { "type": "Point", "coordinates": [34.45, 31.50] },
  "address": { "area": "الرمال", "landmark": "…", "details": "…" },
  "services": { "internet": true, "electricity": true, "charging": false, "workspace": true }
}
```

Review sub-scores are sent from separate inputs in the review sheet: overall rating, internet speed, quietness and electricity reliability. Each must be inside 1..5 or the client rejects the review before any request (`ReviewRules`).

## Defensive rules

The snapshot lacks schemas for several payloads, so the client assumes:

- every field is nullable;
- unknown category → `OTHER`;
- unknown status string → `UNKNOWN`;
- missing live status → stale/unknown (never "available");
- missing address → `"غزة"`;
- invalid timestamp → `null`;
- missing disclaimer → the standard community disclaimer;
- review items may arrive with `"user": null` (seen on 2026-12-21); the author falls back to «مستخدم وِصال»;
- write endpoints may answer `200` with `data: null`; the client accepts that as success for writes
  (favorite add/remove, status report, confirm, review, suggest place, logout) while reads still
  treat a null payload as an error;
- `GET /health` may answer `503` with a valid degraded payload (`{status:"degraded", database:"disconnected"}`);
  the client keeps that payload and shows «وضع محدود», while a network failure shows «تعذّر الاتصال».

Do not "tighten" DTOs to non-null without checking the live API.

## Manual checks

```bash
curl -s https://wisal.midad.xyz/api/v1/health | jq
curl -s 'https://wisal.midad.xyz/api/v1/places?limit=3' | jq '.success, .error'
```

Do not paste tokens into shell history or screenshots.
