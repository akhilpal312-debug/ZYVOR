# ZYVOR bundled avatar avatars & licenses

ZYVOR 1.0.14 ships 120 profile avatars inside the APK (`android-source/app/src/main/assets/avatars`).
The gallery reads them from local assets, so browsing, selection and profile screens render
offline with no third-party API call.

## Sources

| Category (app label) | DiceBear style | Artist | License | Files |
| --- | --- | --- | --- | --- |
| DiceBear · Notionists | `notionists` | Zoish — <https://bio.link/heyzoish> | CC0 1.0 | `db-01.png` … `db-40.png` |
| Open Peeps | `open-peeps` | Pablo Stanley — <https://openpeeps.com> | CC0 1.0 | `op-01.png` … `op-40.png` |
| Lorelei | `lorelei` | Lisa Wischofsky — <https://www.instagram.com/lischi_art/> | CC0 1.0 | `lr-01.png` … `lr-40.png` |

- DiceBear style reference: <https://www.dicebear.com/styles/>
- Open Peeps: <https://www.dicebear.com/styles/open-peeps/>
- Lorelei: <https://www.dicebear.com/styles/lorelei/>
- License index: <https://www.dicebear.com/licenses/> (all three styles are listed under CC0 1.0)
- Renderer: DiceBear, MIT — <https://github.com/dicebear/dicebear>

CC0 1.0 is a public-domain dedication: attribution is not required and commercial use is
allowed. The artists are credited here, in `assets/avatars/LICENSE.txt` and in the avatar
gallery footer anyway.

No copyrighted film characters, studio artwork or celebrity likenesses are bundled.

## Regenerating or extending the gallery

`manifest.json` lists every avatar with its style, human label, background colour and the exact
DiceBear seed that produced it:

```bash
curl -o op-01.png \
  "https://api.dicebear.com/9.x/open-peeps/png?seed=zara-yadav1&size=256&backgroundColor=c0aede"
```

The API is only used when the art is (re)generated at build time; the app itself never calls it.
Adding entries to `manifest.json` (and the matching PNG) is enough for the gallery to pick them up.
