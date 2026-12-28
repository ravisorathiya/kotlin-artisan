# project:update and the migration skill

Version: 0.28.0
Workflow: v_0_17
Summary: `project:update`: every module, the workspace and the skills to this artisan in one go; the `project-update` skill has the notes for the project's own range
Status: `[x]` (2026-12-28)

## What the user asked (2026-12-26)

Make updating a project to a new artisan more intuitive, and give `install:skills` a migration skill that says what changed
since the last version, so an agent can migrate without help.

## Decisions

- 2026-12-26: one command does it all, named `project:update` (it pairs with `self:update`). The notes go **inside the
  skill**, only for the project's own range. The toolchain skill keeps the name `upgrade`.
- The version is `"artisan"` in `artisan.json` (committed). The first setup writes it, `project:update` moves it, and a
  generator re-run on an older project only writes the estimate down (its refresh removes the signs the estimate reads).
- The version moves only when nothing is left: by itself, or with `--done`, which refuses while a `.new` is there.
- An edited file gets a `.new` only when its marker differs from today's template hash. A `.new` carries its marker.
- The notes have one source, `templates/upgrade/<version>.md`: the skill, `--dry-run` and the docs page
  "Keep a project up to date" (written by `./gradlew docs`) all read it. Work without a version: `next.md`.

## Done

- `commands/ProjectUpdate.kt`, `templates/upgrade/`, `UPDATE_SKILL` in `Skills.kt`, `sameTemplate` in `FirebaseUpdate.kt`
  (used by the ads, core, workspace and skill refreshes), `about` / `version` / `doctor` / `init`, `Main.kt`.
- `ProjectUpdateTest`, `DocsSyncTest` (notes for every version since 0.24.0), docs, README, CHANGELOG.

## Verify

On 2026-12-26, with the build reporting 0.28.0, on scratch apps made by each older artisan (`make:app`), all with
`:app:assembleDebug`:

| From | Result |
|---|---|
| 0.24.1 | Fails after the refresh on `visibleIf`, as its notes say; builds after the skill's 0.24.2 steps; `--done` |
| 0.25.10 | Builds straight away. Edited `BaseActivity.kt` kept + `.new`, `LIVE_ADS = true` carried over, `--done` refuses on the `.new` |
| 0.26.0 | Builds after merging the `.new`; `--done` |
| 0.27.1 | Builds; an edited pipe gets no `.new`, since nothing new was in it |
| 0.27.1, multi-module, the released 0.28.0 build (2026-12-28) | Builds, and the version moves by itself |

Found and fixed there: anim's and base's old build files missed `:config`, anim and `activity-ktx` (`wireCoreUses`,
`upgradeBaseBuild`); a git undo leaves `config/build/`, which blocked the next run (`hasMoreThanBuild`).

Not checked: the updated apps on a phone, a real project, Groovy build files, an agent finishing it alone.
