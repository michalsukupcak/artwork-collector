# Architecture

How the app is built and run. What it does and how it looks is in `claude/specification.md`. Each fact lives in only one of the two docs.

It began on 2026-12-14 as a Claude artifact with a database and uploads, and moved here on 2026-12-22. This repository is now the only source of truth. The old artifact is a frozen copy: never update or delete it.

## Layout
- `site/`: what is published as is. `index.html` is the whole app, with no framework and no dependencies except Google Fonts. Next to it are the icons, `cover.png` (link preview), `manifest.json` (home-screen app) and `images/`.
- `site/sw.js`: a service worker that keeps what has been seen for offline use. The page and the collection come from the network first. Pictures come from its cache first, so if a picture is replaced under the same name, raise the version in `CACHE`.
- `site/images/<artist>/<work>/thumb.webp` and `display.webp`: the pictures.
- `collection/settings.json`: `noun` ("painters", used in the home title) and `subjects`.
- `collection/artists/<artist>.json`: one file per artist, `{artist: {...}, works: {<work-slug>: {...}}}`.
- `collection/research/<artist>.json`: the ranked painting lists from the Artist Research procedure. Not published on the site.
- `scripts/build.py`: checks every record and picture, then writes `_site/` with all records joined into `data/collection.json`. Standard library only. `--check` only checks.
- `.github/workflows/pages.yml`: checks pull requests, and publishes every push to `main`.

Preview: `python3 scripts/build.py && python3 -m http.server -d _site`.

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
- `source`: `{site, pageUrl, imageUrl, licence}`, https only. For Creative Commons photos also `credit` (the photographer) and `licenceUrl`, which the viewer shows.
- `thumb`: `{path, w, h}`, with `path` as `<artist>/<work-slug>/thumb.webp`. The grid needs the pixel size.
- Gallery works also: `display` (same shape), `medium`, `dimensions`, `location`, and `style` if it differs from the artist's movement
- Optional dates: `addedAt`, `galleryAt`, `hiddenAt`
- Hidden works keep every field except `thumb` and `display`.

Slugs are lowercase ASCII with hyphens and never change, because bookmarks use them.

## Pictures
- WebP, proportions kept, never cropped. Thumbnails fit 500×500 px, display pictures 2000×2000 px. Full-size originals aren't stored; the source link opens them.
- GitHub Pages limits a site to 1 GB. Thumbnails are about 40 kB, display pictures 400–800 kB. The build fails above the limit. Git also keeps deleted pictures in its history, so don't commit pictures that may not stay.

## Reuse terms
The site and this repository are public, so every published picture needs a `source.licence`; the build refuses one without it.
- **Fine:** `Public domain` and `CC0`, as stated on the photo's own page.
- **Fine with credit:** `CC BY` and `CC BY-SA`. Record `credit` and `licenceUrl`.
- **Not without the owner's decision:** anything else, such as non-commercial or no-derivatives licences, and museum or auction sites that state no licence. Keep the record with `licence: "unconfirmed"` and no picture, and look for the same painting on Wikimedia Commons. If the owner decides to publish it anyway, add `approved` (the date) to `source`. The owner did so on 2026-12-22 for the 79 pictures the app already had; that covers only those thumbnails, not new works or Gallery pictures.

## Android app
`android/` is a native app in Kotlin and Jetpack Compose. It shows no web page: it reads `data/collection.json` and the pictures from the live site and draws its own screens. New works therefore appear without a new version of the app.
- The app has its own copy of the site's behaviour. When you change a record field, a sort order, the request text or a page on the site, change the app too: fields in `data/Models.kt`; search, sorting, timelines and request text in `data/ArtCollection.kt`; screens in `ui/`. Fields the app doesn't know are ignored.
- It keeps the last collection file, and up to 512 MB of pictures, on the device for use offline. It checks for changes when it opens and after an hour in the background. On an unmetered network it downloads every thumbnail.
- The site's address is `SITE` in `data/Models.kt`.
- `./gradlew testDebugUnitTest` checks the logic and walks through every screen, using this repository's own records and thumbnails. `./gradlew recordRoborazziDebug` also saves pictures of the screens in `android/app/build/shots/`.
- `.github/workflows/android.yml` tests, lints and builds it and keeps an unsigned APK. Raise `versionCode` and `versionName` in `android/app/build.gradle.kts` for every new version.
- The signing key is not in this repository. The owner's project files hold it (`android-signing/`), and the signed APKs (`android/`). Sign with `zipalign -f -p 4` and then `apksigner sign`. An update only installs over the old version if it has the same key.
- The typeface is Figtree, under the licence in `android/FIGTREE-OFL.txt`.

## Page addresses
`#artists`, `#artist--john-martin`, `#artist--john-martin--gallery`, `#artist--john-martin--hidden`, `#work--john-martin--the-deluge`, `#gallery`, `#timeline`, `#timeline--john-martin`. The older `#/artist/john-martin` form is rewritten.
