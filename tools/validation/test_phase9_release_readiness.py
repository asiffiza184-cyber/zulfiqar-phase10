#!/usr/bin/env python3
"""Release identity, packaging and current CI contract checks."""
from __future__ import annotations

import hashlib
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

def read(relative: str) -> str:
    return (ROOT / relative).read_text(encoding="utf-8")

build = read("app/build.gradle.kts")
workflow = read(".github/workflows/android-ci.yml")
root_readme = read("README.md")
first_readme = read("README_FIRST.md")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
about = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/AboutScreen.kt")
settings = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/SettingsScreen.kt")
packager = read("tools/release/package_android_source.py")
runner = read("tools/validation/run_android_checks.sh")
manifest = json.loads(read("app/src/main/assets/server/server-package.json"))

checks: list[tuple[str, bool]] = []
def check(label: str, condition: bool) -> None:
    checks.append((label, bool(condition)))

check("Android release name and code are 0.31.0-major-scoring / 31", 'versionName = "0.31.0-major-scoring"' in build and "versionCode = 31" in build)
check("MainActivity registration advertises Phase 9 identity", '"0.31.0-major-scoring"' in main)
check("About and Settings display Phase 9 identity", "v0.31.0-major-scoring" in about and "BuildConfig.VERSION_NAME" in settings)
check("Room schema is 12 and preserves the full migration chain", 'version = ZFQ_DATABASE_SCHEMA_VERSION' in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and 'const val ZFQ_DATABASE_SCHEMA_VERSION = 12' in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and 'MIGRATION_10_11' in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and 'MIGRATION_11_12' in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt"))
check("Minimum Android API remains 26", "minSdk = 26" in build)
check("Compile SDK 37 and target SDK 36 remain explicit", "compileSdk = 37" in build and "targetSdk = 36" in build)
check("Gradle wrapper remains pinned to 9.7.0", "gradle-9.7.0-bin.zip" in read("gradle/wrapper/gradle-wrapper.properties"))
check("Android Gradle Plugin remains pinned at 9.3.1", 'id("com.android.application") version "9.3.1"' in read("build.gradle.kts"))
check("README describes the current release", "0.31.0-major-scoring" in root_readme and "versionCode 31" in root_readme)
check("First-open guide identifies the Phase 9 source", "Multi-Mode Tournament Source 0.31.0" in first_readme)
check("Source packager uses fixed timestamps and sorted entries", "date_time=(1980, 1, 1, 0, 0, 0)" in packager and "files.sort(key=lambda item: item[1].as_posix())" in packager)
check("Source packager excludes local files, caches, databases and secrets", "local.properties" in packager and "EXCLUDED_SUFFIXES" in packager and "EXCLUDED_DIRS" in packager)
check("Source packager verifies embedded Server SHA and ZIP CRC", "validate_server_bundle(root)" in packager and "archive.testzip()" in packager)
check("Source packager preserves Gradle wrapper executable flag", "Gradle wrapper executable permission" in packager)
check("Validation runner includes Phase 9 tests", "test_phase9_source_packaging.py" in runner and "test_phase9_release_readiness.py" in runner)
check("CI has a dedicated source-package job", "source-package:" in workflow and "tools/release/package_android_source.py" in workflow)
check("CI uploads source ZIP, checksum and manifest", "zulfiqar-e-sports-phase10-android-source" in workflow and "PHASE-10-SOURCE.zip" in workflow and ".sha256" in workflow and ".manifest.json" in workflow)
check("CI uploads Android unit test evidence", "test-results/testDebugUnitTest" in workflow and "phase10-unit-test-results" in workflow)
check("API 26, API 27 and API 36 emulator jobs remain configured", "api-level: [26, 27]" in workflow and "api-level: 36" in workflow)
check("Bundled Server job installs declared requirements and runs native pytest", "pip install --disable-pip-version-check -r" in workflow and "python -m pytest -q" in workflow)
check("CI has read-only contents permission and bounded concurrency", "contents: read" in workflow and "cancel-in-progress: true" in workflow)
check("Bundled Server package metadata remains consistent", manifest.get("packageVersion") == "1.3.0" and manifest.get("apiVersion") == "1.3.0")
check("Android and Server sync release gates remain disabled in manifest", manifest.get("recordSynchronizationEnabledByAndroidRelease") is False and manifest.get("recordSynchronizationEnabledByServerRelease") is False)

server_path = ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
server_bytes = server_path.read_bytes()
check("Bundled Server size and SHA match package manifest", len(server_bytes) == manifest.get("sizeBytes") and hashlib.sha256(server_bytes).hexdigest() == manifest.get("sha256"))
with zipfile.ZipFile(server_path) as server_zip:
    check("Bundled Server ZIP CRC is valid", server_zip.testzip() is None)
    server_main = server_zip.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py").decode("utf-8")
check("Bundled Server release gate remains disabled", "RECORD_SYNC_RELEASE_ENABLED = False" in server_main)

failed = [label for label, passed in checks if not passed]
for label, passed in checks:
    print(f"{'PASS' if passed else 'FAIL'}: {label}")
print(f"\nMajor scoring release readiness: {len(checks) - len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
