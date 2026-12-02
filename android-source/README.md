# ZYVOR — Android source

Kotlin / Jetpack Compose streaming client. Package `com.akhilpal.zyvor`.

```
app/src/main/java/com/akhilpal/zyvor/
├── MainActivity.kt, ZyvorApplication.kt
├── backend/
│   ├── api/            ProviderRuntime (WebView JS sandbox), ProviderHttp bridge
│   ├── repository/     catalog, provider manager, health store, native downloads
│   ├── search/         ZyvorSearchEngine — parser, ranker, history, filters
│   ├── player/         Media3 session service, cast
│   └── download/       download queue, HLS download, torrent stream
├── data/               local database (watchlist, history, downloads)
└── ui/
    ├── components/     ZyvorVisuals (palette, type, icons), ZyvorChrome (nav, drawer, hero)
    └── screens/        splash, onboarding, home, browse, search, details, player,
                        downloads, providers, settings, about, help, library
app/src/main/assets/
├── builtin-zyvor/      provider manifest + bundled provider modules
├── provider-runtime.js JS runtime executed inside the sandbox
└── provider-sandbox.html
```

## Build

```bash
# local.properties  → sdk.dir=/path/to/android-sdk
# keystore.properties (never committed) → signing + tmdbApiKey

./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

Full instructions, signing setup and verification: [`../documentation/BUILD.md`](../documentation/BUILD.md).

## Identity

| | |
|---|---|
| Application ID | `com.akhilpal.zyvor` |
| Version | 1.0.1 (versionCode 2) |
| minSdk / targetSdk | 24 / 35 |
| Developer | Akhil Pal |

The application ID and signing key must never change: see
[`../documentation/UPDATE_GUIDE.md`](../documentation/UPDATE_GUIDE.md).

## Licence

Original code and third-party attribution are preserved as supplied with the project. Provider
modules, their names and credits belong to their respective authors.
