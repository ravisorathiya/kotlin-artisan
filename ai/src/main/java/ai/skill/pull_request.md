# Skill: review and merge a pull request, fast

Use it when a pull request comes in (yours or a contributor's): a new command, a first-party package, a docs change, a
fix. The goal: an agent understands the feature in a few minutes, checks it the same way every time, and merges it
without guessing. CONTRIBUTING.md has the contributor side; this is the reviewer side.

## 1. Read the feature in this order (five minutes)

1. The description: what it sets up, and which command runs it.
2. `ai/src/main/java/ai/plan/<feature>.md` if it exists: the decisions, the steps and the verify list.
3. `ai/src/main/java/ai/plan/direction.md`: is it a whole setup (a command) or a single item (not a command)?
4. The convention checklist in `direction.md` ("Convention over configuration"): flag needed? name decides? default works?
5. The diff, file by file: the `Registry.add(...)` line, the command file, the templates, the docs.

## 2. Check the CLAUDE.md checklist (the ✔ items are tested)

- ✔ `Registry.add(...)` in `commands/<Area>.kt`, registered from `registerBuiltIns()` in `Main.kt`.
- ✔ README `## Commands` row; ✔ `docs/content/commands/<group>.md` section with an example.
- ✔ A new page: its `.md` in `docs/content/` and its `SIDEBAR` entry in `docs/app.js`.
- ✔ `CHANGELOG.md` top entry = `version` in `build.gradle.kts` (one version per feature).
- A test for parsing, detection or file-editing logic.
- It touches `:ai` templates: the new skill is listed in `ai/skill/README.md` and in `templates/ai/README.md`.
- A plan: its **Done** section and `artisan plan:set <plan> <stage>` (never edit the table by hand).

## 3. Run it (every time, the same commands)

```sh
./gradlew test installDist            # DocsSyncTest fails on a missing ✔ item
build/install/kotlin-artisan/bin/artisan list
```

Then try the feature in a copy of an Android project in the scratch folder, never in a real app without asking.

## 4. Decide

- **Merge** when: the checklist holds, the tests pass, the feature matches its plan, and the docs describe what the code does.
- **Ask for changes** when: a ✔ item is missing, a generator writes one item instead of a setup, or a default needs a flag.
- **Close** when: it adds a single item (a string, an event row, a screen), or it breaks the convention without a reason.

Say the decision in one line, with the reason and the file that shows it.

## 5. Merge

- Merge only when the user says so, unless the user already told you to merge.
- Use the repo's own commit message style. End the commit message with the attribution line the session gives you.
- Never force-push a contributor's branch.
