# Phase 8 — Performance, Settings Cleanup & Feature Management

## Scope

Phase 8 improves lightweight database overview queries, removes cramped player-list preferences, consolidates useful settings, and adds management controls for optional tools. Core tournament, player, scoring, report, database, and manual backup capabilities remain protected.

## Implemented changes

### Database and UI performance

- Added a single `ZFQ_DATABASE_SCHEMA_VERSION` constant (`12`) and use it for the Room database version and the local-storage schema display.
- Added scalar `COUNT(*)` Flow queries for players and tournament records.
- Changed the local storage overview to observe counts instead of collecting full player and record lists just to display totals.
- Changed preference writes to `SharedPreferences.apply()` rather than blocking `commit()` calls.
- Read automatic-backup snapshot metadata once per screen state instead of scanning the same backup directory multiple times.

### Readability and settings cleanup

- Removed the compact-player-row preference because it reduced readability and conflicted with the requested roomy layout.
- Player rows use readable text (15sp) and comfortable spacing (11dp).
- Removed decorative/static theme note content and redundant decorative Settings branding.
- Settings now emphasize useful operational areas and display the version from `BuildConfig.VERSION_NAME`.
- Database schema version shown in the UI is sourced from the Room schema constant, not a stale hard-coded value.

### Optional Feature Management

The Feature Management screen lets the admin enable/disable:

1. Server Management controls.
2. CSV import/export tools.
3. Automatic scheduled backups.

Behavior when disabled:

- Server Management controls are hidden from Settings and More; disabling it disconnects the personal-server session but does not erase the saved server address or local data.
- CSV import/export actions are hidden/guarded while the CSV module is disabled.
- Automatic backup scheduling is cancelled when disabled; existing backup snapshots are preserved.
- Manual portable encrypted backup and restore remain available regardless of the Automatic Backups toggle.
- Restore Defaults re-enables the optional tools.

Feature toggles are non-destructive. They hide or disable app functionality; they do not physically remove Kotlin source or installed APK code. Removing code from a distributable build would require a separate build variant and rebuilding/reinstalling the APK.

### Protected core functionality

The following remain non-removable and are not controlled by optional-feature toggles:

- Player database and player history.
- BR, CS, and Lone Wolf tournament records and slots.
- Scoring engines and match results.
- Reports and report history.
- Local database and activity/audit history.
- Manual encrypted backup and restore.
- Security and data-integrity protections.

### Scoring rules page

The scoring rules page now documents all three modes and clearly identifies the current BR Duo/Squad placement scale as provisional. CS and Lone Wolf remain separate from BR scoring.

## Data compatibility

- Room schema remains version `12`; no schema migration was introduced in Phase 8.
- Existing historical records and backup data are not deleted by these changes.
- Existing BR Solo, BR Duo/Squad, CS, and Lone Wolf workflows remain separate.

## Validation

- `tools/validation/test_phase8_performance_and_features.py`: 16/16 checks passed.
- Full `tools/validation/run_android_checks.sh`: completed with exit code `0`; 27 test modules/groups were executed.
- Major BR Solo scoring contract: 60/60 checks passed.
- Existing BR team-slot, CS, Lone Wolf, route, UI, backup/recovery, release-readiness, and server-bundle checks were part of the full runner.

## Build limitation

A real Gradle APK build was attempted using `./gradlew :app:assembleDebug --no-daemon`. The Gradle wrapper could not download Gradle 9.7.0 because `services.gradle.org` failed DNS resolution (`UnknownHostException`). No Android SDK is configured in this environment (`ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset). Therefore this phase has source-level/contract validation only; APK compilation and physical-device testing are not claimed as complete.
