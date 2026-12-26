# Add Artwork To Gallery

This procedure does two jobs:
- **Browsing import:** pictures for the works in `collection/research/<artist>.json` that aren't in the app yet: the best copy found, at up to 2560 px.
- **Moving works to Gallery:** the owner pastes a request copied from the app. Find the largest file there is of each painting, keep it unchanged, fill in the full details and set each work's status to `gallery`.

Read `claude/specification.md` and `claude/architecture.md` first. If they disagree with this procedure, those two docs win.

## Rules
- **Only download images for artists the owner has started.**
- **Only publish photos whose reuse terms are confirmed.** The rules are under "Reuse terms" in `claude/architecture.md`.
- **Hidden works stay hidden.** Un-hiding and hide requests follow `claude/procedures/hide-artwork.md`.
- **Say what you'll download before starting:** how many images, from which sites and roughly how large. The owner's request is the go-ahead. Ask again before using a new site or a much larger batch.
- **Fetch politely:** one request at a time, and wait out `Retry-After` on 429 or 503. If a site keeps refusing, get the same photograph from another host. A reset connection usually comes from the workspace's own network, so try again later. A host the workspace doesn't allow has to be allowed by the owner first.
- **Never ask the owner to save files.** Leave out and report a work you can't fetch.

## The app's Gallery request
```
Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)
- john-martin/the-deluge | The Deluge (1834)
```
Each work id is the part between `- ` and ` | `. Check that each exists in `collection/artists/<artist>.json` with `status: "browsing"`. Report any that are missing, already in Gallery or hidden, and go on with the rest.

## Steps
1. **Find the image URLs.**
   - **Wikimedia Commons:** ask the imageinfo API (`action=query&prop=imageinfo&iiprop=url|size|mime|extmetadata&iiurlwidth=<width>`) and fetch resized copies from thumb.wikimedia.org (its `thumburl`). `extmetadata` gives the licence (`LicenseShortName`, `LicenseUrl`) and photographer (`Artist`, `Credit`).
     - Only the widths 330, 500, 960, 1280, 1920 and 3840 are served. Take the smallest that gives 2560 px on the long side or the whole photo, whichever is less. A width above the photo's own also works, but enlarges it: put the photo's real `[width, height]` in the item's `size`, and the script undoes that.
     - Originals (`url`) answer 429 with a wait of about 10 minutes. Fetch them only for Gallery works, a few at a time.
     - Look for a bigger copy: the same painting is often on Commons more than once. Search the painter's name with `fileres:>850`, and compare the pictures, not just the titles.
   - **Museums:** the page's download link or its IIIF link (`.../full/2560,/0/default.jpg`, or `.../full/full/0/default.jpg` for Gallery), if the page states an open licence. The Belvedere, VMFA, the Huntington, MFA Boston, the Louvre and Christie's refuse scripts; look for a Commons copy instead.
2. **List the batch** in `items.json` in a scratch folder: `[{"id": "john-martin/the-deluge", "url": "https://..."}]`. Up to 100 Browsing or 25 Gallery images per run.
   - **Gallery:** compare every copy you can find (Commons, the museum that owns the painting, Google Arts & Culture scans on Commons) and list the one with the most pixels that is also faithful and whole. Use the original file, not a resized copy.
3. **Fetch:** `python3 -I scripts/fetch_images.py items.json <new_empty_dir>`, outside the repository. Deal with anything in `failed.json`: try later, use another host, or leave it out.
4. **Make the pictures:** `python3 -I scripts/process_images.py <dir> <out_dir> browsing` (or `gallery`, which also keeps the fetched file as `original`). It writes the pictures, and the picture fields of each record in `records/<artist>.json`.
5. **Look at the results** in contact sheets of about 20. Catch frames, walls, white margins, dark edge strips, black-and-white photos, cropped paintings and wrong paintings. Trim frames and margins off the photo, never the painting itself: add `trim` to the item in `manifest.json` (see the script) and run step 4 again.
6. **Copy** the pictures to `pictures/<artist>/<work-slug>/` in the project's shared folder, and the record fields to `pictures/records/`. Never commit pictures while the repository is public. The shared folder adds a signed Content Credentials tag to every picture, which changes the file but not the picture. So take each file's name (hash) and `bytes` from the copy in the shared folder, and leave the tag in. How they get from there into the Firebase bucket is in `firebase/data-layout.md` in the same folder, until that moves into `claude/architecture.md`.
7. **Write the records** in `collection/artists/<artist>.json`, following "Records" in `claude/architecture.md`. Use the original file's link as `imageUrl` even when you fetched a resized copy.
   - **Browsing:** all the light details, `status: "browsing"`, `source` with its licence, `thumb`, `display`, `lowRes` if set, and `addedAt`. Set the artist's `status` to `browsing` and `cover` to the rank 1 work, unless the owner picked another.
   - **Gallery:** research medium, dimensions and location. Add them with `original`, the new `display` and `thumb`, `status: "gallery"` and `galleryAt`, and update `source` if the picture came from elsewhere.
8. **Update** the Artists table and the totals in `claude/specification.md`, and add works left out or doubtful to `claude/history.md`. The first Gallery works fill screens that were empty: check that the design canvas still matches ("Design" in the specification).
9. **Publish:** `python3 scripts/build.py --add-addresses` (it also checks everything), commit, push to `main`, and check that the publishing run succeeded.
10. **Report** how many works were added or moved, failures and substitutes, and works marked `lowRes`, whose best copy is under 1200 px on the long side.
