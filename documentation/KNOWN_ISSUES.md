# ZYVOR — Known Issues

Every item below is real and unresolved unless its status says otherwise. Nothing here is downgraded
to “cosmetic” to make the release look cleaner.

---

### KI-01 — No on-device installation or in-place upgrade test was performed
* **Component:** release package / update system
* **Root cause:** the build environment has no Android device, no emulator and no KVM. The upgrade was
  verified structurally (same package, same certificate `53a8e94e…248f2d`, versionCode 1 → 2) but never
  executed.
* **Reproduce:** install `release/upgrade-test/ZYVOR-1.0.0.apk`, create a watchlist entry, then install
  `release/ZYVOR.apk` over it.
* **Severity:** High (release confidence)
* **Blocks release:** No for sideloading, **yes for a store submission** until the flow is exercised.
* **Fix:** run the checklist in `TEST_REPORT.md` §5 on a physical device.
* **Status:** Open

---

### KI-02 — Runtime behaviour of every screen is unverified
* **Component:** entire UI
* **Root cause:** same as KI-01 — the app compiled and passed lint, but no frame was ever rendered.
* **Severity:** High
* **Blocks release:** yes for a public announcement; the build is usable for internal testing.
* **Fix:** smoke-test all screens on a device; fix layout/behaviour defects found.
* **Status:** Open

---

### KI-03 — Provider availability is unknown for 47 entries
* **Component:** provider system
* **Root cause:** upstream sites change or disappear; this environment cannot execute the WebView
  runtime or reach the providers.
* **Severity:** Medium
* **Blocks release:** no — the app handles provider failure per provider, but users may see empty rows.
* **Fix:** run *Providers → Diagnostics → Check all* on a device; disable dead entries in
  `assets/builtin-zyvor/manifest.json` and rebuild.
* **Status:** Open (25 entries also ship disabled by upstream design)

---

### KI-04 — Installed providers are arbitrary third-party JavaScript
* **Component:** provider sandbox
* **Root cause:** by design — the product is a provider host. The sandbox blocks file access, direct
  network from the WebView and navigation, but a provider can still direct the native HTTP bridge at
  any URL.
* **Severity:** Medium
* **Blocks release:** no
* **Fix:** optional allow-list of provider hosts, or per-provider permission prompts.
* **Status:** Accepted, documented in `SECURITY_AUDIT.md` SEC-04

---

### KI-05 — Language and year filters depend on provider metadata
* **Component:** search filters
* **Root cause:** many provider results carry no language or release-year field. ZYVOR applies those
  filters only when the metadata exists and shows an in-UI note; it does not guess.
* **Severity:** Low
* **Blocks release:** no
* **Fix:** enrich metadata from TMDb where a match is available (partially implemented for synopsis).
* **Status:** Accepted, stated in the UI

---

### KI-06 — The configured TMDB key is still extractable from the APK
* **Component:** title synopsis / extended details
* **Root cause:** a client-side app must send the key it uses. No backend proxy exists.
* **Severity:** Low (the key is a public client identifier, revocable, rate-limited)
* **Blocks release:** no
* **Fix:** proxy TMDB requests through a small server and keep the key server-side.
* **Status:** Accepted, documented in `SECURITY_AUDIT.md` SEC-01

---

### KI-07 — No instrumentation or unit test suite
* **Component:** project-wide
* **Root cause:** the original project shipped none, and this environment cannot run
  `connectedAndroidTest`.
* **Severity:** Low
* **Blocks release:** no
* **Fix:** add unit tests for `SearchQueryParser`/`SearchRanker` and Compose UI tests for navigation.
* **Status:** Open

---

### KI-08 — MOME data is not imported
* **Component:** first-run experience
* **Root cause:** different application ID and sandbox; Android apps cannot read another app's private
  data without a shared signature and an explicit migration path.
* **Severity:** Low
* **Blocks release:** no
* **Fix:** export/import file (JSON of watchlist + history) usable from both apps.
* **Status:** Accepted (documented in `INSTALL.md`)

---

### KI-09 — `versionName` 1.0.1 is the first published build
* **Component:** release metadata
* **Root cause:** v1.0.0 was produced as the upgrade baseline, then one packaging fix (backup rules) and
  the credential/branding fixes landed, so the shipped artefact is 1.0.1.
* **Severity:** None
* **Blocks release:** No
* **Status:** Informational — `release/upgrade-test/ZYVOR-1.0.0.apk` is the baseline, not a release

---

### KI-10 — The launch update prompt needs a published newer build
* **Component:** in-app update check
* **Root cause:** the app compares the installed build with `update.json` on the repository `main`
  branch (or the latest GitHub release). Until a newer manifest entry or release exists, there is no
  update to offer, so the dialog correctly stays hidden.
* **Severity:** Low
* **Blocks release:** No
* **Fix:** publish `update.json` with a higher `versionCode` and a working `apkUrl` (see
  `UPDATE_GUIDE.md` §3), then open the app.
* **Status:** Open — behaviour by design, verified in code only (no device in the build environment).

---

### KI-1.0.9-A — Redesigned screens and provider setup were never rendered
* **Component:** Search, Movies/TV, More, Notifications, Watchlist, Downloads, Playback settings,
  Provider Setup, Provider Manager bulk actions
* **Root cause:** this host has no Android device, emulator or KVM. The APK builds and is signed, but
  no frame was drawn and no tap was executed.
* **Impact:** layout density, three-column poster grids at small widths and the setup screen's
  scrolling are unverified visually.
* **Status:** Open — needs a device smoke test.

### KI-1.0.9-B — INSTALL ALL depends on the remote provider source
* **Component:** Provider Setup / Provider Manager
* **Root cause:** installation downloads module sets from the configured HTTPS source
  (`Zenda-Cross/vega-providers` by default). If GitHub is unreachable, discovery shows the error and
  the screen offers Retry and SKIP FOR NOW; nothing is faked as installed.
* **Impact:** a first launch without network leaves the app on the bundled provider only.
* **Status:** Expected behaviour, documented.

### KI-1.0.9-C — CHECK ALL is sequential and can take minutes
* **Component:** Provider Manager → CHECK ALL
* **Root cause:** each provider test extracts a real catalog, title, episode and stream with a 45 s
  timeout, run one provider at a time to avoid hammering sources inside one WebView runtime.
* **Status:** Open — acceptable for a manual check, not a background task.
