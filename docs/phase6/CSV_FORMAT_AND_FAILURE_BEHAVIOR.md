# Phase 6 CSV contract and failure behavior

## Required header

`slot_number,player_name,free_fire_uid,kills,damage,survival_seconds,booyah`

Column names are case-insensitive. Extra columns are tolerated, but every data row must match the header's column count and contain all seven required columns.

## Validation rules

- Maximum file size: 1,000,000 characters.
- Maximum data rows: 48.
- Slot numbers: 1–48; duplicate slots are rejected.
- Player name: required and nonblank.
- Free Fire UID: 5–20 digits; duplicate UIDs in the same import are rejected.
- Kills, Damage and Survival: integer values within the same limits as manual entry.
- BOOYAH: `true/yes/1`, `false/no/0`, or blank for unknown.
- Quoted fields support commas, escaped double-quotes (`""`) and embedded line breaks. Quotes inside an unquoted field and non-whitespace text after a closing quote are rejected.
- The preview and the write transaction both verify that each slot is assigned and the CSV player name/UID match that slot's stored identity snapshot. CSV import never changes player identity.

## Apply behavior

The full file is previewed before Apply becomes enabled. A malformed or mismatched row blocks the import. On Apply, statistics are written via the existing transactional bulk writer; a failed row rolls back the operation rather than leaving a partial update. Blank Kills/Damage/Survival cells clear those values; blank BOOYAH clears its previous state to unknown.

CSV export contains performance data only. Mobile numbers, investments, pooled contributions and payout values are never exported. Canceling the document picker does not change stored records.
