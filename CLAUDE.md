# Artwork Collector

A public, read-only site of paintings by the owner's favourite artists. The owner asks in chat; Claude changes this repository.

- Read `claude/specification.md` (what it does) and `claude/architecture.md` (how it's built, record fields, reuse terms) before changing anything.
- `claude/history.md` has the reasons behind decisions and the loose ends per artist.
- The design artifact is [Artwork Collector - Design](https://claude.ai/artifact/2ExBRRjy1NWLi7wrasrQaE). Its pages "Design - Mobile", "Design - Tablet", "Design - Web" and "Icon" are the source of truth for how the app looks.
- Every visible change starts there as a page "Proposal: [name]". After the owner approves it, it moves to the permanent pages, is built from them, and the Proposal is deleted. Update the specification with it.
- Requests pasted from the site name a procedure in `claude/procedures/`. Follow it.
- Run `python3 scripts/build.py --check` before every commit. After a change to the app or the scripts, also run the tests ("Checks" in `claude/architecture.md`). Pushing to `main` publishes the site.
- Everything here is public: no private details, and no picture without a confirmed licence or the owner's approval ("Reuse terms" in `claude/architecture.md`).
- Code: use the app-development skill for every change. Fast and smooth, permissions checked on the server, no data lost, tests for what would hurt if it broke, and simple code.
