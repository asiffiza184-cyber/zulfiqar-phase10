# ZULFIQAR E SPORTS — Android App Source

This is the **complete Android application source project**. The companion Python server source archive is bundled inside `app/src/main/assets/server/` and can be exported from the installed app through **Settings → Server Management → Download Server ZIP**. The final source delivery therefore needs only this Android source ZIP; no separate server download is required.

## Project facts

- Application ID: `com.zulfiqaresports.app`
- Version: `0.31.0-major-scoring` (`versionCode 31`)
- Language/UI: Kotlin, Jetpack Compose, Material 3
- Local persistence: Room / SQLite, schema version 12
- Companion server package: `1.3.0` (API `1.3.0`); sync ledger schema `3`, admin-security schema `3`
- Minimum Android: API 26 (Android 8.0+)
- Compile SDK: 37; target SDK: 36
- Build toolchain: JDK 17, Android Gradle Plugin 9.3.1, Gradle 9.7.0

## Build in Android Studio

1. Extract this ZIP completely.
2. Open the **`ZULFIQAR-E-SPORTS-ANDROID` folder itself** in Android Studio (the folder containing `settings.gradle.kts`). Do not open only `app/`.
3. Install JDK 17 and Android SDK Platform 37 / Build Tools 36.0.0 when Android Studio prompts.
4. Allow Gradle to download the configured Gradle distribution and dependencies.
5. Use **Build → Make Project**, then run the app on an Android 8.0+ device or emulator.

### Command-line build

Linux/macOS/supported shell with JDK and Android SDK:

```bash
bash tools/release/check_android_build_environment.py --root . --require-build --json build/local-build-preflight.json
bash tools/release/build_debug_apk.sh
```

If extraction removed executable permission, run `chmod +x gradlew` once. On Windows:

```bat
gradlew.bat :app:testDebugUnitTest
gradlew.bat :app:assembleDebug
```

The debug APK, after a successful build, is written to `app/build/outputs/apk/debug/app-debug.apk`. The shared build helper also writes the APK SHA-256 sidecar and machine-readable verification report. This source delivery does **not** include a prebuilt APK.

## Validation checks

Python 3.10+ and Pillow are used for the included source/asset checks:

```bash
python -m pip install pillow
bash tools/validation/run_android_checks.sh
```

Android unit tests are in `app/src/test/`. Run them with `./gradlew :app:testDebugUnitTest` after Gradle sync.

## Stabilization completed

- Android 15+ edge-to-edge system-bar handling and keyboard-safe content insets.
- All 27 declared navigation destinations are checked for a UI route.
- Compose labels are kept at or above the documented 11sp readability floor.
- Player registration fields in the slot dialog survive Activity recreation.
- Official owner-supplied ZFQ artwork and canonical transparent 1536px emblem are retained; small UI placements use a lossless 512px WebP derivative, while PNG/PDF reports keep the full-resolution master. Density-specific launcher icons are retained and checked.
- Gradle wrapper executable permission is preserved in this ZIP.
- Source packager excludes scratch files (`app coding*`, `app txt*`, `app fazol txt*`), caches, local data, signing material and secrets.

The initial audit found 23 destinations. The navigation rebuild added dedicated destinations for new workflows; the current 27 destinations are checked for route coverage. Reusable components are shared while BR, CS and Lone Wolf workflows keep separate result handling.

## Tournament modes currently implemented

- **BR Solo:** existing 48-player elimination points + individual kills +2 Booyah bonus.
- **BR Duo:** 24 teams × 2 players; team placement points 24→1, member kills aggregated, one +2 Booyah team bonus.
- **BR Squad:** 12 teams × 4 players; team placement points 12→1, member kills aggregated, one +2 Booyah team bonus.
- **CS:** 1v1, 2v2, 3v3 and 4v4; two teams, with the Booyah-selected team recorded as winner and no BR points.
- **Lone Wolf:** 1v1 and 2v2; two teams, with the winner manually selected by the tournament admin. This is a provisional winner workflow because a different Lone Wolf scoring rule has not been specified. No BR points or CS Booyah flag are applied.

