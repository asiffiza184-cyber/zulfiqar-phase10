# Sync API Contract

All authenticated endpoints require an individual administrator access token returned by `/v1/security/login`:

```http
Authorization: Bearer <accessToken>
```

The old global Owner bypass has been removed in Server Phase 1. Tokens are session-bound, expire, and are checked against the administrator/session tables on each request. Role changes, disabled accounts and revoked sessions take effect immediately.

For local Termux development, plain HTTP is accepted only on same-device loopback when explicitly enabled by the server environment. For any LAN or remote deployment use HTTPS; LAN/public binding is not enabled by the Phase 1 Termux launcher.

## Push

`POST /v1/sync/push` accepts a batch of versioned entity changes. `changeId` is idempotent, `baseVersion` must match the current server version, and conflicts are returned without overwriting newer server data.

## Pull

`GET /v1/sync/pull?cursor=<cursor>&limit=<limit>` returns a cursor-paginated change journal.

## Conflict snapshot

`GET /v1/sync/entity/{entity_type}/{entity_id}` returns the latest server version for an explicit admin conflict decision.

## Important integration status

The Android app `0.20.0-offline` is not connected to these APIs yet. The current Phase 1 work only hardens the server bootstrap, credential handling and local launch posture; matching the app's exact data contract is a later phase.
