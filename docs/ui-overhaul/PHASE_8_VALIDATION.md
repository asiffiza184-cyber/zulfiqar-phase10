# Phase 8 Validation Report

## Result

- Full Android source validation runner: **PASS**, exit code `0`.
- Test modules/groups executed: **27**.
- Phase 8 feature/performance contract: **16/16 passed**.
- Major BR Solo scoring contract: **60/60 passed**.
- BR Duo/Squad slots, CS, Lone Wolf, navigation, UI stability, backup/recovery, source packaging, and release-readiness checks passed in the full runner.

## Phase 8 checks

1. Room schema version is centralized and equals schema 12.
2. Local database page displays the actual schema constant.
3. Player and record totals use scalar count queries.
4. Local storage no longer loads full player/record lists just to display counts.
5. Optional Feature Management store persists its supported flags.
6. Feature Manager describes protected core features and non-destructive disabling.
7. Feature Manager is reachable from Settings.
8. Server controls are conditional in Settings and More.
9. CSV controls are hidden/guarded when CSV tools are disabled.
10. Automatic backup scheduling is cancellable and optional UI is gated.
11. Portable encrypted manual backup remains available.
12. Compact/cramped player-row setting is removed.
13. Player rows retain readable typography and comfortable spacing.
14. Backup snapshot directory is scanned once per state.
15. Scoring rules cover BR, CS, and Lone Wolf.
16. User-visible feature toggles preserve local records and backup data.

## Build and device status

- Java runtime: OpenJDK 21 is present.
- Android SDK: not configured (`ANDROID_HOME` and `ANDROID_SDK_ROOT` unset).
- Gradle wrapper build attempted: `./gradlew :app:assembleDebug --no-daemon`.
- Result: blocked while downloading Gradle 9.7.0 due to `UnknownHostException: services.gradle.org`.
- APK compilation and physical Android device testing: **not verified**.

Static and isolated contract tests do not replace an Android Gradle build or real-device QA.
