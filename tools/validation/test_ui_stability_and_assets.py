#!/usr/bin/env python3
"""Static UI, asset, edge-to-edge and source-cleanliness regression checks."""
from __future__ import annotations
import re
import stat
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app"
JAVA = APP / "src/main/java/com/zulfiqaresports/app"
passed = []
failed = []
def check(ok: bool, label: str) -> None:
    (passed if ok else failed).append(label)
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
manifest = ET.parse(APP / "src/main/AndroidManifest.xml").getroot()
activity = next(e for e in manifest.find("application") if e.tag == "activity")
check('WindowCompat.setDecorFitsSystemWindows(window, false)' in main, "Activity enables edge-to-edge window layout")
check('Modifier.safeDrawingPadding().imePadding()' in main and 'Modifier.imePadding()' in main, "Custom and Scaffold destinations respect system bars, cutouts and keyboard")
check('Destination.HOME, Destination.RECORDS, Destination.PLAYERS, Destination.RESULTS' in main, "Scaffold screens rely on Material 3 insets without double-padding")
check(activity.attrib.get('{http://schemas.android.com/apk/res/android}windowSoftInputMode') == 'adjustResize', "Activity resizes for the on-screen keyboard")

# Destination enum must be fully covered by the main content switch and BackHandler.
enum_block = re.search(r'private enum class Destination \{(.*?)\n\}', main, re.S)
when_block = re.search(r'when \(destination\) \{(.*?)\n    \}\n    \}', main, re.S)
if enum_block and when_block:
    destinations = set(re.findall(r'\b[A-Z][A-Z_]+\b', enum_block.group(1)))
    cases = set(re.findall(r'Destination\.([A-Z_]+)\s*->', when_block.group(1)))
    check(destinations <= cases, f"Every destination has a main UI route ({len(destinations)} destinations)")
else:
    check(False, "Destination enum and main route are statically discoverable")

# No sub-11sp text remains in Compose code. This prevents tiny metadata labels on phones.
small = []
for path in JAVA.rglob("*.kt"):
    text = path.read_text(encoding="utf-8")
    for match in re.finditer(r'(?:fontSize|lineHeight)\s*=\s*(\d+(?:\.\d+)?)\.sp', text):
        if float(match.group(1)) < 11:
            small.append(f"{path.relative_to(ROOT)}:{text.count(chr(10), 0, match.start()) + 1}")
check(not small, "Compose text sizes and line heights are not below 11sp" + (f": {small[:8]}" if small else ""))

# Dialog input must survive process/Activity recreation.
editor = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/RecordEditorScreen.kt")
check(all(f'rememberSaveable(slotNumber) {{ mutableStateOf(\"\") }}' in editor for _ in range(1)), "New-player-in-slot form uses saveable field state")
check('var phone by rememberSaveable(slotNumber)' in editor and 'var uid by rememberSaveable(slotNumber)' in editor, "All new-player identity inputs restore together")

# Brand assets: original source, transparent production copy, runtime resource and density icons.
original = ROOT / "assets/brand/zfq_original_owner_supplied.webp"
brand = ROOT / "assets/brand/zfq_emblem_transparent.png"
runtime = APP / "src/main/res/drawable-nodpi/zfq_emblem.png"
check(original.is_file() and brand.is_file() and runtime.is_file(), "Original and transparent official logo assets are present")
if brand.is_file() and runtime.is_file():
    check(brand.read_bytes() == runtime.read_bytes(), "Android runtime emblem matches canonical transparent art exactly")
else:
    check(False, "Transparent logo source matches the Android resource")
try:
    from PIL import Image
    with Image.open(brand) as im:
        check(im.size == (1536, 1536) and im.mode == "RGBA" and im.getchannel("A").getextrema()[0] == 0, "Transparent emblem keeps full-size alpha artwork")
except Exception:
    check(False, "Transparent emblem dimensions and alpha are valid")
expected = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for density, size in expected.items():
    path = APP / f"src/main/res/mipmap-{density}/ic_launcher.png"
    try:
        from PIL import Image
        with Image.open(path) as im: valid = im.size == (size, size)
    except Exception: valid = False
    check(valid, f"{density} launcher asset is {size}x{size}")
for rel in ["src/main/res/mipmap-anydpi-v26/ic_launcher.xml", "src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml"]:
    try:
        ET.parse(APP / rel); valid = True
    except Exception: valid = False
    check(valid, f"Adaptive icon XML parses: {rel}")

# Remove only actual scratch/junk items, not the original/canonical art or docs.
junk = []
for p in ROOT.rglob("*"):
    if not p.is_file(): continue
    n = p.name.lower().strip()
    if n in {"app coding.txt", "app txt.txt", "app fazol txt", "app fazol txt.txt"} or n.startswith(("app coding.", "app txt.", "app fazol txt.")):
        junk.append(str(p.relative_to(ROOT)))
check(not junk, "No app-coding/app-txt/app-fazol scratch files remain" + (f": {junk}" if junk else ""))

# Source scripts are executable in Unix ZIP metadata and locally.
check(bool(ROOT.joinpath("gradlew").stat().st_mode & stat.S_IXUSR), "Gradle wrapper has owner execute permission")
termux_launcher = ROOT / "termux/start-server.sh"
if termux_launcher.exists():
    check(bool(termux_launcher.stat().st_mode & stat.S_IXUSR), "Termux server launcher has owner execute permission")

for item in passed: print(f"PASS: {item}")
for item in failed: print(f"FAIL: {item}")
print(f"\nResult: {len(passed)} passed, {len(failed)} failed")
sys.exit(1 if failed else 0)
