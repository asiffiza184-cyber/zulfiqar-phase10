#!/usr/bin/env bash
# Build, unit-test and verify the exact private-sideload debug APK.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

EVIDENCE_DIR="${ZFQ_BUILD_EVIDENCE_DIR:-build/ci-evidence}"
mkdir -p "$EVIDENCE_DIR"
python tools/release/check_android_build_environment.py \
  --root . \
  --require-build \
  --json "$EVIDENCE_DIR/android-build-preflight.json"

./gradlew --no-daemon --stacktrace :app:testDebugUnitTest :app:assembleDebug

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$SDK_ROOT" ]]; then
  echo "ANDROID_SDK_ROOT or ANDROID_HOME is required after preflight" >&2
  exit 2
fi
AAPT="$SDK_ROOT/build-tools/36.0.0/aapt"
APK="app/build/outputs/apk/debug/app-debug.apk"
python tools/release/verify_android_apk.py --root . --apk "$APK" --aapt "$AAPT"

printf 'APK: %s/%s\n' "$ROOT" "$APK"
printf 'Verified APK checksum sidecar: %s.sha256\n' "$APK"
