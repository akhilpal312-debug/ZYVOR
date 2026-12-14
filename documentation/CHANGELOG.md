# Changelog

All notable changes to ZYVOR. Format loosely follows Keep a Changelog; versions follow the Android
`versionCode` ordering.

## [1.0.21] — 2026-12-14 · versionCode 22

Same application ID and signing key, installs over 1.0.0–1.0.20.

### Added
- **Support ZYVOR.** A new heart action in the Home top bar opens a premium Donate screen with an
  animated pleading emoji, rotates gentle support messages, shows the developer's UPI QR under
  **Scan to Support**, and can save or share the QR image. The QR is bundled in the APK, so it works
  offline; when the image is absent the screen explains that it is missing instead of showing a
  broken image. ZYVOR never claims that a payment succeeded.
- **First-install and update support card.** The support card appears once after the home screen is
  ready on a fresh install and once after each app update. The shown `versionCode` is stored in the
  existing preference system, so the card does not return on later launches. It can be dismissed at
  any time.
- Animated emoji from Noto Animated Emoji (CC BY 4.0), bundled under `res/raw` with the license and
  attribution files in `app/src/main/assets/support-licenses/`.

### Changed
- The Home top bar now carries only the notification and support actions. The profile avatar and the
  profile selection gate were removed from the Home design; stored profiles, watchlists and history
  stay untouched, so existing data is kept.

### Unchanged
- Player, providers, provider installation, database, search, downloads and navigation are as they
  were in 1.0.20.

## [1.0.20] — 2026-12-10 · versionCode 21

Same application ID and signing key, installs over 1.0.0–1.0.19.

### Fixed
- **NetflixMirror and PrimeMirror returned no titles.** Two causes: the app cancelled every
  provider verification request silently, so the Cloudflare check the mirror modules need could
  never finish, and an older build had stored a mirror `baseUrlOverride` that pointed at a domain
  Cloudflare now blocks, which also overrode the modules' own address discovery. The verification
  browser now opens in the app and can be dismissed, the stale stored address is removed once and
  the mirror modules resolve a working domain again.
- Mirror calls no longer wait for a base-URL network lookup before every provider request, so
  titles load without that extra delay.

### Added
- **MissAV is disabled.** The adult provider is forced off in every provider source: it cannot be
  enabled, installed or updated, and an already installed copy is dropped from use.
- **Orion Store link** in the README and in More ▸ About.

## [1.0.19] — 2026-12-07 · versionCode 20

Same application ID and signing key, installs over 1.0.0–1.0.18.

### Added
- **Adult content guard.** Provider titles, posters, genre names, catalog filters, search results,
  cached home rows, catalog movies, saved watchlist entries and Continue watching are checked
  before they reach a screen. Adult/pornographic phrases, adult site links and adult genre labels
  are dropped, so no provider can place that material on Home, Anime, Search, a provider
  collection or the watchlist.

### Unchanged
- Home layout, search, details, player, profiles, downloads and providers are otherwise exactly
  as they were in 1.0.18.

## [1.0.18] — 2026-12-07 · versionCode 19

Same application ID and signing key, installs over 1.0.0–1.0.17.

### Removed
- **Advertising.** The AdMob Native Advanced integration (native card, consent flow, ad store, ad
  layout and drawables, ad SDK dependencies, `AD_ID` permission and AdMob manifest metadata) has
  been taken out of the app. ZYVOR shows no ads anywhere — no sponsored card in the Home feed, and
  no ad in the player, details pages, search, anime browsing or downloads.
- The Settings → Preferences → Privacy group is gone with it; nothing else in the screen changed.

### Unchanged
- Home, search, details, player, profiles, downloads, watchlist, providers and history are exactly
  as they were in 1.0.17.

## [1.0.17] — 2026-12-06 · versionCode 18

Same application ID and signing key, installs over 1.0.0–1.0.16.

