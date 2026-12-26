# Add Artwork To Gallery

This procedure does two jobs:
- **Browsing import:** thumbnails for the works in `collection/research/<artist>.json` that aren't in the app yet.
- **Moving works to Gallery:** the owner pastes a request copied from the app. Fetch high-resolution images, fill in the full details and set each work's status to `gallery`.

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
   - **Wikimedia Commons:** ask the imageinfo API (`action=query&prop=imageinfo&iiprop=url|size|mime|extmetadata&iiurlwidth=<width>`) and fetch its `thumburl`, never `url`: original files answer 429. Wikimedia only serves standard widths, such as 330, 500 and 960. Use 960 px for thumbnails (500 if the original is small), and the largest standard width up to about 2000 px for Gallery. `extmetadata` gives the licence (`LicenseShortName`, `LicenseUrl`) and photographer (`Artist`, `Credit`).
   - **Museums:** the page's download link or its IIIF link (`.../full/2000,/0/default.jpg`), if the page states an open licence. The Belvedere, VMFA, the Huntington, MFA Boston, the Louvre and Christie's refuse scripts; look for a Commons copy instead.
2. **List the batch** in `items.json` in a scratch folder: `[{"id": "john-martin/the-deluge", "url": "https://..."}]`. Up to 100 thumbnails or 25 Gallery images per run.
3. **Fetch:** `python3 -I scripts/fetch_images.py items.json <new_empty_dir>`, outside the repository. Deal with anything in `failed.json`: try later, use another host, or leave it out.
4. **Resize:** `python3 -I scripts/process_images.py <dir> <out_dir> thumb` (or `display`).
5. **Look at the results** in contact sheets of about 20. Catch frames, walls, white margins, dark edge strips, black-and-white photos, cropped paintings and wrong paintings. Trim frames and margins off the photo, never the painting itself.
6. **Upload** the pictures: name them as under "Bucket" in `claude/architecture.md` and follow "Adding pictures" there.
7. **Write the records** in `collection/artists/<artist>.json`, following "Records" in `claude/architecture.md`. Use the original file's link as `imageUrl` even when you fetched a resized copy.
   - **Browsing:** all the light details, `status: "browsing"`, `source` with its licence, `thumb` and `addedAt`. Set the artist's `status` to `browsing` and `cover` to the rank 1 work, unless the owner picked another.
   - **Gallery:** research medium, dimensions and location. Add them with `display`, `status: "gallery"` and `galleryAt`, and update `source` if the picture came from elsewhere.
8. **Update** the Artists table and the totals in `claude/specification.md`, and add works left out or doubtful to `claude/history.md`. The first Gallery works fill screens that were empty: check that the design canvas still matches ("Design" in the specification).
9. **Publish:** `python3 scripts/build.py --add-addresses` (it also checks everything), commit, push to `main`, and check that the publishing run succeeded.
10. **Report** how many works were added or moved, failures and substitutes, and works with only a small image (under about 1000 px).
