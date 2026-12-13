# Phase 3 — Navigation and Route Architecture

## Scope

Phase 3 repairs the current navigation behavior and creates a clean secondary-destination hub. It does not yet implement BR Duo/Squad, CS, Lone Wolf, their calculators, or the future tournament/team data model.

## Primary navigation

The persistent primary navigation now contains five destinations:

| Tab | Registered route | Current implementation |
|---|---|---|
| Home | `HOME` | Dashboard and quick actions |
| Matches | `RECORDS` | Existing saved 48-slot match-record list |
| Players | `PLAYERS` | Player registry |
| Results | `RESULTS` | Record rankings and lifetime player leaderboard |
| More | `MORE` | Secondary tools and application controls |

The Matches tab intentionally continues to use the existing record workflow. It is not presented as the future multi-mode tournament engine; that work belongs to later phases.

## More hub

`MORE` is a real screen and route, not a decorative menu. It opens these existing dedicated destinations:

- Database → `LOCAL_STORAGE`
- Activity history → `LOCAL_ACTIVITY`
- Backup & restore → `BACKUP`
- Settings → `SETTINGS`
- Server management → `SERVER_CONNECTION`
- Scoring rules → `SCORING_RULES`
- Privacy & security → `PRIVACY_SECURITY`
- About ZFQ → `ABOUT`

Each destination remains its own screen. The hub only provides navigation links.

## Saved route stack

A small saveable navigation stack now tracks the route history. Its operations are:

- `push`: open a detail destination while preserving the previous page.
- `replaceCurrent`: replace a transient page after a successful action without creating an unwanted Back step.
- `selectRoot`: switch a primary tab and clear stale detail history.
- `pop`: return to the actual previous destination.
- `rootSelection`: keep the correct primary tab highlighted while a detail destination is open.
- `returnTo`: truncate forward history when returning to a known parent.

The stack is saved by Compose state saving so configuration/process recreation can restore the navigation path. The currently selected start destination still respects the existing preference.

## Back behavior and sensitive temporary state

- Detail screens use the saved stack instead of hard-coded parent destinations.
- Player profile state is closed when leaving the profile.
- CSV import preview state is cleared when leaving its preview.
- Inspected backup contents are zeroed and discarded when leaving restore confirmation.
- Successful database restore returns to the Home root rather than appending Home as a new detail route.
- Primary-tab selection resets the stack to the selected root.

## Registered routes

There are now 24 registered destinations:

`HOME`, `RECORDS`, `PLAYERS`, `PLAYER_PROFILE`, `RESULTS`, `MORE`, `SETTINGS`, `SCORING_RULES`, `RECORD_RANKING`, `NEW_RECORD`, `RECORD_EDITOR`, `RECORD_REVIEW`, `MATCH_STATS`, `BULK_STATISTICS`, `CSV_IMPORT_PREVIEW`, `FINAL_REPORT`, `LOCAL_STORAGE`, `LOCAL_ACTIVITY`, `BACKUP`, `RESTORE_CONFIRM`, `APP_PREFERENCES`, `PRIVACY_SECURITY`, `ABOUT`, `SERVER_CONNECTION`.

Every registered destination has a matching content branch in `MainActivity`.

## Deliberately not added as placeholder routes

The following pages are reserved for the later mode/team implementation and must be added alongside their actual data/workflow implementation, not as empty screens:

- Tournament list/create/setup/details
- BR Solo/Duo/Squad slots and team assignments
- CS 1v1/2v2/3v3/4v4 slots, rounds and team results
- Lone Wolf 1v1/2v2 slots and results
- Mode-specific calculators, reports and archives

This avoids dead buttons and fake routes during the current transition.
