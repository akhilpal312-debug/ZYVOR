# ZYVOR — Test Report

Date: 2026-12-02 · Build: versionCode 4 / versionName 1.0.3

## 1. Environment — what this report can and cannot cover

| Item | Value |
|---|---|
| Build host | Linux (x86_64), 8 GB RAM, no GPU, no KVM |
| JDK | Temurin 17.0.21.1+2 |
| Android SDK | platform 35, build-tools 35.0.0, platform-tools |
| Device / emulator | **none available** — no hardware, and no KVM for an emulator |

**Consequence, stated plainly:** installation, first launch, navigation, provider execution, stream
resolution, playback, downloads, search responsiveness, upgrade-in-place and everything else that
needs a running Android instance were **not executed**. Nothing in this report claims they were. The
sections below separate what was actually verified from what was only inspected in code.

## 2. Build verification — executed

| # | Check | Command | Result |
|---|---|---|---|
| B1 | Debug compile (Kotlin/Compose type check) | `./gradlew :app:compileDebugKotlin` | **PASS** — 0 errors |
| B2 | Release APK build (R8 minify + resource shrink) | `./gradlew :app:assembleRelease` | **PASS** — 43,955,314 B |
| B3 | Release AAB build | `./gradlew :app:bundleRelease` | **PASS** — 26,061,271 B |
| B4 | `lintVitalRelease` (fatal-only lint gate) | part of B2 | **PASS** after fixing 4 real errors in the backup rules (see below) |
| B5 | APK signature verification | `apksigner verify --print-certs --verbose` | **PASS** — v2 `true`, v3 `true`, signer `CN=ZYVOR, OU=Akhil Pal, O=ZYVOR, L=India, C=IN` |
| B6 | APK identity | `aapt2 dump badging` | **PASS** — `package: com.akhilpal.zyvor`, `versionCode=4`, `versionName=1.0.3`, `application-label: ZYVOR`, launchable `com.akhilpal.zyvor.MainActivity` |
| B7 | AAB signature | `jarsigner -verify` | **PASS** — signed, certificate expires 2054-04-18 |
| B8 | Certificate continuity v1.0.0 → v1.0.3 | `apksigner verify --print-certs` on both | **PASS** — identical SHA-256 `53a8e94e…248f2d` |
| B9 | R8 mapping produced | `app/build/outputs/mapping/release/mapping.txt` | **PASS** — 70,757,969 B |
| B10 | Manifest security posture | `aapt2`/manifest inspection | **PASS** — `usesCleartextTraffic=false`, `QUERY_ALL_PACKAGES` removed, network config present |
| B11 | 1.0.2 branding assets packaged | `aapt2 dump resources` | **PASS** — `drawable/developer_portrait` present (shrunk to `res/dk.jpg`); in-app mark replaced by the supplied chrome logo; launcher mipmaps regenerated |

### Defects found and fixed during the build

| Defect | Cause | Fix |
|---|---|---|
| `lintVitalRelease` failed: 4 × `FullBackupContent` “downloads/providers is not in an included path” | `<exclude>` entries referenced paths outside the `<include>` set, which lint treats as a fatal backup-configuration error | Rewrote `backup_rules.xml` and `data_extraction_rules.xml` to include the file domain before excluding `downloads` and `providers` |
| Hard-coded TMDB key | pre-existing in `TmdbStory.kt` | Moved to `BuildConfig` injection (SEC-01) |
| Wrong User-Agent repository string | sed rename left `github.com/d0x-dev/ZYVOR` | Now `ZYVOR/1.0 (Android; com.akhilpal.zyvor)` |

## 2b. Update distribution — executed against the live repository

`update.json` is published on `main` and the APK on the `release-assets` branch; the `v1.0.3` release is
public. The exact data path the app uses was exercised from this host:

| # | Check | Result |
|---|---|---|
| U1 | `GET .../main/update.json` | **PASS** — HTTP 200, `versionCode` 4, `versionName` 1.0.3 |
| U2 | Version comparison | **PASS** — installed 1.0.0 (1), 1.0.1 (2), 1.0.2 (3) are all older → prompt; installed 1.0.3 (4) is not |
| U3 | `apkUrl` download | **PASS** — HTTP 200, 43,955,314 bytes, `application/octet-stream` |
| U4 | Downloaded bytes match the release | **PASS** — SHA-256 `679bb54b…188df0` |
| U5 | Release metadata | **PASS** — latest release `v1.0.3`, published, body links the APK |

