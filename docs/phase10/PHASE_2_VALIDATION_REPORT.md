# Phase 2 Validation Report

Date: 2026-12-12

## Source-level checks

| Check group | Result |
|---|---:|
| Android branding and UI | 37/37 passed |
| Room migration 7→8 | 7/7 passed |
| Room migration 8→9 | Passed |
| Database migration/backup recovery | 7/7 passed |
| Backup/security contract | 29/29 passed |
| Bundled server package | 16/16 passed |
| Phase 2 server connection/monitoring | 9/9 passed |
| Android/server data contract parity | 4/4 passed |
| UI stability/assets | 20/20 passed |
| Bundled backend available test suite | 44 passed |
| Python compileall | Passed |

The Android validation command is `bash tools/validation/run_android_checks.sh`.
The backend validation command is `bash tools/server-validation/run-available-checks.sh` from the bundled server root. The packaged server archive reports 44 passing available tests.

## Package integrity

- Bundled server archive: `app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip`
- Version: `1.1.0`
- Size: `102550` bytes
- SHA-256: `538298b128129013efccd377c8f56782103850df90e64f02c181828df7fa07bc`
- ZIP CRC test: passed
- Package manifest size/hash match: passed
- Secret/runtime database/cache exclusion checks: passed

## Not verified in this environment

- Gradle build and APK generation: blocked because the Gradle 9.7.0 distribution host (`services.gradle.org`) failed DNS resolution.
- Android SDK/emulator/device tests: Android SDK environment variables were not configured and no device runtime is available here.
- Docker image/Compose startup: Docker CLI is not installed in this environment.
- Live hosting, DNS, TLS certificate, trusted-proxy integration and Owner bootstrap on a real provider: not exercised.
- Full asynchronous FastAPI runtime/security test suite: the environment lacks `aiosqlite`; the 54 available backend tests and Python compile checks passed. The hosted runtime dependency is listed in `backend/requirements-hosted.txt`.
- Android UI visual inspection on a physical device: not performed.

## Safety boundary

The Android record-sync release gate remains OFF. No player/match/tournament records are uploaded by Phase 2. The connected-server feature currently covers URL/contract checks, admin authentication and read-only operational monitoring only.

A source-level validation pass is not a substitute for a Gradle build and device test. No APK or production deployment is included or claimed.
