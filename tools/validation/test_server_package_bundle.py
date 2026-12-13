#!/usr/bin/env python3
"""Integrity and UI wiring checks for the in-app companion-server package."""
from __future__ import annotations
import hashlib
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app"
ASSETS = APP / "src/main/assets/server"
ZIP_PATH = ASSETS / "ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
MANIFEST_PATH = ASSETS / "server-package.json"
EXPORTER_PATH = ROOT / "app/src/main/java/com/zulfiqaresports/app/server/ServerPackageExporter.kt"
SCREEN_PATH = ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/ServerConnectionScreen.kt"
MAIN_PATH = ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt"

checks: list[tuple[str, bool]] = []
def check(label: str, ok: bool) -> None:
    checks.append((label, bool(ok)))
def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")

manifest = json.loads(read(MANIFEST_PATH)) if MANIFEST_PATH.is_file() else {}
exporter = read(EXPORTER_PATH) if EXPORTER_PATH.is_file() else ""
screen = read(SCREEN_PATH) if SCREEN_PATH.is_file() else ""
main = read(MAIN_PATH) if MAIN_PATH.is_file() else ""

check("Server source archive is bundled inside Android app assets", ZIP_PATH.is_file() and ZIP_PATH.stat().st_size > 0)
check("Package manifest identifies the bundled asset", manifest.get("assetPath") == "server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip")
check("Bundled package and metadata have matching byte count", ZIP_PATH.is_file() and ZIP_PATH.stat().st_size == manifest.get("sizeBytes"))
actual_sha = hashlib.sha256(ZIP_PATH.read_bytes()).hexdigest() if ZIP_PATH.is_file() else ""
check("Bundled package SHA-256 matches the package manifest", actual_sha == manifest.get("sha256"))
check("Exporter checks expected byte count and SHA-256", f'EXPECTED_SIZE_BYTES = {manifest.get("sizeBytes"):_}L' in exporter and f'EXPECTED_SHA256 = "{actual_sha}"' in exporter)
check("Package exporter validates to a temporary file before writing destination", "File.createTempFile" in exporter and "contentResolver.openOutputStream" in exporter and exporter.index("actualSha256 == EXPECTED_SHA256") < exporter.index("openOutputStream(destination"))
check("Package is copied in bounded buffers", "ByteArray(COPY_BUFFER_BYTES)" in exporter and "COPY_BUFFER_BYTES = 32 * 1024" in exporter)
check("Server screen provides Android document export picker", 'ActivityResultContracts.CreateDocument("application/zip")' in screen and "serverPackageLauncher.launch(ServerPackageExporter.FILE_NAME)" in screen)
check("Server ZIP export is performed away from the main thread", "withContext(Dispatchers.IO)" in main and "ServerPackageExporter.export(context, destination)" in main)
check("Successful package export is written to activity history", '"server.package_exported"' in main and '"sha256" to exported.sha256' in main)
check("Server management UI labels the in-app downloadable package", "Server Management" in screen and "DOWNLOAD SERVER ZIP" in screen)
check("Hosted server profile is advertised with explicit HTTPS/proxy requirements", manifest.get("publicHostingReady") is True and manifest.get("deploymentProfile") == "hosted-docker-or-direct-tls-v1" and "HTTPS" in screen and "trusted proxy" in screen)
check("Record synchronization remains explicitly disabled", manifest.get("recordSynchronizationEnabled") is False and "const val ENABLED: Boolean = false" in read(ROOT / "app/src/main/java/com/zulfiqaresports/app/sync/worker/RecordSyncGate.kt"))

# Inspect archive integrity and prohibit runtime secrets/data from being bundled.
archive_ok = False
unsafe: list[str] = []
required = {
    "ZULFIQAR-E-SPORTS-SERVER/README.md",
    "ZULFIQAR-E-SPORTS-SERVER/backend/Dockerfile",
    "ZULFIQAR-E-SPORTS-SERVER/backend/.env.example",
    "ZULFIQAR-E-SPORTS-SERVER/termux/start-server.sh",
    "ZULFIQAR-E-SPORTS-SERVER/backend/run_hosted.py",
    "ZULFIQAR-E-SPORTS-SERVER/backend/.env.hosted.example",
    "ZULFIQAR-E-SPORTS-SERVER/DEPLOYMENT.md",
    "ZULFIQAR-E-SPORTS-SERVER/backend/tools/bootstrap_owner.py",
    "ZULFIQAR-E-SPORTS-SERVER/backend/tests/test_hosted_deployment.py",
}
if ZIP_PATH.is_file():
    try:
        with zipfile.ZipFile(ZIP_PATH) as archive:
            archive_ok = archive.testzip() is None and required.issubset(set(archive.namelist()))
            for name in archive.namelist():
                lower = name.lower()
                basename = lower.rsplit("/", 1)[-1]
                if (basename == ".env" or basename.endswith((".sqlite", ".sqlite3", ".db", ".jks", ".keystore", ".p12", ".pfx", ".pem", ".key", ".apk", ".aab"))
                        or "/data/" in lower or "__pycache__" in lower or basename.endswith(".pyc")
                        or basename.endswith((".log", ".zfqbackup", ".zfqauto"))):
                    unsafe.append(name)
    except zipfile.BadZipFile:
        archive_ok = False
check("Server ZIP CRC is valid and includes local, hosted, Docker and Termux files", archive_ok)
check("No runtime databases, secrets, backups, caches or signing files are bundled", not unsafe)
check("Official ZFQ brand art remains in dedicated About and home chrome", "R.drawable.zfq_emblem_ui" in read(ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/AboutScreen.kt") and "R.drawable.zfq_emblem_ui" in read(ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/components/AppChrome.kt"))

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
if unsafe:
    print("UNSAFE ARCHIVE MEMBERS:", unsafe)
print(f"\nServer package bundle validation: {len(checks) - len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
