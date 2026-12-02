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
   versionCode = 3          // must be > every published versionCode
   versionName = "1.0.2"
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
6. Tag the commit (`v1.0.2`) and attach the APK to the GitHub release.

## 3. Upgrading an installed ZYVOR

With the APK: open the new `ZYVOR.apk` on the device and tap **Update** (Android shows “Update”, not
“Install”, when the signature and package match). User data is kept.

With Play: upload the new AAB to the same app entry; Play compares versionCode automatically.

What survives an update: preferences (DataStore/SharedPreferences), watchlist, watch history, download
records, provider settings, search history. Downloaded media files stay in app-specific storage and
are not touched by the installer.

## 4. Version history and the shipped upgrade pair

| Build | versionCode | File | Role |
|---|---|---|---|
| 1.0.0 | 1 | `release/upgrade-test/ZYVOR-1.0.0.apk` | First ZYVOR build (upgrade baseline) |
| 1.0.1 | 2 | superseded | Previous release |
| 1.0.2 | 3 | `release/ZYVOR.apk`, `release/ZYVOR.aab` | Current release — install over 1.0.0 or 1.0.1 |

The two files are produced by the same key and package. The upgrade path was validated structurally
(identical certificate, same application ID, versionCode 1 → 3, no manifest or signature conflicts);
it could **not** be executed on a physical device or emulator in this build environment — see
`KNOWN_ISSUES.md` (KI-01).

## 5. If you ever *must* replace the key

You cannot. Android has no key rotation for sideloaded apps. A new key means a new application ID,
which means a new app: users must uninstall and reinstall, and data is lost unless it is exported
first. Keep at least two offline backups of `zyvor-release.jks` and its passwords
(see `release/signing/secure-key-backup-instructions.md`).
