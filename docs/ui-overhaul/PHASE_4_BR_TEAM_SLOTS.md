# Phase 4 — BR Solo / Duo / Squad Slot Architecture

## Scope delivered

Phase 4 adds format-aware BR tournament creation and team grouping while preserving the existing player registry and historical records.

- BR formats currently supported by this implementation: `SOLO`, `DUO`, `SQUAD`.
- BR capacity remains 48 player positions, matching the pre-existing Solo layout.
- Solo: 48 individual player positions.
- Duo: 24 teams, with 2 member positions per team (48 player positions total).
- Squad: 12 teams, with 4 member positions per team (48 player positions total).
- New tournaments persist `tournament_mode=BR` and their selected `tournament_format`.
- Each canonical player slot persists nullable `team_number` and `team_member_position`. Those fields are null for Solo.
- Team members continue to use the existing player registry, UID uniqueness checks, assignment flow, and slot replacement history. No second player registry or duplicate player entities were introduced.
- Team sections are rendered with a lazy list; grouping is computed from the current slot state rather than rescanning the full slot list for every recomposition.

## Database and backup safety

- Room schema advances from 10 to 11 through the explicit, non-destructive `MIGRATION_10_11` migration.
- Existing records migrate with `tournament_mode=BR` and `tournament_format=SOLO`.
- Existing 48 player-slot rows remain in place; new team columns are null for migrated Solo slots.
- Portable backup schema is now 11. The app continues to accept supported legacy backup schemas 7, 8, 9, and 10.
- New backup exports include tournament mode/format and slot team metadata. Backup validation checks that each record has exactly 48 valid slot positions and a deterministic grouping for its format.
- Record sync remains disabled by the existing Android and bundled-Server release gates. This phase does not turn synchronization on or change the Server API contract.

## Important scope boundary

This phase implements tournament format selection, slot generation, player assignment/replacement, and persistent team grouping. It does **not** implement team-aware match scoring or team result finalization.

The current scoring validator requires 48 unique individual elimination numbers. Team members in Duo/Squad share their team's elimination placement, so allowing the current Solo finalization flow on those formats could create invalid results. Therefore the existing Solo CSV-statistics and final-review actions are hidden for Duo/Squad until a team-aware BR scoring phase is implemented. Duo/Squad records can be created and their roster slots prepared in this phase.

The exact Duo/Squad scoring rule (team placement points applied per member or another aggregation rule, team kills aggregation, winner Booyah handling, team leaderboard tie behavior) remains a separate scoring decision and is not silently inferred here.

CS formats (1v1, 2v2, 3v3, 4v4) and Lone Wolf (1v1, 2v2) are not part of Phase 4.

## Validation

- BR team-slot static/SQLite contract: 17 checks.
- Kotlin `BrTeamLayout` helper was compiled independently and exercised for Solo 48, Duo 24×2, Squad 12×4, and deterministic team/member mapping.
- Complete Android source validation runner: see `PHASE_4_VALIDATION.md`.
- A full Android Gradle build and device test were not completed in this environment because Gradle 9.7 distribution retrieval failed with DNS resolution (`UnknownHostException: services.gradle.org`). The available local Java runtime is 21; the project CI toolchain declares JDK 17. No APK build is claimed.
