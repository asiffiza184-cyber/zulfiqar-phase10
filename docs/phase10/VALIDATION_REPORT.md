# ZULFIQAR E SPORTS — Integration Phase 1 Validation

## Delivered scope

- Android source version: `0.22.0-phase1` (`versionCode 22`).
- In-app companion server package: `1.0.1`.
- Room schema remains at version 9; migrations 1→9 are unchanged.
- Server ZIP is bundled under `app/src/main/assets/server/` and exported by the app from Settings → Server Management.
- UI uses the optimized 512px transparent WebP emblem; PNG/PDF report rendering retains the canonical 1536px transparent master.

## Checks completed

The Android source validation suite was run from a clean extraction of the delivered ZIP:

| Check group | Result |
|---|---:|
| Branding and UI/resource checks | 37/37 passed |
| Room migration 7→8 | 7/7 passed |
| Room migration 8→9 | Passed |
| Migration and backup recovery | 7/7 passed |
| Phase 6 contract checks | Passed |
| Backup/security contract | 29/29 passed |
| Bundled server ZIP/export checks | 16/16 passed |
| Android/server contract parity | 4/4 passed |
| UI and asset stability | 20/20 passed |
| Source ZIP CRC and embedded server ZIP CRC | Passed |
| SHA-256 manifest verification | Passed |

Server-source `compileall` completed successfully. The dependency-available hardening, schema and backup subset completed with **19 tests passed**.

## Not verified in this environment

- Android Gradle build: the Gradle wrapper could not download Gradle 9.7.0 because DNS resolution for `services.gradle.org` was unavailable. No APK build success is claimed.
- Physical-device or emulator testing, including the Android system document picker (SAF) export flow, remains to be completed on an Android SDK-equipped device/environment.
- Full server test collection could not run here because the environment did not have the declared `aiosqlite` dependency and package-index DNS was unavailable. The source package declares this dependency in its requirements files.

## Server deployment boundary

The bundled package is the current same-device Termux/loopback profile. It is **not marked public-hosting-ready**. Public domain deployment, production TLS/proxy configuration, remote device pairing and record synchronization remain disabled until the server hardening/deployment phase is completed.

## Integrity

The Android source archive includes the companion server ZIP and its package metadata. It does not include a prebuilt APK, signing keys, local databases, user backups, `.env` secrets, or generated build/cache folders.
