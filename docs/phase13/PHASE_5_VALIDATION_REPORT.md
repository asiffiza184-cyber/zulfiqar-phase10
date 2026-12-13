# Phase 5 validation report

Release: Android `0.26.0-phase5` (`versionCode 26`)  
Bundled server: package `1.2.1`, API `1.2.0`  
Date: 2026-12-12

## Passed locally

| Check | Result |
|---|---:|
| Android source/migration/asset/contract checks | **183/183 passed** |
| Phase 5 integrated CI contract checks | **16/16 passed** |
| Backend available schema/security/contract subset | **45/45 passed** |
| Embedded Server ZIP CRC | **Passed** |
| Server manifest size/SHA-256 versus embedded ZIP | **Passed** |
| Kotlin server exporter size/SHA-256 constants versus manifest | **Passed** |
| Source ZIP CRC and final SHA-256 | **Passed** |
| Android and server record-sync release gates | **OFF / OFF** |

The Android validation runner includes two seven-case Python unit-test groups; they are reported by `unittest` as `ok`, not as `PASS:` lines. The aggregate is 183 assertions/cases across the full source validation run.

## Phase 5 implementation

- Android release version advanced to `0.26.0-phase5` / versionCode `26`; About, Settings and installation-registration version labels were aligned.
- Android GitHub Actions workflow keeps its JDK 17 / Android SDK source checks, Android unit tests, debug APK assembly and artifact upload.
- Added a separate CI job that extracts and CRC-checks the exact server ZIP embedded in the Android app, rejects path traversal and symlink entries, installs that package's own declared backend requirements, and runs the complete native backend pytest suite with `aiosqlite`.
- Android Room remains schema `9`; server sync ledger remains schema `3`; bundled server remains package `1.2.1` / API `1.2.0`.
- Server source remains bundled inside the Android project. There is no separate server ZIP in this handoff.

## Not verified in this environment

- The complete backend pytest suite using native `aiosqlite` was not run locally because `aiosqlite` is not installed and package retrieval is unavailable in this environment. The new integrated CI job installs the exact server requirements and is designed to run that suite.
- Android Gradle/KSP compile and debug APK assembly were not run locally. This environment has Java 21, no JDK 17 toolchain, no Android SDK/sdmanager, and no cached Gradle 9.7.0 distribution.
- GitHub Actions itself has not been executed from this environment. The workflow is syntactically parsed and statically checked; its first green run is still pending.
- Emulator, physical-device, Termux installation, hosted HTTPS and multi-device sync/recovery tests remain outstanding.

No APK build or native async-test pass is claimed. Both release gates stay OFF, and no player or match records are synchronized by this phase.
