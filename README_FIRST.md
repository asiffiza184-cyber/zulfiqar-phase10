# ZULFIQAR E SPORTS — Multi-Mode Tournament Source 0.31.0

This is the integrated Android source project for ZULFIQAR E SPORTS. The compatible Python companion-server source package is bundled inside the app at `app/src/main/assets/server/` and can be exported from **Settings → Server Management → Download Server ZIP**. A separate server archive is not part of this delivery.


## Current scoring model (0.31.0)

New matches use three inputs only: Kills, Elimination Number and Booyah. The app calculates the points automatically: elimination number 48 earns 1 point, 47 earns 2, continuing to number 1 earning 48; each kill adds 1 point; the single Booyah winner at number 1 receives 2 bonus points. The leaderboard ranks by total points, and exact total-point ties share rank.

To finalize a match, all 48 player slots must be assigned, every elimination number from 1 to 48 must be present exactly once, and one Booyah winner must be set at elimination number 1. New PNG/PDF reports and CSV files use this same scoring model.

Existing records from the old scoring model are preserved as historical and read-only. They are not automatically recalculated because their elimination numbers were never recorded. Room migration 9→10 adds the scoring-version marker and elimination-number column without deleting historical values.

## Tournament modes

- BR: Solo, Duo and Squad. Duo/Squad use team placements and member kills with the BR team calculator.
- CS: 1v1, 2v2, 3v3 and 4v4. The selected Booyah team is the match winner; BR scoring is not used.
- Lone Wolf: 1v1 and 2v2. The admin manually records the winning team; no BR points or CS Booyah bonus is used. This is the current provisional result rule pending any different rule you specify.

CS, Lone Wolf and BR team records are local-first. Remote record synchronization currently supports BR Solo only. Use encrypted portable backups to transfer and recover local tournament data.

## Open and build

1. Extract the ZIP and open the `ZULFIQAR-E-SPORTS-ANDROID` folder itself in Android Studio (the folder containing `settings.gradle.kts`).
2. Use JDK 17 and install Android SDK Platform 37 / Build Tools 36.0.0 when prompted.
3. Allow Gradle to download the configured Gradle 9.7.0 distribution and project dependencies.
4. Run the `app` configuration on an Android 8.0+ device or emulator.

Command-line build (Linux/macOS/Git Bash with JDK 17 and Android SDK configured):

```bash
python tools/release/check_android_build_environment.py --root . --require-build --json build/local-build-preflight.json
bash tools/release/build_debug_apk.sh
```

The build helper runs Android unit tests, assembles the Debug APK, verifies its package/version and the byte-identical bundled Server ZIP, then writes a SHA-256 sidecar. To run instrumentation tests with an emulator/device attached:

```bash
./gradlew :app:connectedDebugAndroidTest
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. This source delivery does not include a prebuilt APK.

## Source validation and packaging

Python 3.10+ and Pillow are used by the included source/asset validation suite:

```bash
python -m pip install pillow
bash tools/validation/run_android_checks.sh
python tools/release/package_android_source.py --output /tmp/ZULFIQAR-E-SPORTS-SOURCE.zip
```

The source packager creates a deterministic ZIP, a `.sha256` checksum and a `.manifest.json` provenance sidecar. It excludes local properties, build/cache output, runtime databases, secret/key files and scratch files; it preserves `gradlew` executable permission and validates the bundled Server asset.

## Phase 10 build and runtime verification

The CI workflow has separate jobs for reproducible Android source packaging, Android build/unit tests/API 36 emulator smoke tests, minimum API 26 emulator tests, and the exact bundled Server's native pytest suite. The Android build job verifies the compiled APK's package/version identity and exact embedded Server bytes. It uploads unit-test and emulator reports, APK verification evidence and JDK/Gradle/SDK toolchain information. The source-package job uploads the Android source ZIP together with SHA-256 and manifest sidecars.

The Android 8.x emulator matrix explicitly runs API 26 (Android 8.0) and API 27 (Android 8.1), alongside the API 36 smoke test. This gives a repeatable CI compatibility check for Android 8.1 devices, but does not replace testing on the user's physical phone.

These workflow jobs are configured in source; they are not proof of a successful hosted CI run until the workflow actually executes. This handoff contains source, not a prebuilt APK.

## Runtime boundaries

- Room/SQLite on the device remains the local source of truth.
- Server source is bundled in the Android app and exported only through the user's document picker.
- Server health checks, admin sign-in and Owner-controlled installation authorization do not transfer player/match records.
- Record push/pull remains explicitly disabled by both Android and Server release gates.
- The Termux launcher remains loopback-only; the hosted profile requires HTTPS/TLS and persistent storage.
- Portable `.zfqbackup` files are encrypted. The live local SQLite database is not SQLCipher-encrypted at rest.

Current Android release: `0.31.0-major-scoring` / versionCode `31`; Room schema `12`; bundled Server package/API `1.3.0` / `1.3.0`.

See `README.md` for full project documentation, `docs/phase18/` for the scoring migration specification, and `docs/phase17/` for reproducible packaging details.

## UI overhaul source audit

The 2026-12-13 Phase 1 source audit and complete current screen inventory are in `docs/ui-overhaul/PHASE_1_SOURCE_AUDIT.md` and `docs/ui-overhaul/FEATURE_AND_ROUTE_INVENTORY.md`. Validation limits are documented in `docs/ui-overhaul/PHASE_1_VALIDATION.md`.
