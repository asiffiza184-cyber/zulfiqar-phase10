#!/usr/bin/env python3
"""Static contract checks for Phase 6 Room, offline, CSV and mutation-queue wiring."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
read = lambda p: (ROOT / p).read_text(encoding="utf-8")
entity = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordEntity.kt")
database = read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt")
repo = read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt")
codec = read("app/src/main/java/com/zulfiqaresports/app/data/csv/MatchStatisticsCsvCodec.kt")
vm = read("app/src/main/java/com/zulfiqaresports/app/ui/records/RecordWorkflowViewModel.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")
backup_schema = read("app/src/main/java/com/zulfiqaresports/app/security/backup/BackupSchemaCompatibility.kt")
manifest = read("app/src/main/AndroidManifest.xml")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")

assert "version = ZFQ_DATABASE_SCHEMA_VERSION" in database and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in database and "MIGRATION_9_10" in database and "MIGRATION_10_11" in database and "MIGRATION_11_12" in database
for column in ("lifecycle_status", "finalized_at", "archived_at", "status_before_archive", "reopened_at", "reopen_reason"):
    assert f"ADD COLUMN `{column}`" in database, column
assert 'defaultValue = "\'ACTIVE\'"' in entity
assert "ScoreCalculator.calculate(record, slotRows)" in repo and "BrTeamScoring.calculate(record, slotRows, recordDao.getTeams(recordId))" in repo
assert "RecordLifecycle.FINALIZED" in repo and "RecordLifecycle.ARCHIVED" in repo
assert "reason.length in 5..240" in repo
assert all(token in codec for token in ("slot_number", "free_fire_uid", "elimination_number", "kills", "booyah"))
assert "MAX_CSV_CHARS = 1_000_000" in codec
assert "afterQuote" in codec and "Quote sirf CSV field ke start par" in codec
assert "Player name khali nahi ho sakta" in codec
assert "row.playerName.isBlank() || !row.playerName.trim().equals" in repo
assert "phone" not in codec.lower(), "CSV codec must not expose phone columns"
assert "previewStatisticsCsv" in repo and "saveBulkStatistics" in repo
assert "completion: ((Result<Unit>) -> Unit)?" in vm
assert "repository.finalizeRecord(recordId)" in vm and "repository.saveBulkStatistics(recordId, rows)" in vm
assert "DATABASE_SCHEMA_VERSION = BackupSchemaCompatibility.CURRENT_DATABASE_SCHEMA" in backup
assert "CURRENT_DATABASE_SCHEMA = 12" in backup_schema and "11," in backup_schema and "10," in backup_schema and "setOf(" in backup_schema
assert "shouldBackfillHistoricalIdentitySnapshots(backup.schemaVersion)" in backup
assert "BULK_STATISTICS" in main and "CSV_IMPORT_PREVIEW" in main
assert "android.permission.INTERNET" in manifest
network_security = read("app/src/main/res/xml/network_security_config.xml")
assert "cleartextTrafficPermitted=\"false\"" in network_security
assert "127.0.0.1" in network_security and "localhost" in network_security
print("PASS: Phase 6 static contract checks (Room, lifecycle, CSV, queue, backup, secured optional connection)")
