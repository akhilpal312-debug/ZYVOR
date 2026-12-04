# ZYVOR — Update Guide

## 1. The three rules of an update

Every ZYVOR release that must install **over** an existing installation has to satisfy all three:

| Rule | Value |
|---|---|
| Same application ID | `com.akhilpal.zyvor` |
| Same signing certificate | `CN=ZYVOR, OU=Akhil Pal, O=ZYVOR`, SHA-256 `53a8e94e…248f2d` |
| Higher `versionCode` | strictly greater than the installed build |

Break any one of them and Android refuses the install with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`
(different key) or `INSTALL_FAILED_VERSION_DOWNGRADE` (lower code). Changing the application ID or
the key would force every user to uninstall and lose their watchlist, history and downloads — so
neither is ever changed for this app.

`versionName` (user-facing, e.g. `1.0.1`) is free-form and can be anything; only `versionCode` decides
whether an update is accepted.

## 2. Release checklist

1. **Bump the version** in `android-source/app/build.gradle.kts`:

   ```kotlin
   versionCode = 4          // must be > every published versionCode
   versionName = "1.0.3"
   ```

2. **Confirm the signing config is loaded** — `android-source/keystore.properties` exists (or the
   `ZYVOR_KEYSTORE_*` env vars are set). A build that silently fell back to the debug key is unusable
   for updates; check the warning-free output of `:app:validateSigningRelease`.
3. **Build both artefacts**:

   ```bash
   ./gradlew :app:assembleRelease :app:bundleRelease
   ```

4. **Verify before publishing**:

   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   aapt2 dump badging app/build/outputs/apk/release/app-release.apk | head -1
   ```

   The certificate digest must equal `53a8e94efc6ec76d5e4191236036ec082f4b410ef82bafcc2e8f98266f248f2d`
   and the versionCode must be the new one.
5. Copy `app-release.apk` → `release/ZYVOR.apk`, `app-release.aab` → `release/ZYVOR.aab`, update
   `release/SHA256SUMS.txt`, add an entry to `documentation/CHANGELOG.md`.
6. Tag the commit (`v1.0.3`) and attach the APK to the GitHub release.
7. Update `update.json` in the repository root with the new `versionCode`, `versionName`, download
   `apkUrl` and notes, and commit it to `main` (see §3).

## 3. Publishing an update the app can see

On launch ZYVOR asks the repository for the newest build:

1. `https://raw.githubusercontent.com/akhilpal312-debug/ZYVOR/main/update.json` — preferred. It is a
   four-field file:

   ```json
   {
     "versionCode": 7,
     "versionName": "1.0.6",
     "apkUrl": "https://raw.githubusercontent.com/akhilpal312-debug/ZYVOR/release-assets/ZYVOR-1.0.6.apk",
     "notes": "What changed in this build"
   }
   ```

   The app prompts only when `versionCode` (or, if absent, `versionName`) is newer than the installed
   build, so the file can be published ahead of time without nagging current users.
2. If `update.json` is missing (`404`), the latest published GitHub release is used: its tag is the
   version, and its first `.apk` asset is the download.

The dialog opens `apkUrl` in the browser; it never installs anything by itself. If no newer version is
found, nothing is shown at launch, and **More → Check for updates** reports that the app is current.

Both sources need to be reachable from the phone. No token, account or backend is involved, and the app
sends nothing about the device.

Each APK is hosted on the `release-assets` branch (`ZYVOR-1.0.3.apk`, `ZYVOR-1.0.4.apk`, …) and the
matching release body links to it. A release asset can be used instead — just point `apkUrl` at it.

> Until `update.json` (or a release) is published on `main`, the checker has nothing to compare
> against and will correctly report that the app is up to date.

## 4. Upgrading an installed ZYVOR

With the APK: open the new `ZYVOR.apk` on the device and tap **Update** (Android shows “Update”, not
“Install”, when the signature and package match). User data is kept.

With Play: upload the new AAB to the same app entry; Play compares versionCode automatically.

What survives an update: preferences (DataStore/SharedPreferences), watchlist, watch history, download
records, provider settings, search history. Downloaded media files stay in app-specific storage and
are not touched by the installer.

## 5. Version history and the shipped upgrade pair

| Build | versionCode | File | Role |
|---|---|---|---|
| 1.0.0 | 1 | `release/upgrade-test/ZYVOR-1.0.0.apk` | First ZYVOR build (upgrade baseline) |
| 1.0.1 | 2 | superseded | Previous release |
| 1.0.2 | 3 | superseded | Search fix, Search tab, name, ratings, new marks |
| 1.0.3 | 4 | superseded | In-app update check on launch |
| 1.0.4 | 5 | superseded | Video Enhance, themed icon, screenshots |
| 1.0.5 | 6 | superseded | chrome Z on the home screen and launch screen |
| 1.0.6 | 7 | superseded | Cinematic startup video replaces the old splash animation |
| 1.0.7 | 8 | superseded | Liquid-glass home screen redesign with physics deck |
| 1.0.8 | 9 | `release/ZYVOR.apk`, `release/ZYVOR.aab` | Current release — home screen shows every provider catalogue shelf again |

The two files are produced by the same key and package. The upgrade path was validated structurally
(identical certificate, same application ID, versionCode 1 → 3, no manifest or signature conflicts);
it could **not** be executed on a physical device or emulator in this build environment — see
`KNOWN_ISSUES.md` (KI-01).

## 6. If you ever *must* replace the key

You cannot. Android has no key rotation for sideloaded apps. A new key means a new application ID,
which means a new app: users must uninstall and reinstall, and data is lost unless it is exported
first. Keep at least two offline backups of `zyvor-release.jks` and its passwords
(see `release/signing/secure-key-backup-instructions.md`).
