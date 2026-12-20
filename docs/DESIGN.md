# Design

## Direction

**Quiet utility, Gazan warmth.** Wisal is infrastructure for a hard context: it should feel calm, legible and trustworthy, not playful or salesy. The visual language is warm paper, deep sea-teal, clay accents, generous Arabic typography and small precise details.

Avoid: purple gradients, glassmorphism, neon glows, emoji labels, oversized marketing headlines, fake dashboards, "AI-generated" card soup.

## Redesign note (2026-12-20 — pending approval)

The current Compose UI has drifted toward AI slop: a large teal gradient hero with decorative arcs, translucent stat tiles nested inside the hero card, pill badges and chip rows everywhere, oversized 24–32 dp radii, and colored monogram artwork. The product needs a quieter, more honest look.

Proposed direction (five lines, waiting for Hisham's approval):

- **Product.** A living field guide to study/work places in Gaza, built on community-reported freshness.
- **Character.** Calm, practical, plain, readable on a phone in daylight.
- **World.** A field notebook and map with status marks; warm neutral paper/ink surfaces; the existing teal stays the single accent.
- **Moments.** The live-status block is the one rich element: electricity, internet, seats, last-updated time, and a fresh/stale stamp.
- **Signature.** A small freshness stamp (dot + Arabic relative time) instead of decorative shapes.

Method: `unslop` passes in order (spacing, color, icons, copy, type, layout, details, motion), applied to Compose by hand. The brand font stays IBM Plex Sans Arabic. The sections below describe the implemented system until the redesign lands.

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
| Clay | `#B5622C` | secondary, favorites, warmth |
| Sky | `#2F628C` | tertiary, seats/info |
| Moss | `#2F6B4F` | available status |
| Amber | `#9A6A1C` | unknown/stale warning |
| Danger | `#A64035` | errors |

Dark theme uses the same hues lifted for contrast on `#111714` / `#171E1A`.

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

Shapes: 12–18 dp for controls, 22–28 dp for cards/sheets, circles for pills and icon buttons. Borders are 1 dp `outlineVariant`, not shadows. Elevation is rare.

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
