# Changelog

## 1.0.1 — 2026-12-29

- Rebuilt and published the downloadable release from the latest `main` so it includes the 2026-12-28 UI round: location picker, map polish and dark map chip fix, About copy and interactive logo, collapsible «مساهماتي», optional governorate tint, and borderless secondary buttons and fields in both themes. `versionCode = 3`.
- Release `v1.0.1`: https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.1 — 4 debug APKs (one per CPU) + `SHA256SUMS.txt`. `v1.0.0` (2026-12-25) is kept for history.

## Unreleased — 2026-12-28 (UI consistency)

- Secondary buttons are borderless in both themes; filled borderless fields in Auth and Detail sheets.
- Map: the «تفاصيل الخريطة» chip is hidden in dark theme, because OpenFreeMap has no detailed dark style and the chip changed nothing there; the «المحافظات» chip moves up to fill its place.

## Unreleased — 2026-12-28

- **About:** the team members and Hisham's individual Android work now sit in two separate rows instead of one shared row.
- **Interactive logo:** tap the Wisal logo anywhere (home, login, splash, about) to close the open ring around the dot; tap again to open it.
- **Optional map detail:** a small «تفاصيل الخريطة» chip on the map switches the base map to OpenFreeMap `liberty` (more roads, buildings and place labels). The minimal map stays the default, and the choice is remembered while the screen is open.
- **About wording and order:** team row now starts with Mohammed (backend), then Salwa (UI) and Marah (design); the footer reads «صُنع بعناية لغزة.».
- **Profile «مساهماتي»:** shows the newest 3 contributions and adds «عرض الكل (N)» / «عرض أقل» so the profile does not grow without limit (`ContributionPreview` + tests).
- **Optional governorate tint on the map:** the 5 Gaza governorates (OSM boundaries, simplified) get a subtle colour fill and outline, on by default and switchable from a «المحافظات» chip on the map; tapping a governorate highlights it and shows its name on the chip (`GazaRegions` + tests). Turning it off returns the plain map.
- **Secondary buttons without outlines:** the secondary action is now a filled tonal button with no stroke in either theme (new `WisalSecondaryButton`): the map «الاتجاهات» button, the location-picker actions and the seat +/− controls. Review suggestion chips get a border only when selected; unselected chips use the tonal fill.
- **Borderless filled fields everywhere:** login and register fields, the status note, the report details and the review comment switched from outlined fields to filled borderless fields (`wisalFieldColors()`), so no form field carries a line in light or dark.
- **Tests:** 188 tests in 37 files (new `ContributionPreviewTest`, `GazaRegionsTest`).

## Unreleased — 2026-12-27

- **Location picker in «اقترح مكاناً»:** full-screen MapLibre picker with a fixed center pin, a 100 m duplicate-check ring, approved places as quiet dots, «موقعي الحالي» (location permission asked only on tap, platform `LocationManager`), and an offline fallback. Confirm is blocked outside Gaza and on a clear area mismatch with a one-tap area switch. The suggestion form now requires the picked point and forwards its coordinates to `POST places`.
- **Soft map edge:** both the main map and the picker allow a 0.1° pan margin past Gaza, show a short hint, then ease back to the nearest inside point.
- **Map details:** the MapLibre logo watermark is hidden (`WisalMapData.SHOW_MAPLIBRE_LOGO = false`) while the required OpenFreeMap/OSM attribution chip stays; map views now carry an Arabic TalkBack description; selected place survives configuration changes (`rememberSaveable`).
- **Rules and tests:** `LocationRules` (bounds, clamp, distance in m/km, 100 m ring, nearby places, area suggestion) with `LocationRulesTest`; 184 tests in 35 files.
- **CI:** workflow declares top-level `permissions: contents: read` (write only in the release job).

## Unreleased — 2026-12-25 (published to GitHub)

- Public repo created: https://github.com/HeshamAbuShaban/Wisal (default branch `main`); pushed `main`, `legacy` and `feat/ui-polish-round-1` … `round-5`.
- CI fix: `android-actions/setup-android@v4` with `platform-tools` + `platforms;android-36` (v3 failed on the removed `tools` package); `actions/upload-artifact` value `warn` instead of `warning`. Green run on `main` (`f22712d`, run 51702479241): 172 tests, 4 debug APKs built and uploaded; release job skipped because it is not a tag.
- Release fix: the release job has no checkout, so `gh release create` failed with `not a git repository`; set `GH_REPO: ${{ github.repository }}` and `--repo` in the workflow (`39bf13d`).
- Release `v1.0.0` published from tag `v1.0.0` (run 51707064643, success): https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.0 — 4 debug APKs (one per CPU) + `SHA256SUMS.txt`.
- Portfolio refreshed for rounds 1–5 and final links: 26-page PDF, TOC checked against the rendered pages; college bundle updated (APK, PDF, README, SHA256SUMS all OK).

