#!/usr/bin/env python3
"""Phase 6 CS integration and actual SQLite query checks."""
from pathlib import Path
import re
import sqlite3

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

layout = read("app/src/main/java/com/zulfiqaresports/app/domain/CsMatchLayout.kt")
dispatch = read("app/src/main/java/com/zulfiqaresports/app/domain/TournamentSlotLayout.kt")
outcome = read("app/src/main/java/com/zulfiqaresports/app/domain/CsMatchOutcome.kt")
repo = read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt")
vm = read("app/src/main/java/com/zulfiqaresports/app/ui/records/RecordWorkflowViewModel.kt")
new_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/NewRecordScreen.kt")
editor = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/RecordEditorScreen.kt")
match_result = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/CsMatchResultScreen.kt")
ranking = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/CsTeamRankingScreen.kt")
validator = read("app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt")
png = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPngRenderer.kt")
pdf = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPdfRenderer.kt")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")
sync_store = read("app/src/main/java/com/zulfiqaresports/app/sync/data/RoomLocalSyncStore.kt")
sync_journal = read("app/src/main/java/com/zulfiqaresports/app/sync/data/RoomChangeJournal.kt")
sync_ui = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/ServerConnectionScreen.kt")
dao = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordDao.kt")
records_ui = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/RecordsScreen.kt")
home_ui = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/HomeScreen.kt")
results_ui = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/ResultsScreen.kt")
db = read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt")

checks = {
    "CS exposes exactly 1v1, 2v2, 3v3 and 4v4": all(x in layout for x in ['ONE_V_ONE = "1V1"', 'TWO_V_TWO = "2V2"', 'THREE_V_THREE = "3V3"', 'FOUR_V_FOUR = "4V4"']),
    "Every CS format creates two fixed-size teams": "const val TEAM_COUNT = 2" in layout and "playerCapacity(format: String): Int = TEAM_COUNT * teamSize(format)" in layout,
    "Shared slot dispatcher handles BR and CS independently": '"BR" -> format.uppercase() in BrTeamLayout.supportedFormats()' in dispatch and '"CS" -> format.uppercase() in CsMatchLayout.supportedFormats()' in dispatch,
    "Tournament creation presents all CS formats and Lone Wolf formats": all(f'FormatOption(CsMatchLayout.{k}' in new_screen for k in ("ONE_V_ONE", "TWO_V_TWO", "THREE_V_THREE", "FOUR_V_FOUR")) and '"LONE_WOLF"' in new_screen and "loneWolfFormatOptions" in new_screen,
    "CS editor uses exact format capacity and team grouping": "TournamentSlotLayout.playerCapacity(mode, format)" in editor and "TournamentSlotLayout.teamCount(mode, format)" in editor and '"CS"' in editor,
    "CS outcome requires complete roster and exactly one Booyah winner": "allPlayersAssigned" in outcome and "booyahTeams.singleOrNull()" in outcome and "val final = rosterComplete && winner != null" in outcome,
    "CS winner persistence records winner and runner-up in existing team rows": "suspend fun saveCsWinner" in repo and "updateTeamPlacement(recordId, winnerTeamNumber, 1" in repo and "updateTeamBooyah(recordId, winnerTeamNumber, true" in repo,
    "ViewModel exposes CS outcome and winner action": "activeCsOutcome" in vm and "fun selectCsWinner" in vm,
    "CS result selection is separate from BR points": "CS MATCH RESULT" in match_result and "Booyah" in match_result and "Koi BR placement" in match_result,
    "CS ranking has separate finalize/reopen/archive workflow": "CS TEAM RESULTS" in ranking and "Finalize" in ranking and "REOPEN WITH REASON" in ranking,
    "Result validator rejects BR points in CS reports": "private fun validateCs" in validator and "CS report must not contain BR scoring values" in validator,
    "PNG and PDF exporters dispatch CS team report": "renderCsTeamReport" in png and "writeCsTeamReport" in pdf,
    "MainActivity routes CS to dedicated match result and ranking": "Destination.CS_MATCH_RESULT" in main and "CsTeamRankingScreen" in main,
    "Backup validator uses mode-specific CS layout and capacity": "TournamentSlotLayout.hasValidLayout(record.tournamentMode, record.tournamentFormat, recordSlots)" in backup and "TournamentSlotLayout.playerCapacity(record.tournamentMode, record.tournamentFormat)" in backup,
    "Server sync refuses unsupported team-mode data rather than dropping outcomes": 'record.tournamentMode != "BR" || record.tournamentFormat != "SOLO"' in sync_journal and 'record.tournamentFormat == "SOLO"' in sync_store and "team mode data stays local" in sync_ui.lower(),
    "Record list DTO exposes dynamic capacity and CS completion": "playerCapacity: Int" in dao and "resultComplete: Boolean" in dao and "record_teams rt" in dao,
    "Home and record cards show selected format capacity": "row.playerCapacity" in records_ui and "row.playerCapacity" in home_ui and "row.record.tournamentFormat" in records_ui,
    "Lifetime leaderboard remains BR Solo only": "WHERE records.tournament_mode = 'BR' AND records.tournament_format = 'SOLO'" in dao,
    "CS does not require a database schema bump": "version = ZFQ_DATABASE_SCHEMA_VERSION" in db and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in db and "Migration(12, 13)" not in db,
    "CS remains local-first with encrypted backup notice": "TEAM MODE DATA STAYS LOCAL" in sync_ui and "encrypted backup/restore" in sync_ui,
    "CS and all BR cards avoid fixed 48-player UI counts": "${row.filledCount}/48 players" not in records_ui and "${row.filledCount}/48 players" not in home_ui,
}

