# Phase 6 Validation Report

## Result

The Phase 6 validation runner completed successfully with exit code 0.

## Focused CS validation

- Actual Kotlin domain harness compiled and executed the CS layout, result outcome calculator, and final result report validator.
- All four formats (1v1, 2v2, 3v3, 4v4) were exercised.
- Negative cases cover incomplete rosters, invalid/duplicate UIDs, invalid team membership, missing/multiple winner selection, unsupported formats, and preventing BR scoring fields from entering CS reports.
- Focused CS integration contract: **30/30 checks passed**.
- Kotlin CS harness: **passed**.
- BR team slot regression: **17/17 checks passed**.

## Full regression validation

`bash tools/validation/run_android_checks.sh`

- Exit code: **0**
- Existing BR Solo scoring, BR Duo/Squad team scoring, database migration/backup compatibility, UI stability/design, navigation, Server bundle, sync gates, device authorization, ledger integrity, release readiness, and source packaging checks completed without reported failures.
- The final major scoring contract reported **57/57 checks passed**.

The complete captured runner output is stored as `PHASE_6_VALIDATION_LOG.txt` alongside this report in the release package.

## Build and device testing limitation

An Android APK build and on-device UI test were not completed in this environment. `ANDROID_HOME` and `ANDROID_SDK_ROOT` are not configured. The installed Java runtime is Java 21; this does not establish compatibility with the project's requested Android Gradle toolchain. Therefore this report does not claim a successful Android Gradle build or device test.

## Remote sync limitation

The bundled Server contract currently lacks team/CS winner persistence. For integrity, remote synchronization for team-mode tournament records remains blocked; encrypted local backup/restore is supported. This is an explicit compatibility gate, not a claim that CS sync is complete.
