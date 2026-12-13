"""Offline verification of the Room 7 -> 8 player identity snapshot migration."""
import sqlite3
import unittest


class Migration78Tests(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.execute("CREATE TABLE players (id TEXT PRIMARY KEY, player_name TEXT NOT NULL, free_fire_uid TEXT NOT NULL)")
        self.db.execute("""CREATE TABLE record_player_slots (
            record_id TEXT NOT NULL, slot_number INTEGER NOT NULL, player_id TEXT,
            PRIMARY KEY(record_id, slot_number)
        )""")
        self.db.execute("INSERT INTO players VALUES ('p1', 'Alpha', '123456789')")
        self.db.execute("INSERT INTO players VALUES ('p2', 'Beta', '987654321')")
        self.db.execute("INSERT INTO record_player_slots VALUES ('r1', 1, 'p1')")
        self.db.execute("INSERT INTO record_player_slots VALUES ('r1', 2, NULL)")

    def tearDown(self):
        self.db.close()

    def migrate(self):
        self.db.execute("ALTER TABLE record_player_slots ADD COLUMN player_name_snapshot TEXT")
        self.db.execute("ALTER TABLE record_player_slots ADD COLUMN free_fire_uid_snapshot TEXT")
        self.db.execute("""
            UPDATE record_player_slots
            SET player_name_snapshot = (
                    SELECT player_name FROM players WHERE players.id = record_player_slots.player_id
                ),
                free_fire_uid_snapshot = (
                    SELECT free_fire_uid FROM players WHERE players.id = record_player_slots.player_id
                )
            WHERE player_id IS NOT NULL
        """)

    def test_adds_snapshot_columns(self):
        self.migrate()
        columns = {row[1] for row in self.db.execute("PRAGMA table_info(record_player_slots)")}
        self.assertIn("player_name_snapshot", columns)
        self.assertIn("free_fire_uid_snapshot", columns)

    def test_backfills_existing_assignment(self):
        self.migrate()
        row = self.db.execute("SELECT player_name_snapshot, free_fire_uid_snapshot FROM record_player_slots WHERE slot_number=1").fetchone()
        self.assertEqual(row, ("Alpha", "123456789"))

    def test_empty_slot_remains_without_identity(self):
        self.migrate()
        row = self.db.execute("SELECT player_name_snapshot, free_fire_uid_snapshot FROM record_player_slots WHERE slot_number=2").fetchone()
        self.assertEqual(row, (None, None))

    def test_profile_edit_does_not_rewrite_historical_snapshot(self):
        self.migrate()
        self.db.execute("UPDATE players SET player_name='Alpha New', free_fire_uid='1111122222' WHERE id='p1'")
        row = self.db.execute("""
            SELECT COALESCE(s.player_name_snapshot, p.player_name),
                   COALESCE(s.free_fire_uid_snapshot, p.free_fire_uid)
            FROM record_player_slots s JOIN players p ON p.id=s.player_id
            WHERE s.record_id='r1' AND s.slot_number=1
        """).fetchone()
        self.assertEqual(row, ("Alpha", "123456789"))


    def test_record_slot_query_prefers_saved_identity(self):
        self.migrate()
        self.db.execute("UPDATE players SET player_name='Alpha Updated', free_fire_uid='1111122222' WHERE id='p1'")
        row = self.db.execute("""
            SELECT COALESCE(s.player_name_snapshot, p.player_name),
                   COALESCE(s.free_fire_uid_snapshot, p.free_fire_uid)
            FROM record_player_slots s LEFT JOIN players p ON p.id=s.player_id
            WHERE s.record_id='r1' AND s.slot_number=1
        """).fetchone()
        self.assertEqual(row, ("Alpha", "123456789"))

    def test_player_history_query_uses_identity_at_record(self):
        self.migrate()
        self.db.execute("UPDATE players SET player_name='Alpha Updated', free_fire_uid='1111122222' WHERE id='p1'")
        row = self.db.execute("""
            SELECT COALESCE(s.player_name_snapshot, p.player_name),
                   COALESCE(s.free_fire_uid_snapshot, p.free_fire_uid)
            FROM record_player_slots s
            INNER JOIN players p ON p.id=s.player_id
            WHERE s.player_id='p1'
        """).fetchone()
        self.assertEqual(row, ("Alpha", "123456789"))

    def test_new_slot_can_store_assignment_snapshot(self):
        self.migrate()
        self.db.execute("UPDATE record_player_slots SET player_id='p2', player_name_snapshot='Beta', free_fire_uid_snapshot='987654321' WHERE slot_number=2")
        row = self.db.execute("SELECT player_name_snapshot, free_fire_uid_snapshot FROM record_player_slots WHERE slot_number=2").fetchone()
        self.assertEqual(row, ("Beta", "987654321"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
