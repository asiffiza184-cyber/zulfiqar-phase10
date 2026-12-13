# Integration Phase 1 — Repository Cleanup & Secret Hygiene

**Canonical application baseline:** `0.21.0-hybrid`  
**Android package:** `com.zulfiqaresports.app`  
**Room schema:** `9`  
**Server baseline:** FastAPI gateway, Server Phases 1–4 present  
**User-facing feature changes:** none

## Goal

Establish one clean, auditable source package before later integration phases reconcile older project branches. This phase is limited to repository hygiene, secret-artifact exclusion, source lineage documentation, and safe packaging. It does not add tournament, accounting, sync, login-lock, or other application features.

## Canonical source decision

The full-source merge uses the already delivered Phase 6 package as its current baseline because it contains the latest supplied Android/server bundle:

- Android `0.21.0-hybrid`, version code 21.
- Room schema 9, with the continuous migration chain 1→2→3→4→5→6→7→8→9.
- The Phase 6 record lifecycle, bulk stats, CSV validation, expanded player profiles, and existing PNG/PDF results.
- Server Phase 1 security cleanup, Phase 2 data contract v2, Phase 3 database reliability, and Phase 4 optional Android connection/sign-in.
- Branded app assets, Settings redesign, optional Personal Server health/contract check and Settings sign-in.

The app remains offline-first. Record push/pull and WorkManager sync are not active. Termux server binding remains same-device loopback by default. No secret or personal database is bundled.

## Supplied source lineage and merge handling

The supplied `Download.zip` contained eight source archives. They represent different generations and are not safe to overlay blindly:

| Supplied archive | Source generation | Handling in Phase 1 |
|---|---|---|
| Phase 1 Clean Source | `0.11.0-final-integration`, Room 7 | Historical reference; not copied over the Room 9 baseline |
| Phase 2 Branded Source | `0.11.0-final-integration`, Room 7 | Branding compared against current assets; no destructive overlay |
| Phase 8 Final QA Source | `0.19.0-offline`, Room 9 | Offline branch retained for later feature-by-feature comparison |
| Settings Redesign | `0.20.0-offline`, Room 9 | Settings work already represented in the current baseline; later UI comparison remains documented |
| Server Phase 1 | Android `0.20.0-offline` | Earlier security milestone; current baseline carries its security work |
| Server Phase 2 | Contract v2, Room 9 | Earlier contract milestone; current baseline carries it |
| Server Phase 3 | Reliability milestone | Earlier reliability milestone; current baseline carries it |
| Server Phase 4 | `0.21.0-hybrid`, Room 9 | Newest combined Android/server baseline |

The official brand source artwork and active Android emblem match byte-for-byte between the Phase 2 branded archive and the current Phase 6 baseline. SHA-256 confirms the supplied artwork (`83feccf9e0a39b8d80b3226155f2e7639d48082641360914c1e1992dbd410990`) and active emblem (`2b8f5d8cae8affeee4daedadc43293698ea1224f50e1c90435fb3552d5597b88`) are the same. The duplicate `zfq_logo_transparent.png` copy from the older branch is not reintroduced.

## Security and packaging hardening

- Kept `.env.example` as a documentation template while excluding `.env` and all other `.env.*` files.
- Expanded exclusions for signing keys, certificates, provider service-account JSON, credentials files, database journals, portable/automatic backups, APK/AAB files, logs, generated folders, and runtime server data.
- ZIP creation now refuses symlink entries and paths that attempt archive traversal.
- ZIP verification re-checks every emitted member after writing; it does not trust the source-tree filter alone.
- Root and backend `.gitignore` files now cover the same additional private credential/signing artifacts.
- Existing Server Phase 1 behavior remains intact: no fixed Owner credentials, no legacy global admin-token bypass, one-time Owner bootstrap, random JWT secret, and loopback-only Termux listener.

## Validation

The existing repository validation suite was run before the Phase 1 changes:

- Main static release checks: 71 passed, 0 failed.
- Room migration 7→8: 7 passed.
- Phase 6 lifecycle/CSV contract: passed.
- Backup/security contract: 28 passed.
- Server connection checks: 19 passed.
- Shared contract parity checks: 17 passed.
- Server database maintenance tests: 11 passed.
- Settings regression checks: 38 passed.

Post-change full repository run: main static release checks **75/75 passed**; Phase 1 source-archive hygiene **9/9 passed**; Room migration 7→8 **7/7 passed**; lifecycle/CSV contract passed; backup/security contract **28/28 passed**; Server connection contract **19/19 passed**; shared data contract **17/17 passed**; server database maintenance **11/11 passed**; Settings regression **38/38 passed**. The repository runner executes the Phase 1 archive suite as part of the normal `tools/validation/run_repository_checks.sh` path. It tests allowed `.env.example` templates, prohibited secret/config files, signing artifacts, runtime database/backup/build outputs, symlinks, path traversal (including Windows-style paths), and ZIP post-write inspection.

## Verification boundary

This phase verifies repository/source hygiene and static/source-level checks. It does **not** claim that Android Studio compiled the APK, that a physical Android device was tested, that Termux installed dependencies successfully, that the server is deployed, or that Android-to-server record synchronization works. Those checks belong to later integration/build phases.

## Next integration work

Phase 2 will reconcile branding and Android UI/resource ownership against the current `0.21.0-hybrid` baseline, keeping one manifest, one navigation graph, one Room database, and one migration chain. It must not enable sync or replace current server sign-in with offline-only navigation.
