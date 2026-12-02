# ZYVOR

**Cinema Without Limits.**
Developed by **Akhil Pal**

ZYVOR is a premium Android entertainment client built on the MOME Movies codebase. It keeps the
original streaming engine — Media3/ExoPlayer playback, the modular JavaScript provider runtime,
downloads, torrent streaming, Chromecast and the local library — and rebuilds the product around a
new identity, a new interface, a new search engine and a hardened release configuration.

| | |
|---|---|
| Application name | ZYVOR |
| Application ID | `com.akhilpal.zyvor` (permanent) |
| Version | 1.0.5 (versionCode 6) |
| Min / target SDK | 24 / 35 |
| Language | Kotlin 2.2 · Jetpack Compose |
| Player | AndroidX Media3 (ExoPlayer) 1.5.1 |
| Developer | Akhil Pal — [GitHub](https://github.com/akhilpal312-debug) · [Instagram](https://www.instagram.com/iamakhil_yt/) |

---

## Screenshots

| Home | Sources drawer | Search |
|---|---|---|
| ![Home](docs/screenshots/01-home.jpg) | ![Sources](docs/screenshots/02-sources.jpg) | ![Search](docs/screenshots/03-search.jpg) |

| Search results | Title details | Episodes |
|---|---|---|
| ![Search results](docs/screenshots/04-search-results.jpg) | ![Details](docs/screenshots/05-details.jpg) | ![Episodes](docs/screenshots/06-episodes.jpg) |

---

## Repository layout

```
android-source/          Complete Gradle project (open this in Android Studio)
  app/src/main/          Kotlin sources, Compose UI, assets, provider runtime
release/
  ZYVOR.apk              Signed release APK
  ZYVOR.aab              Signed release App Bundle
  upgrade-test/          v1.0.0 APK used as the upgrade baseline
  signing/               Release keystore + backup instructions (NOT for public distribution)
documentation/           Build, update, provider, security, test and known-issue reports
docs/screenshots/        Device screenshots used above
```

## What changed from MOME Movies

**Identity** — application ID `com.akhilpal.zyvor`, namespace and package tree moved to
`com.akhilpal.zyvor`, launcher label ZYVOR, all MOME naming, developer links and website references
removed from user-visible surfaces. The app icon and logo artwork are the supplied ZYVOR assets
(see [documentation/ASSET_INVENTORY.md](documentation/ASSET_INVENTORY.md)).

**Design** — midnight black (`#07080A`), smoky grey, pearl white and platinum silver (`#C3C7CE`)
palette; frosted translucent surfaces; no neon, no cyberpunk gradients. Splash, onboarding, home,
browse, search, details, player, library, downloads, provider manager, notifications, profile and
every settings page were rebuilt against the supplied UI reference sheet.

**Search** — a dedicated engine (`backend/search/ZyvorSearchEngine.kt`): debounced suggestions,
history with clear/remove, curated trending, typo tolerance (bounded edit distance), intent parsing
for queries such as *"Hindi action movies"* or *"movies like Interstellar"*, genre/language/year/type
filters and sort modes, parallel catalog fetches, ranking and duplicate removal.

**Security** — cleartext traffic disabled (loopback only, for the internal torrent stream), network
security config pinned, hard-coded TMDB key removed from source and injected at build time, backup
rules limited to preferences/database, provider JS kept inside a locked-down WebView sandbox.
Details in [documentation/SECURITY_AUDIT.md](documentation/SECURITY_AUDIT.md).

**Release engineering** — a real release keystore, v1/v2/v3 signing, R8 minification and resource
shrinking, `versionCode` management and a documented upgrade path.

## Documentation

| Document | Contents |
|---|---|
| [BUILD.md](documentation/BUILD.md) | Toolchain, environment variables, signing, build commands |
| [INSTALL.md](documentation/INSTALL.md) | Installing the APK/AAB, first-run notes |
| [UPDATE_GUIDE.md](documentation/UPDATE_GUIDE.md) | Release procedure and update rules |
| [PROVIDER_AUDIT.md](documentation/PROVIDER_AUDIT.md) | Provider inventory, runtime behaviour, diagnostics |
| [SECURITY_AUDIT.md](documentation/SECURITY_AUDIT.md) | Findings, fixes and residual risk |
| [TEST_REPORT.md](documentation/TEST_REPORT.md) | What was built, verified and what could not be |
| [KNOWN_ISSUES.md](documentation/KNOWN_ISSUES.md) | Open issues with severity and status |
| [CHANGELOG.md](documentation/CHANGELOG.md) | Version history |
| [signing/secure-key-backup-instructions.md](release/signing/secure-key-backup-instructions.md) | Keystore backup and rotation-free policy |

## Quick start

```bash
cd android-source
./gradlew :app:assembleDebug          # debug build, installable alongside release
./gradlew :app:assembleRelease        # signed release APK
./gradlew :app:bundleRelease          # signed release AAB
```

`keystore.properties` (keystore path, passwords, TMDB key) is required for a signed release build and
is never committed. See [BUILD.md](documentation/BUILD.md).

## Legal

ZYVOR is a player and catalogue browser: it does not host, upload or distribute media. Content is
resolved from third-party provider modules configured on the device, and the user is responsible for
ensuring they have the right to access that content in their jurisdiction. Third-party provider names,
credits and licences are preserved as supplied.
