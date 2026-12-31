# The edge cases in every app, and an agent that knows it's an artisan project

Version: 0.31.0
Workflow: v_0_17
Summary: 207 edge cases in the scaffold (`list:cases`, the skill `edge-cases`); `make:app` writes `CLAUDE.md`, `AGENTS.md` and the skills; the agent keeps the workflow itself
Status: `[x]` (2026-12-31)

## What the user asked (2026-12-31)

- The given test cases (`assets/test_cases.md`) come with `make:app`, so an agent knows them while more features are added and the code gets better.
- The workflow is kept by the AI as things are added, not by the developer each time.
- A project made by `make:app` says it is an artisan project, so a question about artisan is understood.

## Decisions

- 2026-12-31: no hook and no check for the workflow ("drop that if not needed"): only rules in the files an agent always reads.
- Not answered: whether a release stops on an open P0 case (the user asked back if the cases were in the scaffold; they weren't). A release build is unchanged. Ask again
  when `test:set` exists.
- One file per area, the texts word for word; only "The PDF does not provide" (TC-047, TC-050) became "This library does not include". IDs never change.
- `src/main/resources/templates/ai/test/` is the source of truth now; `assets/` is git-ignored. A new `TC-` case: its file, the count in it, the index and one session.
- The app's own cases are `APP-001` and up in `cases/app.md`, so they never clash with a later `TC-`.
- 2026-12-31: three groups of cases: common (`TC-`), one kind of app (`cases/apps/<kind>.md`, its own prefix, `make:cases`), only this app (`APP-`). The first kind is phone calls
  (the user's example). A new kind: its file in `templates/ai/test/cases/apps/` and a line in `CASE_KINDS`.
- `CLAUDE.md` gets the block without the list of skills: Claude Code finds its skills by itself.

## Steps

- [x] The library, `Cases.kt`, `list:cases`, the skill, `artisan prompt`, the last line of `make:feature` / `make:screen` / `make:app`
- [x] The block in `CLAUDE.md` and `AGENTS.md`, `make:app` installs the agent files, `purge skills`
- [x] The workflow rules, docs, CHANGELOG, `templates/upgrade/next.md`
- [x] From an agent that worked in an app the user built: `check:health` finds an ask nobody binds (`ContainerAsks.kt`), `check:skills` (`SkillCheck.kt`), `--json` (`core/JsonOut.kt`)
- [x] Kinds of app: `make:cases`, `phone_call` (31 cases, written by the agent: the user reads them)
- [ ] The next kinds, as the user names them
- [ ] The user tries it in a new app

## Done

Published as 0.31.0 on 2026-12-31.

**Verified** in an empty Android Studio-style project: `make:app --multi` builds and its 75 tests pass, all 207 cases are on disk, `make:feature search --layers` builds
and its 7 tests pass. Purge leaves the user's text, a second `install:skills` changes nothing, an edited case file gets a `.new`, `app.md` is untouched.
A binding taken out on purpose is found, with the exact line to add. An invented file and class in a skill are found; a fresh app has none. `--json` parses for 20 commands.

**Not verified:** a phone, and a live agent session in a new app (does it open the plan and read the cases by itself?).

**Known limits:** `check:health` leaves out an ask whose type it can't tell (`Container.get()` inside a function call, two classes with one name). `check:skills` doesn't check
file and class names in artisan's own text, because examples are made up. It reads the names in the code, not what a method does.
