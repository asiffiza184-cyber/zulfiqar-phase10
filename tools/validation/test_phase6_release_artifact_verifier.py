#!/usr/bin/env python3
"""Regression tests for Phase 7 APK and companion-server artifact verification."""
from __future__ import annotations

import importlib.util
import tempfile
import unittest
import warnings
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools/release/verify_android_apk.py"
spec = importlib.util.spec_from_file_location("zfq_apk_verifier", SCRIPT)
assert spec and spec.loader
verifier = importlib.util.module_from_spec(spec)
spec.loader.exec_module(verifier)


class AndroidApkVerifierTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.temp_root = Path(self.temp.name)
        self.apk = self.temp_root / "app-debug.apk"
        self.aapt = self.temp_root / "aapt-test-tool"
        self.write_aapt()
        server_zip = (ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip").read_bytes()
        server_manifest = (ROOT / "app/src/main/assets/server/server-package.json").read_bytes()
        with zipfile.ZipFile(self.apk, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("classes.dex", b"dex-placeholder" * 128)
            archive.writestr(verifier.APK_SERVER_ZIP, server_zip)
            archive.writestr(verifier.APK_SERVER_MANIFEST, server_manifest)

    def write_aapt(self, package: str = "com.zulfiqaresports.app", version_code: int = 31,
                   version_name: str = "0.31.0-major-scoring") -> None:
        self.aapt.write_text(
            "#!/usr/bin/env python3\n"
            "print(\"package: name='" + package + "' versionCode='" + str(version_code)
            + "' versionName='" + version_name + "' platformBuildVersionName='16'\")\n",
            encoding="utf-8",
        )
        self.aapt.chmod(0o755)

    def test_exact_embedded_server_and_compiled_android_identity_are_accepted(self) -> None:
        report = verifier.verify_apk(self.apk, ROOT, self.aapt)
        self.assertEqual("Android debug APK", report["artifactType"])
        self.assertEqual("com.zulfiqaresports.app", report["apkPackageName"])
        self.assertEqual("0.31.0-major-scoring", report["androidVersionName"])
        self.assertEqual(31, report["androidVersionCode"])
        self.assertEqual("1.3.0", report["serverPackageVersion"])
        self.assertEqual("1.3.0", report["serverApiVersion"])
        self.assertEqual(7, len(report["checks"]))

    def test_compiled_apk_version_mismatch_is_rejected(self) -> None:
        self.write_aapt(version_code=26, version_name="0.26.0-phase5")
        with self.assertRaises(verifier.VerificationError):
            verifier.verify_apk(self.apk, ROOT, self.aapt)

    def test_modified_embedded_server_package_is_rejected(self) -> None:
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            with zipfile.ZipFile(self.apk, "a", compression=zipfile.ZIP_DEFLATED) as archive:
                archive.writestr(verifier.APK_SERVER_ZIP, b"tampered-server-zip")
        with self.assertRaises(verifier.VerificationError):
            verifier.verify_apk(self.apk, ROOT, self.aapt)

    def test_missing_server_manifest_is_rejected(self) -> None:
        missing = self.temp_root / "missing-manifest.apk"
        with zipfile.ZipFile(self.apk) as source, zipfile.ZipFile(missing, "w") as target:
            for item in source.infolist():
                if item.filename != verifier.APK_SERVER_MANIFEST:
                    target.writestr(item, source.read(item.filename))
        with self.assertRaises(verifier.VerificationError):
            verifier.verify_apk(missing, ROOT, self.aapt)

    def test_missing_dex_is_rejected(self) -> None:
        no_dex = self.temp_root / "no-dex.apk"
        with zipfile.ZipFile(self.apk) as source, zipfile.ZipFile(no_dex, "w") as target:
            for item in source.infolist():
                if item.filename != "classes.dex":
                    target.writestr(item, source.read(item.filename))
        with self.assertRaises(verifier.VerificationError):
            verifier.verify_apk(no_dex, ROOT, self.aapt)


if __name__ == "__main__":
    unittest.main(verbosity=2)
