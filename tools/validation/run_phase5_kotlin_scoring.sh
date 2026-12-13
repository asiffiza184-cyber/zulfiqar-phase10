#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
if ! command -v kotlinc >/dev/null 2>&1 || ! command -v java >/dev/null 2>&1; then
  echo "kotlinc and java are required for this focused scoring test." >&2
  exit 2
fi
kotlinc \
  "$ROOT/tools/validation/phase5-kotlin/CoreStubs.kt" \
  "$ROOT/tools/validation/phase5-kotlin/ValidatorStub.kt" \
  "$ROOT/app/src/main/java/com/zulfiqaresports/app/domain/BrTeamLayout.kt" \
  "$ROOT/app/src/main/java/com/zulfiqaresports/app/domain/BrTeamScoring.kt" \
  "$ROOT/app/src/main/java/com/zulfiqaresports/app/results/model/ResultReport.kt" \
  "$ROOT/app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt" \
  "$ROOT/tools/validation/phase5-kotlin/Main.kt" \
  -include-runtime -d "$TMP/br-team-scoring-tests.jar"
java -jar "$TMP/br-team-scoring-tests.jar"
