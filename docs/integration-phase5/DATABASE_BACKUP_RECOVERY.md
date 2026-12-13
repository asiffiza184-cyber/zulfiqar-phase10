# Integration Phase 5 — Database Migration & Backup/Restore Reconciliation

**Canonical app baseline:** `0.21.0-hybrid`  
**Room schema:** `9` (unchanged)  
**Portable backup DB schemas accepted:** `7`, `8`, `9`  
**Record synchronization:** disabled

## Scope

This integration phase hardens the existing Room migration chain and the existing encrypted backup/restore path. It does not introduce a database schema migration, new user-facing features, or record synchronization.

## Changes

### 1. Explicit historical-backup compatibility

- Centralized portable backup schema support in `BackupSchemaCompatibility`.
- Schema 7 predates immutable record-slot player-name/UID snapshots. Restore may seed those missing historical values from the player registry for schema 7 only.
- Schema 8 already contains the historical snapshot columns. Restore now preserves schema 8 values exactly, including null values, instead of substituting a player's current profile identity.
- Schema 9 remains the current database backup schema.

### 2. Restore always requires a verified rollback snapshot

- `EncryptedBackupRepository.applyRestore` validates the selected backup before doing anything destructive.
- The repository then calls a mandatory `createVerifiedSafetySnapshot` callback.
- Only after the callback completes does the repository invoke the database restore target.
- `AppRuntime` wires the callback to `AutomaticBackupService.createVerifiedBackup()`.
- This enforcement is at the repository boundary, not just inside `MainActivity`, so future restore entry points cannot accidentally skip the pre-restore snapshot.
- A failed safety-snapshot operation prevents the restore from starting.

### 3. SQLite integrity checks

- Snapshot creation runs `PRAGMA quick_check` and `PRAGMA foreign_key_check` while Room holds the database transaction.
- Restore performs the same checks before its Room transaction is committed.
- A failed check throws inside the transaction so the replacement rolls back to the previous database state.

### 4. Restore validation and journal preservation

- Backup validation now checks player archive-state consistency, positive timestamps, normalized record names/lifecycle transitions, assigned-slot state, audit event structure, and sync journal metadata before restore. It does not assume wall-clock timestamps are monotonic, because a device clock may be adjusted between record edits.
- Redundant parsing of audit/version/metadata rows has been removed.
- The pending sync journal is restored with its original state. An `ERROR` row is no longer silently changed to `PENDING`; it cannot become newly eligible for a future push merely because a backup was restored.
- Existing device/change IDs are kept for any preserved journal records. The application still has its record-sync gate disabled.

### 5. Restore completion behavior

- A local audit-log write failure after a successful database restore does not mask the successful restore or prevent the UI from clearing preview buffers.
- The existing explicit confirmation screen remains required.
- Restore still replaces the Room tables in a single transaction.

## Room migration chain

The live Room database remains schema 9. All migrations `1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9` remain registered in `ZulfiqarDatabase`. There is no destructive migration fallback.

The Phase 5 migration test extracts the SQL statements from the actual Kotlin migration definitions, executes them sequentially against an in-memory SQLite database, and checks that existing player identity, a 48-slot record, match statistics, scoring settings, pending journal entries, audit history, version metadata, and foreign-key integrity survive the full upgrade.

## Verification

Run from the project root:

```bash
bash tools/validation/run_repository_checks.sh
```

Phase-specific checks:

```bash
python3 tools/validation/test_phase5_migration_backup_recovery.py
python3 tools/validation/test_phase7_backup_contract.py
python3 tools/validation/test_migration_7_8.py
python3 tools/validation/test_migration_8_9.py
```

`BackupSchemaCompatibility.kt` also has a standalone Kotlin smoke test in the preparation environment.

## Known release limitations

- The Android Gradle build, Room/KSP code generation, emulator run, and physical Android-device restore test remain pending unless run in Android Studio with Android SDK Platform 37, JDK 17, and the pinned Gradle toolchain.
- Live Room/SQLite is not SQLCipher-encrypted at rest. Encrypted portable and automatic backup files do not change that fact.
- Automatic snapshots are installation-bound and stored in `noBackupFilesDir`; a portable `.zfqbackup` plus its separate passphrase is still required for reinstall/device migration.
- WorkManager scheduling is best-effort and may be deferred by Android power management.
- Record push/pull synchronization remains disabled.
