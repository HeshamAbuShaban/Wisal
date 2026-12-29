# GitHub 
guide — branches, APKs, releases and changes

Public repo: https://github.com/HeshamAbuShaban/Wisal (default branch `main`). Remote uses HTTPS; the token is never committed or put in the remote URL.

Release: https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.1 (latest, 4 debug APKs + `SHA256SUMS.txt`, published 2026-12-29 from the latest `main` code). Older: https://github.com/HeshamAbuShaban/Wisal/releases/tag/v1.0.0 (2026-12-25).

This file explains how the Wisal Android repository is kept on GitHub: which
branches exist, how an APK is built and signed, how a release is published, and
how changes are recorded. It is written for the repository owner and for anyone
who helps with the Android client.

The project lives at `ps.wisal.app` (Kotlin + Jetpack Compose). The backend and
the admin dashboard are separate and are not part of this repository.

---

## 1. Branches

| Branch | Role |
|---|---|
| `main` | The current working line and the active app state. It holds the docs, the screenshots and all five UI polish rounds (merged 2026-12-25). Build from `main`. |
| `legacy` | A frozen copy of `main` at commit `6719f99` (before UI polish round 1). Kept so the earlier effort stays visible and can be compared or restored. Do not build from it. |
| `feat/ui-polish-round-1` | UI polish round 1 + the map/offline follow-up. Merged into `main`; kept as history. |
| `feat/ui-polish-round-2` | Lean pass (Auth, Profile, inputs, Detail loading, TalkBack label fixes). Merged into `main`; kept as history. |
| `feat/ui-polish-round-3` | Home banner and wrapping chip rows, filter sheet area picker. Merged into `main`; kept as history. |

Rules:

- `legacy` is a snapshot. Do not commit to it. If it must be restored:
  `git checkout legacy -- .` on a new branch.
- Feature work goes on a branch such as `feat/<short-name>` or
  `fix/<short-name>`, then merges into `main` when accepted.
- `main` must always build and pass the unit tests.
- Merge locally first. Pushing is a separate, deliberate step.

Typical flow:

```bash
git checkout main
git checkout -b feat/my-change
# edit, build, test
git add -A
git commit -m "feat: short description of why"
./gradlew testDebugUnitTest assembleDebug
# after review:
git checkout main
git merge --no-ff feat/my-change
```

---

## 2. What is in Git and what never is

Committed: source, Gradle files, `docs/`, `CHANGELOG.md`, screenshots in
`docs/screenshots/` and `docs/showcase/`.

Never committed (already in `.gitignore`):

- `local.properties` (contains `sdk.dir`, and may contain signing passwords)
- `*.jks`, `*.keystore`, `keystore.properties`, `secrets.properties`, `.env*`
- `app/build/`, `build/`, `.gradle/`, `.kotlin/`
- `*.log`, `captures/`
- any token, password, session file or test account

The app's API base URL and demo flag are build settings, not secrets:
`WISAL_API_BASE_URL` and `WISAL_DEMO_MODE`. They are safe to keep in
`local.properties` or pass on the command line.

If a key or token is ever committed: remove it from the code, rotate it, and
tell the team. Removing the file in a new commit does not remove it from
history.

---

## 3. Commit style

Format: `<type>: <imperative summary>` — say what changed and why, in one line
under about 72 characters.

Types used in this repository: `feat`, `fix`, `docs`, `test`, `chore`.

Examples from the history:

- `feat: queue place suggestions and reports offline, save suggestion drafts, and split APKs per ABI`
- `fix: lift dark-mode surfaces and warm text while keeping AA contrast`
- `docs: record the v1.0.0 verification round, refresh screenshots, and update the portfolio`
- `test: extend the instrumented smoke test to search, filters, sheets and contribute`

Commit as the repository owner only:

```bash
git config user.name "hesham"
git config user.email "HeshamAbuShaban.developer@gmail.com"
```

Use the message body for details (what the change does, what was tested, what
was not). Do not put tool names or generated-by footers in commits.

