#!/usr/bin/env python3
"""Regression tests for deterministic ZFQ Android source packaging."""
from __future__ import annotations

import hashlib
import importlib.util
import json
import stat
import tempfile
import unittest
import warnings
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools/release/package_android_source.py"
spec = importlib.util.spec_from_file_location("zfq_source_packager", SCRIPT)
assert spec and spec.loader
packager = importlib.util.module_from_spec(spec)
spec.loader.exec_module(packager)


class AndroidSourcePackagerTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.base = Path(self.temp.name)
        self.root = self.base / "ZULFIQAR-E-SPORTS-ANDROID"
        (self.root / "app/src/main/assets/server").mkdir(parents=True)
        (self.root / "gradle/wrapper").mkdir(parents=True)
        (self.root / "app/build.gradle.kts").write_text(
            'android { defaultConfig { applicationId = "com.zulfiqaresports.app"; versionCode = 31; versionName = "0.31.0-major-scoring" } }\n',
            encoding="utf-8",
        )
        (self.root / "settings.gradle.kts").write_text("rootProject.name = \"fixture\"\n", encoding="utf-8")
        (self.root / "README.md").write_text("ZFQ source fixture\n", encoding="utf-8")
        wrapper = self.root / "gradlew"
        wrapper.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
        wrapper.chmod(0o755)
        server_zip = self.root / packager.SERVER_ZIP_REL
        with zipfile.ZipFile(server_zip, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py", "RECORD_SYNC_RELEASE_ENABLED = False\n")
        digest = hashlib.sha256(server_zip.read_bytes()).hexdigest()
        (self.root / packager.SERVER_MANIFEST_REL).write_text(
            json.dumps({
                "packageVersion": "1.3.0",
                "apiVersion": "1.3.0",
                "sizeBytes": server_zip.stat().st_size,
                "sha256": digest,
                "recordSynchronizationEnabledByAndroidRelease": False,
                "recordSynchronizationEnabledByServerRelease": False,
            }),
            encoding="utf-8",
        )
        (self.root / "local.properties").write_text("sdk.dir=/private/sdk\n", encoding="utf-8")
        (self.root / ".env.local").write_text("SECRET=do-not-ship\n", encoding="utf-8")
        (self.root / "app/build/outputs/apk-debug.apk").parent.mkdir(parents=True, exist_ok=True)
        (self.root / "app/build/outputs/apk-debug.apk").write_bytes(b"build output")
        (self.root / "cache.db").write_bytes(b"database")
        (self.root / "app coding scratch.txt").write_text("junk", encoding="utf-8")
        (self.root / ".gradle/caches").mkdir(parents=True)
        (self.root / ".gradle/caches/cache.bin").write_bytes(b"cache")

    def test_source_zip_is_reproducible_and_preserves_executable_wrapper(self) -> None:
        first = self.base / "first.zip"
        second = self.base / "second.zip"
        first_manifest = packager.package_android_source(self.root, first)
        second_manifest = packager.package_android_source(self.root, second)
        self.assertEqual(first.read_bytes(), second.read_bytes())
        self.assertEqual(first_manifest["archive"]["sha256"], second_manifest["archive"]["sha256"])
        result = packager.verify_source_archive(first)
        self.assertTrue(result["gradlewExecutable"])
        self.assertEqual(first_manifest["archive"]["fileCount"], result["fileCount"])

    def test_private_and_generated_files_are_excluded(self) -> None:
        output = self.base / "clean.zip"
        packager.package_android_source(self.root, output)
        with zipfile.ZipFile(output) as archive:
            names = archive.namelist()
        self.assertIn("ZULFIQAR-E-SPORTS-ANDROID/README.md", names)
        self.assertIn("ZULFIQAR-E-SPORTS-ANDROID/gradlew", names)
        self.assertFalse(any(name.endswith("local.properties") for name in names))
        self.assertFalse(any(".env" in name for name in names))
        self.assertFalse(any(name.endswith("cache.db") for name in names))
        self.assertFalse(any("app coding" in name for name in names))
        self.assertFalse(any("/.gradle/" in name for name in names))

    def test_corrupt_server_manifest_is_rejected(self) -> None:
        (self.root / packager.SERVER_MANIFEST_REL).write_text("{}", encoding="utf-8")
        with self.assertRaises(packager.PackageError):
            packager.package_android_source(self.root, self.base / "bad.zip")

    def test_symlink_is_rejected(self) -> None:
        link = self.root / "linked-secret.txt"
        link.symlink_to(self.root / "README.md")
        with self.assertRaises(packager.PackageError):
            packager.collect_source_files(self.root)

    def write_minimal_verifiable_archive(self, archive_path: Path, extra_members: list[tuple[str, bytes, int]] | None = None) -> None:
        root = packager.PROJECT_ROOT_NAME
        members = [
            (f"{root}/settings.gradle.kts", b"rootProject.name = 'fixture'", stat.S_IFREG | 0o644),
            (f"{root}/gradlew", b"#!/bin/sh\nexit 0\n", stat.S_IFREG | 0o755),
            (f"{root}/app/build.gradle.kts", b"android {}", stat.S_IFREG | 0o644),
            (f"{root}/app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip", b"server", stat.S_IFREG | 0o644),
            (f"{root}/app/src/main/assets/server/server-package.json", b"{}", stat.S_IFREG | 0o644),
        ]
        members.extend(extra_members or [])
        members.sort(key=lambda item: item[0])
        with zipfile.ZipFile(archive_path, "w") as archive:
            for name, data, mode in members:
                info = zipfile.ZipInfo(name, date_time=(1980, 1, 1, 0, 0, 0))
                info.create_system = 3
                info.external_attr = mode << 16
                archive.writestr(info, data)

    def test_archive_verifier_rejects_path_traversal(self) -> None:
        unsafe = self.base / "unsafe.zip"
        self.write_minimal_verifiable_archive(
            unsafe,
            [("../escape.txt", b"no", stat.S_IFREG | 0o644)],
        )
        with self.assertRaisesRegex(packager.PackageError, "Unsafe source ZIP member"):
            packager.verify_source_archive(unsafe)

    def test_archive_verifier_rejects_symbolic_links(self) -> None:
        unsafe = self.base / "symlink.zip"
        self.write_minimal_verifiable_archive(
            unsafe,
            [(f"{packager.PROJECT_ROOT_NAME}/README_LINK", b"README.md", stat.S_IFLNK | 0o777)],
        )
        with self.assertRaisesRegex(packager.PackageError, "symbolic link"):
            packager.verify_source_archive(unsafe)

    def test_archive_verifier_rejects_duplicate_members(self) -> None:
        unsafe = self.base / "duplicate.zip"
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            self.write_minimal_verifiable_archive(
                unsafe,
                [(f"{packager.PROJECT_ROOT_NAME}/README.md", b"first", stat.S_IFREG | 0o644),
                 (f"{packager.PROJECT_ROOT_NAME}/README.md", b"second", stat.S_IFREG | 0o644)],
            )
        with self.assertRaisesRegex(packager.PackageError, "duplicate member names"):
            packager.verify_source_archive(unsafe)


if __name__ == "__main__":
    unittest.main(verbosity=2)
