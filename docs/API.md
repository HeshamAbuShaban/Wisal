# API Notes

Base URL: `https://wisal.midad.xyz/api/v1/`  
Contract snapshot: `docs/source/openapi.json` (2026-12-14). The snapshot is the source of truth until Mohammed publishes a newer one.

## Status on 2026-12-14

| Check | Result |
|---|---|
| `GET /health` | `200`, `status: degraded`, `database: disconnected` |
| `GET /places` | `500` |
| Login / favorites / reports | not testable end-to-end |

**Consequence:** demo mode is the default and is the only flow that can be demonstrated today. Do not claim real-mode verification.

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
- Returns `data.user` and `data.tokens { accessToken, refreshToken, ... }`.
- Authenticated calls use `Authorization: Bearer <accessToken>`.
- Refresh: `POST auth/refresh` with `{ refreshToken }`; the client retries the original request once on 401.
- Logout: `POST auth/logout` with `{ refreshToken, allDevices: false }`.
- `GET users/me` returns `{ user, stats }`.

Tokens are stored in private preferences. Test accounts are supplied out-of-band and must never be committed or printed.

## Endpoints used by the client

| Method | Path | Auth | Client use |
|---|---|---|---|
| GET | `health` | no | login-screen status pill |
| GET | `meta/constants` | no | future: areas/categories from server |
| POST | `auth/login` | no | login |
| POST | `auth/refresh` | no | automatic token refresh |
| POST | `auth/logout` | no | logout |
| GET | `users/me` | yes | profile + stats |
| GET | `places` | no | list, search, filters, pagination cursor |
| GET | `places/{id}` | no | detail |
| GET | `places/{id}/reviews` | no | review list |
| POST | `places/{id}/reviews` | yes | submit review |
| POST | `places/{id}/status-reports` | yes | submit live status |
| POST | `places/{id}/status-reports/confirm` | yes | confirm current status |
| PUT | `places/{id}/favorite` | yes | add favorite |
| DELETE | `places/{id}/favorite` | yes | remove favorite |
| GET | `users/me/favorites` | yes | favorites list |
| GET | `users/me/contributions` | yes | places + status reports |
| POST | `places` | yes | suggest a place |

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
- missing disclaimer → the standard community disclaimer.

Do not "tighten" DTOs to non-null without checking the live API.

## Manual checks

```bash
curl -s https://wisal.midad.xyz/api/v1/health | jq
curl -s 'https://wisal.midad.xyz/api/v1/places?limit=3' | jq '.success, .error'
```

Do not paste tokens into shell history or screenshots.
