# Architecture

How the app is built and run. What it does and how it looks is in `claude/specification.md`. Each fact lives in only one of the two docs.

This repository is the only source of truth for the app's code, records and documents. The pictures are in the bucket of the Firebase project (see "Bucket"). For how the app looks, it is the design canvas ("Design" in the specification). The app began as a Claude artifact on 2026-12-14 and moved here on 2026-12-22; the artifact was deleted the same day. The design canvas (link in the specification) is a separate Claude artifact and stays.

## Layout
- `site/`: what is published as is. `index.html` is the whole app, with no framework and no dependencies. It asks only its own site and the bucket for anything. Next to it are `fonts/` (Figtree and JetBrains Mono from Google Fonts, Latin letters only, with their licences), `manifest.json` (home-screen app), `cover.png` (1200×630 link preview) and the icons, all drawn from "Icon 6" on the design canvas:
  - `app-icon.png` (512 px, rounded, transparent corners): browser tab and manifest
  - `app-icon-192.png`: the same at 192 px, for the manifest
  - `app-icon-maskable.png` (512 px, full square, art in the central safe zone): Android crops it to its own shape
  - `apple-touch-icon.png` (180 px, full square): iPhone and iPad home screens
- `site/sw.js`: a service worker that keeps what has been seen for offline use. The page comes from the network, or from the cache if that takes over a second; the new version is then saved for the next visit. The app shows the saved collection at once and replaces it when a newer one arrives. Pictures come from its cache first. It keeps every thumbnail that was seen, but only the last 100 display pictures.
- `pictures/`: only pictures that wait to be uploaded, named as in the bucket. Normally it doesn't exist.
- `collection/settings.json`: `noun` ("painters", used in the home title) and `subjects`.
- `collection/artists/<artist>.json`: one file per artist, `{artist: {...}, works: {<work-slug>: {...}}}`.
- `collection/addresses.txt`: every artist and work that has a page, one per line (see "Checks").
- `collection/research/<artist>.json`: the ranked painting lists from the Artist Research procedure. Not published on the site.
- `scripts/build.py`: checks every record, then writes the site to `_site/` and all records joined to `_data/collection.json`. The name of the bucket is in it, once, and it puts the addresses into the page. Standard library only. `--check` only checks, `--add-addresses` also lists new works in `collection/addresses.txt`, and `--preview` builds a site that reads the records from this computer.
- `scripts/publish.py`: uploads pictures and the collection to the bucket. `scripts/check_live.sh`: checks the published site from outside. Only GitHub Actions runs them.
- `firebase.json`, `storage.rules`: settings of Firebase Hosting, and who may read the bucket.
- `infra/`: `setup-artwork-collector.sh`, which the owner runs in Cloud Shell to set up the Firebase project, and the pinned version of the Firebase tools.
- `scripts/fetch_images.py` and `scripts/process_images.py`: download pictures one at a time, and resize them to WebP (needs Pillow). The Add Artwork To Gallery procedure uses them.
- `claude/`: these docs, the history and the procedures. `docs/`: decisions and open work. `design/`: a backup copy of the design canvas; `design/README.md` says how to update and restore it.
- `tests/`: the tests (see "Checks"). Playwright is the only package the project uses, and only here.
- `.github/workflows/publish.yml`: runs all checks on pull requests and on pushes to `main`, and publishes `main` only if they pass. Documents alone never start it. If the build starts to need another folder, add it to `paths`.

Preview: `python3 scripts/build.py --preview && python3 -m http.server -d _site`. New pictures show only after they were uploaded.

## Checks
Nothing is published until all three pass:
- **Records:** `python3 scripts/build.py --check` refuses wrong years, unsafe links, missing pictures and pictures without a licence.
- **Those rules themselves:** `python3 -m unittest discover tests`.
- **The app:** the main paths in a real browser, on a phone and a computer: `python3 scripts/build.py && cd tests && npm ci && npm test`. A computer that has never run them first needs `npx playwright install chromium` in `tests/`.

`collection/addresses.txt` makes sure that no painting disappears and no address changes unnoticed: the check fails when a listed one has no record. After adding artists or works, run `python3 scripts/build.py --add-addresses`. Delete a line only when the owner asked for that removal. Hidden works keep their line.

## Bucket
The web app and the Android app read the same files, without signing in, from `https://firebasestorage.googleapis.com/v0/b/<bucket>/o/<path, URL-encoded>?alt=media`. This address obeys `storage.rules`, so sign-in can be added without moving anything. Single files can be read. Listing and writing are refused.

