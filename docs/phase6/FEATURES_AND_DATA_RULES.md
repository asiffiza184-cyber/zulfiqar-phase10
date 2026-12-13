# Phase 6 — Offline workflow features

## Record lifecycle
- New records begin in `ACTIVE` state.
- `FINALIZED` can be set only after the score calculator confirms 48 assigned players, 48 valid complete statistic rows, unique player IDs/UIDs and valid scoring weights.
- All slot assignment, replacement, clearing, single-stat and bulk-stat writes require `ACTIVE` state.
- Reopening a finalized record requires a 5–240 character reason and writes an audit event.
- Archiving stores the previous `ACTIVE` or `FINALIZED` state. Restore returns that previous state; it does not delete or recreate the record.

## CSV contract
CSV columns: `slot_number,player_name,free_fire_uid,kills,damage,survival_seconds,booyah`.

Import is statistics-only. Every row must point to an already assigned slot and its UID/name snapshot must match the existing record. It cannot register players, alter identities, or move a player between slots. CSV is limited to one million characters. Preview catches malformed columns/quotes, duplicate slots/UIDs, blank names, invalid metric ranges and mismatched identities. Import is atomic; a failed row rolls back the entire operation. Blank statistic cells clear the corresponding value; blank BOOYAH means unknown/not recorded.

Export contains only assigned-player match statistics. Mobile numbers and financial/payout data are not part of this CSV.

## Bulk entry
The bulk screen shows the record's existing 48 slots. It edits Kills, Damage, Survival seconds and optional BOOYAH in a draft, then saves all populated rows in one Room transaction. A finalized or archived record opens read-only.

## Player profile additions
Profile summarizes average Kills/Damage per completed record, best Kills/Damage/Survival and recorded BOOYAH marks, in addition to lifetime totals and historical record cards.

## Not added
This phase does not add entry-stake, pooled-money, prize-pool, or payout calculations. It also does not implement remote/server features; the app remains offline-only.