### Added
- **Scroll-aware bottom bar.** The navigation pill drops out of the way while the catalogue is
  scrolled down and comes straight back the first time the list is scrolled up.
- **Swipe between tabs.** Dragging the navigation pill sideways walks Home, Anime, Search and
  More, and the selection capsule stretches toward the finger while it moves.
- **Rotating banners on the profile gate.** The “Who’s watching?” screen now opens with real
  catalogue artwork cycling above the chooser, and the profile rows sit below it.
- **Fresh titles each launch.** The hero deck and every card row are reordered per app launch so
  the same posters are not always in front.
- **Liquid seek bar and frosted player.** The timeline swells under the finger, trails a soft
  playhead blob and answers a tap with a spreading ripple; the video frosts into a full-screen
  blur while the transport controls are visible.
- **Decorative wordmark.** The header shows the app name in the ZYVOR display lettering instead
  of the square logo image.

### Changed
- **Title pages no longer dead-end.** Opening a title from the home hero banner retries metadata
  once quietly and, if the provider still fails, keeps the artwork, title and retry action on the
  details page instead of replacing the screen with a Retry error.
- **Duplicate search removed.** The header’s search button is gone because Search already lives in
  the bottom bar.

## [1.0.16] — 2026-12-06 · versionCode 17

Same application ID and signing key, installs over 1.0.0–1.0.15.

### Added
- **Netflix-style profile gate on every launch.** ZYVOR now opens on a full-screen “Who’s
  watching?” chooser before any catalogue content; picking a profile loads that profile’s
  library, watch history and player settings. Add Profile and Manage Profiles stay one tap away.
- **Self-advancing hero banner.** The featured card deck at the top of Home now advances to the
  next title every seven seconds instead of waiting for a swipe; a manual swipe restarts the timer.

### Changed
- **Launch and verification popups removed.** The one-time onboarding screen, the first-launch
  provider setup screen, the automatic rating prompt and the provider verification browser no
  longer open by themselves. A provider that demands a human verification check is cancelled
  silently and stays unavailable instead of taking over the screen with an unexplained page.

## [1.0.15] — 2026-12-05 · versionCode 16

Same application ID and signing key, installs over 1.0.0–1.0.14.

### Fixed
- **PrimeMirror, NetflixMirror and DisneyMirror returned no titles.** Those modules ship a hardcoded
  endpoint (`net52.cc`) that upstream rotates; the domain now answers 404, and the only override they
  accept is `baseUrlOverride` in their own provider key-value store, which the desktop client fills
  from a settings screen ZYVOR does not show. ZYVOR now resolves the family's current address from
  the same `urls.json` configuration it already uses for every other provider and seeds
  `baseUrlOverride` once per provider, leaving any value that is already stored untouched.
- `providerContext.getBaseUrl()` now also answers for the mirror ids (`primeMirror`, `netflixMirror`,
  `disneyMirror`), which are published under the shared `nfMirror` entry instead of their own name.
  Their cookie/verification prompt on first play is unchanged.

## [1.0.9] — 2026-12-04 · versionCode 10

Same application ID and signing key, installs over 1.0.0–1.0.8.

### Added
- **First-launch Provider Setup.** When the only provider present is the bundled one, ZYVOR opens a
  dedicated setup screen (WELCOME TO ZYVOR) before the normal experience. Its **INSTALL ALL
  PROVIDERS** button is a real workflow: it reads the source manifest over HTTPS, lists every
  provider with version, type and author, skips providers that are already installed at the same
  version, installs the rest through the existing sandboxed module pipeline, verifies each module set
  by reading it back from disk, and reports discovered / installed / installing / succeeded / failed /
  unsupported counts plus per-provider progress. **SKIP FOR NOW** is always available, the screen is
  shown once (`providerSetupSeen`), and Provider Manager remains reachable afterwards. A failed
  download never blocks the app.
