#!/usr/bin/env python3
"""Phase 5: exercise the actual Room migration SQL and backup/restore safety contract."""
from __future__ import annotations

import re
import sqlite3
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DB_KT = ROOT / "app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt"
ADAPTER = ROOT / "app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt"
SCHEMA_COMPAT = ROOT / "app/src/main/java/com/zulfiqaresports/app/security/backup/BackupSchemaCompatibility.kt"
REPOSITORY = ROOT / "app/src/main/java/com/zulfiqaresports/app/security/backup/EncryptedBackupRepository.kt"
APP_RUNTIME = ROOT / "app/src/main/java/com/zulfiqaresports/app/AppRuntime.kt"
MAIN_ACTIVITY = ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt"


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def extract_room_migrations(source: str) -> dict[tuple[int, int], list[str]]:
    migrations: dict[tuple[int, int], list[str]] = {}
    block_pattern = re.compile(
        r"private val MIGRATION_(\d+)_(\d+) = object : Migration\(\d+, \d+\) \{\s*"
        r"override fun migrate\(db: SupportSQLiteDatabase\) \{(.*?)\n\s*\}\n\s*\}",
        re.S,
    )
    statement_pattern = re.compile(
        r'db\.execSQL\(\s*(?:"""(.*?)"""\.trimIndent\(\)|"((?:\\.|[^"\\])*)")\s*\)',
        re.S,
    )
    for match in block_pattern.finditer(source):
        key = (int(match.group(1)), int(match.group(2)))
        statements: list[str] = []
        for statement in statement_pattern.finditer(match.group(3)):
            raw = statement.group(1)
            simple = statement.group(2)
            statements.append(raw if raw is not None else bytes(simple, "utf-8").decode("unicode_escape"))
        migrations[key] = statements
    return migrations


