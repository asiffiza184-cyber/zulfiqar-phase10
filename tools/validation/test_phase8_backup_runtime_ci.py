#!/usr/bin/env python3
"""Phase 9 checks for on-device backup crypto/storage coverage and minimum API CI."""
from pathlib import Path
import json
import zipfile

ROOT = Path(__file__).resolve().parents[2]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

checks: list[tuple[str, bool]] = []
def check(label: str, condition: bool) -> None:
    checks.append((label, condition))

build = read("app/build.gradle.kts")
workflow = read(".github/workflows/android-ci.yml")
main_test = read("app/src/androidTest/java/com/zulfiqaresports/app/MainActivitySmokeTest.kt")
backup_test = read("app/src/androidTest/java/com/zulfiqaresports/app/security/backup/BackupRecoveryInstrumentedTest.kt")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
about = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/AboutScreen.kt")
settings = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/SettingsScreen.kt")
readme = read("README.md")

check("Android minimum API remains 26 (Android 8.0+)", "minSdk = 26" in build)
check("Phase 9 Android version name and code are aligned", 'versionName = "0.31.0-major-scoring"' in build and "versionCode = 31" in build)
check("Server device registration uses Phase 9 app identity", '"0.31.0-major-scoring"' in main)
check("About screen displays Phase 9 release", "v0.31.0-major-scoring" in about)
check("Settings screen displays Phase 9 release", "BuildConfig.VERSION_NAME" in settings)
check("README identifies Phase 9 release", "0.31.0-major-scoring" in readme and "versionCode 31" in readme)
check("API 36 emulator CI remains enabled", "api-level: 36" in workflow)
check("API 26 minimum-device emulator CI is added", "api-level: [26, 27]" in workflow and "android-minimum-api" in workflow)
check("Minimum API job runs full Android instrumentation suite", workflow.count(":app:connectedDebugAndroidTest") >= 2)
check("API 26 emulator test evidence is uploaded", "zulfiqar-e-sports-phase10-api${{ matrix.api-level }}-emulator-test-results" in workflow)
check("Portable backup performs authenticated-encryption round trip", "portableBackupRoundTripsWithAuthenticatedEncryption" in backup_test)
check("Wrong passphrases are rejected and cleared", "wrongPassphraseIsRejectedAndCleared" in backup_test)
check("Ciphertext tampering is rejected", "modifiedCiphertextIsRejected" in backup_test)
check("Unsafe archive paths are rejected", "unsafeArchivePathsAreRejectedBeforeBackupCreation" in backup_test)
check("Pending automatic files stay invisible until commit", "automaticSnapshotIsInvisibleUntilVerifiedCommit" in backup_test)
check("Automatic backup retention is exercised on device", "automaticSnapshotRetentionKeepsSevenNewestAndRemovesPendingFiles" in backup_test)
check("Automatic passphrase uses Android Keystore envelope", "automaticBackupPassphraseIsStableButOnlyStoredAsKeystoreEnvelope" in backup_test)
check("Backup screen recovery explanation is included in UI smoke tests", "backupScreenExplainsPortableAndInstallBoundRecovery" in main_test)
android_gate = read("app/src/main/java/com/zulfiqaresports/app/sync/worker/RecordSyncGate.kt")
server_zip = ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
server_manifest = json.loads(read("app/src/main/assets/server/server-package.json"))
with zipfile.ZipFile(server_zip) as archive:
    server_main = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py").decode("utf-8")
check(
    "Android and Server record-sync release gates remain OFF",
    "const val ENABLED: Boolean = false" in android_gate
    and "RECORD_SYNC_RELEASE_ENABLED = False" in server_main
    and server_manifest.get("recordSynchronizationEnabledByAndroidRelease") is False
    and server_manifest.get("recordSynchronizationEnabledByServerRelease") is False,
)

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
print(f"\\nResult: {len(checks) - len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
