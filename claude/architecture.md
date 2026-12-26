# Architecture

How the app is built and run. What it does and how it looks is in `claude/specification.md`. Each fact lives in only one of the two docs.

This repository is the only source of truth for the app's code, records, pictures and documents. For how the app looks, it is the design canvas ("Design" in the specification). The app began as a Claude artifact on 2026-12-14 and moved here on 2026-12-22; the artifact was deleted the same day. The design canvas (link in the specification) is a separate Claude artifact and stays.

## Layout
- `site/`: what is published as is. `index.html` is the whole app, with no framework and no dependencies, and asks nothing of any other site. Next to it are `images/`, `fonts/` (Figtree and JetBrains Mono from Google Fonts, Latin letters only, with their licences), `manifest.json` (home-screen app), `cover.png` (1200×630 link preview) and the icons, all drawn from "Icon 6" on the design canvas:
  - `app-icon.png` (512 px, rounded, transparent corners): browser tab and manifest
  - `app-icon-192.png`: the same at 192 px, for the manifest
  - `app-icon-maskable.png` (512 px, full square, art in the central safe zone): Android crops it to its own shape
  - `apple-touch-icon.png` (180 px, full square): iPhone and iPad home screens
- `site/sw.js`: a service worker that keeps what has been seen for offline use. The page comes from the network, or from the cache if that takes over a second; the new version is then saved for the next visit. The app shows the saved collection at once and replaces it when a newer one arrives. Pictures come from its cache first, so if a picture is replaced under the same name, raise the version in `CACHE`.
- `site/images/<artist>/<work>/thumb.webp` and `display.webp`: the pictures.
- `collection/settings.json`: `noun` ("painters", used in the home title) and `subjects`.
- `collection/artists/<artist>.json`: one file per artist, `{artist: {...}, works: {<work-slug>: {...}}}`.
- `collection/addresses.txt`: every artist and work that has a page, one per line (see "Checks").
- `collection/research/<artist>.json`: the ranked painting lists from the Artist Research procedure. Not published on the site.
- `scripts/build.py`: checks every record and picture, then writes `_site/` with all records joined into `data/collection.json`. Standard library only. `--check` only checks, and `--add-addresses` also lists new works in `collection/addresses.txt`.
- `scripts/fetch_images.py` and `scripts/process_images.py`: download pictures one at a time, and resize them to WebP (needs Pillow). The Add Artwork To Gallery procedure uses them.
- `claude/`: these docs, the history and the procedures. `docs/`: decisions and open work. `design/`: a backup copy of the design canvas; `design/README.md` says how to update and restore it.
- `tests/`: the tests (see "Checks"). Playwright is the only package the project uses, and only here.
- `android/`: the Android app, in Kotlin and Jetpack Compose (see "Android app").
- `.github/workflows/android.yml`: builds and tests the Android app when `android/` or the workflow itself changes. Never rename it: the version numbers come from its run number.
- `.github/workflows/pages.yml`: runs all checks on pull requests and on pushes to `main`, and publishes `main` only if they pass. It runs only when `site/`, `collection/`, `scripts/`, `tests/` or the workflow itself changes, so documents alone never start a build. If the build starts to need another folder, add it to both `paths` lists there.

Preview: `python3 scripts/build.py && python3 -m http.server -d _site`.

## Checks
Nothing is published until all three pass:
- **Records:** `python3 scripts/build.py --check` refuses wrong years, unsafe links, missing pictures and pictures without a licence.
- **Those rules themselves:** `python3 -m unittest discover tests`.
- **The app:** the main paths in a real browser, on a phone and a computer: `python3 scripts/build.py && cd tests && npm ci && npm test`. A computer that has never run them first needs `npx playwright install chromium` in `tests/`.

`collection/addresses.txt` makes sure that no painting disappears and no address changes unnoticed: the check fails when a listed one has no record. After adding artists or works, run `python3 scripts/build.py --add-addresses`. Delete a line only when the owner asked for that removal. Hidden works keep their line.

## Android app
- **Data:** it reads the same `collection.json` and pictures as the web app, over plain HTTPS and without the Firebase SDK. All addresses come from `data/Place.kt`: until the bucket's name is entered in `BUCKET`, it reads from the website.
- **Storage:** the last collection and up to 2 GB of pictures, in the app's own files, because Android may empty its cache folder. Nothing is backed up: it is all a copy.
- **Code:** `data/` has the records and the rules, with no Android in them. `ui/` has one file per page, `Theme.kt` with the design's colors and type, and `Parts.kt` with what the pages share. All texts are in `res/values/strings.xml`.
- **Package name:** `sk.sukupcak.artworkcollector`. It and the signing key are permanent. The key and its password are only in Secret Manager, as `android-release-keystore` and `android-release-keystore-password`, and the owner keeps a backup.
- **Zooming** uses the Telephoto library, which reads only the visible part of a huge picture.
- **Checks:** `cd android && ./gradlew testDebugUnitTest lintRelease assembleRelease`. The tests walk through every page with the real collection. `./gradlew recordRoborazziDebug` also saves pictures of the pages in `app/build/shots/`, to compare with the design. GitHub then opens the release build on an emulated new phone, old phone and tablet (`check-on-device.sh`) and keeps pictures of its pages for each run.
- **Licences:** the fonts' are next to `android/app`. The icons are Google's Material Symbols, under the Apache License 2.0.

## Security
`index.html` has a content security policy: only its own script may run, and pictures, fonts and data come only from the site itself. `scripts/build.py` writes the script's hash into the policy, so look at the built `_site`, never at `site/` directly. Anything loaded from another site has to be allowed there first. Text from the records goes through `esc()` and links through `https()`.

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
- `thumb`: `{path, w, h}`, with `path` as `<artist>/<work-slug>/thumb.webp`. The grid needs the pixel size.
- Gallery works also: `display` (same shape), `medium`, `dimensions`, `location`, and `style` if it differs from the artist's movement
- Optional dates: `addedAt`, `galleryAt`, `hiddenAt`
- Hidden works keep every field except `thumb` and `display`.

Slugs are lowercase ASCII with hyphens and never change, because bookmarks use them.

## Pictures
- WebP, proportions kept, never cropped. Thumbnails fit 500×500 px, display pictures 2000×2000 px. Full-size originals aren't stored; the source link opens them.
- GitHub Pages limits a site to 1 GB. Thumbnails are about 40 kB, display pictures 400–800 kB. The 732 thumbnails take 29 MB (2026-12-22). The build fails above the limit. Git also keeps deleted pictures in its history, so don't commit pictures that may not stay.

## Reuse terms
The site and this repository are public, so every published picture needs a `source.licence`; the build refuses one without it.
- **Fine:** `Public domain` and `CC0`, as stated on the photo's own page.
- **Fine with credit:** `CC BY` and `CC BY-SA`. Record `credit` and `licenceUrl`.
- **Not without the owner's decision:** anything else, such as non-commercial or no-derivatives licences, and museum or auction sites that state no licence. Keep the record with `licence: "unconfirmed"` and no picture, and look for the same painting on Wikimedia Commons. If the owner decides to publish it anyway, add `approved` (the date) to `source`. The owner did so on 2026-12-22 for the 79 pictures the app already had; that covers only those thumbnails, not new works or Gallery pictures.

## Page addresses
`#artists`, `#artist--john-martin`, `#artist--john-martin--gallery`, `#artist--john-martin--hidden`, `#work--john-martin--the-deluge`, `#gallery`, `#timeline`, `#timeline--john-martin`. The older `#/artist/john-martin` form is rewritten.
