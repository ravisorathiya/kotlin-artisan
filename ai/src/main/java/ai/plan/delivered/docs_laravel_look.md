# Plan: docs that look and read like Laravel's

Version:
Workflow: v_0_17
Summary: Laravel-style code blocks and callouts, warm greys instead of red, pages that connect the dots
Status: `[x]` (2026-12-25)

## What the user asked

Compare the docs with laravel.com/docs: code blocks and copying like theirs, the easy-to-read flavour, each detail
connected to the next. Red is fine, but too aggressive in the animations and in highlighted text.

## Decisions (the user, 2026-12-25)

- The new look goes on every page. The prose starts with four: Container, Screens, Network, Preferences. The rest follow
  once the user likes the voice.
- Animations stay, in neutral greys, with one small red accent.
- We copy the principles and the measurements, not Laravel's logo, text or assets.
- Callouts: danger red, warning yellow, important (and tip) green, info blue, all soft.
- Code: GitHub's syntax colours on our own white and black blocks. Shell commands are coloured too.
- The folder trees (```tree) look like GitHub's file list: blue folder icons, a line per row, a hover highlight.

## Steps

1. [x] Colours as variables, warm greys in Tailwind too.
2. [x] Code blocks: line numbers, a copy icon, a file strip, `{3,5-6}`, our own code colours.
3. [x] Callouts, headings, steps, tables, command rows.
4. [x] Diagrams in grey.
5. [x] The four pages, and the writing rules in [../skill/docs_site.md](../../skill/docs_site.md) and `docs_templates/`.
6. [ ] The user reads the four pages.
7. [ ] The other pages in the same voice: `basics/`, `architecture/`, `integrations/`, then `build/` and `recipes/`.

## Done

- "On this page" was empty on a page opened from a direct link. Fixed (`appear` on the page transition).
- The Screens example used a `repo` it never declared. Fixed.
- Callouts got a soft background, border and icon colour per kind: a border alone disappeared into the page (the user,
  2026-12-25).
- Verified in headless Chrome: 49 pages at 400 px (no sideways scroll, text at 4.5:1 or more except an emoji), the four
  pages in light, dark and phone width; copying (Kotlin, several commands, one command, a diff); line numbers and shaded
  lines beside a multi-line comment. All 198 tests passed.
- The same voice on the remaining guide pages (the user, 2026-12-25: "go ahead"). The `make:` and tools reference pages
  followed ("now make overall doc").
- Search: every page has a real address (`/basics/theme/`), title, description and text in the HTML, and a sitemap
  (`site/pages.js`). Old `#/` links still arrive. Checked in headless Chrome: direct link, click, back, moved heading.
- Helpers shows its helpers in PhotoCraft's editor screen, beside the same code in plain Android (the user asked to see it).
- The sidebar stays in place on desktop and brings the open page's link into view. It used to scroll away with the page.
- Code looked black and white (the user): highlight.js leaves Kotlin calls and names plain. `kotlinHtml` (`docs/live.js`)
  colours them, `outputHtml` (`docs/app.js`) colours what artisan prints. Blocks keep their white or black background.
- The "In PhotoCraft" box (`::: demo`) looks like an info box: blue, with an icon (the user: it didn't follow the others).
- After publishing: a page "The screen cycle" (`basics/screen-cycle.md`): one tap through Action, ViewModel, Repository,
  State, Event and Channel (the user asked for it). Its diagram style had white boxes in dark mode, on
  the steering wheel page too. Fixed.
- Not verified: Firefox and Safari.
