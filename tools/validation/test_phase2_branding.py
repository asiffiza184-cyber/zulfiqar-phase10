#!/usr/bin/env python3
"""Static regression checks for Integration Phase 2 ZFQ branding and UI."""
from __future__ import annotations

import hashlib
import re
import struct
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app"
SRC = APP / "src/main"
JAVA = SRC / "java/com/zulfiqaresports/app"
ANDROID = "{http://schemas.android.com/apk/res/android}"

checks: list[tuple[str, bool]] = []
def check(label: str, ok: bool) -> None:
    checks.append((label, bool(ok)))

def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")

def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()

def png_size(path: Path) -> tuple[int, int] | None:
    data = path.read_bytes()
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n" or data[12:16] != b"IHDR":
        return None
    return struct.unpack(">II", data[16:24])

# Project identity must not drift while old source branches are reconciled.
build = read(APP / "build.gradle.kts")
manifest_path = SRC / "AndroidManifest.xml"
manifest = ET.parse(manifest_path).getroot()
check("Application ID remains com.zulfiqaresports.app", 'applicationId = "com.zulfiqaresports.app"' in build)
check("App version is 0.31.0-major-scoring / code 31", 'versionName = "0.31.0-major-scoring"' in build and "versionCode = 31" in build)
check("Minimum supported Android API remains 26", "minSdk = 26" in build)
app_node = manifest.find("application")
check("Manifest uses ZULFIQAR E SPORTS label", app_node is not None and app_node.get(ANDROID + "label") == "ZULFIQAR E SPORTS")
check("Manifest references regular and round ZFQ launcher icons", app_node is not None and app_node.get(ANDROID + "icon") == "@mipmap/ic_launcher" and app_node.get(ANDROID + "roundIcon") == "@mipmap/ic_launcher_round")

# Room schema and every historical migration are preserved while adding BR team-slot metadata.
database = read(JAVA / "data/local/ZulfiqarDatabase.kt")
check("Room is at schema version 12 through the shared constant", "version = ZFQ_DATABASE_SCHEMA_VERSION" in database and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in database)
check("All explicit Room migrations 1→12 remain present", all(re.search(rf"Migration\({a},\s*{b}\)", database) for a, b in [(1,2),(2,3),(3,4),(4,5),(5,6),(6,7),(7,8),(8,9),(9,10),(10,11),(11,12)]))
check("Destructive Room migration fallback remains absent", "fallbackToDestructiveMigration" not in database)

# Original artwork and transparent production asset identity.
original = ROOT / "assets/brand/zfq_original_owner_supplied.webp"
transparent = ROOT / "assets/brand/zfq_emblem_transparent.png"
drawable = SRC / "res/drawable-nodpi/zfq_emblem.png"
check("Owner-supplied original artwork is retained", original.is_file() and original.stat().st_size > 0)
check("Transparent emblem source is present", transparent.is_file() and transparent.stat().st_size > 0)
check("Android drawable is byte-identical to transparent brand source", transparent.is_file() and drawable.is_file() and sha256(transparent) == sha256(drawable))
check("Redundant duplicate transparent logo is removed", not (ROOT / "assets/brand/zfq_logo_transparent.png").exists())


# Small transparent UI asset avoids decoding the 1536px report master on common screens.
ui_emblem = SRC / "res/drawable-nodpi/zfq_emblem_ui.webp"
check("Optimized 512px transparent UI emblem is bundled", ui_emblem.is_file() and ui_emblem.stat().st_size < 300_000)
check("Full-resolution source emblem remains available for print-quality reports", drawable.is_file() and png_size(drawable) == (1536, 1536))

# Launcher density set and adaptive icon mappings.
expected = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for density, size in expected.items():
    icon = SRC / f"res/mipmap-{density}/ic_launcher.png"
    round_icon = SRC / f"res/mipmap-{density}/ic_launcher_round.png"
    check(f"{density} launcher and round icons have {size}px dimensions", icon.is_file() and png_size(icon) == (size, size) and round_icon.is_file() and png_size(round_icon) == (size, size))
    check(f"{density} launcher variants are byte-identical", icon.is_file() and round_icon.is_file() and sha256(icon) == sha256(round_icon))

