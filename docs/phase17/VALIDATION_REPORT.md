# Phase 9 validation report

Release: Android `0.30.0-phase9` (`versionCode 30`)  
Application ID: `com.zulfiqaresports.app`  
Minimum API: 26  
Room schema: 9  
Companion Server: package 1.2.1 / API 1.2.0 / ledger schema 3  
Record synchronization: **Android OFF / Server OFF**

## Completed local validation

| Validation | Result |
|---|---:|
| Full Android source-validation runner | **266/266 passed** |
| Phase 9 source packager regression tests | **7/7 passed** |
| Phase 9 release-readiness checks | **26/26 passed** |
| Embedded Server selected native-independent pytest suites | **55 passed** |
| Embedded Server Python compile check | **Passed** |
| Source ZIP deterministic repeat test | **Passed — byte-identical outputs** |
| Source ZIP CRC, duplicate/path and required-file checks | **Passed** |
| Embedded Server ZIP size/SHA/CRC checks | **Passed** |
| Gradle wrapper executable permission | **Preserved and verified** |

The 266 source-validation count is the sum of the checks and Python regression cases executed by `tools/validation/run_android_checks.sh`; all listed runner commands completed successfully.

The 55 selected Server tests were run from the exact ZIP embedded in the Android app. They cover Android/server contract parity, SQLite backup maintenance, hosted deployment configuration, ledger schema migrations, early hardening and Pydantic request schemas. They are **not** the complete native asynchronous backend test suite.

## Toolchain review

The source declares Android Gradle Plugin 9.3.1, Gradle 9.7.0 and JDK 17. Official Android compatibility notes list Gradle 9.5.0 and JDK 17 for the AGP 9.3 series; the project's Gradle 9.7.0 wrapper is above that Gradle minimum. This is a configuration compatibility check, not a successful compilation result. See the Android and Gradle compatibility sources in the handoff review.

## Not verified in this environment

- `./gradlew --version` was attempted but the wrapper could not download Gradle 9.7.0 because DNS resolution for `services.gradle.org` failed.
- Only JDK 21 is installed; JDK 17 is not configured locally.
- `ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset; `sdkmanager` and Android SDK Platform 37 / Build Tools are not installed.
- `aiosqlite` is unavailable and the package index cannot be resolved in this environment. The complete asynchronous backend suite was therefore not run.
- The GitHub Actions workflow has been updated but no hosted workflow run was triggered or observed in this task.
- API 26/API 36 emulator tests, generated APK verification, physical Android 8.1/modern-device tests, Termux launch and hosted HTTPS/multi-device tests remain pending.

Therefore this handoff is a verified **Android source package**, not a verified APK or a deployed Server. No runtime pass is claimed for CI jobs that have not executed.

## Release safety

Android `RecordSyncGate.ENABLED` remains `false`. The bundled Server `RECORD_SYNC_RELEASE_ENABLED` and both manifest sync flags remain `false`. No player or match data is uploaded or downloaded by Phase 9. No Room migration, scoring change, payout change or report-format change is part of this release.
