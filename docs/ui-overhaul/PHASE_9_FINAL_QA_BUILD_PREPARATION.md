# Phase 9 — Final QA & Build Preparation

## Scope

Final source-level QA for the existing BR, CS, and Lone Wolf workflows. This phase does not add tournament modes or change scoring behavior. The existing app identity remains `0.31.0-major-scoring` (versionCode 31), and Room remains schema 12.

## Source and project identity

- Input source: Phase 8 source archive.
- Input SHA-256 was checked against `ZULFIQAR-E-SPORTS-PHASE-8-SOURCE.sha256` before extraction.
- The source archive passed `unzip -t` without CRC errors.
- Extracted project inventory: 313 files and 119 directories before adding this Phase 9 evidence.
- Kotlin source files: 146.
- Python validation modules: 27.
- Application ID: `com.zulfiqaresports.app`.
- Current version: `0.31.0-major-scoring`, versionCode 31.
- Room schema: 12, with migrations 1→…→12 retained.
- Android configuration: minSdk 26, targetSdk 36, compileSdk 37, Gradle 9.7.0, Android Gradle Plugin 9.3.1, Java/Kotlin toolchain 17.
- Bundled Server package metadata: package/API version 1.3.0; Android and Server record-sync release gates remain disabled.

## QA performed

1. Ran `tools/validation/run_android_checks.sh` from the extracted source.
2. Result: exit code 0; all 27 Python validation modules passed.
3. The runner also detected `kotlinc` and ran the isolated Lone Wolf Kotlin harness: 34 assertions passed.
4. BR Solo scoring contract: 60/60 checks passed.
5. BR Duo/Squad team-slot contract: 17/17 checks passed.
6. BR Duo/Squad scoring, CS, Lone Wolf, database migration/backup, navigation, UI, asset, Feature Management, and release-readiness checks passed in their respective validation modules.
7. Navigation contract confirms every registered destination has a branch and the app retains five root tabs.
8. UI/asset contract confirms no Compose font sizes or line heights below 11sp, the expected brand assets exist, and no empty click handlers were found by the targeted source scan.
9. A source scan found no TODO, FIXME, or NotImplementedError markers in Kotlin source; `placeholder` matches were ordinary input hints.
10. The exact bundled Server ZIP passed CRC and package-manifest SHA/size checks. Python `compileall` passed for the extracted Server `app` and `tests` trees.
11. Source-package tests verify deterministic output, safe exclusions, executable Gradle wrapper metadata, and rejection of unsafe ZIP entries.

## Build environment and limits

### Android build

Attempted:

```bash
./gradlew --no-daemon :app:assembleDebug
```

The Gradle wrapper attempted to download `gradle-9.7.0-bin.zip`, then failed with `java.net.UnknownHostException: services.gradle.org`. `ANDROID_HOME` and `ANDROID_SDK_ROOT` are not configured, and no Android SDK `android.jar` was found in the inspected common toolchain locations. Therefore:

- APK compilation: **not completed**.
- Android unit tests: **not executed locally**.
- Emulator tests and physical-device tests: **not executed locally**.

The repository contains a GitHub Actions workflow that provisions JDK 17, Android SDK platform 37/build tools 36, builds the debug APK, runs unit tests, runs emulator jobs on API 26 and 36, and validates the exact APK and embedded Server. This local phase did not execute that remote workflow; its existence is not evidence of a successful CI run.

### Bundled Server tests

- `python -m compileall -q app tests`: passed.
- Full `python -m pytest -q tests`: collection was blocked because `aiosqlite` is not installed in this environment (`ModuleNotFoundError`).
- The bundled `backend/requirements.txt` declares `aiosqlite>=0.20,<1`; CI installs this requirements file before running pytest. No dependency was silently substituted and no server test pass is claimed locally.

## Compatibility notes

- `minSdk = 26` means Android 8.0 (API 26) is the declared minimum. Android 8.1 (API 27) is above that minimum, but the app has not been run on a physical API 27 device in this phase.
- BR Solo uses its existing 48-player elimination/kills/Booyah scoring model.
- BR Duo/Squad retain the current team placement and individual kills model; their placement scale is still marked provisional in the scoring rules.
- CS and Lone Wolf remain independent from BR scoring.
- Team-mode remote sync stays disabled because the bundled Server contract is not released for team-mode record synchronization. Local encrypted backup/restore remains the supported path.
- No records, schema, scoring rules, Server payloads, or user settings were changed in Phase 9.

## Phase 9 outcome

Source-level QA and deterministic source packaging are complete. A real Android build, Android runtime tests, and the full Server pytest suite remain external-environment gates and must pass before calling the APK release-ready.