for name in ["ic_launcher.xml", "ic_launcher_round.xml"]:
    path = SRC / f"res/mipmap-anydpi-v26/{name}"
    try:
        root = ET.parse(path).getroot()
        background = root.find("background")
        foreground = root.find("foreground")
        ok = root.tag == "adaptive-icon" and background is not None and foreground is not None and background.get(ANDROID + "drawable") == "@color/zfq_icon_background" and foreground.get(ANDROID + "drawable") == "@mipmap/zfq_launcher_foreground"
    except (ET.ParseError, OSError):
        ok = False
    check(f"Adaptive {name} resolves to ZFQ background and foreground", ok)

# Legacy launch screen and Android 12+ system splash.
legacy_launch = SRC / "res/drawable/zfq_launch_background.xml"
legacy_styles = SRC / "res/values/styles.xml"
modern_styles = SRC / "res/values-v31/styles.xml"
check("Legacy launch background uses the ZFQ emblem", legacy_launch.is_file() and "@drawable/zfq_emblem" in read(legacy_launch))
check("Pre-Android 12 theme references branded launch background", legacy_styles.is_file() and "@drawable/zfq_launch_background" in read(legacy_styles))
check("Android 12+ splash theme uses branded emblem", modern_styles.is_file() and "windowSplashScreenAnimatedIcon" in read(modern_styles) and "@drawable/zfq_emblem" in read(modern_styles))
colors = read(SRC / "res/values/zfq_brand_colors.xml")
check("ZFQ palette preserves AMOLED black, crimson and gold", all(value in colors for value in ["#08090C", "#E32645", "#D6AE62"]))

# The official mark is used in live app surfaces and report exports.
chrome = read(JAVA / "ui/components/AppChrome.kt")
home = read(JAVA / "ui/screens/HomeScreen.kt")
settings = read(JAVA / "ui/screens/SettingsScreen.kt")
about = read(JAVA / "ui/screens/AboutScreen.kt")
export = read(JAVA / "results/export/ResultExportService.kt")
png_renderer = read(JAVA / "results/render/ResultPngRenderer.kt")
pdf_renderer = read(JAVA / "results/render/ResultPdfRenderer.kt")
check("Home navigation chrome uses optimized official UI emblem", "R.drawable.zfq_emblem_ui" in chrome and "ZULFIQAR E SPORTS lion emblem" in chrome)
check("Home screen displays shared BrandHeader", "BrandHeader(onOpenSettings = onOpenSettings)" in home)
check("Settings hub stays operational and brand art remains on dedicated About page", "Essential app controls" in settings and "R.drawable.zfq_emblem_ui" in about)
check("About screen uses optimized official ZFQ UI emblem", "R.drawable.zfq_emblem_ui" in about)
check("PNG result export uses full-resolution ZFQ emblem", "R.drawable.zfq_emblem" in export and "ResultPngRenderer.render(report, audience, brandEmblem)" in export and "brandEmblem: Bitmap?" in png_renderer)
check("PDF result export uses full-resolution ZFQ emblem", "R.drawable.zfq_emblem" in export and "ResultPdfRenderer.write(report, audience, stream, brandEmblem)" in export and "brandEmblem: Bitmap?" in pdf_renderer)

# All bundled Android XML resources must parse.
xml_paths = list((SRC / "res").rglob("*.xml")) + [manifest_path]
xml_errors = []
for path in xml_paths:
    try:
        ET.parse(path)
    except ET.ParseError as exc:
        xml_errors.append(f"{path.relative_to(ROOT)}: {exc}")
check(f"All Android XML resources parse ({len(xml_paths)} files)", not xml_errors)

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
if xml_errors:
    for error in xml_errors:
        print(f"XML ERROR: {error}")
print(f"\nPhase 2 branding/UI validation: {len(checks) - len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