**Not executed:** the dialog itself on a phone — there is still no Android device or emulator in this
environment. The manifest, comparison and download are verified; rendering the prompt is not.

## 3. Upgrade compatibility — structural verification only

Executed:

* both APKs report `package: com.akhilpal.zyvor`;
* both are signed by the same certificate (`53a8e94e…248f2d`);
* `versionCode` increases 1 → 4 (the 1.0.1 and 1.0.2 builds are superseded);
* neither build changes `minSdk` (24) or the manifest component set in a way that would reject an
  update; no new signature-relevant permission was added.

Not executed: an actual `adb install` over a running installation of 1.0.0, the data-preservation
check (watchlist/history/downloads), and the post-update launch. This requires a device and is tracked
as **KI-01**. The structural conditions above are exactly the ones Android's package manager checks,
but that is reasoning, not a test result.

## 4. Static review — inspected, not executed

| Area | What was checked |
|---|---|
| Navigation | Every destination in `ZyvorApp.kt` has a route, a back handler and an on-screen entry point (nav bar, More hub, profile menu, home actions) |
| Search | `SearchQueryParser` handles genre/language/year/type tokens and “similar to X”; `SearchRanker` scores, fuzzy-matches and de-duplicates; history and trending are persisted |
| Providers | Manifest parses (47 entries); modules present; sandbox hardening present (CSP, blocked network, 403 fallback) |
| Player | Media3 player screen wires subtitles, audio tracks, speed, PiP, next-episode, resume |
| Downloads | Queue/progress/pause/resume/cancel paths present; foreground service declares `dataSync` |
| Branding | `grep -ri mome` over Kotlin/XML/KTS/JSON sources returns no hit outside the archived original README (now rewritten) |

## 5. Test plan to run on a real device (not yet done)

1. Install `release/upgrade-test/ZYVOR-1.0.0.apk`; create a watchlist entry, start a download, set a
   playback preference, run a search.
2. Install `release/ZYVOR.apk` **over it** without uninstalling.
3. Verify: app updates, launches, watchlist/history/download records/preferences survive.
4. Providers → Diagnostics → *Check all*; record enabled/disabled/failing providers.
5. Search: type-ahead, typo query, “Hindi action movies”, filter and sort combinations.
6. Playback: HLS and DASH stream, subtitle track switch, speed change, PiP, next episode, rotation.
7. Downloads: queue two items, pause one, resume, cancel, airplane-mode retry.
8. Stability: airplane mode, 2G throttling, forced provider failure, process death and restore.

## 6. Verdict

The build, signing and packaging pipeline is verified end to end. The application's runtime behaviour
is **unverified** in this environment. Treat release 1.0.1 as “built and signed, pending on-device
acceptance testing”.

---

## 1.0.9 — UI redesign and provider setup (versionCode 10)

### Executed on the build host

| # | Check | Result |
|---|---|---|
| R1 | `./gradlew :app:compileDebugKotlin` | **PASS** — 0 errors |
| R2 | `./gradlew :app:assembleRelease :app:bundleRelease` | **PASS** (see release table below) |
| R3 | APK identity — `aapt2 dump badging` | **PASS** — `com.akhilpal.zyvor`, versionCode 10, versionName 1.0.9, minSdk 24 |
| R4 | APK signature — `apksigner verify --print-certs` | **PASS** — same certificate `53a8e94e…248f2d`, v2 + v3 true |
| R5 | AAB archive integrity — `unzip -t` | **PASS** |
| R6 | New UI strings packaged — `dexdump`/string scan | **PASS** — `WELCOME TO ZYVOR`, `INSTALL ALL PROVIDERS`, `Trending Searches`, `Explore Categories`, `Available on` present |
| R7 | Home screen composer untouched | **PASS** — no diff in `LiquidHome.kt`, `ContinueWatching.kt`, `ZyvorChrome.kt` navigation |

### Not executed (no device / no KVM on this host)

Installation, first-launch setup flow, the INSTALL ALL button against a live provider source,
navigation between redesigned screens, spring/search input behaviour, details playback and download
flows were **not run**. They are compiled and code-reviewed only. Nothing in this release claims
otherwise.
