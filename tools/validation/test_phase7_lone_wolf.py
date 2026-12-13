#!/usr/bin/env python3
"""Phase 7 Lone Wolf integration and actual SQLite record-list checks."""
from pathlib import Path
import re
import sqlite3

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

layout = read("app/src/main/java/com/zulfiqaresports/app/domain/LoneWolfMatchLayout.kt")
outcome = read("app/src/main/java/com/zulfiqaresports/app/domain/LoneWolfMatchOutcome.kt")
dispatch = read("app/src/main/java/com/zulfiqaresports/app/domain/TournamentSlotLayout.kt")
repo = read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt")
vm = read("app/src/main/java/com/zulfiqaresports/app/ui/records/RecordWorkflowViewModel.kt")
new_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/NewRecordScreen.kt")
editor = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/RecordEditorScreen.kt")
match_result = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/LoneWolfMatchResultScreen.kt")
ranking = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/LoneWolfTeamRankingScreen.kt")
validator = read("app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt")
png = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPngRenderer.kt")
pdf = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPdfRenderer.kt")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")
dao = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordDao.kt")

checks = {
    "Lone Wolf exposes exactly 1v1 and 2v2": 'ONE_V_ONE = "1V1"' in layout and 'TWO_V_TWO = "2V2"' in layout and 'setOf(ONE_V_ONE, TWO_V_TWO)' in layout,
    "1v1 creates two one-member teams": "fun teamSize(format: String): Int" in layout and "ONE_V_ONE -> 1" in layout and "TEAM_COUNT = 2" in layout,
    "2v2 creates two two-member teams": "TWO_V_TWO -> 2" in layout and "TEAM_COUNT * teamSize(format)" in layout,
    "Shared dispatcher handles Lone Wolf independently": '"LONE_WOLF" -> format.uppercase() in LoneWolfMatchLayout.supportedFormats()' in dispatch and '"LONE_WOLF" -> LoneWolfMatchLayout.createSlots' in dispatch,
    "Tournament creation offers Lone Wolf formats": 'listOf("BR", "CS", "LONE_WOLF")' in new_screen and "loneWolfFormatOptions" in new_screen and '"LONE_WOLF" -> loneWolfFormatOptions' in new_screen,
    "Record creation persists exact Lone Wolf mode and format": '"LONE_WOLF" to "1V1"' in vm and '"LONE_WOLF" to "2V2"' in vm and "createRecord(rawName, format, mode)" in vm,
    "Editor groups slots by team and hides BR bulk statistics": '"LONE_WOLF" -> "Dono Lone Wolf teams' in editor and 'if (!isTeamFormat)' in editor and 'val modeTitle = when (mode)' in editor and 'Text(if (isTeamFormat) "$modeTitle ${format} TEAM SLOTS"' in editor,
    "Outcome requires all unique player IDs and valid unique UIDs": "playerIds.toSet().size == capacity" in outcome and "uids.toSet().size == capacity" in outcome,
    "Outcome requires two teams and manual 1/2 placements": "teamRowsComplete" in outcome and "placements.toSet() == setOf(1, 2)" in outcome,
    "Lone Wolf outcome rejects CS Booyah flags": "teamRows.all { !it.booyah }" in outcome and "resultValid" in outcome,
    "Winner selection persists winner and runner-up without Booyah": "suspend fun saveLoneWolfWinner" in repo and "updateTeamPlacement(recordId, winnerTeamNumber, 1" in repo and '"selectionType" to "admin_manual"' in repo,
    "ViewModel exposes Lone Wolf result state and winner action": "activeLoneWolfOutcome" in vm and "fun selectLoneWolfWinner" in vm,
    "Dedicated match-result screen selects manual winner": "LONE WOLF MATCH RESULT" in match_result and "selectLoneWolfWinner" in match_result and "Admin manually winning team select karega" in match_result,
    "Dedicated ranking screen supports lifecycle controls": "LONE WOLF TEAM RESULTS" in ranking and "FINALIZE & LOCK" in ranking and "REOPEN WITH REASON" in ranking,
    "Finalization validates Lone Wolf outcome separately": 'record.tournamentMode == "LONE_WOLF"' in repo and "LoneWolfMatchOutcomeCalculator.calculate" in repo,
    "Final report validates team membership and forbids scoring values": "private fun validateLoneWolf" in validator and "Lone Wolf report must not contain BR/CS scoring values" in validator,
    "MainActivity routes Lone Wolf result and ranking screens": "Destination.LONE_WOLF_MATCH_RESULT" in main and "LoneWolfTeamRankingScreen" in main,
    "Home, records and results cards display readable LONE WOLF label": all("row.record.tournamentMode.replace('_', ' ')" in read(f"app/src/main/java/com/zulfiqaresports/app/ui/screens/{name}") for name in ("HomeScreen.kt", "RecordsScreen.kt", "ResultsScreen.kt")),
    "PNG report has Lone Wolf-specific winner label": '"LONE WOLF"' in png and 'else if (team.placementNumber == 1) "WINNER" else "RUNNER-UP"' in png and "WINNING TEAM:" in png,
    "PDF report distinguishes admin-selected winner": 'if (report.tournamentMode == "CS")' in pdf and 'ADMIN SELECTED' in pdf and 'else "LONE WOLF"' in pdf,
    "Backup validator supports Lone Wolf team slots and placements": 'record.tournamentMode == "LONE_WOLF"' in backup and "Lone Wolf backup cannot contain a CS Booyah flag" in backup and "placements.toSet() == setOf(1, 2)" in backup,
    "Lifetime leaderboard excludes all non-BR-Solo records": "WHERE records.tournament_mode = 'BR' AND records.tournament_format = 'SOLO'" in dao,
}

