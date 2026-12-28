# Design

## Direction

**Quiet utility, Gazan warmth.** Wisal is infrastructure for a hard context: it should feel calm, legible and trustworthy, not playful or salesy. The visual language is warm paper, deep sea-teal, clay accents, generous Arabic typography and small precise details.

Avoid: purple gradients, glassmorphism, neon glows, emoji labels, oversized marketing headlines, fake dashboards, "AI-generated" card soup.

## Redesign note (updated 2026-12-21 — merged Home approved, Figma alignment applied)

Hisham's feedback on the 2026-12-20 paper prototype: its ordering and restraint were good, but it lost the old Home's warmth and color; the team liked the old direction while knowing it was preliminary. The merged Home candidate kept the new structure and freshness honesty while restoring the old Home's warmth; **Hisham approved it on 2026-12-21**, and its language (teal/clay/paper identity) remains the app's direction.

On the same day the useful parts of the team's Figma were borrowed into the approved direction — semantic status colors, cleaner report/review forms, map peek actions — without copying the Figma's steel-blue takeover, stock cover or out-of-scope features (OTP, owner accounts, permissions). What was borrowed:

- **Semantic status tones** (`ui/theme/StatusTones.kt`, unit-tested): green = available, blue = internet, amber = electricity/seats/stale, red = unavailable, neutral = unknown; light and dark variants. Used by `StatusPill`, `ServiceStatusTile`, `SeatsTile`, the status choices and review score tags.
- **Status pills** show the service icon instead of a bare dot when the service is known.
- **Detail live-status card**: «الحالة الحالية (تحديث مجتمعي)» + «آخر تحديث», primary «الإبلاغ عن الحالة», secondary «أؤكد أن الحالة كما هي».
- **Status sheet**: place subtitle, intro line, semantic three-choice selectors (each choice tinted by its tone), seats stepper (+/− with شاغر/محدود/ممتلء presets and clear), optional note with 0/100 counter, «إرسال التحديث».
- **Review sheet**: place summary card, emphasized overall rating + three service rows with Figma labels («جودة وسرعة الإنترنت»، «استقرار الكهرباء»، «الهدوء وملاءمة العمل والدراسة»), optional comment with 0/500 counter and suggestion chips, «إرسال التقييم». Review cards show score tags (إنترنت/كهرباء/هدوء n/5).
- **Map peek card**: «التفاصيل» + «الاتجاهات» (Android geo intent, OpenStreetMap web fallback; no keys, no new dependencies) + freshness caption.
- **Favorites**: «الأماكن المفضلة» title and client-side category filter chips.
- **Bottom tab**: «الرئيسية» renamed to «الأماكن» (it lists places; the tab bar has no house metaphor).
- **Auth**: simple user registration (name, email, phone, password + optional confirmation) matching `POST auth/register`; no OTP, no owner flow.

API limits: note is capped at 100 characters, review comment at 500 — both enforced client-side; the backend's own limits are undocumented in the OpenAPI file (examples only).

Direction (five lines):

- **Product.** A living field guide to study/work places in Gaza, built on community-reported freshness.
- **Character.** Warm, calm and practical, readable on a phone in daylight.
- **World.** Warm paper and sand, deep sea-teal as the color anchor on the live-status hero, clay accents for favorites/demo/contribute, category-tinted artwork and tinted service pills.
- **Moments.** The teal live-status hero is the one rich element: old human headline «قبل ما تتحرك، اعرف وين الكهرباء والإنترنت», big available count, fresh/total meter, flat electricity/internet/seats columns, with no decorative arcs or nested translucent tiles.
- **Signature.** The freshness stamp (dot + Arabic relative time; amber hollow ring for stale) on the hero and every place card; demo data is marked in the header and named as local demo data in the hero.

Merged Home anchors: old logo/greeting/`DemoBadge`, 22–24 dp cards, `PlaceArtwork` category tile, tinted `StatusPill`s, clay contribute card, shared `SearchField` (18 dp), filled-teal filter chips, shared empty/error/banner components; new ordering, compact card meta/distance row, hairline borders, freshness stamp/meter and pure `HomeSummary.kt` logic.

Method: `unslop` passes in order (spacing, color, icons, copy, type, layout, details, motion), applied to Compose by hand. The brand font stays IBM Plex Sans Arabic. The sections below describe the implemented system.

