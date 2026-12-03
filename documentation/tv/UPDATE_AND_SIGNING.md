# ZYVOR TV — Update & Signing Guide

## 1. Identity

| Property | Value |
|---|---|
| Application ID | `com.akhilpal.zyvor.tv` (permanent — never change it) |
| Current version | `1.0.0` / `versionCode 1` |
| Signature | Shared ZYVOR release key, cert SHA-256 `53a8e94efc6ec76d5e4191236036ec082f4b410ef82bafcc2e8f98266f248f2d` |
| Mobile app | `com.akhilpal.zyvor` — separate package, unchanged |

The TV app uses the **same keystore** as ZYVOR mobile but a **different application ID**, so both
apps install and update independently, side by side. Sharing the key is what allows future TV
releases to update in place; sharing the package would have replaced the mobile app, which is
forbidden.

## 2. Update rules (Android enforces all three)

An update installs over an existing TV app only when:

1. the `applicationId` is still `com.akhilpal.zyvor.tv`;
2. the APK is signed with the **same** key (or a key in the same signing lineage);
3. `versionCode` is **strictly greater** than the installed one.

Bump `versionCode` (and `versionName`) in `android-source/tv/build.gradle.kts`:

```kotlin
defaultConfig {
    applicationId = "com.akhilpal.zyvor.tv"
    versionCode = 2      // increment for every published build
    versionName = "1.0.1"
}
```

Never reuse a `versionCode` that was already published. Never publish a TV build signed with a
different key — existing installs would then require an uninstall, losing the user's library.

## 3. Building a TV release

```bash
cd android-source
export JAVA_HOME=<jdk17> ANDROID_HOME=<sdk> ANDROID_SDK_ROOT=<sdk>
./gradlew :tv:assembleRelease :tv:bundleRelease
```

Signing is read from `android-source/keystore.properties` (`storeFile`, `storePassword`,
`keyAlias`, `keyPassword`) or from `ZYVOR_KEYSTORE_FILE`, `ZYVOR_KEYSTORE_PASSWORD`,
`ZYVOR_KEY_ALIAS`, `ZYVOR_KEY_PASSWORD`. If none is configured the release falls back to the
debug key — **verify before shipping**:

```bash
java -jar $ANDROID_HOME/build-tools/35.0.0/lib/apksigner.jar verify --print-certs \
  android-source/tv/build/outputs/apk/release/tv-release.apk
```

Expected certificate SHA-256: `53a8e94e…f248f2d`.

## 4. Publishing artefacts

```bash
cp android-source/tv/build/outputs/apk/release/tv-release.apk    release/tv/ZYVOR-TV.apk
cp android-source/tv/build/outputs/bundle/release/tv-release.aab release/tv/ZYVOR-TV.aab
cd release/tv && sha256sum ZYVOR-TV.apk ZYVOR-TV.aab > SHA256SUMS.txt
```

- `ZYVOR-TV.apk` — direct install / sideload and in-app update source.
- `ZYVOR-TV.aab` — for Google Play (TV track). Play re-signs with Play App Signing if enabled;
  that is a separate lineage from the local key and must be enrolled deliberately.

The mobile deliverables (`release/ZYVOR.apk`, `release/ZYVOR.aab`) are **never** overwritten by a
TV release.

## 5. Signing-key backup (critical)

Losing the release keystore makes in-place updates impossible forever.

1. Locate the store referenced by `storeFile` in `android-source/keystore.properties`.
2. Copy the keystore file **and** a text file with the alias and both passwords to two offline
   media (e.g. two encrypted USB drives) kept in separate physical locations.
3. Store an encrypted archive copy in a password manager / private cloud vault that is **not**
   this repository.
4. Record the certificate SHA-256 fingerprint (`53a8e94e…f248f2d`) with the backup so a restored
   key can be proven correct before publishing.
5. Never commit the keystore, `keystore.properties` or passwords. `release/signing/` is not for
   public distribution and must not be uploaded to a public GitHub release.

## 6. Optional self-hosted update manifest

`update-tv.json` at the repository root mirrors the mobile `update.json` format for the TV
edition; it is **not** read by the mobile app and can be served from GitHub raw or any static
host:

```json
{
  "versionCode": 1,
  "versionName": "1.0.0",
  "apkUrl": "https://raw.githubusercontent.com/akhilpal312-debug/ZYVOR/release-assets/ZYVOR-TV-1.0.0.apk",
  "notes": "First ZYVOR TV release."
}
```

Update `apkUrl` to the uploaded APK and bump `versionCode` in the same commit as the APK.
