# Integration Phase 2 — Official Branding & Android UI Reconciliation

**Canonical base:** Android `0.21.0-hybrid`, `versionCode=21`, Room schema `9`.

## Outcome

Phase 2 was already functionally present in the Phase 1 canonical source. The older owner-branded source archive contains the original branding implementation, but it is an earlier full-app branch. Its branding resources were compared against the canonical tree and the logo/icon resource bytes match. The complete older `MainActivity`, Room database, repositories and UI screens were deliberately not copied over the newer tree.

No Kotlin application feature, Room entity, migration, package ID, app version or runtime/network behavior was changed in this phase. The work adds a reproducible branding/UI regression validator and records the source comparison.

## Verified branding integration

- Owner-supplied original artwork is retained byte-for-byte at `assets/brand/zfq_original_owner_supplied.webp`.
- The transparent production emblem at `assets/brand/zfq_emblem_transparent.png` is byte-identical to Android's `drawable-nodpi/zfq_emblem.png`.
- The duplicate `assets/brand/zfq_logo_transparent.png` is absent. In the older branded archive, it was byte-identical to `zfq_emblem_transparent.png`; retaining both would only duplicate the same source art.
- Legacy launcher assets exist at mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi and their dimensions match 48/72/96/144/192 px.
- Adaptive launcher icon XML for regular and round variants resolves to the ZFQ background color and foreground resource.
- Android 8.1–11 uses the ZFQ layer-list launch background. Android 12+ uses the API-31 splash theme with the ZFQ emblem.
- Home uses the shared `BrandHeader`, which draws the ZFQ emblem and wordmark.
- Settings and About surfaces use the emblem and the shared ZFQ settings components/palette.
- PNG and PDF result export both load the same emblem and pass it into their respective renderers.
- Brand palette resources remain the AMOLED black / crimson / gold values used by the app theme.

## UI/source reconciliation decision

The older branding archive includes an entire earlier Android app tree. The current `0.21.0-hybrid` tree already includes the branded Home header, current navigation, Settings redesign, profile/report flows, Phase 6 lifecycle/CSV features, server health/sign-in sources, and Room schema 9. Replacing those files with the earlier branch would risk downgrading data contracts and app workflows. Therefore only source evidence and verification were carried forward; duplicate application code was not merged.

The Settings redesign (`docs/phase9/SETTINGS_REDESIGN.md`) is already in the canonical source and remains intact. Preferences are persisted and consumed by navigation/player-list UI as documented there.

## Non-regression boundaries

- `applicationId` remains `com.zulfiqaresports.app`.
- App version remains `0.21.0-hybrid` / code `21`.
- Room schema remains `9`; the migration chain remains unchanged.
- The existing optional Personal Server health/contract test and sign-in path remains as-is.
- Record push/pull and background synchronization remain inactive. No new server exposure or network behavior is introduced.
- The app remains admin-only; no player-facing app, game-room control, or payout system is added.

## Verification

Run from the repository root:

```bash
python3 tools/validation/test_phase2_branding.py
python3 tools/validation/test_settings_redesign.py
python3 tools/validation/final_release_check.py
```

The dedicated Phase 2 validator uses only Python's standard library. It checks XML parsing, app identity/version/Room compatibility, branding asset hashes, launcher density sizes, adaptive icons, launch/splash references, Home/Settings/About usage, and PNG/PDF result branding.

This is static source validation, not a Gradle build or physical-device test. Android Gradle compilation, emulator checks, and tests on Android 8.1 and Android 12+ remain to be run in the Android toolchain.
