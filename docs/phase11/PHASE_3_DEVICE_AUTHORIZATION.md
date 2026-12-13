# ZULFIQAR E SPORTS — Phase 3: Device Authorization

Release: Android `0.24.0-phase3` (versionCode 24)  
Bundled server/API: `1.2.0`  
Database changes: server security SQLite schema `2 → 3`; Android Room schema remains `9`.

## Goal

Protect the future record-sync boundary by requiring an Owner-approved installation identity in addition to the administrator session. Phase 3 does **not** enable record synchronization.

## Android behavior

- `DeviceIdentity` creates a random per-installation UUID in app-private preferences. It is metadata, not a credential, and is not based on Android ID.
- A separate 32-byte cryptographically random token is generated with `SecureRandom`, encoded as URL-safe Base64, and stored through the existing Android Keystore-backed secret store.
- Settings → Server Management → Device authorization displays the installation ID and request status.
- A signed-in non-read-only administrator can submit a request. The Owner can list all registered devices, approve pending requests and revoke approved devices. Revocation has a confirmation dialog and does not erase the device's local database.
- Signing out clears the administrator session but keeps the per-installation token so the same installation can sign in again. Changing server origin clears both old server session credentials and the saved device token.

## Server behavior

- `registered_devices` is added to the security database at schema version 3. Existing admin/session data and existing tables are retained.
- The server stores only the SHA-256 digest of the token. Token digest checks use constant-time comparison. Raw token values are not returned by endpoints or written to audit details.
- `POST /v1/devices/request` creates a `PENDING` record. Owner-only routes list, approve and revoke device registrations. Non-Owner status access is limited to the administrator who requested that device.
- `/v1/sync/push`, `/v1/sync/pull` and `/v1/sync/entity/...` require both an authorized administrator role and a matching approved device token. The token must correspond to the device ID in the request.
- Revoked and pending installations fail authorization. A revoked installation must generate a new token and submit a new pending request.

## Release gates

Both gates remain OFF:

- Android: `RecordSyncGate.ENABLED = false`.
- Server: `RECORD_SYNC_RELEASE_ENABLED = false`.

The server returns HTTP `503` with code `RECORD_SYNC_DISABLED` for push, pull and conflict snapshots after the administrator/device authorization checks. Therefore no player/match records can be transferred through this release, even if an installation is approved.

## Not included / not claimed

- No server or Android Gradle build, APK, emulator/device test or live-host deployment is claimed.
- Full async FastAPI security/API tests could not run in the preparation environment because `aiosqlite` was not installed and package download/DNS was unavailable. Python syntax compilation and the available 44 server validation checks passed.
- Multi-device import, pull application, record deletion/replacement semantics, full recovery drills and real hosted connectivity remain for later phases. The release gate must remain OFF until those are implemented and tested.
