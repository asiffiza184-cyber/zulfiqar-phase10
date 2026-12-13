# Phase 2 Asset Manifest

The official artwork is the image supplied by the project owner. The lion, crown, sword and ZFQ lettering remain intact. Only the edge-connected white canvas was made transparent for dark-background use; the original file is preserved unchanged in `assets/brand/`.

| Asset | Use |
|---|---|
| `zfq_original_owner_supplied.webp` | Original source artwork |
| `zfq_emblem_transparent.png` | Single transparent production copy of the complete logo composition; avoids a duplicate image asset |
| `mipmap-*/ic_launcher.png` | Legacy launcher icon |
| `mipmap-anydpi-v26/ic_launcher.xml` | Adaptive launcher icon |
| `drawable-nodpi/zfq_emblem.png` | Complete logo composition used by app surfaces |


## Integration Phase 2 verification

The canonical Android `0.21.0-hybrid` source retains the owner-provided original artwork and the exact transparent emblem used by Android screens. `zfq_logo_transparent.png` from the older branded archive was byte-identical to `zfq_emblem_transparent.png`, so the redundant copy is intentionally not retained.

Brand use is verified in the Home header, Settings, About, Android launcher/adaptive icon, pre-Android 12 launch background, Android 12+ system splash, and both PNG/PDF result renderers. Density-specific launcher PNGs are validated at 48/72/96/144/192 px. See `INTEGRATION_RECONCILIATION.md` and `tools/validation/test_phase2_branding.py`.