- **Provider Manager bulk actions.** INSTALL ALL, UPDATE ALL and CHECK ALL, with live progress, a
  failure line and real health results written to the diagnostics store. UPDATE ALL skips providers
  that are missing and only updates newer versions; CHECK ALL runs the existing provider test with a
  45 s timeout per provider.
- Shared premium design system (`ZyvorPremium.kt`): section headers with See All, poster tiles with
  captions, category tiles, white/glass pill actions, glass rows, status chips and progress rails.

### Changed
- **Search redesigned to the supplied reference.** Back / Search / voice header, a glass search field,
  Trending Searches with Clear History, a three-column Explore Categories grid with See All, then the
  existing debounced suggestions and multi-source results. Existing behaviour is preserved: debounce,
  typo-tolerant catalog search, history, filters, provider picker, voice input and cancellation of
  outdated requests. Chips and tiles use spring press feedback; no animation blocks input.
- **Movies / TV Shows / Web Series / Anime** now use the reference layout: large title, subtitle,
  search circle, rounded filter pills, a "Popular Movies" section header with See All, and a
  three-column poster grid with title and year under each poster.
- **More** and **Watchlist** match the reference grouping (LIBRARY / EXPLORE / PLAYBACK / SOURCES),
  with the profile avatar, glass rows and the developer footer.
- **Notifications** rebuilt as card sections (SYSTEM NOTIFICATIONS, DOWNLOADS, PROVIDER ALERTS) with
  icon, title, timestamp/source and chevron, reading real download records and provider health
  failures.
- **Details screen actions** are now the reference pills: white **Watch Now** and glass
  **Watchlist**, with Explore kept as a circle button. The provider block is labelled **Available on**
  with the live count of enabled sources; every provider result stays separate and selectable.
- **Downloads** and **Playback settings** adopt the same glass grouping and typography.

### Unchanged
- **Home screen is untouched**: same layout, carousel, poster cards, navigation, colours, typography,
  animations and navigation behaviour (only the composer files of other screens changed).
- Provider engine, module format, auth, playback, downloads, watchlist and history logic.

### Notes
- No APK side-loading, no `REQUEST_INSTALL_PACKAGES`, no installer bypass: providers remain HTTPS
  JavaScript module sets executed in the existing sandboxed runtime. Third-party packages that do not
  follow that documented format are reported as unsupported instead of being pretended to install.

## [1.0.8] — 2026-12-04 · versionCode 9

Same application ID and signing key, installs over 1.0.0–1.0.7.

### Fixed
- **Home screen content was cut short.** 1.0.7 flattened the provider catalogue into a six-card deck
  plus a single For You shelf, so everything below it disappeared. Each provider catalogue is now its
  own shelf again (catalogue title, See All and a horizontal row of real artwork) underneath For You,
  and home keeps scrolling through all of them. Titles already shown in the deck or For You are
  skipped so nothing repeats, and See All opens that catalogue exactly as before.

### Unchanged
- All other screens, the provider engine, auth, search, playback, downloads, watchlist and history.

## [1.0.7] — 2026-12-04 · versionCode 8

Same application ID and signing key, installs over 1.0.0–1.0.6.

### Changed
- **Home screen redesigned.** The live home is now a cinematic black/burgundy liquid-glass screen:
  a compact glass header (logo opens the sources drawer, search and notifications icons, cast only
  while casting), a glass category rail (Movies · Series · TV Shows · Anime · For You) with a sliding
  burgundy capsule, a layered featured deck, pagination dots, title metadata and a Watch Now button,
  a For You poster shelf with See All, and a floating glass bottom navigation bar.
- **Card deck physics.** Cards follow the finger horizontally, tilt in 3D perspective with parallax and
  press-depth feedback, and settle with a velocity-aware spring. Side cards peek in behind the active
  card; a short drag never opens a title.
- The deck is fed from the existing provider catalogue (`getCatalog`/`getPosts`/`getMeta`), so posters,
  titles, years, genres and ratings are real provider data; nothing is hard-coded.

### Unchanged
- All other screens, the provider engine, auth, search, playback, downloads, watchlist and history.

