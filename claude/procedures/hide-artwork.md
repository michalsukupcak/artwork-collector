# Hide Artwork

Follow this when the owner pastes a request that starts with `Artwork Collector: hide`, or asks to hide works. Hidden works are paintings the owner doesn't like. They keep their record, so the Artist Research procedure never suggests them again, but lose their pictures.

```
Artwork Collector: hide (follow claude/procedures/hide-artwork.md)
- john-martin/the-deluge | The Deluge (1834)
```
Each work id is the part between `- ` and ` | `. The pasted request is the go-ahead.

## Steps
1. Find each work in `collection/artists/<artist>.json`. Skip and report any that are missing or already `hidden`. If one is in `gallery`, ask the owner first.
2. Set `status: "hidden"` and `hiddenAt` (today, ISO). Remove `thumb` and `display`. Keep every other field.
3. Delete `site/images/<artist>/<work-slug>/`.
4. If a hidden work was the artist's `cover`, set `cover` to the best-ranked work that isn't hidden and has a thumbnail.
5. Update the artist's row and the totals in `claude/specification.md`. The first hidden works fill screens that were empty: check that the design canvas still matches. Run `python3 scripts/build.py --check`, commit, push to `main`, and check that the publishing run succeeded.
6. Report how many works were hidden, anything skipped and why, and any cover change.

Never delete a work's record, and never hide works that weren't in the request.

## Un-hiding (only if the owner asks)
Restore the pictures from git history (`git log --all -- site/images/<artist>/<work-slug>`), put `thumb` (and `display`) back in the record, set `status` to what it was, and remove `hiddenAt`. Then do step 5.
