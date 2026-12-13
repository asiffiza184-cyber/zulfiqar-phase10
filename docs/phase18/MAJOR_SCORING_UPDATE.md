# ZULFIQAR E SPORTS — Major Scoring Update 0.31.0

## Current scoring rules

Each new match has 48 player slots. The administrator enters only kills, the elimination number (the remaining-player number when the player is eliminated), and Booyah status. The application calculates every point and ranking; points are not user-editable.

- Elimination points: `49 - eliminationNumber` (48→1 point, 47→2, continuing to 1→48).
- Kill points: `kills × 1`.
- Booyah bonus: `+2`, only for the single winner at elimination number 1.
- Total: `elimination points + kill points + Booyah bonus`.
- Ranking: descending total points. Exact total-point ties share the same rank.

A result can be finalized only when all 48 slots are assigned, all 48 unique elimination numbers (1–48) are present, and exactly one Booyah winner is recorded at elimination number 1. An incomplete match remains provisional.

## Inputs and outputs

The current Match Entry, Bulk Entry and CSV contract use `kills`, `elimination_number` and `booyah`. Calculated point components and totals are derived values, never manual inputs. Player details, match ranking, lifetime results, PNG reports and paginated A4 PDF reports use the same current scoring model. New public reports contain player name, UID, elimination number, kills, Booyah state/bonus, total points and rank. They do not contain phone numbers or private accounting fields.

## Historical compatibility

Room schema migration `9 → 10` adds `records.scoring_version` (default 1) and nullable `record_player_slots.elimination_number`. Existing records remain scoring version 1 and read-only. Their historical fields, saved report artifacts and backup representations are preserved. They are not recomputed using the new formula because the original elimination number is unavailable. New records are explicitly created with scoring version 2. The migration does not drop or recreate existing record/player/stat tables.

Portable backup schema versions 7, 8 and 9 remain restorable; new backups use schema 10. Legacy metrics are retained in the backup adapter for old data recovery, not shown in the current workflow or new report.

## Server compatibility

The bundled Server is package/API `1.3.0`, data contract v3. Both record-stat and parent-record payloads carry `scoringVersion`; the Android pull adapter checks that the versions match. Current scoring-version-2 sync snapshots must not carry retired metric values; historical version-1 snapshots must not carry elimination numbers. These checks prepare contract compatibility only. Android and Server record-sync release gates remain disabled until genuine multi-device tests are completed.

## UI, assets and animation

The new Match Entry and Bulk Entry surfaces present the three current inputs and an automatically calculated preview. The preview uses a short fade/vertical transition; content size and validation feedback animate without changing the dark ZFQ theme. Existing approved ZFQ emblem assets and launcher artwork are retained and revalidated at all launcher densities; PNG/PDF reports continue to use the full-resolution emblem. No update announcement or scoring highlight is added to the app.

## Verification boundary

Source validation includes migration/recovery checks, scoring-contract checks, CSV/report model checks, sync schema parity, UI readability/assets checks, bundled-server integrity, and available backend tests. Full Android Gradle/KSP build, Kotlin/JUnit execution, emulator/device runtime testing, and full native Server pytest collection remain separate verification tasks when a compatible Android toolchain and all native backend dependencies are available.
