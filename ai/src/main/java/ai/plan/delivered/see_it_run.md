# See It Run: the CLI, playing in a terminal

Version: 0.29.0
Workflow: v_0_17
Summary: See It Run, a docs page behind the header's `>_` button: the commands by group, played in one big terminal
Status: `[x]` (2026-12-29)

## What the user asked (2026-12-29)

A page, opened from the top right of the home page, with a terminal feel: the commands in proper groups, so a developer sees what they can do with the CLI.

## Decisions (the user, 2026-12-29)

- Its own page (`/run`) with a link in the header, not a panel and not a part of the home page.
- One big terminal with the groups beside it, not a wall of small ones.
- The name: See It Run.

## How it fits

- `docs/run.js`: `RUN_GROUPS` (Create, Build, Connect, Phone, Check, Ship, Agent) and the Vue component `see-it-run`. `/run#phone` opens a group.
- `docs/live.js` plays it: the same `DEMOS` and `mountLive` as the ```live blocks, with its own buttons (`picks: false`).
- No Markdown, so it isn't in `SIDEBAR`: `RUN` in `docs/app.js`, and `site/pages.js` writes `docs/run/index.html` from the groups.
- `DocsLinksTest` checks that each command has a demo and each "Read more" arrives.

## Done

- Checked in headless Chrome (2026-12-29): autoplay across groups, clicks, typing with Tab and Enter, pause, back and forward, `/run#phone`, reduced motion, light
  and dark, 1440 / 1024 / 390 px. Docs only, no version.