Rollout status (2026-12-21): the approved direction is applied across Auth, Home, Map,
Detail, Favorites, Profile, Contribute and About, including the status/review sheets. All
`docs/screenshots/` were recaptured from emulator API 36 on 2026-12-22 (14 files, light and dark;
`13-register.png` covers registration and `14-status-history.png` the status-history card).
Accessibility checks found no clickable target under 44 dp on Home, Detail, Profile, Contribute and
Map, and 200% font scale holds on Home, Detail and Login after fixing the Detail favorite pill so
«احفظ» stays one line. Numeric contrast is enforced by `ContrastTest` (36 pairs, WCAG AA).

## Identity

- Wordmark: **وِصال**, with a custom arc-and-dot mark drawn in Compose (`WisalLogo`).
- The arc suggests connection/continuity; the clay dot is the human point.
- Logo appears in auth, home header, splash and about.

## Color

Light theme:

| Token | Value | Use |
|---|---|---|
| Sand | `#F5F1E8` | background |
| Paper | `#FFFCF5` | cards/surfaces |
| Ink | `#17201D` | text |
| Teal | `#0D5C4F` | primary, brand, available actions |
| Clay | `#A3541F` | secondary, favorites, warmth (darkened from `#B5622C` on 2026-12-22 so text and controls reach WCAG AA) |
| Sky | `#2F628C` | tertiary, seats/info |
| Moss | `#2F6B4F` | available status |
| Amber | `#9A6A1C` | unknown/stale warning |
| Danger | `#A64035` | errors |

Color roles (round 4): both themes use the same roles, so a component never picks its own color and dark mode is a tonal step of light, not a separate style.

| Role | Light | Dark | Use |
|---|---|---|---|
| `background` | `#F5F1E8` | `#111815` | page behind everything |
| `surface` | `#FFFCF5` | `#1B2521` | cards, search field, filter button, nav bar |
| `surfaceContainerLow` | `#FCF8F0` | `#202B26` | map fallback layer |
| `surfaceContainer` | `#F7F3E9` | `#25312C` | cards inside a sheet |
| `surfaceContainerHigh` | `#F0EBDF` | `#2B3A34` | chips, nested tiles, small controls, skeleton |
| `primary` / `onPrimary` | `#0D5C4F` / white | `#8FD3C3` / `#00382F` | selected chip, main action, links |
| `primaryContainer` / `onPrimaryContainer` | `#D2E8E0` / `#073B33` | `#0F5247` / `#D6F4EC` | Home status board (dark) |
| `onSurface` | `#17201D` | `#EDE8DD` | main text |
| `onSurfaceVariant` | `#56544C` | `#C3C7BC` | secondary text and chip labels |
| `outlineVariant` | `#E2DCCF` | `#33423C` | dividers only, never card edges |

Light raises a card with a soft 1 dp shadow; dark raises it one tone step above the background and uses no border and no shadow. See `ContrastTest` for every checked pair.

Status semantics are centralized in `statusColor`:

- available → moss/teal
- unavailable → danger
- unknown → amber
- stale → neutral on-surface

Never rely on color alone; every pill has a text label.

## Type

IBM Plex Sans Arabic (OFL), four weights bundled: Regular, Medium, SemiBold, Bold.

- Display/headlines: SemiBold/Bold, tight but airy line height.
- Body: 14–16 sp, 1.6 line height (Arabic needs vertical room).
- Labels: 11–12 sp, medium.
- Numerals use Latin digits for scanability in metrics/timestamps.

## Spacing and shape

Tokens in `Spacing`: 4/8/12/16/20/24/32/44 dp. Screen gutter 20 dp. Section gap 24 dp.

Shapes: 14–16 dp for fields and controls, 20–26 dp for cards, 26–28 dp for auth cards and sheets, circles for chips and icon buttons. Before round 1 the system used 1 dp `outlineVariant` borders everywhere and almost no elevation. Round 1 moves every surface to `WisalCard` / `softCardBorder()` / `softCardShadow()`: borderless with a soft neutral 1 dp shadow in light, a 0.55-alpha hairline and no shadow in dark. Borders stay for input focus and selection only.

## Components

