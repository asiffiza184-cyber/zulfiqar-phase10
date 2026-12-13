# ZULFIQAR E SPORTS — UI Overhaul Phase 1 Source Audit

**Audit date:** 2026-12-13  
**Audited baseline:** `0.31.0-major-scoring` / version code `31`  
**Android application ID:** `com.zulfiqaresports.app`  
**Phase scope:** inspect the complete supplied source package, map existing features/routes/data, and remove only proven junk or unsafe accidental files.

## 1. Source package inventory

The supplied ZIP expands to 250 files across 113 directories. The Android project contains 100 Kotlin source files, 8 Android XML resource/manifest files, 6 Gradle-related files, 64 Markdown documents, 12 Android unit-test files, 2 Android instrumentation-test files, and 20 Python validation scripts (plus the validation runner).

The Android app is a single `:app` module built with Jetpack Compose and Room. The Python companion Server is embedded at `app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip`; it is not a separate Android Gradle module. The embedded Server archive contains 64 files.

## 2. Actual build/release configuration in this ZIP

| Setting | Value found in source |
|---|---|
| Application ID | `com.zulfiqaresports.app` |
| App version | `0.31.0-major-scoring` / code `31` |
| Minimum Android API | 26 (Android 8.0) |
| Compile SDK | 37 |
| Target SDK | 36 |
| Android Gradle Plugin | 9.3.1 |
| Gradle wrapper | 9.7.0 |
| Kotlin Compose plugin | 2.4.20 |
| Java toolchain requested | 17 |
| Room schema | 10 |
| WorkManager | 2.12.0 |

These are the values in the uploaded archive. They take precedence over older notes or prior reports that describe a different minimum SDK or dependency version.

## 3. Current app capabilities found

- Local-first player registry: add/edit/search/archive/restore players, unique Free Fire UID validation, player profile and historical record lookup.
- Existing 48-player record workflow: create a record, assign players into numbered slots, replace assignments with a history record, enter individual match statistics, review and finalize/reopen/archive records.
- Current scoring engine: elimination number + kills + Booyah bonus, automatic rank calculation, and exact-total ties sharing rank.
- Bulk statistics entry and CSV import preview/export contract.
- Player and lifetime result lists, per-record ranking, PNG and PDF result generation.
- Local Room/SQLite database, local activity/audit log, portable encrypted backup, automatic backup and restore confirmation.
- Optional server management: export the Server ZIP bundled in the app, test/monitor a configured endpoint, admin sign-in and owner-controlled device authorization.
- App preferences, privacy/security information, scoring-rule information and About page.

## 4. Current database/data model

Room schema version is 10, with explicit migrations 1→2 through 9→10. The database declares these entities: `PlayerEntity`, `RecordEntity`, `RecordPlayerSlotEntity`, `RecordSlotHistoryEntity`, `ScoringSettingsEntity`, `SyncQueueEntity`, `AdminAuditLogEntity`, `SyncEntityVersionEntity`, and `SyncMetadataEntity`.

Important current constraints:

- `RecordPlayerSlotEntity` is keyed by `(record_id, slot_number)` and contains one nullable `player_id`; its present structure is an individual-player slot model.
- The active score calculator has a 48-player capacity and is tied to scoring version 2.
- Historical weighted-scoring columns and old per-slot metrics remain in the database/backup layer to preserve old records. They are not active inputs in the current scoring workflow and must not be deleted as cosmetic cleanup.
- Historical scoring-version-1 records are retained as read-only; migration 9→10 adds the scoring marker and nullable elimination number without replacing the old record tables.
- Local Room/SQLite is the source of truth. Both Android and Server record synchronization release gates are explicitly disabled.

## 5. Confirmed mode-system gap

No BR/CS/Lone Wolf mode model, tournament-format model, team entity, team-member relation, team-slot generator, or round/multi-match tournament structure was found in the Android source or Room schema.

The existing record and slot model cannot safely represent Duo/Squad teams or CS/Lone Wolf team-versus-team records by changing labels alone. The later implementation must introduce an explicit tournament/mode/format model and a team/member/slot relationship, with a non-destructive Room migration and tests. Existing 48-player solo records must remain readable and unchanged.

The future format inventory requested by the owner is:

- BR: Solo, Duo (2 members per team), Squad (4 members per team).
- CS: 1v1, 2v2, 3v3, 4v4.
- Lone Wolf: 1v1, 2v2.

The source does not define all new-mode scoring rules. In particular, BR Duo/Squad team placement versus individual placement and the complete Lone Wolf win/scoring rule remain explicit design decisions, not assumptions to be coded into Phase 1.

## 6. Navigation and screen audit

The current `Destination` enum contains 23 destinations. Every destination has a screen-dispatch branch and a system-Back branch in `MainActivity.kt`. The primary bottom navigation currently has four items: Home, Records, Players and Results. Settings is reached from the header Settings control.

The complete current screen list and feature mapping are recorded in `FEATURE_AND_ROUTE_INVENTORY.md`.

This is a source-level route coverage check only. It does not claim that every screen transition has been visually exercised on a physical Android device.

## 7. Brand assets and repository hygiene

- The owner-supplied original artwork is retained.
- The full-resolution transparent production emblem is retained for PNG/PDF output; its source copy and Android drawable are byte-identical by design.
- The optimized UI emblem is a separate WebP resource used in app chrome/settings/about.
- Launcher icons and adaptive icon resources exist for all five density sizes and passed the branding/resource checks.
- The bundled Server ZIP and its manifest agree on byte size and SHA-256.
- No actual `app coding`, `app txt`, or `app fazol txt` scratch file was found in the supplied archive.
- No TODO/FIXME/coming-soon/demo placeholder was found in the active app UI; `placeholder` matches were normal input-field hints.
- The source packager already excludes accidental scratch prefixes, build/cache output, local databases, secrets and signing material.

No runtime source, database migration, brand asset, required wrapper, server archive, test or historical document was deleted during this phase. The apparent large emblem copies are required source/runtime assets and must not be treated as disposable duplicates.

## 8. Architecture decisions carried into the next phase

1. Keep the existing 48-player Solo workflow and scoring behavior as the compatibility baseline.
2. Add BR, CS and Lone Wolf as explicit modes; show only valid formats for the chosen mode.
3. Keep individual and team slot structures distinct, with reusable underlying UI components rather than one overloaded screen.
4. Keep separate scoring/result strategies per mode; never route CS/Lone Wolf through the BR elimination calculator.
5. Treat team membership, substitutions, match rounds, ranking, and report output as first-class data/workflows.
6. Add Room changes through explicit migrations; never use destructive migration fallback or silently reinterpret historical records.
7. Keep optional modules removable/disableable only when doing so cannot remove core database, scoring, security or historical records.
8. Redesign the page hierarchy before implementing the heavy team slot grids. Use paging/lazy lists, indexed queries and background export/backup operations where appropriate.

## 9. Phase 1 result

Source inventory and route/data-model gap analysis are complete. The repository was already free of the named scratch files and its source packager already guards against them, so no production file was safely eligible for deletion. This phase adds the current audit and screen inventory documents; it does not yet change the runtime UI, scoring, database schema or add tournament modes.
