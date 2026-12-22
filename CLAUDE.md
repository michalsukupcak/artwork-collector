# Artwork Collector

A public, read-only site of paintings by the owner's favourite artists. The owner asks in chat; Claude changes this repository.

- Read `claude/specification.md` (what it does) and `claude/architecture.md` (how it's built, record fields, reuse terms) before changing anything.
- `claude/history.md` has the reasons behind decisions and the loose ends per artist.
- The design canvas (link under "Design" in the specification) shows every screen. When a change alters what the app shows, update the canvas and the specification with it.
- Requests pasted from the site name a procedure in `claude/procedures/`. Follow it.
- Run `python3 scripts/build.py --check` before every commit. Pushing to `main` publishes the site.
- Everything here is public: no private details, and no picture without a confirmed licence or the owner's approval ("Reuse terms" in `claude/architecture.md`).
