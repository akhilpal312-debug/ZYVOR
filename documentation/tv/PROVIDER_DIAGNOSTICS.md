# ZYVOR TV — Provider Engine & Diagnostics

The TV app carries its **own isolated copy** of the ZYVOR provider architecture. It shares no
code, resources or preferences with the mobile app: the mobile module
(`android-source/app`) was not touched, and TV preferences live in the TV package's own
`SharedPreferences` files.

## 1. Components

| File (in `android-source/tv/src/main/java/com/akhilpal/zyvor/tv/`) | Role |
|---|---|
| `ProviderRuntime.kt` | JavaScript provider runtime inside a locked-down `WebView` sandbox |
| `ProviderHttp.kt` | Network bridge exposed to provider scripts (timeouts, redirects, headers) |
| `ProviderRepository.kt` | Provider sources, manifests, install/update/remove, enabled state |
| `NativeProviderManager.kt` | Executes installed providers and normalises their results |
| `ProviderContent.kt` | Parses provider payloads into titles, seasons, episodes and streams |
| `ProviderHealthStore.kt` | Persists per-provider health/status across launches |
| `ZyvorSearchEngine.kt` | Search, ranking, typo tolerance and filter parsing |
| `Catalog.kt` | Metadata catalogue (Cinemeta) used for posters, synopsis and episodes |

## 2. Lookup pipeline (`data/TvData.kt`)

`lookupProviderTitles()` runs every enabled provider **in parallel** (`async`) and then merges:

- **Timeout** — 75 s per provider, so one dead host can never hang the screen.
- **Error isolation** — a provider that throws or times out is recorded as an error string and
  its failure never cancels the other providers.
- **Deduplication** — results are de-duplicated by normalised title before ranking.
- **Torrent filtering** — magnet / `.torrent` results are counted and skipped in the TV build
  (see §5), and the skipped count is surfaced to the user.
- **Ranking** — exact, then prefix, then fuzzy title match; provider order is used as a
  tie-break.
- **No invented endpoints** — the engine only calls the endpoints declared by the user's
  installed provider extensions. There is no hard-coded host list in the TV sources.

## 3. Provider Manager screen

`TvProvidersScreen` (`screens/TvSystem.kt`) is the diagnostics surface:

- Lists **installed providers** with author, version, language and enabled state.
- **Enable / disable** a provider — disabled providers are excluded from every lookup through
  `providerKey()` and `TvPrefs.disabledProviders`.
- **Test** a provider: runs a live lookup and reports the outcome.
- **Show diagnostics**: a live log of the test run (runtime start, network calls, parse result,
  error) so a failing provider can be identified on the TV itself.
- **Sources**: repository sources can be added, refreshed, disabled or removed; the available
  provider list is fetched from those sources and can be installed per provider.
- **Remove** an installed provider.

The screen also reports how many titles each provider contributed to the last lookup, and
provider errors are shown in a readable form instead of a stack trace.

## 4. Built-in provider

One built-in provider (`airflix`) ships inside `assets/builtin-zyvor/` purely as a bootstrap so
a fresh install can show a catalog before the user adds a source. It is removable/en-disableable
from the Provider Manager like any other provider and its upstream author and licence text are
preserved.

## 5. Torrents on TV

The TV build does **not** bundle libtorrent. Consequences, all handled explicitly:

- Magnet / `.torrent` results are **skipped** during lookups and the count is shown.
- The Download Manager reports a clear message
  (`"Torrent downloads are not available in ZYVOR TV. Pick an HTTP or HLS source."`)
  instead of failing silently.
- Every player and download path works with direct HTTP(S) and HLS streams.

This is a deliberate package-size and stability decision for the first TV release; see
`KNOWN_ISSUES.md`.

## 6. What is deliberately not done

- No provider endpoint was invented, guessed or reverse-engineered for the TV build.
- User provider scripts are never modified; their author, version and licence metadata are kept.
- Mobile provider configuration, installed-provider data and preferences are untouchable from
  the TV app (different application ID ⇒ separate data directory).
