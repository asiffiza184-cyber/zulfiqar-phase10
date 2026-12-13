#!/usr/bin/env python3
"""Create and verify a deterministic, clean Android source ZIP for ZFQ releases."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import stat
import sys
import zipfile
from pathlib import Path, PurePosixPath
from typing import Any

PRODUCT = "ZULFIQAR E SPORTS"
PROJECT_ROOT_NAME = "ZULFIQAR-E-SPORTS-ANDROID"
EXCLUDED_DIRS = {
    ".git", ".gradle", ".idea", "build", "captures", "__pycache__",
    ".pytest_cache", ".mypy_cache", ".ruff_cache", "venv", ".venv",
}
EXCLUDED_NAMES = {
    ".DS_Store", "local.properties", "Thumbs.db",
}
EXCLUDED_SUFFIXES = {
    ".pyc", ".pyo", ".log", ".db", ".sqlite", ".sqlite3", ".jks",
    ".keystore", ".pem", ".p12", ".pfx", ".key",
}
EXCLUDED_PREFIXES = ("app coding", "app txt", "app fazol txt")
SERVER_ZIP_REL = Path("app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip")
SERVER_MANIFEST_REL = Path("app/src/main/assets/server/server-package.json")


class PackageError(RuntimeError):
    """Raised when the source tree is incomplete or unsafe to package."""


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def parse_release(root: Path) -> tuple[str, int, str]:
    build_file = root / "app/build.gradle.kts"
    if not build_file.is_file():
        raise PackageError("app/build.gradle.kts is missing")
    source = build_file.read_text(encoding="utf-8")
    version_name = re.search(r'\bversionName\s*=\s*"([^"]+)"', source)
    version_code = re.search(r"\bversionCode\s*=\s*(\d+)", source)
    application_id = re.search(r'\bapplicationId\s*=\s*"([^"]+)"', source)
    if not (version_name and version_code and application_id):
        raise PackageError("Could not read applicationId/versionName/versionCode from Gradle")
    return version_name.group(1), int(version_code.group(1)), application_id.group(1)


def is_excluded(relative: Path) -> bool:
    parts = relative.parts
    name = relative.name
    lowered = name.lower()
    if any(part in EXCLUDED_DIRS for part in parts):
        return True
    if name in EXCLUDED_NAMES or lowered.startswith(".env"):
        return True
    if Path(lowered).suffix in EXCLUDED_SUFFIXES:
        return True
    if lowered.endswith(".env") or lowered.endswith(".secret"):
        return True
    if any(lowered.startswith(prefix) for prefix in EXCLUDED_PREFIXES):
        return True
    return False


def collect_source_files(root: Path) -> list[tuple[Path, Path]]:
    files: list[tuple[Path, Path]] = []
    for path in root.rglob("*"):
        relative = path.relative_to(root)
        if is_excluded(relative):
            continue
        if path.is_symlink():
            raise PackageError(f"Symlinks are not permitted in the source package: {relative}")
        if path.is_file():
            files.append((path, relative))
    files.sort(key=lambda item: item[1].as_posix())
    if not files:
        raise PackageError("No source files found")
    return files


def validate_server_bundle(root: Path) -> dict[str, Any]:
    archive_path = root / SERVER_ZIP_REL
    manifest_path = root / SERVER_MANIFEST_REL
    if not archive_path.is_file() or not manifest_path.is_file():
        raise PackageError("Bundled Server ZIP or server-package.json is missing")
    payload = archive_path.read_bytes()
    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise PackageError(f"Bundled Server manifest is invalid: {exc}") from exc
    digest = hashlib.sha256(payload).hexdigest()
    if manifest.get("sizeBytes") != len(payload) or manifest.get("sha256") != digest:
        raise PackageError("Bundled Server ZIP does not match server-package.json size/SHA-256")
    try:
        with zipfile.ZipFile(archive_path) as archive:
            if archive.testzip() is not None:
                raise PackageError("Bundled Server ZIP failed CRC validation")
            names = archive.namelist()
            if len(names) != len(set(names)):
                raise PackageError("Bundled Server ZIP contains duplicate member names")
            for name in names:
                member = PurePosixPath(name)
                info = archive.getinfo(name)
                mode = (info.external_attr >> 16) & 0o170000
                if member.is_absolute() or ".." in member.parts or mode == stat.S_IFLNK:
                    raise PackageError(f"Bundled Server ZIP contains unsafe member: {name}")
    except zipfile.BadZipFile as exc:
        raise PackageError("Bundled Server asset is not a valid ZIP") from exc
    return {
        "archivePath": SERVER_ZIP_REL.as_posix(),
        "sizeBytes": len(payload),
        "sha256": digest,
        "packageVersion": manifest.get("packageVersion"),
        "apiVersion": manifest.get("apiVersion"),
        "recordSynchronizationEnabledByAndroidRelease": manifest.get("recordSynchronizationEnabledByAndroidRelease"),
        "recordSynchronizationEnabledByServerRelease": manifest.get("recordSynchronizationEnabledByServerRelease"),
    }


def package_android_source(root: Path, output: Path) -> dict[str, Any]:
    root = root.resolve()
    output = output.resolve()
    if not root.is_dir():
        raise PackageError(f"Source root does not exist: {root}")
    version_name, version_code, application_id = parse_release(root)
    server_info = validate_server_bundle(root)
    files = collect_source_files(root)

    output.parent.mkdir(parents=True, exist_ok=True)
    temporary = output.with_name(output.name + ".tmp")
    try:
        with zipfile.ZipFile(temporary, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
            archive.comment = b""
            for source, relative in files:
                archive_name = f"{PROJECT_ROOT_NAME}/{relative.as_posix()}"
                info = zipfile.ZipInfo(archive_name, date_time=(1980, 1, 1, 0, 0, 0))
                info.create_system = 3
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = ((stat.S_IFREG | (source.stat().st_mode & 0o777)) & 0xFFFF) << 16
                info.extra = b""
                info.comment = b""
                archive.writestr(info, source.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
        verify_source_archive(temporary, expected_files=len(files), expected_server_sha=server_info["sha256"])
        os.replace(temporary, output)
    finally:
        temporary.unlink(missing_ok=True)

    archive_hash = sha256_file(output)
    manifest = {
        "formatVersion": 1,
        "product": PRODUCT,
        "projectRoot": PROJECT_ROOT_NAME,
        "release": {
            "applicationId": application_id,
            "versionName": version_name,
            "versionCode": version_code,
        },
        "archive": {
            "fileName": output.name,
            "sizeBytes": output.stat().st_size,
            "fileCount": len(files),
            "sha256": archive_hash,
            "reproducibleTimestamps": "1980-01-01T00:00:00Z",
        },
        "bundledServer": server_info,
        "excludedContent": [
            "VCS and IDE metadata", "Gradle/build caches and outputs", "local.properties",
            "environment files and secret/key stores", "runtime databases and logs",
            "Python bytecode/cache", "project scratch files",
        ],
    }
    manifest_path = output.with_suffix(".manifest.json")
    checksum_path = output.with_suffix(".sha256")
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    checksum_path.write_text(f"{archive_hash}  {output.name}\n", encoding="utf-8")
    return manifest


def verify_source_archive(path: Path, expected_files: int | None = None, expected_server_sha: str | None = None) -> dict[str, Any]:
    try:
        with zipfile.ZipFile(path) as archive:
            bad_member = archive.testzip()
            if bad_member:
                raise PackageError(f"Source ZIP CRC failed at {bad_member}")
            names = archive.namelist()
            if len(names) != len(set(names)):
                raise PackageError("Source ZIP contains duplicate member names")
            if names != sorted(names):
                raise PackageError("Source ZIP entries are not sorted for reproducibility")
            if expected_files is not None and len(names) != expected_files:
                raise PackageError(f"Source ZIP file count mismatch: {len(names)} != {expected_files}")
            required = {
                f"{PROJECT_ROOT_NAME}/settings.gradle.kts",
                f"{PROJECT_ROOT_NAME}/gradlew",
                f"{PROJECT_ROOT_NAME}/app/build.gradle.kts",
                f"{PROJECT_ROOT_NAME}/app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip",
                f"{PROJECT_ROOT_NAME}/app/src/main/assets/server/server-package.json",
            }
            missing = sorted(required.difference(names))
            if missing:
                raise PackageError("Source ZIP is missing required files: " + ", ".join(missing))
            for info in archive.infolist():
                name = info.filename
                member = PurePosixPath(name)
                mode = (info.external_attr >> 16) & 0o170000
                if member.is_absolute() or ".." in member.parts or not name.startswith(PROJECT_ROOT_NAME + "/"):
                    raise PackageError(f"Unsafe source ZIP member: {name}")
                if mode == stat.S_IFLNK:
                    raise PackageError(f"Source ZIP contains a symbolic link: {name}")
                if is_excluded(Path(*member.parts[1:])):
                    raise PackageError(f"Excluded file leaked into source ZIP: {name}")
            gradlew = archive.getinfo(f"{PROJECT_ROOT_NAME}/gradlew")
            mode = (gradlew.external_attr >> 16) & 0o777
            if not (mode & 0o111):
                raise PackageError("Gradle wrapper executable permission was not preserved")
            server_data = archive.read(f"{PROJECT_ROOT_NAME}/app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip")
            server_sha = hashlib.sha256(server_data).hexdigest()
            if expected_server_sha and server_sha != expected_server_sha:
                raise PackageError("Packaged Server ZIP differs from the verified source Server asset")
            for info in archive.infolist():
                if info.date_time != (1980, 1, 1, 0, 0, 0):
                    raise PackageError("Source ZIP contains non-deterministic file timestamps")
    except zipfile.BadZipFile as exc:
        raise PackageError("Source package is not a valid ZIP archive") from exc
    return {
        "fileCount": len(names),
        "sha256": sha256_file(path),
        "sizeBytes": path.stat().st_size,
        "embeddedServerSha256": server_sha,
        "gradlewExecutable": True,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        result = package_android_source(args.root, args.output)
        verified = verify_source_archive(args.output)
    except (OSError, PackageError) as exc:
        print(f"SOURCE PACKAGE FAILED: {exc}", file=sys.stderr)
        return 1
    print(f"PASS: Created {args.output.resolve()}")
    print(f"PASS: {result['archive']['fileCount']} source files; {result['archive']['sizeBytes']} bytes")
    print(f"PASS: SHA-256 {result['archive']['sha256']}")
    print(f"PASS: Embedded Server {result['bundledServer']['packageVersion']} / API {result['bundledServer']['apiVersion']} verified")
    print(f"PASS: ZIP CRC, duplicates, paths, timestamps and Gradle executable permission verified ({verified['fileCount']} entries)")
    print(f"WROTE: {args.output.with_suffix('.sha256').resolve()}")
    print(f"WROTE: {args.output.with_suffix('.manifest.json').resolve()}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
