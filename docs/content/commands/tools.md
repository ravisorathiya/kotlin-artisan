# Open, build, tools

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

A tester wants the app today. Gradle builds an APK, somewhere deep in `build/`, called `app-release.apk` like all the others. This
command puts it in the `:ai` workspace's `release/` folder, with your name, the app, the version and the date in its name. Then it
offers to install it on the connected phone:

```sh
artisan make:apk --release         # signed with your key from release/
artisan make:apk --debug           # no key needed
artisan make:apk --release --install   # install on the phone without asking
```

Everything a release needs is in that one folder, the key too:

```tree
ai/src/main/java/ai/release/
├── .gitignore            The key, signing.properties, apk/ and aab/ stay out of git
├── README.md
├── signing.properties    storeFile, storePassword, keyAlias, keyPassword
├── upload.jks
├── developer.properties                           Your name for the file names: asked once, git-ignored
├── apk/Ravi_PhotoCraft_v_1.2.0_12_12_2026.apk          A debug build ends in _debug.apk
└── aab/Ravi_PhotoCraft_v_1.2.0_12_12_2026.aab          Next to it: the same name, ending in _universal.apk
```

**The key.** The first `--release` build asks: **create a new key**, or **use one you have**. It writes `signing.properties`, and
the app's build file gets a `signingConfigs` block that reads it. On a computer without that file, like your CI, the release
builds unsigned, as before. A build file that already has its own `signingConfig` is left alone.

**R8 rules.** R8 shrinks the app by removing and renaming code, and some libraries break when it goes too far. So a release build
makes sure the app has `app/proguard-rules.pro` with the usual exceptions (Retrofit, Gson, enums, Lifecycle, Glide), and an
obfuscation dictionary in `release/`. Your own rules are kept: artisan's then go next to them as `proguard-rules.pro.new`.

**On the phone.** Android refuses an app signed with another key, like the debug build you had there. artisan offers to
uninstall that one first, which removes its data on the phone. You also get the `adb install` line, to run yourself.

`artisan purge release` takes the signing lines out of the build file. The folder stays, since a lost key can't be made again.

::: warning Back up the key
`release/` is git-ignored on purpose. Copy the `.jks` and `signing.properties` somewhere safe: without the key, Play
takes no more updates of the app.
:::

## make:aab

The Play Store wants a bundle, not an APK, and you can't install a bundle on a phone. So how do you test exactly what you
upload? This command makes both: the bundle in `release/aab/`, and next to it a universal APK with the same key:

```sh
artisan make:aab --release
artisan make:aab --debug
```

bundletool makes that APK. It's downloaded once, into artisan's own folder. Everything else a release needs is in
[Ship a release](#/recipes/release).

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
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` |
| Codex, other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` + the `<!-- artisan:skills -->` block in `AGENTS.md` |
| Cursor | `.cursor/rules/artisan-<name>.mdc` |

Which skill is for what, and how they reach your agent: [Agent skills](#/workspace/skills).

Run it again after an update: unedited skills are refreshed, an edited one is kept and the new text goes next to it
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
| `skills` | What `install:skills` wrote: `.claude/skills/artisan-*`, `.agents/skills/artisan-*`, `.cursor/rules/artisan-*.mdc`, and artisan's block in `AGENTS.md` (the rest of the file stays) |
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

What each of them does: [In your terminal](#/guide/terminal).
