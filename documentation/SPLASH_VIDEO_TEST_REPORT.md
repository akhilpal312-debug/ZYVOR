# ZYVOR 1.0.6 — startup animation test report

Date: 2026-12-02 · Build: versionCode 7 / versionName 1.0.6 · Application ID `com.akhilpal.zyvor`

## 1. Environment — what was and was not executed

| Item | Value |
|---|---|
| Build host | Linux x86_64 container, no GPU, no KVM |
| JDK / SDK | Temurin 17.0.21.1+2 · platform 35, build-tools 35.0.0 |
| Device / emulator | **none available** |

**Stated plainly:** the animation was **not** watched on a phone or emulator. Anything that needs a
running Android instance — actual playback smoothness, first-frame timing, rotation/letterboxing on
real screens, background/foreground behaviour, low-memory behaviour, ANR measurement and the
1.0.5 → 1.0.6 install-over-update — was **not executed** here. The checks below are build- and
package-level facts plus a code review of the new splash path.

## 2. Source asset — verified

| # | Check | Result |
|---|---|---|
| A1 | Folder `Animation` in Google Drive listed; it contains exactly one file, `output_nowm.mp4` | **PASS** |
| A2 | File is a real MP4, `video/mp4`, 2,119,180 B, 768 × 1376, 10.124 s | **PASS** — read from Drive metadata |
| A3 | Downloaded bytes are the original, unmodified file | **PASS** — MD5 `2ee0568266970ea183b42bf9e1d363df` matches Drive's `md5Checksum` |
| A4 | Container track table | one `avc1` video track, one `soun` audio track, two `trak` boxes |
| A5 | Asset shipped as-is (no re-encode, no crop, no scale) | **PASS** — `res/raw/splash_intro.mp4` is a byte copy of A3 |

Because the file carries an audio track, playback is forced to `volume = 0f`; no startup sound is
produced and the device's audio settings are untouched.

## 3. Build and package — executed

| # | Check | Command | Result |
|---|---|---|---|
| B1 | Debug APK | `./gradlew :app:assembleDebug` | **PASS** — `app-debug.apk`, 60,759,024 B |
| B2 | Release APK (R8 + resource shrink + lintVital) | `./gradlew :app:assembleRelease` | **PASS** — 46,528,614 B |
| B3 | Release bundle | `./gradlew :app:bundleRelease` | **PASS** — 28,683,155 B, `jarsigner -verify` → `jar verified` |
| B4 | Kotlin/Compose compile | part of B1 | **PASS** — 0 errors, 0 warnings from the new splash file |
| B5 | Identity | `aapt2 dump badging` | **PASS** — `com.akhilpal.zyvor`, versionCode 7, versionName 1.0.6, min 24, target 35 |
| B6 | Signing identity preserved | `apksigner verify --print-certs` | **PASS** — `CN=ZYVOR, OU=Akhil Pal, O=ZYVOR, L=India, C=IN`, SHA-256 `53a8e94e…248f2d` (unchanged since 1.0.0) |
| B7 | Video packaged | `unzip -l` + `aapt2 dump resources` | **PASS** — `raw/splash_intro` → `res/DS.mp4`, 2,119,180 B |
| B8 | Packaged video is the original file | extract + `md5sum` | **PASS** — MD5 `2ee0568…63df`, identical to A3 |
| B9 | Video is stored, not recompressed | APK entry size equals source size | **PASS** |

## 4. Startup flow — code review

`ZyvorApp` shows exactly one startup surface (`showSplash`) before Home; the old splash composable was
replaced, not layered. The new `ZyvorSplashScreen`:

- plays `R.raw.splash_intro` from position 0 with `PlayerView`, `useController = false`,
  `RESIZE_MODE_FIT` and a black shutter/background, so the frame is never cropped or stretched and
  the letterbox is pure black;
- finishes on `STATE_ENDED` only, or on a 15 s safety timeout, or after a decode failure
  (`onPlayerError` → static Z mark for 1.2 s → continue). The completion callback is idempotent, so
  Home is entered once;
- mutes audio (`volume = 0f`) and never loops (`REPEAT_MODE_OFF`);
- releases the player in `onDispose` and pauses on `ON_STOP` / resumes on `ON_START`;
- does its preparation inside `LaunchedEffect` (off the composition/layout path), so the first frame
  is not blocked by I/O on the main thread;
- no longer contains the old reveal animation (Animatable mark scale, infinite sheen sweep, staged
  wordmark/tagline fades) — that code and its timing constants are gone.

Known hardware-only questions left open by this environment: actual decode latency on very slow
devices, and whether the 15 s timeout is reached on any of them.

## 5. Not verified here (needs a phone)

Fresh launch, subsequent launch, replay on reopen, background/restore mid-animation, transition to
Home, absence of a black flash or duplicate splash, and in-place update from 1.0.5 to 1.0.6.