# Extract and execute the actual Room observeRecords SQL against SQLite fixtures.
query_match = re.search(
    r'@Query\(\s*"""\s*(SELECT records\.\*.*?ORDER BY records\.created_at DESC)\s*"""\s*\)\s*fun observeRecords',
    dao, re.S
)
checks["Record list query is extractable for SQLite validation"] = query_match is not None
if query_match:
    sql = query_match.group(1)
    dbx = sqlite3.connect(":memory:")
    dbx.executescript("""
      CREATE TABLE records(id TEXT PRIMARY KEY, created_at INTEGER, scoring_version INTEGER, tournament_mode TEXT, tournament_format TEXT);
      CREATE TABLE record_player_slots(record_id TEXT, player_id TEXT, kills INTEGER, elimination_number INTEGER, damage INTEGER, survival_seconds INTEGER, booyah INTEGER);
      CREATE TABLE record_teams(record_id TEXT, team_number INTEGER, placement_number INTEGER, booyah INTEGER);
    """)
    for index, (fmt, count) in enumerate((("1V1", 2), ("2V2", 4), ("3V3", 6), ("4V4", 8))):
        rid = f"cs-{fmt}"
        dbx.execute("INSERT INTO records VALUES(?,?,?,?,?)", (rid, index + 1, 2, "CS", fmt))
        dbx.executemany("INSERT INTO record_player_slots VALUES(?,?,NULL,NULL,NULL,NULL,NULL)", [(rid, f"{rid}-p{i}") for i in range(1, count + 1)])
        dbx.executemany("INSERT INTO record_teams VALUES(?,?,?,?)", [(rid, 1, 1, 1), (rid, 2, 2, 0)])
    dbx.execute("INSERT INTO records VALUES('cs-pending',10,2,'CS','4V4')")
    dbx.executemany("INSERT INTO record_player_slots VALUES('cs-pending',?,NULL,NULL,NULL,NULL,NULL)", [(f"pending-{i}",) for i in range(1, 9)])
    dbx.executemany("INSERT INTO record_teams VALUES('cs-pending',?,NULL,?)", [(1, 0), (2, 0)])
    dbx.execute("INSERT INTO records VALUES('br-solo',20,2,'BR','SOLO')")
    dbx.executemany("INSERT INTO record_player_slots VALUES('br-solo',?,?,?,NULL,NULL,?)", [(f"br-{i}", 0, i, 1 if i == 1 else 0) for i in range(1, 49)])
    dbx.execute("INSERT INTO records VALUES('br-duo',30,2,'BR','DUO')")
    dbx.executemany("INSERT INTO record_player_slots VALUES('br-duo',?,?,NULL,NULL,NULL,NULL)", [(f"duo-{i}", 0) for i in range(1, 49)])
    dbx.executemany("INSERT INTO record_teams VALUES('br-duo',?,NULL,0)", [(i,) for i in range(1, 25)])
    rows = {row[0]: row for row in dbx.execute(sql).fetchall()}
    for fmt, count in (("1V1", 2), ("2V2", 4), ("3V3", 6), ("4V4", 8)):
        row = rows[f"cs-{fmt}"]
        ok = row[-2] == count and row[-1] == 1 and row[5] == count
        checks[f"SQLite list query: CS {fmt} capacity and winner completion"] = ok
    pending = rows["cs-pending"]
    checks["SQLite list query: complete CS roster without Booyah stays incomplete"] = pending[-2] == 8 and pending[-1] == 0
    solo = rows["br-solo"]
    checks["SQLite list query: BR Solo requires 48 stats, unique positions and one Booyah"] = solo[-2] == 48 and solo[-1] == 1
    duo = rows["br-duo"]
    checks["SQLite list query: BR Duo remains incomplete until all team placements exist"] = duo[-2] == 48 and duo[-1] == 0
    dbx.executemany("UPDATE record_teams SET placement_number=? WHERE record_id='br-duo' AND team_number=?", [(i, i) for i in range(1, 25)])
    dbx.execute("UPDATE record_teams SET booyah=1 WHERE record_id='br-duo' AND placement_number=1")
    duo_final = {row[0]: row for row in dbx.execute(sql).fetchall()}["br-duo"]
    checks["SQLite list query: BR Duo ready requires complete placements and one Booyah"] = duo_final[-1] == 1
    dbx.close()

for name, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
print(f"\nPhase 6 CS integration regression: {sum(checks.values())}/{len(checks)} checks passed")
if not all(checks.values()):
    raise SystemExit(1)
