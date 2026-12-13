#!/usr/bin/env python3
"""Phase 7 contract checks for Android emulator smoke testing."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

workflow = read(".github/workflows/android-ci.yml")
build = read("app/build.gradle.kts")
tests = read("app/src/androidTest/java/com/zulfiqaresports/app/MainActivitySmokeTest.kt")
checks = {
    "AndroidJUnitRunner is configured": 'testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"' in build,
    "Compose UI instrumentation dependency is pinned through BOM": 'androidTestImplementation("androidx.compose.ui:ui-test-junit4")' in build,
    "AndroidX test runner uses stable 1.7.0": 'androidx.test:runner:1.7.0' in build,
    "AndroidX JUnit extension uses stable 1.3.0": 'androidx.test.ext:junit:1.3.0' in build,
    "CI boots an API 36 Google APIs emulator": 'api-level: 36' in workflow and 'target: google_apis' in workflow,
    "CI executes connected Android instrumentation tests": ':app:connectedDebugAndroidTest' in workflow,
    "CI preserves emulator test evidence": 'zulfiqar-e-sports-phase10-api36-emulator-test-results' in workflow and 'app/build/reports/androidTests/connected/' in workflow,
    "Smoke tests assert the primary Home workflow": 'DATABASE COLLECTOR' in tests and 'NEW RECORD' in tests,
    "Smoke tests verify private screen flag": 'FLAG_SECURE' in tests,
    "Smoke tests cover local DB and backup navigation": 'Backup & restore' in tests and 'OFFLINE STORAGE ACTIVE' in tests,
    "Instrumented tests do not attempt record synchronization": 'RecordSyncGate' not in tests and 'SyncApiClient' not in tests,
    "Phase 9 release identity is consistent": 'versionCode = 31' in build and 'versionName = "0.31.0-major-scoring"' in build,
}
failed = []
for name, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
    if not passed:
        failed.append(name)
print(f"\nResult: {len(checks) - len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