# Execute the actual Room observeRecords query against Lone Wolf fixtures.
query_match = re.search(r'@Query\(\s*"""\s*(SELECT records\\.\*.*?ORDER BY records\\.created_at DESC)\s*"""\s*\)\s*fun observeRecords', dao, re.S)
# The source contains a literal SQL dot, so use a less escaped fallback if needed.
if not query_match:
    query_match = re.search(r'@Query\(\s*"""\s*(SELECT records\.\*.*?ORDER BY records\.created_at DESC)\s*"""\s*\)\s*fun observeRecords', dao, re.S)
checks["Record list query is extractable for SQLite validation"] = query_match is not None
if query_match:
    sql = query_match.group(1)
    db = sqlite3.connect(":memory:")
    db.executescript("""
      CREATE TABLE records(id TEXT PRIMARY KEY, created_at INTEGER, scoring_version INTEGER, tournament_mode TEXT, tournament_format TEXT);
      CREATE TABLE record_player_slots(record_id TEXT, player_id TEXT, kills INTEGER, elimination_number INTEGER, damage INTEGER, survival_seconds INTEGER, booyah INTEGER);
      CREATE TABLE record_teams(record_id TEXT, team_number INTEGER, placement_number INTEGER, booyah INTEGER);
    """)
    for fmt, count in (("1V1", 2), ("2V2", 4)):
        rid = f"lw-{fmt}"
        db.execute("INSERT INTO records VALUES(?,?,?,?,?)", (rid, 1, 2, "LONE_WOLF", fmt))
        db.executemany("INSERT INTO record_player_slots VALUES(?,?,NULL,NULL,NULL,NULL,NULL)", [(rid, f"{rid}-p{i}") for i in range(1, count + 1)])
        db.executemany("INSERT INTO record_teams VALUES(?,?,?,0)", [(rid, 1, 1), (rid, 2, 2)])
    db.execute("INSERT INTO records VALUES('lw-pending',2,2,'LONE_WOLF','2V2')")
    db.executemany("INSERT INTO record_player_slots VALUES('lw-pending',?,NULL,NULL,NULL,NULL,NULL)", [(f"pending-{i}",) for i in range(1, 5)])
    db.executemany("INSERT INTO record_teams VALUES('lw-pending',?,NULL,0)", [(1,), (2,)])
    db.execute("INSERT INTO records VALUES('lw-invalid-booyah',3,2,'LONE_WOLF','1V1')")
    db.executemany("INSERT INTO record_player_slots VALUES('lw-invalid-booyah',?,NULL,NULL,NULL,NULL,NULL)", [(f"invalid-{i}",) for i in range(1, 3)])
    db.executemany("INSERT INTO record_teams VALUES('lw-invalid-booyah',?,?,?)", [(1, 1, 1), (2, 2, 0)])
    db.execute("INSERT INTO records VALUES('lw-invalid-placement',4,2,'LONE_WOLF','1V1')")
    db.executemany("INSERT INTO record_player_slots VALUES('lw-invalid-placement',?,NULL,NULL,NULL,NULL,NULL)", [(f"bad-place-{i}",) for i in range(1, 3)])
    db.executemany("INSERT INTO record_teams VALUES('lw-invalid-placement',?,?,0)", [(1, 3), (2, 4)])
    rows = {r[0]: r for r in db.execute(sql).fetchall()}
    for fmt, count in (("1V1", 2), ("2V2", 4)):
        row = rows[f"lw-{fmt}"]
        checks[f"SQLite query: Lone Wolf {fmt} capacity and manual winner complete"] = row[-2] == count and row[-1] == 1 and row[5] == count
    pending = rows["lw-pending"]
    checks["SQLite query: complete Lone Wolf roster without winner remains incomplete"] = pending[-2] == 4 and pending[-1] == 0
    invalid = rows["lw-invalid-booyah"]
    checks["SQLite query: Lone Wolf record with CS Booyah remains incomplete"] = invalid[-1] == 0
    invalid_placement = rows["lw-invalid-placement"]
    checks["SQLite query: Lone Wolf requires exact 1st/2nd placements"] = invalid_placement[-1] == 0
    db.close()

for name, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
print(f"\nPhase 7 Lone Wolf integration: {sum(checks.values())}/{len(checks)} checks passed")
if not all(checks.values()):
    raise SystemExit(1)
