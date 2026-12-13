# Phase 9 — Settings and App Information Redesign

## Scope

This update is built on the v0.19.0 final offline source. It does not activate a server, cloud database, remote login, internet permission, or synchronization. The active application remains offline-first with Room + SQLite.

## Settings information architecture

The Settings hub is split into three groups:

- **Data & Backup:** Local database, Backup & Restore, Activity History.
- **App Configuration:** Scoring Rules, App Preferences.
- **Privacy & Information:** Privacy & Security, About ZFQ.

All subpages use a shared ZFQ page header, explicit back navigation, shared section labels, readable cards, and the AMOLED black / charcoal / crimson / gold palette.

## Subpage changes

- **Local database:** local player/record counts, Room schema and local storage scope, backup count, and live database encryption limitation.
- **Backup & Restore:** distinct automatic and portable backup sections, schedule controls, backup status, restore safety and passphrase explanation. Automatic snapshots are installation-bound; portable backups are passphrase-protected and transferable.
- **Activity History:** searchable log with Records, Players, Backup, and Exports filters. Events are rendered as readable action labels and bounded metadata summaries instead of raw JSON blobs.
- **Scoring Rules:** larger fields, weight validation, reset controls, formula and tie-break explanation.
- **App Preferences:** persisted startup page, UID visibility and compact player rows.
- **Privacy & Security:** offline/network statement, app-private Room storage, honest SQLCipher limitation, phone masking, screenshot and clipboard limitations, and backup-key scope.
- **About ZFQ:** official emblem, package/version, app purpose, minimum Android version, and explicit note that future server connectivity is not enabled or decided.

## Connected preferences

`AppPreferenceStore` stores local settings in `SharedPreferences`:

- startup destination: Home, Records, Players, or Results;
- show/hide Free Fire UID in player rows;
- compact/standard player row spacing.

These preferences are consumed by `MainActivity` and `PlayersScreen`; they are not decorative switches.

## Asset and repository cleanup

- Removed `assets/brand/zfq_logo_transparent.png`, a byte-identical duplicate of `zfq_emblem_transparent.png`.
- Preserved the owner-supplied original artwork, the transparent brand source, the drawable used by Android screens, and launcher/adaptive icon resources.
- Removed redundant root phase README copies in the earlier cleanup; phase records remain in `docs/phase*`.
- Repository contains no stray `.txt`, `.log`, `.tmp`, or `.bak` files. Required Gradle wrapper and build/source documentation remain.

## Version and data compatibility

- App version: `0.20.0-offline`, version code 20.
- Room schema remains version 9; no schema change was required for these Settings preferences.
- Android minimum SDK remains 26 (Android 8.1).

## Future server boundary

Personal hosting, a private server, multi-device pairing, remote backup and online synchronization remain future design decisions. The active Android app does not request INTERNET permission or initialize server connectors. A decision note is stored at `docs/future-server/DECISION_NOTES.md` without selecting a hosting approach.
