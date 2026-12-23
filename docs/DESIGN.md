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

Dark theme uses the same hues lifted for contrast on `#161C19` (background) / `#1F2723` (cards), with surfaces clearly lifted from the background and warm text `#E9E4D9`; see `ContrastTest`.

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

Shapes: 12–18 dp for controls, 22–28 dp for cards/sheets, circles for pills and icon buttons. Before round 1 the system used 1 dp `outlineVariant` borders everywhere and almost no elevation. Round 1 (Home) moves to borderless surfaces with a soft neutral shadow in light and a 0.55-alpha hairline in dark; borders stay for input focus and selection only. The other screens keep the old border treatment until round 1 is approved and rolled out.

## Components

- `PlaceCard` — artwork tile, category, name, area, two status pills, seats, rating, favorite.
- `StatusPill` — dot + Arabic label, tinted by status.
- `ServiceStatusTile` — icon, service name, value.
- `SeatsTile` — seat count with Arabic plural.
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
3. **Map** — open-source MapLibre vector map (OpenFreeMap/OSM, light/dark styles), category-tinted markers, selected halo, place-count chip, required attribution chip, selected place card with freshness caption; schematic fallback with error banner and retry when tiles cannot load.
4. **Detail** — artwork, title/rating, live-status panel with freshness and confirmations, services, address, reviews, disclaimers.
5. **Favorites** — saved places, empty state with explore action.
6. **Profile** — identity, four stats, contributions with moderation status, demo switch, about, logout.
7. **Contribute** — name, area, category, landmark, details, services; location picker explicitly marked unavailable.
8. **About** — product explanation, what it does/does not do, team, version, licenses.

## RTL

The whole composition is wrapped in `LayoutDirection.Rtl` in `MainActivity`. Use `start`/`end`, `Arrangement` and logical alignment. The schematic fallback uses absolute offsets on purpose (geography must not mirror) and the MapLibre surface is never mirrored. Test Arabic text truncation with long place names.

## Motion

Calm and minimal: default Material transitions, Coil crossfade, bottom sheets, no looping/pulsing decoration. Avoid animation that implies live tracking.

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

## UI polish round 1 — Home (2026-12-24, branch `feat/ui-polish-round-1`)

Hisham approved a UI/UX polish pass based on teammate feedback and an `unslop` audit. The work runs in rounds on a separate branch; each round is shown as a before/after in `docs/showcase/` and is applied to the other screens only after approval. Round 1 covers Home only (`HomeScreen.kt`, the Home-only `SearchField`, filter button and chips in `Inputs.kt`, and the Home-only `SkeletonCard` in `Common.kt`). Shared `StatusPill`, `PlaceArtwork` and `PlaceCard` stay untouched so Detail and the other screens do not change yet.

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
