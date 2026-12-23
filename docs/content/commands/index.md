# All commands

Every command, grouped. Run `artisan list` for the same list in your terminal, or `artisan <group>` (e.g. `artisan app`) for a picker of one group. Leave out a value and artisan asks for it.

::: tip Search instead
Plain `artisan` searches all of these as you type, by name, word, initials or description, and forgives typos. `artisan find dark` does the same in one go.
:::

## General

| Command | What it does |
|---|---|
| `find [words]` | Search every command as you type (plain `artisan` and `artisan ?` do the same) |
| `list` | Show every command |
| `version` | kotlin-artisan and project versions |
| `doctor` | Check Java, SDK, adb, phone, git, notes |
| `setup` | adb on PATH, JAVA_HOME and Tab completion (reuses Android Studio's copies, else winget/brew) |
| `init [notes]` | Create artisan.json (or a notes workspace with `init notes`) |
| `self:update` | Update kotlin-artisan to the latest release (generators offer it first) |
| `install:skills [--agent claude\|codex\|cursor] [--all]` | Install the project's agent skills for Claude Code, Codex / AGENTS.md and Cursor |
| `completion [shell] [--install]` | Tab completion for powershell, bash, zsh or fish (prints it, or installs it) |
| `hotkeys` | Keyboard shortcuts: Ctrl+g then a key runs an artisan command |
| `hooks [install\|uninstall\|status]` | Git hooks: block commits with event.md or translations out of sync |
| `status` | Version, phase table and every open item |
| `stats` | Code per module, biggest files, notes totals |
| `about` | The app at a glance: name, version, AGP, SDKs, what artisan set up, and whether a release is ready |
| `purge [ai\|ads\|firebase\|database\|permission\|notes\|hooks\|config\|skills\|feature <name>\|pipe <name>\|all\|undo] [--dry-run]` | Remove what artisan generated: shows everything first, stops if your code still uses it |
| `bump [patch\|minor\|major\|code]` | Raise versionName / versionCode in the app build file and start the workflow folder |

## Phone: `app:`

| Command | What it does |
|---|---|
| `app:install` | Build + install the debug APK and launch it |
| `app:logcat [tag]` | Stream logcat: app, crashes, or a tag |
| `app:clean` | gradlew clean (asks first) |
| `app:shot [name]` | Phone screenshot → notes assets |
| `app:record [name] [sec]` | Phone screen recording → notes assets (Enter stops) |
| `app:lang [code]` | Set the app language (Android 13+) |
| `app:dark [on\|off]` | Dark / light theme |
| `app:light` | Light theme |
| `app:font [scale]` | Font size, e.g. 1.3 |
| `app:rotate [land\|port\|auto]` | Lock landscape / portrait, or auto |
| `app:text [text]` | Type text into the focused field on the phone (no clipboard) |
| `app:open [url\|deeplink]` | Open a deep link / URL in the app |
| `app:grant [permission]` | Grant one runtime permission |
| `app:revoke [permission]` | Revoke one runtime permission (the app restarts) |
| `app:flag [name] [on\|off\|reset]` | Turn a feature flag on or off on the phone (debug builds only); no name lists them |
| `app:reset-perms` | Revoke every permission the manifest asks for: test the first-run flow again |
| `app:clear` | Wipe the app's data (asks), then launch it fresh |
| `app:demo [on\|off]` | Clean status bar for store screenshots (12:00, full battery and signal) |
| `app:mirror` | Show and control the phone on this computer (scrcpy) |

More in [Phone](#/commands/phone).

## Generators: `make:`

| Command | What it does |
|---|---|
| `make:lang [codes...] [--module :x]` | Add languages: each values-xx/strings.xml gets every string, in English to translate, + the Android 13 locale config |
| `make:firebase [--path :core:integration:firebase] [--build] [--no-verify]` | A :core:integration:firebase module for all of Firebase, Timber and the Event Box, wired into every Android module (alias `make:analytics`) |
| `make:ads [--path :core:integration:ads] [--no-verify]` | A :core:integration:ads module: banner, native, interstitial, app open, splash, the exit sheet, GDPR consent, More Apps fallback |
| `make:database [--name app.db] [--tables a,b] [--columns "a=title,size:long"]` | A :core:foundation:database module (Room): asks the name, the tables and their columns; one entity and DAO per table, one `AppDatabase` bound in the container. Again: adds tables with their migration |
| `make:network` | A :core:foundation:network module: one OkHttp client, Retrofit per base URL, `safeCall { }` -> `ApiResult` (retries, no internet, no crash), its R8 rules |
| `make:app [--color <name\|#RRGGBB>] [--multi\|--single] [--no-verify]` | A new Studio project becomes the whole app: :config and 11 core modules by layer, a theme from one colour, Splash, Language, Main, Settings, the update dialog and the `:ai` workspace, wired; one app module or many (`:feature:main`, `:domain`, `:data`) |
| `make:feature [name] [--layers] [--context]` | A feature: its module (or a package in a one-module app) with Activity, ViewModel, State, Action, Event and layout, wired with a route. `--layers`: presentation, domain and data modules side by side |
| `make:screen [name] [--module <path>] [--context] [--route]` | One screen in the module you pick, with its manifest entry, texts and events |
| `make:pipe [name] [--kind ...] [--values A,B] [--type Long] [--when onCreate]` | A screen behaviour: a ScreenConfig setting, its pipe (:core:platform:pipeline), and its line in pipeline.kt |
| `make:bundle [feature] --since <tag\|commit>` | Snapshot what changed into a plan/&lt;feature&gt;/ re-apply bundle with its apply_bundle.ps1 |
| `make:ai [x.y] [stage] [--refresh-skills]` | Add the :ai agent-workspace module; on an existing one, add what's missing |
| `make:plan [name]` | New plan file: plans/&lt;name&gt;.md (plan/&lt;name&gt;.md in the :ai workspace) |
| `make:version [x.y] [stage]` | Create workflow/v_x_y(_stage) with overview.md + phase_1.md |
| `make:phase [summary]` | Create the next phase_&lt;n&gt;.md + its overview row |
| `make:bug [--shot]` | Add a bug line to the latest phase; `--shot` attaches a phone screenshot |

More in [Generators](#/commands/generators).

## Checks and lists

| Command | What it does |
|---|---|
| `check:strings [lang] [-v]` | Missing/extra translations per module and language |
| `check:events` | firebaseEvent calls in the code vs event.md, both ways, plus names that break the rules |
| `check:staged` | What the pre-commit hook checks: staged firebaseEvent / string changes |
| `check:links` | Links in the notes that point to a missing file |
| `check:assets` | Asset files nothing links to + links to missing assets |
| `list:todo [module] [-v]` | TODO / FIXME / HACK comments in source |
| `list:verify [-md]` | All VERIFY ON DEVICE items as a checklist |
| `list:plans` | Every plan with its status |
| `list:pipes` | Every screen pipe: its hooks, the ScreenConfig setting it reads, the screens that set it |
| `config:show [file]` | Every switch in the config folder with its value; the ones not ready for a release flagged |
| `route:list` | Every route: its Routes constant, the Activity it opens, the module that Activity is in |
| `plan:set [plan] [stage]` | Set a plan's stage (planned, building, installed, published, blocked) and update the plan tables |
| `plan:sync` | Write the plan tables in the workflow overview and MASTER_OVERVIEW.md from the plan files |
| `event:sheet` | Rebuild event/event_sheet.xlsx from event.md |
| `event:box [version]` | Update the Event Box library to the latest version on JitPack |
| `del:asset [name...]` | Delete notes asset files (pick one, or all) |

More in [Checks and lists](#/commands/checks).

## Open and build

| Command | What it does |
|---|---|
| `open:firebase [overview\|crash\|config\|analytics]` | Firebase console for this project |
| `open:play` | Google Play Console |
| `open:admob` | AdMob console |
| `open:app` | App info screen on the phone |
| `open:studio` | This project in Android Studio |
| `open:report` | Latest Gradle test/build report in the browser |
| `open:folder [which]` | A project folder in the file manager: apk, bundle, assets, workflow, plan, res, reports, root |
| `make:apk [--release\|--debug] [--install]` | Debug or release APK into the :ai `release/` folder (signing key there too), then install it |
| `make:aab [--release\|--debug] [--install]` | Play Store bundle into the :ai `release/` folder, + a universal APK to install |

More in [Open, build, tools](#/commands/tools).
