# Phase 1 Source Inventory

This inventory describes the canonical Phase 1 package rather than duplicating historical ZIP files inside it.

## Active project modules

- `app/`: Kotlin/Jetpack Compose application, Room/SQLite schema 9, Phase 5 scoring and identity validation, Phase 6 lifecycle/bulk/CSV/profile features, PNG/PDF results, local encrypted backup, Settings and optional Personal Server sign-in.
- `backend/`: FastAPI sync gateway, contract v2, admin security/session management, SQLite ledger and database maintenance.
- `termux/`: loopback-only launcher and private first-run environment preparation.
- `docs/`: app/server release notes, schema/contract references, recovery and physical-device test guidance.
- `tools/validation/`: static checks, migration checks, regression checks and source archive hygiene tests.
- `assets/brand/`: original owner-supplied brand asset and the active transparent emblem.

## Deliberately not included

- Runtime `.env` files, JWT/setup tokens, admin credentials, provider credentials, service-account JSON and signing keys.
- Server SQLite databases, logs, backups, `.zfqbackup` and `.zfqauto` files.
- Android build outputs, Gradle caches, Python virtual environments and local machine configuration.
- Historical source ZIPs nested inside the project. They remain separate inputs in the user's original upload and are referenced by lineage documentation only.

## Current runtime boundary

The Android app is offline-first with an optional user-initiated server health/contract check and Settings sign-in. The current server integration does not upload player or match records. The Termux launcher defaults to `127.0.0.1`; do not expose it to LAN or the public internet.
