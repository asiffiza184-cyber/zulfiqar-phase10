# ZULFIQAR E SPORTS — Phase 2 Hosted Server & Monitoring

## Release identity

- Android: `0.23.0-phase2` (`versionCode 23`)
- Android package: `com.zulfiqaresports.app`
- Bundled server package: `1.1.0`
- Server API: `1.1.0`
- Data contract: `2`
- Room schema: `9` (no schema migration in this phase)

## Phase goal

Keep the companion server source inside the Android application and provide a secure, user-initiated hosted deployment path. The installed app exports the matching server ZIP from **Settings → Server Management → Download Server ZIP**. The final source delivery is one Android source ZIP; a separate server ZIP is not required.

## Hosted server work

- Added `backend/run_hosted.py` as a separate hosted launcher. The existing Termux `backend/run.py` and Termux scripts remain loopback-only.
- The hosted launcher requires HTTPS, an exact `ALLOWED_HOSTS` list, strong distinct JWT/setup secrets, and a persistent writable data directory.
- Reverse-proxy deployments must configure explicit trusted proxy IP/CIDR ranges. Alternatively, direct TLS requires both mounted certificate and private-key files.
- The two SQLite databases must be separate files under the persistent data volume.
- Added a hardened non-root Dockerfile, read-only container example, named persistent volume, health check, `.env.hosted.example`, and provider-neutral deployment instructions.
- Added one-time HTTPS Owner bootstrap helper. The setup token is removed from hosting environment after first Owner creation.
- Added `/health/ready` for database readiness and authenticated `/v1/server/status` monitoring.
- Monitoring exposes operational state only: uptime, API/contract identity, database health/size, journal cursor, and optional provider queue counts. It does not expose database paths or secrets.
- Optional Firebase/MongoDB/PostgreSQL driver packages are kept separate from the minimal hosted SQLite runtime.

## Android connection work

- Remote URLs must use HTTPS. Plain HTTP remains allowed only for the same-device loopback Termux profile.
- Health handshake measures and displays response time and API/contract compatibility.
- After administrator sign-in, the app can request authenticated server monitoring. Credentials remain protected by Android Keystore.
- Changing endpoint or disconnecting clears previously held server status and session credentials before another origin is used.
- The Server Management page includes a monitoring refresh and displays uptime, database health/size, journal cursor and provider queue state.
- The matching `1.1.0` server package is bundled under `app/src/main/assets/server/`; its byte size and SHA-256 are verified before export.

## Explicit release boundary

**Record synchronization remains disabled.** Health checks, compatibility checks, server sign-in and monitoring do not upload player, match, investment or tournament records. Local Room/SQLite remains the authoritative database, and the app continues working when offline or when the server is unavailable.

Before a later release enables record synchronization, it must pass two-device authorization, change/deletion/replacement semantics, concurrent-edit conflict resolution, idempotent retries, backup/restore reconciliation, and end-to-end recovery tests. No silent overwrite is permitted.

## Deployment steps

1. Export the package from the app's Server Management section.
2. Extract it on a trusted computer or hosting workspace.
3. Use the `backend/` directory as the Docker build context, or use `python run_hosted.py` in a compatible Python service.
4. Configure exact hostnames, HTTPS/trusted-proxy or direct-TLS values, distinct secrets, and a persistent writable volume as described in `backend/DEPLOYMENT.md`.
5. Wait for `/health/ready` to pass, then create the first Owner using `backend/tools/bootstrap_owner.py` over HTTPS.
6. Remove the one-time setup token from provider settings and restart the service.
7. In the Android app, enter the HTTPS URL, save/test it, sign in, then refresh Server Monitoring.

A domain URL alone is not enough. Hosting must support the documented persistent-volume and trusted-proxy/direct-TLS requirements. Do not guess proxy ranges or put real credentials in the ZIP.

## Phase 2 verification

See `PHASE_2_VALIDATION_REPORT.md`. Source-level checks pass, but this environment could not download Gradle 9.7.0, had no configured Android SDK, and did not have Docker installed. Therefore this phase does not claim an APK build, emulator/device run, Docker image build, or a live public deployment.
