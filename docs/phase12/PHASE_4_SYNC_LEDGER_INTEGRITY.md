# ZULFIQAR E SPORTS — Integration Phase 4: Sync Ledger Integrity

Release: Android `0.25.0-phase4` (`versionCode 25`)  
Bundled server package: `1.2.1`  
Server API / data contract: `1.2.0` / `2`  
Database versions: sync ledger `2 → 3`; admin-security `3`; Android Room `9` (unchanged)

## Why this phase was needed

The Phase 3 server journal advanced an entity by inserting a new change and then using SQLite `INSERT ... ON CONFLICT DO UPDATE` to advance the corresponding `entity_heads` row. SQLite evaluates a `BEFORE INSERT` trigger before resolving the conflict clause. The older `entity_heads_validate_insert` trigger required every insert attempt to start at version 1, so a second change to an existing entity could be rejected before the `UPDATE` trigger ran.

## Changes

- Added additive sync-ledger migration 2→3. It replaces only the `entity_heads_validate_insert` trigger; it does not rewrite or delete journal rows.
- The corrected insert guard runs only when an entity-head row does not already exist. Existing-row conflict updates are validated by `entity_heads_validate_update`, which requires `NEW.version = OLD.version + 1` and a matching journal row.
- Added a regression test that migrates a v2 database and exercises the exact `INSERT ... ON CONFLICT DO UPDATE` statement used by `SyncLedger.accept` for version 2.
- Fixed immediate refresh rotation so the server-side access-session expiry always moves forward by at least one second, even when refresh happens within the same wall-clock second.
- Corrected the API test fixture so its one-time setup secret meets the existing 32-byte minimum. The production minimum was not reduced.
- Bumped the Android source release to `0.25.0-phase4` and the bundled server package to `1.2.1`. The API contract stays at `1.2.0`; Android Room stays at schema 9.

## Data safety and boundaries

- Existing sync journal entries, entity heads and provider-delivery rows are retained. The migration does not clear data or use destructive fallback.
- Existing records remain local-first. The Android and server record-sync release gates remain OFF.
- The server continues to return `503 RECORD_SYNC_DISABLED` for record push, pull and conflict-snapshot endpoints.
- This phase does not introduce record deletion, record import, or any automatic conflict overwrite. A database upgrade is not permission to enable synchronization.

## Remaining work

Native `aiosqlite` tests, Gradle/KSP APK build, Android device/SAF verification, live hosted deployment, two-device synchronization drills, and backup/restore reconciliation still require their respective runtime environments.