## Unreleased — 2026-12-25 (round 5)

- UI round 5 (branch `feat/ui-polish-round-5`): «مساهماتي» classifies moderation on the client (`contributionStatusOf`: pending/in_review/queued → قيد المراجعة، approved/published/live → منشور، rejected → مرفوض، hidden → مخفي; missing state defaults by type), shows rejection reasons, parses optional reviews from `users/me/contributions`, caches the list for real mode and falls back to it when offline; status badges are soft tinted pills.
- Contribute draft UX: inline field errors instead of a bottom card, «تم استرجاع المسودة» banner, confirm dialog before clearing the draft, «محفوظة تلقائياً» strip, clearer offline copy; `WisalTextField(error = …)`.
- Home primary panel: two-step teal gradient plus a faint Wisal arc watermark (no motion) for depth; contrast unchanged or better.
- Tests: 172 tests in 34 files (new `ContributionStatusTest`, mapper tests).

## Unreleased — 2026-12-25

- UI round 4 (branch `feat/ui-polish-round-4`): dark theme rebuilt as a tonal color system — full surface ramp in `Theme.kt`, cards without strokes (tone step instead of hairline), nested tiles/chips/controls on `surfaceContainerHigh`, filled selection controls; `ContrastTest` checks the new ramp (all pairs ≥ 4.5:1).
- Compact filter chip (32 dp pill in a 40 dp target) and one horizontally scrollable row on Home instead of two wrapped rows; Favorites and the filter sheet keep wrapping rows.
- Real login first: `WISAL_DEMO_MODE` defaults to `false`; the demo link is removed from the login card; demo is offered only when offline or the server is unreachable (one banner + «تجربة محلية» action); demo mode stays available from «حسابي».
- CI: builds one APK set per CPU (debug only), publishes those four APKs and `SHA256SUMS.txt` on `v*` tags; no release build or signing secrets in CI.
- Showcase: `docs/showcase/round-4/` (dark Home phone/emulator before and after, light Home, login online/offline, demo card, dark Favorites/Profile/filter sheet).

## Unreleased — 2026-12-24

- UI round 1 rollout (branch `feat/ui-polish-round-1`): the Home language now covers every screen — shared `WisalCard` soft surfaces (no border in light, hairline in dark), quiet `StatusPill`, neutral service tiles, flat artwork with the Wisal arc, 18 sp `SectionHeading`, filled borderless fields and matching area picker.
- Profile rebuilt: identity card with reputation, one compact four-column stats card, grouped contributions with kind icons and dot status, settings card with «عن وِصال» row, quiet logout; pending queue with offline banner and `animateItem()`.
- Favorites uses the rebuilt `PlaceCard` and a header refresh action; Detail drops the duplicate favorite chip, uses soft cards and a tonal confirm button; Auth/About cards drop the hard border; snackbar restyled.
- Contribute: live draft strip («المسودة محفوظة على هذا الجهاز» + «مسح المسودة»), offline banner and «حفظ الاقتراح» label while offline, animated state changes; new `online`/`offline` state from `ConnectivityManager` and `WisalViewModel.clearPlaceDraft()`.
- UI round 1 follow-up (Map + offline note): the Map card uses the soft card shell (soft shadow in light, hairline in dark); the selected place card is info-only (no chevron) with one clear action pair — «عرض التفاصيل» (primary) and «الاتجاهات» (outlined); the selection panel and the map-failure banner enter/leave with a 200 ms fade; the failure copy reflects the offline state. New `OfflineNotice` shows «لا يوجد اتصال الآن» on Home, Detail and Favorites in real mode when the cached-data banner is not shown.
- UI round 2 (branch `feat/ui-polish-round-2`, lean pass): Auth drops the feature strip and intro paragraphs; filter sheet drops its subtitle; demo switch row and «متاح الآن» row are full-row toggles with a spoken label (fixes the two TalkBack switch findings); text fields expose their label to TalkBack; pending rows drop the repeated waiting badge; Detail loading uses the shared `SkeletonCard`.
- UI round 3 (branch `feat/ui-polish-round-3`): Home banner keeps one sentence (no repeated slogan or eyebrow) and the list header drops the repeated total; quick/category chip rows wrap so every choice is visible; the filter sheet picks the area from the `AreaPicker` dropdown instead of 18 chips.
- Showcase: `docs/showcase/round-1/02-profile-*`, `03-favorites-*`, `04-detail-*`, `05-contribute-draft-after.png`, `06-auth-after.png`, `07-map-after.png`, `07-map-after-dark.png`.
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
- Docs: new `docs/GITHUB.md` (branches, APK builds, signing, releases, CI) with `.github/workflows/android.yml`; `docs/screenshots/` refreshed on 2026-12-24 with the round-1 look; TalkBack check and its two findings recorded in `docs/DESIGN.md`.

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