- `WisalCard` — shared soft surface (radius 20 by default, shadow in light, hairline in dark).
- `SectionHeading` — 18 sp SemiBold section title with optional subtitle and trailing slot.
- `PlaceCard` — Home-style card: category or «لم يعد متاحاً», freshness dot + time, header heart, flat artwork with the Wisal arc, name, area, quiet status icon + text, rating · seats · distance.
- `StatusPill` — quiet status: small service icon or dot + colored Arabic label, no container.
- `ServiceStatusTile` — neutral surface tile: icon, service name, colored value.
- `SeatsTile` — seat count with Arabic plural on a neutral surface.
- `WisalTextField` / `AreaPicker` — filled borderless field (label above, radius 14 surface) used by Contribute; matches the Home search field.
- `RatingStars` / `RatingSummary` — star row and average/count.
- `InfoBanner` — inline explanation/warning; used for disclaimers, server degradation, conflicts.
- `ErrorCard` — Arabic message + retry/demo actions.
- `EmptyState` — custom line-art, title, body, one action.
- `SkeletonCard` — list placeholder.
- `DemoBadge` — clay pill; required wherever demo data appears.
- `FilterSheet` — area/category/service chips plus available-now switch.
- `SearchField` + `QuickFilterRow` — search and one-tap filters.

## Screens

1. **Auth** — brand, three promises, demo entry card or login card; server health pill in real mode.
2. **Home** — greeting, hero with live counts, search, quick filters, place list, contribute card, disclaimer.
3. **Map** — open-source MapLibre vector map (OpenFreeMap/OSM, light/dark styles), category-tinted markers, selected halo, place-count chip, required attribution chip (MapLibre logo watermark hidden), selected place card with freshness caption; schematic fallback with error banner and retry when tiles cannot load.
4. **Detail** — artwork, title/rating, live-status panel with freshness and confirmations, services, address, reviews, disclaimers.
5. **Favorites** — saved places, empty state with explore action.
6. **Profile** — compact header + refresh; identity card (avatar, name + demo badge, role, email, reputation); one four-column stats card; «بانتظار الإرسال» with offline banner and queued items when present; «مساهماتي» heading with a small «اقترح» button and a grouped contributions card (icon per kind, moderation status as dot + label); settings card (demo switch, «عن وِصال» row with chevron); quiet text logout.
7. **Contribute** — header; live draft-status strip (saved on device / offline / empty) with «مسح المسودة»; info banner; filled borderless fields (name, area, category, landmark, details, services); offline banner near submit; submit button label switches to «حفظ الاقتراح» while offline.
8. **About** — product explanation, what it does/does not do, team, version, licenses.

## RTL

The whole composition is wrapped in `LayoutDirection.Rtl` in `MainActivity`. Use `start`/`end`, `Arrangement` and logical alignment. The schematic fallback uses absolute offsets on purpose (geography must not mirror) and the MapLibre surface is never mirrored. Test Arabic text truncation with long place names.

## Motion

Calm and minimal: default Material transitions, Coil crossfade, bottom sheets, and short state transitions (200 ms fade / expand) — the draft strip and offline banner on Contribute, error cards, refreshed metric values on Profile, queued items and list items settling with `animateItem()`. No looping, pulsing or decorative motion. Avoid animation that implies live tracking.

## Copy rules

- Arabic, direct, no exclamation marks, no guilt, no motivational filler.
- Always say data is community-reported and may change.
- Prefer "قديم / يحتاج تحديثاً" over vague "غير موثوق".
- Never promise availability ("متوفر الآن" means *reported* available).
- Empty states give one next action.

## Accessibility

- Touch targets ≥ 44 dp for primary actions.
- Text contrast checked against sand/paper backgrounds.
- Content descriptions on meaningful icons; decorative icons `null`.
- Status conveyed by label + dot, not color alone.
- Font scaling: avoid fixed-height text containers; cards use padding, not hard heights, except media tiles.

### TalkBack check (2026-12-24, emulator API 36)

TalkBack was turned on and the app was started in demo mode: it runs, the focus boxes
appear and the system does not report a crash. The accessibility tree of Auth, Home, Map,
Detail, Favorites, Profile and Contribute was dumped with `uiautomator` and checked for
unlabeled clickable nodes and targets under 48 dp:

