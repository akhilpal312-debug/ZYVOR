# ZYVOR TV — Asset Inventory & Mapping

Source of truth: the Google Drive folder **“assets tv”**
(`1p22ICvS9aDO-riP_HNhpsZuHxbJnK18R`), inspected on 2026-12-03.

## 1. What the folder actually contained

| File in Drive | Type / size | MD5 (Drive) | Local copy |
|---|---|---|---|
| `file_000000002584820b964cec7028c533d9.png` | PNG, 1672 × 941, 2,146,526 B | `6ca564579f95e4d6e677c4dbf34f361c` | `_incoming/tv/tv_logo.png` |
| `hailuo-03_ZYVOR_Cinematic_Logo_Animation_…-0.mp4` | MP4, 6.583 s, 3,986,502 B | `17321c45fac3103de60fd304b4d08356` | `_incoming/tv/tv_splash.mp4` |

Both files downloaded and verified byte-for-byte against the Drive MD5 checksums.

**There were no other files.** The folder contained **no** logo file, **no** banner, **no**
launcher icon, **no** per-screen mockups and **no** font or colour specification.

### What the PNG actually is

The PNG is **not** the logo — it is a **TV home-screen UI reference mockup** (16:9, 1672 × 941)
showing a left rail (Home, Movies, TV Shows, Web Series, Anime, Search, Downloads, Watchlist,
History, Settings), a hero banner (John Wick), a Continue Watching row and Trending / Popular
rows, all in a silver-on-black “glass” style. It was used as the **design reference** for
`TvHomeScreen`, `TvSidebar` and the TV design system (`TvColors`, `TvText`, `TvFocusCard`).

Because there was no separate logo artwork, the ZYVOR mark used by the TV app is taken from the
ZYVOR identity already present in this repository — **nothing was redrawn and no substitute
artwork was invented**.

## 2. Mapping of every supplied asset

| Supplied asset | Destination in `android-source/tv` | How it is used |
|---|---|---|
| `tv_splash.mp4` (copy of the Drive MP4) | `src/main/res/raw/tv_intro.mp4` | Launch splash video, played **once** per launch, muted, `RESIZE_MODE_FIT` on black (no crop, no stretch), no controls. |
| `tv_logo.png` (the UI reference mockup) | design reference only — **not shipped** | Drives the layout, rail order, silver palette and card treatment of the TV UI. |
| ZYVOR mark from the existing brand assets | `src/main/res/drawable-nodpi/tv_logo_lockup.png` (800 × 184) | Static ZYVOR lockup: used as the splash fallback image and the rail logo. |
| same | `src/main/res/drawable-nodpi/tv_mark.png` | Compact mark where a square badge is needed. |
| same | `src/main/res/drawable-nodpi/tv_banner.png` (320 × 180) | Android TV launcher banner (`android:banner`), required by the leanback launcher. |
| same | `src/main/res/mipmap-xxxhdpi/ic_launcher.png`, `ic_launcher_round.png` | Launcher icon for the TV package. |

All derived images are **crops / re-compositions of existing ZYVOR artwork**, produced with
`_tools/tvgen/Crop.java` (JDK `ImageIO`). No image was upscaled, filtered or generated from
scratch, and the aspect ratio of every crop was preserved.

## 3. Media details of the splash video

- Container MP4, duration **6.583 s** (timescale 96,000), video track `avc1`, audio track `soun`.
- The audio track is present but the splash player is **muted** by design (no sound on launch).
- The TV splash player ignores the clip's aspect ratio only in the sense that it letterboxes:
  `AspectRatioFrameLayout.RESIZE_MODE_FIT` guarantees the full frame is visible.

## 4. Assets that had to be substituted

**None.** Every image shipped in the TV app comes from the supplied reference or from the
existing ZYVOR brand set in this repository. If the brand owner supplies a dedicated TV logo,
banner or icon later, replace the five files listed in section 2 and no code changes are needed.
