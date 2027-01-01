# AI Agent Workspace

::: picture
You open a new AI chat, and it forgot everything from yesterday. So you keep a note with what matters, and it reads that first.
:::

An AI agent in your project is the same. It starts every session without knowing what you decided last week, or which bug is half fixed. Give
it a place to read that, and to write it down for the next one.

`artisan make:ai` adds an `:ai` Gradle module with a workspace in `ai/src/main/java/ai/`. It's visible in Android Studio and never shipped. It's plain Markdown, so people and AI coding agents read the same files.

```sh
artisan make:ai                 # create it (or add what's missing to an existing one)
artisan make:ai 1.0 alpha       # start at workflow/v_1_0_alpha/
artisan make:ai --refresh-skills
```

It asks only for the version folder (Enter keeps the suggestion). No Firebase yet? It says so in one line:
`artisan make:firebase` adds it. `make:app` writes the workspace too.

## The command to remember

Put the table in the hall, once per project:

```live
make:ai
```

From then on, every new session starts by reading the notes.

## What's inside

Every kind of note has one folder, so neither you nor the agent has to search:

| Where | What goes there |
|---|---|
| `README.md` | The agent rules: a quick map, a start-here checklist, one section per folder, how to write notes, analytics sync |
| `workflow/v_1_0_alpha/` | Bug lists and feedback rounds, one `phase_N.md` each, plus `overview.md` |
| `plan/` | Plans (`make:plan <name>`: one `.md` file, its stage set with `plan:set`) and re-apply bundles (`make:bundle`), indexed in `plan/MASTER_OVERVIEW.md` |
| `event/event.md` | Every `firebaseEvent(...)` call, pre-filled from the app, one table per screen |
| `event/event_sheet.xlsx` | The same events as a sheet for product and QA. Generated, never edited by hand |
| `skill/` | Reusable how-tos: `workflow.md` (plans, stages, release folders), `firebase_module.md`, `ads.md`, `logging.md` (how and where to log), `permission.md`, `analytics_events.md`, `crash_hardening.md`, `r8_keep.md` (`@Keep` on classes read by reflection), `remote_keys.md` (Remote Config values that can't break the app), `dependency_update.md`, `upgrade.md` (AGP, Kotlin, targetSdk), `release_build.md`, `testing.md` (ViewModel tests) |
| `test/` | 207 edge cases for any app, by area (`list:cases`), the ones of your kind of app (`make:cases phone_call`), and `cases/app.md` for the ones only your app has |
| `scripts/` | Helper scripts agents run (rules in its README; `recolor.py` makes theme image variants) |
| `assets/` | Screenshots and recordings (`app:shot`, `app:record`), and `remote_config.json`: every Remote Config key with its default, rewritten by each build, to publish in the console. Don't edit it by hand |

## How agents use it

::: steps
### Start from the README

The workspace README tells an agent where everything is, what to read first, and how to log its work.

### Follow a skill

The skills an agent reads, and how they reach Claude Code, Codex and Cursor, are on [Agent Skills](#/workspace/skills).

When the task touches Firebase, ads, permissions or events, the matching `skill/*.md` explains how this project does it. An agent doesn't have to rediscover it.

### Know the edge cases

Before it builds a search, a bottom sheet or anything that needs internet, the agent reads that area in `test/cases/`. A bug no case covers becomes a new
case in `cases/app.md`, so the app gets harder to break as it grows.

### Record the work

You don't do this part. The agent opens the plan, moves its stage and writes down the bugs without being asked. Only `published` waits for your word.

Bugs go to the current `phase_N.md` (`make:bug`), plans to `plan/` (`make:plan`), and events to `event.md` (`check:events` keeps it honest). A plan's stage is written once, in the plan: `plan:set <plan> <stage>` updates the tables in the release overview and `MASTER_OVERVIEW.md`, so an agent never edits the same status in three files. The next session, human or agent, starts from there.
:::

The workspace is what an agent should still know next week. For the job of today, give it a prompt: [You and Your Agent](#/workspace/agent).

## Keeping it current

A workspace that's out of date is worse than none. These commands keep it true:

| Command | What it does |
|---|---|
| `make:ai` on an existing workspace | Adds only the missing skills, scripts and sheet |
| `make:ai --refresh-skills` | Also brings existing skills up to date |
| `make:firebase`, `make:ads` | Add or update their own skill files |
| `plan:set <plan> <stage>` | A plan's stage, and the plan tables in the release overview and `MASTER_OVERVIEW.md` |
| `plan:sync` | Just the plan tables (adds them to an older workspace on the first run). With `plan/queue/` and `plan/delivered/` there, it also puts each plan in the folder of its stage |

A skill you edited is never overwritten: the new version goes next to it as `.new`.

### In the agents' own folders

`artisan install:skills` copies the skills for what the project has (plus an `artisan` skill on the commands) into
`.claude/skills/`, `.agents/skills/` and `.cursor/rules/`, and adds its part to `CLAUDE.md` and `AGENTS.md`, so Claude Code, Codex and
Cursor load the right one without being pointed at `ai/`. It works without the `:ai` module too. See
[install:skills](#/commands/tools).

::: tip Output made for agents
When an agent runs artisan, the output isn't a terminal, so tables come out as compact tab-separated rows. That's about half the tokens, with nothing cut off.
:::
