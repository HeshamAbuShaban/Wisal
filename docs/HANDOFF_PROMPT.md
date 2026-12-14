# Handoff Prompt

Copy everything inside the block into a new agent session rooted at this repository.

---

```text
You are picking up the Android client for "Wisal" (وِصال), a community platform for finding workspaces, internet, electricity and charging points in Gaza. Repository: /home/oldbrain_exe/WorkingOn/Wisal. Package: ps.wisal.app.

OWNERSHIP
- This is Hisham's field-training mobile track on a 3-person team project. The web platform belongs to the team; the Android app is a complementary client, not a replacement for the web app or admin dashboard.
- Do not submit any coursework or forms on Hisham's behalf. Prepare artifacts; he clicks Submit.
- Never print, commit, or screenshot credentials, tokens, test accounts, local.properties, or keystores.
- Do not change the backend or database. Coordinate contract changes with Mohammed (backend) through the team.
- Communicate with Hisham in clear, concise Arabic. No motivational speeches, no blame.

READ FIRST, IN ORDER
1. START_HERE.md
2. docs/PROJECT_BRIEF.md
3. docs/ARCHITECTURE.md
4. docs/API.md
5. docs/DESIGN.md
6. docs/FIELD_TRAINING_CONTEXT.md
7. docs/ROADMAP.md
8. AGENTS.md

CURRENT STATE (verified 2026-12-14)
- Kotlin 2.3.21, Compose BOM 2026.06.00, Material 3, AGP 8.13.2, Gradle 8.13, JDK 17, minSdk 24, compile/target 36.
- Demo mode is the default and complete: auth, home/search/filters, schematic map, detail, confirm/update status, reviews, favorites, suggest place, profile, about.
- Real API is wired (OkHttp + Gson, envelope, Bearer, refresh-on-401) but untested because the backend database is disconnected: /api/v1/health = degraded, /api/v1/places = HTTP 500.
- ./gradlew testDebugUnitTest and ./gradlew assembleDebug pass.
- No Room, no real map SDK, no push notifications, no pagination UI, no image upload.
- RTL is forced; IBM Plex Sans Arabic is bundled.

YOUR FIRST TASK
Run the app on an emulator/device, exercise the demo flow, and fix any runtime or layout issues you find. Then capture clean screenshots for the field-training portfolio. Do not add features before the demo flow is visually correct.

THEN, IN PRIORITY ORDER
1. Verify the real API again if it is reachable; test login/list/detail/favorite with the provided accounts (never store them). If it is still down, document it honestly.
2. Add Room caching behind the existing WisalRepository interface so places/favorites survive offline and process death.
3. Add pagination and pull-to-refresh.
4. Improve error/session handling: expired refresh token should clear the session and return to Auth with an Arabic message.
5. Keep the field-training portfolio in mind: every feature must produce evidence (screenshot, test, decision note).

CONVENTIONS
- UI depends on WisalRepository only, never ApiClient/DTOs directly.
- State lives in WisalViewModel; screens are stateless except local form/sheet state.
- DTO fields stay nullable; mappers supply Arabic defaults; never crash on missing keys.
- Arabic UI copy, logical start/end (RTL), no left/right assumptions.
- Calm visual language: sand/paper background, deep teal primary, clay secondary. No purple gradients, glassmorphism, emoji labels or generic Material demo styling.
- Demo data must remain clearly labeled. Never present demo counts as live community activity.
- Run ./gradlew testDebugUnitTest assembleDebug before saying work is complete.
- Add or update a unit test for behavior changes.

BUILD COMMANDS
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew installDebug
adb shell am start -n ps.wisal.app/.MainActivity

DEFINITION OF DONE
- Builds and tests pass.
- Demo flow works offline.
- Real mode fails with a human Arabic message, never a crash.
- Screens usable at 360 dp width with long Arabic text.
- No secrets, no fake backend claims.
- You report exactly what you verified, what you did not, and what remains.
```
