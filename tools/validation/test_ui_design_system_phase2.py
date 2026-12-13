#!/usr/bin/env python3
"""Static contract checks for the Phase 2 Compose design-system foundation."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

colors = read("app/src/main/java/com/zulfiqaresports/app/ui/theme/Color.kt")
tokens = read("app/src/main/java/com/zulfiqaresports/app/ui/theme/DesignTokens.kt")
theme = read("app/src/main/java/com/zulfiqaresports/app/ui/theme/Theme.kt")
components = read("app/src/main/java/com/zulfiqaresports/app/ui/components/ZfqDesignSystem.kt")
home = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/HomeScreen.kt")
doc = read("docs/ui-overhaul/PHASE_2_DESIGN_SYSTEM.md")

checks: list[tuple[str, bool]] = [
    ("AMOLED background and brand palette are centralized", "0xFF08090C" in colors and "0xFFDC2948" in colors and "0xFFD9B36B" in colors),
    ("Semantic success, warning, error and info colors exist", all(name in colors for name in ("Green", "Warning", "Error", "Info"))),
    ("Shared spacing defines a 48dp target and 54dp primary action", "val touchTarget = 48.dp" in tokens and "val primaryActionHeight = 54.dp" in tokens),
    ("Shared corner shapes are centralized", all(name in tokens for name in ("control", "card", "featureCard", "dialog", "pill"))),
    ("Material typography is configured centrally", "typography = ZfqTypography" in theme and "headlineSmall = TextStyle" in theme),
    ("Page, section and primary/secondary action components exist", all(name in components for name in ("ZfqPageHeader", "ZfqSectionHeading", "ZfqPrimaryButton", "ZfqSecondaryButton"))),
    ("Navigation cards, metrics, status badge and confirmation dialog exist", all(name in components for name in ("ZfqActionCard", "ZfqMetricCard", "ZfqStatusBadge", "ZfqConfirmDialog"))),
    ("Home screen uses the common primary action and metric cards", "ZfqPrimaryButton(" in home and "ZfqMetricCard(" in home),
    ("Page architecture preserves BR/CS/Lone Wolf boundaries", all(name in doc for name in ("### BR", "### CS", "### Lone Wolf"))),
    ("Phase boundaries explicitly defer modes and database migrations", "does not add tournament modes" in doc and "Room migrations" in doc),
]

failed = 0
for label, passed in checks:
    print(f"{'PASS' if passed else 'FAIL'}: {label}")
    failed += 0 if passed else 1
print(f"\nPhase 2 design-system contract: {len(checks) - failed}/{len(checks)} checks passed")
raise SystemExit(1 if failed else 0)
