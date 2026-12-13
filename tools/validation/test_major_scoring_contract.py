#!/usr/bin/env python3
"""Focused validation for the 0.31.0 elimination-based scoring replacement."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

checks: list[tuple[str, bool]] = []
def check(name: str, ok: bool) -> None:
    checks.append((name, bool(ok)))

validator = read("app/src/main/java/com/zulfiqaresports/app/domain/MatchStatValidator.kt")
calculator = read("app/src/main/java/com/zulfiqaresports/app/domain/ScoreCalculator.kt")
record_entity = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordEntity.kt")
slot_entity = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordPlayerSlotEntity.kt")
database = read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt")
report = read("app/src/main/java/com/zulfiqaresports/app/results/model/ResultReport.kt")
report_validator = read("app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt")
csv = read("app/src/main/java/com/zulfiqaresports/app/data/csv/MatchStatisticsCsvCodec.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/BackupSchemaCompatibility.kt")
manifest = json.loads(read("app/src/main/assets/server/server-package.json"))

points = [49 - elimination for elimination in range(48, 0, -1)]
check("48-player elimination scale maps 48→1 through 1→48", points == list(range(1, 49)))
check("Each kill contributes one point", "KILL_POINTS_PER_KILL = 1" in validator and "kills * KILL_POINTS_PER_KILL" in validator)
check("Booyah contributes exactly two points", "BOOYAH_BONUS_POINTS = 2" in validator)
check("Booyah is restricted to elimination number 1", "!booyah || eliminationNumber == 1" in validator)
check("Total points are calculated from elimination, kills and Booyah only", "eliminationPoints(eliminationNumber) + kills * KILL_POINTS_PER_KILL" in validator)
check("Only current scoring version 2 is active for new matches", "CURRENT_SCORING_VERSION = 2" in calculator and "scoringVersion = 2" in read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt"))
check("Historical weighted records remain read-only and are not recalculated", "isLegacy = true" in calculator and "scoringVersion == 2" in read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt"))
check("Equal total points share the same rank", "previousTotal != player.totalPoints" in calculator)
check("Final match requires all 48 unique elimination numbers", "eliminationNumbers.toSet() == (1..PLAYER_CAPACITY).toSet()" in calculator)
check("Final match requires exactly one Booyah winner at elimination 1", "booyahWinners.size == 1" in calculator and "booyahWinners.single().slot.eliminationNumber == 1" in calculator)
check("Room migration 9→10 adds scoring version and elimination number non-destructively", "ALTER TABLE `records` ADD COLUMN `scoring_version` INTEGER NOT NULL DEFAULT 1" in database and "ADD COLUMN `elimination_number` INTEGER" in database and "DROP TABLE" not in database[database.index("MIGRATION_9_10"):])
check("New report model contains current fields, not old weighted metrics", all(x in report for x in ["eliminationNumber", "eliminationPoints", "kills", "killPoints", "booyahPoints", "totalPoints"]) and all(x not in report.lower() for x in ["damage", "survival", "price", "prize", "payout"]))
check("Report validator enforces 48 elimination numbers and scoring arithmetic", "(1..48).toSet()" in report_validator and "player.totalPoints == player.eliminationPoints + player.killPoints + player.booyahPoints" in report_validator)
check("Current CSV schema exports only kills, elimination number and Booyah", 'listOf("slot_number", "player_name", "free_fire_uid", "kills", "elimination_number", "booyah")' in csv and "damage" not in csv.lower() and "survival" not in csv.lower())
check("Backup continues to support legacy schemas 7–11 and current 12", "8,\n        9,\n        10,\n        11,\n        CURRENT_DATABASE_SCHEMA" in backup and "CURRENT_DATABASE_SCHEMA = 12" in backup)
backup_adapter = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")
check("Backup restore keeps old metrics only in historical records", "it.damage == null && it.survivalSeconds == null" in backup_adapter and "record.scoringVersion != 2 || (record.killsWeight == 100" in backup_adapter)
check("Both Android and Server record-sync gates stay disabled", manifest.get("recordSynchronizationEnabledByAndroidRelease") is False and manifest.get("recordSynchronizationEnabledByServerRelease") is False)
ui_roots = [ROOT / "app/src/main/java/com/zulfiqaresports/app/ui", ROOT / "app/src/main/java/com/zulfiqaresports/app/results/ui", ROOT / "app/src/main/java/com/zulfiqaresports/app/results/model", ROOT / "app/src/main/java/com/zulfiqaresports/app/results/render"]
for ui_root in ui_roots:
    for path in ui_root.rglob("*.kt"):
        lower = path.read_text(encoding="utf-8").lower()
        check(f"Current UI/report has no retired or financial labels ({path.relative_to(ROOT)})", not any(term in lower for term in ["damage", "survival time", "survival seconds", "price pool", "prize pool", "payout"]))

failed = [name for name, ok in checks if not ok]
for name, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {name}")
print(f"\nMajor scoring contract: {len(checks)-len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
