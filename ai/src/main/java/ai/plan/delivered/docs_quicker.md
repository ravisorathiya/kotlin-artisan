# Plan: docs, quicker to write, read and load

Version:
Workflow: v_0_17
Summary: generated command tables, story diagrams, a live terminal, linked pages, a Building blocks page, no CDN
Status: `[x]` (2026-12-25)

## Decisions (the user, 2026-12-24 and 25)

- All three: writing, reading, loading. Tailwind stays. Only the command tables are generated from the code.
- Tables must be pretty and grouped by what you want to do, not by prefix.
- Pages connect like Laravel's docs: links where the reader needs them, "read it like a poem".
- Commands are shown live: the terminal types, the code opens, the phone answers. Copying gives a clean command.
- Box-and-arrow diagrams are out ("complicated to understand"): `story`, `screens`, `layers` instead.
- One Building blocks page: the problem, where the code goes, the command that shows it. Missing commands:
  [list_blocks.md](list_blocks.md).

## Done

- `./gradlew docs` / `newPage` (`DocsTables.kt`), `DocsSyncTest`, `DocsTablesTest`, `DocsLinksTest`.
- Events, Remote Config and The Screen Pipeline split out; `TERMS`, `MOVED`, "From here".
- `docs/live.js`; `site/` builds `docs/assets/tailwind.css` and `docs/vendor/`; CI checks them.
- `architecture/building-blocks.md`, first in Architecture.
- Verified: the full test suite; Chrome on all 51 pages (links arrive, no sideways scroll at 400 px); typing, Tab and
  Enter in the live terminal; every demo with reduced motion; local Tailwind against the CDN on 12 screenshots (same).
  Readable text on a slowed-down computer and connection: 3.1-3.4 s before, 1.4-1.8 s after.
- Not verified: the CI step that rebuilds `site/` (it runs on the first push), Firefox and Safari.
- Usage lines of `purge`, `app:rotate`, `open:firebase` (CHANGELOG › Unreleased).

How to work on it: [../skill/docs_site.md](../../skill/docs_site.md).
