# Phase 5 local validation record

## Checks executed successfully

1. Compiled the actual pure Kotlin domain sources (`PlayerInputValidator`, `MatchStatValidator`, `SlotMutationPolicy`, `ScoreCalculator`) with a local Kotlin compiler and minimal Room-entity model stubs.
2. Ran 22 harness assertions covering player-name/phone/UID normalization and rejection, match-stat boundaries, scoring normalization, tied ranks, BOOYAH neutrality, exact 48-slot finality, malformed slot layout, duplicate player IDs, duplicate UIDs, invalid stat exclusion, and slot replacement guards.
3. Parsed all 7 Android XML resources successfully.
4. Confirmed the offline app manifest does not request `android.permission.INTERNET`.
5. Confirmed the source tree contains no `.env`, Google service credential file, live SQLite database, APK, or AAB.

## Checks not executed

`./gradlew --version --offline` could not start the wrapper because the configured Gradle distribution was not already cached and `services.gradle.org` could not be resolved (`UnknownHostException`). As a result, the Android Gradle build, KSP Room schema generation, JUnit suite, APK compilation, and physical-device testing have not been verified in this environment.

The Kotlin domain harness is not a substitute for a full Android build. It validates the pure domain logic only.


## SQLite migration validation

The `tools/validation/test_migration_7_8.py` script ran successfully with **7/7 tests**. It runs the same 7→8 column/backfill SQL against a temporary SQLite database and checks schema changes, assigned-player backfill, empty-slot nulls, new assignments, and that later registry edits do not overwrite saved snapshots. Total independent local checks recorded here: 29 (22 Kotlin domain harness assertions + 7 SQLite migration/query tests), plus XML/manifest/source hygiene checks.
