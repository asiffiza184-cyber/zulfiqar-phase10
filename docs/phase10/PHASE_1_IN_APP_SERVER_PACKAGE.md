# ZULFIQAR E SPORTS — New Integration Phase 1

## Baseline

- Android application at initial package phase: `0.22.0-phase1` (`versionCode 22`), superseded by Phase 2 `0.23.0-phase2` (`versionCode 23`).
- Android package: `com.zulfiqaresports.app`.
- Minimum Android: API 26.
- Room schema: 9; existing migrations 1→9 are unchanged.
- Original companion server source package: `1.0.1` (superseded by the Phase 2 bundled package `1.1.0`).

## Phase goal

Create one clean Android source delivery in which the compatible server ZIP is already bundled as an app asset and is downloadable from Settings. The user does not need a second server ZIP alongside the app source delivery. Preserve the offline-first app and all existing player, match, scoring, reporting, backup and privacy behavior.

## Delivered in this phase

1. Embedded `ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip` under `app/src/main/assets/server/`.
2. Added package metadata with version, API/contract version, expected size, SHA-256, and current deployment capability flags.
3. Added a streaming exporter which validates the bundled archive into app cache before copying it to the Android document selected by the user.
4. Added Settings → Server Management → Download Server ZIP.
5. Recorded successful server-package export in the local activity log using an allow-listed metadata set.
6. Updated Settings grouping and current app/server documentation.
7. Added source checks for ZIP integrity, package hash, required files, prohibited secrets/runtime data and UI wiring.
8. Added a lossless 512px WebP UI emblem while preserving the 1536px report master and density-specific launcher icons.

## User flow

1. Open Settings.
2. Open Server Management.
3. Tap Download Server ZIP.
4. Choose a folder/file name in Android's system document picker.
5. The app verifies the bundled package and writes the ZIP to the chosen destination.

The app does not automatically install, launch or expose the server.

## Asset policy

- Preserve the owner-supplied original ZFQ artwork and canonical transparent 1536px emblem.
- Use a lossless 512px transparent WebP derivative for small UI placements to reduce decode memory and resource size.
- Keep the 1536px PNG master for high-resolution PNG/PDF report rendering.
- Keep the existing density-specific launcher icon set.
- Do not add the rejected result stamp or signature monogram.
- Do not include unrelated stock art or transport graphics in the report experience.

## Offline and remote-service boundaries

- Local Room + SQLite remains authoritative.
- The server ZIP is bundled for user export; no separate server ZIP is part of final app delivery.
- The included Termux launcher remains same-device loopback-only.
- Public hosting is added by the separate Phase 2 hosted launcher; see `PHASE_2_HOSTED_SERVER.md`.
- Player/record synchronization and background sync remain disabled. A health check or admin sign-in must not be described as data synchronization.

## Validation

- Android static/regression checks are run through `tools/validation/run_android_checks.sh`.
- Server package source checks are run through `tools/validation/test_server_package_bundle.py`.
- Server Python compile and available backend tests are run independently from the extracted server package.
- A Gradle build and actual Android device/SAF export test must still be completed in an Android SDK-equipped environment before calling this a device-verified release.


## Phase 2 follow-up

The app-bundled server package is upgraded to v1.1.0. It now contains a separate hosted launcher and provider-neutral Docker deployment profile. The local Termux launcher remains loopback-only. Authenticated monitoring is available after server sign-in. Record sync remains gated OFF.
