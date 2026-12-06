# Acreetion Camera

Acreetion Camera is a fork of [Open Camera](https://opencamera.org.uk/) by
Mark Harman, reworked to replicate the Pixel Camera user experience:
a swipeable mode carousel above a large ring shutter button, zoom chips,
a minimal top bar, the last-shot thumbnail next to the shutter, a quick
settings sheet behind the chevron (or a swipe down on the preview), and a
Pixel-style settings screen built natively in place of Open Camera's
settings tree (which is removed).

This is a layout and presentation fork. It is not Google Camera, it is not
affiliated with Google, and it contains no Google code or assets. From
version 1.1 the mode labels are Pixel Camera's own (including "Night
Sight"), by the project owner's direction; what each mode actually does is
unchanged and is exactly what the mode mapping below says -- the night
mode is the device's vendor night extension or Open Camera's multi-frame
noise reduction, not Google's computational photography, and no mode is
shown unless the device has the real capability behind it.

## Provenance

Forked from the Open Camera 1.56.2 release source:

- Upstream: Open Camera 1.56.2 (versionCode 96), (C) 2013-2026 Mark Harman
- Upstream repository: https://git.code.sf.net/p/opencamera/code
- Upstream commit: `0dd4cbe78872df2c6e4eb6cee3fb0d5637b0f52e`
  (as recorded in F-Droid's build metadata for net.sourceforge.opencamera)
- Source obtained from F-Droid's source archive:
  https://f-droid.org/repo/net.sourceforge.opencamera_96_src.tar.gz
- Tarball SHA-256: `0c1bd4634e1785c34119b7bc4bf44ed0b2796348a74caca3264e7eb68559247e`
- The `main` branch of this repository is that release source, imported
  unchanged. All fork changes are on `feature/1.01-gcam-ui` (see git log).

## Licence

GPL v3 or later, same as upstream. See `gpl-3.0.txt`. Upstream copyright
notices are retained throughout, including in the app's Settings ->
About -> Licences screen.

## Mode carousel mapping

Every carousel entry maps to a real Open Camera capability, applied via
the same preference + camera re-setup path as the built-in photo mode
selector. Entries whose device support check fails are not shown.

| Carousel label | Underlying capability |
| --- | --- |
| Night Sight | The device's own Camera2 vendor night extension (`PhotoMode.X_Night`) when the device exposes it; otherwise Open Camera's multi-frame noise reduction (`PhotoMode.NoiseReduction`). The label is Pixel Camera's (owner's direction, 1.1); the capability is the device's own, as stated here. |
| Portrait | The device's own Camera2 vendor bokeh extension (`PhotoMode.X_Bokeh`). Only listed on devices that expose that extension; there is no software-simulated portrait mode. |
| Photo | Standard photo mode (`PhotoMode.Standard`). |
| Video | The photo/video switch (same action as the stock switch-video button, which the carousel replaces). |
| Panorama | Open Camera's guided panorama mode (`PhotoMode.Panorama`). |
| HDR | Open Camera's HDR (multi-exposure) mode (`PhotoMode.HDR`). |

All other Open Camera photo modes (DRO, exposure/focus bracketing, fast
burst, the remaining vendor extensions) remain available in the new
settings screen's Advanced section, gated by the same support checks the
old popup view used.

## What changed vs upstream

- Package identity: `org.acreetionos.camera`, app name "Acreetion Camera",
  fork version 1.0 (versionCode 1).
- GCam-style main UI (in `MainUI` / `activity_main.xml`):
  - mode carousel above the shutter (see mapping above);
  - shutter buttons restyled as a white ring with a filled centre disc
    (red centre for video, red stop-square while recording);
  - gallery thumbnail moved next to the shutter, camera switch on the
    other side; the stock switch-video button is removed (the carousel's
    Video entry replaces it);
  - top bar reduced to the settings gear and the chevron popup, which
    remains the quick-settings panel; the full Settings screens are
    unchanged, so every upstream feature stays reachable.
- Version 1.1 (versionCode 2): the full Pixel Camera experience rewrite.
  - Settings removed and replaced: Open Camera's preference-tree settings
    (`MyPreferenceFragment`, the `PreferenceSub*` screens and their XML)
    are deleted; a native Pixel-style settings screen
    (`PixelSettingsFragment`) takes their place -- grouped sections, rows
    with current-value subtitles, switches and option dialogs, every row
    wired to the same preference the old settings used.
  - Quick settings sheet: the chevron (or a swipe down on the preview)
    opens a tile grid over the dimmed preview (Flash, Timer, Night Sight,
    Grid, Location, Face detection, Stabilization, Resolution -- each only
    when the device supports it), with a "More settings" footer opening
    the settings screen.
  - Swiping left/right on the preview switches mode, as in Pixel Camera.
  - Zoom chips (0.6x / 1x / 2x / 5x) above the carousel, shown only for
    zoom ratios the device actually exposes.
  - Tap-to-focus shows the focus reticle with a Pixel-style vertical
    exposure slider beside it.
  - Mode labels are Pixel Camera's own, including "Night Sight" (see the
    naming note at the top of this README).
- Acreetion purple (#7C3AED) accent and a new launcher icon.
- Online help link points at this repository instead of the upstream
  site; the in-app privacy policy and licence screens carry the fork
  attribution and this project's contact (the issue tracker).
- No permissions were added. Like upstream, the app declares no INTERNET
  permission, contains no analytics and no WebView.

## Building

Standard Gradle build (Gradle 8.13, AGP 8.13.2, JDK 17+):

```
gradle :app:assembleRelease
```

The internal Java package remains `net.sourceforge.opencamera`; only the
applicationId changed.
