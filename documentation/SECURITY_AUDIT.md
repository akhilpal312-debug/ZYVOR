# ZYVOR — Security Audit

Scope: the complete `android-source/` project, its manifest, network configuration, WebView usage of
the provider runtime, credential material, signing setup and data handling. Findings were checked
against the original MOME sources in `_orig/mome-movies-1.0.0/`.

Severity: **High** = exploitable by a remote party / leaks credentials; **Medium** = meaningful risk
under realistic conditions; **Low** = defence-in-depth.

---

## Findings and fixes

### SEC-01 — Hard-coded TMDB API key in source · High · **FIXED**

*Where:* `ui/screens/movies/TmdbStory.kt`, `private const val STORY_KEY = "…"`.
*Risk:* a credential committed to Git can be scraped and abused; it also binds the app to a key the
owner cannot rotate without rebuilding.
*Fix:* removed from source. The key is now injected at build time from `keystore.properties` (gitignored)
or `ZYVOR_TMDB_API_KEY` into `BuildConfig.TMDB_API_KEY`, and the synopsis feature degrades to
“Title metadata is not configured for this build.” when it is absent (`build.gradle.kts`,
`TmdbStory.kt`).
*Residual:* a TMDB v3 “API key” is a public client identifier by design and will still be extractable
from any APK that ships it. It must be treated as revocable, not secret. A fully protected design
needs a server-side proxy — out of scope for an app with no backend. Documented in `KNOWN_ISSUES.md` (KI-06).

### SEC-02 — Cleartext HTTP allowed globally · High · **FIXED**

*Where:* original manifest had `android:usesCleartextTraffic="true"`, so any provider stream or
redirect could be downgraded to plain HTTP and read/modified on the network.
*Fix:* `android:usesCleartextTraffic="false"` plus `res/xml/network_security_config.xml`, which
permits cleartext **only** for `127.0.0.1` and `localhost` — required because the embedded torrent
engine serves the local stream over loopback. Everything else must be TLS.

### SEC-03 — Broad package visibility · Medium · **FIXED**

*Where:* libraries merge `QUERY_ALL_PACKAGES` into the merged manifest.
*Fix:* explicitly removed with `tools:node="remove"`, and replaced by narrow `<queries>` entries for
speech recognition and `video/*` viewers — the only two things the app needs to discover
(voice search, external player). Play also restricts `QUERY_ALL_PACKAGES`; removing it avoids a
policy rejection.

### SEC-04 — Provider JavaScript executes inside the app · Medium · **MITIGATED**

Providers are third-party JS loaded at runtime. Controls in `backend/api/ProviderRuntime.kt`:

| Control | Implementation |
|---|---|
| No direct network from the WebView | `blockNetworkLoads = true`, CSP `connect-src 'none'` |
| No file/system access | `allowFileAccess = false`, `allowContentAccess = false`, `domStorageEnabled = false` |
| Only own assets load | `shouldInterceptRequest` serves exactly two paths and returns **403** for everything else |
| No navigation | `shouldOverrideUrlLoading` always returns `true` |
| No pop-ups | `javaScriptCanOpenWindowsAutomatically = false` |
| Bounded input | module ≤ 2 MB, message ≤ 8 MB, 15 s ready timeout, per-request timeout |
| Teardown | `removeJavascriptInterface("Zyvor")`, `stopLoading()`, `destroy()` |

Network access goes through the native bridge (`ProviderHttp.kt`) with a browser User-Agent and
per-provider request accounting, not through the WebView.
*Residual:* an installed provider is still arbitrary code that can direct the native fetch layer at
any URL. ZYVOR never silently installs providers; the user installs and enables each one, and the
in-app notice states the user is responsible for the sources they add. See KI-04.

### SEC-05 — Exported media session service · Low · **ACCEPTED**

