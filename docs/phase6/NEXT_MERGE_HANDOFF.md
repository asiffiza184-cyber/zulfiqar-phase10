# Phase 6 handoff for the later full-source merge

## Baseline used for this Phase 6 package

The Phase 6 code changes in this package were applied to the newest Android/server bundle supplied in `Download.zip`:

- `ZULFIQAR-E-SPORTS-SERVER-PHASE-4-ANDROID-CONNECTION.zip`
- Android app `0.21.0-hybrid`, Room schema `9`
- This bundle carries the Server Phase 1–4 source and current Personal Server health/sign-in integration. Record push/pull sync is still disabled.

## Other supplied archives intentionally not overlaid

- `ZULFIQAR-E-SPORTS-PHASE-1-CLEAN-SOURCE.zip`: historical integrated master labeled `0.11.0-final-integration`, schema `7`.
- `ZULFIQAR-E-SPORTS-PHASE-2-BRANDED-SOURCE.zip`: branded historical source labeled `0.11.0-final-integration`, schema `7`.
- `ZULFIQAR-E-SPORTS-PHASE-8-FINAL-QA-SOURCE.zip`: offline source `0.19.0-offline`, schema `9`.
- `ZULFIQAR-E-SPORTS-SETTINGS-REDESIGN-v0.20.0.zip`: offline source `0.20.0-offline`, schema `9`.
- Server Phase 1, 2 and 3 ZIPs: earlier server milestones retained for comparison; Phase 4 is the newest supplied combined server/app bundle.

These are different generations of the same project. Do not unzip them on top of each other blindly. The older schema-7 project and v0.19/v0.20 offline branches can overwrite newer branding, Settings UI, Personal Server connection work, Gradle configuration and migration history.

## Merge checks for the next step

1. Keep one canonical Room database/migration chain and compare every entity/DAO before copying source.
2. Preserve the newest branding and Settings screens without replacing the `0.21.0-hybrid` Personal Server health/sign-in route.
3. Keep app offline-first. Do not turn on record sync or background sync just because the server code exists; that needs its own device authorization and end-to-end tests.
4. Reconcile manifest permissions and `network_security_config.xml`; remote HTTPS and loopback-only cleartext rules must remain intact.
5. Preserve the current CSV name/UID checks, finalization guard and transactional bulk writer.
6. Run repository checks, Room migrations, Android unit tests, APK build and a physical Android 8.1+ test after merge.

No data database or secrets are part of this source archive.
