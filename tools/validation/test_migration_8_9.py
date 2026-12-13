#!/usr/bin/env python3
"""SQLite contract test for the non-destructive Room 8 -> 9 record lifecycle migration."""
import sqlite3

conn = sqlite3.connect(":memory:")
conn.execute("CREATE TABLE records (id TEXT NOT NULL PRIMARY KEY, display_id TEXT NOT NULL, record_name TEXT NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, kills_weight INTEGER NOT NULL DEFAULT 50, damage_weight INTEGER NOT NULL DEFAULT 30, survival_weight INTEGER NOT NULL DEFAULT 20)")
conn.execute("CREATE UNIQUE INDEX index_records_display_id ON records(display_id)")
conn.execute("INSERT INTO records VALUES ('r1','ZFQ-001','Old record',100,100,50,30,20)")
conn.executescript("""
ALTER TABLE records ADD COLUMN lifecycle_status TEXT NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE records ADD COLUMN finalized_at INTEGER;
ALTER TABLE records ADD COLUMN archived_at INTEGER;
ALTER TABLE records ADD COLUMN status_before_archive TEXT;
ALTER TABLE records ADD COLUMN reopened_at INTEGER;
ALTER TABLE records ADD COLUMN reopen_reason TEXT;
""")
row = conn.execute("SELECT id, lifecycle_status, finalized_at, archived_at FROM records WHERE id='r1'").fetchone()
assert row == ('r1', 'ACTIVE', None, None), row
# Newly created records should receive the exact same lifecycle default.
conn.execute("INSERT INTO records (id,display_id,record_name,created_at,updated_at) VALUES ('r2','ZFQ-002','New record',101,101)")
assert conn.execute("SELECT lifecycle_status FROM records WHERE id='r2'").fetchone() == ('ACTIVE',)
conn.execute("UPDATE records SET lifecycle_status='FINALIZED', finalized_at=200 WHERE id='r1'")
conn.execute("UPDATE records SET status_before_archive=lifecycle_status, lifecycle_status='ARCHIVED', archived_at=300 WHERE id='r1'")
conn.execute("UPDATE records SET lifecycle_status=COALESCE(status_before_archive,'ACTIVE'), status_before_archive=NULL, archived_at=NULL WHERE id='r1'")
row = conn.execute("SELECT lifecycle_status, finalized_at, archived_at, status_before_archive FROM records WHERE id='r1'").fetchone()
assert row == ('FINALIZED', 200, None, None), row
# Reopen keeps the previous finalization timestamp as historical metadata, then a second
# finalization can replace it with a fresh finalization time.
conn.execute("UPDATE records SET lifecycle_status='ACTIVE', reopened_at=400, reopen_reason='Corrected typo' WHERE id='r1'")
conn.execute("UPDATE records SET lifecycle_status='FINALIZED', finalized_at=500 WHERE id='r1'")
assert conn.execute("SELECT lifecycle_status, finalized_at, reopen_reason FROM records WHERE id='r1'").fetchone() == ('FINALIZED', 500, 'Corrected typo')
print("PASS: migration 8->9 preserves existing records, defaults new records ACTIVE, and supports lock/archive/restore/reopen")
