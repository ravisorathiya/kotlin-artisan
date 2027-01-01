# Skill: write and keep the workflow (plans, stages, release folders)

Use this whenever work starts, changes stage or ends: a new feature, a bug list from QA, a build the developer is
testing, a release. **A status is written in one place only, the plan file.** artisan writes every table that
repeats it (`workflow/<version>/overview.md`, `plan/MASTER_OVERVIEW.md`). Don't type a status into those tables:
the next `artisan plan:sync` overwrites it.

## You do this, without being asked

The workspace is kept by the agent that does the work, never left to the developer. They tell you what they want; you write it down.

| When | You do |
|---|---|
| The developer asks for a feature or a bigger change | `artisan make:plan <name>`, fill it in from what they said, `artisan plan:set <name> building` |
| You go on with work that has a plan | Read the plan first (`artisan list:plans`), then go on from its **Steps** |
| A step is done | Tick it, and write in **Done** what changed and why |
| It builds, and its tests pass | `artisan plan:set <name> installed`, then tell the developer what to try |
| They report bugs | Into the newest `phase_N.md` in their words; tick each one when it's fixed |
| They say it is released | `artisan plan:set <name> published`. Never on your own |

A typo, a colour or a one-line fix needs no plan. Say in one line what you wrote down; don't ask if you may.

## Where each thing goes

| Thing | Where | Who writes it |
|---|---|---|
| A feature: decisions, steps, what was done and verified | `plan/<name>.md` | you (`artisan make:plan <name>` makes it) |
| The feature's stage | the plan's `Status:` line | `artisan plan:set <name> <stage>` |
| The plan tables (between `<!-- artisan:plans ... -->` and `<!-- /artisan:plans -->`) | `workflow/<v>/overview.md`, `plan/MASTER_OVERVIEW.md` | artisan, never by hand |
| A bug list or feedback round, in the words it came in | `workflow/<v>/phase_N.md` | you (`artisan make:phase`, `artisan make:bug`) |
| The release summary: highlights, what's still open | `workflow/<v>/overview.md`, outside the markers | you |
| A new release line | `workflow/v_<major>_<minor>/` | `artisan make:version` |

## The plan header

Every plan starts with it. `plan:sync` reads only these lines:

```md
# Dark mode

Version: 1.4.0
Workflow: v_1_4
Summary: Settings has Light / Dark / System; every screen follows it
Status: `[~]` (2026-12-12)
```

| Line | What to put |
|---|---|
| `Version` | The app version it ships in (`versionName`). Empty until it's known. |
| `Workflow` | The release folder it belongs to. `make:plan` fills in the newest one. |
| `Summary` | One plain line: what the user gets. It is the row's text in the tables. |
| `Status` | Leave it to `plan:set`. Text after it on the line is yours (e.g. "waiting for the test"). |

Then the body: **Goal**, **Decisions** (each with the date the developer made it: don't re-ask, don't change them),
**Steps** (`- [ ]` checkboxes), **Done** (files changed, what was run, what wasn't, `VERIFY ON DEVICE` items).

## Stages

| Stage | Mark | When |
|---|---|---|
| `planned` | `[ ]` | The plan has its decisions and steps; no code yet |
| `building` | `[~]` | You started the code |
| `installed` | `[~] INSTALLED LOCALLY` | It builds and the developer has it to test; feedback goes into **Done** as `still open: ...` |
| `published` | `[x]` | Released; only when the developer says so |
| `blocked` | `[-]` | Waiting on the developer, or dropped (say why in the plan) |

```sh
artisan plan:set dark_mode building      # rewrites Status: and both tables
artisan plan:sync                        # only the tables (after editing Version / Summary by hand)
artisan list:plans                       # every plan, its version and stage
artisan status                           # open plans + open items of the newest release
```

Is `plan/` getting long? Make `plan/queue/` and `plan/delivered/` (and `plan/ideas/` for what is parked), then `artisan plan:sync`: each plan
goes to the folder of its stage and the links follow. What is being built stays on top. From then on `plan:set` moves them.

## Checklist

1. New feature: `artisan make:plan <name>`, fill the header and **Decisions** / **Steps** from what the developer said.
2. Starting the code: `artisan plan:set <name> building`.
3. While working: tick **Steps**, write **Done** as you go (what changed and why, not a log of commands).
4. Ready for the developer to test: `artisan plan:set <name> installed`, then say what to try.
5. A bug list or feedback round arrives: a new `phase_N.md` (`artisan make:phase`) in the newest release folder; link
   the plan from an item when one plan covers it.
6. Released: `artisan plan:set <name> published`.

## Gotchas

- An edit inside the markers is lost on the next sync. Change the plan file and run `plan:sync`.
- A plan without a `Status:` line is treated as a note and stays out of the tables.
- A plan names its release folder with `Workflow:`; without one it goes in the newest folder.
- `plan:set` keeps the text after the status on that line. Fix it if it no longer fits (e.g. "waiting for the test").

## Connected

| | |
|---|---|
| Start from | A plan in `plan/` |
| Commands | `artisan make:plan`, `artisan plan:set`, `artisan make:bug` |
| Prove it | `artisan list:plans`, `artisan status` |
| Next to it | [artisan.md](artisan.md) |
