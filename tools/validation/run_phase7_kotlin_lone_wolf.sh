#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
KOTLINC="$(command -v kotlinc || true)"
if [[ -z "$KOTLINC" ]]; then
  echo "kotlinc is required for the isolated Lone Wolf domain test" >&2
  exit 2
fi
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
"$KOTLINC" \
  tools/validation/phase6_cs_harness/StubEntities.kt \
  app/src/main/java/com/zulfiqaresports/app/domain/BrTeamLayout.kt \
  app/src/main/java/com/zulfiqaresports/app/domain/CsMatchLayout.kt \
  app/src/main/java/com/zulfiqaresports/app/domain/LoneWolfMatchLayout.kt \
  app/src/main/java/com/zulfiqaresports/app/domain/TournamentSlotLayout.kt \
  app/src/main/java/com/zulfiqaresports/app/domain/LoneWolfMatchOutcome.kt \
  app/src/main/java/com/zulfiqaresports/app/results/model/ResultReport.kt \
  app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt \
  tools/validation/phase7_lone_wolf_harness/Main.kt \
  -include-runtime -d "$TMP/phase7-lone-wolf-tests.jar"
java -jar "$TMP/phase7-lone-wolf-tests.jar"
