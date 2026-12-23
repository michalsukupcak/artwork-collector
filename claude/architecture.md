# Architecture

How the app is built and run. What it does and how it looks is in `claude/specification.md`. Each fact lives in only one of the two docs.

This repository is the only source of truth for the app's code, records, pictures and documents. For how the app looks, it is the design canvas ("Design" in the specification). The app began as a Claude artifact on 2026-12-14 and moved here on 2026-12-22; the artifact was deleted the same day. The design canvas (link in the specification) is a separate Claude artifact and stays.

## Layout
- `site/`: what is published as is. `index.html` is the whole app, with no framework and no dependencies except Google Fonts. Next to it are `images/`, `manifest.json` (home-screen app), `cover.png` (1200×630 link preview) and the icons, all drawn from "Icon 6" on the design canvas:
  - `app-icon.png` (512 px, rounded, transparent corners): browser tab and manifest
  - `app-icon-192.png`: the same at 192 px, for the manifest
  - `app-icon-maskable.png` (512 px, full square, art in the central safe zone): Android crops it to its own shape
  - `apple-touch-icon.png` (180 px, full square): iPhone and iPad home screens
- `site/sw.js`: a service worker that keeps what has been seen for offline use. The page and the collection come from the network first. Pictures come from its cache first, so if a picture is replaced under the same name, raise the version in `CACHE`.
- `site/images/<artist>/<work>/thumb.webp` and `display.webp`: the pictures.
- `collection/settings.json`: `noun` ("painters", used in the home title) and `subjects`.
- `collection/artists/<artist>.json`: one file per artist, `{artist: {...}, works: {<work-slug>: {...}}}`.
- `collection/research/<artist>.json`: the ranked painting lists from the Artist Research procedure. Not published on the site.
- `scripts/build.py`: checks every record and picture, then writes `_site/` with all records joined into `data/collection.json`. Standard library only. `--check` only checks.
- `scripts/fetch_images.py` and `scripts/process_images.py`: download pictures one at a time, and resize them to WebP (needs Pillow). The Add Artwork To Gallery procedure uses them.
- `claude/`: these docs, the history and the procedures.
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
- GitHub Pages limits a site to 1 GB. Thumbnails are about 40 kB, display pictures 400–800 kB. The 732 thumbnails take 29 MB (2026-12-22). The build fails above the limit. Git also keeps deleted pictures in its history, so don't commit pictures that may not stay.

## Reuse terms
The site and this repository are public, so every published picture needs a `source.licence`; the build refuses one without it.
- **Fine:** `Public domain` and `CC0`, as stated on the photo's own page.
- **Fine with credit:** `CC BY` and `CC BY-SA`. Record `credit` and `licenceUrl`.
- **Not without the owner's decision:** anything else, such as non-commercial or no-derivatives licences, and museum or auction sites that state no licence. Keep the record with `licence: "unconfirmed"` and no picture, and look for the same painting on Wikimedia Commons. If the owner decides to publish it anyway, add `approved` (the date) to `source`. The owner did so on 2026-12-22 for the 79 pictures the app already had; that covers only those thumbnails, not new works or Gallery pictures.

## Page addresses
`#artists`, `#artist--john-martin`, `#artist--john-martin--gallery`, `#artist--john-martin--hidden`, `#work--john-martin--the-deluge`, `#gallery`, `#timeline`, `#timeline--john-martin`. The older `#/artist/john-martin` form is rewritten.
