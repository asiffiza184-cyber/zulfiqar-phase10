#!/usr/bin/env python3
"""Phase 10 build-tooling and Android 8.1 CI contract checks."""
from __future__ import annotations

import importlib.util
import os
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

checks: list[tuple[str, bool]] = []
def check(label: str, condition: bool) -> None:
    checks.append((label, bool(condition)))

preflight = read("tools/release/check_android_build_environment.py")
build_script = read("tools/release/build_debug_apk.sh")
workflow = read(".github/workflows/android-ci.yml")
runner = read("tools/validation/run_android_checks.sh")
readme_first = read("README_FIRST.md")
root_readme = read("README.md")

check("Build preflight checks exact JDK 17 requirement", "REQUIRED_JAVA_MAJOR = 17" in preflight)
check("Build preflight checks Android SDK Platform 37", 'REQUIRED_COMPILE_API = 37' in preflight)
check("Build preflight checks Android Build Tools 36.0.0", 'REQUIRED_BUILD_TOOLS = \"36.0.0\"' in preflight)
check("Build preflight emits a machine-readable report", 'json.dumps(report, indent=2)' in preflight)
check("Debug build script runs unit tests and assembles APK", ':app:testDebugUnitTest :app:assembleDebug' in build_script)
check("Debug build script verifies APK identity and embedded Server", 'tools/release/verify_android_apk.py' in build_script)
check("GitHub CI runs build preflight before Gradle and calls the shared build script", 'check_android_build_environment.py' in workflow and 'bash tools/release/build_debug_apk.sh' in workflow)
check("GitHub CI publishes a Phase 10 debug APK artifact", 'zulfiqar-e-sports-phase10-debug-apk' in workflow)
check("Emulator coverage includes API 26, API 27 and API 36", 'api-level: [26, 27]' in workflow and 'api-level: 36' in workflow)
check("API 27 emulator job is separately identifiable", 'api${{ matrix.api-level }}-emulator-test-results' in workflow)
check("CI uploads preflight evidence with the debug APK", 'android-build-preflight.json' in workflow and 'build/ci-evidence/' in workflow)
check("Source ZIP artifact is consistently Phase 10", 'PHASE-10-SOURCE.zip' in workflow and 'PHASE-10-SOURCE.sha256' in workflow and 'PHASE-10-SOURCE.manifest.json' in workflow)
check("Validation runner includes Phase 10 build pipeline checks", 'test_phase10_build_pipeline.py' in runner)
check("First-open guide describes the Phase 10 build helper and Android 8.1 API 27 coverage", 'build_debug_apk.sh' in readme_first and 'API 27' in readme_first and 'python tools/release/check_android_build_environment.py' in readme_first)
check("README distinguishes configured CI from an executed hosted build", 'hosted CI run' in root_readme)

# Verify the preflight's environment inspection logic against a synthetic JDK/SDK tree.
spec = importlib.util.spec_from_file_location("zfq_build_preflight", ROOT / "tools/release/check_android_build_environment.py")
if spec is None or spec.loader is None:
    raise SystemExit("Unable to import build preflight helper")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
with tempfile.TemporaryDirectory(prefix="zfq-phase10-preflight-") as temp:
    base = Path(temp)
    sdk = base / "sdk"
    (sdk / "platforms/android-37").mkdir(parents=True)
    (sdk / "platforms/android-37/android.jar").write_bytes(b"android-platform-stub")
    (sdk / "build-tools/36.0.0").mkdir(parents=True)
    aapt = sdk / "build-tools/36.0.0/aapt"
    aapt.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
    aapt.chmod(0o755)
    (sdk / "platform-tools").mkdir(parents=True)
    adb = sdk / "platform-tools/adb"
    adb.write_text("#!/bin/sh\necho 'List of devices attached'\n", encoding="utf-8")
    adb.chmod(0o755)
    jdk = base / "jdk"
    (jdk / "bin").mkdir(parents=True)
    java = jdk / "bin/java"
    java.write_text('#!/bin/sh\necho \'openjdk version "17.0.12" 2026-07-21\' >&2\n', encoding="utf-8")
    java.chmod(0o755)
    project = base / "project"
    (project / "gradle/wrapper").mkdir(parents=True)
    wrapper = project / "gradlew"
    wrapper.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
    wrapper.chmod(0o755)
    (project / "gradle/wrapper/gradle-wrapper.properties").write_text(
        "distributionUrl=https\\://services.gradle.org/distributions/gradle-9.7.0-bin.zip\n", encoding="utf-8"
    )
    fake_home = base / "home"
    report = module.inspect_environment(project, {
        "JAVA_HOME": str(jdk),
        "ANDROID_SDK_ROOT": str(sdk),
        "PATH": "",
        "GRADLE_USER_HOME": str(fake_home),
    })
    checks.append(("Synthetic complete JDK 17 / Android SDK environment passes preflight", report["requiredChecksPassed"]))

failed = [label for label, passed in checks if not passed]
for label, passed in checks:
    print(f"{'PASS' if passed else 'FAIL'}: {label}")
print(f"\nPhase 10 build-pipeline validation: {len(checks) - len(failed)}/{len(checks)} checks passed")
if failed:
    raise SystemExit(1)
