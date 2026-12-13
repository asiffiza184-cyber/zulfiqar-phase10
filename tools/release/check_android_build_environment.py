#!/usr/bin/env python3
"""Preflight the Android toolchain before attempting a ZFQ APK build.

The report distinguishes required build tools from optional runtime-test tools.
It never downloads SDK packages or changes the host environment.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Any

REQUIRED_JAVA_MAJOR = 17
REQUIRED_COMPILE_API = 37
REQUIRED_BUILD_TOOLS = "36.0.0"
REQUIRED_GRADLE = "9.7.0"


def _java_version(java: Path) -> tuple[int | None, str]:
    try:
        result = subprocess.run(
            [str(java), "-version"], capture_output=True, text=True, timeout=10, check=False
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        return None, str(exc)
    output = (result.stderr or result.stdout).strip()
    match = re.search(r'(?:openjdk|java) version "([^\"]+)"', output, re.IGNORECASE)
    if not match:
        match = re.search(r'\b(?:openjdk|java)\s+(\d+)(?:[.+\-]|\s)', output, re.IGNORECASE)
        if match:
            return int(match.group(1)), output.splitlines()[0] if output else "unknown"
        return None, output.splitlines()[0] if output else "unrecognized java -version output"
    version = match.group(1)
    major_text = version.split(".", 1)[0]
    if major_text == "1":
        parts = version.split(".")
        major_text = parts[1] if len(parts) > 1 else "1"
    try:
        major = int(re.match(r"\d+", major_text).group(0))  # type: ignore[union-attr]
    except (AttributeError, ValueError):
        major = None
    return major, output.splitlines()[0] if output else version


def inspect_environment(root: Path, env: dict[str, str] | None = None) -> dict[str, Any]:
    env = dict(os.environ if env is None else env)
    checks: list[dict[str, Any]] = []

    def add(name: str, passed: bool, detail: str, required: bool = True) -> None:
        checks.append({"name": name, "passed": bool(passed), "required": required, "detail": detail})

    java_home = Path(env["JAVA_HOME"]) if env.get("JAVA_HOME") else None
    java = (java_home / "bin" / ("java.exe" if os.name == "nt" else "java")) if java_home else None
    if not java or not java.is_file():
        found = shutil.which("java", path=env.get("PATH"))
        java = Path(found) if found else Path("/nonexistent/java")
    if java.is_file():
        major, detail = _java_version(java)
        add("JDK 17", major == REQUIRED_JAVA_MAJOR, f"{detail}; detected major={major}")
        add("JAVA_HOME or PATH Java", True, str(java))
    else:
        add("JDK 17", False, "Java executable not found")
        add("JAVA_HOME or PATH Java", False, "Set JAVA_HOME to a JDK 17 installation")

    sdk_value = env.get("ANDROID_SDK_ROOT") or env.get("ANDROID_HOME")
    sdk = Path(sdk_value).expanduser() if sdk_value else None
    add("Android SDK root", bool(sdk and sdk.is_dir()), str(sdk) if sdk else "ANDROID_SDK_ROOT / ANDROID_HOME is not set")

    if sdk and sdk.is_dir():
        android_jar = sdk / "platforms" / f"android-{REQUIRED_COMPILE_API}" / "android.jar"
        aapt_name = "aapt.exe" if os.name == "nt" else "aapt"
        aapt = sdk / "build-tools" / REQUIRED_BUILD_TOOLS / aapt_name
        adb_name = "adb.exe" if os.name == "nt" else "adb"
        adb = sdk / "platform-tools" / adb_name
        add(f"Android SDK Platform {REQUIRED_COMPILE_API}", android_jar.is_file(), str(android_jar))
        add(f"Android Build Tools {REQUIRED_BUILD_TOOLS}", aapt.is_file(), str(aapt))
        add("Android platform-tools (adb)", adb.is_file(), str(adb), required=False)
    else:
        add(f"Android SDK Platform {REQUIRED_COMPILE_API}", False, "Android SDK root unavailable")
        add(f"Android Build Tools {REQUIRED_BUILD_TOOLS}", False, "Android SDK root unavailable")
        add("Android platform-tools (adb)", False, "Android SDK root unavailable", required=False)

    wrapper = root / "gradlew"
    wrapper_ok = wrapper.is_file() and (os.name == "nt" or os.access(wrapper, os.X_OK))
    add("Gradle wrapper", wrapper_ok, f"{wrapper}; executable={os.access(wrapper, os.X_OK) if wrapper.exists() else False}")
    wrapper_properties = root / "gradle" / "wrapper" / "gradle-wrapper.properties"
    wrapper_text = wrapper_properties.read_text(encoding="utf-8") if wrapper_properties.is_file() else ""
    pinned = f"gradle-{REQUIRED_GRADLE}-bin.zip" in wrapper_text
    add(f"Gradle wrapper pinned to {REQUIRED_GRADLE}", pinned, str(wrapper_properties))

    gradle_cache = Path(env.get("GRADLE_USER_HOME", str(Path.home() / ".gradle"))) / "wrapper" / "dists" / f"gradle-{REQUIRED_GRADLE}-bin"
    cached = gradle_cache.is_dir() and any(gradle_cache.rglob("gradle.bat" if os.name == "nt" else "gradle"))
    add("Gradle distribution cache", cached, str(gradle_cache), required=False)

    adb_devices: list[str] = []
    if sdk and sdk.is_dir():
        adb_path = sdk / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")
        if adb_path.is_file():
            try:
                devices = subprocess.run([str(adb_path), "devices"], capture_output=True, text=True, timeout=10, check=False)
                adb_devices = [line.split()[0] for line in devices.stdout.splitlines()[1:] if line.strip() and line.split()[-1] == "device"]
            except (OSError, subprocess.TimeoutExpired):
                adb_devices = []
    add("Connected Android device", bool(adb_devices), ", ".join(adb_devices) if adb_devices else "No adb device/emulator currently connected", required=False)

    failed_required = [item["name"] for item in checks if item["required"] and not item["passed"]]
    return {
        "product": "ZULFIQAR E SPORTS",
        "check": "Android build environment preflight",
        "requirements": {
            "javaMajor": REQUIRED_JAVA_MAJOR,
            "compileApi": REQUIRED_COMPILE_API,
            "buildTools": REQUIRED_BUILD_TOOLS,
            "gradle": REQUIRED_GRADLE,
        },
        "checks": checks,
        "requiredChecksPassed": len(failed_required) == 0,
        "failedRequiredChecks": failed_required,
        "connectedDevices": adb_devices,
        "scope": "Build-tool availability only; does not claim compilation or device behavior.",
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--require-build", action="store_true", help="Fail when a required build tool is unavailable")
    parser.add_argument("--require-device", action="store_true", help="Also require an adb-connected device/emulator")
    parser.add_argument("--json", type=Path, help="Write the complete machine-readable preflight report")
    args = parser.parse_args()

    report = inspect_environment(args.root.resolve())
    if args.require_device and not report["connectedDevices"]:
        report["failedRequiredChecks"].append("Connected Android device")
        report["requiredChecksPassed"] = False
    for item in report["checks"]:
        status = "PASS" if item["passed"] else ("FAIL" if item["required"] else "INFO")
        print(f"{status}: {item['name']} — {item['detail']}")
    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(f"WROTE: {args.json}")
    if (args.require_build or args.require_device) and not report["requiredChecksPassed"]:
        print("ANDROID BUILD PREFLIGHT FAILED: install the missing toolchain components above", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
