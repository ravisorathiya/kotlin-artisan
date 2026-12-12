<p align="center">
  <a href="https://github.com/ravisorathiya/kotlin-artisan"><img src=".github/assets/banner.png" alt="kotlin-artisan: type a word, your Android project does the rest" width="100%"></a>
</p>

<p align="center">
  <a href="https://github.com/ravisorathiya/kotlin-artisan/releases/latest"><img src="https://img.shields.io/github/v/release/ravisorathiya/kotlin-artisan?style=flat-square&color=10b981&label=release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-8b5cf6?style=flat-square" alt="MIT license"></a>
  <img src="https://img.shields.io/badge/Java-17%2B-0ea5e9?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17+">
  <img src="https://img.shields.io/badge/Windows%20%C2%B7%20macOS%20%C2%B7%20Linux-334155?style=flat-square" alt="Windows, macOS, Linux">
</p>

<p align="center">
  <b><a href="https://ravisorathiya.github.io/kotlin-artisan/">Documentation</a></b> ·
  <b><a href="#install">Install</a></b> ·
  <a href="#setup-java-and-adb">Setup</a> ·
  <a href="#30-second-tour">30-second tour</a> ·
  <a href="#commands">All commands</a> ·
  <a href="#ai-agent-workspace">AI agent workspace</a>
</p>

# kotlin-artisan

**A code generator for Android projects, in your terminal.** One command sets up a whole piece of an app and wires
it in: a whole app on a new Studio project, with 5 core modules and its Splash, Language, Main and Settings screens
(`make:app`), Firebase with the event box, Remote Config and the debug switches (`make:firebase`), every ad format
with a fallback (`make:ads`), every language at once (`make:lang`). The setup you'd copy from your last app and adjust by
hand is generated instead, and each module's docs page walks you through wiring it, step by step. Around it: phone
switches for QA, project checks and an agent workspace. Written in Kotlin and runs anywhere a JDK runs (Windows,
macOS, Linux).

<p align="center">
  <img src=".github/assets/app.svg" alt="artisan app: a numbered picker of every phone command" width="49%" align="top">
  <img src=".github/assets/strings.svg" alt="artisan check:strings: missing translations per module and language" width="49%" align="top">
</p>

<sub>Real output from v0.2.0 on a production Android app (paths and device serial masked).</sub>

## Why

