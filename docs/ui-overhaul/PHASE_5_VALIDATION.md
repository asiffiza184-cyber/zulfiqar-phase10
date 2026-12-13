# Phase 5 Validation Report

## Results

- Phase 5 static contract: **22/22 passed**.
- Kotlin compiler/domain harness: **Duo passed and Squad passed** using the real `BrTeamLayout.kt`, `BrTeamScoring.kt`, and result validator with minimal data-model stubs.
- Actual SQLite migration/recovery test: **7/7 passed**, including execution of the schema 11 → 12 migration, creation of 24 Duo team rows and 12 Squad team rows, and preservation of the existing Solo record.
- UI stability and assets: **20 passed, 0 failed**.
- UI design-system contract: **10/10 passed**.
- Navigation route checks: **24 registered destinations, 5 root tabs, saved back stack and More hub passed**.
- Source packaging tests: **7/7 passed**.
- Release readiness contract: **26/26 passed**.
- Existing BR Solo scoring regression contract: **54/54 passed**.
- APK verifier unit tests: **5/5 passed**.
- The remaining backup, server-package, sync-gate, authorization, ledger, CI and Android contract scripts in `tools/validation/run_android_checks.sh` also passed in the validation run.

## Kotlin harness output

```text
PASS DUO: teams=24, members=48, points=24, invalid scoring/report cases blocked
PASS SQUAD: teams=12, members=48, points=12, invalid scoring/report cases blocked
```

The harness rejects invalid/duplicate team placements, missing member kills, incorrect Booyah state, malformed member assignments and inconsistent report totals.

## Android build limitation

The Gradle wrapper build was attempted but could not download the pinned Gradle 9.7.0 distribution because the environment's DNS/network lookup failed (`UnknownHostException` for `services.gradle.org`). The environment also did not provide a configured Android SDK. Therefore:

- Android Gradle compilation: **not verified**.
- APK assembly: **not completed**.
- Emulator/physical-device runtime and visual tests: **not performed**.

The Kotlin domain harness is a real Kotlin compiler/run check for the scoring and report-validation core; it is not a substitute for a full Android Gradle build.

## Scoring policy status

Duo/Squad team placement points (24→1 for Duo and 12→1 for Squad), summed member kills, one +2 Booyah bonus, and shared ranks for equal totals are implemented as a provisional policy. The app owner has not yet confirmed this exact formula. The scoring policy is isolated for straightforward adjustment.
