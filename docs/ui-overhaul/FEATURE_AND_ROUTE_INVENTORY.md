# Current Feature and Route Inventory

This document describes what exists in the uploaded `0.31.0-major-scoring` source, not the planned future multi-mode screens.

## Primary navigation

| Current destination | Purpose |
|---|---|
| Home | Dashboard, quick actions and recent-record progress |
| Matches | Existing saved 48-slot match records, search, status filters and record creation |
| Players | Player registry, search and archive controls |
| Results | Per-record rankings and lifetime player leaderboard |
| More | Database, activity, backup, settings, server and information destinations |

Phase 3 adds a saveable navigation history and the dedicated More hub. Settings remains a separate screen and can be opened from More or the existing settings control.

## All 24 registered destinations

| # | Destination | Current screen / purpose |
|---:|---|---|
| 1 | `HOME` | Home dashboard |
| 2 | `RECORDS` | Saved 48-slot matches, search, status filters and progress |
| 3 | `PLAYERS` | Player registry |
| 4 | `PLAYER_PROFILE` | Player identity, totals and record history |
| 5 | `RESULTS` | Results, record rankings and lifetime leaderboard |
| 6 | `MORE` | Secondary destination hub with dedicated links |
| 7 | `SETTINGS` | Settings hub |
| 8 | `SCORING_RULES` | Current scoring explanation |
| 9 | `RECORD_RANKING` | Per-record calculated ranking |
| 10 | `NEW_RECORD` | Create a new 48-slot record |
| 11 | `RECORD_EDITOR` | Assign/replace players in the record slots |
| 12 | `RECORD_REVIEW` | Review record completeness before statistics/finalization |
| 13 | `MATCH_STATS` | Per-player kills, elimination number and Booyah input |
| 14 | `BULK_STATISTICS` | Bulk statistics editing/import workflow |
| 15 | `CSV_IMPORT_PREVIEW` | Validate and preview imported CSV rows |
| 16 | `FINAL_REPORT` | Result preview and PNG/PDF export |
| 17 | `LOCAL_STORAGE` | Local player/record/storage overview |
| 18 | `LOCAL_ACTIVITY` | Local admin activity/audit history |
| 19 | `BACKUP` | Automatic and portable encrypted backup operations |
| 20 | `RESTORE_CONFIRM` | Verified restore preview and confirmation |
| 21 | `APP_PREFERENCES` | Startup and player-list preferences |
| 22 | `PRIVACY_SECURITY` | Local data and security information |
| 23 | `ABOUT` | App information/version |
| 24 | `SERVER_CONNECTION` | Bundled Server export, endpoint health, admin/device controls |

## Existing workflows

### Record workflow

`Home / Records → New Record → Record Editor → Record Review → Match Statistics or Bulk Statistics → Ranking → Final Report`

CSV import is a separate preview step from Bulk Statistics. Record finalization, reopening and archive lifecycle are handled by the record repository and workflow view model.

### Player workflow

`Players → Player Profile → Historical record`

Player identity is saved independently from historical name/UID snapshots attached to past record slots. Replacements are recorded in slot history.

### Settings workflow

The current Settings hub retains its existing Server Management, Local Database, Backup & Restore, Scoring Rules, App Preferences, Activity History, Privacy & Security, and About ZFQ destinations. Phase 3 also links to the same dedicated database/activity/backup/server destinations from More. A later settings-focused phase will decide which genuinely useful controls remain inside Settings.

## Current score rules (BR Solo baseline)

- 48 player slots.
- Elimination number 48 gives 1 point; number 47 gives 2; continuing down to number 1 gives 48.
- Each kill adds 1 point.
- The single Booyah winner at elimination number 1 receives a +2 bonus.
- Total is calculated automatically; the administrator does not enter points.
- Exact total-point ties share the same rank.
- A match is final only when all 48 slots are assigned, all elimination numbers 1–48 are unique, and one Booyah winner is recorded at number 1.

## Pages/features that do not exist yet

- Tournament list and tournament detail model separate from the current record model.
- BR/CS/Lone Wolf mode selection and format selection.
- Duo/Squad team creation and member slots.
- CS 1v1/2v2/3v3/4v4 team slots and match-round tracking.
- Lone Wolf 1v1/2v2 slot and result workflow.
- Team roster presets, reusable team assignment, team substitutions and team history.
- Per-mode calculator, ranking, result report and tournament archive pages.
- Optional feature manager for user-added modules.

These are future requirements and should be built as dedicated pages/routes. They must not be represented by reusing the current 48-individual-slot screen without a data-model change.
