# Phase 8 — Final QA report

Date: 9 December 2026
Release: `0.19.0-offline` (versionCode 19)
Room schema: 9

## Completed in this phase

- Reviewed the cumulative source tree, manifest, Room migrations, backup wiring, runtime initialization, and main navigation.
- Verified active Android app manifest contains no `INTERNET` permission and Android Auto Backup remains disabled.
- Verified Room migrations are present as a continuous 1→9 chain and no destructive migration fallback is configured.
- Corrected toolchain alignment to AGP 9.3.1 / Gradle 9.7.0 / Kotlin 2.4.20 / KSP 2.3.12, based on official compatibility tables.
- Updated release version metadata in Gradle, Settings UI, and root README.
- Expanded `.gitignore` for local environment files, SQLite data, portable backup files, signing material, Python caches, and build outputs.
- Added `tools/validation/final_release_check.py`.
- Added a GitHub Actions workflow for unit tests and debug APK assembly.
- Added a physical-device test matrix.

## Local checks executed

- Final release static validation: **31/31 passed**.
- Migration 7→8 regression tests: **7/7 passed**.
- Migration 8→9 data-preservation contract: **passed**.
- Phase 6 feature contract: **passed**.
- Phase 7 backup/security contract: **28/28 passed**.
- XML parse, manifest, Room migration-chain, offline-source, branding-resource, version-consistency, ignore-rule, and CI-workflow checks are included in `final_release_check.py`.
- Clean ZIP packaging verifies archive integrity and rejects secret, database, signing, build, and cache files.

## Not verified in this workspace

- Gradle wrapper attempted to download Gradle from `services.gradle.org` but DNS resolution failed (`UnknownHostException`).
- Android SDK / platform 37 is not installed in this workspace.
- Therefore Gradle compilation, KSP-generated Room schema, JUnit execution through Gradle, APK install, Android 8.1 compatibility, and live on-device backup/restore are not claimed as passed.
- A clean-source ZIP creator is included at `tools/validation/create_source_zip.py`.
- No SQLCipher encryption was added to the live Room database. The database remains in app-private storage; portable and scheduled backup files are encrypted. Database-at-rest encryption requires a separate tested conversion and recovery migration and remains a known security limitation.

## Release status

Source cleanup, static checks, test scripts, documentation, and CI configuration are packaged. Treat this as a release-candidate source package, not as a verified APK or production-certified build, until the GitHub Actions/Android Studio build and physical-device matrix pass.