The Room schema 12 team/player-slot model is reused for CS and Lone Wolf; no new database migration is needed for these modes. BR Solo remains the only record mode currently supported by remote record synchronization. BR Duo/Squad, CS and Lone Wolf records stay local and are covered by encrypted portable backup/restore.

## Offline and Personal Server behavior

- Room/SQLite on the device remains the app's local source of truth.
- Server package export is available from Settings → Server Management. The bundled ZIP is SHA-256 verified before it is written to the user-selected destination.
- Server health/contract checking and administrator sign-in are manual Settings actions.
- Player/record push-pull and background record synchronization are **intentionally disabled by both the Android and server release gates**. Even an Owner-approved installation receives `503 RECORD_SYNC_DISABLED` from server record-sync endpoints. Server sign-in and device approval are not record synchronization.
- The Termux server launcher remains loopback-only (`127.0.0.1`). The bundled server also includes a separate hosted Docker/direct-TLS deployment profile with HTTPS enforcement, trusted proxy validation and persistent storage requirements.
- Portable `.zfqbackup` exports are encrypted. The live local SQLite database is **not SQLCipher-encrypted at rest**; keep the device protected and backups private.

## Bundled server package

- Archive: `app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip`
- Package version: `1.3.0` (API `1.3.0`)
- Integrity metadata: `app/src/main/assets/server/server-package.json`
- Export action verifies the embedded archive size and SHA-256 before creating the selected document.
- The app does not silently start, install or expose the server. Export is a user-initiated file operation.

## Documentation

- `docs/phase4/SCREEN_INVENTORY.md` — current screens and navigation inventory.
- `docs/phase4/UI_UX_REDESIGN.md` — design system and UI rules.
- `docs/phase5/` — data-integrity and migration fixes.
- `docs/phase6/` — CSV and bulk-statistics behavior.
- `docs/phase7/` and `docs/phase8/` — earlier backup/security requirements and test matrix.
- `docs/phase15/` — Phase 7 emulator CI baseline.
- `docs/phase16/` — Phase 8 backup-runtime coverage and minimum-API CI.
- `docs/phase17/` — Phase 9 reproducible source packaging and CI provenance.
- `docs/phase18/` — major scoring replacement, legacy-data preservation and report contract.
- `docs/phase9/` — settings redesign and integration notes.
- `docs/server/` — Android-to-server contract and current connection boundary.
- `docs/ui-overhaul/PHASE_1_SOURCE_AUDIT.md` through `PHASE_7_LONE_WOLF.md` — UI, routes, BR/CS/Lone Wolf mode implementation and validation reports.

## Verification boundary

Phase 10 includes source-level validation and a deterministic source-packaging tool. The package verifier checks archive CRC, duplicate/path safety, sorted fixed timestamps, Gradle wrapper execute permission, and the embedded Server ZIP checksum/manifest. The included CI workflow also configures Android unit tests, API 26/API 27/API 36 emulator tests, the native bundled-Server pytest suite, APK identity verification, and source-package provenance artifacts.

In this preparation environment, only JDK 21 is installed; JDK 17, Android SDK Platform 37 and Build Tools are unavailable. The Gradle 9.7.0 distribution is not cached and network DNS cannot resolve its host. `aiosqlite` is also unavailable locally. Therefore **no successful Android Gradle build, generated APK, hosted CI run, emulator run, full native async Server pytest run, or physical-device test is claimed**. Source checks and deterministic packaging results are reported separately in `docs/phase17/VALIDATION_REPORT.md`.


## Phase 2 — hosted server connection and monitoring

The Phase 2 server bundle first introduced the provider-neutral hosted deployment profile (`backend/run_hosted.py`), Docker hardening, persistent-volume checks, HTTPS reverse-proxy/direct-TLS support, readiness checks, a one-time Owner bootstrap helper, and authenticated server monitoring. The current bundled package is v1.3.0 (API 1.3.0); it retains hosted deployment and Phase 3 installation authorization, and adds the Phase 4 ledger integrity migration.

