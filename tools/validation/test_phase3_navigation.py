from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
MAIN = (ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt").read_text()
CHROME = (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/components/AppChrome.kt").read_text()
MORE = (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/screens/MoreScreen.kt").read_text()
STACK = (ROOT / "app/src/main/java/com/zulfiqaresports/app/ui/navigation/NavigationStack.kt").read_text()

# The registered route enum and the content switch must stay in sync.
enum_match = re.search(r"private enum class Destination\s*\{(.*?)\n\}", MAIN, re.S)
assert enum_match, "Destination enum missing"
routes = {token.strip() for token in re.split(r"[,\n]", enum_match.group(1)) if token.strip()}
assert "MORE" in routes, "More route is not registered"
for route in routes:
    assert f"Destination.{route}" in MAIN, f"Destination {route} is not referenced in MainActivity"

# Every route has a when-branch, either standalone or grouped.
branch_block = MAIN[MAIN.index("when (destination) {"):]
for route in routes:
    assert re.search(rf"Destination\.{route}\s*(?:->|,)", branch_block), f"No route branch for {route}"

# Primary navigation is intentionally limited to five useful roots.
assert 'HOME("Home"' in CHROME
assert 'RECORDS("Matches"' in CHROME
assert 'PLAYERS("Players"' in CHROME
assert 'RESULTS("Results"' in CHROME
assert 'MORE("More"' in CHROME
assert "Destination.MORE.name" in MAIN

# Saved stack operations and save/restore are wired into the app.
for operation in ("push", "replaceCurrent", "selectRoot", "pop", "rootSelection", "returnTo"):
    assert f"fun {operation}(" in STACK, f"NavigationStack.{operation} missing"
assert "NavigationStack.Saver" in MAIN
assert "navigationStack.pop()" in MAIN
assert "navigationStack.selectRoot(target.name)" in MAIN

# More hub links only to implemented, dedicated destinations.
for callback in (
    "onOpenSettings", "onOpenDatabase", "onOpenActivity", "onOpenBackup",
    "onOpenServer", "onOpenScoringRules", "onOpenPrivacy", "onOpenAbout"
):
    assert callback in MORE, f"More hub callback missing: {callback}"
assert "Destination.MORE -> MoreScreen(" in MAIN

# Sensitive transient data is cleared when its workflow is left.
assert "Destination.CSV_IMPORT_PREVIEW -> csvImportPreview = null" in MAIN
assert "Destination.RESTORE_CONFIRM ->" in MAIN and "inspectedBackup = null" in MAIN

print(f"Phase 3 navigation checks passed: {len(routes)} registered destinations, 5 root tabs, saved back stack, More hub and transient-state cleanup.")