---

## 4. Build APKs locally

Requirements: JDK 17, Android SDK with platform 36, and
`sdk.dir=/path/to/Android/Sdk` in `local.properties` (or `ANDROID_HOME`).

### Debug APK (debug signed, installs on any device)

```bash
./gradlew testDebugUnitTest assembleDebug
```

Output: `app/build/outputs/apk/debug/`. The build splits APKs per CPU
architecture, so you get four files:

| File | Use |
|---|---|
| `app-arm64-v8a-debug.apk` | most phones (≈26 MB) |
| `app-armeabi-v7a-debug.apk` | older 32-bit phones (≈23 MB) |
| `app-x86_64-debug.apk` | x86_64 emulators (≈26 MB) |
| `app-x86-debug.apk` | old x86 emulators |

Install

```bash
adb install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk   # phone
adb install -r app/build/outputs/apk/debug/app-x86_64-debug.apk      # emulator
```

Check the phone CPU first when unsure:
`adb shell getprop ro.product.cpu.abi`.

Debug builds start on the real login by default. To build a debug APK that
starts straight on the demo card (demos, smoke tests):

```bash
./gradlew assembleDebug -PWISAL_DEMO_MODE=true
```

### Release APK (R8 minified, shrunk, per ABI)

```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/`. Without signing keys the files are
`app-<abi>-release-unsigned.apk` (arm64 ≈14 MB). R8 minification and resource
shrinking are on, so this build also checks that the ProGuard rules are right.

### Release signing

The build reads four values from Gradle properties, `local.properties`, or the
environment. When all four exist, the release APK is signed; when any is
missing, the build still succeeds with an unsigned APK.

```properties
WISAL_RELEASE_STORE_FILE=/absolute/path/to/wisal-release.jks
WISAL_RELEASE_STORE_PASSWORD=…
WISAL_RELEASE_KEY_ALIAS=wisal
WISAL_RELEASE_KEY_PASSWORD=…
```

Create the keystore once and keep it outside the repository (and back it up —
losing it means you can never update the app under the same signature):

```bash
keytool -genkeypair -v -keystore ~/keys/wisal-release.jks -alias wisal \
  -keyalg RSA -keysize 2048 -validity 10000
```

Build with keys from the environment (CI-friendly):

```bash
export WISAL_RELEASE_STORE_FILE=/path/to/wisal-release.jks
export WISAL_RELEASE_STORE_PASSWORD='…'
export WISAL_RELEASE_KEY_ALIAS=wisal
export WISAL_RELEASE_KEY_PASSWORD='…'
./gradlew clean assembleRelease
```

Verify the signature and print checksums:

```bash
# path to apksigner depends on your SDK build-tools version
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs \
  app/build/outputs/apk/release/app-arm64-v8a-release.apk

cd app/build/outputs/apk/release
sha256sum app-*-release.apk > SHA256SUMS.txt
```

Never commit `SHA256SUMS.txt` from a local build; attach it to the release
instead (section 6).

### Checks before a commit or merge

```bash
./gradlew testDebugUnitTest assembleDebug     # unit tests + debug build (~3 min)
# optional, needs an emulator or device:
./gradlew connectedDebugAndroidTest           # instrumented smoke tests
```

Current baseline: 164 unit tests in 33 files, all passing.

---

## 5. GitHub Actions (continuous integration)

`.github/workflows/android.yml` runs on every push (`main`, `feat/**`, `fix/**`),
pull request to `main`, and `v*` tags, in two jobs:

1. **build** — JDK 17, Android SDK, `testDebugUnitTest assembleDebug`. The build
   splits APKs per CPU (`splits.abi`: arm64-v8a, armeabi-v7a, x86, x86_64), so
   it produces one installable debug APK per CPU. The four APKs are uploaded as
   the `wisal-debug-apks` artifact (14 days).
2. **release** (only `main` and `v*` tags) — downloads those same four APKs,
   writes `SHA256SUMS.txt`, and on a `v*` tag publishes the GitHub Release.