## Integration Phase 4 — sync-ledger integrity

The companion server's SQLite sync journal now migrates from schema 2 to 3. This repairs an existing-entity UPSERT trigger so a player or record can advance beyond its first version without weakening the one-step version-chain checks. The migration preserves existing journal rows and is covered by a regression test. Immediate refresh-token rotation also advances the access-session expiry monotonically.

The app remains offline-first. Record synchronization is still disabled by both release gates; this maintenance release does not upload player or match data. See `docs/phase12/PHASE_4_SYNC_LEDGER_INTEGRITY.md` and `docs/phase12/PHASE_4_VALIDATION_REPORT.md`.

## Verification boundary

The Phase 6 local source-validation runner completed **203/203 checks and test cases**. Native `aiosqlite` could not be installed in this preparation environment because package retrieval was unavailable, so the full asynchronous backend suite is not claimed locally. The Android Gradle/KSP build and APK are also not claimed locally because this environment lacks JDK 17 and the Android SDK. The integrated CI workflow must complete successfully to provide that evidence; emulator, physical-device and live-host tests remain separate.

The app supports HTTPS domain handshake and secure admin sign-in. Server Monitoring reports uptime, database health/size, journal cursor and optional provider queue status. Record synchronization remains disabled by the release gate; no player/match data is uploaded by this phase.

See the bundled server package `DEPLOYMENT.md` for hosted deployment requirements. A hosting provider must support persistent storage and either publish trusted proxy IP/CIDR ranges or allow mounted direct-TLS certificate files.


## Phase 3 — owner-approved installation security

- Each app installation receives a random ID; it is not derived from the Android hardware ID.
- A separate 32-byte random device token is generated locally and protected using Android Keystore-backed storage.
- The server stores only the SHA-256 token hash. A device starts `PENDING`; only the Owner can approve or revoke it.
- Sync push, pull and conflict-snapshot requests require both the administrator session and the approved installation token.
- The Android and server release gates both remain OFF. This phase does not upload or download player/match records.
- The server security database migrates to schema 3 while preserving existing administrator/session data.

See `docs/phase11/PHASE_3_DEVICE_AUTHORIZATION.md` and its validation report for exact scope and limitations.


## Phase 5 — integrated release CI

- The Android release workflow builds the app with JDK 17, runs Android unit tests, and assembles the debug APK.
- A second CI job extracts the exact companion-server ZIP embedded in the Android assets, installs its declared backend requirements (including native `aiosqlite`), then runs the complete server pytest suite. This tests the server source that is actually shipped by the app rather than a separate working copy.
- CI checks remain separate from runtime behavior. Android Room schema is 12, server ledger schema stays at 3, and both Android/server record-sync release gates remain OFF.
- This source handoff still does not include a prebuilt APK. The CI workflow must execute successfully before an APK build is described as verified.

See `docs/phase13/PHASE_5_INTEGRATED_RELEASE_CI.md` for the pipeline and verification boundary.


## Phase 6 — built APK and embedded-server verification

- Android release identity in Phase 6 was `0.27.0-phase6` / versionCode `27`; the companion server remained package `1.3.0` / API `1.3.0`.
- After `:app:assembleDebug`, CI validates APK ZIP integrity, checks the compiled package/version metadata with Android `aapt`, requires the DEX entry, checks the source server package against its manifest, and compares the APK's embedded server ZIP and manifest byte-for-byte with the Android source assets.
- CI writes an APK SHA-256 sidecar and a machine-readable verification JSON beside the APK, then uploads all three files as one artifact.
- A dedicated standard-library regression suite covers valid APKs, missing entries, duplicate entries and tampered embedded archives.
- The release verifier proves artifact integrity and package identity only. It does not prove runtime behavior on an emulator or physical device.
- Android and server record-sync release gates remain OFF; no player or match records are exchanged.

See `docs/phase14/PHASE_6_RELEASE_ARTIFACT_VERIFICATION.md` for details and limitations.


## Phase 7 — Android emulator and native Server verification

