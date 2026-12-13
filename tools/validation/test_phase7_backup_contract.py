#!/usr/bin/env python3
"""Static contract checks for Phase 7 offline backup/security wiring."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

checks = []
def check(name: str, condition: bool):
    checks.append((name, condition))

build = read("app/build.gradle.kts")
manifest = read("app/src/main/AndroidManifest.xml")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
app_runtime = read("app/src/main/java/com/zulfiqaresports/app/AppRuntime.kt")
manual_repo = read("app/src/main/java/com/zulfiqaresports/app/security/backup/EncryptedBackupRepository.kt")
key_store = read("app/src/main/java/com/zulfiqaresports/app/security/backup/auto/AutoBackupKeyStore.kt")
file_store = read("app/src/main/java/com/zulfiqaresports/app/security/backup/auto/AutomaticBackupPreferences.kt")
service = read("app/src/main/java/com/zulfiqaresports/app/security/backup/auto/AutomaticBackupService.kt")
scheduler = read("app/src/main/java/com/zulfiqaresports/app/security/backup/auto/AutomaticBackupScheduler.kt")
worker = read("app/src/main/java/com/zulfiqaresports/app/security/backup/auto/AutomaticBackupWorker.kt")
backup_ui = read("app/src/main/java/com/zulfiqaresports/app/security/backup/BackupScreen.kt")

check("WorkManager dependency pinned to 2.12.0", 'androidx.work:work-runtime-ktx:2.12.0' in build)
check("Version code/name updated to 31 / 0.31.0-major-scoring", 'versionCode = 31' in build and 'versionName = "0.31.0-major-scoring"' in build)
check("Work scheduling supports daily and weekly intervals", 'intervalHours == 24 || intervalHours == 168' in scheduler)
check("Unique periodic work prevents duplicate schedules", 'enqueueUniquePeriodicWork' in scheduler)
check("Unique one-time backup uses KEEP", 'ExistingWorkPolicy.KEEP' in scheduler)
check("Automatic backup worker has no network dependency", 'NetworkType' not in worker and 'HttpURLConnection' not in worker)
check("Automatic backup worker preserves coroutine cancellation", 'catch (cancelled: CancellationException)' in worker and 'throw cancelled' in worker)
check("Audit logging does not swallow coroutine cancellation", 'private suspend fun logAuditSafely' in worker and worker.count('throw cancelled') >= 2)
check("Keystore encrypts auto passphrase with AES-GCM", 'AndroidKeyStore' in key_store and 'AES/GCM/NoPadding' in key_store)
check("Keystore wrapper wipes encrypted intermediate buffers", 'encrypted?.fill(0)' in key_store and 'combined?.fill(0)' in key_store)
check("Auto files are stored in noBackupFilesDir", 'context.noBackupFilesDir' in file_store)
check("Pending file is only committed after validation", service.index('adapter.validate(decoded)') < service.index('store.commitVerified(pendingFile)'))
check("Backup read-back is checksum verified", 'MessageDigest.isEqual' in service)
check("Failed pending backup is discarded", 'discardPending' in service)
check("Retention keeps seven verified snapshots", 'DEFAULT_AUTO_BACKUP_RETENTION = 7' in file_store and 'store.prune(DEFAULT_AUTO_BACKUP_RETENTION)' in service)
check("Restore scans older snapshots when newest is invalid", 'fall back to the newest older file' in service)
check("Repository enforces a verified safety snapshot before every restore", manual_repo.index("createVerifiedSafetySnapshot()") < manual_repo.index("restoreTarget.restore(backup)"))
check("AppRuntime wires the mandatory automatic rollback snapshot", "AutomaticBackupService(appContext).createVerifiedBackup()" in app_runtime)
check("Portable export is reopened and validated", 'readBounded(destination)' in manual_repo and 'restoreTarget.validate(decoded)' in manual_repo)
check("Portable inspect wipes encrypted input and invalid decoded rows", 'encoded?.fill(0)' in manual_repo and 'decoded?.entries?.values?.forEach { it.fill(0) }' in manual_repo)
codec = read("app/src/main/java/com/zulfiqaresports/app/security/backup/EncryptedBackupCodec.kt")
check("Backup codec wipes plaintext and cryptographic intermediate buffers", 'zipBytes.fill(0)' in codec and 'salt.fill(0)' in codec and 'encrypted?.fill(0)' in codec)
check("Automatic restore wipes encrypted file bytes after inspection", 'encodedBytes?.fill(0)' in service)
check("Queued status is set before enqueue to avoid status race", scheduler.index("markQueued()") < scheduler.index("enqueueUniqueWork"))
check("README documents live database encryption limitation", 'not SQLCipher-encrypted at rest' in read("README.md"))
check("Screen capture protection is enabled", 'PrivateScreenPolicy.enable(this)' in main)
check("Android auto backup is disabled to avoid copying private app state", 'android:allowBackup="false"' in manifest)
check("App INTERNET access uses scoped network security config", 'android.permission.INTERNET' in manifest and 'android:networkSecurityConfig=' in manifest)
check("Backup UI explains install-bound auto backups", 'removed when the app is uninstalled' in backup_ui)
check("Backup UI distinguishes portable encrypted backups", 'PORTABLE ENCRYPTED BACKUP' in backup_ui)

failed = [name for name, ok in checks if not ok]
for name, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {name}")
print(f"\nResult: {len(checks) - len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
