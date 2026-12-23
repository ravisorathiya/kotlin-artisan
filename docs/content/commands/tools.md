# Open, build, tools

## Consoles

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

A debug or release APK, copied into the `:ai` workspace's `release/` folder with its version in the name. Then the
`adb install` line, and an offer to install it on the connected phone.

```sh
artisan make:apk --release         # signed with your key from release/
artisan make:apk --debug           # no key needed
artisan make:apk --release --install   # install on the phone without asking
```

```tree
ai/src/main/java/ai/release/
├── .gitignore            the key, signing.properties, apk/ and aab/ stay out of git
├── README.md
├── signing.properties    storeFile, storePassword, keyAlias, keyPassword
├── upload.jks
├── developer.properties                           (your name for the file names: asked once, git-ignored)
├── apk/Ravi_PhotoCraft_v_1.2.0_12_12_2026.apk          (a debug build: ..._debug.apk)
└── aab/Ravi_PhotoCraft_v_1.2.0_12_12_2026.aab          (+ Ravi_PhotoCraft_v_1.2.0_12_12_2026_universal.apk)
```

The first `--release` build asks: **create a new key** (keytool: alias, password, your name) or **use one you
have** (its path and passwords; it's copied in). It writes `signing.properties`, and the app's build file gets a
`signingConfigs` block that reads it, marked `// artisan:signing`. Without the file (CI, another checkout) the
release builds unsigned, as before. A build file that already has its own `signingConfig` is left alone.

A release build also makes sure the app has R8 rules: `app/proguard-rules.pro` (Retrofit, Gson, enums, Lifecycle,
Glide, no `android.util.Log`, classes moved into the app's package) and `release/obfuscation-dictionary.txt`, the
names R8 gives the classes (`O0o0O...`). The dictionary is committed, so every PC builds the same. The release
build type gets `proguardFiles(...)`. A `proguard-rules.pro` with your own rules is kept; artisan's goes next to it
as `proguard-rules.pro.new`.

`adb install -r "<path>"` is printed with the full path. If the phone has the app signed with another key (a debug
build), artisan offers to uninstall it first; that removes the app's data on the phone. `artisan purge release`
takes the signing lines out of the build file. The folder stays, since a lost key can't be made again.

::: warning Back up the key
`release/` is git-ignored on purpose. Copy the `.jks` and `signing.properties` somewhere safe: without the key, Play
takes no more updates of the app.
:::

## make:aab

The bundle for the Play Store, in `release/aab/`. Next to it goes a universal APK made with bundletool, signed with
the same key, so you can install exactly what you upload. bundletool is downloaded once into artisan's own folder.

```sh
artisan make:aab --release
artisan make:aab --debug
```

## Setup and updates

```sh
artisan doctor                     # what's OK, what's missing
artisan setup                      # adb on PATH, JAVA_HOME, Tab completion
artisan self:update                # the latest release (-y skips the question)
artisan version
```

Before a generator (`make:*`, `install:skills`), artisan asks **Update first?** when a newer release is out. Enter
updates and runs the same command again on the new version (on Windows it prints the line to run again). `n` isn't
asked again for that version. Never asked with `-y`, from scripts, agents or CI.

## install:skills

How the skills connect to your code and to updates: [Agent skills](#/workspace/skills).

Puts the project's agent skills where Claude Code, Codex and Cursor load them by themselves, for the modules the
project has.

```sh
artisan install:skills                  # every agent, the skills for what this project has
artisan install:skills --agent claude   # .claude/skills/artisan-*/SKILL.md only
artisan install:skills --all            # every skill, even for modules not added yet
```

| Agent | Files |
|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` |
| Codex, other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` + the `<!-- artisan:skills -->` block in `AGENTS.md` |
| Cursor | `.cursor/rules/artisan-<name>.mdc` |

Besides one skill per module (ads, Firebase, theme, screens), every project gets: `r8-keep` (`@Keep` on classes
read by reflection, release-only crashes), `dependency-update` (libraries one group at a time), `upgrade` (AGP,
Gradle, Kotlin, targetSdk and its behaviour changes), `release-build` (switches, live ids, signing, the build that
ships), and with Firebase `remote-keys` (console values that can't break the app); a `make:app` app also gets
`testing` (ViewModel unit tests) and `figma-screen` (a Figma frame built and compared on a phone), and an app with the network module gets `network` (Retrofit APIs, `safeCall`,
`ApiResult` on screen).

Run it again after an update: unedited skills are refreshed, an edited one is kept and the new text goes next to it
as `.new`. `make:app`, `make:ads`, `make:firebase` and `make:ai` refresh installed skills by themselves.
`artisan purge skills` removes them.

## Remove what artisan made

```sh
artisan purge                       # picker of what artisan made in this project
artisan purge ads firebase          # those two (ads first: it's built on the Firebase module)
artisan purge ai --dry-run          # only show what would go
artisan purge skills                # the agent skills install:skills wrote
artisan purge all
artisan purge feature editor        # a feature make:feature wrote (its module or package, route, events)
artisan purge undo                  # put back what the last purge removed
```

| What | Removes |
|---|---|
| `ai` | The `ai/` folder and its include |
| `ads` | The `:core:integration:ads` folder, its include, the `implementation(project(...))` lines, catalog entries nothing else uses, its events in event.md |
| `firebase` | The same for `:core:integration:firebase`, plus the `Analytics...init(this)` artisan added to your Application (or the `App.kt` it created, with its `android:name`) |
| `permission` | `PermissionFlow.kt` (from make:permission, before 0.21.0) |
| `notes` | The notes workspace (your own notes) |
| `hooks` | artisan's git hooks (your own hooks come back) |
| `config` | `artisan.json`, `artisan/stubs/`, the `.gradle/artisan` cache |
| `skills` | What `install:skills` wrote: `.claude/skills/artisan-*`, `.agents/skills/artisan-*`, `.cursor/rules/artisan-*.mdc`, and artisan's block in `AGENTS.md` (the rest of the file stays) |
| `feature <name>` | A feature from `make:feature`: its module (or `feature/<name>/` package, layout, strings, manifest entry), includes, the app dependency, the route and provider lines in `boot/` (App.kt in older apps), its events |

It's careful by design:

- **It never edits your code.** When something you wrote still uses what's going (a `firebaseEvent(...)` call, an import, `BannerAds.show`, `PermissionFlow(...)`), it removes nothing and lists each `file:line`. Remove those first.
- **It shows everything first:** every file it deletes or changes, and what it leaves alone (the google-services and Crashlytics plugins, `google-services.json`, JitPack, the ad keys in `AdsConstant`).
- **It can always be undone, no git needed.** Before it deletes or changes anything, it copies every file it touches to `.gradle/artisan-purge/<time>/` (never committed). `artisan purge undo` puts the newest one back; run it again for the one before.
- It asks for `yes` before it starts (`-y` skips the question).

## Your terminal

```sh
artisan completion --install       # Tab completion
artisan hotkeys                    # Ctrl+g shortcuts
artisan hooks install              # git hooks
```

See [In your terminal](#/guide/terminal).
