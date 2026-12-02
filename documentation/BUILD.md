# ZYVOR — Build Guide

## 1. Prerequisites

| Tool | Version used for the shipped build |
|---|---|
| JDK | Temurin 17 (`17.0.21.1+2`) |
| Android SDK platform | `android-35` |
| Android build-tools | `35.0.0` |
| Android platform-tools | current |
| Gradle | 8.13 (wrapper included) |
| AGP / Kotlin | 8.10.1 / 2.2.21 |

Android Studio (Ladybug or newer) is the easiest environment: it downloads the SDK and JDK for you.
Command-line only:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
# accept licences once
yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses
```

## 2. Local configuration files (never committed)

### 2.1 `android-source/local.properties`

```properties
sdk.dir=/path/to/android-sdk
```

### 2.2 `android-source/keystore.properties`

Required for a **signed** release build. It is listed in `.gitignore` and must never be pushed.

```properties
storeFile=../release/signing/zyvor-release.jks
storePassword=<see release/signing/secure-key-backup-instructions.md>
keyAlias=zyvor
keyPassword=<see release/signing/secure-key-backup-instructions.md>
tmdbApiKey=<TMDB v3 key>
```

The same values can be supplied through environment variables instead, which is what CI should do:

| Property | Environment variable |
|---|---|
| `storeFile` | `ZYVOR_KEYSTORE_FILE` |
| `storePassword` | `ZYVOR_KEYSTORE_PASSWORD` |
| `keyAlias` | `ZYVOR_KEY_ALIAS` |
| `keyPassword` | `ZYVOR_KEY_PASSWORD` |
| `tmdbApiKey` | `ZYVOR_TMDB_API_KEY` |

If the signing values are absent the release build falls back to the debug keystore so that a build
still succeeds — that artefact **must not be distributed**, because it cannot be updated later with
the real release key.

`tmdbApiKey` is injected into `BuildConfig.TMDB_API_KEY`. Without it the title-synopsis dialog shows
“Title metadata is not configured for this build.” instead of failing silently, and the rest of the
app is unaffected.

## 3. Build commands

Run from `android-source/`:

```bash
./gradlew :app:assembleDebug      # debug APK  (applicationId com.akhilpal.zyvor.debug)
./gradlew :app:assembleRelease    # signed release APK
./gradlew :app:bundleRelease      # signed release AAB
./gradlew :app:compileDebugKotlin # fast syntax/type check
./gradlew clean                   # wipe build outputs
```

Outputs:

```
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
```

## 4. Release build configuration

* `isMinifyEnabled = true` with `proguard-android-optimize.txt` + `app/proguard-rules.pro`
* `isShrinkResources = true`
* APK Signature Scheme v2 and v3 are applied (v1/JAR signing is switched on in the config but AGP omits it for `minSdk 24`, where v2 covers every supported device)
* `SigningConfigVersions` written into the APK so AGP records the key used
* `lintVitalRelease` runs on every release build and **fails** the build on fatal issues

## 5. Verification

```bash
BT=$ANDROID_HOME/build-tools/35.0.0
$BT/apksigner verify --print-certs --verbose release/ZYVOR.apk
$BT/aapt2 dump badging release/ZYVOR.apk | head -5
$BT/aapt2 dump badging release/ZYVOR.apk | grep -E "package:|sdkVersion|targetSdk"
```

Expected: `package: name='com.akhilpal.zyvor' versionCode='4' versionName='1.0.3'`, four signature
schemes verified, SHA-256 certificate digest matching the value in
`release/signing/secure-key-backup-instructions.md`.

## 6. Notes and troubleshooting

* **`SDK location not found`** — `local.properties` missing or `ANDROID_HOME` unset.
* **`Keystore file ... not found`** — `storeFile` is resolved relative to `android-source/`; the
  shipped value `../release/signing/zyvor-release.jks` is correct for this repository layout.
* **`Execution failed for task ':app:lintVitalRelease'`** — lint treats backup-rule and
  manifest-permission mistakes as fatal. Fix the reported XML/manifest entry; do not disable the task.
* **Memory** — `gradle.properties` sets `-Xmx2048m`; R8 on a 2-core/4 GB machine works with 3 GB
  (`-Dorg.gradle.jvmargs="-Xmx3072m"`).
* **First build is slow** — Gradle downloads AGP, Kotlin, Compose and Media3 artefacts (~1.3 GB cache).