| Feature | What you get |
|---|---|
| 🏭 **Generators for whole setups** | `make:app` (a new Studio project becomes the whole app: 9 core modules by layer, a theme from one colour, Splash, Language, Main and Settings, one `Bootstrap` chain in `App.kt`, one app module or many), `make:feature` / `make:screen` (a whole MVI screen or feature module, wired with a route), `make:firebase` (Firebase BOM, `firebaseEvent`, Crashlytics, Performance, Remote Config from one-line keys and a `remote_config.json` to publish, logging, the [Event Box](https://github.com/JpOriginDev/event-box), the `ENABLE_EVENT_BOX` / `ENABLE_LIVE_AD` switches), `make:ads` (banner, native, interstitial, app open, splash, the exit sheet, GDPR consent, More Apps fallback), `make:lang` (11 languages with the Android 13 locale config), `bump`, `make:bundle` (git diff → re-apply bundle). Each one is wired into every module. Changed your mind? `purge` takes it out again. |
| ⚡ **Zero setup** | Run it anywhere inside a Gradle project. It finds the root, the modules (Kotlin or Groovy DSL), the app module, `applicationId`, version, and Firebase project by itself. |
| 📖 **Docs that wire it with you** | Each generated module has a page that reads like a wiring guide: what it sets up, the calls to add and where, how it works, what to remember. [Firebase](https://ravisorathiya.github.io/kotlin-artisan/#/integrations/firebase) · [Ads](https://ravisorathiya.github.io/kotlin-artisan/#/integrations/ads) |
| 🧰 **Easy tool setup** | Missing Java or adb? The Windows installer and `artisan setup` reuse Android Studio's JDK and SDK, or install them with `winget` / `brew`. Guide: [Setup](#setup-java-and-adb). |
| ⌨️ **Suggestions as you type** | At your normal prompt, `artisan da` shows `app:dark` in gray as you type; → accepts (PowerShell 5.1 and 7, zsh, fish). Or run `artisan` and type to search every command (`dark`, `translation`, even `drak`). `artisan app:<Tab>` completes with descriptions. |
| ⌨️ **In your terminal, not only a CLI** | Ctrl+g hotkeys (`i` install, `s` screenshot, `l` logcat...), project status in your prompt, git hooks that stop commits with event.md or translations out of sync, clickable output paths. |
| 🔢 **Pickers instead of memorising** | `artisan make`, `artisan app` and `artisan open` show just that group's commands. Leave out a value (`artisan app:font`) and it shows the choices. |
| 🎨 **Readable output** | Coloured boxed tables that fit your terminal. |
| 📱 **Phone switches for QA** | Dark/light, font scale, rotation, per-app language, screenshot, screen recording, logcat, type text, deep links, grant/revoke/reset permissions, clear data, demo status bar, mirror (scrcpy). |
| 🩺 **Project health** | Missing translations per module × language, TODO/FIXME summary, lines of code, `doctor`. |
| 🗒️ **Optional notes workspace** | Versions → phases → bugs, plans, and screenshots for a team or an AI agent: `make:plan`, `plan:set`, `make:bug`, `status`, `list:verify`. A plan's status is written once, in the plan; artisan writes the tables. |
| 🧩 **Your own commands** | Add shell commands in `artisan.json` and they show up in the pickers. |

## Install

Needs Java 17+ (Android Studio's bundled JDK works) and, for the phone commands, `adb` on your PATH. The Windows
installer sets both up for you: it reuses Android Studio's copies or installs them with `winget`. For macOS/Linux or
manual setup, see [Setup: Java and adb](#setup-java-and-adb).

**Windows (PowerShell)**
```powershell
irm https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.ps1 | iex
```

**macOS / Linux**
```sh
curl -fsSL https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.sh | sh
```

Both install `kotlin-artisan` and a short alias `artisan` into a user folder and add it to your PATH. Open a new
terminal afterwards.

### Setup: Java and adb

| What | Why | Check |
|---|---|---|
| **Java 17+** | artisan runs on the JVM (and Gradle needs it to build your app) | `java -version` |
| **adb** (platform-tools) | every `app:*` command talks to the phone through it | `adb version` |

With Android Studio installed you have both; they may just not be on your PATH. `artisan setup` fixes that: it
reuses Studio's bundled JDK (`<Android Studio>/jbr`) and the SDK's `platform-tools`, else installs them with
`winget` / `brew`. On Windows the installer offers the same (set `$env:ARTISAN_YES = '1'` to accept every offer).
By hand:

```sh
winget install -e --id EclipseAdoptium.Temurin.21.JDK; winget install -e --id Google.PlatformTools   # Windows
brew install --cask temurin@21 && brew install android-platform-tools                                 # macOS
sudo apt install openjdk-17-jdk adb                                                                    # Debian / Ubuntu
```

Or point `JAVA_HOME` at Studio's `jbr` and add `$JAVA_HOME/bin` and `<sdk>/platform-tools` to PATH. Open a new
terminal afterwards.

### Updating

```sh
artisan self:update        # downloads and installs the latest release (asks first; -y to skip)
```

artisan also checks GitHub at most once a day in the background. When a newer release exists, it prints one line
after your command: `kotlin-artisan 0.9.0 is available (you have 0.8.0). Update: artisan self:update`. The check
never slows a command by more than ~1.5 s, stays quiet when you're offline, and is off on CI. Turn it off with
`ARTISAN_NO_UPDATE_CHECK=1`.

**Before a generator** (`make:app`, `make:ads`, `make:feature`, ... and `install:skills`) artisan asks first when a
newer release is out: `artisan 0.26.0 is out (you have 0.25.0). Update first? [Y/n]`. Enter updates and runs the same
command on the new version (on Windows the update finishes after the command exits, so it prints the line to run
again). `n` keeps the old one and isn't asked again for that version. Never asked with `-y`, from scripts, agents or CI.

> Installed **0.1.0**? It doesn't have `self:update` yet, so run the install command above once. After that,
> `artisan self:update` is enough.

**From source**
```sh
git clone https://github.com/ravisorathiya/kotlin-artisan && cd kotlin-artisan
./gradlew installDist        # -> build/install/kotlin-artisan/bin/{kotlin-artisan,artisan}
```

## 30-second tour

```sh
artisan                        # type to search every command; Tab fills in, Enter runs
artisan app:<Tab>              # Tab completion with descriptions (artisan completion --install)
artisan doctor                 # Java, SDK, adb, phone, git: what's OK, what's missing
artisan setup                  # put adb on PATH + set JAVA_HOME (SDK copy, else winget/brew)
artisan make:app               # new Studio project -> the whole app: 9 core modules, a theme, 4 screens, builds
artisan make:feature editor    # :feature:editor: Activity, ViewModel, State, Action, Event, layout, wired with a route
artisan make:screen preview    # one screen in the module you pick
artisan make:firebase          # :core:integration:firebase: events, Crashlytics, Performance, Remote Config, logging, event box, wired in
artisan make:ads               # :core:integration:ads: every ad format, More Apps fallback, one call per placement
artisan make:lang              # ar bn de es fr hi ja pt ru ur zh: every string, in English to translate
artisan app:install            # build + install + launch the debug app   (or Ctrl+g i)
artisan app:reset-perms        # test the first-run permission flow again
artisan bump minor             # 1.7 -> 1.8, versionCode +1, next workflow folder
artisan hooks install          # stop commits with event.md / translations out of sync
artisan app:dark on            # dark theme on the phone   (artisan app:light to go back)
artisan app:font 1.3           # large font                (artisan app:font reset)
artisan app:rotate land        # lock landscape            (artisan app:rotate auto)
artisan app:shot               # screenshot into the notes assets folder
artisan app:logcat             # pick: this app / crashes only / your tags
artisan check:strings          # missing translations, one row per module, one column per language
artisan open:firebase crash    # Crashlytics for this project
artisan purge                  # remove what artisan made (a module, :ai, hooks): shows it all first
artisan list                   # everything
```

## Commands

| Group | Commands |
|---|---|
| — | `find [words]` `list` `version` `doctor` `setup` `completion [shell]` `hotkeys` `hooks` `bump` `init [notes]` `status` `stats` `purge [what]` |
| `self:` | `update` |
| `install:` | `skills [--agent claude\|codex\|cursor] [--all]` |
| `make:` | `app` `feature [name]` `screen [name]` `firebase` `ads` `lang [codes]` `bundle` `plan` `version` `phase` `bug [--shot]` `ai` |
| `event:` | `sheet` `box [version]` |
| `del:` | `asset` |
| `check:` | `strings [lang] [-v]` `events` `staged` `links` `assets` |
| `list:` | `verify [-md]` `plans` `todo [module] [-v]` |
| `plan:` | `set [plan] [stage]` `sync` |
| `app:` | `install` `logcat [tag]` `clean` `shot [name]` `record [name] [sec]` `lang [code]` `dark [on\|off]` `light` `font [scale]` `rotate [land\|port\|auto]` `text` `open` `grant` `revoke` `reset-perms` `clear` `demo` `mirror` |
| `open:` | `firebase [overview\|crash\|config\|analytics]` `play` `admob` `app` `studio` `report` `folder` |
| `build:` | `release [apk\|aab]` |

<p align="center">
  <img src=".github/assets/doctor.svg" alt="artisan doctor: Java, SDK, adb, phone, git and notes checks" width="49%" align="top">
  <img src=".github/assets/stats.svg" alt="artisan stats: Kotlin and Java lines per module" width="49%" align="top">
</p>

Every command explains itself: `artisan list` shows them all, and `artisan <command>` with a value left out asks
for it.

Flags: `-y` skips "yes" confirmations, `-v` shows details, `-md` prints markdown (`list:verify`).

**Output for scripts and AI agents.** In a terminal you get boxed, coloured tables. When the output goes to a
pipe, a file or an AI coding agent, tables print as compact tab-separated rows (`== Title ==`, then a header line
and the rows): about half the size, with no truncation, and ready for `cut -f2` / `awk -F'\t'`. Force it either
way with `--plain` / `--table`, or set `ARTISAN_PLAIN=1` / `ARTISAN_PLAIN=0`.
Set `ARTISAN_DEBUG=1` to get the stack trace when something fails unexpectedly.

## Configuration (optional)

`artisan init` writes an `artisan.json` with what it detected. Every key is optional:

```json
{
  "package": "com.example.app",
  "appModule": ":app",
  "notes": { "dir": "docs/notes" },
  "logcat": { "tags": ["MyTag", "OkHttp"] },
  "ignoreModules": [":benchmark"],
  "extraSources": ["*.js"],
  "hotkeys": { "u": "deploy:beta" },
  "languages": ["ar", "de", "es", "pt-BR"],
  "commands": {
    "deploy:beta": { "description": "Upload a beta to Firebase App Distribution", "run": "./gradlew appDistributionUploadRelease" }
  }
}
```

| Key | What it does |
|---|---|
| `package` | Overrides the detected `applicationId` (used by install, logcat, lang, open:app) |
| `appModule` | Which module is the app, when there's more than one `com.android.application` |
| `notes.dir` | Where the notes workspace lives (default `notes/` if it exists) |
| `logcat.tags` | Extra choices in the `app:logcat` picker |
| `ignoreModules` | Modules skipped by `stats` and `list:todo` |
| `extraSources` | Extra file globs counted by `stats` / scanned by `list:todo` |
| `hotkeys` | Change or add Ctrl+g hotkeys for this project |
| `languages` | The languages `make:lang` adds when you name none (default: ar bn de es fr hi ja pt ru ur zh) |
| `commands` | Your own commands; a name with `:` joins (or creates) a group picker |

Environment variables:

| Variable | Effect |
|---|---|
| `ARTISAN_PLAIN=1` / `0` | Force plain tab-separated output / boxed tables |
| `ARTISAN_DEBUG=1` | Print the stack trace when something fails unexpectedly |
| `ARTISAN_NO_UPDATE_CHECK=1` | No daily update check |
| `ARTISAN_NO_LIVE_HINTS=1` | No gray suggestions at the prompt |
| `ARTISAN_NO_MENU_TAB=1` | Leave PowerShell's Tab binding alone |
| `ARTISAN_NO_HOTKEYS=1` | No Ctrl+g hotkeys |
| `ARTISAN_HOTKEY_LEADER=Ctrl+k` | Another hotkey leader |
| `ARTISAN_NO_PROMPT=1` | No project status in the prompt |
| `ARTISAN_SKIP_HOOKS=1` | Git hooks do nothing |
| `ARTISAN_YES=1` | The Windows installer accepts every offer |

## Notes workspace (optional)

`artisan init notes` creates:

```text
notes/
  README.md
  workflow/v_1_0/overview.md   phase table for version 1.0
  workflow/v_1_0/phase_1.md    ## Changes / ## Bugs
  plans/                       one file per feature or fix
  assets/                      screenshots and recordings (app:shot, app:record, del:asset)
```

Then `make:plan`, `make:phase`, `make:version`, `make:bug`, `status`, `list:plans`, `list:verify`, `check:links`
and `check:assets` keep it tidy. A plan's stage lives in the plan file only: `plan:set <plan> <stage>` changes it and
rewrites the plan tables in the version overview and `MASTER_OVERVIEW.md` (`plan:sync` does just the tables). It's plain markdown, so it works for a team, or as cross-session memory for AI
coding agents.

## AI agent workspace

`artisan make:ai` adds an `:ai` Gradle module with the workspace in `ai/src/main/java/ai/`. It's visible in Android
Studio and never shipped. It's plain markdown, grouped by folder:

| Where | What goes there |
|---|---|
| `README.md` | The agent rules: a quick map, a start-here checklist, one section per folder, how to write notes, analytics sync |
| `workflow/v_1_0_alpha/` | Bug lists and feedback rounds, one `phase_N.md` each, plus `overview.md` |
| `plan/` | Plans (`make:plan <name>`: one `.md` file, its stage set with `plan:set`) and re-apply bundles (`make:bundle <feature> --since <tag>`), indexed in `plan/MASTER_OVERVIEW.md` |
| `event/event.md` | Every `firebaseEvent(...)` call, pre-filled from the app, one table per screen |
| `event/event_sheet.xlsx` | The same events as a simple sheet for product and QA (Event Name, Description). Generated, never edited by hand |
| `skill/` | Reusable how-tos every project gets: `workflow.md` (how work is tracked), `firebase_module.md`, `logging.md`, `permission.md`, `analytics_events.md`, `crash_hardening.md` |
| `scripts/` | Helper scripts agents run (rules in its README; `recolor.py` makes theme image variants) |
| `assets/` | Screenshots and recordings |

It asks only for the version folder. Run `make:ai` again in a project that already has the workspace: it adds only the missing skills, scripts and sheet. `make:ai --refresh-skills` also brings existing skills up to date. A skill you edited is never overwritten: the
new version goes next to it as `.new`.

**Your agent knows the app.** `artisan install:skills` puts the same skills where coding agents look for them, in
the project (never your global folders):

| Agent | Where |
|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` |
| Codex and other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` and a list in `AGENTS.md` (only artisan's block is touched) |
| Cursor | `.cursor/rules/artisan-<name>.mdc` |

- Only the skills for what the project has: the ads skills when there's an ads module, the app map and feature skill
  in a `make:app` app. Plus an `artisan` skill: which generator to run instead of hand-writing a screen or module,
  the checks before a commit, the phone commands. `--all` installs every one, `--agent cursor` only one agent.
- Once installed they stay current: `make:app`, `make:ads`, `make:firebase` and `make:ai` add the new module's skills
  and refresh the ones you didn't edit. An edited one is kept; the new text goes next to it as `.new`.
- `artisan purge skills` removes them.

**A whole app in one run.** `make:app` turns a new Android Studio project ("Empty Views Activity") into the app
setup you'd otherwise copy from your last one.

- **9 core modules in 3 layers:** foundation (`common`, `prefs`, `anim`, `theme`), integration (`firebase`, `ads`,
  `playstore`: one SDK each) and platform (`base`, `bootstrap`), under `:core:`. The app depends on
  `:core:platform:bootstrap` only.
- **A theme from one colour:** pick one of 12 vibrant presets or your own `#RRGGBB` (`--color teal`). The brand
  colour is the same in light and dark; only the surfaces change. Layouts use `?attr/app*` roles; one file,
  `app_colors.xml`, holds every colour.
- **One chain in `App.kt`:** `Bootstrap.setTheme(...).setAnalytics { }.setAds { }.setPlayStore { }.init(this)`.
  The ads and the event box take the theme's colours.
- **4 connected screens:** Splash (splash ad) → Language on the first launch (native ad, interstitial on Done) →
  Main (toolbar, banner, the exit sheet) ↔ Settings (language and a theme sheet; share, rate, privacy policy; the
  version, GDPR options where they apply). No ad in Settings. Changing the language or the theme doesn't flash. A
  force-update dialog shows on every screen when Remote Config says `updateNow = yes`.
- **The `:ai` workspace** too: skills, plans and every event in `event.md`.
- **Levels:** compileSdk and targetSdk 36, minSdk 26, in the app and every module. It ends with a build.
- The walk-through, every line of the wiring: [Your first app](https://ravisorathiya.github.io/kotlin-artisan/#/guide/first-app) and [Architecture](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/lifecycle).

**One app or many modules.** After the colour, `make:app` asks **Multi-module?** (Enter = no, today's single app).

- **Yes:** `:app` is the launcher (App.kt, Splash, Language, Settings, the update dialog), Main is `:feature:main`,
  and the shared business logic is in `:domain` (models, repository interfaces, `Locator`) and `:data` (their
  implementations). A feature never depends on another feature or on the app.
- **Routes, not dependencies:** a screen of another module opens with `open(Routes.SETTINGS)`. `App.kt` maps each
  route to its Activity once, in `Bootstrap.setRoutes { }`.
- **No DI library:** a data module provides each repository to `Locator`; a screen builds its ViewModel with
  `screenViewModel { handle -> EditorViewModel(handle, Locator.get()) }`. The ViewModel gets its `SavedStateHandle`
  (the Intent's extras, kept through process death) and its dependencies, with no factory class.
- **`make:feature editor`** writes `:feature:editor` (or `feature/editor` in a single-module app): `EditorActivity`,
  `EditorViewModel`, `EditorState`, `EditorAction`, `EditorEvent`, the layout with view binding, the manifest entry,
  its texts and events, the include, the app dependency and `Routes.EDITOR`. `--layers` adds its own `domain` and
  `data` modules; `--context` makes the ViewModel a `BaseAndroidViewModel` (it gets the Application).
- **`make:screen preview`** writes one screen into the module you pick. `purge feature editor` takes a feature out.
- The guide: [Modules and features](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/modules).

**Events out of the box.**

- `make:firebase` creates a `:core:integration:firebase` module, the app's **central place for Firebase**. Every Android module can use it.
  - **Contents:** one Firebase BOM for Analytics, Crashlytics, Performance, Messaging and Remote Config, plus Timber, coroutines and
    the [Event Box](https://github.com/JpOriginDev/event-box) library.
  - **Helpers:** `firebaseEvent()`, `Crash`, `RemoteConfig`, `Messaging`, `logDebug()` / `logError()` / `logging()` /
    `logFlow()`, with a settings-only `AppSwitches` and a `README.md`.
  - **Two switches:** `AppSwitches.ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD`: a QA build (event box, test ads) or the
    Play Store release (live ads and app id). Every file opens with a box and is split into `// region` blocks.
    `LOGGING_VOLUME` sets how much logcat gets. R8 strips the log calls in release, and Crashlytics gets breadcrumbs.
  - **Release guards:** a release build warns when AppSwitches isn't ready, and fails on `android.util.Log`,
    `printStackTrace()` or `println()` in app code.
  - **Wiring:** it's included in settings and added to the app and each Android library.
  - **Versions:** every one is the latest stable, fetched when you run it. If the latest Firebase needs a newer Kotlin
    than the project has, the BOM steps down to the newest one that builds.
  - **Resolved for you:** the plugins (in your style), the google-services, Crashlytics and Performance plugins when
    `google-services.json` is there, the app's compileSdk, minSdk and JVM target, and JitPack.
  - **Remote Config needs one line per key.** `var homeNativeAd by remoteAdUnit(test = "...", live = "...")` in `AdsConstant` is fetched,
    applied, updated live, and listed in a debug audit table (MATCH / OVERRIDE / MISSING / LOCAL MISSING). Each build
    writes every key to `ai/src/main/java/ai/assets/remote_config.json`: publish it in the console from a file.
  - `event:box` updates Event Box later. `make:analytics` still works as an alias.
- `make:ads` creates a `:core:integration:ads` module on top of it.
  - **Formats:** banner, native, interstitial (max shows, gap and cooldown from `AdsConstant`), app open, and splash.
  - **More Apps:** each placement falls back to your own More Apps feed when the Google ad fails, or always shows it
    when forced.
  - **One line per placement** in `AdPlacements.kt`, one call per screen: `Ads.banner(...)`, `Ads.native(...)`
    (`SMALL`, `MEDIUM`, `BIG` or `FULL`). XML layouts with a shimmer while it loads; colours and texts come from the
    app (`setColors`, `setTexts`). Placement events are named after the placement.
  - **Exit sheet and GDPR:** `ExitAdDialog.attach(this)` on the main screen; `Ads.consent(this) { }` shows the
    consent form where it applies.
  - **Premium:** `.setEnabled { !Premium.active }` turns every ad off. Running `make:ads` again updates the module.
  - **Setup:** XML views (the Compose wrappers are gone), the latest ads SDK, and `:core:foundation:common` when it's missing.
    It also checks the app still builds: a library that needs a newer compileSdk than the app has steps down to the
    newest version that fits.
- An event is two lines in the same change: `firebaseEvent("<name>")` in the code and its row in event.md.
- `check:events` compares the code and event.md both ways and checks the names: snake_case, under 30 characters.
- `artisan hooks install` stops a commit when they disagree. The hook also rebuilds `event_sheet.xlsx` and stages it,
  so the sheet always matches event.md (`event:sheet` rebuilds it by hand).

A re-apply bundle snapshots what changed into `plan/<feature>/`, so a shipped feature can be ported into a new copy
of the project without re-designing it. The notes commands find the workspace without any config.

## Contributing

Issues and PRs welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

If artisan saves you a few clicks, a ⭐ helps other Android devs find it.

## License

[MIT](LICENSE) © 2026 ravisorathiya
