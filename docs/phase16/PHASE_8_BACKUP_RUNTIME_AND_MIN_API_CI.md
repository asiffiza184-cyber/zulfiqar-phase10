# Phase 8 — Backup Runtime Verification and Minimum API CI

Release: Android `0.29.0-phase8` (`versionCode 29`)
Package: `com.zulfiqaresports.app`
Minimum Android API: `26` (Android 8.0+)
Room schema: `9` (unchanged)
Companion Server: package `1.2.1`, API `1.2.0`, ledger schema `3` (unchanged)
Record synchronization: **disabled**

## Scope

Phase 8 strengthens verification of the existing offline backup/restore system. It does not change the backup format, Room schema, server API, or sync release gates.

## Android runtime tests added

`BackupRecoveryInstrumentedTest` exercises the real Android crypto/runtime implementation:

- Encrypted portable backup encode/decode round trip, with schema/app metadata and payload-byte equality.
- Passphrase buffers are cleared after successful encode/decode.
- Wrong passphrases are rejected and the caller buffer is cleared.
- Modified authenticated ciphertext is rejected.
- Unsafe archive paths are rejected before a backup can be created.
- Automatic snapshot pending files remain invisible to restore until committed.
- Retention keeps the seven newest snapshots and removes abandoned pending files.
- Automatic backup passphrases remain stable within an installation and are stored as an Android Keystore AES-GCM envelope rather than plaintext.

The MainActivity instrumentation suite also verifies that the Backup & Restore page exposes both install-bound automatic backups and portable encrypted backups, and explains the live-database encryption limitation.

## CI changes

- Existing API 36 emulator instrumentation job remains.
- Added a second emulator job on API 26, the app's declared minimum Android version.
- API 26 and API 36 execute the same complete `connectedDebugAndroidTest` suite.
- Results are uploaded as separate artifacts, so the minimum-API runtime evidence is distinguishable from current-API evidence.
- The bundled server native test job and APK/source package verification remain separate jobs.

## Validation commands

```bash
python tools/validation/test_phase8_backup_runtime_ci.py
bash tools/validation/run_android_checks.sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
```

## Safety and known boundaries

- The real Android instrumentation tests still require a successful GitHub Actions or local Android SDK/emulator run. Source-level test presence is not a runtime pass.
- CI emulator tests do not replace physical-device checks on Android 8.1 and a modern device.
- Automatic snapshots remain installation-bound and are lost when app data is cleared or the app is uninstalled. Portable `.zfqbackup` files and their passphrases remain the recovery path across devices/reinstalls.
- The live Room/SQLite database remains app-private but is not SQLCipher-encrypted at rest.
- Neither Android nor Server record synchronization is enabled.
