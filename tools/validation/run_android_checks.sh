#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
python -c 'import PIL' || { echo "Pillow is required: python -m pip install pillow" >&2; exit 2; }
if command -v kotlinc >/dev/null 2>&1; then
  ./tools/validation/run_phase7_kotlin_lone_wolf.sh
else
  echo "SKIP: isolated Lone Wolf Kotlin harness (kotlinc is not installed; Android CI compile/test remains configured)"
fi
for test in test_phase4_br_team_slots.py test_phase6_cs_mode.py test_phase7_lone_wolf.py test_phase2_branding.py test_migration_7_8.py test_migration_8_9.py test_phase5_migration_backup_recovery.py test_phase5_br_team_scoring.py test_phase6_contract.py test_phase7_backup_contract.py test_phase7_emulator_ci.py test_phase8_backup_runtime_ci.py test_phase8_performance_and_features.py test_server_package_bundle.py test_server_connection_phase2.py test_phase3_device_authorization.py test_phase4_ledger_integrity.py test_phase5_integrated_ci.py test_phase6_release_ci.py test_android_contract_parity.py test_phase6_release_artifact_verifier.py test_ui_stability_and_assets.py test_ui_design_system_phase2.py test_phase3_navigation.py test_phase9_source_packaging.py test_phase9_release_readiness.py test_phase10_build_pipeline.py test_major_scoring_contract.py; do
  echo "== $test =="
  python -u "tools/validation/$test"
done
