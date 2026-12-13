# ZULFIQAR E SPORTS — Phase 5: BR Duo/Squad Team Scoring

## Scope

Phase 5 adds the team-level result workflow for the BR Duo and BR Squad slot layouts introduced in Phase 4. BR Solo remains on its existing 48-player scoring path. This phase does not implement CS or Lone Wolf.

## Provisional scoring policy

The following policy was implemented as a **provisional assumption**, because the exact Duo/Squad point scale had not yet been explicitly confirmed by the app owner:

- Duo has 24 teams. Team placement points are `25 - placement` (1st = 24 points, 24th = 1 point).
- Squad has 12 teams. Team placement points are `13 - placement` (1st = 12 points, 12th = 1 point).
- Each member keeps an individual kills value on their player slot. The team's kill total is the sum of its members' kills. Each kill contributes one team point.
- The team marked Booyah receives one +2 bonus, once per team.
- Team total is `placement points + member kills total + Booyah bonus`.
- Teams are ranked by descending total points. Equal totals share the same rank.
- A valid final requires all 48 player slots assigned to unique players, unique valid UIDs, kills entered for all 48 players, every team placement assigned exactly once, and exactly one Booyah team at placement 1.

This policy must be confirmed or adjusted by the app owner before it is treated as the final tournament rule. The policy is isolated in `domain/BrTeamScoring.kt` so the placement scale or tie policy can be changed without changing the BR Solo scorer.

## Implemented

- Added normalized `record_teams` Room table with record/team key, placement, Booyah state and update timestamp.
- Advanced Room schema 11 → 12 with a non-destructive migration. Existing records are retained; existing BR Duo/Squad records receive empty team result rows, and Solo records do not receive team rows.
- Added a dedicated BR team match-statistics screen. Team placement and Booyah are edited at team level; kills remain attached to each member's existing slot.
- Added transactional repository writes and activity audit events for team placement and Booyah changes.
- Kept Solo elimination/Booyah write APIs and Solo finalization restricted to BR Solo.
- Added a separate team ranking/review page and team result page. BR Duo/Squad do not invoke the Solo calculator.
- Added team-aware result validation and PNG/PDF exports containing team rank, placement, member names, member kills, combined kills, Booyah and points.
- Extended local backup snapshot/restore with `database/record_teams.json`; backup schemas 7–11 remain readable and reconstruct blank team rows when needed. Current backup schema is 12.
- Updated match-list statistics progress to include Duo/Squad member kills.
- Kept BR Solo scoring and its historical data path unchanged.

## Important boundaries

- CSV/bulk Solo statistics writes are rejected for Duo/Squad at repository level.
- Individual elimination-position and individual Booyah writes are rejected for Duo/Squad.
- The existing 48 canonical player slots remain the source of truth; this phase does not create duplicate player identities or a second player registry.
- CS 1v1/2v2/3v3/4v4 and Lone Wolf 1v1/2v2 are not implemented in this phase.
- No Android APK or on-device visual test is claimed by this report.

## Main source areas

- `domain/BrTeamLayout.kt`
- `domain/BrTeamScoring.kt`
- `data/local/RecordTeamEntity.kt`
- `data/local/ZulfiqarDatabase.kt`
- `data/RecordRepository.kt`
- `ui/records/RecordWorkflowViewModel.kt`
- `ui/screens/BrTeamMatchStatisticsScreen.kt`
- `ui/screens/BrTeamRankingScreen.kt`
- `results/ui/BrTeamResultsScreen.kt`
- `results/domain/ResultReportValidator.kt`
- `results/render/ResultPngRenderer.kt`
- `results/render/ResultPdfRenderer.kt`
- `security/backup/RoomDatabaseBackupAdapter.kt`