- Icon buttons (back, favorite, refresh, add) and the bottom tabs expose Arabic labels.
- Two gaps were found:
  1. The demo-mode switch in «حسابي» and the «متاح الآن» switch in the filter sheet have no
     spoken label; TalkBack reads the switch without the row title.
  2. Form fields show their title as separate text above the field (by design), so TalkBack
     does not attach that title to the field itself (search box, suggestion form, auth forms).

Both gaps were closed in round 2 (full-row `toggleable` switches with `Role.Switch`, and field
titles attached as `contentDescription`); the same dump shows each switch as one checkable row.
A full spoken walkthrough by ear on a physical phone is still not done.

## UI polish round 1 — Home (2026-12-24, branch `feat/ui-polish-round-1`)

Hisham approved a UI/UX polish pass based on teammate feedback and an `unslop` audit. The work ran in rounds on separate branches (rounds 1–3, local commits). Each round is shown as a before/after in `docs/showcase/`, and all three rounds are now merged into `main` as the active app state. Round 1 covers Home only (`HomeScreen.kt`, the Home-only `SearchField`, filter button and chips in `Inputs.kt`, and the Home-only `SkeletonCard` in `Common.kt`). Shared `StatusPill`, `PlaceArtwork` and `PlaceCard` stay untouched so Detail and the other screens do not change yet.

Direction (unchanged, sharpened): warm paper, deep sea-teal, clay accents. The teal status board is the one rich element; everything around it is quiet.

What changed on Home (passes in order):

- **Spacing.** 4 dp grid, 16 dp card padding, 12 dp list gap, aligned meta row; the hero lost its vertical divider lines.
- **Color.** The hero is a flat teal panel (no gradient; dark uses `primaryContainer`). Home cards have no border in light (soft 1 dp neutral shadow); dark keeps a 0.55-alpha hairline and no shadow. Category artwork is a flat category-tint tile with the short letter (no gradient, no decorative arcs).
- **Icons.** Material icons plus the existing service icons, one size and tint from their text role; no emoji.
- **Copy.** Header greeting removed (wordmark + «مساحات العمل والخدمات في غزة»), hero description shortened to «أماكن فيها كهرباء أو إنترنت بتقارير حديثة», freshness label «بيانات تجريبية», search placeholder «ابحث عن مكان في غزة».
- **Type.** SemiBold for card title and contribute title; hero figure 38 sp SemiBold; no bold greeting.
- **Layout.** Same section order: header, status board, search, quick chips, list header, cards, contribute card, disclaimer.
- **Details.** Status pills on Home cards became quiet icon + label text in the semantic tone; seats, rating and distance are plain muted text, and seats show only when reported; search field and filter button are 56 dp borderless surfaces (radius 14) with a soft shadow in light and a hairline in dark; unselected filter chips are filled, not outlined; the card artwork is centered against its text and carries a faint Wisal arc motif; the skeleton matches the new card.
- **Signature.** The freshness meter is a row of one segment per place (filled for fresh reports, up to 12 places; a steady bar above that) with «5 من 8 بتقارير حديثة» beside it; the hero count reads «5 أماكن فيها كهرباء أو إنترنت».
- **Hierarchy.** The list header uses 18 sp SemiBold so it sits below the hero headline; the hero figure is 42 sp SemiBold.
- **Motion.** Unchanged (no new looping or decorative animation).

Showcase: `docs/showcase/round-1/01-home-before.png`, `01-home-after.png`, `01-home-after-dark.png` and the side-by-side `01-home-before-after.png` (emulator API 36, demo mode, 2026-12-24).

Verified: `./gradlew testDebugUnitTest assembleDebug` green (164 tests) on both passes (2026-12-24); Home checked visually in light and dark on emulator API 36 after each pass. Not verified: instrumented smoke tests after this change, TalkBack, and other screens (not touched).

## UI polish round 1 — rollout to all screens (2026-12-24, same branch)

After Hisham accepted the Home sample and asked for a critic iteration, the same language moved to every other screen. Shared pieces: `WisalCard` (soft card), `softCardBorder()` / `softCardShadow()` (replacing 1 dp borders in light with a soft shadow, keeping a hairline in dark), quiet `StatusPill`, neutral `ServiceStatusTile` / `SeatsTile`, flat `PlaceArtwork` with the Wisal arc, `SectionHeading` (18 sp SemiBold), `WisalTextField` and borderless `AreaPicker`.

Per screen:

