# Copy of the design

An exact copy of the design artifact, as a backup. Never edit it by hand, and never build from it while the artifact exists.

- **Artifact:** [Artwork Collector - Design](https://claude.ai/artifact/2ExBRRjy1NWLi7wrasrQaE), made from the "Design" type
- **Version:** `1798290046-8b9a`
- **Copied:** 2026-12-26
- **`project/`:** all 184 files of the artifact: 183 artboards and `canvas.json`, the index with pages, positions, titles and notes. `Cover.dc.html` is the thumbnail of the artifact, not a screen of the app. The files of the Design type itself are left out.
- **`assets/`:** all 74 uploaded pictures, named by their ID. No artboard uses the 15 `.jpg` files: they are small photos of John Martin paintings from the deleted first ideas. They have no recorded source or licence, and the owner approved publishing them here on 2026-12-24. That covers only this copy, not the site.
- **Fonts:** none are uploaded. The artboards load Figtree and JetBrains Mono from Google Fonts. Copies are in `site/fonts/`.

The two `.webp` files starting `23c3` and `90e7` are larger public domain copies of *The Great Day of His Wrath* and *The Deluge* from Wikimedia Commons, used in the Android viewer. The other paintings are the same files as in `site/images/`. Their sources, licences and credits are in `collection/artists/`, and "Pictures" in the main README applies to them too.

## Update it

After every approved change to the design: copy all of the artifact's own files and uploaded pictures again, delete what is gone from the artifact, compare the number of files and pictures with it, and update the version, date and numbers above.

## Restore it in another account

1. Create a new artifact from the "Design" type, titled "Artwork Collector - Design", and read that type's instructions.
2. Upload every file in `assets/`, and note the new ID of each. The file name without its extension is the old ID.
3. Work on a scratch copy of `project/`. In all its files, replace each `/_blob/[old ID]` with `/_blob/[new ID]`.
4. Publish the files under `project/`, with the same names. The artboards link to each other by file name, so a renamed file breaks the clickable prototype. They also refer to `support.js`, which the Design type provides.
5. Check that all four pages open (Design - Mobile, Design - Tablet, Design - Web, Icon), that pictures show, and that the links work in Play.
6. Replace the link to the artifact in `CLAUDE.md`, `claude/specification.md` and this file.
