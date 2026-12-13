#!/usr/bin/env python3
"""Verify the built APK contains the exact companion-server package from source.

Uses only the Python standard library. This validates archive integrity and
embedded-asset identity; it does not claim emulator/device runtime correctness.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
import sys
import zipfile
from pathlib import Path
from typing import Any

APK_SERVER_ZIP = "assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
APK_SERVER_MANIFEST = "assets/server/server-package.json"
SOURCE_SERVER_ZIP = Path("app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip")
SOURCE_SERVER_MANIFEST = Path("app/src/main/assets/server/server-package.json")
BUILD_FILE = Path("app/build.gradle.kts")


class VerificationError(RuntimeError):
    """Raised when a built APK does not match the source release contract."""


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def read_android_release(root: Path) -> tuple[str, int, str]:
    build_text = (root / BUILD_FILE).read_text(encoding="utf-8")
    name_match = re.search(r'\bversionName\s*=\s*"([^"]+)"', build_text)
    code_match = re.search(r"\bversionCode\s*=\s*(\d+)", build_text)
    app_id_match = re.search(r'\bapplicationId\s*=\s*"([^"]+)"', build_text)
    if not name_match or not code_match or not app_id_match:
        raise VerificationError("Android applicationId/versionName/versionCode could not be parsed")
    return name_match.group(1), int(code_match.group(1)), app_id_match.group(1)


def read_apk_badging(apk_path: Path, aapt_path: Path) -> tuple[str, int, str]:
    if not aapt_path.is_file():
        raise VerificationError(f"Android aapt tool is missing: {aapt_path}")
    try:
        result = subprocess.run(
            [str(aapt_path), "dump", "badging", str(apk_path)],
            check=True, capture_output=True, text=True, encoding="utf-8",
        )
    except (OSError, subprocess.CalledProcessError) as exc:
        raise VerificationError(f"Could not inspect compiled APK manifest with aapt: {exc}") from exc
    match = re.search(
        r"(?m)^package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'",
        result.stdout,
    )
    if not match:
        raise VerificationError("aapt output did not contain APK package/version metadata")
    return match.group(1), int(match.group(2)), match.group(3)


def verify_apk(apk_path: Path, root: Path, aapt_path: Path) -> dict[str, Any]:
    if not apk_path.is_file() or apk_path.stat().st_size < 1024:
        raise VerificationError(f"APK is missing or unexpectedly small: {apk_path}")

    source_zip_path = root / SOURCE_SERVER_ZIP
    source_manifest_path = root / SOURCE_SERVER_MANIFEST
    if not source_zip_path.is_file() or not source_manifest_path.is_file():
        raise VerificationError("Source server archive or manifest is missing")

    source_zip = source_zip_path.read_bytes()
    source_manifest_bytes = source_manifest_path.read_bytes()
    try:
        source_manifest = json.loads(source_manifest_bytes)
    except json.JSONDecodeError as exc:
        raise VerificationError("Source server manifest is invalid JSON") from exc

    actual_server_sha = sha256_bytes(source_zip)
    if len(source_zip) != source_manifest.get("sizeBytes"):
        raise VerificationError("Source server ZIP size does not match its manifest")
    if actual_server_sha != source_manifest.get("sha256"):
        raise VerificationError("Source server ZIP SHA-256 does not match its manifest")

    try:
        with zipfile.ZipFile(source_zip_path) as server_archive:
            bad_server_member = server_archive.testzip()
            if bad_server_member:
                raise VerificationError(f"Source server ZIP CRC failed at {bad_server_member}")
    except zipfile.BadZipFile as exc:
        raise VerificationError("Source server package is not a valid ZIP") from exc

    version_name, version_code, application_id = read_android_release(root)
    apk_package_name, apk_version_code, apk_version_name = read_apk_badging(apk_path, aapt_path)
    if (apk_package_name, apk_version_code, apk_version_name) != (application_id, version_code, version_name):
        raise VerificationError(
            "Compiled APK package/version does not match Gradle configuration: "
            f"APK={apk_package_name}/{apk_version_name}/{apk_version_code}, "
            f"Gradle={application_id}/{version_name}/{version_code}"
        )
    try:
        with zipfile.ZipFile(apk_path) as apk:
            bad_apk_member = apk.testzip()
            if bad_apk_member:
                raise VerificationError(f"APK CRC failed at {bad_apk_member}")
            names = apk.namelist()
            if len(names) != len(set(names)):
                raise VerificationError("APK contains duplicate ZIP entry names")
            name_set = set(names)
            missing = [name for name in ("classes.dex", APK_SERVER_ZIP, APK_SERVER_MANIFEST) if name not in name_set]
            if missing:
                raise VerificationError("APK is missing required entries: " + ", ".join(missing))
            packaged_server = apk.read(APK_SERVER_ZIP)
            packaged_manifest_bytes = apk.read(APK_SERVER_MANIFEST)
    except zipfile.BadZipFile as exc:
        raise VerificationError("Built APK is not a valid ZIP/APK archive") from exc

    if packaged_server != source_zip:
        raise VerificationError("APK's embedded Server ZIP is not byte-identical to the source asset")
    if packaged_manifest_bytes != source_manifest_bytes:
        raise VerificationError("APK's embedded Server manifest is not byte-identical to the source asset")

    return {
        "product": "ZULFIQAR E SPORTS",
        "artifactType": "Android debug APK",
        "apkFile": apk_path.name,
        "apkSizeBytes": apk_path.stat().st_size,
        "apkSha256": sha256_bytes(apk_path.read_bytes()),
        "androidApplicationId": application_id,
        "apkPackageName": apk_package_name,
        "androidVersionName": apk_version_name,
        "androidVersionCode": apk_version_code,
        "serverPackageVersion": source_manifest.get("packageVersion"),
        "serverApiVersion": source_manifest.get("apiVersion"),
        "serverPackageSizeBytes": len(source_zip),
        "serverPackageSha256": actual_server_sha,
        "checks": [
            "APK ZIP CRC is valid",
            "Compiled APK applicationId/versionName/versionCode match Gradle configuration",
            "APK contains classes.dex",
            "APK Server ZIP is byte-identical to the source asset",
            "APK Server manifest is byte-identical to the source asset",
            "Source Server ZIP size and SHA-256 match its manifest",
            "Source Server ZIP CRC is valid",
        ],
        "verificationScope": (
            "Archive integrity and exact embedded asset identity only. "
            "This does not verify emulator/device runtime behavior or hosted deployment."
        ),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", required=True, type=Path, help="Built APK path")
    parser.add_argument("--aapt", required=True, type=Path, help="Android SDK build-tools aapt executable")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2], help="Android source root")
    args = parser.parse_args()
    apk_path = args.apk.resolve()
    root = args.root.resolve()

    try:
        report = verify_apk(apk_path, root, args.aapt.resolve())
    except (OSError, VerificationError) as exc:
        print(f"APK VERIFICATION FAILED: {exc}", file=sys.stderr)
        return 1

    report_path = Path(str(apk_path) + ".verification.json")
    hash_path = Path(str(apk_path) + ".sha256")
    report_path.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    hash_path.write_text(f"{report['apkSha256']}  {apk_path.name}\n", encoding="utf-8")

    for check in report["checks"]:
        print(f"PASS: {check}")
    print(f"PASS: APK {report['apkPackageName']} / {report['androidVersionName']} / code {report['androidVersionCode']}")
    print(f"PASS: APK SHA-256 {report['apkSha256']}")
    print(f"WROTE: {report_path.name}")
    print(f"WROTE: {hash_path.name}")
    print("NOTE: No emulator or physical-device behavior is asserted by this verifier.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
