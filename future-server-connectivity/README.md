# ZULFIQAR E SPORTS — Server Connectivity Status

## Historical note — superseded by Android v0.23.0-phase2

- The companion Python server source archive is bundled in `app/src/main/assets/server/`.
- Settings → Server Management exports a verified copy through Android's document picker.
- Package SHA-256 and expected size are checked before writing to the selected destination.
- Server URL validation, manual health/contract check and administrator sign-in are available.
- Access and rotating refresh tokens are encrypted with Android Keystore.
- HTTPS is required for remote endpoints; cleartext HTTP is restricted to same-device loopback.
- Room + SQLite remains the local source of truth.

## Deliberately not enabled in this phase

- Public hosting/domain deployment profile.
- Remote multi-device pairing and trusted-proxy configuration.
- Player/record push and pull.
- Background WorkManager record synchronization.
- Live multi-device conflict resolution.

The bundled Termux launcher remains loopback-only. Do not change its host to a LAN/public address. The app does not silently install or start the server; the user explicitly exports and deploys the source package.

These boundaries remain until a dedicated hosted-server hardening phase and end-to-end tests are complete.


Phase 2 adds hosted Docker/direct-TLS deployment and authenticated server monitoring. Record push/pull remains disabled. See `docs/phase10/PHASE_2_HOSTED_SERVER.md` and the bundled server `DEPLOYMENT.md`.
