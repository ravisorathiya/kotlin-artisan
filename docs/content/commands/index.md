# All Commands

You don't have to learn these. Say what you want, and artisan does it. Type in the terminal below, or pick a command and watch.

```live
make:app --color purple
make:feature editor
make:ads
app:dark on
app:font 1.5
app:rotate land
app:lang hi
app:shot home
route:list
config:show app
```

Below is every command, by what you want to do. **Tap a name to copy it**, ready to paste. Options in bold are required:
leave a value out and artisan asks for it.

::: tip Search instead
Plain `artisan` searches all of these as you type, by name, word, initials or description, and forgives typos. `artisan find dark` does the same in one go.
:::

## Generators

<!-- commands:generators -->

### Build the app

| Command | What it does |
|---|---|
| `make:app [--color <name\|#RRGGBB>] [--multi\|--single] [--no-verify] [--no-test]` | A whole app on a fresh project: :config and 12 core modules by layer, a theme from one colour, Splash, Language, Main and Settings screens and the :ai workspace, wired |
| `make:feature [name] [--layers] [--context] [--needs id,...]` | A feature: its module (or a package in a single-module app) with Activity, ViewModel, State, Action, Event and layout, wired with a route |
| `make:screen [name] [--module <path>] [--context] [--route] [--needs id,...]` | A screen in a module you pick: Activity, ViewModel, State, Action, Event and layout, with its manifest entry |
| `make:pipe [name] [--kind on-off\|one-of\|several\|value\|none] [--values A,B] [--type Long] [--when onCreate] [--doc text]` | A screen behaviour: a ScreenConfig setting, its pipe in the pipeline module, and its line in pipeline.kt |
| `make:guard [name] [--on route,route] [--doc text]` | A guard asked before screens open (Laravel middleware): its file in navigation/guards/, and `behind XGuard` on the routes you name |

### Add a service

| Command | What it does |
|---|---|
| `make:firebase [--path :core:integration:firebase] [--build] [--no-verify]` | A :core:integration:firebase module for all of Firebase (events, Crashlytics, Messaging, Remote Config; one BOM, latest versions), Timber and the Event Box, wired into every Android module |
| `make:ads [--path :core:integration:ads] [--no-verify]` | A :core:integration:ads module: banner, native, interstitial, app open, splash, exit sheet, GDPR, More Apps fallback, keys in AdsConstant; wired into every Android module |
| `make:network` | A :core:foundation:network module: one OkHttp client, Retrofit per base URL, safeCall { } → ApiResult (retries, no internet, no crash), its R8 rules; wired into every Android module |
| `make:database [--name app.db] [--tables a,b] [--columns "a=title,size:long;b=name"]` | A :core:foundation:database module (Room): asks the name, the tables and their columns; one entity and DAO per table, one database for the app (a container singleton). Again: adds tables, with their migration |
| `make:lang [codes...] [--module :x]` | Add languages: each values-xx/strings.xml gets every string, in English to translate, + the Android 13 locale config |

### Ship it

| Command | What it does |
|---|---|
| `make:apk [--release\|--debug] [--install] [--skip-tests]` | Debug or release APK into the :ai release/ folder (signing key there too), then install it |
| `make:aab [--release\|--debug] [--install] [--skip-tests]` | Play Store bundle into the :ai release/ folder, + a universal APK to install |
| `bump [patch\|minor\|major\|code]` | Raise versionName / versionCode in the app build file and start the workflow folder |

### Plan the work

| Command | What it does |
|---|---|
| `make:ai [x.y] [stage] [--refresh-skills]` | Add the :ai agent-workspace module (README, workflow, events + sheet, skills, scripts, plans, assets); on an existing one, add what's missing |
| `make:cases [kind]` | Add the edge cases of one kind of app (phone\_call), on top of the common ones every app has |
| `make:plan [name]` | New plan file: plans/&lt;name&gt;.md (plan/&lt;name&gt;.md in the :ai workspace) |
| `make:version [x.y] [stage]` | Create workflow/v\_x\_y(\_stage) with overview.md + phase\_1.md |
| `make:phase [summary]` | Create the next phase\_&lt;n&gt;.md + its overview row |
| `make:bug [--shot]` | Add a bug line to the latest phase (asks screen, area, problem); --shot attaches a phone screenshot |
| `make:bundle [feature] --since <tag\|commit>` | Snapshot what changed since a tag/commit into a plan/&lt;feature&gt;/ re-apply bundle with its apply\_bundle.ps1 |