- **Profile (rebuilt).** The old 2×2 large metric tiles and bordered rows were replaced: identity card with reputation at the trailing side; one compact four-column stats card with `AnimatedContent` on value changes; pending queue section with an offline banner (only in real mode when the device has no network) and `animateItem()` rows; «مساهماتي» heading with a small primary «اقترح» button; contributions grouped in one card with kind icons (place pin, status refresh, review star) and moderation status as a colored dot + label («منشور» green, «قيد المراجعة» amber, «مرفوض» red); settings card (demo switch, «عن وِصال» as a full row with a chevron); logout as a quiet centered text action. Reputation moved from settings into the identity card.
- **Favorites.** Refresh icon in the header; uses the rebuilt shared `PlaceCard` (borderless, flat artwork, quiet status); cards animate when a favorite is removed.
- **Detail.** Flat arc hero artwork; favorite chip under the name removed (the header heart is the single favorite control); cards use `WisalCard`; services chips and review score tags lost their borders; «أؤكد أن الحالة كما هي» is a tonal primary-container button; primary action is 52 dp radius 16; section titles use `SectionHeading`; reviews settle with `animateItem()`.
- **Contribute.** Filled borderless fields with labels above (also for the area picker); live draft-status strip under the header — «المسودة محفوظة على هذا الجهاز» + «مسح المسودة», or the offline line «بلا اتصال · يُرسل الاقتراح تلقائياً عند العودة»; offline banner above the submit button and the button label becomes «حفظ الاقتراح» while offline; banners and errors enter/leave with a 200 ms fade + expand.
- **Auth / About.** Cards lose the hard border in light (soft shadow) and keep a hairline in dark. Auth layout, fields and copy stay as they were.
- **App shell.** Snackbar restyled (radius 16, inverse surface colors).

State and offline work behind this: `WisalUiState.online` + `offline` (demo mode is always online), fed by `ConnectivityManager.NetworkCallback` (`onAvailable` also flushes queues, `onLost` shows the offline state), and `WisalViewModel.clearPlaceDraft()` for «مسح المسودة».

Self-critique pass before committing: the first capture showed a duplicate favorite control on Detail and a loose gap before «مساهماتي»; both were fixed (chip removed, gap reduced), then recaptured. Also found the area picker still outlined while text fields were borderless; restyled it to match.

Showcase (all in `docs/showcase/round-1/`): `02-profile-before-after.png` (+ raw `02-profile-before.png`, `02-profile-after.png`, `02-profile-after-bottom.png`, `02-profile-after-dark.png`), `03-favorites-before-after.png`, `04-detail-before-after.png`, `05-contribute-draft-after.png`, `06-auth-after.png`.

Verified: `./gradlew testDebugUnitTest assembleDebug` green (164 tests) on all three builds; on emulator API 36 (demo mode): Profile light + dark, Favorites, Detail, Contribute with a saved draft (draft strip and restore after relaunch), Auth — all viewed, no crash. Not verified: offline banner / pending rows in real mode (needs a real account and no network), TalkBack, instrumented tests, Map (blank in the emulator WebView/GL check, unchanged).

## UI polish round 1 — follow-up: Map and offline note (2026-12-24, same branch)

- **Map.** The map card takes the soft card shell (24 dp radius, soft shadow in light, hairline in dark) instead of a 1 dp border. Self-critique: the selected place card was itself clickable and sat above a separate «التفاصيل» button, so the same action appeared twice. Now `CompactPlaceCard(onClick = null)` is info-only (no chevron) and the row below holds the two actions: «عرض التفاصيل» (primary) and «الاتجاهات» (outlined, disabled without coordinates). Selection swaps with `AnimatedContent` (200 ms fade); the map-failure banner enters/leaves with a 200 ms fade + expand and its copy tells the offline case («أنت غير متصل بالإنترنت…»).
- **Offline note.** `OfflineNotice` in `CachedDataBanner.kt`: in real mode with no network, Home, Detail and Favorites show «لا يوجد اتصال الآن — تعرض آخر بيانات محفوظة على هذا الجهاز…». It stays hidden when the cached-data banner is already shown so the two never stack; demo mode is always online.

Showcase: `docs/showcase/round-1/07-map-after.png`, `07-map-after-dark.png`.

