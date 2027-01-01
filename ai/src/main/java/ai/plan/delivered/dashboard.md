# app:dashboard: the app on one page

Version: 0.28.0
Workflow: v_0_17
Summary: `app:dashboard`: screens, routes, modules, ads, events and what to fix, on one page; `check:health` and five `list:` commands behind it
Status: `[x]` (2026-12-28)

## What the user asked (2026-12-28)

A single-page Vue + Tailwind app from a CDN, in `ai/dashboard/`, so a developer gets the insights of an app without reading its
code. Plus ideas for commands that feed it.

## Decisions (the user, 2026-12-28)

- A snapshot, plus `--watch`. No server: the page reads `data.js` as a script, and looks at `stamp.js` for changes.
- New commands: `list:bindings`, `list:placements`, `list:keys` (from [list_blocks.md](list_blocks.md)), `list:screens`, `list:modules`, `check:health`.
- The folder is git-ignored (its own `.gitignore`).

## Decisions for the design (the user, 2026-12-28)

The first page was "very simple", "not modern at all". Chosen: colourful panels (one colour per area), a landing page that leads with the
app map, a toolbar (palette, picture / table, quick filters, export and present), and the command behind each piece of data. Graphs where
the data has a shape. Nothing is added to the app outside the workspace. A Laravel Pulse for the running app: dropped for now.

## How it fits

- `commands/Blocks.kt`, `Screens.kt`, `Health.kt`: each list is a function that returns rows. The command prints them, `Dashboard.kt` turns them into JSON.
- The page is `templates/dashboard/` (`PAGE_FILES`): `index.html` (every page's markup), `app.css` (colours, panels), `graph.js` (layout maths, no Vue), `prompt.js` (the text for an agent, [fix_prompts.md](fix_prompts.md)), `ui.js`
  (icons, phones, map, charts), `app.js` (data, filters, palette). No build step. A new page: a field in `DashboardData`, an entry in `sections`, its
  markup, and its command in `DASHBOARD_SOURCES` (a test checks that the command exists).
- How to fix an issue: `commands/HealthFix.kt`. Every issue names a `Fault`; `guideFor` turns it into steps with lines of the app's code (OUT, IN, MARK).
  The page plays the steps in `Studio` (`ui.js`), an editor drawn from the same data (a recorded GIF couldn't show the app's own files). Two rules: a change only where the exact line was found, and a value only the developer knows is a placeholder (`fill`), never a guess. A new
  check needs an id, a `Fault` and a guide; `HealthFixTest` does what each guide shows and expects the issue to be gone.
- Colours: the seven hues passed the dataviz palette check in light and dark. Text is always ink, never the hue.
- `check:health` reports and exits 0. [check_release.md](../queue/check_release.md) stays the gate and can reuse `healthIssues`.
- Never read: `release/`, the signing files, `local.properties`.

## Done (2026-12-28)

- Code: the files above, `Code.kt` (the readers behind `check:strings`, `list:todo`, `stats` return data; their output is the same, compared
  before and after on a copy of ArtisanPlay). Tests: `DashboardTest`. Docs: the recipe "See Your Whole App", Checks and Lists,
  Building blocks. The `artisan` skill tells agents to start with `list:screens` and `check:health`.
- Tried on two scratch apps: a copy of ArtisanPlay (0.24.1, no routes or container) and a new `make:app --multi` with two features,
  a guard and a pipe. The page was opened from disk in headless Chrome: every section, search, filter, sort, both themes, 390 px
  wide, no console errors. `--watch`: a new route showed on the open page in about 5 seconds.
- The redesign, in headless Chrome on both: every page in light and dark, 390 to 1920 px; palette by keyboard, filters, CSV, drawer, Back, present, old
  links; made-up apps with 0, 1 and 60 screens, a circle, very long names. Text contrast measured (4.5:1). Row counts match the commands'.
- About 2 seconds for either app, plus Java's start.

- The **?** on each issue (the user's ask: show what to change, visually). Every fix the page showed was followed on copies of both apps and `check:health` run
  again: ArtisanPlay went from 5 to fix to 0. Headless Chrome: every fix in light and dark, 390 and 1440 px, keyboard, Back, a shared address, copy, `--watch` to "Fixed". The code the player
  ends with was compared with the expected code for all 36 steps of the two apps.

Not checked: compiling the apps after the fixes, macOS, Linux, a large real app, Firefox and Safari.

- The docs (the user's ask, 2026-12-28: "document it properly"): the page tells why, then three moments of use. The demo is `docs/demo/dashboard/`: the page is
  copied from the template by `./gradlew docs` (`DocsSyncTest` compares them). `data.js` is made by hand: run `app:dashboard` on a made-up PhotoCraft app, add
  `"still":true` (no polling), and put example.com in place of the More Apps server. A field added to `DashboardData` needs a new one.

## Later, not planned

Trends over time, most-changed files from git, APK size history, buttons that run commands (needs a local server).
