# Phase 8 validation report

Release: Android `0.29.0-phase8` (`versionCode 29`)  
Package: `com.zulfiqaresports.app`  
Minimum API: 26  
Room schema: 9  
Companion Server: package 1.2.1 / API 1.2.0 / ledger schema 3

## Completed local verification

| Validation | Result |
|---|---:|
| Full `tools/validation/run_android_checks.sh` suite | **234/234 passed** |
| Phase 8 focused backup/CI assertions | **19/19 passed** |
| Embedded Server standard-library SQLite/contract pytest subset | **13/13 passed** |
| GitHub Actions workflow YAML parse | **Passed — 3 jobs found** |
| Kotlin parser scan of the new/updated instrumentation sources | **No parser/syntax diagnostics** |
| Android source ZIP and embedded Server ZIP integrity | **Passed** |
| Record-sync gate inspection | **Android OFF / Server OFF** |

The 234 runner result combines the repository's static assertions and Python regression test cases across assets, Room migrations, data contracts, backup behavior, APK verification, UI stability, server packaging and release workflow contracts.

## Runtime verification still pending

- No Android Gradle build or APK was produced in this environment. JDK 17 and Android SDK Platform 37 / Build Tools are not installed here; only JDK 21 is available. The Gradle wrapper distribution also is not cached locally.
- The API 36 and API 26 emulator instrumentation workflows are configured but have **not yet run** in GitHub Actions. Therefore the new Android crypto/Keystore/file-store tests are test source, not yet a runtime pass.
- Full native asynchronous backend pytest suite remains pending because `aiosqlite` is unavailable in this environment. The 13 passing server tests are the selected standard-library SQLite/contract subset, not the complete server suite.
- Physical Android 8.1 / modern-device tests, Termux launch, hosted HTTPS and multi-device verification remain pending.

## Safety boundary

Android `RecordSyncGate.ENABLED` remains `false`, and the bundled Server `RECORD_SYNC_RELEASE_ENABLED` remains `False`. No player or match records are sent or received by this phase. The Room database remains schema 9. Portable backup format and the bundled server package are unchanged.