CI builds one variant only (debug). That is the APK that installs without a
keystore, it needs no repository secrets, and it keeps the runner time short.
A signed release build stays a local, optional step (`docs/GITHUB.md` §4) for
when a keystore exists.

Note: the workflow file was updated locally on 2026-12-25 and has not run on
GitHub yet. The first push is a good moment to check the Actions tab and fix
anything the runner reports.

---

## 6. Publishing a release on GitHub

Version values live in `app/build.gradle.kts`:

```kotlin
versionCode = 2          // integer, always +1 per release
versionName = "1.0.0"    // shown to users
```

Steps:

1. Update `CHANGELOG.md`: move the `Unreleased` items under a new
   `## <version> — <date>` heading.
2. Bump `versionCode` (always) and `versionName` (when the version changes).
3. Verify: `./gradlew testDebugUnitTest assembleDebug assembleRelease`.
4. Commit:

   ```bash
   git add -A
   git commit -m "chore: release 1.1.0"
   ```

5. Tag and push (only when you decide to publish):

   ```bash
   git tag -a v1.1.0 -m "Wisal Android 1.1.0"
   git push origin main
   git push origin v1.1.0
   ```

6. Pushing a `v*` tag makes the CI "Publish GitHub Release" step create the
   release itself: title `Wisal <tag> — APKs per phone CPU`, a short table
   that says which APK fits which phone, and the four per-ABI debug APKs
   (`app-<abi>-debug.apk`) plus `SHA256SUMS.txt` as assets. Open Releases on
   GitHub to check that all four APKs appear.
7. Those debug APKs install as-is (debug key) and are the ones to hand out.
   An unsigned release APK will not install, so CI does not publish one.
8. To edit the notes or set «Latest release», open the release on GitHub and
   edit it after the workflow finishes.

Release notes should state: what is new, what is fixed, which APK to install
for which phone, and any known gap (for example: unsigned, or test version).

---

## 7. Issues and pull requests

- One issue per problem. A useful issue has: what happened, what you expected,
  steps to reproduce, app version, Android version and device.
- A pull request should say: what changed, why, how it was tested, and attach a
  screenshot for UI changes. Keep it focused on one topic.
- Do not merge a PR that fails `testDebugUnitTest`.
- Do not force-push `main` or `legacy`.

---

## 8. Screenshots and documentation changes

- `docs/screenshots/` holds the 14 main screens (light + dark, on emulator
  API 36). Refresh them when the UI changes and mention the date in
  `docs/DESIGN.md`.
- `docs/showcase/round-1/` holds the before/after images for UI polish round 1
  (on `feat/ui-polish-round-1`).
- `docs/DESIGN.md` = visual rules; `docs/ARCHITECTURE.md` = code structure;
  `docs/API.md` = backend contract; `CHANGELOG.md` = user-visible changes.

---

## 9. Quick reference

| Task | Command |
|---|---|
| Unit tests + debug build | `./gradlew testDebugUnitTest assembleDebug` |
| Instrumented smoke tests (demo card) | `./gradlew connectedDebugAndroidTest -PWISAL_DEMO_MODE=true` |
| Release build (unsigned or signed) | `./gradlew assembleRelease` |
| Build starting on the demo card | `./gradlew assembleDebug -PWISAL_DEMO_MODE=true` |
| Install on phone | `adb install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` |
| Install on emulator | `adb install -r app/build/outputs/apk/debug/app-x86_64-debug.apk` |
| Verify a signature | `apksigner verify --print-certs <apk>` |
| Release checksums | `sha256sum app-*-release.apk > SHA256SUMS.txt` |

Useful adb commands while testing:

```bash
adb shell pm clear ps.wisal.app          # reset demo state (back to login screen)
adb logcat -s Wisal                      # app logs (if tagged)
adb shell uiautomator dump /sdcard/ui.xml  # accessibility tree of the current screen
```
