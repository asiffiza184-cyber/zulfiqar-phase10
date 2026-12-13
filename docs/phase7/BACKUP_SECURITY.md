# Phase 7 — Backup & Security Design

## Backup types

### Automatic local snapshot

- Created by `AutomaticBackupWorker` on a daily/weekly WorkManager schedule, or by Run Backup Now.
- Uses a random passphrase; the passphrase envelope is protected by an AES-GCM key in Android Keystore.
- Stored in `noBackupFilesDir/automatic-backups` so Android's cloud backup does not copy app-private state.
- A snapshot is not visible to restore until a pending file has been flushed, read back, byte-compared, decrypted, and accepted by `RoomDatabaseBackupAdapter.validate`.
- Keeps seven most recent successful snapshots.
- If newest snapshot is invalid, restore inspection checks older snapshots, newest first.

### Portable encrypted backup

- User enters and confirms a passphrase.
- Uses the existing `.zfqbackup` AES-GCM + PBKDF2-HMAC-SHA256 format.
- Export is reopened through the selected document URI and decrypted/validated before reporting success.
- It is designed to be moved off-device; the passphrase must be retained separately.

## Restore safety

1. Read with a fixed size cap.
2. Decrypt and validate archive integrity/manifest.
3. Validate current app schema and data constraints.
4. Ask for explicit confirmation.
5. The `EncryptedBackupRepository` creates and verifies a fresh automatic safety snapshot through a mandatory callback. This guarantee is enforced below the UI layer.
6. Apply replacement via the existing Room restore transaction; run SQLite quick-check and foreign-key check before commit.
7. Keep the preview buffers only while the confirmation flow is open; wipe on cancel/success/failure where mutable buffers are available.

## Local privacy

- App uses Room/SQLite in private app storage.
- `allowBackup=false` excludes Android's normal app-data backup path.
- `FLAG_SECURE` reduces ordinary screenshot/recents-preview exposure.
- Phone values are masked in user-facing profile screens and excluded from audit metadata.
- Live database encryption with SQLCipher is not included in this version. This limitation is deliberately explicit in UI and documentation.

## Integration Phase 5 recovery notes

Portable backups from database schemas 7, 8 and 9 are supported. Only schema 7 is allowed to backfill missing record-slot identity snapshots from the player registry; schema 8 and 9 snapshots are preserved as stored. Restore retains sync journal row states exactly and keeps the current record-sync gate disabled. See `docs/integration-phase5/DATABASE_BACKUP_RECOVERY.md`.
