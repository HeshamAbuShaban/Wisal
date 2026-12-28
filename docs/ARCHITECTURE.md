# Architecture

## Shape

```
MainActivity
  └─ WisalTheme + RTL
      └─ WisalApp (Scaffold, bottom bar, back handling)
          └─ WisalViewModel  ── StateFlow<WisalUiState>
              └─ WisalRepository
                  ├─ DemoWisalRepository   (local, default)   ┐
                  └─ RemoteWisalRepository (ApiClient + Session)├─→ PlaceCache
                                                                 │     ├─ RoomPlaceCache → WisalDatabase
                                                                 │     └─ InMemoryPlaceCache (tests)
```

Single-activity, single-ViewModel, one immutable UI state. No Navigation Compose, no DI framework. Room is used only as a cache behind `PlaceCache` — never as a source of truth the UI reads directly.

## Why these choices

| Decision | Reason |
|---|---|
| Manual navigation (`Screen` sealed interface + back stack list) | 8 screens, no deep links yet; avoids a dependency and keeps state in one place |
| OkHttp + Gson instead of Retrofit | Small surface, defensive parsing, fewer plugins; API envelope is uniform |
| One ViewModel | Screens share places/favorites/profile; avoids cross-ViewModel sync for a starter |
| `AppContainer` | Explicit manual DI; easy to read, no Hilt setup cost |
| Demo/remote repositories behind one interface | UI cannot tell (or accidentally depend on) the transport |
| Room behind a `PlaceCache` interface, not behind the UI | The cache is a persistence detail; swapping it for a no-op in tests needs no Android runtime |
| Enums stored by API value in the cache | Adding an enum entry or editing Arabic labels cannot corrupt existing rows |
| MapLibre Native Android 13.8.0, OpenGL ES artifact (BSD-2-Clause) | Open-source vector map with no Google Play Services and no API key; the OpenGL ES backend runs on API 23+ devices while the default artifact requires Vulkan. Keyless OpenFreeMap styles/tiles; visible attribution is mandatory |
| `SchematicGazaMap` fallback | If the style/tiles fail or time out (12 s), the screen shows the offline schematic canvas, an Arabic banner and retry instead of a blank map |
| Forced RTL | Product is Arabic-first; avoids mixed-direction layout bugs |

## Map

