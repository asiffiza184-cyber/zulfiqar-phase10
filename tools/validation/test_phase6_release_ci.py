#!/usr/bin/env python3
"""Phase 9 release build, artifact provenance and source-version contract checks."""
from __future__ import annotations
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BUILD = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
WORKFLOW = (ROOT / ".github/workflows/android-ci.yml").read_text(encoding="utf-8")
VERIFIER = (ROOT / "tools/release/verify_android_apk.py").read_text(encoding="utf-8")
BUILD_SCRIPT = (ROOT / "tools/release/build_debug_apk.sh").read_text(encoding="utf-8")
MANIFEST = json.loads((ROOT / "app/src/main/assets/server/server-package.json").read_text(encoding="utf-8"))
checks: list[tuple[str, bool]] = []

def check(label: str, ok: bool) -> None:
    checks.append((label, bool(ok)))

check("Android Phase 9 version is 0.31.0-major-scoring / code 31", 'versionName = "0.31.0-major-scoring"' in BUILD and "versionCode = 31" in BUILD)
check("About and Settings display the current Phase 9 version", "v0.31.0-major-scoring" in (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/AboutScreen.kt").read_text() and "BuildConfig.VERSION_NAME" in (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/SettingsScreen.kt").read_text())
check("Installation registration reports the current Phase 9 version", '"0.31.0-major-scoring"' in (ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt").read_text())
check("Shared build helper invokes APK verifier after unit tests and assembly", BUILD_SCRIPT.index(":app:testDebugUnitTest :app:assembleDebug") < BUILD_SCRIPT.index("tools/release/verify_android_apk.py"))
check("Workflow uploads APK SHA-256 and verification JSON", "app-debug.apk.sha256" in WORKFLOW and "app-debug.apk.verification.json" in WORKFLOW)
check("Workflow has read-only contents permissions and concurrency cancellation", "contents: read" in WORKFLOW and "cancel-in-progress: true" in WORKFLOW)
check("APK verifier checks APK CRC and rejects duplicate ZIP entries", "apk.testzip()" in VERIFIER and "len(names) != len(set(names))" in VERIFIER)
check("APK verifier compares embedded Server ZIP byte-for-byte", "packaged_server != source_zip" in VERIFIER)
check("APK verifier compares embedded Server manifest byte-for-byte", "packaged_manifest_bytes != source_manifest_bytes" in VERIFIER)
check("APK verifier compares compiled aapt package/version metadata with Gradle", "read_apk_badging(apk_path, aapt_path)" in VERIFIER and "applicationId/versionName/versionCode" in VERIFIER and "--aapt" in BUILD_SCRIPT)
check("APK verifier creates SHA-256 and machine-readable evidence sidecars", ".verification.json" in VERIFIER and ".sha256" in VERIFIER)
check("Companion Server remains package 1.3.0 / API 1.3.0", MANIFEST.get("packageVersion") == "1.3.0" and MANIFEST.get("apiVersion") == "1.3.0")
check("Both record-sync release gates remain OFF", MANIFEST.get("recordSynchronizationEnabledByAndroidRelease") is False and MANIFEST.get("recordSynchronizationEnabledByServerRelease") is False)
check("Backend CI checks dependency consistency before pytest", "python -m pip check" in WORKFLOW and "python -m pytest -q" in WORKFLOW and "--junitxml=" in WORKFLOW)
check("README first-open instructions identify Phase 10 build helper", "build_debug_apk.sh" in (ROOT / "README_FIRST.md").read_text(encoding="utf-8"))

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
print(f"\nPhase 9 release CI validation: {len(checks)-len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
