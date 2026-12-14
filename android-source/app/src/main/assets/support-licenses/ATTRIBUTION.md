# Third-party animation assets

ZYVOR uses four animated emoji files from **Noto Animated Emoji** (dotLottie build by
[quarrel/noto-emoji-dotlottie](https://github.com/quarrel/noto-emoji-dotlottie)):

| File in ZYVOR | Source file | Emoji |
| --- | --- | --- |
| `res/raw/support_pleading.json` | `noto-anim-lottie.json/1f97a.json` | Pleading face |
| `res/raw/support_crying.json` | `noto-anim-lottie.json/1f622.json` | Crying face |
| `res/raw/support_teary.json` | `noto-anim-lottie.json/1f62d.json` | Loudly crying face |
| `res/raw/support_grateful.json` | `noto-anim-lottie.json/1f625.json` | Sad but relieved face |

The artwork is licensed under **CC BY 4.0**. The full license notice that ships with the
source project is kept at `app/src/main/assets/support-licenses/NOTO-EMOJI-LICENSE.txt`.

The animations are unmodified Lottie JSON files, bundled inside the APK so the Donate screen
works fully offline. No external URL is loaded at runtime.

No assets from Telemoji were bundled: that repository does not publish a license file, so its
Telegram sticker animations cannot be redistributed inside ZYVOR.
