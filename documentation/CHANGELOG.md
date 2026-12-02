# Changelog

All notable changes to ZYVOR. Format loosely follows Keep a Changelog; versions follow the Android
`versionCode` ordering.

## [1.0.1] — 2026-12-02 · versionCode 2

First distributed release.

### Added
- Intelligent search engine: debounced type-ahead suggestions, recent-search history with remove/clear,
  curated trending, typo-tolerant matching (bounded edit distance), intent parsing for
  “Hindi action movies” / “movies like X” / “from 2019”, genre–language–year–type filters and sort
  modes, parallel catalog queries, ranking and duplicate removal.
- **Provider Diagnostics** screen with real per-provider health checks, persisted results, last error
  and runtime compatibility (`ProviderHealthStore`).
- Onboarding (3 pages, shown once), notifications screen with permission state, About ZYVOR with the
  developer's GitHub/Instagram links, Help & Support.
- `ZyvorWordmark` component built from the supplied icon and lettering.
- Release keystore, signing configuration, `release/` artefacts and full documentation set.

### Changed
- Application identity: `com.akhilpal.zyvor`, label **ZYVOR**, package tree moved from
  `dev.mome.nativeapp`, `com.mome.tpxstudio.zraazx`.
- Complete visual language: midnight black / smoky grey / pearl white / platinum silver, frosted
  surfaces, rebuilt splash, home, browse, search, details, player, library, downloads, providers,
  notifications, profile and settings.
- Bottom navigation is Home · Movies · TV Shows · Downloads · More; search is an overlay; watchlist and
  history live in Library.
- Player, download manager, torrent engine, Chromecast and database layers kept, restyled only.
- Provider assets moved to `assets/builtin-zyvor/`; bundled provider renamed ZYVOR.

### Security
- Cleartext HTTP disabled globally (`usesCleartextTraffic=false`), loopback-only network security
  config for the internal torrent stream.
- Hard-coded TMDB key removed from source; injected at build time via `BuildConfig`.
- `QUERY_ALL_PACKAGES` removed; narrow `<queries>` for speech and video viewers.
- Backup rules restrict cloud backup/transfer to preferences and database (no media, no provider code).
- Provider WebView sandbox verified: blocked network, CSP, file access off, 403 for unknown resources.

### Fixed
- `lintVitalRelease` failures caused by invalid backup-rule exclusions.
- User-Agent string still naming the old repository.

## [1.0.0] — 2026-12-02 · versionCode 1

Internal baseline build used for the upgrade test (`release/upgrade-test/ZYVOR-1.0.0.apk`). Identical
package and signing key to 1.0.1, one versionCode lower; not distributed.