Verified: `./gradlew testDebugUnitTest assembleDebug` green (164 tests); Map in light and dark on emulator API 36 (demo mode, tiles loaded, a marker selected) viewed after the final build, no crash. Not verified: the offline note and the offline map-failure copy in real mode (no real account / no network), TalkBack.

## UI polish round 2 — lean pass (2026-12-24, branch `feat/ui-polish-round-2`)

Applied the tips from Osama (`lean-mobile-ui.md` + `how-to-unslop-UI.mp4`) on top of round 1:

- **No colored left borders.** Checked: none in the app; borders stay only for field focus, selection and the dark card hairline.
- **Delete extra text.** Auth lost the three-column feature strip (`FeatureStrip`) and the intro paragraphs on the demo, login and register cards; the demo card paragraph is one short line. The filter sheet lost its subtitle. The profile demo row has a shorter description.
- **Make the full row clickable (and label it).** The demo-mode row in «حسابي» and the «متاح الآن» row in the filter sheet are now `toggleable` rows with `Role.Switch`: the whole row is the target, the switch inside is non-clickable, and TalkBack reads the row title. This also closes the two switch findings from the 2026-12-24 TalkBack check.
- **Attach field labels.** `WisalTextField` and the Home search field expose their title as `contentDescription`, so TalkBack reads the field purpose.
- **Badges are for exceptions.** Pending queue rows lost the repeated «بانتظار الإرسال» badge; the section heading already says it.
- **One skeleton.** Detail loading now shows the same `SkeletonCard` as Home and Favorites instead of a centered spinner (no layout jump from spinner to card).
- **Never nest modals.** Checked: one sheet or dialog is open at a time (status, review, report sheets and the delete-review dialog are siblings).

Verified: `./gradlew testDebugUnitTest assembleDebug` green (164 tests); on emulator API 36 (demo mode) Auth, Profile and the filter sheet were viewed after the final build, and the accessibility dump shows both switch rows as one checkable row. Not captured: the Detail loading skeleton (loads too fast in demo). Full TalkBack walkthrough and the Map scripts stay as before.

## UI polish round 3 — Home banner and chip rows (2026-12-24, branch `feat/ui-polish-round-3`)

Feedback after round 2: the Home banner repeated its wording, and single-line chip rows hid options behind a sideways scroll on Favorites and elsewhere.

- **Home banner:** removed the eyebrow «قبل ما تتحرك» and the slogan «اعرف وين الكهرباء والإنترنت». The focal line is now one sentence — «5 أماكن فيها كهرباء أو إنترنت» — with the freshness meter under it and the three counts below as plain numbers (الكهرباء 5، الإنترنت 3، مقاعد 84 مقعداً).
- **Home list header:** «أماكن قريبة منك» subtitle is «في قطاع غزة» when no search or filter is active; the count returns only when results are filtered (no second copy of the total).
- **Chip rows wrap instead of scrolling:** `QuickFilterRow` and `CategoryFilterRow` are `FlowRow` blocks (two aligned rows on Home: primary filters, then services; Favorites categories wrap into visible rows). All choices are visible with one vertical scroll of the page, no hidden horizontal strip.
- **Filter sheet area:** 18 area chips replaced by the borderless `AreaPicker` dropdown with a «كل المناطق» entry (`AreaPicker` gained `placeholder` and optional `onClear`). The sheet now shows every section and the «عرض النتائج» button without a long inner scroll.

Screenshots: `docs/showcase/round-3/01-home-after.png`, `02-filter-after.png`, `03-filter-area-menu.png`, `04-favorites-after.png`.
Verified: `./gradlew testDebugUnitTest assembleDebug` green (164 tests); emulator API 36 (demo mode): Home, Favorites, filter sheet and the area menu viewed after the final build, no crash.


## UI polish round 4 — dark design system, compact chips, login priority (2026-12-25, branch `feat/ui-polish-round-4`)

Feedback after round 3: dark mode had visible strokes and looked flat next to light mode; the wrapping chips took too much vertical space; the greeting screen pushed demo mode even when the internet worked; CI built two APK sets per CPU.

