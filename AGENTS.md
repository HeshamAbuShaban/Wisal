# AGENTS.md — Wisal Android

Instructions for any AI agent working in this repository.

## Mission

Maintain and extend the Android client for **Wisal**, Hisham's field-training mobile track on a team project. The app must remain a credible, honest complement to the web platform: Arabic-first, RTL, offline-tolerant, and clear about community data limits.

## Hard rules

1. **Never submit coursework or forms on Hisham's behalf.** Prepare artifacts; he presses Submit.
2. **Never commit or print secrets.** This includes test accounts, JWTs, `local.properties`, keystores, `.env` files and screenshots containing credentials.
3. **Do not touch the backend, database or admin dashboard.** The Android app consumes the API. Coordinate contract changes with Mohammed (backend) instead of editing server code.
4. **Do not fabricate backend status.** If the database is disconnected, say so and use demo mode. Do not report real-mode flows as tested when they are not.
5. **Keep demo data labeled.** The `DemoBadge` and demo-mode copy must remain visible wherever local data could be mistaken for live community data.
6. **Do not delete user work.** Investigate unfamiliar files before changing them. Only remove obviously temporary artifacts you created.
7. **Preserve the design direction.** Read `docs/DESIGN.md` before restyling. No purple gradients, glassmorphism, emoji labels or generic Material demo looks.
8. **Arabic product copy.** Code identifiers and docs can be English. User-facing strings are Arabic and must read naturally, not translated word-by-word.
9. **No AI/tool trace.** Do not add any attribution or mark of AI tools in this repository: no `Co-Authored-By`, and no mention of Buffy, Freebuff, CodeBuff, OpenCode or any model/tool in code, comments, docs, commit messages or screenshots. Commits stay authored by Hisham only.

## Engineering conventions

- Kotlin + Compose + Material 3. Package `ps.wisal.app`.
- Keep the repository boundary: UI depends on `WisalRepository`, never on `ApiClient` or DTOs directly.
- Keep state in `WisalViewModel`; screens are stateless apart from local form/sheet state.
- Defensive DTOs: every field is nullable, mappers supply Arabic defaults, never crash on missing keys.
- No new dependency without a reason. Current choices: OkHttp + Gson, Coil, Room 2.8.3 (cache only, behind `PlaceCache`), manual navigation.
- `minSdk 24` means use `coreLibraryDesugaring` for `java.time` (already enabled) and avoid APIs above 24 without guards.
- Forced RTL is intentional. Use logical start/end, not left/right.
- Run `./gradlew testDebugUnitTest assembleDebug` before declaring work complete.
- If you change behavior, add or update a unit test.

## Build, verification and tooling (do not break these)

- **Never prefix Gradle commands with `ANDROID_HOME=...`**. The environment and `local.properties` already point at the SDK.
- **Do not use the heavy Android emulator by default.** For UI checks use, in order:
  1. `ANDROID_CLI_APKSIM=1 android apksim -- app/build/outputs/apk/debug/app-x86_64-debug.apk` (light, experimental; no Play services, camera, backgrounding or deep links).
  2. `android preview list` / `android preview render` for Compose `@Preview` functions.
  3. Android CLI on an already-connected device/emulator: `android layout --pretty`, `android screen capture --annotate -o /tmp/shot.png`, `android input tap text=...`.
  4. A full emulator only for flows those cannot cover (camera, Play services, background, deep links). Reuse an emulator that is already running.
- Use the official Android CLI skills when useful: `android skills list`, files under `~/.android/cli/skills/` (start with `devtools/android-cli`, `testing/testing-setup`).
- After a UI change: build + tests + actually run and look at the screen; state clearly what was and was not verified.
- Keep temporary files and screenshots in `/tmp`, never in the repository.
- Do not repeat a failed command blindly; read the error first.

## Useful entry points

| File | Why |
|---|---|
| `README.md` | build and config |
| `START_HERE.md` | current state and next steps |
| `docs/ARCHITECTURE.md` | layers and data flow |
| `docs/API.md` | endpoints and backend caveats |
| `docs/DESIGN.md` | visual system |
| `docs/FIELD_TRAINING_CONTEXT.md` | course constraints |
| `docs/ROADMAP.md` | planned work |

## Definition of done

- Builds and tests pass.
- Demo mode still works without network.
- Real mode fails with a human Arabic error, never a crash.
- Screens remain usable at 360 dp width and with long Arabic text.
- No secrets, no fake data claims, no silent scope expansion.
