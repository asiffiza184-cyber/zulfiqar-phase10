# Phase 10 Validation Report

## Result

**Source and CI build-pipeline validation passed. Actual APK compilation remains blocked by missing build tools in the current environment.**

## Passed checks

| Area | Result |
|---|---:|
| Phase 10 build-pipeline checks | 16/16 |
| Phase 9 release-readiness checks | 26/26 |
| Phase 5 integrated CI contract | 16/16 |
| Phase 6 APK release CI contract | 15/15 |
| Phase 7 emulator CI contract | 12/12 |
| Phase 8 backup-runtime CI contract | 19/19 |
| BR Duo/Squad slot contract | 17/17 |
| CS integration contract | 30/30 |
| Lone Wolf integration contract | 28/28 |
| Kotlin Lone Wolf compiler harness | 34 assertions |
| UI stability and assets | 20/20 |
| UI design system | 10/10 |
| Navigation | 27 destinations |
| Major BR scoring contract | 60/60 |
| APK verifier unit tests | 5/5 |
| Source packager tests | 7/7 |
| Android contract parity | 4/4 |
| Device authorization | 24/24 |
| Server ledger integrity | 12/12 |
| Bundled Server package | 16/16 |
| Server connection contract | 9/9 |

The listed component suites were executed in smaller batches after the umbrella runner hit its execution-time limit. No failed assertion remained in the reported component suites.

## Build preflight — blocked as expected

| Requirement | Environment | Result |
|---|---|---|
| JDK 17 | OpenJDK 21.0.12.1 only | Missing / wrong major |
| Android SDK root | `ANDROID_HOME` and `ANDROID_SDK_ROOT` unset | Missing |
| SDK Platform 37 | Not installed | Missing |
| Build Tools 36.0.0 / `aapt` | Not installed | Missing |
| `adb` / emulator | Not installed | Missing |
| Gradle 9.7.0 wrapper | Present and executable | Pass |
| Gradle 9.7.0 distribution | Not cached; network DNS unavailable | Blocked |

Preflight command exit code: `2` (expected toolchain-blocked result).

`build_debug_apk.sh` stopped at preflight. A separate `./gradlew --version` attempt confirmed the distribution download is blocked by DNS. No app compile task ran, no APK was created, and no emulator/device testing is claimed.

## Workflow validation

- GitHub Actions YAML parsed successfully.
- Required jobs: `source-package`, `android`, `android-minimum-api`, `bundled-server`.
- Triggers: push, pull request, manual workflow dispatch.
- Emulator matrix: API 26 and API 27; separate API 36 smoke run.
- Debug APK upload is conditional on successful build and verification.

No hosted GitHub Actions run was started or observed. No physical Android device was attached. The local preflight output and build-attempt log are included beside this report.