| Path | What | Caching |
| --- | --- | --- |
| `v1/collection.json` | `{settings, artists: [{id, artist, works: {<slug>: {...}}}]}` | checked each time |
| `pictures/<artist>/<work>/<kind>-<hash>.<ext>` | Pictures. `<hash>` is the first 8 hex digits of the file's SHA-256 | forever, because a changed picture gets a new name |

- **Older apps keep working:** new fields may be added to `v1/`. A change that would break an app in use goes to a new `v2/`, and `v1/` stays.
- **Order:** pictures first, then the collection, and only if every picture it names is in the bucket.
- **Unused pictures** are deleted when the collection is published, once they are 7 days old. The bucket keeps deleted and replaced files for 30 more days.
- **Adding pictures:** push them in `pictures/` on a temporary branch without merging it, run the Publish workflow on `main` with that branch as `pictures_branch`, then delete the branch. Merge the records within 7 days. Never merge pictures into `main`, because Git keeps them forever.
- GitHub signs in to Google without a stored key, and only from `main`.

## Security
`index.html` has a content security policy: only its own script may run, fonts come only from the site itself, and pictures and data only from the bucket. `scripts/build.py` writes the script's hash into the policy, so look at the built `_site`, never at `site/` directly. Anything loaded from another site has to be allowed there first. Text from the records goes through `esc()` and links through `https()`.

## Speed
- **Search** draws the first 48 works at once and more before the reader scrolls to the end, because drawing all of them stuttered on phones. The other grids are drawn whole: an artist has at most about 150 works.

## Records
**`artist`**
- `name`, `sortName` (surname for sorting), `born`, `died` (numbers), `nationality`, `movements` (list)
- `status`: `details` or `browsing` (once thumbnails are in); `factsChecked`: true once researched
- `summary`: `{life, style}`; `links`: `[{label, url}]`, https only
- `cover`: a work's slug. If that work has no picture, the app uses the best-ranked one that has.

**`works.<work-slug>`** (the work id is `<artist>/<work-slug>`)
- `title`, `originalTitle` (only if different), `attribution` (`by` or `attributed`), `rank` (1 = best known)
- `year` (display text) and `sortYear` (number)
- `subject`: one value from `collection/settings.json`
- `status`: `browsing`, `gallery` or `hidden`
- `source`: `{site, pageUrl, imageUrl, licence}`, https only, with an apostrophe written as `%27`. For Creative Commons photos also `credit` (the photographer) and `licenceUrl`, which the viewer shows.
- `thumb`, `display`: `{path, w, h, bytes}`, with the path in the bucket and the real pixel size. The grid needs it. Without `display`, the viewer shows `thumb`.
- `lowRes`: `true` if the best copy found is under 1200 px on the long side, otherwise left out
- Gallery works also: `original` (same shape, the largest file found, unchanged), `medium`, `dimensions`, `location`, and `style` if it differs from the artist's movement
- Optional dates: `addedAt`, `galleryAt`, `hiddenAt`
- Hidden works keep every field except `thumb`, `display`, `original` and `lowRes`.

Slugs are lowercase ASCII with hyphens and never change, because bookmarks use them.

## Pictures
Proportions kept, never cropped, never enlarged.
| Kind | Fits | Format |
| --- | --- | --- |
| `thumb` | 800×800 px (500×500 before 2026-12-26) | WebP, quality 82, sRGB |
| `display` | 2560×2560 px | WebP, quality 88, sRGB |
| `original` | any size | as found: JPEG, PNG or WebP |

Search engines are asked not to list the site (`X-Robots-Tag` in `firebase.json`). That isn't protection.

## Reuse terms
The site and its pictures can be opened by anyone with the address until sign-in is built, so every published picture needs a `source.licence`; the build refuses one without it.
- **Fine:** `Public domain` and `CC0`, as stated on the photo's own page.
- **Fine with credit:** `CC BY` and `CC BY-SA`. Record `credit` and `licenceUrl`.
- **Not without the owner's decision:** anything else, such as non-commercial or no-derivatives licences, and museum or auction sites that state no licence. Keep the record with `licence: "unconfirmed"` and no picture, and look for the same painting on Wikimedia Commons. If the owner decides to publish it anyway, add `approved` (the date) to `source`. The owner did so on 2026-12-22 for the 79 pictures the app already had; that covers only those thumbnails at their present size, not new works or larger pictures. The build refuses those.

## Page addresses
`#artists`, `#artist--john-martin`, `#artist--john-martin--gallery`, `#artist--john-martin--hidden`, `#work--john-martin--the-deluge`, `#gallery`, `#timeline`, `#timeline--john-martin`. The older `#/artist/john-martin` form is rewritten.