class Phase5MigrationAndRecoveryTests(unittest.TestCase):
    def setUp(self) -> None:
        self.db_source = read(DB_KT)
        self.adapter = read(ADAPTER)
        self.compat = read(SCHEMA_COMPAT)
        self.repo = read(REPOSITORY)
        self.runtime = read(APP_RUNTIME)
        self.main = read(MAIN_ACTIVITY)

    def test_room_migration_chain_is_complete_and_registered(self) -> None:
        migrations = extract_room_migrations(self.db_source)
        expected = {(version, version + 1) for version in range(1, 12)}
        self.assertEqual(expected, set(migrations))
        self.assertIn("version = ZFQ_DATABASE_SCHEMA_VERSION", self.db_source)
        self.assertIn("const val ZFQ_DATABASE_SCHEMA_VERSION = 12", self.db_source)
        registration = re.search(r"\.addMigrations\(([^)]*)\)", self.db_source)
        self.assertIsNotNone(registration)
        registered = set(re.findall(r"MIGRATION_(\d+_\d+)", registration.group(1)))
        self.assertEqual({f"{a}_{b}" for a, b in expected}, registered)
        self.assertNotIn("fallbackToDestructiveMigration", self.db_source)
        self.assertNotIn("fallbackToDestructiveMigration", read(ROOT / "app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt"))

    def test_actual_room_sql_migrates_existing_rows_through_schema_twelve(self) -> None:
        migrations = extract_room_migrations(self.db_source)
        db = sqlite3.connect(":memory:")
        db.execute("PRAGMA foreign_keys = ON")
        try:
            # Phase 1 player table, as carried into the schema-1 database by the app.
            db.executescript("""
                CREATE TABLE players (
                    id TEXT NOT NULL PRIMARY KEY,
                    player_name TEXT NOT NULL,
                    phone_number TEXT NOT NULL,
                    free_fire_uid TEXT NOT NULL,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL,
                    is_archived INTEGER NOT NULL DEFAULT 0,
                    archived_at INTEGER
                );
                CREATE UNIQUE INDEX index_players_free_fire_uid ON players(free_fire_uid);
                INSERT INTO players VALUES ('player-1','Alpha','+923001234567','123456789',100,100,0,NULL);
            """)

            for version in range(1, 11):
                for statement in migrations[(version, version + 1)]:
                    db.execute(statement)
                if version == 1:
                    db.execute("INSERT INTO records (id,display_id,record_name,created_at,updated_at) VALUES ('record-1','ZFQ-001','Legacy Match',200,200)")
                    db.executemany(
                        "INSERT INTO record_player_slots (record_id,slot_number,player_id,assigned_at,updated_at) VALUES ('record-1',?,?,?,?)",
                        [(slot, 'player-1' if slot == 1 else None, 210 if slot == 1 else None, 210) for slot in range(1, 49)],
                    )
                elif version == 2:
                    db.execute("UPDATE record_player_slots SET kills=7, damage=850, survival_seconds=1200, booyah=0, stats_updated_at=220 WHERE slot_number=1")
                elif version == 4:
                    db.execute("INSERT INTO sync_queue (changeId,deviceId,entityType,entityId,baseVersion,version,operation,payloadJson,createdAtEpochMillis,state,lastError) VALUES ('change-1','device-1','player','player-1',0,1,'UPSERT','{}',230,'ERROR','retry later')")
                elif version == 5:
                    db.execute("INSERT INTO admin_audit_log (eventId,actorId,actorRole,action,targetType,targetId,safeMetadataJson,createdAtEpochMillis) VALUES ('event-1','local-owner','OWNER','player.created','player','player-1','{}',240)")
                elif version == 6:
                    db.execute("INSERT INTO sync_entity_versions VALUES ('player','player-1',1)")
                    db.execute("INSERT INTO sync_metadata VALUES ('pull_cursor',0)")
                elif version == 7:
                    db.execute("UPDATE players SET player_name='Alpha Updated',free_fire_uid='987654321',updated_at=250 WHERE id='player-1'")

            # Create representative Duo and Squad records at schema 11. The 11->12
            # migration must add team result rows without changing the historical Solo record.
            db.execute("""INSERT INTO records (id,display_id,record_name,created_at,updated_at,tournament_mode,tournament_format)
                          VALUES ('record-duo','ZFQ-002','Duo Match',300,300,'BR','DUO')""")
            db.execute("""INSERT INTO records (id,display_id,record_name,created_at,updated_at,tournament_mode,tournament_format)
                          VALUES ('record-squad','ZFQ-003','Squad Match',400,400,'BR','SQUAD')""")
            for rid, size in (("record-duo", 2), ("record-squad", 4)):
                db.executemany(
                    "INSERT INTO record_player_slots (record_id,slot_number,updated_at,team_number,team_member_position) VALUES (?,?,?,?,?)",
                    [(rid, slot, 300 if rid == "record-duo" else 400, ((slot - 1) // size) + 1, ((slot - 1) % size) + 1) for slot in range(1, 49)],
                )
            for statement in migrations[(11, 12)]:
                db.execute(statement)

            player = db.execute("SELECT player_name,free_fire_uid FROM players WHERE id='player-1'").fetchone()
            slot = db.execute("SELECT player_id,player_name_snapshot,free_fire_uid_snapshot,kills,damage,survival_seconds FROM record_player_slots WHERE record_id='record-1' AND slot_number=1").fetchone()
            self.assertEqual(('Alpha Updated','987654321'), player)
            self.assertEqual(('player-1','Alpha','123456789',7,850,1200), slot)
            self.assertEqual(48, db.execute("SELECT COUNT(*) FROM record_player_slots WHERE record_id='record-1'").fetchone()[0])
            self.assertEqual(('BR', 'SOLO'), db.execute("SELECT tournament_mode,tournament_format FROM records WHERE id='record-1'").fetchone())
            self.assertEqual((None, None), db.execute("SELECT team_number,team_member_position FROM record_player_slots WHERE record_id='record-1' AND slot_number=1").fetchone())
            self.assertEqual(0, db.execute("SELECT COUNT(*) FROM record_teams WHERE record_id='record-1'").fetchone()[0])
            self.assertEqual(24, db.execute("SELECT COUNT(*) FROM record_teams WHERE record_id='record-duo'").fetchone()[0])
            self.assertEqual(12, db.execute("SELECT COUNT(*) FROM record_teams WHERE record_id='record-squad'").fetchone()[0])
            self.assertEqual(48, db.execute("SELECT COUNT(*) FROM record_player_slots WHERE record_id='record-duo'").fetchone()[0])
            self.assertEqual(48, db.execute("SELECT COUNT(*) FROM record_player_slots WHERE record_id='record-squad'").fetchone()[0])
            self.assertEqual((50,30,20,'ACTIVE'), db.execute("SELECT kills_weight,damage_weight,survival_weight,lifecycle_status FROM records WHERE id='record-1'").fetchone())
            self.assertEqual(1, db.execute("SELECT COUNT(*) FROM scoring_settings WHERE id='default'").fetchone()[0])
            self.assertEqual('ERROR', db.execute("SELECT state FROM sync_queue WHERE changeId='change-1'").fetchone()[0])
            self.assertEqual(1, db.execute("SELECT COUNT(*) FROM admin_audit_log WHERE eventId='event-1'").fetchone()[0])
            self.assertEqual(1, db.execute("SELECT version FROM sync_entity_versions WHERE entityType='player' AND entityId='player-1'").fetchone()[0])
            self.assertEqual([], db.execute("PRAGMA foreign_key_check").fetchall())
            self.assertEqual(('ok',), db.execute("PRAGMA quick_check").fetchone())
        finally:
            db.close()

    def test_schema_eight_identity_snapshots_are_not_replaced_by_current_registry(self) -> None:
        self.assertIn("fun shouldBackfillHistoricalIdentitySnapshots(schemaVersion: Int): Boolean =", self.compat)
        self.assertIn("schemaVersion == LEGACY_SCHEMA_WITHOUT_IDENTITY_SNAPSHOTS", self.compat)
        self.assertIn("shouldBackfillHistoricalIdentitySnapshots(backup.schemaVersion)", self.adapter)
        self.assertNotIn("backup.schemaVersion < DATABASE_SCHEMA_VERSION", self.adapter)

    def test_restore_safety_snapshot_is_enforced_in_repository_not_only_ui(self) -> None:
        self.assertIn("createVerifiedSafetySnapshot: suspend () -> Unit", self.repo)
        validate_index = self.repo.index("restoreTarget.validate(backup)", self.repo.index("suspend fun applyRestore"))
        snapshot_index = self.repo.index("createVerifiedSafetySnapshot()", self.repo.index("suspend fun applyRestore"))
        restore_index = self.repo.index("restoreTarget.restore(backup)", self.repo.index("suspend fun applyRestore"))
        self.assertLess(validate_index, snapshot_index)
        self.assertLess(snapshot_index, restore_index)
        self.assertIn("AutomaticBackupService(appContext).createVerifiedBackup()", self.runtime)
        self.assertIn("AppRuntime.backupRepository(context).applyRestore(backup, confirmed = true)", self.main)

    def test_database_integrity_is_checked_before_snapshot_and_before_restore_commit(self) -> None:
        self.assertGreaterEqual(self.adapter.count("verifyDatabaseIntegrity()"), 3)
        self.assertIn('PRAGMA quick_check', self.adapter)
        self.assertIn('PRAGMA foreign_key_check', self.adapter)
        self.assertIn("transaction will be rolled back", self.adapter)

    def test_restore_preserves_sync_journal_state_instead_of_requeueing_errors(self) -> None:
        self.assertIn("val queue = readQueue(backup)", self.adapter)
        self.assertNotIn('row.copy(state = if (row.state == "ERROR") "PENDING"', self.adapter)
        self.assertIn("an ERROR row must not", self.adapter)

    def test_restore_audit_failure_cannot_mask_successful_restore(self) -> None:
        self.assertIn('runCatching {\n                            val actor = AuditActorStore.current(context)', self.main)
        self.assertIn('"Restore complete. Local database was replaced transactionally."', self.main)


if __name__ == "__main__":
    unittest.main(verbosity=2)
