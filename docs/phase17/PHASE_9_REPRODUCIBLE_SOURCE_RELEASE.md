# Phase 9 — Reproducible Android Source Release

Release: Android `0.30.0-phase9` (`versionCode 30`)  
Application ID: `com.zulfiqaresports.app`  
Minimum Android: API 26  
Compile / target SDK: 37 / 36  
Room schema: 9  
Companion Server: package 1.2.1 / API 1.2.0 / ledger schema 3  
Record synchronization: **Android OFF / Server OFF**

## Goal

Phase 9 makes the Android source handoff repeatable and verifiable. It does not change tournament calculations, the Room database schema, the backup format, the server protocol, or record synchronization behavior.

## Deterministic source packager

`tools/release/package_android_source.py` creates the source ZIP from the Android project folder. The packager:

- sorts archive paths and uses a fixed ZIP timestamp (`1980-01-01 00:00:00`) so the same source tree creates the same ZIP bytes in the same Python/zlib environment;
- preserves the Unix executable permission on `gradlew`;
- excludes VCS/IDE metadata, build output, Gradle/Python caches, `local.properties`, environment/secret files, signing keys, runtime databases, logs and project scratch files;
- rejects symlinks, unsafe paths and duplicate ZIP members;
- CRC-checks the source archive and the exact bundled Server ZIP;
- verifies the Server ZIP byte count and SHA-256 against `server-package.json`.

The packager writes three deliverables:

- `ZULFIQAR-E-SPORTS-PHASE-9-SOURCE.zip` — Android source project with Server ZIP embedded in app assets;
- `ZULFIQAR-E-SPORTS-PHASE-9-SOURCE.sha256` — archive digest;
- `ZULFIQAR-E-SPORTS-PHASE-9-SOURCE.manifest.json` — release identity, file count, archive size/hash and embedded Server metadata.

No separate Server source ZIP is required for the user handoff. The Server ZIP remains inside `app/src/main/assets/server/` and is exportable from the installed app through Settings → Server Management.

## CI changes

The GitHub Actions workflow has four independent jobs:

1. **source-package** — runs the complete source-validation suite, creates the deterministic source ZIP, verifies it, and uploads the ZIP plus checksum/manifest sidecars.
2. **android** — configures JDK 17 and Android SDK, runs the source checks and JVM unit tests, assembles a debug APK, validates compiled `applicationId` / `versionName` / `versionCode`, compares the APK's embedded Server ZIP and manifest byte-for-byte with source assets, and runs API 36 emulator instrumentation tests.
3. **android-minimum-api** — runs the same instrumentation suite on API 26, the declared minimum Android version.
4. **bundled-server** — safely extracts the exact Server ZIP inside the app, installs its declared backend requirements, runs the full native pytest suite, and uploads JUnit XML evidence.

The Android build job also uploads JVM unit-test reports and records the JDK, Gradle and installed Android SDK packages used for the build. APK and emulator artifacts are retained separately.

## Validation commands

```bash
python -m pip install pillow
bash tools/validation/run_android_checks.sh
python tools/release/package_android_source.py \
  --output /tmp/ZULFIQAR-E-SPORTS-PHASE-9-SOURCE.zip
```

The packager verifies its own output and writes the checksum and manifest sidecars next to the ZIP.

## Scope and safety boundaries

- No Room migration was required; Room schema remains 9.
- The embedded Server package remains 1.2.1 (API 1.2.0); Server ledger and security schema remain 3.
- Both record-sync release gates remain OFF. Owner-approved devices do not gain record push/pull capability in this phase.
- App local data remains the source of truth. No remote record synchronization was enabled.
- Source ZIP generation and static validation do not prove a successful Gradle build, generated APK, emulator runtime, hosted deployment or physical-device behavior.

See `VALIDATION_REPORT.md` for the exact results and remaining verification gaps.
