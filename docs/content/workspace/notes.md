# Notes workspace

Where did you write down that bug from Tuesday? In a chat, probably. This is a lightweight place for versions, phases, bugs, plans and screenshots, in plain Markdown next to the code. It's useful for a team, or as cross-session memory for an AI agent. The [AI agent workspace](#/workspace/ai) is the bigger version, and the notes commands work with either one.

```sh
artisan init notes
```

```text
notes/
  README.md
  workflow/v_1_0/overview.md   phase table for version 1.0
  workflow/v_1_0/phase_1.md    ## Changes / ## Bugs
  plans/                       one file per feature or fix
  assets/                      screenshots and recordings (app:shot, app:record, del:asset)
```

Use another folder with `notes.dir` in [artisan.json](#/guide/configuration).

## A version, phase by phase

::: steps
### Start a version

A version gets a folder, and its first round of work:

```sh
artisan make:version 1.1          # workflow/v_1_1/ with overview.md + phase_1.md
```

`artisan bump minor` starts the next one for you when you raise the app version.

### Log bugs as you test

You find a bug with the phone in your hand. Write it down before you forget how you got there:

```sh
artisan make:bug                  # asks screen, area and problem
artisan make:bug --shot           # and attaches a fresh phone screenshot
```

### Close a round, open the next

When the list is done and the testers come back with a new one, that's the next phase:

```sh
artisan make:phase "Login fixes"  # phase_2.md + its row in overview.md
```

### See where things stand

Back after a week? Two commands bring you up to date:

```sh
artisan status                    # version, phase table and every open item
artisan list:verify               # every VERIFY ON DEVICE item, as a checklist
```
:::

## Plans

Some work is bigger than a bug. Give it a plan:

```sh
artisan make:plan offline-mode    # plans/offline-mode.md
artisan plan:set offline-mode building
artisan list:plans                # every plan with its status
```

A plan is one flat Markdown file. Its header holds the version, the release folder, the stage and a one-line
summary. That's the only place a stage is written: `plan:set` changes it and rewrites the plan tables in
`workflow/<v>/overview.md` and `MASTER_OVERVIEW.md` (between `<!-- artisan:plans -->` markers; the rest of those files
is yours). `plan:sync` rewrites just the tables.

```md
# Offline mode

Version: 1.4.0
Workflow: v_1_4
Summary: Lists open from the cache with no network
Status: `[~]` (2026-12-12)
```

Stages: `planned` `[ ]`, `building` `[~]`, `installed` `[~] INSTALLED LOCALLY`, `published` `[x]`, `blocked` `[-]`. To bundle a shipped feature for re-applying elsewhere, use `make:bundle`.

## Keep it tidy

Notes rot: a file is renamed, a screenshot stays behind. These find both:

```sh
artisan check:links               # links to files that don't exist
artisan check:assets              # screenshots nothing links to, and links to missing ones
artisan del:asset                 # delete assets (pick one, or all)
artisan open:folder assets
```
