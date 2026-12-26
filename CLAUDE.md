# Artwork Collector

A read-only collection of paintings by the owner's favourite artists. The records are in this repository, and the pictures in a Firebase bucket. The owner asks in chat; Claude changes this repository.

- Read `claude/specification.md` (what it does) and `claude/architecture.md` (how it's built, record fields, reuse terms) before changing anything.
- Design first: [Artwork Collector - Design](https://claude.ai/artifact/2ExBRRjy1NWLi7wrasrQaE) is the source of truth for how the app looks. Every visible change starts there as a page "Proposal: [name]" and needs the owner's approval before it is built. The steps are under "Design" in the specification.
- Requests pasted from the site name a procedure in `claude/procedures/`. Follow it.
- Run `python3 scripts/build.py --check` before every commit. After a change to the app or the scripts, also run the tests ("Checks" in `claude/architecture.md`).
- Work on a branch and in a pull request, and merge it with Rebase & Merge once all checks pass, without waiting for the owner. Merging a change to the app or the collection publishes the site.
- Anyone with the address can open the site and its pictures until sign-in is built: no private details, and no picture without a confirmed licence or the owner's approval ("Reuse terms" in `claude/architecture.md`).
- Code: use the app-development skill for every change. Fast and smooth, permissions checked on the server, no data lost, tests for what would hurt if it broke, and simple code.
- Log important decisions in `docs/decisions.md`, and keep open work in `docs/todo.md`. Read them when they matter. Never save conversations.
- `design/` is a copy of the design artifact. Never edit it by hand. Update it after every approved design change.
