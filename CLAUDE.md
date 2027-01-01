# kotlin-artisan — agent rules

An `artisan`-style CLI for Android projects, in Kotlin (JVM 17). Read CONTRIBUTING.md for where things live and how
a command is written.

## Build and test

```sh
./gradlew test installDist
build/install/kotlin-artisan/bin/artisan list     # Windows: build\install\kotlin-artisan\bin\artisan.bat
```

Try a change inside a real Android project (a copy, not the original).

A feature ends **installed locally**: the build replaces the user's installed artisan (`ai/.../skill/release.md`) and
the user tests it on their own projects. Commit, push and tag only when the user says "publish". The stages are in
`ai/src/main/java/ai/README.md`.

## Where the work stands

**Direction:** artisan generates whole setups (a module and its wiring, every language at once), not single items.
Read `ai/src/main/java/ai/plan/direction.md` before adding a command or a module docs page. artisan is opinionated:
follow the convention-over-configuration rules there (`docs/content/architecture/philosophy.md`).

`ai/src/main/java/ai/` is this repo's agent workspace, the same `:ai` module `artisan make:ai` gives an Android
project (`artisan status`, `artisan list:plans` read it). Its README has the rules.

- `plan/next.md`: what to do next. "Go ahead" means: do what it says.
- `workflow/<version>/overview.md`: the roadmap and what each release holds.
- `plan/{queue,ideas,delivered}/<feature>.md` (being built: `plan/`): one per feature: decisions the user made, steps, what was verified.
- `skill/`: how this repo adds a command, updates the docs site, changes the `:ai` templates, ships a version.

Keep it current in the same change as the code.

**Only this repository.** Never edit another project. To try a command on a real Android app, ask first, then use a
copy in the scratch folder.

## A command changed: the checklist

`DocsSyncTest` fails the build on items marked ✔. The others are on you.

1. ✔ `Registry.add(...)` in `commands/<Area>.kt`, registered from `registerBuiltIns()` in `Main.kt`.
2. ✔ Its place in `DocsTables.SECTIONS` (`src/test/.../DocsTables.kt`), then `./gradlew docs`: it writes the README and
   "All commands" tables. Never edit those by hand.
3. README feature section, if it's a headline feature.
4. ✔ `docs/content/commands/<group>.md`: a `## <name>` section with an example.
5. New module or recipe page: the `.md` in `docs/content/` + ✔ its `SIDEBAR` and `SEO` entries in `docs/app.js`.
   ✔ Any page's text changed: `cd site && npm run pages`.
6. It touches the `:ai` workspace: `src/main/resources/templates/ai/` (✔ a new skill is listed in `skill/README.md`
   and the workspace `README.md`).
7. ✔ `CHANGELOG.md` entry `## x.y.z: ...` = `version` in `build.gradle.kts` (one version per feature).
   It changes generated code: `templates/upgrade/next.md` says what an existing project gets and what is left by hand
   (`<version>.md` + a line in `versions.txt` on a release ✔). `project:update` and its skill read it.
8. A test for parsing / detection / file-editing logic.
9. `ai/`: the plan's **Done**, and its stage with `artisan plan:set <plan> <stage>` (that rewrites the overview row
   and `plan/MASTER_OVERVIEW.md`; never edit those tables by hand). `ai/.../skill/workflow.md` has the rules.

Internal-only changes (tests, refactors, the workspace) need no version bump. Docs-site-only changes (`docs/`) need
none either: on "publish", commit and push to `main`, no tag (`ai/.../skill/release.md`).

## Style

- Output text: short, plain sentences. Match README and CHANGELOG wording.
- A missing value asks (`Ui.ask` / `Ui.pick`); errors are `CliError`; destructive steps go through `Ui.confirm`.
- Works on Windows, macOS and Linux. Files are edited as text: keep the project's own style (Kotlin or Groovy DSL,
  version catalog or not).
