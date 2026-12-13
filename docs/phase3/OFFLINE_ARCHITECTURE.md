# Phase 3 — Offline Architecture Decision

## Active app runtime

- Room/SQLite remains the only operational database.
- Player, record, slot, match-statistics, scoring, and local audit writes stay in the local Room transaction flow.
- `OfflineChangeJournal` is injected into both repositories. It deliberately performs no outbound queue operation.
- No server endpoint or bearer token is read at app startup.
- No HTTP API client, conflict resolver, WorkManager sync worker, server URL screen, database-provider screen, or remote admin login is compiled as part of the app module.
- The Android manifest does not request `android.permission.INTERNET`.

## Compatibility retained

Room schema version remains 7. Existing `sync_queue`, `sync_entity_versions`, and `sync_metadata` tables plus their entities/DAOs are retained as dormant compatibility data. This avoids dropping records from an existing installation or invalidating schema-7 encrypted backups. They are not scheduled, read by a worker, or sent over a network in the offline build.

The encrypted backup adapter continues to preserve those legacy metadata tables. Restore confirmation now tells the admin that the values are dormant and will not be sent or received by this build.

## Future server work

The Android client connector/auth source files that were included in the supplied Phase 2 ZIP are preserved under `future-server-connectivity/android-client-reference/`, outside `app/src/main`. They are not part of the compiled app. The supplied Phase 2 ZIP did not contain a FastAPI backend project; this folder therefore does not claim to preserve a runnable server implementation.

## Data retention warning

Room stores its database in app-private storage. Uninstalling the app or clearing its data can remove that database. The owner should create an encrypted backup and retain both the backup file and passphrase separately.


## Superseded by Server Phase 4

The connector files referenced above were moved into the active Android Gradle source tree under `app/src/main/java/com/zulfiqaresports/app/` in Server Phase 4. The old duplicate `future-server-connectivity/android-client-reference/` folder has been removed. The app now supports manual server health/contract checks and one-time sign-in from Settings, but still does not upload or synchronize records until Server Phase 5.
