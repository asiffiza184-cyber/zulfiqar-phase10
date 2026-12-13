# Phase 5 isolated Kotlin scoring test

Run from the Android source root:

```bash
bash tools/validation/run_phase5_kotlin_scoring.sh
```

The test compiles the actual `BrTeamLayout.kt` and `BrTeamScoring.kt` source files with minimal Room/domain data stubs, then checks complete Duo and Squad fixtures plus invalid placement, missing-kill, and invalid-Booyah cases. It is a focused logic/compiler check; it does not replace a full Android Gradle build or device test.
