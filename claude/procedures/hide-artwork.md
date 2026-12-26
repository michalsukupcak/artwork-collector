# Hide Artwork

Follow this when the owner pastes a request that starts with `Artwork Collector: hide`, or asks to hide works. Hidden works are paintings the owner doesn't like. They keep their record, so the Artist Research procedure never suggests them again, but lose their pictures.

```
Artwork Collector: hide (follow claude/procedures/hide-artwork.md)
- john-martin/the-deluge | The Deluge (1834)
```
Each work id is the part between `- ` and ` | `. The pasted request is the go-ahead.

## Steps
1. Find each work in `collection/artists/<artist>.json`. Skip and report any that are missing or already `hidden`. If one is in `gallery`, ask the owner first.
2. Set `status: "hidden"` and `hiddenAt` (today, ISO). Remove `thumb`, `display`, `original` and `lowRes`. Keep every other field.
3. Leave the picture files alone. Publishing deletes them from the bucket once no record names them.
4. If a hidden work was the artist's `cover`, set `cover` to the best-ranked work that isn't hidden and has a thumbnail.
5. Update the artist's row and the totals in `claude/specification.md`. The first hidden works fill screens that were empty: check that the design canvas still matches. Run `python3 scripts/build.py --check`, commit, push to `main`, and check that the publishing run succeeded.
6. Report how many works were hidden, anything skipped and why, and any cover change.

Never delete a work's record, and never hide works that weren't in the request.

## Un-hiding (only if the owner asks)
Find the picture fields in the record's git history and put them back. If the files are gone from the bucket, fetch the picture again from `source`, as in `claude/procedures/add-artwork-to-gallery.md`. Then set `status` to what it was, and remove `hiddenAt`. Then do step 5.
