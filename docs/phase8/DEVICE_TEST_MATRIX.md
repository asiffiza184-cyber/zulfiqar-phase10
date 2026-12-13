# Phase 8 — Physical-device test matrix

This matrix is a test plan, not a report of tests already performed. Run it after a successful Gradle build.

## Required devices

- Android 8.1 / API 27 device (minimum supported OS).
- One modern Android device, preferably API 35 or later.
- Test on a real device with the display set to a smaller font and default font scale, plus portrait orientation.

## Install and navigation

- Install the debug APK cleanly; verify ZFQ launcher icon, splash, Home logo, and app label.
- Open every destination from Home and Settings; use toolbar Back and system Back.
- Rotate or background/foreground the app on supported devices; ensure current workflow state does not unexpectedly reset.
- Confirm no online login/server/database settings are exposed in the offline app.
- Enable airplane mode and confirm all local workflows still operate.

## Players and records

- Create a player with a valid name, phone number, and UID.
- Attempt duplicate UID, malformed phone, short/long UID, blank name, and whitespace-only name.
- Close and reopen the app; verify player data persists.
- Create a record; confirm exactly 48 numbered slots are available.
- Assign a player to one slot and attempt to assign the same player to another slot in the same record.
- Enter stats, then attempt replacement/clear; verify destructive replacement is blocked until the stats are cleared.
- Replace a player and verify replacement history plus record-time name/UID snapshot remain correct.

## Statistics and ranking

- Enter kills, damage, survival, and optional BOOYAH for all players.
- Test negative and out-of-range values; verify validation blocks them.
- Confirm incomplete data cannot finalize a record.
- Confirm scoring weights must total 100 and that BOOYAH does not change score/rank.
- Test a tie and each documented tie-breaker: score, kills, damage, survival.
- Verify lifetime totals and record history after editing a prior record.

## Record lifecycle and CSV

- Finalize a complete 48-player record; verify it becomes read-only.
- Attempt editing a locked record; verify it is blocked.
- Reopen with a valid reason; verify the audit/history entry.
- Archive and restore an ACTIVE record and a FINALIZED record; verify prior state restoration.
- Export CSV and re-import it with a preview.
- Test malformed headers, repeated slot numbers, mismatched UID, invalid numbers, and blank statistic cells.
- Verify CSV import changes statistics only and cannot alter player identity.

## Reports and privacy

- Export PNG and PDF for a complete record.
- Verify public reports contain name, UID, rank, score, and performance but not phone numbers or private contribution data.
- Verify phone numbers are masked in player list/profile and clipboard sensitivity is applied on Android 13+.
- Verify FLAG_SECURE is active on sensitive screens and recents previews.

## Backup / recovery

- Create a portable encrypted backup; verify the file can be inspected before restore.
- Try a wrong passphrase, truncated backup, modified backup, and oversized file; verify restore is rejected without changing current data.
- Restore a valid backup and compare players, records, slots, history, scores, and audit rows.
- Enable daily/weekly automatic backup; verify schedule status and a successful backup file.
- Verify the seven-file retention limit and fallback to an older valid snapshot when the newest is corrupt.
- Confirm uninstall/app-data-clear warning: installation-bound automatic backups and Keystore material are lost; portable backup and passphrase are needed for recovery.

## Release acceptance

- `:app:testDebugUnitTest` passes.
- `:app:assembleDebug` succeeds.
- No crash during the full workflow above.
- No network permission or request is introduced into the offline app.
- Database migrations from every supported earlier schema preserve user data.
- APK installs and launches on Android 8.1 and a modern Android device.
