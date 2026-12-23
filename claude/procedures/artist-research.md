# Artist Research

Follow this when the owner asks to add or research an artist for the Artwork Collector app, or asks for more works by an artist who is already in it. On a first run it produces two things:
1. the artist's profile
2. a ranked list of paintings for Browsing

This procedure downloads no images. Downloading is `claude/procedures/add-artwork-to-gallery.md`.

## Before starting
- Read the project docs `claude/specification.md` (rules, subjects, the Artists table) and `claude/architecture.md` (record fields, reuse terms). If they disagree with this procedure, those two docs win.
- **Profile-only vs. full research.** Any artist on the list may get a profile. The painting list is made only for artists the owner has explicitly started. The Artists table in the Specification shows who has been started. `claude/history.md` lists loose ends per artist.
- **First run or re-run?** Look for `collection/artists/<slug>.json` and read every work in it, whatever its status.
  - **No works yet:** a first run. Do Part 1 and Part 2, then Output.
  - **The artist already has works:** a re-run. Leave the profile as it is, unless the owner asks for it to be redone, and do Part 3 instead.

## Part 1: Profile
1. **Check the facts.** Confirm birth and death years, nationality and movements in at least two reputable sources: museum biographies (Tate, National Gallery, the Met, national museums), Art UK, Britannica, and Wikipedia in English and in the artist's own language. If sources disagree, pick the best-supported answer and tell the owner about the disagreement.
2. **Movements.** One to three, using standard names, e.g. Romanticism, Düsseldorf School, Hudson River School, Biedermeier, New Objectivity.
3. **Summary.** Two short paragraphs of about 80–120 words each, written entirely in your own words with no copied sentences.
   - Life: birthplace, training, where they worked, key events.
   - Style: subjects, technique, influences, reputation.
4. **Links.** Two to four "read more" links: Wikipedia, a museum biography, and the artist's Art UK or WikiArt page.
5. **Slug.** Lowercase ASCII with hyphens, based on the common name: `john-martin`, `julius-sergius-von-klever`. Artists already in `collection/artists/` keep the slug they have (e.g. `j-m-w-turner`).

## Part 2: Painting list (at most 100)
The goal is the good work, not everything: the artist's most popular, best-known paintings. When the artist's well-regarded work is smaller than 100 paintings, list fewer; never add weak works to reach 100.

**Include:**
- paintings in oil, tempera and similar media
- every version of a subject, as separate entries
- works "attributed to" the artist, marked `attributed`

**Exclude:**
- watercolours, prints and drawings, for every artist
- sketches and studies, unless they are famous in their own right
- detail crops and copies
- works labelled "follower of", "circle of", "style of" or "after"
- photos of frames or gallery walls

**How to rank.** Combine these signals:
- works named in museum and encyclopedia biographies
- works held by major museums, especially those in their highlights
- Wikipedia's list of works and articles about individual paintings
- WikiArt's popularity order (featured, most viewed)
- how often a work appears in exhibitions, art-history writing and reputable reproductions

The top 10–20 should be the works every biography mentions.

**Where to look:**
- Wikimedia Commons: the category "Paintings by <artist>", its subcategories, and the main "<artist>" category.
- WikiArt's artist page. It repeats auction titles without "attributed to", so check the lot page for the attribution.
- Art UK, for works in UK collections.
- Museum collection searches.
- Wikipedia's list of works.

Use WebSearch and WebFetch for text pages. The workspace reaches only the hosts the owner has allowed; ask for others when needed. Read pages WebFetch can't, such as Commons category listings, with curl or Python. Send a User-Agent that names the app and a contact URL, make one request at a time and honour `Retry-After`: Wikimedia may answer 429 when the workspace has been busy. To list Commons files:
`https://commons.wikimedia.org/w/api.php?action=query&list=categorymembers&cmtitle=Category:Paintings_by_John_Martin&cmtype=file|subcat&cmlimit=500&format=json`

**Fields for each painting:**
- `id`: `artist-slug/title-slug`, unique. If two works share a title, add the year: `belshazzars-feast-1820`.
- `title`: the usual English title.
- `originalTitle`: only if it differs. Use the artist's language, in its original script (e.g. Cyrillic for Klever), and take it from museum records where possible.
- `year`: display text ("1851–53", "c. 1820", "unknown") plus `sortYear`, a whole number (the middle of a range, or the best estimate).
- `subject`: one subject from the Specification's list (also `subjects` in `collection/settings.json`), lowercase, e.g. `biblical/apocalyptic`. If none fits, propose a new subject to the owner; don't invent one quietly.
- `attribution`: `by` or `attributed`.
- `rank`: 1 is the most renowned.
- `image`: the best copy found, as {site, pageUrl, imageUrl, width, height, licence}. Prefer copies whose licence allows a public site ("Reuse terms" in `claude/architecture.md`). Prefer the largest faithful copy. If it is under 1500 px, add a second candidate. Art UK copies on Commons are often only about 800 px. Record the original file's link as `imageUrl` even where only resized copies can be fetched: the app links to it, and the Add Artwork To Gallery procedure fetches a resized copy.

**Remove duplicates.** The same painting often appears under several file names. Keep one entry, with the best image.

## Part 3: More works (re-run, up to 50)
1. **Collect what's already known:** every work in the app, whatever its status (`browsing`, `gallery` or `hidden`), plus `collection/research/<slug>.json`, which may also list works chosen earlier that never reached the app.
2. **Find the next best-known paintings** with Part 2's inclusion rules, ranking signals and sources, and pick up to 50 that are not already known. Compare by English and original title, year and source page, because one painting often appears under several names.
3. **Hidden works are never added again,** and neither is another photograph or copy of one. A separate version of the same subject is a different painting and may be added.
4. **Fewer is fine.** If fewer than 50 well-regarded paintings remain, list only those. If none remain, tell the owner and stop.
5. **Ranks continue** after the highest rank in the app: 101, 102 and so on.
6. **Output:**
   - Add the new works to the `works` list in `collection/research/<slug>.json`, each with `batch` (2, 3, …) and `addedOn` (today's date).
   - Leave the artist record in the app unchanged.
   - Report how many works were found, the top 15 new titles and anything uncertain.
   - Ask the owner before passing only the new works to `claude/procedures/add-artwork-to-gallery.md`.

## Output
1. Write `collection/research/<artist-slug>.json`, in the form `{artist: {...}, works: [...]}`.
2. Write `collection/artists/<artist-slug>.json` with `artist` (fields under "Records" in `claude/architecture.md`, `factsChecked: true`, `status: "details"`, no `cover`) and empty `works`. For an existing details-only artist, update the file.
3. Add a new artist to the Artists table in `claude/specification.md`. Run `python3 scripts/build.py --add-addresses`, which also checks everything, commit and push.
4. Report to the owner:
   - dates, nationality and movements
   - how many works were chosen, and the top 15 titles
   - anything uncertain: disputed dates, doubtful attributions, small images, photos whose reuse terms aren't confirmed
5. Ask the owner before passing the list to `claude/procedures/add-artwork-to-gallery.md`.
