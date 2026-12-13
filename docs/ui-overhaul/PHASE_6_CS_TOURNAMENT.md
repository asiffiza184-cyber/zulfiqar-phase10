# ZULFIQAR E SPORTS — Phase 6: Clash Squad Tournament System

## Scope

Phase 6 adds a dedicated Clash Squad (CS) tournament workflow for the four requested formats:

| Format | Teams | Members per team | Total player slots |
|---|---:|---:|---:|
| 1v1 | 2 | 1 | 2 |
| 2v2 | 2 | 2 | 4 |
| 3v3 | 2 | 3 | 6 |
| 4v4 | 2 | 4 | 8 |

The two CS teams reuse the existing team and player-slot persistence model. Player identity remains linked to the existing player registry; CS does not create a duplicate player database.

## CS result rule

The user selects which of the two teams received Booyah. That team is recorded as the winner (placement 1); the other team is the runner-up (placement 2). A final result requires:

- The selected CS format is one of 1V1, 2V2, 3V3, or 4V4.
- Exactly two team records exist (Team 1 and Team 2).
- Both team rosters are complete and have the correct member count.
- Every player has a valid, unique player ID and Free Fire UID.
- Exactly one team is marked as Booyah winner.
- Winner/runner-up placement agrees with the selected Booyah team.

CS does not use BR elimination points, BR kill points, BR Booyah points, or the BR ranking calculator. CS report rows contain no BR scoring values. No round-score or multi-round winner rule has been added because that was not specified in the user requirements; the implemented rule is the explicitly requested Booyah winner selection.

## Implemented screens and workflows

- Tournament creation: choose BR, CS, or Lone Wolf; select the appropriate format. Lone Wolf remains marked as a future mode in this phase.
- CS format selection: 1v1, 2v2, 3v3, 4v4.
- CS roster editor: dedicated Team 1 and Team 2 groupings, with format-specific player capacity and member positions.
- CS match result: inspect both teams and choose the Booyah-winning team.
- CS team result review: inspect winner and runner-up; finalize/lock, reopen with a reason, archive, or restore.
- CS result report: dedicated on-screen result with PNG/PDF export.
- Match list and Home cards: mode/format-aware player capacity, roster progress, and winner status.
- BR Solo lifetime leaderboard remains filtered to BR/SOLO records so CS results cannot contaminate Solo scoring.

## Persistence and backup

- No database schema change was needed; the Phase 5 Room schema 12 team tables and slot metadata are reused.
- Existing BR Solo / Duo / Squad records are not migrated or recalculated by Phase 6.
- CS team and winner data are included in current encrypted local backup/restore.
- The backup validator recognizes CS format capacities and winner consistency while preserving the existing supported legacy backup schemas 7–11.

## Server synchronization limitation

The currently bundled Server sync contract does not represent team records and CS winner outcomes. To avoid silently dropping or flattening team data, Android remote sync is restricted to the currently supported BR Solo record/stat/history contract and player registry. BR Duo/Squad and CS tournament data remain local and are recoverable through encrypted backup/restore. The Settings → Server Management screen explains this limitation. Server team-mode sync must be implemented as a separate, versioned contract before these modes can safely sync remotely.

## Compatibility / preservation

- App ID: `com.zulfiqaresports.app`
- Version metadata at source audit: `0.31.0-major-scoring` / versionCode 31
- Room schema: 12 (unchanged in Phase 6)
- Bundled Server package is preserved byte-for-byte; the source packager checks its manifest SHA-256 and ZIP CRC.
- BR Solo scoring flow and historical records remain unchanged.
- BR Duo/Squad team scoring flow remains separate from CS winner selection.

## Files added/updated

Core new domain/UI files include:

- `domain/CsMatchLayout.kt`
- `domain/TournamentSlotLayout.kt`
- `domain/CsMatchOutcome.kt`
- `ui/screens/CsMatchResultScreen.kt`
- `ui/screens/CsTeamRankingScreen.kt`
- `results/ui/CsTeamResultsScreen.kt`

Supporting updates include tournament creation, record editor/repository/workflow, result report model and validator, PNG/PDF rendering, backup validation, RecordDao summary query, Home/Records/Results UI, and Server sync safety gates.
