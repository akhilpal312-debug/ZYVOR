# ZYVOR — Provider System Audit

The provider system is the part of the original application that matters most, and it was **preserved
rather than rewritten**. This document records what exists, how it behaves, what was changed, and
what was and was not tested.

## 1. Architecture (unchanged)

```
assets/builtin-zyvor/manifest.json     47 provider entries (display name, id, type, version, disabled)
assets/builtin-zyvor/catalog.js        bundled “vega” core provider (v2.52) — catalog/search/home rows
assets/builtin-zyvor/episodes.js       bundled episode/TV module
assets/provider-runtime.js             414,662 B JS runtime (axios, cheerio, css-select…) run in a WebView
assets/provider-sandbox.html           minimal host page that exposes window.ReactNativeWebView
backend/api/ProviderRuntime.kt         sandbox lifecycle, invoke protocol, timeouts, teardown
backend/api/ProviderHttp.kt            native HTTP bridge used by providers (https, browser UA)
backend/repository/NativeProviderManager.kt  enable/disable, installation, status bookkeeping
backend/repository/ProviderHealthStore.kt    persisted per-provider health results (new)
ui/screens/providers/ProviderManagerScreen.kt  list, toggles, actions
ui/screens/ZyvorBrowseScreens.kt       ProviderDiagnosticsScreen (new)
```

Each provider is an independent JS module invoked with `invoke(moduleCode, providerId, exportName, args)`.
Results are parsed on the Kotlin side into one normalised model (`CatalogItem`/movie/TV shapes) before
they reach the UI, which is what makes mixed-provider rows, de-duplication and per-provider failure
isolation possible.

### Behaviour that the requirements asked for, and where it lives

| Requirement | How it is satisfied |
|---|---|
| Providers available together | All enabled entries are queried; rows merge results |
| No config overwrite | Each provider keeps its own state namespace (`sessionKey = providerValue`) |
| Independent querying | One `invoke` per provider, isolated `CompletableDeferred` per token |
| Normalised results | Kotlin-side mapping before UI, identical for every provider |
| Duplicate removal | Title-normalised de-dupe in the catalog/search ranker (`ZyvorSearchEngine.SearchRanker`) |
| Errors never crash the app | Exceptions are caught per provider and surfaced as a status, never rethrown into Compose |
| Failed provider does not block others | Independent coroutines; aggregate rows render with partial results |
| Asynchronous loading | All provider calls are `suspend` on `Dispatchers.IO`; UI shows shimmer + retry |
| Status visible | Provider manager shows enabled state; diagnostics shows health/error/features |
| Enable/disable | Toggles persisted in the provider manager |
| Health checks | *Providers → Diagnostics* runs a real probe per provider with a 45 s timeout and stores the result |
| Retry / timeout | 15 s runtime-ready timeout, per-invocation timeout, UI retry actions |
| JS runtime failures | Sandbox teardown + re-create; failure recorded against the provider |
| Dependencies/compatibility | The bundled runtime ships its libraries; providers that need newer runtime APIs report a load error |

## 2. What changed in ZYVOR

* `assets/builtin-mome/` → `assets/builtin-zyvor/` (path renamed consistently in code).
* The app's own bundled provider was renamed to **ZYVOR** (id `airflix`, still v2.52).
* **New:** `ProviderHealthStore` + *Provider Diagnostics* screen — per-provider installed/enabled
  state, last health-check result and timestamp, last error, supported feature flags, runtime
  compatibility and last successful response time. Nothing is inferred: a provider that has never
  been checked shows “Not checked”, and a failed check shows the real error string.
* **No provider was added, removed or silently re-enabled.** The 25 entries that ship disabled in the
  upstream manifest stay disabled.
* Third-party names, versions and attribution are untouched.

## 3. Inventory — 47 entries (22 enabled, 25 disabled as shipped)