- **Dark mode as a color system.** `Theme.kt` now sets the full Material surface ramp for both themes (`surfaceContainerLow/Container/High/Highest`), a warm green-charcoal dark ramp: `#111815` background, `#1B2521` cards, `#2B3A34` nested tiles/chips. Cards (`WisalCard`, `PlaceCard`, `CompactPlaceCard`, Home card, `SkeletonCard`, search field, filter button, auth/about/map cards) never draw a border: light keeps the 1 dp shadow, dark steps up in tone. Small controls (`CircleIconButton`, `FavoriteButton`) sit on `surfaceContainerHigh` in dark with no edge; light keeps its faint edge. Status choice buttons and seat presets are filled, with a border only when selected. All raw `surfaceVariant.copy(alpha)` fills were replaced by `surfaceContainerHigh` / `surfaceContainer`. `ContrastTest` now checks the new ramp (including nested tiles); every pair is ≥ 4.5:1.
- **Compact chips, one row on Home.** `WisalFilterChip` is a 32 dp pill inside a 40 dp touch target (12 sp medium label, 12 dp horizontal padding, primary fill when selected, `surfaceContainerHigh` when not, no outline). `QuickFilterRow` is one horizontally scrollable row with 6 dp gaps: الكل، متاح الآن، إنترنت، كهرباء، شحن، مساحة عمل — all six fit on a 360 dp phone, about 70 dp shorter than the two wrapped rows. `FlowRow` stays only where the list is long (Favorites categories, filter sheet sections).
- **Real login first.** `WISAL_DEMO_MODE` defaults to `false`: a fresh install opens the real login, and the «الدخول إلى الوضع التجريبي» link is gone from the login card. Demo is offered only when the device or server is unreachable: one banner «لا يوجد اتصال الآن» with the single action «تجربة محلية» (the local demo card; nothing is sent). A degraded server (online, database down) shows a note without the demo action. Demo mode is still reachable from «حسابي». `WISAL_DEMO_MODE=true` still starts on the demo card for demos and smoke tests.
- **CI builds one APK set.** The workflow runs `testDebugUnitTest assembleDebug` only; the four per-CPU debug APKs (arm64-v8a, armeabi-v7a, x86_64, x86) are the artifact and the files published on a `v*` tag with `SHA256SUMS.txt`. No keystore secrets and no unsigned release APK in CI.

Screenshots (`docs/showcase/round-4/`): `01-home-before-dark.png` (phone before), `02-home-after-dark-phone.png`, `03-home-after-light.png`, `04-home-after-dark.png`, `05-login-online-light.png`, `06-login-offline-hint-light.png`, `07-login-before-dark.png`, `08-demo-card-light.png`, `09-favorites-after-dark.png`, `10-profile-after-dark.png`, `11-filter-after-dark.png`.

Verified: `./gradlew testDebugUnitTest assembleDebug` green; fresh install on emulator API 36 shows the login card online (badge «متصل», no demo link); with airplane mode on it shows «لا يوجد اتصال الآن» + «تجربة محلية», which opens the demo card and Home. Home (light + dark), Favorites, Profile and the filter sheet viewed in dark after the build, no crash. Phone `35d5637e` (dark): new APK installed, Home shows the single chip row and no card strokes. Not verified: TalkBack walkthrough, instrumented smoke tests re-run (labels updated), Detail/Contribute/Map in dark beyond shared components, real-server login on this build.


## UI polish round 5 — contributions state, draft handling, primary depth (2026-12-25, branch `feat/ui-polish-round-5`)

Feedback: in real mode «مساهماتي» showed no moderation badges or colors; the offline suggestion draft needed a more professional UX; the deep green primary panel felt flat.