The Android CI pipeline now boots an API 36 Google APIs emulator after building and verifying the debug APK. Three Compose instrumentation smoke tests exercise Home launch and the primary record workflow, the Settings entry points for server/local data/backup, and the local database screen. The Home test also checks that Android `FLAG_SECURE` is active.

The bundled-server CI job installs the dependencies declared by the exact Server ZIP embedded in the app, runs its native pytest suite, and uploads a JUnit XML report for inspection. Emulator test reports are also retained as a separate artifact. These are CI capabilities; until a GitHub Actions run completes successfully, they are not claimed as executed results.

Current Android release: `0.31.0-major-scoring` / versionCode `31`. The companion Server remains package `1.3.0` / API `1.3.0`; Room schema is `12`. Both record-sync release gates remain OFF.


## Phase 8 — backup runtime and minimum-API verification

- Added Android instrumentation coverage for portable AES-GCM backup round trips, wrong-passphrase rejection, ciphertext tamper detection, unsafe archive-path rejection and passphrase-buffer clearing.
- Added Android Keystore checks for install-bound automatic-backup passphrase wrapping, plus automatic snapshot pending/commit visibility and seven-file retention behavior.
- Expanded the Backup & Restore UI smoke test to confirm the app explains install-bound automatic snapshots, portable recovery and the live SQLite encryption limitation.
- CI retains the API 36 emulator job and adds an API 26 emulator job (the declared minimum Android version) running the same instrumentation suite.
- This source archive contains the test implementation and workflow configuration, not proof that the hosted emulator jobs have already run. See `docs/phase16/VALIDATION_REPORT.md` for the evidence boundary.

Room schema is 12; Server package/API are 1.3.0/1.3.0. Android and Server record-sync release gates remain OFF.


## Phase 9 — reproducible source release and CI evidence

- Android release identity is `0.31.0-major-scoring` / versionCode `31`; Room is schema `12`, and the companion Server remains package `1.3.0` / API `1.3.0`.
- `tools/release/package_android_source.py` creates a sorted ZIP with fixed timestamps, preserves the Gradle wrapper executable bit, verifies archive CRC/path/duplicate safety, and validates the exact bundled Server ZIP against its size/SHA manifest.
- The packager writes a `.sha256` checksum and `.manifest.json` provenance sidecar containing the app identity, source file count and embedded Server hash.
- CI has a dedicated source-package job that runs the entire source validation suite, creates and verifies the source ZIP, and uploads the ZIP plus both sidecars as a separate artifact.
- Android CI retains API 36 and API 26 emulator jobs, uploads Android unit-test reports, records JDK/Gradle/SDK toolchain details, and verifies the generated APK and exact embedded Server assets. The native Server job installs the dependencies declared by the bundled package and emits JUnit evidence.
- These are configured CI capabilities. Until a hosted workflow run is available, they are not evidence that an APK was built or that emulator/native runtime tests passed.
- Both Android and Server record-sync release gates remain OFF. No player or match data is synchronized in this release.

See `docs/phase17/PHASE_9_REPRODUCIBLE_SOURCE_RELEASE.md` and `docs/phase17/VALIDATION_REPORT.md` for the exact validation boundary.


## Major scoring update — 0.31.0

New records use scoring version 2: elimination number 48 earns 1 placement point, number 47 earns 2, down to number 1 earning 48; each kill adds 1 point; the single Booyah winner at elimination number 1 receives +2. The app calculates all component and total points automatically. Rankings sort by total points and exact score ties share rank.

Historical records migrated from schema 9 are marked scoring version 1 and are preserved as read-only historical results. Their old source fields and backup representation remain available for recovery, but the current workflow, player statistics, CSV import/export, and new PNG/PDF reports use the new scoring model only. Room schema 9→10 adds `scoring_version` and nullable `elimination_number` without deleting legacy rows.

The current Server bundle is package/API 1.3.0 with data contract v3. Contract v3 carries `scoringVersion` and `eliminationNumber`; old nullable payload fields remain solely for historical compatibility. Both app/server record-sync gates are OFF.
