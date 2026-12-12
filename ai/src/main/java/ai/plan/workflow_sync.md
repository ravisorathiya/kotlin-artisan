# 0.24.3: a plan's status is written once; artisan writes the tables

Version: 0.24.3
Workflow: v_0_17
Summary: `plan:set` / `plan:sync`: the plan file holds the status, artisan writes the overview and MASTER tables; `skill/workflow.md`
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

Updating the `:ai` workflow by hand every time is tedious. Make it purposeful, so an AI can write workflows.

## Decisions

- 2026-12-12: a command + a skill (not docs-only), for this repo's `ai/` and the `:ai` workspace `make:ai` writes.
- The plan file is the only place a status is written. Its header: `Version`, `Workflow`, `Summary`, `Status`.
- `plan:set <plan> <stage>` (planned, building, installed, published, blocked) rewrites the Status line, then syncs.
- `plan:sync` writes the tables in `workflow/<v>/overview.md` and `plan/MASTER_OVERVIEW.md` between
  `<!-- artisan:plans ... -->` markers; the rest of each file is hand-written and kept.
- `phase_N.md` holds bug lists and feedback rounds only; `next.md` stays hand-written, without a status list.
- Version 0.24.3 (0.24.2 is installed, not published; billing stays 0.25.0).

## Done

- `commands/PlanSync.kt`: header parser (new and old formats), `syncPlans`, `setPlanStatus`, `plan:set`, `plan:sync`.
- `commands/Notes.kt`: `make:plan` / `make:bundle` write the header and sync; `list:plans` shows version and full
  stage; `status` lists open plans. `commands/Ai.kt`: the empty marked tables in a new workspace, `skill/workflow.md`
  in `AI_TEMPLATE_FILES`.
- `templates/ai/skill/workflow.md` + both READMEs; `skill/workflow.md` in this workspace.
- README, `docs/content/commands/{checks,index}.md`, `docs/content/workspace/{notes,ai}.md`, CHANGELOG, version.
- This workspace: every plan has the header (versions of the open plans fixed: billing 0.25.0 … deps 0.30.0),
  the overview and MASTER tables are generated, `phase_1.md` no longer repeats the feature list.
- `PlanSyncTest` (8 tests). `./gradlew test installDist` passes.
