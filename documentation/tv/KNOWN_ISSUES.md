# ZYVOR TV — Known Issues & Limits (1.0.0)

## 1. Not verified on television hardware

There was no Android TV device or TV emulator in the build environment. The following are
implemented but **unverified at runtime**:

- Leanback launcher entry, banner rendering and the TV Play Store review surface.
- D-pad navigation on every screen: initial focus, wrap-around, focus restoration on back,
  focus traps in long rows, and the rail ↔ content focus hand-off.
- Splash video decode (H.264) on low-end TV SoCs and the exact moment the splash hands over to
  Home. The splash falls back to the static `tv_logo_lockup` image if the player is idle.
- Media3 playback on TV: HLS/DASH streams, audio-track and subtitle-track selection, subtitle
  styling (size/opacity), playback speed, resume position, next-episode autoplay and PiP
  (PiP support varies by TV OEM and may simply be ignored).
- Downloads on TV storage, including HLS segment downloads and the WorkManager foreground
  notification.

## 2. Torrent support is absent from the TV build

libtorrent is **not bundled** in the TV APK. Magnet / `.torrent` results are skipped during
lookups (the count is shown) and the download manager returns an explicit error. HTTP and HLS
sources work normally. Bundling the native torrent library would roughly triple the APK size and
needs a hardware test pass first.

## 3. R8 / resource shrinking are disabled

`isMinifyEnabled` and `isShrinkResources` are off for the first TV release. This guarantees the
WebView provider runtime and Media3 reflection keep working without a device test, at the cost of
a larger APK. Enabling R8 requires a full on-device regression pass first.

## 4. Splash fallback is not reactive

The static logo is shown when the player reports `STATE_IDLE`; a mid-playback decode failure
after the first frame is not replaced by the logo automatically — the 15 s watchdog still
advances to Home.

## 5. Provider results depend entirely on user-installed extensions

The TV app ships one built-in bootstrap provider and otherwise shows whatever the user's
sources provide. Dead upstream endpoints, geo-blocking or rate limits surface as provider
errors in the Provider Manager; the app does not silently substitute other sources.

## 6. First-run emptiness

Without an internet connection or an installed provider, Home/Movies/TV Shows/Web Series/Anime
show the catalogue from Cinemeta only; playable streams require a provider. This is expected
behaviour, not a bug.

## 7. Reports and diagnostics are English-only

`resourceConfigurations += listOf("en")` — no other locale is shipped in 1.0.0.

## Pre-publish checklist for hardware

1. Install on a Google TV / Android TV device (`adb install -r release/tv/ZYVOR-TV.apk`).
2. Confirm the app appears in the leanback launcher with the ZYVOR banner.
3. Walk every screen with the D-pad only: home → browse → search → details → seasons →
   episodes → player → library → providers → settings. Check focus never disappears.
4. Play an HLS stream; press Back mid-playback; confirm resume from Continue Watching.
5. Switch audio and subtitle tracks; change speed; trigger PiP.
6. Queue an HTTP download, background the app, confirm the notification and completion.
7. Install side-by-side with ZYVOR mobile; confirm both apps launch and neither data is shared.
8. Build `versionCode 2`, install over 1, confirm in-place update and preserved library.
