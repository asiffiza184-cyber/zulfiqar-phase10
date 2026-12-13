#!/usr/bin/env python3
"""Checks that CI validates and builds the exact Android + embedded-server release."""
from __future__ import annotations
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WORKFLOW = (ROOT / ".github/workflows/android-ci.yml").read_text(encoding="utf-8")
BUILD = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
MANIFEST = json.loads((ROOT / "app/src/main/assets/server/server-package.json").read_text(encoding="utf-8"))
SERVER_ZIP = ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
ANDROID_GATE = (ROOT / "app/src/main/java/com/zulfiqaresports/app/sync/worker/RecordSyncGate.kt").read_text(encoding="utf-8")
checks: list[tuple[str, bool]] = []

def check(label: str, ok: bool) -> None:
    checks.append((label, bool(ok)))

check("Android release version is 0.31.0-major-scoring / code 31", 'versionName = "0.31.0-major-scoring"' in BUILD and "versionCode = 31" in BUILD)
check("Android CI uses the declared JDK 17 toolchain", "java-version: '17'" in WORKFLOW)
check("Android installation-registration payload reports current app release", '"0.31.0-major-scoring"' in (ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt").read_text(encoding="utf-8"))
check("About and Settings display the same current Android release", "v0.31.0-major-scoring" in (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/AboutScreen.kt").read_text(encoding="utf-8") and "BuildConfig.VERSION_NAME" in (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/SettingsScreen.kt").read_text(encoding="utf-8"))
BUILD_SCRIPT = (ROOT / "tools/release/build_debug_apk.sh").read_text(encoding="utf-8")
check("Android CI uses the shared build helper to run unit tests and assemble the debug APK", "bash tools/release/build_debug_apk.sh" in WORKFLOW and ":app:testDebugUnitTest :app:assembleDebug" in BUILD_SCRIPT)
check("Android CI uploads the generated debug APK as an artifact", "actions/upload-artifact@v4" in WORKFLOW and "app/build/outputs/apk/debug/app-debug.apk" in WORKFLOW)
check("Integrated workflow has an independent bundled-server job", re.search(r"(?m)^  bundled-server:\s*$", WORKFLOW) is not None)
check("CI tests the exact server archive embedded in app assets", "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip" in WORKFLOW)
check("CI verifies ZIP CRC and rejects traversal/symlink members before extraction", "archive.testzip()" in WORKFLOW and '".." in relative.parts' in WORKFLOW and "stat.S_IFLNK" in WORKFLOW)
check("CI installs dependency declarations from the extracted bundled server", '"$ZULFIQAR_SERVER_ROOT/backend/requirements.txt"' in WORKFLOW)
check("CI runs the complete backend pytest suite with native dependencies and retains JUnit evidence", 'python -m pytest -q' in WORKFLOW and '--junitxml=' in WORKFLOW and "aiosqlite" in zipfile.ZipFile(SERVER_ZIP).read("ZULFIQAR-E-SPORTS-SERVER/backend/requirements.txt").decode())
check("Embedded release manifest still matches server package 1.3.0 / API 1.3.0", MANIFEST.get("packageVersion") == "1.3.0" and MANIFEST.get("apiVersion") == "1.3.0")
check("Android record-sync gate remains OFF", "const val ENABLED: Boolean = false" in ANDROID_GATE)

with zipfile.ZipFile(SERVER_ZIP) as archive:
    names = set(archive.namelist())
    server_main = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py").decode()
    server_reqs = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/requirements.txt").decode()
    check("Bundled server ZIP is CRC-valid and contains app, tests and requirements", archive.testzip() is None and "ZULFIQAR-E-SPORTS-SERVER/backend/tests/test_security_api.py" in names and "ZULFIQAR-E-SPORTS-SERVER/backend/requirements.txt" in names)
    check("Server record-sync release gate remains OFF", "RECORD_SYNC_RELEASE_ENABLED = False" in server_main and MANIFEST.get("recordSynchronizationEnabledByServerRelease") is False)
    check("Native asynchronous SQLite driver remains explicitly declared", re.search(r"(?m)^aiosqlite", server_reqs) is not None)

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
print(f"\nPhase 5 integrated CI validation: {len(checks)-len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