`NativePlaybackService` is `exported="true"` with the `MediaSessionService` intent filter. This is the
documented Media3 pattern and is what allows system media controls and Android Auto-style clients to
talk to playback. It exposes playback control, not data. Removing `exported` would break media
notification controls.

### SEC-06 — Backup could exfiltrate media/provider bundles · Medium · **FIXED**

*Where:* original had no backup rules at all (default: everything in the app's data directory).
*Fix:* `backup_rules.xml` (API ≤ 30) and `data_extraction_rules.xml` (API 31+) include only
`sharedpref` and `database`, and explicitly exclude `downloads` and `providers` under the file domain.
Watchlist/history/settings are intentionally backed up; downloaded media and cached provider code are not.

### SEC-07 — Signing key handling · High · **FIXED**

* The release keystore lives in `release/signing/` and `keystore.properties` in `android-source/`;
  both, plus `*.jks`, are in `.gitignore`.
* No password is written into any tracked file, log or documentation page.
* APK Signature Scheme **v2 + v3** verified by `apksigner` (`v1`/JAR signing is not emitted because `minSdk = 24`, where v2 is universally supported); certificate SHA-256 `53a8e94e…248f2d`. The AAB is signed with the same key (`jarsigner -verify`).
* A debug build is a separate package (`com.akhilpal.zyvor.debug`) signed with the debug key, so it can
  never be mistaken for, or installed over, a release build.

### SEC-08 — Credential sweep of assets and sources · Low · **CLEAN**

Regex scan for Google keys (`AIza…`), OpenAI-style (`sk-…`), GitHub tokens (`ghp_…`) and `Bearer …`
across Kotlin, XML, JSON and JS assets returned no matches (the TMDB key of SEC-01 was the only
credential). `provider-runtime.js` contains library code (axios/cheerio/css-select) and no secrets.

### SEC-09 — Local data at rest · Low · **ACCEPTED**

Watchlist, history, downloads and settings are stored in the app's private data directory
(SharedPreferences/DataStore + SQLite). They are protected by Android's per-app sandbox and by
file-based encryption on the device, but not additionally encrypted by ZYVOR. For non-sensitive
entertainment metadata this is proportionate; adding SQLCipher would change the on-disk format and
risks breaking the existing data migration path.

### SEC-10 — Third-party WebView in the provider challenge dialog · Medium · **MITIGATED**

`ProviderChallengeDialog` shows a real provider web page for interactive sign-in. It keeps
`allowFileAccess = false`, `domStorageEnabled = true` (cookies needed), a normal User-Agent, and it is
a user-visible, dismissible dialog for a page the user chose to open. It does not expose the `Zyvor`
bridge.

---

## Summary table

| ID | Issue | Severity | Status |
|---|---|---|---|
| SEC-01 | Hard-coded TMDB key | High | Fixed (build-time injection) |
| SEC-02 | Global cleartext traffic | High | Fixed (TLS-only + loopback exception) |
| SEC-03 | QUERY_ALL_PACKAGES merged in | Medium | Fixed (removed, narrow `<queries>`) |
| SEC-04 | Provider JS sandbox | Medium | Mitigated (see controls) |
| SEC-05 | Exported MediaSessionService | Low | Accepted (framework requirement) |
| SEC-06 | Unrestricted backup | Medium | Fixed (rules exclude media/providers) |
| SEC-07 | Signing key hygiene | High | Fixed (gitignored, verified cert) |
| SEC-08 | Other embedded credentials | Low | Clean |
| SEC-09 | Local data at rest | Low | Accepted |
| SEC-10 | Challenge WebView | Medium | Mitigated |

## Not verified

* No dynamic analysis (Frida/MobSF), no network capture on a real device, no Play policy review.
* TLS pinning is **not** implemented; the app relies on the platform trust store.
* ProGuard/R8 mapping files are not published, so stack traces from release builds are symbolic only
  for the team that keeps `app/build/outputs/mapping/release/mapping.txt`.
