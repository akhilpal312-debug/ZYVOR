# ZYVOR TV — Build & Test Report

Date: 2026-12-03 · Edition: **ZYVOR TV 1.0.0 (versionCode 1)** · Package `com.akhilpal.zyvor.tv`

> **Scope of testing.** There is **no Android TV device and no TV emulator** available in this
> build environment. Nothing below was tested on real television hardware. Every claim in this
> document is a build-system, packaging or static check that was actually executed; runtime
> behaviour on a TV is **unverified** and is listed in `KNOWN_ISSUES.md`.

## 1. Builds executed

| # | Command | Result |
|---|---|---|
| 1 | `./gradlew :tv:assembleDebug` (first pass) | Failed — 173 compile errors in the new TV sources |
| 2 | `./gradlew :tv:assembleDebug` (after fixes) | **BUILD SUCCESSFUL** in 1m 09s, 0 errors |
| 3 | `./gradlew :tv:assembleRelease :tv:bundleRelease` | **BUILD SUCCESSFUL** in 2m 09s, 0 errors, 54 tasks |

Toolchain: JDK 17.0.21, Android SDK 35 / build-tools 35.0.0, Gradle 8.13, Kotlin + Compose
(no Gradle daemon, `-Xmx3072m`).

## 2. Artefacts

| File | Size | SHA-256 |
|---|---|---|
| `release/tv/ZYVOR-TV.apk` | 14,515,760 B | `3cb08d58dcd281905e48409ccd17b5b9d999884e9223944621cc1f3606127f26` |
| `release/tv/ZYVOR-TV.aab` | 14,416,709 B | `30d849725ff449b840f0f1f130036479cf3af639e6fcf65a8e3bc5b69bfadddd` |

Both files are also listed in `release/tv/SHA256SUMS.txt`.

## 3. Packaging checks (executed)

`apksigner verify --print-certs` on `ZYVOR-TV.apk`:

- Signer DN: `CN=ZYVOR, OU=Akhil Pal, O=ZYVOR, L=India, C=IN`
- Certificate SHA-256: `53a8e94efc6ec76d5e4191236036ec082f4b410ef82bafcc2e8f98266f248f2d`
- **Identical to `release/ZYVOR.apk`** (mobile release) ⇒ consistent signing identity for
  future TV releases. The mobile debug APK has a different (debug) certificate, as expected.

`jarsigner -verify` on `ZYVOR-TV.aab`: signed, certificate expires 2054-04-18.

`aapt2 dump badging` on `ZYVOR-TV.apk`:

```
package: name='com.akhilpal.zyvor.tv' versionCode='1' versionName='1.0.0'
       compileSdkVersion='35'  targetSdkVersion='35'
application-label:'ZYVOR TV'
application: banner='res/EN.png' icon present
launchable-activity:        com.akhilpal.zyvor.tv.TvActivity
leanback-launchable-activity: com.akhilpal.zyvor.tv.TvActivity
uses-feature: android.hardware.screen.landscape (required)
uses-feature-not-required: android.software.leanback, touchscreen, faketouch, microphone
supports-screens: small normal large xlarge
```

AAB contents confirm `base/res/drawable-nodpi-v4/tv_banner.png` (25,283 B),
`base/res/raw/tv_intro.mp4` (3,986,502 B) and `BundleConfig.pb`.

## 4. Mobile-app protection check (executed)

```
git diff HEAD --stat -- android-source/app     →  (empty)
git diff HEAD -- android-source/settings.gradle.kts
      only: +include(":tv")
```

- No file under the mobile module was created, modified or deleted.
- Mobile `applicationId`, version, signing config, splash, resources and APK/AAB are unchanged.
- `release/ZYVOR.apk` and `release/ZYVOR.aab` were not rebuilt or overwritten in this work.

## 5. What was NOT tested (no device available)

- Installation/launch on a real Android TV or Google TV device, and leanback launcher presence.
- D-pad focus order, focus traps, focus restoration and the spring focus animation.
- Splash video decoding on a TV SoC, and the static-logo fallback path.
- Playback of provider streams (Media3), subtitle/audio track switching, resume, next episode, PiP.
- Side-by-side install with the mobile app, and an in-place TV update (`versionCode` 1 → 2).
- Performance on low-memory TV hardware (image cache, lazy rows, scroll smoothness).

These must be verified on hardware before publishing; the checklist is in `KNOWN_ISSUES.md`.
