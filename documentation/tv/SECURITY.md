# ZYVOR TV — Security Notes

## Isolation from the mobile app

- Separate `applicationId` (`com.akhilpal.zyvor.tv` vs `com.akhilpal.zyvor`) ⇒ separate data
  directory, separate preferences, separate install record. The TV app cannot read, write or
  uninstall the mobile app, and installing one never replaces the other.
- The TV module compiles its own copies of the provider engine; no mobile source file is
  referenced by the TV module and no mobile file was edited for this release.
- Signing identity is shared (same developer key) so both editions can be updated by the same
  owner, but the package name is the security boundary, not the key.

## Network

- `android:usesCleartextTraffic="false"` with `res/xml/network_security_config.xml`; cleartext is
  permitted only for loopback (`127.0.0.1` / `localhost`), which is needed if a provider resolves
  a stream through a local proxy.
- Provider script network access is brokered by `ProviderHttp.kt` (explicit timeouts, redirect
  limits, no arbitrary file access).
- No hard-coded API keys are committed: the TMDB key is injected at build time from
  `keystore.properties` / environment and is absent from the TV sources.

## Provider sandbox

- Provider JavaScript runs inside a dedicated `WebView` (`assets/provider-sandbox.html`) with
  JavaScript enabled and file access disabled; the bridge exposes only the documented network
  calls, never Android APIs.
- Third-party provider extensions are user-installed, and their author/version/licence metadata
  is preserved and shown in the Provider Manager.

## Manifest surface

- Single exported activity (`TvActivity`), `singleTask`, landscape, leanback + launcher entry
  points. No exported services, receivers or providers.
- The WorkManager foreground service is merged for downloads
  (`foregroundServiceType="dataSync"`) and is not exported.

## Data at rest

- Watchlist, history, progress, notifications, settings and download records are stored in the
  TV package's own `SharedPreferences`; downloaded media lives in the TV app's external files
  directory.
- `allowBackup` is enabled, matching mobile behaviour, so the user's library survives a device
  migration. Provider credentials are never stored by the app.

## Release build

- Release is **signed** with v1 + v2 + v3 schemes and verified with `apksigner`
  (certificate SHA-256 `53a8e94e…f248f2d`, the same key as `release/ZYVOR.apk`).
- `isMinifyEnabled` / `isShrinkResources` are **off** for this first TV release. R8 is not
  enabled without an on-device pass, because a wrong keep rule on the WebView runtime or Media3
  would only appear as a crash on a television. This is a deliberate, documented trade-off, not
  an oversight; see `KNOWN_ISSUES.md`.
- No secrets, keystores or signing passwords are present in `android-source/tv` or in the
  APK/AAB. The keystore and its backup instructions stay in `release/signing` (not public).
