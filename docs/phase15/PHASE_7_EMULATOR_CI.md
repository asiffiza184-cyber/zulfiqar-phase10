# Phase 7 — Android emulator and native Server CI

Release: Android `0.28.0-phase7` (`versionCode 28`)

## Scope

Phase 7 adds actual Android instrumentation test source and wires it into the integrated release workflow. The tests use Jetpack Compose UI test APIs and AndroidJUnitRunner. They intentionally stay on local screens; they do not contact a remote server or enable record synchronization.

The three smoke tests cover:

1. Home launch, primary record-workflow labels, and Android `FLAG_SECURE`.
2. Navigation into Settings and visibility of Server Management, Local Database, and Backup & Restore actions.
3. Navigation to Local Database and its Room/SQLite offline-storage status.

GitHub Actions boots an API 36 Google APIs x86_64 emulator and runs `:app:connectedDebugAndroidTest`. Emulator XML/HTML test results are uploaded separately from the debug APK artifact.

The bundled-server job extracts the exact server ZIP embedded in the Android app, installs its declared requirements, performs `pip check`, compiles the Python source and runs its complete pytest suite. A JUnit XML report is retained as a workflow artifact.

## Local validation performed for this source package

- Android source/asset/migration/contract runner: 196 individual static PASS assertions.
- Python unit/regression tests: 19 passed (including 5 APK-verifier tests using synthetic fixtures, not a real Android build).
- Bundled Server standard-library validation subset: 45 tests passed.
- Python `compileall` for bundled Server app and tests: passed.
- Workflow YAML parse and release-version consistency: checked.

## Not executed in the preparation environment

- Gradle could not download Gradle 9.7.0 because DNS resolution for `services.gradle.org` failed.
- No Android SDK or emulator is configured in this environment; no APK or instrumentation run is claimed.
- Native full Server pytest suite could not be run locally because `aiosqlite` is unavailable and package retrieval is blocked. CI installs the exact bundled Server requirements before attempting that suite; its result remains pending an actual GitHub Actions run.
- Physical Android 8.1 and modern-device regression, Termux launch, hosted HTTPS and multi-device operation remain separate runtime checks.

## Compatibility and safety boundary

Toolchain stays JDK 17, Android Gradle Plugin 9.3.1, Gradle 9.7.0, Kotlin/Compose compiler plugin 2.4.20 and compile SDK 37. The companion Server remains package 1.2.1 / API 1.2.0; Room schema remains 9 and Server ledger schema remains 3.

Android and Server record-sync release gates remain OFF. Device approval, server sign-in and monitoring do not enable player/match record transfer.