- `MapScreen` renders the places already loaded in `WisalUiState` (those with coordinates) on a MapLibre `MapView`; demo and server modes share the same data path.
- `WisalMapData` (pure, JVM-tested) owns the OpenFreeMap style URLs (`positron` light / `dark`), attribution text and URL, layer/source/property ids, camera bounds and the GeoJSON `FeatureCollection` builder (id, name, category, tint hex).
- One GeoJSON source (`wisal-places`) feeds a category-tinted base `CircleLayer`, a selected layer and a halo layer. The selected/halo filters match the selected place id and are updated in place without reloading the style. A marker tap queries rendered base/selected features, pans to the place and sets the selected card.
- `MapView` lifecycle follows the screen lifecycle (`ON_START/ON_RESUME/ON_PAUSE/ON_STOP` and `onDestroy`); style switching follows the system dark theme. A 12 s style-load timeout and MapLibre's load-failure listener fall back to `SchematicGazaMap` with `InfoBanner` and «إعادة المحاولة» (a retry key recreates the map).
- Attribution: a chip on the map always shows «OpenFreeMap © OpenMapTiles / Data from OpenStreetMap» and opens the OSM copyright page. The MapLibre logo watermark is hidden (`WisalMapData.SHOW_MAPLIBRE_LOGO = false`); the map view and the picker map expose an Arabic `contentDescription` for TalkBack. `docs/licenses/` holds the MapLibre BSD-2-Clause notice and the map attribution/license note.
- The MapLibre library manifest declares coarse/fine location permissions; the app has no location feature, so `AndroidManifest.xml` removes both with `tools:node="remove"`. The merged manifest has no location permissions (INTERNET, ACCESS_NETWORK_STATE, MapLibre's ACCESS_WIFI_STATE, and the AndroidX receiver permission).
- Tiles need network at runtime (no custom offline tile download yet); demo coordinates are approximate; there is no geocoding or user-location feature.
- The camera target is bounded to the Gaza Strip (`GAZA_BOUNDS_*` in `WisalMapData`), and `MapScreen` calls `OfflineManager.setMaximumAmbientCacheSize(16 MB)` once after `MapLibre.getInstance` so the tile cache stays bounded on the device.

## Data flow

1. `AppContainer` owns `SessionStore`, `SettingsStore`, `ApiClient`, the `WisalDatabase` and one `RoomPlaceCache` per origin ("demo" and "real") over the same database file, so the two modes never share rows.
2. `WisalViewModel` picks the repository from `demoMode` on every call.
3. Screens emit intent callbacks; the ViewModel updates `WisalUiState` and loads data.
4. Repositories return `Result<T>`; `ApiClient` throws typed `ApiException` with Arabic messages.
5. Remote favorites/status/reviews are followed by a re-fetch so server aggregates stay authoritative.

## Local cache

`PlaceCache` stores the last known places, favorites, contributions, reviews and the four offline
queues (status reports, reviews, place suggestions and place reports) in Room (`wisal-cache.db`, v6). Version 2 adds only the `pending_status_reports` table through
`WisalDatabase.MIGRATION_1_2`; version 3 adds `ownerUserId` to that table through
`WisalDatabase.MIGRATION_2_3` with `ALTER TABLE ... ADD COLUMN ownerUserId TEXT NOT NULL DEFAULT ''`
and deletes the rows that predate ownership (the queue was never released with real data, and an
unattributed row must not be sent as whoever signs in next). Version 4 scopes `places` and
`contributions` to their origin (`demo` / `real`, composite primary key `(id, origin)`) through
`WisalDatabase.MIGRATION_3_4`; that migration drops and recreates the two tables once because rows
written before the mode existed cannot be attributed to the right side (the cache refills from the
server or the demo seed; the pending-report queue and its owner are kept). Version 5 adds the
`isUnavailable` column to `places`, a `reviews` table and a `pending_reviews` table through
`WisalDatabase.MIGRATION_4_5` (verified on device 2026-12-22: v4 install upgraded over it, data kept,
`pending_reviews = 0` after flush). Version 6 adds the `pending_place_suggestions` and
`pending_reports` tables through `WisalDatabase.MIGRATION_5_6` (observed on physical phone
`35d5637e` on 2026-12-23: v5 install upgraded over it, places/contributions/reviews kept).
Destructive fallback is not enabled. `AppContainer` registers all five migrations.

- **In-progress suggestion draft.** `PlaceDraftStore` keeps one JSON draft per account in a small
  private SharedPreferences file (`wisal_drafts`), separate from the Room cache. `WisalViewModel`
  loads it in `openContribute()`, saves it on every `onPlaceDraftChange()`, and clears it only after
  the suggestion is sent or queued. Leaving the screen or killing the process therefore loses
  nothing; a draft written by account A is never shown to account B.

- **Demo and real caches are separate.** Each repository gets its own `RoomPlaceCache` bound to
  `ORIGIN_DEMO` or `ORIGIN_REAL`. Switching modes can no longer show demo places/favorites as real
  data and the real offline fallback never serves demo rows (verified on device 2026-12-21: the
  database held `demo|8` places + `demo|3` contributions next to `real|7` places, and real Home
  showed the 7 real places).

- **Demo mode is now cache-backed.** Demo data is seeded into the cache once per install, and writes
  (favorites, status reports, reviews, suggestions) go through the cache, so they survive process death.
  The seed guard is "cache has places", not "cache has favorites" — a user who removed every favorite
  must not get the demo favorites back on next launch.
- **Remote mode writes through and reads back only after a failed read.** Successful place and favorite
  loads are saved; a favorite toggle updates the cached row so the next load reflects it.
- **Cached places and detail are labelled.** When a remote read fails (any failure except
  `SessionExpiredException`) and the cache has data, `loadPlaces`/`getPlace` return the saved copy and
  set `lastPlacesFromCache` / `lastPlaceFromCache`. The pure `CacheFallback.decide` holds the rule.
  With no saved copy the error surfaces as before. An expired session never falls back.
- **«بيانات محفوظة» banner.** The ViewModel copies the flags into `placesFromCache` /
  `placeDetailFromCache`; `CachedDataBanner` (pure) decides visibility: real mode only, hidden after
  dismissal, reset by the next fresh network answer. Home and Detail show a dismissible `InfoBanner`
  with «إعادة المحاولة». Demo mode never shows it.
- Room rows are flat snapshots, not normalised tables: the cache only rebuilds domain models and is
  never joined on. `CacheMappers.kt` maps enums by their API value and falls back to the same defaults
  as the DTO mappers, so a corrupted or older row cannot crash the app.

## Pagination and pull-to-refresh

- `WisalRepository.loadPlaces(filters, cursor)` returns `Result<PlacePage>` where `PlacePage` holds
  the page items plus `hasMore` / `nextCursor` from the API `pagination` object. Demo mode returns the
  full local list as one complete page.
- `PlacePaging` (pure, JVM-tested) owns the rules: how a fresh page or an appended page is built
  (ids already shown are skipped), when a page counts as complete, and when «تحميل المزيد» may be
  offered (real mode, `hasMore`, non-blank cursor, no request in flight).
- Any filter or search change and any pull-to-refresh resets to a clean first page (`cursor = null`)
  and replaces the list; it never appends. Home pull-to-refresh calls `refresh()` and Favorites calls
  `refreshFavorites()`; both use the same `refreshing` flag for the Material 3 `PullToRefreshBox`.
- Race handling: the ViewModel keeps one list job and a `placesGeneration` counter. Starting a
  fresh load or changing the query cancels the job and increments the generation; a late load-more
  answer is dropped when its generation no longer matches. Load-more is refused while loading or
  while another page is in flight, so two different lists can never mix.
- A failed later page is not replaced by the cached list (`CacheFallback.decide(..., firstPage = false)`
  returns FAIL); the snackbar shows the error and the current list stays. First-page failures keep
  the cached fallback and banner.

## Offline status-report queue

- `submitStatus` returns `Result<StatusSubmitResult>`: `Sent(place)` when the server accepted the
  report, `Queued` when it was stored locally after a network failure. The pure
  `StatusQueuePolicy.shouldQueue(error)` allows only `ApiException` with code `NETWORK_ERROR`; an
  expired session or any 4xx/5xx answer from the server fails as before and is never queued.
- **The queue belongs to an account.** A report is queued only when
  `SessionStore.currentUser()?.id` is non-blank; without a signed-in user the original network
  failure is returned and nothing is stored. On queueing, the report (ownerUserId, placeId,
  electricity, internet, seats, note, createdAt) is inserted into `pending_status_reports` through
  `PlaceCache`. Demo mode never queues: a local report is applied immediately inside the demo world
  and returns `Sent`.
- **Every read is scoped to the owner.** `PendingStatusReportDao.all(ownerUserId)` and
  `counts(ownerUserId)` filter by owner, and `PlaceCache` refuses a blank owner. `pendingStatusCounts()`
  and `flushPendingStatusReports()` use the account that is signed in now, so a report queued by A is
  never counted or sent while B is signed in on the same device.
- **Flush policy (`StatusQueuePolicy.flushAction`, pure):**
  - network failure (`NETWORK_ERROR`): keep every report and stop the pass;
  - `SessionExpiredException`: keep every report, stop the pass, and propagate the error so the
    ViewModel returns to Auth;
  - HTTP 400, 403, 404 or 422: the server will never accept that report, so delete it, count it as
    `dropped`, and continue with the next one;
  - HTTP 429 or 5xx: temporary server trouble, so keep the report and stop the pass;
  - any other unexpected answer: keep the report and stop the pass, so nothing is deleted on a guess.
  Each report is sent once per pass, oldest first; there is no internal loop or automatic retry, so a
  rejected report cannot block the queue forever.
- Before each report the flush re-checks `SessionStore.currentUser()?.id`; if the account changed or
  signed out, the pass stops. Reports with a blank owner are never sent. A `Mutex` plus the
  ViewModel's single `flushJob` stop a second flush from sending the same report while one is
  running; a repeated flush finds an empty queue and sends nothing.
- Flush runs once after bootstrap when a real session exists, after a real login, and on manual
  `retry()`. It never runs in demo mode or without a session.
- UI: a queued report leaves the place status unchanged until the server accepts it. The ViewModel
  shows «تم حفظ تقريرك وسيُرسل عند عودة الاتصال.» once through `lastMessage`; when a flush drops a
  permanently rejected report (`StatusFlushSummary.dropped > 0`) it shows
  «تعذّر إرسال أحد التقارير المحفوظة.» once. `WisalUiState` keeps `pendingStatusByPlace` (count per
  place id for the signed-in account). Detail shows a small «بانتظار الإرسال (n)» badge in the
  live-status card when that place has queued reports. `PendingStatusNotice` holds the copy.

## Offline review queue

- `submitReview` returns `Result<ReviewSubmitResult>`: `Sent(review)` or `Queued` (plus edit/delete
  paths that are refused offline). A new review written without network is stored in
  `pending_reviews` (Room v5, scoped to `ownerUserId` like status reports) and shown in Detail with a
  «تقييم بانتظار الإرسال» badge and a count notice.
- `flushPendingReviews()` runs on bootstrap, after login, when connectivity returns, on manual
  retry and on pull-to-refresh, oldest first, behind a `Mutex` + single ViewModel job. A duplicate
  review (HTTP 409) is dropped and the pass continues; 400/403/404/422 drop the row; 429/5xx or a
  network error keep it and stop; an expired session stops and returns to Auth. After a successful
  flush the ViewModel reloads Detail, contributions and profile.
- Demo mode never queues: the review is applied locally at once. The policy is shared with
  `StatusQueuePolicy` (`RemoteReviewQueueTest`, `DemoReviewTest`).

## Offline suggestion and report queues

- `suggestPlace` returns `Result<SuggestionResult>` (`Sent` / `Queued`) and `reportPlace` returns
  `Result<ReportSubmitResult>` (`Sent` / `Queued`). A network failure (`NETWORK_ERROR`) while an
  account is signed in stores the row in `pending_place_suggestions` or `pending_reports`; without a
  signed-in account, or on any server answer, the original failure is returned and nothing is
  queued. Demo mode never queues.
- `flushPendingSuggestions()` and `flushPendingReports()` reuse `StatusQueuePolicy.flushAction` and
  the same owner scoping, oldest-first order, per-queue `Mutex` and stop/drop rules as the status
  queue. `flushPending()` in the ViewModel sends all four queues on bootstrap, after login, on
  manual retry/pull-to-refresh and when connectivity returns; any queued item permanently rejected
  (400/403/404/409/422) is dropped, counted, and reported once through the snackbar.
- `pendingQueueItems()` builds the owner-scoped «بانتظار الإرسال» list shown in «حسابي» (kind, title,
  subtitle, time) from the four queue tables. It is refreshed after queueing, after each flush and
  when the Profile tab opens. `PendingQueueNotice` holds the copy.

## Place info: reviews, history, favorites, reports

- Review author comes from `author` (fallback `user`); `Review.authorId` is kept separate from the
  display name so the owner sees تعديل/حذف on their own review (`PATCH`/`DELETE reviews/{id}`).
- `GET places/{id}/status-reports` feeds the Detail «سجل تحديثات الحالة» card (`StatusHistoryEntry`:
  reporter, time, change summary, confirmation/expired badges).
- Favorites: `Place.isUnavailable` is cached and shown as a «لم يعد متاحاً» badge on cards plus a
  banner on the Favorites screen.
- `POST reports` (`targetType=place`, `targetId`, `reasonType`, optional `details`) backs the report
  sheet in Detail; the live call was not exercised on production to avoid writing a report there.
- Areas come from `meta/constants` through `refreshAreas()` with the bundled list as fallback.

## State model

`WisalUiState` holds:

- boot/session/mode (`bootstrapped`, `demoMode`, `session`)
- navigation (`screen`, `backStack`)
- data (`places`, `favorites`, `selectedPlace`, `reviews`, `contributions`, `stats`, `health`)
- loading flags per area (`loading`, `detailLoading`, `favoritesLoading`, `profileLoading`, `submitting`) plus `loadingMore` and `refreshing`
- pagination (`placesNextCursor`, `placesHasMore`)
- cache-banner flags (`placesFromCache`, `placeDetailFromCache`, `cachedBannerDismissed`)
- queued status reports and reviews (`pendingStatusByPlace`, `pendingReviewByPlace`, counts per place id for the signed-in account)
- all unsent items (`pendingItems`, for the «بانتظار الإرسال» list) and the current suggestion form (`placeDraft`)
- filters (`PlaceFilters`) and transient `error` / `lastMessage`

`lastMessage` drives a snackbar and is consumed. `error` stays inline so a failed action does not disappear.

## Network layer

- `ApiClient` builds URLs, attaches Bearer tokens, retries once after `/auth/refresh` on 401.
- If the refresh cannot repair the session (401/any non-2xx, network error, unparseable body,
  or no refresh token), `ApiClient` throws `SessionExpiredException` (an `ApiException` with
  code `SESSION_EXPIRED`) instead of a generic error. A second 401 after a successful refresh
  is treated the same way.
- `WisalViewModel` handles `SessionExpiredException` in one place (`expireIfNeeded`): it clears
  `SessionStore` (tokens + user), resets to `Screen.Auth`, and shows
  «انتهت صلاحية الجلسة. سجّل الدخول من جديد.» once via `lastMessage`. The transition itself is
  the pure `SessionExpiry.apply` so it is unit-testable without Android. A logged-out or demo
  state is a no-op, so repeated failures cannot loop or re-show the message.
- `RemoteWisalRepository.favorites()` does not fall back to the cache on `SessionExpiredException`;
  an expired session must reach the ViewModel instead of showing stale data.
- `ApiClient` depends on the `TokenStore` interface (implemented by `SessionStore`) so refresh
  tests run with an in-memory fake and a fake OkHttp interceptor. `RemoteWisalRepository` depends on
  `SessionHandle` (also implemented by `SessionStore`) for the same reason.
- Envelope parsing is generic: `ApiEnvelope<T>`.
- `parseError` extracts `error.code` / `error.message`, else falls back to Arabic status messages.
- Timeouts: 15 s connect, 25 s read/write.
- Session tokens and the cached user are stored in private `SharedPreferences` encrypted with
  AES-256-GCM via Android Keystore (`SecretCipher` / `AndroidKeyStoreCipher`, values prefixed `v1:` +
  Base64). Legacy plaintext values are read as-is and re-encrypted on the next save; if the keystore
  key is lost the ciphertext is discarded instead of crashing (`SecretCipherTest`).

## DTO → domain mapping

`Mappers.kt` is deliberately forgiving:

- Missing id/name/category/address get Arabic defaults.
- GeoJSON coordinates are `[longitude, latitude]`; both may be null.
- Invalid ISO timestamps become `null` rather than throwing.
- Missing `liveStatus` becomes `UNKNOWN` + stale.
- Missing disclaimer uses the standard community-data disclaimer.

This is required because the OpenAPI snapshot has incomplete schemas and examples.

## Sorting and filtering

`applyFilters` runs locally even after a server query, so server quirks cannot violate UI expectations:

- Arabic normalization (hamza, ta marbuta, alef maqsura, diacritics).
- category / area / service intersection.
- `availableNow` requires a non-stale report and the relevant services available.

Sort: distance ascending, then rating descending.

## Reviews

`ReviewDraft` carries the overall rating plus three separate scores (internet speed, quietness,
electricity reliability) and an optional comment. The review sheet in Detail has one star row per
score with Arabic labels (التقييم العام، سرعة الإنترنت، الهدوء، استقرار الكهرباء).
`ReviewRules` (pure, JVM-tested) validates every score against 1..5 and returns the first Arabic
error; both repositories reject an invalid draft, and the remote one does so before any network
call. The remote repository sends the real values to `POST places/{id}/reviews` instead of
repeating the overall rating. Demo mode stores the sub-scores on the local review and uses the
overall rating for the place's rating average.

## Navigation

`Screen` covers tabs (`Home`, `Map`, `Favorites`, `Profile`) plus `Detail`, `Contribute`, `About`, `Auth`. `backStack` is a simple list of previous screens. Android back is handled by `BackHandler` when the stack is non-empty. Tab switches clear the stack.

## Theming

`WisalTheme` maps a custom sand/teal/clay palette to Material 3 light and dark schemes, bundles IBM Plex Sans Arabic, and sets shapes/spacing tokens in `Theme.kt`. `statusColor` centralizes available/unavailable/unknown semantics. All screens use logical start/end.

## Testing

Unit tests cover:

- Arabic search normalization and filters
- staleness rules
- Arabic relative time and plurals
- DTO mapping with missing/invalid fields
- demo repository favorites, status, reviews, suggestions
- map data (`WisalMapDataTest`): feature filtering for places without coordinates, feature properties/tint, OpenFreeMap style switching, attribution text/URL and camera bounds
- cache row ↔ domain round trips, nullable fields, unknown enum fallbacks
- demo favorites/contributions surviving a new repository instance over the same cache (restart)
- token refresh failures (401, network error, unparseable body, missing token) surfacing as
  `SessionExpiredException`, and a successful refresh saving tokens and retrying the request
- the session-expiry state transition: session cleared, Auth screen, message shown once, no-op
  when logged out or in demo mode
- the cache-fallback rule (success, failure with cache, failure without cache, expired session) and
  the remote repository falling back to saved places/detail from a fake offline network
- the «بيانات محفوظة» banner rule: shown in real mode after a cached answer, hidden on fresh data,
  stays hidden after dismissal, never shown in demo mode
- pagination: `PlacePaging` fresh/append/complete rules and when load-more is blocked (demo, no cursor,
  loading, page in flight); remote cursor flow (first page without cursor, next page sends it, end
  of list clears it), failed later page never replaced by cached list; demo list is one complete page
- review sub-scores: `ReviewRules` validates each score independently with Arabic messages; the
  remote request body carries the four distinct scores; an invalid draft makes no network call;
  demo stores the sub-scores on the local review
- offline status queue (`RemoteStatusQueueTest`): network failure stores the report with its
  owner and returns `Queued`; without a signed-in user the network failure is returned and nothing
  is queued; a 4xx validation answer and an expired session fail and are not queued; a successful
  flush posts each queued report oldest first, deletes it, and a repeat flush sends nothing; a flush
  with the network still down keeps every report; an expired session stops the flush and keeps the
  report; a report written by A is not sent when B signs in on the same device and counts are
  filtered per account; a row with a blank owner is never sent; 400/403/404/422 delete that report
  and continue with the next; 429 and 5xx keep the report and stop the pass; a login switch in the
  middle of a pass stops the rest; `StatusQueuePolicy` accepts only `NETWORK_ERROR` and
  `flushAction` separates permanent rejections from temporary failures; demo `submitStatus` never
  queues
- live payload shapes (`RemoteLivePayloadsTest`): review `author`, status-history reporter/flags,
  favorite `isUnavailable`, `pagination` cursor
- offline review queue and edit/delete (`RemoteReviewQueueTest`, `DemoReviewTest`)
- session encryption round trip, legacy plaintext read, wrong/absent key handling (`SecretCipherTest`)
- WCAG AA contrast for 36 light/dark color pairs (`ContrastTest`)

Total: 164 unit tests in 33 classes (2026-12-23).

Instrumented smoke tests live in `app/src/androidTest/.../SmokeFlowTest.kt` (5 tests): demo login →
open the first place → toggle favorite; Arabic search returns a matching place; quick filter +
clear; open the status sheet and close it; contribute rejects an empty name. All 5 passed on the
API 36 emulator on 2026-12-21 and again on 2026-12-22 (clear app data before running, otherwise the
app opens already logged in and the demo-entry step times out); the first single-test version passed
on a physical device Android 13 / API 33 on 2026-12-20. The demo flow and the MapLibre map were also exercised on the
API 36 emulator via Android CLI on 2026-12-20: light and dark map styles, marker tap → place card
→ detail, airplane-mode fallback to the schematic canvas, and retry back to the map.

Room migrations were executed on the API 36 emulator on 2026-12-21: an old APK built from commit
`e8efdd8` (schema v1) seeded the demo cache, the current APK was installed over it, and the DB
ended at `user_version = 4` with the `origin` columns and composite keys present, demo rows under
`origin = demo`, and no crash. The 3 → 4 step was also observed directly on an existing v3 install.
The 4 → 5 migration was observed on 2026-12-22 (new tables/column present, `pending_reviews = 0`
after the queued review flushed).

## Known technical debt

1. Remote mode has been exercised against the healthy live database (2026-12-21/22, emulator API 36)
   for login/logout, registration, places/detail, favorites, status report, confirm, review
   add/edit/delete, status history, contributions, suggest place, review queue and the offline queue
   flushes. Pagination inside the app is still only tested against a fake network: the live list had 7
   approved places, below the page size; `nextCursor` itself was verified through the API with
   `limit=2` on 2026-12-22. `POST reports` was not called on production.
2. Demo place coordinates are approximate; map tiles need network (no offline tile download yet),
   and there is no geocoding, user-location permission or near-me sort.
3. Manual navigation lacks deep links and saved state.
4. Release builds use R8 minify + resource shrink and version 1.0.0/2, but produce an unsigned APK
   until Hisham provides a keystore (`WISAL_RELEASE_STORE_*` env vars are wired).
5. All four offline queues are scoped to their owner and never sent for another account; rows from
   an old account stay on the device until that account signs in again. There is no manual «discard
   queue» action yet.
6. MapLibre ships ~11 MB per ABI. APKs are split per ABI (`arm64-v8a`, `armeabi-v7a`, `x86`,
   `x86_64`; no universal APK), which reduced the release arm64 APK from 44.6 MB universal to about
   14 MB and the debug arm64 APK from 56 MB to about 26 MB. The map camera is bounded to Gaza and
   the MapLibre ambient tile cache is capped at 16 MB, so app data on the phone stays bounded too.
7. Accessibility: content descriptions, touch targets (no clickable under 44 dp on Home, Detail,
   Profile, Contribute and Map) and 200% font scale on Home/Detail/Login were checked on 2026-12-21
   (the Detail favorite pill was fixed at 200%); numeric contrast is covered by `ContrastTest`
   (36 pairs, WCAG AA). A TalkBack spoken walkthrough was not done.
8. The health endpoint's degraded 503 payload is kept (`وضع محدود`) and an unreachable server shows
   «تعذّر الاتصال»; write calls accept a `data: null` success body.