| # | Display name | Provider id | Type | Ver | State |
|---|---|---|---|---|---|
| 1 | A.111477 | `a111477` | english | 1.7 | enabled |
| 2 | AnimeStream | `uniquestream` | english | 1.2 | **disabled** |
| 3 | Animetsu | `animetsu` | english | 1.10 | **disabled** |
| 4 | FlixHQ | `flixhq` | english | 1.1 | **disabled** |
| 5 | HiAnime | `hiAnime` | english | 1.2 | **disabled** |
| 6 | KissKh | `kissKh` | english | 1.3 | **disabled** |
| 7 | MoviesApi | `moviesApi` | english | 1.1 | **disabled** |
| 8 | Primewire | `primewire` | english | 1.4 | **disabled** |
| 9 | RidoMovies | `ridoMovies` | english | 1.1 | **disabled** |
| 10 | ShowBox | `showbox` | english | 1.5 | enabled |
| 11 | TokyoInsider | `tokyoInsider` | english | 1.1 | **disabled** |
| 12 | 4khdHub | `4khdhub` | global | 2.9 | enabled |
| 13 | CinemaLuxe | `cinemaLuxe` | global | 1.11 | **disabled** |
| 14 | Cinewood | `1cinevood` | global | 1.21 | enabled |
| 15 | EonMovies | `eonMovies` | global | 1.5 | enabled |
| 16 | FilmyFly | `filmyfly` | global | 1.8 | **disabled** |
| 17 | GokuHD | `gokuHD` | global | 1.1 | enabled |
| 18 | HdHub4u | `hdhub4u` | global | 2.13 | enabled |
| 19 | KatMovieFix | `katMovieFix` | global | 1.9 | **disabled** |
| 20 | KatMoviesHd | `katmovies` | global | 1.22 | enabled |
| 21 | KmMovies | `kmMovies` | global | 2.13 | enabled |
| 22 | MKVDrama | `mkvDrama` | global | 1.2 | **disabled** |
| 23 | MovieBox App | `movieBox` | global | 2.5 | **disabled** |
| 24 | MovieBox Web | `movieBoxWeb` | global | 1.4 | enabled |
| 25 | Movies4U | `movies4u` | global | 1.17 | enabled |
| 26 | MoviesDrive | `drive` | global | 2.15 | enabled |
| 27 | MoviesMod | `mod` | global | 1.6 | enabled |
| 28 | MultiMovies | `multi` | global | 1.4 | **disabled** |
| 29 | MultiStream | `autoEmbed` | global | 1.7 | **disabled** |
| 30 | NetflixMirror | `netflixMirror` | global | 1.8 | **disabled** |
| 31 | PrimeMirror | `primeMirror` | global | 1.7 | **disabled** |
| 32 | ProtonMovies | `protonMovies` | global | 1.5 | **disabled** |
| 33 | Ringz | `ringz` | global | 1.2 | **disabled** |
| 34 | SkyMovieHD | `skyMovieHD` | global | 1.9 | **disabled** |
| 35 | Torrentio | `torrentio` | global | 1.11 | enabled |
| 36 | UHDMovies | `uhd` | global | 1.7 | enabled |
| 37 | VadaPav | `vadapav` | global | 1.1 | **disabled** |
| 38 | World4uFree | `world4u` | global | 1.7 | enabled |
| 39 | Zeefliz | `zeefliz` | global | 1.19 | enabled |
| 40 | ZYVOR | `airflix` | global | 2.52 | enabled |
| 41 | Dooflix | `dooflix` | india | 1.5 | **disabled** |
| 42 | Joya9tv | `Joya9tv` | india | 1.11 | enabled |
| 43 | MoviezWap | `moviezwap` | india | 1.3 | enabled |
| 44 | Ogomovies | `ogomovies` | india | 1.1 | **disabled** |
| 45 | RogMovies | `luxMovies` | india | 2.18 | enabled |
| 46 | TopMovies | `topmovies` | india | 1.11 | enabled |
| 47 | GuardaHD | `guardahd` | italy | 1.7 | **disabled** |

## 4. Test status — read this before assuming a provider works

**No provider was runtime-tested in this build environment.** The environment has no Android device or
emulator and no way to execute the WebView runtime, so no provider can be reported as “working” here.

What was verified:

* the manifest parses and every entry has a non-empty `display_name`, `value` and `version`;
* every module the manifest refers to is present in the bundle (the core `catalog.js`/`episodes.js`
  pair for the built-in provider, runtime for the rest);
* the Kotlin side compiles and the invoke/timeout/teardown paths are exercised by the UI code paths.

What was **not** verified: whether any given provider's upstream endpoint still responds, whether its
scraper selectors still match, and whether its stream URLs resolve. Provider availability changes
constantly and is outside the app's control.

**On a device**, open *More → Providers → Diagnostics* and run *Check all*. The screen performs the
real request per provider and records the outcome; that is the authoritative status, not this table.

## 5. Known provider-side risks

| Risk | Impact | Handling |
|---|---|---|
| Upstream site changes markup | Provider returns empty/error | Listed as failing in diagnostics; other providers unaffected |
| Upstream requires a browser challenge | Stream resolution stalls | `ProviderChallengeDialog` opens the provider page for an interactive solve |
| Provider is dead/abandoned | Noise in rows | User can disable it; it is not deleted from the bundle |
| Provider returns duplicates | Repeated cards | De-duplicated by normalised title |
| Provider serves HTTP-only links | Playback blocked by SEC-02 | Reported as a playback error; the app will not silently downgrade to cleartext |

## 6. Legal

The providers point at third-party sites. ZYVOR does not host or distribute content and does not
include any endpoint the user did not already have in the supplied build. The in-app notice states
that the user is responsible for the legality of the sources they enable in their jurisdiction. No
scraping of Google or YouTube is performed anywhere in the app.
