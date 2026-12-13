# Phase 6 — APK and embedded Server artifact verification

Android release: `0.27.0-phase6` (`versionCode 27`)  
Companion Server: package `1.2.1`, API `1.2.0`  
Room schema: `9`  
Server sync-ledger schema: `3`

## Why this phase exists

Phase 5 added an Android build job and a separate native backend test job, but it did not prove that the APK produced by the Android build actually contained the same companion-server ZIP and package manifest that were validated from source. Phase 6 closes that artifact-identity gap and verifies the compiled APK identity itself.

## CI sequence

1. Run source, asset, migration and release-contract validations.
2. Run Android unit tests and assemble the debug APK with the configured JDK/Android SDK toolchain.
3. Use Android `aapt dump badging` to compare the compiled APK package ID, version name and version code against Gradle configuration.
4. Verify APK ZIP CRC, required DEX entry, source Server ZIP CRC, source Server package size/SHA-256 against `server-package.json`, and byte-for-byte equality of the embedded Server ZIP and package manifest.
5. Write `app-debug.apk.sha256` and `app-debug.apk.verification.json` next to the APK.
6. Upload the APK and both verification sidecars as a single CI artifact.
7. Independently extract and run the complete test suite from the Server ZIP embedded in the Android source package.

## Local Phase 6 validation

The complete Android source-validation runner completed **203/203 checks and test cases**. Phase 6-specific coverage includes:

- Release workflow contract: **15/15 checks passed**.
- APK verifier regression suite: **5/5 tests passed**, including compiled version mismatch, modified embedded Server ZIP, missing manifest and missing DEX cases.
- Workflow YAML parse and Phase 6 Python syntax checks: passed.
- Existing Room migration, backup/recovery, branding, UI stability, device authorization, sync ledger, server package and Android/server contract checks: passed in the complete 203-case run.

## Scope and limits

The artifact verifier uses the Python standard library plus Android SDK `aapt` in CI. It proves that the produced APK is a valid ZIP archive, that its compiled application ID/version matches Gradle configuration, and that it carries the exact Server source package/manifest from the checked-out Android project. It does not prove that the app starts, UI flows work, Android Keystore is available, database migrations run on a physical device, SAF export works with every document provider, or hosted HTTPS/multi-device recovery is correct.

No real APK was built in the local preparation environment: it has Java 21 but not JDK 17, and no Android SDK/sdmanager. GitHub Actions has not yet been executed from this preparation environment. The first successful workflow run is required before describing an APK as CI-built. The native backend suite also remains pending locally because `aiosqlite` could not be retrieved while DNS/network package access was unavailable. The CI server job installs the exact dependencies from the bundled server's own requirements file before running pytest.

## Data safety boundary

The companion Server package and API versions do not change in this phase. Android Room remains schema `9`; the Server sync ledger remains schema `3`. Android and Server record synchronization remain disabled. This phase does not change server authorization, conflict handling, local data, reports, or backup formats.
