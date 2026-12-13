# Phase 3 Validation Report

## Passed in this environment

- `python -m compileall -q backend/app backend/tests`: passed.
- `bash tools/server-validation/run-available-checks.sh`: 44 passed.
- Android source validation suite: 155 checks passed, including 24 new Phase 3 device-authorization checks; branding/assets, migrations, backup/security, server package integrity, server connection, contract parity and UI stability checks also passed.
- Source archive ZIP integrity was verified before changes; the regenerated embedded server archive and final Android archive are verified separately in the delivery process.

## Not run / blocked

- Full `test_security.py` and `test_security_api.py`: not collected because this environment does not have `aiosqlite`; installing it was blocked by DNS/network unavailability.
- Android Gradle build/APK: not verified. The Gradle wrapper could not download Gradle 9.7.0 because DNS/network access to `services.gradle.org` was unavailable. `ANDROID_HOME` and `ANDROID_SDK_ROOT` are not configured in this environment; a local JDK 17 and Android SDK Platform 37/Build Tools are required for a real build.
- Emulator/physical-device and live server deployment: not tested.

A passing static check is not a substitute for runtime tests. Record synchronization is disabled by both release gates; no app data sync is enabled by this phase.
