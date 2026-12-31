# Open, Build, Tools

Writing the app is only part of the day. The rest is opening the right console, building a file for the testers, finding a key
from last year. These commands are for that part.

## Consoles

The page you need is always four clicks deep. These open it:

```sh
artisan open:firebase              # overview
artisan open:firebase crash        # Crashlytics
artisan open:firebase config       # Remote Config
artisan open:firebase analytics    # Analytics
artisan open:play                  # Google Play Console
artisan open:admob                 # AdMob console
```

`open:firebase` reads the project id from `app/google-services.json`, so it opens this app's project directly.

## On the computer

The same for things on your own disk:

```sh
artisan open:studio                # this project in Android Studio
artisan open:report                # the latest Gradle test/build report in the browser
artisan open:folder                # pick a folder
artisan open:app                   # the app's info screen on the phone
```

| `open:folder` | Opens |
|---|---|
| `apk` | Built APKs (debug + release) |
| `bundle` | Built AABs |
| `assets` | Notes screenshots and recordings |
| `workflow` | Notes: the latest version folder |
| `plan` | Plans and re-apply bundles |
| `res` | App resources |
| `reports` | Gradle reports |
| `root` | The project folder |

## make:apk

Builds an APK, signs it, and puts it in `ai/src/main/java/ai/release/apk/` with your name, the app, the version and the date in
its name. The whole walk, first question to last: [Build an APK or AAB](#/recipes/build).

```sh
artisan make:apk --release             # signed with your key from release/
artisan make:apk --debug               # no key needed
artisan make:apk --release --install   # install on the phone without asking
```

A release runs [the tests](#/commands/checks#test) first and stops when one fails, so a bug you already have a test for can't ship. In a hurry, and
you know why it's red? `--skip-tests` builds anyway.

The first `--release` changes these, once:

- **The key:** creates one or copies yours into `release/`, with `signing.properties` next to it. Git ignores both.
- **The app's build file:** gets a `signingConfigs` block that reads that key. On a computer without the key, like your CI, the
  release builds unsigned. A build file with its own `signingConfig` is left alone.
- **R8 rules:** `app/proguard-rules.pro` and the obfuscation dictionary, when the app has none. Your own rules are kept, and
  artisan's go next to them as `proguard-rules.pro.new`.

`artisan purge release` takes the signing lines out of the build file. The folder stays, since a lost key can't be made again.

## make:aab

Builds the bundle the Play Store wants into `release/aab/`. You can't install a bundle on a phone, so a universal APK with the same
key goes next to it:

```sh
artisan make:aab --release
artisan make:aab --debug
```

bundletool makes that APK. It's downloaded once, into artisan's own folder. What to check before you upload:
[Ship a Release](#/recipes/release).

## Setup and updates

When a command doesn't work, or a new artisan is out:

```sh
artisan doctor                     # what's OK, what's missing
artisan setup                      # adb on PATH, JAVA_HOME, Tab completion
artisan self:update                # the latest release (-y skips the question)
artisan version
```

You don't have to remember to update. Before a generator, artisan asks **Update first?** when a newer release is out, because a
newer artisan writes newer code. Enter updates and runs your command again (on Windows it prints the line to run). Say `n`, and it
won't ask again for that version. It never asks with `-y`, from scripts, agents or CI.

## project:update

A new artisan writes newer code, but your project still has the old one. This command moves everything artisan made in the
project to this version: the core modules, the `:ai` workspace and the agent skills.

```sh
artisan project:update              # refresh, build, and list what's left
artisan project:update --dry-run    # what would change since the project's version; changes nothing
artisan project:update --done       # the .new files are merged and the steps are done
```

| Option | What it does |
|---|---|
| `--from 0.25.10` | The version the project is on, when `artisan.json` doesn't say and the estimate is wrong |
| `--no-verify` | Skips the build at the end |
| `-y` | No question first (an agent needs it) |

Files you edited are kept, and your config values never change. The whole walk, and the notes of each version:
[Keep a Project Up to Date](#/recipes/update).

## prompt

Your agent is only as good as what you tell it. This tells it the files, the skills and the checks, and copies that for you:

```sh
artisan prompt                                        # asks what it is for
artisan prompt gallery "add a favourite button"       # a screen and a task
artisan prompt :domain "move the photo rules here"    # a module and a task
artisan prompt "add a dark mode switch in settings"   # the whole app and a task
artisan prompt ads                                    # what is wrong with the ads, and the fix
artisan prompt release-EVENT_BOX                      # one issue, by its id
artisan prompt tests                                  # what failed in the last artisan test
artisan prompt all                                    # everything check:health wants fixed
```

- **A name** is a screen (`gallery` or `GalleryActivity`), a module, an area of [`check:health`](#/commands/checks#what-to-fix) or an issue. The rest is the task.
- **Skills** are picked from the words of your task and the parts of the screen, three at most.
- **At a terminal** it's copied, and you see the first lines. In a pipe, or run by an agent, it prints only the prompt:

```sh
artisan prompt ads > prompt.md
```

A generator and a check end with the prompt that comes next, so you rarely have to look this up. The idea behind it:
[You and Your Agent](#/workspace/agent).

## install:skills

An agent that doesn't know your project invents its own style. The skills tell it how this one works. This command puts them where
Claude Code, Codex and Cursor look, for the modules the project has:

```sh
artisan install:skills                  # every agent, the skills for what this project has
artisan install:skills --agent claude   # .claude/skills/artisan-*/SKILL.md only
artisan install:skills --all            # every skill, even for modules not added yet
```

Each agent reads its own folder:

| Agent | Files |
|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` + the `<!-- artisan:skills -->` block in `CLAUDE.md` |
| Codex, other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` + the `<!-- artisan:skills -->` block in `AGENTS.md` |
| Cursor | `.cursor/rules/artisan-<name>.mdc` |

The block tells an agent what artisan is, to look for a command first, and to read the edge cases and keep the plans by itself. The rest of both
files is yours. A `CLAUDE.md` that already has `@AGENTS.md` is left alone. `make:app` runs this for you.

Which skill is for what, and how they reach your agent: [Agent Skills](#/workspace/skills).

`project:update` refreshes them too. Unedited skills are replaced, an edited one is kept and the new text goes next to it
as `.new`. `make:app`, `make:ads`, `make:firebase` and `make:ai` refresh installed skills by themselves.
`artisan purge skills` removes them.

## Remove what artisan made

Changed your mind? What artisan wrote, it can take out again:

```sh
artisan purge                       # picker of what artisan made in this project
artisan purge ads firebase          # those two (ads first: it's built on the Firebase module)
artisan purge ai --dry-run          # only show what would go
artisan purge skills                # the agent skills install:skills wrote
artisan purge all
artisan purge feature editor        # a feature make:feature wrote (its module or package, route, events)
artisan purge undo                  # put back what the last purge removed
```

Each one removes the whole setup, not only the folder:

| What | Removes |
|---|---|
| `ai` | The `ai/` folder and its include |
| `ads` | The `:core:integration:ads` folder, its include, the `implementation(project(...))` lines, catalog entries nothing else uses, its events in event.md |
| `firebase` | The same for `:core:integration:firebase`, plus the `Analytics...init(this)` artisan added to your Application (or the `App.kt` it created, with its `android:name`) |
| `permission` | `PermissionFlow.kt` (from make:permission, before 0.21.0) |
| `notes` | The notes workspace (your own notes) |
| `hooks` | Artisan's git hooks (your own hooks come back) |
| `config` | `artisan.json`, `artisan/stubs/`, the `.gradle/artisan` cache |
| `skills` | What `install:skills` wrote: `.claude/skills/artisan-*`, `.agents/skills/artisan-*`, `.cursor/rules/artisan-*.mdc`, and artisan's block in `CLAUDE.md` and `AGENTS.md` (the rest of the files stays) |
| `feature <name>` | A feature from `make:feature`: its module (or `feature/<name>/` package, layout, strings, manifest entry), includes, the app dependency, the route and provider lines in `boot/` (App.kt in older apps), its events |

A command that deletes files should make you nervous. This one is careful by design:

- **It never edits your code.** When something you wrote still uses what's going (a `firebaseEvent(...)` call, an import, `BannerAds.show`, `PermissionFlow(...)`), it removes nothing and lists each `file:line`. Remove those first.
- **It shows everything first:** every file it deletes or changes, and what it leaves alone (the google-services and Crashlytics plugins, `google-services.json`, JitPack, the ad keys in `AdsConstant`).
- **It can always be undone, no git needed.** Before it deletes or changes anything, it copies every file it touches to `.gradle/artisan-purge/<time>/` (never committed). `artisan purge undo` puts the newest one back; run it again for the one before.
- It asks for `yes` before it starts (`-y` skips the question).

## Find a command

You know what you want, not what it's called:

```sh
artisan                            # search every command as you type
artisan find dark                  # the same search, in one go
```

It looks at names, words, initials and descriptions, and forgives typos.

## Your terminal

The commands get quicker to type once your shell knows them:

```sh
artisan completion --install       # Tab completion
artisan hotkeys                    # Ctrl+g shortcuts
artisan hooks install              # git hooks
```

What each of them does: [In Your Terminal](#/guide/terminal).
