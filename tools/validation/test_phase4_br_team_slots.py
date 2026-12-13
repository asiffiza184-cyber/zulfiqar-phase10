#!/usr/bin/env python3
"""Static and SQLite checks for BR Solo/Duo/Squad slot generation and backup safety."""
from pathlib import Path
import re
import sqlite3

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

layout = read("app/src/main/java/com/zulfiqaresports/app/domain/BrTeamLayout.kt")
record = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordEntity.kt")
slot = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordPlayerSlotEntity.kt")
db = read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt")
repo = read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt")
new_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/NewRecordScreen.kt")
editor = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/RecordEditorScreen.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")
compat = read("app/src/main/java/com/zulfiqaresports/app/security/backup/BackupSchemaCompatibility.kt")

checks = {
    "Solo, Duo and Squad are the only supported BR formats": all(x in layout for x in ['SOLO = "SOLO"', 'DUO = "DUO"', 'SQUAD = "SQUAD"']),
    "Duo maps 48 player positions into 24 two-member teams": "fun teamCount(format: String): Int = PLAYER_CAPACITY / teamSize(format)" in layout and "DUO -> 2" in layout,
    "Squad maps 48 player positions into 12 four-member teams": "SQUAD -> 4" in layout,
    "Each slot stores its team number and member position": "team_number" in slot and "team_member_position" in slot,
    "New record stores explicit BR mode and format": 'tournament_mode' in record and 'tournament_format' in record,
    "Room database advances non-destructively through schema 12": "version = ZFQ_DATABASE_SCHEMA_VERSION" in db and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in db and "Migration(10, 11)" in db and "Migration(11, 12)" in db and "ALTER TABLE `records` ADD COLUMN `tournament_mode`" in db,
    "Repository creates the exact slot layout from selected mode and format": "TournamentSlotLayout.createSlots(normalizedMode, normalizedFormat, id, now)" in repo,
    "Tournament creation exposes Solo, Duo and Squad choices": all(f'FormatOption(BrTeamLayout.{f}' in new_screen for f in ("SOLO", "DUO", "SQUAD")),
    "Team editor uses grouped lazy team sections": "items((1..teamCount).toList()" in editor and "TeamSlotGroup" in editor,
    "Team groups are precomputed from current slot state": "remember(slots, teamCount)" in editor and "teamGroups[teamNumber].orEmpty()" in editor,
    "Solo-only CSV and finalization are guarded from Duo/Squad": "if (!isTeamFormat)" in editor and "TEAM SLOT SETUP" in editor and "onOpenBulkStatistics" in editor,
    "Replacement still uses canonical existing player slots": "viewModel.assignExistingPlayer(selectedSlot, player)" in editor,
    "Backup stores tournament mode and format": 'put("tournamentMode", it.tournamentMode)' in backup and 'put("tournamentFormat", it.tournamentFormat)' in backup,
    "Backup stores and restores slot team mapping": 'put("teamNumber", it.teamNumber' in backup and 'teamMemberPosition = o.nullableInt("teamMemberPosition")' in backup,
    "Backup validator verifies deterministic mode-specific team grouping": "TournamentSlotLayout.hasValidLayout(record.tournamentMode, record.tournamentFormat, recordSlots)" in backup,
    "Legacy backup schemas 7 through 11 remain supported": all(str(n) in compat for n in (7, 8, 9, 10, 11)) and "CURRENT_DATABASE_SCHEMA = 12" in compat,
}

# Execute migration 10→11 against the minimal pre-upgrade tables, with actual 48 legacy rows.
migration = re.search(r"private val MIGRATION_10_11 = object : Migration\(10, 11\) \{\s*override fun migrate\(db: SupportSQLiteDatabase\) \{(.*?)\n\s*\}\n\s*\}", db, re.S)
if migration:
    statements = re.findall(r'db\.execSQL\("((?:\\.|[^"\\])*)"\)', migration.group(1))
    sqlite = sqlite3.connect(":memory:")
    sqlite.executescript("""
      CREATE TABLE records (id TEXT PRIMARY KEY, record_name TEXT NOT NULL);
      CREATE TABLE record_player_slots (record_id TEXT NOT NULL, slot_number INTEGER NOT NULL, PRIMARY KEY(record_id,slot_number));
      INSERT INTO records VALUES ('legacy','Old Solo');
    """)
    sqlite.executemany("INSERT INTO record_player_slots VALUES ('legacy',?)", [(n,) for n in range(1,49)])
    try:
        for sql in statements:
            sqlite.execute(bytes(sql, "utf-8").decode("unicode_escape"))
        migrated = sqlite.execute("SELECT tournament_mode,tournament_format FROM records WHERE id='legacy'").fetchone()
        slot_count = sqlite.execute("SELECT COUNT(*) FROM record_player_slots WHERE record_id='legacy'").fetchone()[0]
        mapping = sqlite.execute("SELECT team_number,team_member_position FROM record_player_slots WHERE record_id='legacy' AND slot_number=1").fetchone()
        checks["Migration preserves existing rows as BR/SOLO with all 48 slots"] = migrated == ("BR", "SOLO") and slot_count == 48 and mapping == (None, None)
    finally:
        sqlite.close()
else:
    checks["Migration preserves existing rows as BR/SOLO with all 48 slots"] = False

for name, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
print(f"\nBR team-slot contract: {sum(checks.values())}/{len(checks)} checks passed")
if not all(checks.values()):
    raise SystemExit(1)