- **Contribution status is now handled on the client.** The live API does not state moderation for every row and uses several words for the same state. New `contributionStatusOf(type, raw)` in the model layer maps `pending`/`in_review`/`under_review`/`queued` → «قيد المراجعة», `approved`/`published`/`active`/`visible`/`live` → «منشور», `rejected`/`refused`/`declined` → «مرفوض», `hidden`/`removed`/`deleted`/`blocked` → «مخفي». When the field is missing, the type decides: a place with no state is «قيد المراجعة», a status report or review goes live on accept and reads «منشور». Unknown words show no badge instead of a wrong one. Status badges are now soft tinted pills (dot + label) in both themes. Rejection reasons (`rejectionReason`) from the API are shown in the row subtitle («سبب الرفض: …»).
- **Reviews and cache in contributions.** `GET users/me/contributions` is parsed for an optional `reviews` list too (title from `place.name` or the cached place name, subtitle «تقييم n من 5 · comment»), and the result is stored in the real cache (`replaceContributions`); if the request fails, the last saved list is shown instead of an empty state. `ReviewDto`, `StatusReportDto` and `PlaceDto` gained the optional fields the server may send (`moderationStatus`, `rejectionReason`, `place`).
- **Draft UX (Contribute).** Field-level validation: pressing submit marks only what is missing and the message sits under the field (label turns red, no bottom error card needed). A restored draft shows a banner «تم استرجاع المسودة» with «إخفاء». «مسح المسودة» now asks for confirmation («مسح المسودة؟» dialog) before wiping the form. The status strip reads «المسودة محفوظة تلقائياً على هذا الجهاز»; offline copy reads «بلا اتصال · مسودتك محفوظة وتُرسل عند العودة». `WisalTextField` gained an optional `error` slot with `isError`.
- **Primary depth.** The Home status panel is no longer one flat rectangle: a two-step vertical gradient of the same teal (light `#0D5C4F → #0A4E43`, dark `#12594D → primaryContainer`) and a faint Wisal arc watermark (5.5% content alpha, no animation). Text contrast only improves on the darker stop.

Tests: 172 tests in 34 files (new `ContributionStatusTest`, new mapper tests for review/status/place contributions).

Verified: `./gradlew testDebugUnitTest assembleDebug` green; demo Profile shows the new status pills; Contribute: saved strip, inline errors, clear-draft dialog, restore banner after relaunch; Home panel viewed in dark on phone `35d5637e`. Real-mode contributions could not be loaded on the phone during this check (the phone had no working internet). Not verified: real contributions list with live account after the mapping change, TalkBack.


## Polish pass — 2026-12-28 (6)

Feedback after the test build: the map secondary button still showed an outline in both themes; the same was true for other quiet actions and for the auth fields.

- **Secondary actions are filled, never outlined.** New `WisalSecondaryButton` in `Common.kt`: `surfaceContainerHigh` fill, `onSurface` content, no stroke in either theme (disabled: `surfaceContainer` with muted content). Used for the map «الاتجاهات» button, the location-picker actions and the seat +/− controls (local `SeatStepButton`, `surface` in light, `surfaceContainerHighest` in dark, no border). The map keeps one primary action («عرض التفاصيل») and one quiet action.
- **Selection stays the only border on chips and tiles.** Review suggestion chips use `surfaceContainerHigh` with no stroke when unselected and `primaryContainer` with a 1 dp `primary` stroke when selected, like the status choice tiles.
- **All fields are filled and borderless.** New shared `wisalFieldColors()`: `surfaceContainerHigh` fill, transparent indicators, primary cursor/label on focus. Login and register fields (`AuthScreen`), the status note, the report details and the review comment (`DetailScreen`) use it; the auth card keeps its icons, trailing «إظهار/إخفاء» actions and floating labels.
- **About wording and team order:** the team row reads «محمد الأغا (الخادم)، سلوة الشريحي (الواجهة)، مرح شليل (التصميم)» and the footer reads «صُنع بعناية لغزة.».
- **Profile «مساهماتي»:** newest 3 rows with «عرض الكل (N)» / «عرض أقل» (`ContributionPreview`).
- **Map governorates (optional):** 5 Gaza governorates as OSM-simplified GeoJSON in `GazaRegions.kt`, subtle fill and outline, on by default, toggled by the «المحافظات» chip; tapping a governorate selects it and shows its name on the chip; turning the chip off clears the tint.

Screenshots: `docs/screenshots/15-about.png`, `16-map-region.png`, refreshed `01-auth-demo.png`, `02-home.png`, `03-map.png`, `09-profile.png`.
Verified: `./gradlew testDebugUnitTest assembleDebug` green (188 tests in 37 files); emulator API 36, demo mode, light and dark: map secondary button, status sheet seat +/− and note field, login fields borderless. Not verified on the physical phone (not connected).
- **Map detail chip in dark:** OpenFreeMap has no detailed dark style (`STYLE_DETAIL_DARK_URL == STYLE_DARK_URL`), so the «تفاصيل الخريطة» chip did nothing in dark. It is now hidden in dark theme, and the «المحافظات» chip moves to the top-end corner in its place. Light theme keeps the chip.
