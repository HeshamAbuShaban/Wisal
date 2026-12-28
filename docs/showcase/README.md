# UI showcase

Before/after images for the UI polish rounds. The existing app screenshots stay in
`docs/screenshots/` and do not change here.

## round-1 — UI polish (2026-12-24, branch `feat/ui-polish-round-1`)

All images: emulator API 36, demo mode, light theme unless the name says dark.

- Home sample (approved, then refined):
  - `01-home-before.png`, `01-home-after.png`, `01-home-after-dark.png`
  - `01-home-before-after.png` — side-by-side used for approval.
- Profile (rebuilt):
  - `02-profile-before.png`, `02-profile-after.png`, `02-profile-after-bottom.png`, `02-profile-after-dark.png`
  - `02-profile-before-after.png`
- Favorites:
  - `03-favorites-before.png`, `03-favorites-after.png`, `03-favorites-before-after.png`
- Detail:
  - `04-detail-before.png`, `04-detail-after.png`, `04-detail-before-after.png`
- Contribute and Auth (after only):
  - `05-contribute-draft-after.png` — draft strip «المسودة محفوظة على هذا الجهاز» with the «مسح المسودة» action.
  - `06-auth-after.png` — soft card without the hard border.
- Map (after only; the map was blank earlier, tiles load now):
  - `07-map-after.png`, `07-map-after-dark.png` — info-only selected place card, «عرض التفاصيل» + «الاتجاهات» buttons, soft card shell.

Round 1 started as the Home sample and, after approval, moved to every screen
with the same rules (see `docs/DESIGN.md`, "UI polish round 1 — rollout").

## round-2 — lean pass (2026-12-24, branch `feat/ui-polish-round-2`)

All images: emulator API 36, demo mode, light theme.

- Auth (`01-auth-before.png` = round 1, `01-auth-after.png`, `01-auth-before-after.png`):
  feature strip and intro paragraphs removed, one card is the focal point.
- Profile (`02-profile-before.png` = round 1, `02-profile-after.png`, `02-profile-before-after.png`):
  demo-mode row is a full-row toggle with a spoken label, shorter description.
- Filter sheet (`03-filters-before.png` = pre-round-1, `03-filters-after.png`, `03-filters-before-after.png`):
  subtitle removed, «متاح الآن» row is a full-row toggle.

## round-3 — Home banner and chip rows (2026-12-24, branch `feat/ui-polish-round-3`)

All images: emulator API 36, demo mode, light theme.

- `01-home-after.png` — banner with one sentence, plain metric numbers, rows of visible filter chips.
- `02-filter-after.png` — filter sheet with the area dropdown; `03-filter-area-menu.png` — the open area menu with «كل المناطق».
- `04-favorites-after.png` — category chips wrap and stay visible.


## round-4 — dark design system, compact chips, login priority (2026-12-25, branch `feat/ui-polish-round-4`)

The first three files are dark; the rest name their theme.

- Dark Home: `01-home-before-dark.png` (phone before), `02-home-after-dark-phone.png` (phone after), `04-home-after-dark.png` (emulator demo, same data as the light shot), `03-home-after-light.png` (emulator demo light).
- Login: `05-login-online-light.png` (fresh install, server reachable: no demo suggestion), `06-login-offline-hint-light.png` (airplane mode: one offline hint with «تجربة محلية»), `08-demo-card-light.png` (after tapping the hint), `07-login-before-dark.png` (phone dark before).
- Dark after on other screens: `09-favorites-after-dark.png`, `10-profile-after-dark.png`, `11-filter-after-dark.png`.


## round-5 — contributions state, draft handling, primary depth (2026-12-25, branch `feat/ui-polish-round-5`)

- `01-profile-pills-light.png` — demo Profile with the new tinted status pills (منشور / قيد المراجعة) and colored kind icons.
- `02-contribute-inline-errors.png` — submitting an empty form shows the error under the name field (red label, tinted field).
- `03-contribute-draft-saved.png` — saved strip «المسودة محفوظة تلقائياً على هذا الجهاز» + «مسح المسودة».
- `04-contribute-draft-restored.png` — «تم استرجاع المسودة» banner after reopening the screen.
- `05-contribute-clear-dialog.png` — confirmation dialog before wiping the draft.
- `06-home-panel-dark-phone.png` — phone dark Home with the two-step teal panel and the faint arc watermark.

## round-6 — borderless secondary actions and fields (2026-12-28)

Current-state captures on emulator API 36, demo mode, after the fix:

- `01-login-dark.png`, `02-login-light.png` — login fields are filled and borderless in both themes.
- `03-map-secondary-light.png` — map selected card: primary «عرض التفاصيل» and borderless tonal «الاتجاهات».
- `04-map-dark.png` — dark map: no «تفاصيل الخريطة» chip (no detailed dark style), «المحافظات» at the top-end corner, governorate tints on.
- `05-status-sheet-light.png` — borderless seat +/− controls and note field; status tiles keep a border only when selected.