## [1.0.6] — 2026-12-02 · versionCode 7


Same application ID and signing key, installs over 1.0.0–1.0.5.

### Changed
- **Startup animation replaced.** The old Compose logo-reveal splash (mark, wordmark, sheen sweep,
  tagline) is gone. The supplied cinematic intro now plays once on every launch — fullscreen on black,
  original aspect ratio with letterboxing, muted, no playback controls — and only then does the app
  continue to the Home screen.
- Playback is Media3/ExoPlayer (already the app's player): the file is a compressed `res/raw` asset
  prepared off the layout path, released as soon as the splash leaves the composition, paused when the
  app is backgrounded and resumed when it returns. A 15 s safety timeout and an error fallback to the
  static Z mark keep startup safe if decoding fails.

### Removed
- The obsolete splash animation logic (Animatable reveal, infinite sheen, staged text fade) and its
  hand-rolled timing. Video Enhance and all in-app loading indicators are untouched.

## [1.0.5] — 2026-12-02 · versionCode 6

Same application ID and signing key, installs over 1.0.0–1.0.4.

### Fixed
- **Home-screen and launch-screen logo.** The adaptive launcher foreground still carried the old red
  mark, so Android 8+ drew the old logo on the home screen and the Android 12+ system splash drew it
  when the app opened. The foreground is now the supplied chrome-Z artwork, and the launch theme names
  it explicitly with `windowSplashScreenAnimatedIcon`, so both places show the Z mark.

### Changed
- Video Enhance is unchanged and stays in the player settings.

## [1.0.4] — 2026-12-02 · versionCode 5

Same application ID and signing key, installs over 1.0.0–1.0.3.

### Added
- **Video Enhance** in the player settings: a GPU contrast, brightness and saturation lift applied
  before the frame reaches the screen. The choice is remembered (`player-preferences`), applies to the
  next video as well, and turning it on during playback keeps the current position. Streams that cannot
  take the effect pipeline fall back to normal playback.
- Themed (monochrome) launcher icon so the Z mark is used on Android 13+ themed home screens too.

### Changed
- Branding sweep: launcher icon, round icon, themed icon, in-app mark, splash, drawer, search header,
  settings and About all use the supplied chrome-Z artwork; no legacy mark remains in the app.
- Device screenshots published under `docs/screenshots/` and linked from the README.

## [1.0.3] — 2026-12-02 · versionCode 4

### Added
- **In-app update check on launch.** The app reads `update.json` from the project repository (falling back
  to the latest GitHub release) and, when a newer version exists, shows an “Update available” dialog
  with the release notes and an Update button that opens the download. Nothing installs silently.
- “Check for updates” in More, which reports “you are on the latest version” when there is nothing newer.
- Repository `update.json` manifest for publishing a release.

## [1.0.2] — 2026-12-02 · versionCode 3

Update to 1.0.1: same application ID and signing key, so it installs over the previous release.

### Fixed
- **Search → details navigation.** Choosing a search result opened the detail screen underneath the
  still-visible search overlay, so the screen appeared not to change. Search now closes on selection,
  the detail screen is shown immediately, and Back returns to the search results.

### Added
- Editable display name on the home greeting: the header shows “Hello, Your Name” until the user taps
  it and saves a name (stored on device).
- In-app rating: the app asks for a rating after a few launches, saves the 1–5 stars and optional note
  on the device, and posts the rating to the project repository as a prefilled GitHub issue.
- Rate ZYVOR entries in More and About; About shows the rating already given.
- Developer portrait slot in More and About (supplied photo).

### Changed
- Bottom navigation is Home · Movies · **Search** · Downloads · More. TV Shows, Web Series and Anime
  remain available from More. The Search tab highlights while the search overlay is open.
- Launcher and in-app marks rebuilt from the supplied chrome logo.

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
  history live in Library. (1.0.2 changes the TV Shows tab to Search.)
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
