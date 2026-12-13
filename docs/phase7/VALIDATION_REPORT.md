# Phase 7 Validation Report

## Static contract checks

Run:

```bash
python tools/validation/test_phase7_backup_contract.py
```

The Phase 7 static contract suite currently contains 28 checks. The test checks version metadata, WorkManager schedule policy, local-only job behaviour, Keystore encryption, `noBackupFilesDir` storage, pending-file promotion only after validation, backup retention, fallback restore scanning, pre-restore safety snapshot, portable backup read-back validation, mutable-buffer cleanup, and UI warnings.

## Other checks

- Automatic backup file-store harness: pending files are hidden; commit promotes a verified file; retention keeps seven; failed pending files can be discarded.
- Focused `kotlinc` compilation was run for WorkManager scheduler/worker and automatic backup classes against Android/WorkManager API stubs.
- Focused compile was run for the portable backup codec against the Android `org.json` API surface, and for `EncryptedBackupRepository` against Android content resolver/URI and coroutine stubs.
- File-store runtime harness passed: pending files stay hidden until commit, verified files become visible, retention keeps seven, and failed pending files are discarded.
- Existing migration tests and Phase 6 CSV contract checks remain in `tools/validation/`.

## Not verified

- Full Android Gradle/KSP build.
- APK assembly/signing.
- Android 8.1 physical device behaviour.
- Keystore and WorkManager execution on a real device after reboot or battery-optimization deferral.
- End-to-end restore using a backup produced by an installed APK.

The full Android build could not be executed in this workspace because Android SDK environment variables are not configured and the Gradle distribution host was unavailable during earlier build attempts. Static/stub checks are not a substitute for a real Android build/device test.
