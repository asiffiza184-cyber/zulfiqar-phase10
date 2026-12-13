# Phase 5 — Bug Fixes & Data Integrity

## Defects addressed

### Ordered local auto-save

Match-stat and player-slot writes now enter one FIFO queue owned by `RecordWorkflowViewModel`. Input changes capture their record ID before enqueueing. This preserves event order and serialises assignment, replacement, clearing and stat writes. The screen exposes the pending count rather than displaying a static auto-save label.

### Replacement / removal guard

BOOYAH is nullable, where both `true` and `false` are meaningful recorded values. Earlier guards checked only kills, damage and survival, so a slot could lose a BOOYAH choice during replacement or removal. `SlotMutationPolicy` now treats any of the four fields as recorded data and blocks the operation until all are cleared. A dedicated `CLEAR` action resets BOOYAH to null; simply unchecking the checkbox records `false`.

### Player validation boundary

Player inputs are normalized and validated centrally. UI validation gives immediate feedback, while repositories validate again so other call paths cannot persist malformed identity values. UID uniqueness continues to be enforced by the SQLite unique index.

### Correct audit history

Creating a player directly in an occupied slot now records the actual previous player ID in the audit event. Audit metadata records changed identity-field names but does not record a phone number or raw UID.

### Ranking finality

A ranking is marked final only when:

- exactly 48 slot rows exist, numbered 1 through 48;
- all 48 slots have a distinct player ID;
- all 48 players have valid names and numeric UIDs;
- kills, damage and survival are present and within allowed bounds; and
- the record's three weights are each in range and total exactly 100.

BOOYAH remains informational. The scoring formula and configured weights were not changed.

### Restore validation

Before a backup restore can enter its transaction, validation now detects duplicate player assignments within a record, statistics attached to empty slots, and invalid record-specific scoring weights.

## Known issues / not claimed as fixed

- Gradle/KSP and Android device build tests have not run in this environment because the Gradle distribution host could not be resolved.
- Versioned Room schema JSON has not been generated yet. `app/schemas/README.md` documents the current schema 8 state and the requirement to generate snapshots on a successful build.
- The current player/record model does not store per-record contribution/investment amounts. This remains a separate scope decision.


### Immutable historical player identity

Each assigned record slot now stores the player name and Free Fire UID as they were when that player was assigned. The record ranking/review query uses these snapshots first, with the player registry as a fallback for legacy rows. Editing a player's current profile therefore does not change previously recorded reports. Player Profile history shows the recorded identity alongside each historical record.

Room migration `7 → 8` adds the two nullable snapshot columns and backfills them from the current player registry for existing assignments. The migration does not delete or recreate tables. Encrypted backup schema 8 includes both fields. Schema 7 backups remain supported; because they do not contain historical identity snapshots, their restored values are seeded from that backup's player registry.
