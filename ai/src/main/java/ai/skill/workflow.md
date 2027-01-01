# Skill: keep this workspace current (plans, stages, tables)

Use it whenever a feature starts, changes stage or ships. **A stage is written once, in the plan file.** artisan
writes every table that repeats it: the Releases table in `workflow/v_0_17/overview.md` and the table in
`plan/MASTER_OVERVIEW.md`, between the `<!-- artisan:plans ... -->` markers. Never edit those rows by hand.

Android projects get the same rules in `src/main/resources/templates/ai/skill/workflow.md`; keep both in step.

## A new feature

1. `artisan make:plan <name>` (run from the repo root; the built one is `build/install/kotlin-artisan/bin/artisan`).
2. Fill the header: `Version` (the next free one, see the overview), `Summary` (one line: what the user gets; it is
   the table text). `Workflow` is filled in.
3. Write **What the user asked**, **Decisions** (dated), **Steps**. Then `artisan plan:sync`.
4. `plan/next.md`: put it under "Up next" if it's the next one.

## Stage changes

| When | Run |
|---|---|
| The user said "go ahead", code started | `artisan plan:set <name> building` |
| Built and installed locally ([release.md](release.md) step 2) | `artisan plan:set <name> installed` |
| The user said "publish", the tag is pushed | `artisan plan:set <name> published`, then rewrite `next.md` |
| Waiting on the user, or dropped | `artisan plan:set <name> blocked` (say why in the plan) |

Text after the status on the `Status:` line stays: fix it when it no longer fits ("waiting for the test").

## The folders of `plan/`

`queue/` = planned, `ideas/` = parked by the user, `delivered/` = published, on top = being built or installed. `plan:set` and `plan:sync` move a
plan to the folder of its stage and fix the links; a new plan starts in `queue/`. Only `ideas/` is by hand: move the file there (and back to `queue/`)
when the user parks it or wants it, fix the links to it, then `artisan plan:sync`.

## What stays hand-written

- The plan body: **Decisions**, **Steps**, **Done**.
- `plan/next.md`: what to do next and why (no status list: `artisan list:plans` and `status` show that).
- The overview text outside the markers; `phase_N.md`: bugs and notes that belong to no plan.

## Checks

- `artisan list:plans`: every plan, its version and stage. A plan without a `Status:` line is a note (next.md,
  direction.md) and stays out of the tables.
- `artisan status`: the open plans, then open items.
- `git diff` after a sync: only the rows you meant to change move.
