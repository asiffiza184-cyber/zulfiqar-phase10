# Phase 5 — integrated release CI

Release: Android `0.26.0-phase5` (`versionCode 26`)  
Companion server: package `1.2.1`, API `1.2.0`  
Date: 2026-12-12

## Change

The Android GitHub Actions workflow now has two independent release jobs:

1. **Android build:** JDK 17, Android SDK Platform 37 / Build Tools 36.0.0, repository source checks, Android unit tests, debug APK assembly and APK artifact upload.
2. **Bundled server verification:** CRC-check and safely extract the exact server ZIP under `app/src/main/assets/server/`, install that extracted package's `backend/requirements.txt`, then run `compileall` and the full backend pytest suite using the declared native dependencies, including `aiosqlite`.

The bundled-server workflow rejects archive path traversal and symbolic-link entries before extraction. Testing the embedded archive directly prevents the separately extracted or stale server tree from being mistaken for the package shipped by the Android app.

## Preserved data/security boundaries

- Android Room schema remains `9`.
- Server synchronization ledger schema remains `3`.
- Companion server remains package `1.2.1` / API `1.2.0`.
- Android and server record synchronization release gates remain OFF.
- No player or match data is uploaded by this CI change.
- Server ZIP continues to be delivered inside the Android app source and exported by the in-app Server Management action.

## Validation boundary

Local source validation checks the workflow structure, package inclusion, CRC, dependency declarations, release versions and disabled sync gates. This environment cannot execute GitHub Actions, download the Gradle distribution, install Android SDK Platform 37, or retrieve the backend dependency set. Therefore Phase 5 does **not** claim that Android Gradle build, APK assembly, native `aiosqlite` pytest suite, emulator tests or physical-device tests have passed. The first successful run of the integrated GitHub Actions workflow must provide that evidence.
