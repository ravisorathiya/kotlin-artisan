# Plan: docs for the dev in charge

Version:
Workflow: v_0_17
Summary: a tutorial that runs, existing apps, errors, "You're in charge", and what each page affects
Status: `[ ]`

## What the user asked (2026-12-26)

Quality docs win a dev's mind. The agent has its skills, but the developer handles everything too: on every page they should
feel connected to what a thing affects.

## Decisions

- One "What it affects" section per page, same place and shape: `You change | It also changes | Look at it with`.
- Tutorial code comes from a project that compiled. Never type it into the page from memory.
- No new diagram type. The look changed once, on 2026-12-28, when the user asked: tables and code like Tailwind's docs (colour, no boxes), the rest
  like Laravel's; every page shows which phase of an app's life it belongs to.
- Concept pages keep the quoted picture and have no animation (2026-12-28): the 25 scenes and `docs/scenes.js` are gone.
- A concept page starts with why it exists: the quick way, where it hurts, then ours. Say when the quick way is enough.

## Steps

1. [x] The tutorial can be finished (`docs/content/build/`, `guide/first-app.md`): all code shown, "Check it", "What it affects".
2. [x] `guide/existing-app.md`.
3. [x] The "What it affects" sample on `basics/theme.md`.
4. [ ] The user reads those, and the four pages below.
   - [x] `architecture/structure.md`: a house, floors that only call down, one tap followed, "Which floor is mine?".
   - [x] `architecture/override.md` (the Override is called "House Rules" in the docs; the code comments still say Override) and `pipeline.md` ("Why it exists", three versions
     of one base class, when an `if` is enough).
   - [x] `guide/artisan-way.md`: why the rules, one app followed for a year, and when it isn't worth it.
   - [x] Terminal questions with room around them (`Ui.ask`, `Ui.askSecret`): code, so it ships with the next version.
   - [x] One house: 17 concept pages open with a small picture, like House Rules (the user likes that name and that way of
     teaching). "In the house" column in Building Blocks. The rule is in `skill/docs_site.md`.
   - [x] The concept box: `::: picture` + ```scene in one box (18 scenes in `docs/scenes.js`, one per picture), then "The command to
     remember" with a ```live terminal on 12 pages.
   - [x] The walk: idea → problem → command → what it adds → how it connects → what you win. `structure.md` rebuilt that way.
   - [x] `pipeline.md` rebuilt that way: ifs in BaseActivity against a list where every line has a purpose.
   - [x] `container.md` and `navigation.md` rebuilt that way, each with a second scene (`wiring`, `guard`).
   - [x] `override.md`, `configuration.md` and `drivers.md` rebuilt that way (scenes `exception`, `readers`).
   - [ ] The same walk on the other concept and module pages.
   - [x] The look of 2026-12-28 (above), waiting for the user's eyes.
   - [x] The home page's terminal types itself once, in colour, with Replay (`playTerminal()` in `docs/app.js`). It never loops.
   - [x] `architecture/dont-reinvent.md`: fancy code from a real app (renamed, no names) next to the house rule for each; Event Box as the tool that
     earns its place.
5. [x] `recipes/troubleshooting.md` (2027-01-01), with a test that its CLI messages still exist in the source (`DocsLinksTest`): a `###` heading in `code` is a message.
   The user reads it.
6. [ ] `guide/in-charge.md`.
7. [ ] "What it affects" and "From here" on the other architecture, basics and integration pages, with a test.
   - [x] The sample on `integrations/ads.md` (2027-01-01). The user said go on.
   - [x] `firebase`, `remote-config`, `screens`, `database`, `languages` (2027-01-01), and the test of the table's shape (`DocsLinksTest`).
   - [ ] The rest: `events`, `playstore`, the other basics and architecture pages.
8. [ ] Old facts: `com.example` in `container.md` and `configuration.md`; `Providers.kt` is in `boot/` (`container.md` says
   the app package); "lined up" routes in `navigation.md`.

## Verified

- PhotoCraft built step by step in a scratch project (AGP 9.5.3, compileSdk 36): every step compiles, `route:list` shows the
  editor's `"id"`, `check:events` names the three events before they're written down.
- The same build on a phone (Android 16): language, Main, permission, grid, editor, Save (the brightness is kept), Export,
  preview, the save-as screen. The three events fire. Not tried: writing the file, and `make:aab` with a real key.
- `make:firebase`, `purge firebase`, `purge undo`, `make:lang` and `make:ads` in a scratch app with its own Application class.

## Found on the way (code, not docs)

- `make:network --dry-run` ignores the flag and writes the module. Unknown flags are never reported.
- `purge firebase` deletes an Application class that was empty before artisan came (it can't tell it from its own).
