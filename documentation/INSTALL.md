# ZYVOR — Installation Guide

## 1. Requirements

* Android 7.0 (API 24) or newer, arm64/armv7/x86_64.
* ~120 MB free storage for install, more for downloads.
* Network access for browsing; providers are resolved on the device.

## 2. Installing the APK (sideload)

1. Copy `release/ZYVOR.apk` to the device (USB, Drive, any file transfer).
2. Allow installs from the file manager app when Android prompts (“Install unknown apps”).
3. Open the APK → **Install**. The launcher shows **ZYVOR** with the supplied icon.
4. First launch: splash → 3-page onboarding → optional notification permission → Home.

Verify the file before installing:

```bash
apksigner verify --print-certs release/ZYVOR.apk   # must print com.akhilpal.zyvor signer
sha256sum release/ZYVOR.apk                        # compare with release/SHA256SUMS.txt
```

### MOME Movies is a separate app

The original APK is `com.tpxstudio.mome`; ZYVOR is `com.akhilpal.zyvor`. Android treats them as
unrelated apps: installing ZYVOR does **not** replace, update or delete MOME, and the two can coexist.
ZYVOR does not read MOME's data, so watchlists and downloads start empty. Uninstall MOME manually if
you no longer need it.

## 3. Installing the AAB

A `.aab` cannot be installed directly on a device. Use one of:

* **Google Play** — upload `release/ZYVOR.aab` in Play Console (the release key must be the same key
  stored in `release/signing/`).
* **bundletool** for local testing:

```bash
bundletool build-apks --bundle=release/ZYVOR.aab --output=zyvor.apks \
  --ks=release/signing/zyvor-release.jks --ks-key-alias=zyvor
bundletool install-apks --apks=zyvor.apks
```

## 4. First-run checklist

| Step | Where | Expected |
|---|---|---|
| Onboarding | 3 pages, *Get started* | Returns only once; re-openable from Settings |
| Notifications | Onboarding page 3 / Settings | System permission prompt on Android 13+ |
| Providers | More → Providers | List of installed providers, enable/disable toggles |
| Provider health | More → Providers → Diagnostics | Per-provider check with last result and error |
| Search | Home → search icon | Suggestions, history, trending, filters |
| Playback | Any title → Play | Media3 player with PiP, subtitles, speed, Next Episode |

## 5. Uninstalling

Settings → Apps → ZYVOR → Uninstall. This removes the app, its database, watchlist, history and
downloaded files (downloads live in app-specific storage).
