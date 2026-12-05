# Acreetion Camera

Acreetion Camera is a fork of [Open Camera](https://opencamera.org.uk/) by
Mark Harman, reworked with a Pixel-style ("GCam-style") user interface: a
swipeable mode carousel above a large ring shutter button, a minimal top
bar, the last-shot thumbnail next to the shutter, and quick settings behind
the chevron popup -- while keeping Open Camera's full feature set and
settings reachable.

This is a layout and presentation fork. It is not Google Camera, it is not
affiliated with Google, and it does not contain or claim any Pixel
computational photography features (no "Night Sight", no HDR+). See the
mode mapping below for exactly what each carousel mode does.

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
| Night | The device's own Camera2 vendor night extension (`PhotoMode.X_Night`) when the device exposes it; otherwise Open Camera's multi-frame noise reduction (`PhotoMode.NoiseReduction`). Not a Pixel night mode and not labelled as one. |
| Portrait | The device's own Camera2 vendor bokeh extension (`PhotoMode.X_Bokeh`). Only listed on devices that expose that extension; there is no software-simulated portrait mode. |
| Photo | Standard photo mode (`PhotoMode.Standard`). |
| Video | The photo/video switch (same action as the stock switch-video button, which the carousel replaces). |
| Panorama | Open Camera's guided panorama mode (`PhotoMode.Panorama`). |
| HDR | Open Camera's HDR (multi-exposure) mode (`PhotoMode.HDR`). |

All other Open Camera photo modes (DRO, exposure/focus bracketing, fast
burst, the remaining vendor extensions) remain available in the chevron
popup and in Settings, exactly as upstream.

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