<!-- /commands -->

More in [Generators](#/commands/generators).

## Phone

<!-- commands:phone -->

### Run and watch

| Command | What it does |
|---|---|
| `app:install` | Build + install the debug APK and launch it |
| `app:logcat [tag]` | Stream logcat: app, crashes, or a tag |
| `app:mirror` | Show and control the phone on this computer (scrcpy) |
| `app:clean` | gradlew clean (asks first) |

### Capture

| Command | What it does |
|---|---|
| `app:shot [name]` | Phone screenshot → notes assets |
| `app:record [name] [sec]` | Phone screen recording → notes assets (Enter stops) |
| `app:demo [on\|off]` | Clean status bar for store screenshots (12:00, full battery and signal) |

### Change how it looks

| Command | What it does |
|---|---|
| `app:dark [on\|off]` | Dark / light theme |
| `app:light` | Light theme |
| `app:font [scale]` | Font size, e.g. 1.3 |
| `app:rotate [land\|port\|auto]` | Lock landscape / portrait, or auto |
| `app:lang [code]` | Set the app language (Android 13+) |

### Test a flow

| Command | What it does |
|---|---|
| `app:open [url\|deeplink]` | Open a deep link / URL in the app |
| `app:text [text]` | Type text into the focused field on the phone (no clipboard) |
| `app:flag [name] [on\|off\|reset]` | Turn a feature flag (config/features.kt) on or off on the phone, debug builds only; no name lists them |
| `app:grant [permission]` | Grant one runtime permission |
| `app:revoke [permission]` | Revoke one runtime permission (the app restarts) |
| `app:reset-perms` | Revoke every permission the manifest asks for: test the first-run flow again |
| `app:clear` | Wipe the app's data (asks), then launch it fresh |

<!-- /commands -->

More in [Phone](#/commands/phone).

## Checks and lists

<!-- commands:checks -->

### Before you ship

| Command | What it does |
|---|---|
| `test [feature\|group\|class] [--filter <text>] [--compact]` | Run the tests on this computer: every test by name, passed or failed, and why it failed. --compact: a line per feature |
| `check:health [area\|issue]` | Everything to fix in one list: release switches, ad ids, routes, events, languages, modules, big files |
| `check:strings [lang] [-v]` | Missing/extra translations per module and language |
| `check:events` | firebaseEvent calls in the code vs event.md, both ways, plus names that break the rules |
| `check:skills` | The agent skills against the code: commands, files and classes they name that are gone, and skills from an older artisan |
| `check:staged` | What the pre-commit hook checks: staged firebaseEvent / string changes |
| `config:show [file]` | Every switch in config/\*.kt with its value; the ones not ready for a release flagged |
| `list:verify [-md]` | All VERIFY ON DEVICE items as a checklist |

### See what's there

| Command | What it does |
|---|---|
| `app:dashboard [--watch] [--no-open]` | The whole app on one page in your browser: screens, routes, modules, ads, events, and what to fix |
| `list:screens` | Every screen: its module, route, layout, ViewModel, events, ads, and the screens it opens |
| `route:list` | Every route: its name, the screen it opens, its module, and what it takes to open it (needs, onlyWhen, guards) |
| `list:modules` | Every module: what it uses, what uses it, its size; circles and unused ones flagged |
| `list:bindings` | What the container binds: each type, what makes it, once or each time, its provider |
| `list:pipes` | Every screen pipe: when it runs, the ScreenConfig setting it reads, the screens that set it |
| `list:placements` | Every ad placement: format, size, its ad unit and switch keys, and where it shows |
| `list:keys` | Every Remote Config key: type, default, its test and live value; the empty live ones flagged |
| `list:cases [area\|words\|id]` | The edge cases to get right, the common ones and the ones of your kind of app: by area, by words, or one in full by its id |
| `list:todo [module] [-v]` | TODO / FIXME / HACK comments in source |
| `list:plans` | Every plan with its status |

### Keep files in sync

| Command | What it does |
|---|---|
| `plan:set [plan] [stage]` | Set a plan's stage (planned, building, installed, published, blocked) and update the plan tables |
| `plan:sync` | Write the plan tables in the workflow overview and MASTER\_OVERVIEW.md from the plan files |
| `event:sheet` | Rebuild event/event\_sheet.xlsx from event.md (No., Event Name, Description, one colour per screen) |
| `event:box [version]` | Update the Event Box library to the latest version on JitPack (catalog and build files) |

### Tidy the notes

| Command | What it does |
|---|---|
| `check:links` | Links in the notes that point to a missing file |
| `check:assets` | Asset files nothing links to + links to missing assets |
| `del:asset [name...]` | Delete notes asset files (pick one, or all) |

<!-- /commands -->

More in [Checks and Lists](#/commands/checks).

## Open

<!-- commands:open -->

### In the browser

| Command | What it does |
|---|---|
| `open:firebase [overview\|crash\|config\|analytics]` | Firebase console for this project |
| `open:play` | Google Play Console |
| `open:admob` | AdMob console |
| `open:report` | Latest Gradle test/build report in the browser |

### On your computer and phone

| Command | What it does |
|---|---|
| `open:studio` | This project in Android Studio |
| `open:folder [which]` | Show a project folder in the file manager: apk, bundle, assets, plan, ... |
| `open:app` | App info screen on the phone |

<!-- /commands -->

More in [Open, Build, Tools](#/commands/tools).

## General

<!-- commands:general -->

### Find your way

| Command | What it does |
|---|---|
| `find [words]` | Search every command as you type (plain `artisan` does the same) |
| `list` | Show this list |
| `about` | The app at a glance: name, version, build tools, SDKs, what artisan set up, and whether a release is ready |
| `status` | Version, phase table and every open item |
| `stats` | Code per module, biggest files, notes totals |
| `version` | kotlin-artisan and project versions |

### Set up this computer

| Command | What it does |
|---|---|
| `setup` | adb on PATH, JAVA\_HOME and Tab completion (reuses Android Studio's copies, else winget/brew) |
| `doctor` | Check Java, SDK, adb, phone, git, notes |
| `completion [shell] [--install]` | Tab completion for powershell, bash, zsh or fish (prints it, or installs it) |
| `hotkeys` | Keyboard shortcuts: Ctrl+g then a key runs an artisan command |
| `self:update` | Update kotlin-artisan to the latest release |

### Work with your agent

| Command | What it does |
|---|---|
| `prompt [screen\|module\|area\|issue\|tests\|all] ["task"]` | A prompt for your AI agent, copied: the files, the skills and the checks for a task, or the exact fix of an issue |
| `install:skills [--agent claude\|codex\|cursor] [--all]` | Install the project's agent skills (Claude Code, Codex / AGENTS.md, Cursor) for the modules it has, and tell them this is an artisan project (CLAUDE.md, AGENTS.md) |

### Set up a project

| Command | What it does |
|---|---|
| `init [notes]` | Create artisan.json (or a notes workspace with: init notes) |
| `hooks [install\|uninstall\|status]` | Git hooks: block commits with event.md or translations out of sync |
| `project:update [--dry-run] [--done] [--from x.y.z] [--no-verify]` | Bring this project's artisan modules, workspace and agent skills up to this artisan, and list what's left to do |
| `purge [ai\|ads\|firebase\|database\|permission\|notes\|hooks\|config\|release\|skills\|feature <name>\|pipe <name>\|guard <name>\|all\|undo] [--dry-run]` | Remove what artisan generated (a module, the :ai workspace, hooks...): shows everything first, stops if your code still uses it |

<!-- /commands -->
