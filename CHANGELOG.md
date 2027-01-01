# Changelog

## 0.31.1: sorted plans, and config/database.kt

- **A long `plan/` can sort itself.** Make the folders `queue/` and `delivered/` (and `ideas/` for what is parked) in it and run `artisan plan:sync`: every plan goes to the
  folder of its stage, and the links in the workspace follow. After that `plan:set` moves a plan, `make:plan` starts in `queue/`, and `MASTER_OVERVIEW.md` has a table per
  folder. What is being built stays on top. A `plan/` without those folders works as before.
- **Fixed: `config:show` and the dashboard left out `config/database.kt`**, the file `make:database` writes. Its name and `DESTRUCTIVE_IN_DEBUG` are listed now, and
  `config:show database` works.

## 0.31.0: edge cases, and ads right to left

- **Ads follow right-to-left languages.** In Arabic and Urdu the native ads, their shimmers and the More Apps views mirror with the app. Google's "i" stays at the top right,
  with nothing under it. `project:update` and `make:ads` edit the ad layouts `make:app` put in your app; one you restyled is left alone, with a note.
  `make:app` makes sure the manifest has `android:supportsRtl="true"`.
- **No empty hole in an ad without a picture.** An icon or image that is missing or can't be loaded is hidden, on Google's natives and on the More Apps cards.
- **Fixed: a crash in a `make:app` app when a More Apps card took the place of a native ad.** The card layouts had the wrong root view, and one missed a view the ads module needs. `project:update` and `make:ads` fix them.
- **207 edge cases in every new app.** `make:app` and `make:ai` add them to the workspace, `test/cases/`, one file per area: search, offline, permissions, ads,
  dialogs, bottom sheets, selection and more. `test/cases/app.md` is for the ones only your app has, and artisan never overwrites it.
- **Your kind of app has its own.** `artisan make:cases phone_call` adds 31 cases for apps that make, name, block or record calls, and says which common cases change there.
  An app that already asks for call permissions gets them with `project:update`. Your own set for another kind goes in `test/cases/apps/`.
- **`artisan list:cases`**: the areas, the cases of one (`list:cases search`), by words, or one in full (`list:cases TC-107`).
- **Your agent knows them while it builds.** A new skill, `edge-cases`, says which to cover and how. `artisan prompt` names the files that fit the task, and
  `make:feature` and `make:screen` end with them.
- **Your agent knows this is an artisan project.** `make:app` now writes `CLAUDE.md`, `AGENTS.md` and the agent skills itself. They say what artisan is and to look for a
  command first. `install:skills` adds the same part to `CLAUDE.md` in an app you already have. Your own text stays.
- **The agent keeps the workflow.** It opens the plan, moves its stage and writes down bugs without being asked. Only `published` waits for you.
- **A screen that asks for something nobody binds is found before a user opens it.** `check:health` reads every `Container.get()` and `inject()`, and says which class asks,
  where, and the line to add. `list:bindings` shows who asks for each binding.
- **`artisan check:skills`** compares your agent's skills with the code: commands, files and classes they name that are gone, and skills from another artisan version.
- **`--json`** on every `list:` and `check:` command, and on `about`, `status`, `stats`, `version`, `config:show` and `route:list`: one JSON document, for an agent or a script.

## 0.30.0: proven code

- **The code artisan writes comes with tests that pass.** `make:app` brings tests for the container, the flags, network calls, remote values, ad
  pacing, the screen base, Splash, Language and Settings. `make:feature` and `make:screen` bring the screen's own. They run on your computer, with no phone.
- **`:core:platform:testing`**: `ScreenRule` makes a screen's ViewModel on the test's own clock. A test reads like what the user does:
  `start()`, `send(EditorAction.Refresh)`, `rotate()`, `after(5_000)`.
- **`make:feature --layers` writes a fake repository** next to the real one: give it data, make it fail, make it slow. The new screen handles a
  failed load, and a double tap on refresh loads once.
- **`artisan test`** runs them and names every one, PASS or FAIL, grouped by feature. What failed is explained at the end: the expected and the real value, and the line. `artisan test editor`,
  `artisan test editor data` or `--filter "no internet"` runs a part; `--compact` is a line per feature.
- **You watch the tests run.** In a terminal `artisan test` is live: the test that runs now, a tick as each one finishes, and a bar with how many are left.
- **Tests on the dashboard.** `app:dashboard` has a Tests page: PASS or FAIL per feature, every test by name, and a failure opened with both values, the line and `$ copy prompt`.
- **A failed test becomes a prompt.** `artisan prompt tests` copies the test, the values, the line that broke and the files it tests, for your agent. Tests that broke for
  one reason are one thing to fix.
- **Main no longer asks for notifications.** A new app opened with that question before the user knew why. The manifest line stays, so ask when it makes sense
  (the skill `permission.md` has the flow).
- **`make:app` ends with its own tests**, all green before you wrote a line (`--no-test` skips them).
- **A release build runs the tests first** and stops when one fails (`make:apk`, `make:aab`; `--skip-tests` builds anyway).
- **`ContainerWiringTest`** makes everything `Providers.kt` lists. A binding you forgot, or two that need each other, fails there and not on a user's phone.
- **Splash, Language and Settings take what they need in the constructor**, so a test can pass its own.
- **A skill for a new battery.** `artisan prompt "add a battery: reminders"` tells your agent where a new core module goes: the layer, the names, the switch, the
  `Bootstrap` step, the tests. What it does is up to the agent, and you check five things at the end. New docs page: Add a Battery.
- **Fixed: a screen's first load never showed that it was loading.** The state now reaches the screen while the load runs. The tests found it.
- **Fixed: the splash bar could miss a change** while an ad covered the screen.
- **`make:app` uses compileSdk and targetSdk 37, minSdk 28 and Kotlin 2.5.0**, and raises the libraries Android Studio's template brought to their latest version.
- **Docs:** the home page shows one feature from `make:app` to its test, a tab per file next to the project's folders, and the switches of `config/` to flip. The text is set in Instrument Sans.
- `make:app` and `make:feature` ask for each library's latest version once, and again when the answer was slow.
- **No more Java warnings** above every command on Java 24 and up.

## 0.29.0: a prompt for your agent

- **`artisan prompt`**: a prompt for your AI agent, copied and ready to paste. `artisan prompt gallery "add a favourite button"` has the
  screen's files, route, ads and events, the skills for the job and the checks to run. `artisan prompt ads` has what is wrong with the ads and the
  exact fix; `artisan prompt all` has everything `check:health` wants fixed. Without a name it asks. In a pipe it prints only the prompt.
- **Commands, prompts, skills and checks name each other.** A generator ends with the prompt to go on. `check:events`, `check:strings`,
  `check:staged` and `check:health` end with the prompt that fixes what they found. Every skill ends with **Connected**: where to start, its commands, its check, and the
  skills next to it.
- **Copy a prompt on the dashboard.** There, `$ copy prompt` next to an issue opens a terminal with everything an agent needs
  to fix it, already copied: the file, the line, the old and new code, the reason and the check. One button takes a whole area, or everything
  you see. What only you know, like an ad unit id, is marked, so the agent asks and doesn't guess.
- **`artisan check:health ads`** lists one area.
- `make:network` and `make:database` bring their agent skills by themselves, as `make:ads` does.
- **Copy a screen's context.** `$ copy context` on a screen or a module copies its files, route, ads, events and open issues. Add your task at the end.
- **New docs.** The home page shows how you, artisan and your agent build one feature together. "See It Run", behind the `>_` in the header, plays the
  commands by group in a terminal. "You and Your Agent" tells how commands, prompts, skills and checks connect.

## 0.28.0: see your whole app

- **`artisan app:dashboard`**: the whole app on one page in your browser. It opens on a map of your screens and the taps between them, then
  a panel for each part: health, modules, ads, events, languages, config, routes, the container, the pipeline, plans. `Ctrl+K` finds anything,
  every panel names the command behind it, and a page exports as CSV or fills the screen for a demo. `--watch` keeps it up to date while you code. No server: it's a file in the workspace's `dashboard/` folder, which git ignores.
- **`artisan check:health`**: every check in one list, the worst first: release switches, empty ad ids, routes that open
  nothing, events, languages, modules in a circle, files over 1,000 lines. On the dashboard each issue has a **?**: it plays the
  fix in an editor like Android Studio, with your own code. The file lights up in the project tree, the line is found, the change is typed in.
- **See what the app is made of**: `list:screens`, `list:modules`, `list:bindings`, `list:placements` and `list:keys`.
- **`artisan project:update`**: moves a whole project to this artisan in one go. It refreshes every module artisan made
  (prefs, animation, Play Store and bootstrap too, which no command did), the `:ai` workspace and the agent skills, builds the app, and lists what's left:
  the `.new` files to merge and the steps to do by hand. `--dry-run` shows it first, `--done` closes it.
- **A migration skill, `project-update`** (`install:skills`): what changed between the project's version and the new one,
  and the steps to finish, so an agent can do the rest. Ask it: "finish the artisan update".
- **The project knows its version.** `"artisan"` in `artisan.json`, written by `make:app` and `project:update`. `about`, `version`
  and `doctor` show it. An older project gets an estimate from its files (`--from x.y.z` corrects it).
- **Fewer `.new` files.** A file you edited gets one only when artisan's own version of it changed. Move the
  `artisan:managed` line over when you merge.
- **Questions are easier to read.** Each one has room around it: the question, a short line that explains it and says what Enter
  does, and a `>` to type after. Scripts and agents still get one line.
- `artisan init` works when `artisan.json` holds only the version.
- **Usage lines say what you can type.** `purge` lists `database`, `app:rotate` lists `land|port|auto`, and
  `open:firebase` lists its pages, in `artisan list` and Tab completion's help.
- The comments in the generated ads and theme code, and the ads skill, no longer name another app.
- **New docs.** "Building blocks": the problem each piece of an artisan app solves, where your code goes, and the command
  that shows it. The Screen Pipeline, Events and Remote Config have pages of their own. The command pages have a
  terminal you can type in. "See Your Whole App" has the dashboard of a demo app to try in the browser.

## 0.27.1: artisan first

- **artisan first, for agents.** The `artisan` skill now says when to reach for it: any task to make, scaffold, show,
  check, manage or remove something. It starts with `artisan find <words>`, lists `make:database`, `make:network` and
  `make:guard` too, and says what to do when no command fits. The `AGENTS.md` block opens with the same rule. Run
  `artisan install:skills` to update a project.
- **`artisan find` understands everyday words.** `find new screen`, `find create a feature`, `find show routes` and
  `find remove ads` find the command now. Only when the words as typed match nothing, so other searches stay the same.
- **New docs.** "Swap a driver": one way to change what's behind an interface. "Not another library": why artisan writes
  code you own. The tagline follows Laravel beyond PHP, now that it runs in Rust and Go too.

## 0.27.0: a service container, routes.kt and the Screen Pipeline

- **Kotlin for the newest Firebase.** The newest Firebase libraries are built with Kotlin 2.4, and the Kotlin a
  fresh Android Studio project gets (2.2, built into AGP) can't read them. `make:app` declares Kotlin 2.4.21 at the
  root when the project's is older, so a new app builds on the newest Firebase BOM with nothing pinned by hand. It
  never lowers a newer Kotlin.
- **`:config` at the root.** The switches module sits next to `:app` and `:ai` now, because it's the module you
  open most: `config/app.kt`, `config/ads.kt`... In `settings.gradle` it comes right after `:app`. An app made with
  0.26.0 keeps `:core:foundation:config`, and every command still finds it there.
- **A Figma skill, `figma_screen`.** It tells an agent how to build a screen from a Figma frame and prove it on the
  phone: read every layer (the Figma MCP tools, or the REST API with `FIGMA_ACCESS_TOKEN`, never printed), map it
  onto `?attr/app*` roles, text styles and `ScreenConfig` (in XML views or Compose, whichever the screen uses), install, screenshot, and compare in rounds until only
  rendering differences are left. `scripts/figma_compare.py` does the comparison: side by side, an overlay, a diff,
  numbered boxes and a report in px and dp. `install:skills` installs it, and new workspaces get it.
- New workspaces also get the `screen_pipeline`, `flags` and `container` skills, which they were missing.
- **The container.** Dependencies come from a small hand-written `Container` in `:domain`, like Laravel's service
  container. No DI library. `singleton<T> { }` makes one and keeps it, `bind<T> { }` makes a new one each time, and
  `get()` inside a binding finds what it needs by type. `by inject()` works where Android makes the class (an
  Activity, a Worker, a Service).
- **A ServiceProvider per module.** `make:app --multi` writes `DataServiceProvider`. `make:feature --layers` writes
  `<Name>ServiceProvider` with its repository bound. `Providers.kt` (in `:app`) lists them, artisan adds a line for
  each module it makes, and App.kt boots them with `Container.boot(Providers.all(this))`. A screen passes
  `Container.get()` to its ViewModel.
- **Older apps keep working.** An app with `Locator` gets the container on its first `make:feature --layers`. Its
  `Locator` and `XData.provide(this)` lines stay. `purge feature` takes the provider line out of `Providers.kt`.
- **The Screen Pipeline.** `BaseActivity` holds no `if` or `when` for `ScreenConfig` now. Each setting is done by
  one pipe, in a module of its own, `:core:platform:pipeline` (`OrientationPipe`, `InsetsPipe`, ...), so new
  behaviours never crowd the base module. Its `pipeline.kt`, the timetable, says when each runs, one line per pipe like routes.kt: `KeepScreenOnPipe runs onCreate`,
  `IdleLockPipe runs onResume and onTouch`. The moments: beforeCreate, onCreate, onContent, onResume, onLeave and
  onTouch. A screen can add its own with `copy(pipes = pipeline { MyPipe runs onCreate })`.
  Each pipe is an `object XPipe : ScreenPipe` with one method, `handle(screen, config)`, that reads like a sentence:
  `if (config.keepScreenOn) screen.keepScreenOn()`. App Startup installs the timetable, so there's nothing to call.
  `ScreenConfig` and the engine stay in the base module, which `BaseActivity` calls. The window work has names in
  the module's `Window.kt`:
  `keepScreenOn()`, `blockScreenshots()`, `turn(orientation)`, `shineAtFullBrightness()`, `skipAppOpenAds()`.
- **`make:pipe`** adds a screen behaviour in one go: the `ScreenConfig` setting (on/off, one of, several of, a value,
  or none), its pipe, and its line in the timetable at the moments you pick (`--when onResume,onTouch`). Each case
  becomes a named verb (`BackPress.BLOCK -> blockScreen(screen)`), and you fill in what the verb does.
  **`list:pipes`** shows every pipe, when it runs, its setting and the screens that set it. **`purge pipe <name>`**
  takes one out. An app from before the pipeline gets the module on its next `make:screen` or `make:pipe`; `ScreenConfig.kt`
  and `pipeline.kt` are the app's own from then on. `ScreenConfig.kt` has one line per setting, no comment on
  each, and one-line enums.
- **`artisan about`**, like Laravel's: the app's name, package and version; AGP, Kotlin and the SDKs; the core modules,
  features, routes, providers and screen pipes artisan set up; and whether a release is ready (the switches and the
  signing key).
- **`artisan config:show [file]`**: every switch in the config folder with its value, one table per file. The ones a
  Play Store build must change are flagged (`EVENT_BOX`, `LIVE_ADS`, `APP_ID_LIVE`, `REMOTE_AUDIT_IN_RELEASE`), and
  a switch that follows another says which.
- **`artisan route:list`**: every route in `Routes.kt`, the Activity App.kt opens for it, and that Activity's module.
  A route with no `route(...)` line is flagged.
- **Feature flags**, like Laravel Pennant. One line in the new `config/features.kt`: `val NEW_EDITOR by flag(false)`,
  read with `FeaturesConfig.NEW_EDITOR.isOn`. The first answer wins: a test's `Flags.fake(...)`, the phone's
  override (debug builds), the Remote Config key `new_editor`, then the default. Every flag goes into
  `remote_config.json`, the Remote Config audit in logcat lists them, and `config:show features` and `about` show them.
- **`artisan app:flag [name] [on|off|reset]`** turns a flag on or off on your phone and restarts the app. It works on
  a debug build only (through `run-as`); a release build ignores it. With no name it lists the flags.
- **`AdsConfig.ADS_ENABLED`** in `config/ads.kt`, `true` by default. `false` turns ads off completely: the AdMob SDK
  isn't started, nothing loads, no consent form, no More Apps, every placement hides and the splash goes on. For a
  demo, a store video, or testing a flow without ads in the way. The release build, `config:show` and `about` warn
  while it's off. An app made before gets the switch and `features.kt` on its next `make:ads` or `make:firebase`.
- **A one-line `App.kt`.** `make:app` writes `App.kt` as `Bootstrap.inject(this)`, and it stays that way. The start
  lives in `app/.../boot/`, one file per concern like `config/`: `AppBoot.kt` (the steps, in order),
  `AnalyticsBoot.kt`, `AdsBoot.kt`, `PlayStoreBoot.kt`, `UpdateBoot.kt` and `Providers.kt`. Every provider goes in
  `boot/Providers.kt`. A new concern is a new `XBoot.kt` and one line in `AppBoot.kt`. Apps made before keep their
  `App.kt`: artisan still writes their routes and container line there.
- **`navigation/routes.kt`, the app's map.** Like Laravel's `routes/web.php`: every screen, one sentence each:
  `Routes.EDITOR opens EditorActivity::class needs "id"`. `open(Routes.EDITOR, "id" to photo.id)` opens it
  from any module. A route can say what it takes: `needs "id"` (no extra, no screen), `onlyWhen FeaturesConfig.X`
  (a flag off, no screen), or `behind(PremiumGuard) { ... }`. A screen that stays shut logs why instead of crashing.
  `make:feature` and `make:screen --route` add the line (`--needs id` too), `purge feature` takes it out, and
  `route:list` shows the needs, flags and guards of every route.
- **`make:guard`**: Laravel's middleware for screens. `artisan make:guard premium --on export_hd` writes
  `navigation/guards/PremiumGuard.kt` (`if (allowed) letThrough() else sendTo(Routes.MAIN)`) and puts it in front of
  the routes you name. `artisan purge guard premium` takes it out again.
- **`make:database`**: `:core:foundation:database`, the app's Room database. It asks the database name, then the tables,
  then each table's columns (`title`, `sizeBytes:long`, `note:string?`), or takes `--name`, `--tables` and
  `--columns`. Each table gets an entity and a DAO in its own folder, with `id` and `createdAt`. ONE `AppDatabase` for
  the app: `DatabaseServiceProvider` in `:data` makes it as a container singleton and binds every DAO, with no
  `@Volatile INSTANCE`. A test swaps in `AppDatabase.inMemory(context)` with `Container.fake`.
- **More tables later.** `make:database` again adds the new tables to `AppDatabase` and the provider, raises the
  version and writes the `Migration` with the same `CREATE TABLE` Room expects. `config/database.kt` has the name and
  `DESTRUCTIVE_IN_DEBUG` (a debug build with a missing migration starts empty instead of crashing).
- **`artisan purge database`** takes out the module, its config file, the provider and the Room and KSP plugins.
- **A prettier event sheet.** `event_sheet.xlsx` has a No. column, Lexend 13, and each screen as a box in its own
  colour: a band with the screen's name, then its events on a light tint of it, framed in the same colour. Six colours
  take turns. Rows are as tall as their description.
- **Agent skills.** A new `database` skill: a table, a column and its migration, a DAO in a repository, a test.
- **Agent skills.** A new `screen-pipeline` skill: a new screen behaviour starts with `artisan make:pipe`. A new `container` skill; `feature`, `app-map` and `testing` use the container.
- **Docs.** A new page, "The Override": how `screenConfig` and `viewModelConfig` replace `if (this is SomeScreen)` in
  base classes, with every setting and its default. A new page, "The container". The modules, screens and generators pages use it.

## 0.26.0: a config folder, one file per concern

- **`:core:foundation:config`**, like Laravel's `config/`: the switches that were in one `AppSwitches.kt` now live in
  one file per concern, `app.kt`, `ads.kt`, `splash.kt`, `language.kt`, `anim.kt`, `gdpr.kt`, `logging.kt`,
  `firebase.kt` and `events.kt`. Each holds one object (`AppConfig`, `AdsConfig`, ...) with short names, since the file
  is the scope: `LanguageConfig.PRELOAD_AD`, `SplashConfig.AD_WAIT_MILLIS`. The two release flips are
  `AppConfig.EVENT_BOX` and `AppConfig.LIVE_ADS`.
- **The lowest module.** Every module reads its own file. `Anim` reads `AnimConfig` itself, so Bootstrap no longer
  copies the animation switches across.
- **New switches.** `LanguageConfig.LOADER` (`RADAR` or `NONE`: what covers the language screen while its ad loads),
  `LanguageConfig.SHOW_FIRST_LAUNCH` (`false` goes from the splash straight to Main), `SplashConfig.MIN_MILLIS` (the
  shortest the splash shows) and `AnimConfig.LIST_STYLE` (how every list brings its rows in: `FADE`, `SLIDE_UP`,
  `SLIDE_START`, `POP`, `ZOOM`, `NONE`).
- **Gradle reads the folder.** `debug_config.gradle` takes the AdMob app id and the release guard from the config files.
  The guard names the file to fix: `config/app.kt: LIVE_ADS = false`.
- **Older apps move over by themselves.** `make:firebase` or `make:ads` on an app made before 0.26.0 writes the config
  module, moves every AppSwitches value to its file, rewrites each `AppSwitches.X` in your code with its import, and
  deletes `AppSwitches.kt`. A switch of your own goes to `config/app.kt`. A second run changes nothing. Later versions
  add new switches to the files the same way, and never change a value.
- **`artisan purge`** takes the config module out with the last module that uses it.
- **Docs.** A new page, "The config folder": each switch, the module that reads it and what changes on the phone. The
  Firebase, ads, animation, release and update pages name the config files. The animated explainers on the lifecycle,
  structure, conventions, phone, skills and animation pages are now written steps and code: plainer, and easier to
  follow. The philosophy page keeps its own.

## 0.25.10: a ViewModel's state, with a default and control

- **A sensible default, in the open.** `BaseViewModel` and `BaseAndroidViewModel` build `state` as
  `_state.onStart { onStart() }.stateIn(viewModelScope, ...)`, written in the class instead of a hidden `ScreenStore`.
  The KDoc says when `onStart()` runs: when the screen shows, not again after a rotation, again after 5 s out of sight.
- **`ViewModelConfig`**, like `ScreenConfig`: one line changes a ViewModel's state.
  `override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)` loads once;
  `loadOnStart = false` waits for a button; `stopTimeoutMs` sets the 5 s.
- **Full control.** `state` is open: a ViewModel can write its own chain, for example `combine` another flow in.
- **`make:feature` and `make:screen` bring the base module up to date** first: unedited base files are updated,
  `ViewModelConfig.kt` is added, an edited file gets a `.new`.
- **Projects made by 0.25.9 keep an unused `ScreenStore.kt`.** It compiles and does nothing; it is safe to delete.
- **Docs.** The architecture pages draw their diagrams: the layers, the start-up order, the module graph and the screen
  loop, animated. The philosophy page shows configuration against convention, a library against artisan, and the three
  steps of control as real code you can switch between.

## 0.25.9: screens load their own data, agent skills and docs

- **Screens load their own data.** A generated ViewModel loads in `onStart()`, the first time the screen shows. The
  Activity no longer checks `savedInstanceState` or sends a `Load` action. A retry button sends `Refresh`, which runs
  the same load. `BaseViewModel` and `BaseAndroidViewModel` have `onStart()`, and a ViewModel that loads nothing keeps
  working as before.
- **Docs.** Two new pages: "Convention over configuration" (the rules, the credits, why artisan is not a library) and
  "Agent skills" (how a generator, its skill and the agent folders connect, and how a skill stays current). The screens,
  conventions, network, update and workspace pages describe `onStart()` and the skills.
- **Agents.** The skill templates for ViewModel tests, the app map and the network module show `onStart()`. A new repo
  skill, `ai/skill/pull_request.md`, gives one fixed order for reading, checking and merging a pull request.
- **Contributing.** CONTRIBUTING.md says what a pull request should contain and how to build a first-party package.

## 0.25.8: build names with your name and the date

- `make:apk` / `make:aab` name each build `<YourName>_<AppName>_v_<versionName>_DD_MM_YYYY.apk` (`.aab`; a debug
  build ends in `_debug`, the universal APK in `_universal.apk`). The versionName comes from the app's build file.
- Your developer name is asked on the first build and kept in `release/developer.properties` (git-ignored, one
  line: `name=...`). Change it there.

## 0.25.7: `make:network`, More Apps on Retrofit

- **`:core:foundation:network`** (`make:network`; `make:app` and `make:ads` write it too): Retrofit + its Gson
  converter, OkHttp + the logging interceptor, coroutines. `Network.api<T>(baseUrl)` keeps one Retrofit per base URL on
  one OkHttp client (15 s timeouts, a 10 MB cache, the request log in debug builds only).
- `safeCall { }` runs a call on the IO dispatcher and gives an `ApiResult`: `Success(data)` or `Failure(reason)`
  (`NoInternet`, `Timeout`, `Http(code)`, `Parse`, `Io`). It never throws, retries timeouts and 5xx twice, answers
  "no internet" at once, and sends the last error to `logging`.
- The module's `consumer-rules.pro` keeps what Retrofit (suspend functions included), Gson and OkHttp need in
  release builds, for every app that uses it.
- OkHttp is the newest version that builds against the app's compileSdk (5.5 needs compileSdk 37, so a 36 app gets
  5.4.0).
- **More Apps** fetches its feed with Retrofit (`MoreAppsApi`, `@Keep` DTOs with `@SerializedName`) through
  `safeCall`, and its images through the same client. `make:ads` on an existing app adds the module and updates
  `MoreApps.kt` when you haven't changed it.
- A `network` agent skill (`install:skills`), the [Network](https://ravisorathiya.github.io/kotlin-artisan/#/basics/network)
  page, and `purge network`.

## 0.25.6: release rules, an obfuscation dictionary, the Language back button

- **`app/proguard-rules.pro`**: `make:app` writes the app's R8 rules, and `make:apk` / `make:aab --release` add them to
  an app that has none (or only Studio's comment-only file). They keep what Retrofit, Gson, enums, Lifecycle and
  Glide need, silence Firebase / OkHttp / Kotlin warnings, and drop `android.util.Log` calls. An app with its own
  rules keeps them: artisan's go next to them as `proguard-rules.pro.new`.
- **Obfuscation**: class names come from a dictionary (`O0o0O...`) in the `:ai` workspace's `release/` folder,
  generated for each app and committed (not git-ignored), so every PC and CI builds the same. The app's classes move
  into its own package (`-repackageclasses`). Tested on a phone with the 0.25.5 Kotlin rule.
- The release build type gets `proguardFiles(...)`. It works next to the AGP 9 `optimization { }` block. A build with
  R8 off (`isMinifyEnabled = false`) is told so. `purge release` takes the line out again.
- `MoreApp` (the More Apps feed data) has `@Keep`.
- **Language screen**: its header is the same toolbar as Settings, so the back arrow, its ripple and its padding
  match. (Existing apps keep their Language screen: it's the app's file.)

## 0.25.5: a make:app release no longer crashes on launch

- A new Android Studio project (AGP 9) optimizes only some packages in release:
  `optimization { packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }`. R8 then moved a package-private
  part of `kotlin.text` into another package, and the release crashed on launch:
  `IllegalAccessError: Class kotlin.text.k extended by class ... is inaccessible`. So did every `make:app` app built
  on such a project.
- The Firebase module's `consumer-rules.pro` now keeps Kotlin's classes in their packages (R8 still shrinks and
  renames them; the APK is the same size). Existing projects: `artisan make:firebase` again.
- `make:apk --release` / `make:aab --release` warn when the build has `packageScope` and no such rule, with the fix.
- Skills: `r8_keep` (this crash and its rule), `upgrade` (the block AGP 9's new project writes).

## 0.25.4: make:apk and make:aab build into the :ai release folder

- **`artisan make:apk --release|--debug`** and **`artisan make:aab --release|--debug`** replace `build:release`.
  The build is copied into the `:ai` workspace's `release/` folder (`apk/`, `aab/`), named
  `<app>-<versionName>-<versionCode>-release.apk`.
- The signing key lives in the same folder. The first release build creates a key (keytool) or copies yours in, and
  writes `signing.properties` (alias, passwords). The app's build file gets a `signingConfigs` block that reads it
  (`// artisan:signing`); without the file the release builds unsigned, as before. A build file with its own
  signing is left alone.
- `release/.gitignore` keeps the key, the passwords and the builds out of git. Back them up yourself.
- Then it prints `adb install -r "<path>"` and offers to install the build on the connected phone (`--install`
  doesn't ask). `make:aab` also writes a universal APK next to the bundle with bundletool (downloaded once), so you
  can install what you upload.
- `artisan purge release` takes the signing lines out of the build file and keeps the key. `purge ai` stops while a
  key is still inside the workspace.
- The `:ai` README's secrets rule now names `release/` as the one place for the signing key.

## 0.25.3: six more agent skills, safer Remote Config switches

- **New skills** in the `:ai` workspace and in `install:skills`:
  - `r8_keep`: `@Keep` on the class for anything read by reflection (Gson, Firestore, enums by name), and what to do
    about a crash that only happens in release;
  - `remote_keys`: reading an `AdsConstant` key so no console value breaks the app (`.isOn`, clamped numbers, checked
    URLs and JSON, `legacyKeys`);
  - `dependency_update`: libraries one group at a time, the compileSdk check, a build after each, roll back what fails;
  - `upgrade`: AGP, Gradle, Kotlin, KSP, JDK in order, and targetSdk one level at a time with its behaviour changes;
  - `release_build`: version, release switches, live ids, signing, testing the build that ships;
  - `testing`: unit tests for a screen's ViewModel (fakes, SavedStateHandle, the Main dispatcher rule).
  - Run `artisan install:skills` (or `make:ai --refresh-skills`) to get them.
- **`.isOn`** in the Firebase module (`remote/RemoteValue.kt`): `if (AdsConstant.showHomeNativeAd.isOn)` takes `yes`,
  `Yes `, `true`, `1` or `on`. The READMEs and skills use it instead of `== "yes"`, which turned a placement off when
  someone typed `Yes` in the console. The ads module and the update dialog take the same values.
- Two properties with the same Remote Config key still stop a debug build at start-up. A release build now logs it
  and keeps the first one, instead of crashing on launch.
- Existing projects: `make:firebase` / `make:ads` again refresh the files you didn't edit.

## 0.25.2: make:feature --layers puts presentation, domain and data side by side

- **`make:feature editor --layers`** writes `feature/editor/` as a folder with three modules next to each other:
  `:feature:editor:presentation` (Activity, ViewModel, State, Action, Event, layout, strings; package
  `<app>.feature.editor.presentation`), `:feature:editor:domain` and `:feature:editor:data`. Before, the screens sat
  in `:feature:editor` itself, with domain and data nested inside its folder.
- `:app` depends on `:feature:editor:presentation` and `:feature:editor:data`; the route points at
  `...presentation.EditorActivity`. `make:screen` offers the presentation module.
- Without `--layers` nothing changes: one `:feature:editor` module.
- `purge feature editor` takes out either layout; its picker lists layered features too. Features made by 0.25.0 or
  0.25.1 keep their layout.

## 0.25.1: install:skills, update before a generator

This release also ships 0.24.2, 0.24.3 and 0.25.0 below (built and tested locally, not released on their own).

- **`artisan install:skills`** puts the project's agent skills where agents load them by themselves:
  `.claude/skills/artisan-<name>/SKILL.md` (Claude Code), `.agents/skills/artisan-<name>/SKILL.md` and a block in
  `AGENTS.md` (Codex and other AGENTS.md agents), `.cursor/rules/artisan-<name>.mdc` (Cursor). Project level only.
  - Only the skills for what the project has (ads skills with the ads module, app map and feature in a `make:app`
    app); `--all` for every one, `--agent claude|codex|cursor` for one agent.
  - A new `artisan` skill: which generator to run instead of hand-writing a screen or module, the checks before a
    commit, the phone commands. Also in the `:ai` workspace's `skill/`.
  - Re-running refreshes the skills you didn't edit; an edited one keeps your text and gets a `.new`. `make:app`,
    `make:ads`, `make:firebase` and `make:ai` do it by themselves once skills are installed.
  - `artisan purge skills` removes them (and only artisan's block in `AGENTS.md`).
- **Update before a generator.** `make:*` and `install:skills` ask "Update first?" when a newer artisan is out. Enter
  updates and runs the same command on the new version (Windows prints the line to run again). `n` isn't asked
  again for that version. Never with `-y`, scripts, agents or CI.

## 0.25.0: make:app multi-module, make:feature, make:screen

- **`make:app` asks "Multi-module?"** after the colour (Enter = no: the app as before). `--multi` / `--single` skip
  the question.
  - Yes: `:app` is the launcher (App.kt, Splash, Language, Settings, the update dialog). Main moves to
    `:feature:main`, with its own layout, menu and strings.
  - `:domain` (models, repository interfaces, `Locator`) and `:data` (their implementations, `Data.provide(this)` in
    App.kt) at the top level. A feature depends on bootstrap and `:domain`, never on another feature.
  - settings.gradle gets a `// feature:` and a `// data:` group.
- **Routes between modules.** `:core:platform:base` has `Navigator` and `Routes.kt` (yours). App.kt maps each route
  to its Activity in `Bootstrap.setRoutes { }`; any module opens a screen with `open(Routes.SETTINGS)`. Main,
  Splash and Language use routes now, in both layouts.
- **`make:feature <name>`**: `<Name>Activity`, `<Name>ViewModel`, `<Name>State`, `<Name>Action`, `<Name>Event`, the
  layout (view binding), the manifest entry, its title in every language folder and its events in `event.md`.
  - In a multi-module app it's a module `:feature:<name>` in the app's build style, included, added to `:app`, with
    `Routes.<NAME>` and its App.kt line. In a single-module app it's `feature/<name>/` in `:app`.
  - `--layers` adds `:feature:<name>:domain` and `:feature:<name>:data` (a repository, provided in App.kt).
  - With no name it asks. `photo editor`, `PhotoEditor`, `photo-editor` and `photo_editor` all give
    `:feature:photo-editor`, `PhotoEditorActivity`, `Routes.PHOTO_EDITOR`.
- **`make:screen <name>`** is back as a generator: the same five classes and layout, in the module you pick (`:app`
  or a `:feature:*` module; `--module`), with `viewBinding = true` added when the module lacks it. `--route` also
  adds a route.
- **`screenViewModel { handle -> EditorViewModel(handle, Locator.get()) }`**: every ViewModel gets its
  `SavedStateHandle` (the Intent's extras, kept through process death) and its dependencies, with no factory class.
- **`BaseAndroidViewModel`** for a ViewModel that needs a Context (`context` is the Application). make:feature and
  make:screen ask, or take `--context`.
- **`purge feature <name>`** takes a feature out: its module or package, includes, dependency, route, strings and
  events.
- **`purge` no longer needs git.** Before it deletes or changes anything, it copies every file it touches to
  `.gradle/artisan-purge/<time>/`; **`purge undo`** puts the newest copy back. Uncommitted files and projects
  without git are fine now. `--force` is gone (there's nothing to skip).
- New docs page [Modules and features](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/modules), and
  a new `:ai` skill, `skill/feature.md`.

## 0.24.3: a plan's status is written once; artisan writes the tables

- **The plan file is the only place a status is written.** Its header holds `Version`, `Workflow` (the release
  folder), `Status` and a one-line `Summary`. `make:plan` and `make:bundle` write it.
- **`plan:set <plan> <stage>`**: `planned`, `building`, `installed`, `published` or `blocked`. It rewrites the plan's
  `Status:` line with the date, then the plan tables. No plan or stage given: it asks.
- **`plan:sync`**: writes the plan table in each `workflow/<v>/overview.md` and in `plan/MASTER_OVERVIEW.md` from the
  plan headers, between `<!-- artisan:plans -->` markers. The rest of those files is left as written. An older
  workspace gets a `## Plans` section on the first run.
- `status` lists the open plans; `list:plans` shows each plan's version and full stage.
- New `:ai` skill `skill/workflow.md`: how an agent tracks work (a plan per feature, `plan:set`, bug lists in
  `phase_N.md`, release folders). Existing workspaces get it with `make:ai` again.

## 0.24.2: make:app: ScreenConfig v2, every screen switch in one line

- **`ScreenConfig` has enums for the "one of N" switches, each with a default that keeps a plain screen as it was:**
  - `orientation`: `NOSENSOR` (default) · `SENSOR` · `PORTRAIT` · `LANDSCAPE`.
  - `systemBars`: `SHOWN` (default) · `HIDE_NAVIGATION` · `HIDE_STATUS` · `IMMERSIVE`.
  - `barIcons`: `AUTO` (default, follows the theme) · `LIGHT` · `DARK`.
- **New switches:**
  - `insets`: `ALL` (default) · `TOP_ONLY` · `BOTTOM_ONLY` · `NONE`. `BaseActivity` applies edge-to-edge after
    `setContentView`: screens no longer call `edgeToEdge(binding.root)`.
  - `transition`: an anim `Screen` (`SLIDE`, `RISE`, `FADE`, `ZOOM`, `NONE`); `null` (default) is the app-wide one.
  - `themeLock`: `FOLLOW_APP` (default) · `ALWAYS_DARK` · `ALWAYS_LIGHT`, for this screen only.
  - `cutout`: `DEFAULT` · `SHORT_EDGES` · `NEVER`.
  - `keyboard`: `RESIZE` (default: the content pads above the keyboard) · `PAN` · `SHOW_ON_OPEN`.
  - `brightness`: `SYSTEM` (default) · `MAX`.
- **Renamed:** `allowRotation = true` → `orientation = Orientation.SENSOR`; `hideNavigationBar` / `hideStatusBar` →
  `systemBars`; `forceDarkStatusAndNavBar = true` → `barIcons = BarIcons.LIGHT`.
- `edgeToEdge(view, top, bottom, keyboard)` in common: one side can be left unpadded, and an open keyboard can pad the
  bottom.
- `:core:platform:base` depends on `:core:foundation:anim` and `:core:foundation:common`.
- Language sets `insets = Insets.NONE` and pads its content itself (the radar loader covers the bars).
- common: `visibleIf` / `invisibleIf` are gone. Use core-ktx `isVisible` / `isInvisible`.

## 0.24.1: make:app: no rotation, clean ad events, a native on Main, a splash bar that never sticks

- **No rotation.** Every screen is `nosensor` (the device's natural orientation, portrait on a phone) in the
  manifest and in `BaseActivity`.
  `ScreenConfig(allowRotation = true)` opts a screen out. `ScreenConfig` also gets `keepScreenOn`,
  `blockScreenshots` and `hideStatusBar`, all off by default.
- **Ad events you can read at a glance: `<where>_<ad>_<what>`.**
  - Banners and natives start with the placement: `lang_native_load → _success / _fail → _show`, then `_click`.
  - Interstitials and app-open ads start with the screen: `language_inter_show → language_inter_dismiss`,
    `main_appopen_load`. The splash ad is `splash_appopen_*`.
  - The screen name comes from `BaseActivity`. By default it's the class name (`LanguageActivity` → `language`);
    `ScreenConfig(screenName = "editor")` sets your own.
  - `fail` carries `stage` (load / show) and `error`. `ads_init` is `admob_init`.
  - A cached ad or More Apps card that comes back after a recreate no longer logs `_show` again (the language screen
    did).
  - `make:ads` swaps the old rows in event.md (`_nat_*`, `inter_*`, `splash_ad_*`) for the new ones, and
    `check:events` knows them.
- **`AppSwitches.TEST_AD_IDS` picks Google's test units:** `NEXT_GEN` (`/21775744923/example/adaptive-banner`,
  `fixed-size-banner`, `native` …) or `ADMOB` (`ca-app-pub-3940256099942544/…`). `AdsConstant` reads them from
  `TestAdIds`.
- **Main has a SMALL native banner** (`mainNativeAd`, `showMainNativeAd`) in place of the collapsible banner.
- **Ad buttons are rounder:** 16dp corners in natives and More Apps cards.
- **The ad tag is always "Ad"**, whatever the language. In the SMALL native the button sits 20dp in from the edge, clear
  of Google's "i" (AdChoices).
- **The resume app-open ad loads from Main** (`Ads.loadAppOpen()`), not during the splash: its first event is
  `main_appopen_load`.
- **The splash has a linear bar run by `SplashViewModel`, near the bottom (88dp up).** It creeps while the ad step runs and holds while the
  splash ad is up. When the ad closes it runs to 100% and moves on. The next screen opens only while the splash is
  in front, so it no longer gets stuck after the ad. `Ads.splash` takes `onAd = { showing -> }`.
- **No backup:** `allowBackup="false"`, and backup rules that exclude everything, so a reinstall starts with clean prefs.
- **`network_remote_config.xml`** allows plain HTTP to the More Apps and remote servers only.
- **Publish Remote Config from a file.** Every build writes `remote_config.json` to the `:ai` workspace's
  assets (`ai/src/main/java/ai/assets/`, nothing ships in the app): each `AdsConstant` key with its default, ready for the console's "Publish from a file". Ad units follow
  `ENABLE_LIVE_AD`. `./gradlew exportRemoteConfig` runs it alone.
- **Performance Monitoring:** `make:firebase` adds `firebase-perf` (from the BOM) to the Firebase module, and the
  `com.google.firebase.firebase-perf` plugin at the latest version to the app and the root build (`apply false`),
  with google-services.json, like the other Firebase plugins. On a module made before, `make:firebase` adds both.
- **The wait loader before an interstitial is a local switch:** `AppSwitches.INTER_WAIT_LOADER` /
  `INTER_WAIT_MILLIS`, no longer the Remote Config keys `interWaitLoader` / `interWaitMillis`. `make:firebase` and
  `make:ads` move them, with their values.

## 0.24.0: make:app is the reference app (anim, update dialog), one brand colour, new docs

- **make:app writes the reference app as it is now.** Every core module comes from it, with its fixes:
  - **9 core modules:** `:core:foundation:anim` is new. It holds every animation behind one-line calls (`fadeIn`,
    `shake`, `startWith`, `animateItems`, a spotlight tour, the radar loader). It's switched from `AppSwitches`
    (`✨ Animations`) through Bootstrap, and the theme uses it for the screen transitions.
  - **A force-update dialog:** Remote Config `updateNow = yes` shows it on every screen, and the splash waits behind it.
  - **Language:** a radar loader covers the first launch while the native loads (`LANG_RADAR_SHOW`). Done from
    Settings returns to the open Main.
  - **Settings:** no app-open ad; the GDPR privacy options row where it applies; the version at the bottom.
  - **Main:** the Play in-app update check; the notification permission asked once (Android 13+).
  - **Ads:** no app-open ad after the screen was only turned off; no splash ad during a force update; banners stay
    left-to-right in RTL languages; the exit sheet's media is shorter; a dark navigation bar scrim on Android 8.0.
    The app gets the reference look as overrides (`native_*`, `more_apps_*`, `ads_overrides.xml`).
  - Edge-to-edge pads the display cutout. A language picked in the system settings while the app runs is taken over.
- **Ad layouts lost the `ads_` prefix:** `native_<size>`, `shimmer_native_<size>`, `more_apps_<size>`,
  `banner_shimmer`, `inter_loader`, `exit_sheet`. `make:ads` on an older module removes the old ones you didn't
  change, and notes the ones you restyled.
- **One brand colour, both modes.** `primary` and `accent` are the same in light and dark; only the containers,
  backgrounds, cards and text change. The 12 presets are more vibrant and readable on both backgrounds. The new
  `appAdCard` role sets the ad card a step off the background.
- **A new agent skill, `skill/app_map.md`:** the layers, the start-up order, how to add a screen, and where each
  kind of thing goes.
- **New docs, Laravel-style, in red:** Getting started → Architecture (the lifecycle, the structure, the
  conventions) → one page per module (screens, theme, animation, preferences, helpers, languages; Firebase, ads,
  Play Store) → recipes and commands.

## 0.23.1: make:ads layouts: the AD tag beside the title, a rounded icon, a pill button

- **Native and More Apps layouts, restyled.** A rounded icon (`Ads.IconShape`, 15% corners), the AD tag before the
  title, the text under it, a full-width 48dp pill button under the media (MEDIUM, BIG, FULL), and one 60dp row with
  a 100dp button for SMALL and the More Apps banner. Tighter padding: 10dp on the sides, 5dp top and bottom.
- **Advertiser, price and store.** A Google native shows them when the ad has them (`ads_advertiser`, `ads_price`,
  `ads_store`), and registers them with the SDK.
- **The shimmers follow the same shape.**
- **A real preview.** Android Studio's layout preview shows the cards in sample colours (`tools:` only; at run time
  the colours still come from `Ads.setColors`).
- An app that copied an `ads_native_<size>` layout to restyle it keeps its copy, and must add the three new ids
  (`ads_advertiser`, `ads_price`, `ads_store`, TextViews, `gone`): the binding needs every id.

## 0.23.0: make:app v2: layered core, a theme from one colour, no language flash

- **8 core modules, in 3 layers.** `make:app` writes:
  - foundation: `:core:foundation:common`, `:core:foundation:prefs` (saved settings, `PrefStore`),
    `:core:foundation:theme` (the colour scheme);
  - integration: `:core:integration:firebase`, `:core:integration:ads`, `:core:integration:playstore`;
  - platform: `:core:platform:base` (`BaseActivity`, `BaseViewModel`, `ScreenConfig`, the app's language) and
    `:core:platform:bootstrap`.
  - `settings.gradle.kts` lists them in one block, grouped by layer. The app still depends on bootstrap only.
- **A theme from one colour.** make:app asks for a primary colour: 12 presets or your own `#RRGGBB`
  (`--color teal`, `--color "#6750A4"`). It writes the light and dark palette in `app_colors.xml`.
  - Screens read colours through `?attr/app*` (17 roles: `appPrimary`, `appCard`, `appTextPrimary`, ...), resolved per
    theme. Rebrand in one file.
  - `Bootstrap.setTheme(...)` comes first in the chain; the ads and the event box take their colours from the theme.
  - `AppTheme.Splash` uses the Splash Screen API.
- **Settings › Theme is a bottom sheet** with an OK button. The switch crossfades, no restart flash.
- **No flash on a language change.** The language is applied in `BaseActivity.attachBaseContext` and saved in
  `AppPrefs`. AppCompat's locale service is gone from the manifest.
  - Language › Done from Settings goes back to Main and closes the rest. A new language recreates Main in place,
    under the language screen: no new Main, and its banner (`cache = true`) comes back with no new request.
- **make:app writes the `:ai` workspace too** (it asks for the version folder once).
- **make:ai asks only for the version folder.** It no longer offers make:firebase; it prints a hint instead.
- **`DebugConfig` is now `AppSwitches`.** make:firebase and make:ads rename it in an older project, and every use
  of it in your code.
- **Older projects keep working.** make:firebase, make:ads and purge find the flat `:core:firebase`, `:core:ads`
  and `:core:common` and update them in place. make:ads adds `:core:foundation:theme` when it's missing. Purge
  removes the theme module with the ads when nothing else uses it.
- **Event Box 1.6.0: shake to show or hide the box.** `Analytics.setShake(enabled, canShakeDisabled,
  canShakeEndSession, sensitivity)` in the builder; make:app turns it on in `setAnalytics { }` (a shake brings the box
  back or hides it, the session stays). make:firebase moves the library up to 1.6.0 and updates an older
  Analytics.kt (an edited one keeps working without it).

## 0.22.0: make:app, a whole app in one run

- **`make:app`.** In a new Android Studio project ("Empty Views Activity"), it writes 5 core modules and the app
  around them, wired, and builds it:
  - `:core:common` (helpers every module uses), `:core:firebase`, `:core:ads`, `:core:playstore` (in-app update and
    in-app review) and `:core:bootstrap` (`api` on the other four);
  - the app depends on `:core:bootstrap` only. `App.kt` starts everything with one chain:
    `Bootstrap.setAnalytics { }.setAds { }.setPlayStore { }.init(this)`. The ad colours take the theme's
    `colorPrimary`;
  - 4 connected screens, XML with view binding, an Activity and a ViewModel each: Splash (splash ad) → Language on
    the first launch (12 languages, native ad, interstitial on Done) → Main (toolbar, banner, the exit sheet) ↔
    Settings (language and theme; share, rate, privacy policy; the version at the bottom). **No ad in Settings.**
  - compileSdk and targetSdk 36, minSdk 26, in the app and every module. The build at the end checks every library
    against compileSdk 36: one that needs a newer SDK steps down to the newest version that fits;
  - the screens' texts in `strings.xml` and 11 languages; Studio's `MainActivity` is replaced (it asks first if
    you changed it).
  - It refuses a project that already has a core module or its own Application class.
- **`make:firebase` and `make:ads` write the same modules as `make:app`.** On a project without `:core:common`,
  they add it first.
  - The ads module is views only: the Compose wrappers and `--ui` are gone.
  - New in the ads module: the exit sheet (`ExitAdDialog.attach(this)`), GDPR consent (UMP), `AppActions` (share,
    rate, privacy policy, feedback, privacy options).
  - The ads module is set up with `Ads.setAppId(...).setColors(...).setTexts(...).init(this)`; the premium switch is
    `.setEnabled { }`.
  - `AdsConstant` gets `APP_ID`, `PRIVACY_POLICY`, `FEEDBACK_EMAIL` and the main banner, language native and exit
    sheet keys. An older `DebugConfig` gets the splash, language-preload, GDPR and Remote Config wait keys.
  - New ad events in event.md: the exit sheet, GDPR and `splash_offline`.
- **A walking guide for the wiring:** [The whole app: the full guide](https://ravisorathiya.github.io/kotlin-artisan/#/generators/app).
  It covers `App.kt` line by line, what `Bootstrap.init` wires, each screen, and how to add a screen, an ad slot,
  GDPR consent and in-app update. `core/bootstrap/README.md` was rewritten to match.
- With the `:ai` workspace, make:app writes every event into event.md: the 4 screens', the Play Store module's
  (`update_*`, `review_*`) and the ads module's.
- `check:events` sees the events the generated modules fire (`event("...")`) and the placement events named in
  `AdPlacements.kt`, so a make:app project reports "event.md and the code agree".
- `purge firebase` also removes `:core:common` when nothing else uses it.
- Fixed: an XML resource artisan writes no longer has its `<?xml ?>` line after the managed marker (the build
  rejected it).

## 0.21.0: artisan is a generator

- artisan now focuses on generating whole setups: `make:firebase`, `make:ads`, `make:lang`, `bump`, `make:bundle`.
  The README and the docs lead with them, and each module page is a wiring guide: what it sets up, the calls to add
  and where, how it works.
- **Removed**, because they add one item at a time:
  - `make:string`: add the string to `values/strings.xml`, then `artisan make:lang` copies it into every language;
  - `make:event`: call `firebaseEvent("<name>")` and add its row to event.md; `check:events` checks both;
  - `make:screen` and `stub:publish`: use Android Studio's New > Activity / Fragment;
  - `make:permission`: the flow is in the `:ai` workspace's `skill/permission.md`. `purge permission` still removes an
    old `PermissionFlow.kt`.
- Typing a removed command says what to use instead.
- The "Ship a release" recipe goes through every `DebugConfig` value, region by region: its QA value, its Play Store
  value, and what the release guard checks. It ends with a checklist.
- **Generator guides** in the docs site: Firebase, Ads and Languages, each a full walk-through on one sample app,
  from a plain project to everything wired: the real output, every file changed, the code to add in each screen,
  how it works and what to remember.
- **More Apps keys per kind of placement.** `make:ads` uses four pairs (`showMoreApp...` = More Apps when the Google
  ad fails, `onlyShowMoreApp...` = always More Apps):
  - `showMoreAppBanner` / `onlyShowMoreAppBanner`: every banner;
  - `showMoreAppNativeBanner` / `onlyShowMoreAppNativeBanner`: every native;
  - `showMoreAppNative` / `onlyShowMoreAppNative`: the exit dialog passes it;
  - `showMoreAppLanguage` / `onlyShowMoreAppLanguage`: the language screen passes it.
- The shared `showMoreAppNBanner` pair is gone. In an app with an older `AdsConstant`, `make:ads` adds the new pairs
  when it creates the module, and they read the old key from the console until you set theirs (`legacyKeys`).
- **Native sizes.** `NativeSize.SMALL / MEDIUM / BIG / FULL`: the size picks the view. SMALL has no media, MEDIUM
  a short one, BIG a tall one, FULL fills its container (a full-screen native). The More Apps card follows.
- **Ads v2: one line per placement.** The app's `AdPlacements.kt` holds each placement
  (`Placement.banner(...)` / `Placement.native(name, size, ...)`), and a screen makes one call:
  `Ads.banner(this, AdPlacements.main, fl)`, `Ads.native(...)`, `Ads.inter(this, "from") { next() }`,
  `Ads.interThenFinish(...)`, `Ads.splash(this) { goNext() }`, `Ads.noAppOpen()`. Compose: `BannerAd(placement)` /
  `NativeAd(placement)`. A Fragment passes `viewLifecycleOwner`; a closed screen drops its ad.
- **Layouts in XML with a shimmer** while an ad loads (`ads_native_<size>.xml`, `ads_more_<size>.xml`). Restyle with
  the `ads_*` colors and strings in the app, or a layout of the same name. The shimmer library is added to the module.
- **Premium:** `Ads.enabled = { !Premium.active }` turns every ad off, app open and splash included.
- **Wait loader** before an interstitial, off by default: `interWaitLoader` / `interWaitMillis` in `AdsConstant`.
- `Ads.events` sends every ad event to your own handler too.
- **`make:ads` again updates the module:** the files artisan owns (a file you changed gets a `.new` next to it), the
  missing `AdsConstant` keys and the placement events in event.md. `AdPlacements.kt` is never touched.
- The old calls (`BannerAds.show`, `NativeAds.show`, `Interstitial.show`, `SplashAd.show`, `excluded =`,
  `NativeAds.Style`) still compile, deprecated, with the replacement in the warning.
- `purge ads` also removes the shimmer library and the placement events.
- Fixed: `--ui views` (with a space) was ignored.

## 0.20.0: make:firebase files in the boxed region style, two switches instead of QA_BUILD

- Every file `make:firebase` writes opens with a box: what it is, how to use it, the release rule, and where to look
  in logcat. Then `// region` blocks (Android Studio folds them), each with a title box and one short line.
- `DebugConfig.kt` and `AdsConstant.kt` are one line per value with a short comment. `AdsConstant` is grouped by
  kind: ad units, placement switches, interstitial pacing, update and splash, More Apps, local state, links.
- **Two switches instead of `QA_BUILD`:** `ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD`. A QA build is `true` / `false`
  (the default), the Play Store release `false` / `true`. `ENABLE_TIMBER` and `LOGGING_VOLUME` follow the event box.
- A module from 0.19.x keeps its DebugConfig, `QA_BUILD` and all: the build still reads it. Keys `make:firebase` and
  `make:ads` add to an older file go in a `// region ➕ Added by ...` block.

## 0.19.1: make:firebase on Event Box 1.5.0

- `Analytics.kt` uses Event Box 1.5.0's calls: `setBubbleStyle { ... }` for the bubble and `setAvailability(...)`
  instead of `setDebugModeEnabled`. `DebugConfig.ENABLE_EVENT_BOX` is still the switch: `true` shows the box in debug
  and release builds, `false` never.
- Two new builder calls before `init`: `setDeltaTime(buttonVisible, shown)` for the clock button and the `+1.2s` times
  (off by default since 1.5.0), and `setStartState(expanded, pinned)`.
- `make:firebase` on a project that has the module moves Event Box up to 1.5.0 or later (never down). An edited
  `Analytics.kt` on the old calls is moved to the new ones in place, and your changes stay.
- `event:box` does the same for `Analytics.kt` when it moves to 1.5.0 or later.
- Offline, an app's Event Box older than 1.5.0 goes up to 1.5.0, with a note.

## 0.19.0: make:firebase: one QA/release switch, live and test ads, logging you can tune

- **`DebugConfig.QA_BUILD`** is the one switch: `true` (the default) is a QA build with the event box and Google's
  test ads; `false` is the Play Store release. `ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD` follow it unless you set them.
- **Live and test ads.** Ad units are `remoteAdUnit(test = "...", live = "...")` in `AdsConstant`. In test mode
  Firebase can't change them, so a QA build never shows a live ad; an empty live id falls back to the test one.
  - The AdMob app id comes from `DebugConfig.ADMOB_APP_ID_LIVE` / `_TEST`: the manifest reads `${admobAppId}`.
    A real id already in your manifest moves into `ADMOB_APP_ID_LIVE`. `make:ads` adds the meta-data if it's missing.
- **Logging you can tune.** `logDebug` / `logInfo` / `logWarn` / `logError` tag each line with the calling class and a
  clickable `File.kt:line`. `logFlow("Name")` follows a flow across steps, and `AppLog` gives Timber-style calls.
  - `DebugConfig.LOGGING_VOLUME`: `FULL`, `MEDIUM`, `LOW` (full until a screen opens) or `NONE`.
  - Release builds: R8 strips the log calls (`consumer-rules.pro`). `logging(...)` and flows become Crashlytics
    breadcrumbs, non-fatals are capped per tag, and the Crashlytics key `screen` follows the Activity.
  - At start-up a debug build logs its mode in one line, e.g. `QA build · ads TEST · logging FULL`.
- **Release guards** (`debug_config.gradle`, applied from the app's build file):
  - `checkReleaseSwitches` warns before a release build when DebugConfig isn't ready.
  - `checkLogging` fails a release build on `android.util.Log`, `printStackTrace()` or `println()` in app code.
    Debug builds only warn, and `FAIL_RELEASE_ON_RAW_LOGS = false` makes it a warning everywhere. `make:firebase`
    says how many such lines your code has.
- **For agents:** `make:ai` and `make:firebase` add `skill/logging.md`: which call to use, where to log, and what
  never goes in a log.
- **Upgrading.** Running `make:firebase` again on an older module adds the new files and the DebugConfig keys. Your
  values stay, and `QA_BUILD` starts as your `ENABLE_EVENT_BOX`.
  - `purge firebase` / `purge ads` undo the build line and the manifest change.
- New modules start as a QA build (event box on). Before a release, set `QA_BUILD = false`.

## 0.18.0: purge, to take out what artisan made

- **`artisan purge [ai|ads|firebase|permission|notes|hooks|config|all]`** removes what artisan generated. With no
  argument it shows a picker of what this project has.
  - `ads` / `firebase`: the module folder, its include, the `implementation(project(...))` lines, the catalog entries
    nothing else uses and the module's own events in event.md (the sheet is rebuilt).
  - `firebase` also undoes the Application wiring: the `Analytics...init(this)` call goes, and an `App.kt` that
    `make:firebase` created goes with its `android:name`.
  - `ai`, `permission`, `notes`, `hooks` (yours come back) and `config` (`artisan.json`, `artisan/stubs/`, the cache).
- **It never edits your code.** When something you wrote still uses it (a `firebaseEvent` call, an import,
  `PermissionFlow(...)`), it removes nothing and lists every `file:line`. Firebase waits for ads, or goes with it.
- **Preview, confirm, undo.** It shows every file it deletes or changes and what it leaves alone (the google-services
  and Crashlytics plugins, JitPack). It needs those files committed, so `git checkout -- .` undoes it (`--force`
  skips the check). `--dry-run` only shows.
- For contributors: the repo's own agent workspace is now an `:ai` module (`ai/src/main/java/ai/`), like `make:ai` makes.

## 0.17.0: make:lang, every language in one go

- **`make:lang [codes...] [--module :x]`** adds the languages most apps ship: `ar bn de es fr hi ja pt ru ur zh`
  (with `values/`, 12). Name your own (`make:lang de pt-BR`) or set `"languages"` in `artisan.json`.
  - Each new `values-xx/strings.xml` gets every translatable string of `values/strings.xml`, in English, marked for
    translation, so `check:strings` lists them. Escapes, plurals and string arrays are copied as written;
    `translatable="false"` strings and commented-out ones stay out.
  - A language that's already there gets only the strings it's missing. Running it again adds nothing.
  - Every module with `values/strings.xml` is filled; `--module` picks one.
- **The Android 13 per-app language works.** It writes `res/xml/locales_config.xml` (every language, `en` first) and
  sets `android:localeConfig` in the app manifest. An existing locale config is extended; a module with
  `generateLocaleConfig = true` is left to the Gradle plugin.
- `check:strings` names make:lang in its "waiting for translation" table.
- For contributors: `DocsSyncTest` fails the build when a command, docs page or changelog entry is missing;
  `CLAUDE.md` has the checklist and `notes/` the roadmap.

## 0.16.2: make:firebase wires the Application, and updates an older module

- **The Application is wired.** `make:firebase` adds the Analytics builder and `.init(this)` to `onCreate()` of the
  class the manifest names (Kotlin or Java). If there is none, it creates `App.kt` and sets `android:name` in the
  manifest.
  - The icon comes from the manifest's `android:icon`.
  - An existing plain `Analytics.init(...)` gets the builder and keeps its arguments.
  - A call that already has `setIcon` / `setBubble...` is left as is.
- **Bubble style, builder style:** `setBubbleIconScaleType`, `setBubbleBackgroundColor`, `setBubbleBorderColor`,
  `setBubbleBorderWidthDp` and `setBubbleCornerRadiusDp` (-1 = round). The wired call writes each default out
  (CENTER_CROP, #0D9379, #CCE6E1, 1.5dp, round), so you change them where you call `init`.
- **An existing module is updated, not refused.** After `artisan self:update`, `make:firebase` on a project that has the
  module brings it to the new version:
  - a missing file is added;
  - a file artisan wrote and nobody changed is replaced (module code now carries an `// artisan:managed` marker);
  - an edited one gets the new version next to it as `.new`;
  - an `Analytics.kt` from before the builder gets the builder patched in, keeping the rest;
  - `DebugConfig.kt` and `AdsConstant.kt` are never touched.

## 0.16.1: Analytics takes its settings builder style

- **`Analytics.setIcon(R.mipmap.ic_launcher).init(this)`** sets the event box bubble icon
  (`setBubbleIconResId` before `install`). Without it, the library's icon stays.
- **`setRemoteHolders(AdsConstant, FeatureFlags)`** does the same as passing holders to `init`, builder style.
  Holders passed to `init` still win.
- The switches (event box, session hours, Crashlytics in debug) stay `DebugConfig` consts.
- `Analytics.init(this)` and `Analytics.init(this, AdsConstant, FeatureFlags)` work as before.

## 0.16.0: make:ads, the second feature module

- **`make:ads [--path :core:ads] [--ui views|compose|both] [--no-verify]`** creates a `:core:ads` module on top of the
  Firebase module. If that module is missing, it offers to run `make:firebase` first.
- **What the module does:**
  - `Ads.init(app, excluded = ...)` starts the SDK and the app-open ad on resume. After Remote Config answers, it loads
    the More Apps feed and preloads the interstitial.
  - `BannerAds.show(...)` and `NativeAds.show(..., big)` (and `BannerAd` / `NativeAd` composables) apply one rule:
    forced More Apps, else the Google ad, else the More Apps fallback, else the slot hides.
  - `Interstitial.show(activity, from) { next() }` follows the `googleInter*` pacing (session max, gap, cooldown).
  - `AppOpenAds` shows on resume. It is skipped over excluded screens, while another full-screen ad shows, and after
    ad or More Apps clicks.
  - `SplashAd.show(activity) { next() }` honours `onlineSplashAppOpen`.
  - `MoreApps` is the feed (`moreAppUrl` + `moreAccountName`, plain HTTP and org.json), with rotation and its own
    views and images: no Retrofit, Gson or Glide.
  - There's an `Ads.onPaid` hook and `Ads.suppressAppOpen()`.
- **It plugs into the rest:**
  - the ad keys come from `AdsConstant`, and keys an older `AdsConstant` lacks are added;
  - events go through `firebaseEvent`, and the fixed ones (`ads_init`, `inter_*`, `appopen_*`, `splash_ad_*`,
    `more_apps_*`) go into event.md and the sheet;
  - placement events (`<placement>_banner_*`, `_nat_*`, `_more_*`) take the placement name;
  - errors go through `logging`;
  - `skill/ads.md` is added to `:ai`, with rows in the workspace README.
- **UI:** `make:ads` asks views, Compose or both, with the detected setup pre-selected. `--ui` skips the question,
  and scripts and agents get the detected setup. The Compose wrappers copy the app's Compose plugin and reuse its
  Compose BOM.
- **Latest versions, checked against the app:** after compiling the module, it runs `<app>:checkDebugAarMetadata`.
  When a library needs a newer compileSdk than the app has (lifecycle 2.11 needs 37), that library steps down to the
  newest older minor that fits, and artisan says so.
- **Catalog version refs shared with other libraries are never moved**, when bumping or stepping down. Our entry gets
  its own `version = "..."` instead, so a library's version no longer drags another along.
- Wiring skips the modules a new module depends on, so `:core:ads` is never added back into `:core:firebase`.

## 0.15.0: the :ai workspace knows the Firebase module

- **New skill `skill/firebase_module.md`**, the playbook for `:core:firebase`. It covers:
  - the folder map, and the file that owns each kind of change;
  - adding a remote key in one `AdsConstant` line (switches, the More Apps pair, `legacyKeys` for renames, removing a key);
  - reading the `RemoteConfigAudit` table;
  - holder objects, feature folders and new Firebase products under the BOM;
  - versions and the Kotlin step-down;
  - a checklist and gotchas.
- **The workspace README** has a quick-map row for `core/firebase/`. "Start here" points each kind of task to its skill.
- **`crash_hardening.md`** uses the module's `logging(tag, e)` / `Crash` when the module is there. **`permission.md`**
  names the `firebaseEvent` import.
- **Skills artisan writes are marked** (`<!-- artisan:managed <hash> -->`). **`make:ai --refresh-skills`** updates
  every skill and script nobody edited, adds missing ones, and leaves edited ones alone. For an edited file, the new
  template goes next to it as `<name>.new`, ready to merge.
- **`make:firebase` gives an existing `:ai` workspace the Firebase skill** (and its row in `skill/README.md`).

## 0.14.0: the Firebase module, one folder per feature

- `make:firebase` writes the code under package `<app>.firebase`, one folder (subpackage) per feature:
  - `Analytics.kt` and `DebugConfig.kt` at the root;
  - `events/FirebaseEvents.kt`;
  - `remote/AdsConstant.kt`, `remote/RemoteValue.kt` and `remote/RemoteConfig.kt`;
  - `crash/Crash.kt`, `messaging/Messaging.kt` and `log/Logging.kt`.
- **Callers import what they use**, e.g. `import <app>.firebase.events.firebaseEvent` and
  `import <app>.firebase.remote.AdsConstant`. `make:permission` writes the right import, and the module README lists them.
- Modules made with 0.13 keep working as they are. Only newly generated modules use the new layout.

## 0.13.1: the keys every app has, in AdsConstant

- `AdsConstant` starts with the keys every app uses:
  - Splash: `splashAppOpenAd`, `showSplashAppOpenAd`, `onlineSplashAppOpen`.
  - App open: `googleAppOpen`.
  - Interstitial: `interstitialAds`, `googleInterMaxInterAdsShow`, `googleInterGapBetweenTwoInter`,
    `googleInterCountDownTimer`.
  - Language screen: `langBigNativeBanner`, `languageSmallNativeAd`, `showBigNativeLanguage`, `showLanguageNativeAd`,
    `showMoreAppLanguage`, `onlyShowMoreAppLanguage`.
  - Exit dialog: `nativeExitDialogAds`, `showAdsExitDialog`, `showMoreAppNative`, `onlyShowMoreAppNative`.
  - More Apps feed, update, store link: `moreAppUrl`, `moreAccountName` (legacy `moreAppAccountName`), `updateNow`,
    `playStoreLink`.
  - Flags: `firstTime`.
- A banner sample (`mainBannerAd`, `showMainBannerAd`), and the More Apps pair for banners: `showMoreAppNBanner` (show
  More Apps when the Google ad fails) and `onlyShowMoreAppNBanner` (always show More Apps).
- The module README lists these keys and shows the More Apps fallback logic.

## 0.13.0: make:firebase, and Remote Config from one-line keys

- **The command is `make:firebase`**, and the module is **`:core:firebase`** (it holds all of Firebase now).
  `make:analytics` still works as an alias, and `--path` picks another location.
- **Remote Config is driven by properties**, as in PDFReaderOrigin. `AdsConstant.kt` in the module holds one line per key:
  `var homeNativeAd by remoteAdUnit("...")`, `var showHomeNativeAd by remoteString("yes")`,
  `remoteInt` / `remoteLong` / `remoteDouble` / `remoteBoolean`, with `legacyKeys` for renamed keys.
  - The property name is the Firebase key and the code value is the default.
  - Empty Firebase values keep the current value, and bad numbers become `invalidFallback`.
  - **`Analytics.init(this)`** starts it: fetch, apply every registered key, then live updates
    (`DebugConfig.REMOTE_CONFIG_LIVE_UPDATES`). Holders of your own: `Analytics.init(this, AdsConstant, FeatureFlags)`.
  - **Debug builds log an audit table** (logcat `RemoteConfigAudit`) of every key: LOCAL MISSING, OVERRIDE, MISSING
    and MATCH, with the local, Firebase and applied values.
  - `RemoteConfig.awaitFetch()` for the splash (with `DebugConfig.REMOTE_CONFIG_TIMEOUT_MILLIS`),
    `RemoteConfig.onApplied { }` after each apply, and `string` / `bool` / `long` / `double` for one-off keys.
    `setDefaults` and `fetchInBackground` are gone.
  - Events `remote_cfg_load_start` / `_load_success` / `_load_failed` / `_timeout` / `_live_applied` /
    `_live_failed` are fired by the module, and `make:firebase` adds them to event.md and the sheet.

## 0.12.0: the analytics module is the app's Firebase hub

- **`:core:analytics` holds all of Firebase:**
  - **One BOM** with Analytics, Crashlytics, Messaging and Remote Config, all `api`.
  - **Timber** for logging. `Analytics.init` plants a `DebugTree` in debug builds; `logging(tag, e)` also records a
    Crashlytics non-fatal in release builds.
  - **Coroutines** instead of a `Handler`: the event box posts through `Dispatchers.Main`, and Remote Config and
    Messaging have `suspend` functions.
  - **Helpers for every module:** `Crash` (`log`, `record`, `setKey`), `RemoteConfig` (`setDefaults`,
    `fetch`/`fetchInBackground`, `bool`/`string`/`long`/`double`), `Messaging` (`token`, `subscribe`,
    `unsubscribe`), and `Analytics.setUserId` / `setUserProperty`.
  - **`DebugConfig` is settings only** (`object DebugConfig`, in commented sections). `firebaseEvent` moved to
    `FirebaseEvents.kt`. The bypass rules are now `DebugConfig.BYPASS_SUFFIXES`, `BYPASS_PREFIXES`, `BYPASS_NAMES`
    and `ALWAYS_SHOW`.
  - **The module has a README.md** covering set-up, events and the bypass, Crashlytics, Remote Config, Messaging
    (with a `FirebaseMessagingService` sample) and logging.
- **The latest version of everything,** fetched when the command runs: the Firebase BOM, Timber, coroutines, Event Box,
  and the google-services and Crashlytics plugins. Only stable versions are used, and catalog entries that are behind
  are moved up (never down). The project's own versions are used only when offline.
- **The build is checked.** `make:analytics` compiles the module once. When the latest Firebase was built with a newer
  Kotlin than the project's (BOM 35 on Kotlin 2.2, for example), the BOM steps down to the newest one that builds,
  and artisan says so. `--no-verify` skips the check.
- With `google-services.json` in the app, the google-services and Crashlytics plugins are added to the app (and to the
  root or the catalog). Without it, artisan explains what to add, because the plugins would break the build.

## 0.11.0: make:analytics builds a :core:analytics module

- **`make:analytics [--path :core:analytics] [--build]`** now creates an Android library module, like the Zombie app's,
  instead of writing into the app. It holds `firebaseEvent()`, `DebugConfig.kt` (switches and bypass rules) and
  `Analytics.init(this)`, in the app's base package. The module is included in settings, and
  `implementation(project(":core:analytics"))` goes into the app and every Android library, so events can be logged
  from any module. Pure JVM modules are skipped.
- **Dependencies are resolved from the project:**
  - plugins in its own style (catalog alias or `id`); the library plugin is added to the catalog and the root build
    file when missing;
  - compileSdk, minSdk, compileOptions and the Kotlin JVM target copied from the app;
  - the app's Firebase BOM or version, else the latest from Google Maven;
  - the latest Event Box from JitPack;
  - JitPack added to the settings, or to the root `allprojects` repositories.

  Every change is worked out before anything is written. `--build` runs `:core:analytics:assembleDebug`.
- **`event:box [version]`** updates the Event Box library to the latest version on JitPack, wherever it's pinned: a
  catalog version, a `version.ref`, or a coordinate in any build file. `make:analytics` takes the latest too, and
  falls back to the app's version, then 1.3.1, when JitPack can't be reached.
- `firebaseEvent()` no longer needs androidx: the `Fragment.` overload is gone, because the top-level function works
  from a Fragment.

## 0.10.2: the event box is the Event Box library

- `make:analytics` uses the [Event Box](https://github.com/JpOriginDev/event-box) library
  (`com.github.JpOriginDev:event-box:1.3.1`, `OGEventBoxLog`) instead of writing an `EventLogBox.kt` class. It adds
  the dependency to the module and the JitPack repository to `settings.gradle(.kts)` when it's missing. It writes two
  files, like the Zombie app's analytics module:
  - `DebugConfig.kt`: `ENABLE_EVENT_BOX`, the bypass rules, `firebaseEvent()` (top-level, `Context.` and `Fragment.`,
    safe from background threads) and `logging()`. Debug builds warn in logcat when a name isn't snake_case or is 30+
    characters.
  - `Analytics.kt`: `Analytics.init(this)` for `Application.onCreate()`, the Firebase instance and the event box.
  - No `BuildConfig` is needed any more: debug builds are detected from `android:debuggable`.
- **The bypass is fully customisable** in `DebugConfig.kt`, snake_case like the names. `EVENT_BOX_BYPASS` turns it on or off. `EVENT_BOX_BYPASS_SUFFIXES`
  (lifecycle by default), `_PREFIXES` and `_NAMES` hide events, and `EVENT_BOX_ALWAYS_SHOW` overrides them.
  Hidden events still go to Firebase and logcat. The box also turns itself back on when a session ends or an SDK
  sharing it switches it off, as in the BlueMessage app.
- `make:ai` offers `make:analytics` when the app has no `firebaseEvent` yet. Enter or `-y` means yes; scripts and
  agents get a hint instead. `make:analytics` also refuses when the app already has its own `firebaseEvent`,
  including a top-level one.
- event.md, the analytics skill and the workspace README describe the library. Apps that already have
  `EventLogBox.kt` keep working, and event.md names it.

## 0.10.1: a simpler event sheet

- `event_sheet.xlsx` now has two columns, Event Name and Description, with each screen as a bold row above its
  events. The Screens tab, No, Fired from and the filter are gone. The Description is the When text of event.md.
- `make:permission` writes descriptions in plain words ("User allowed contacts access") instead of permission
  constants.

## 0.10.0: event sheet, skills, scripts and make:permission

- **The docs website is gone** (`website/`, `netlify.toml`). The README is the reference now: it gains the setup
  guide, every `artisan.json` key and the environment variables. Links in the installers and messages point there.
- **Event sheet:** `event/event_sheet.xlsx`, generated from `event.md`. The Events tab has No, Screen (merged per
  screen), Event name, Fired from and When, with a frozen header and a filter. The Screens tab has Screen, Source file
  and Events. It is built with no new dependency and gives the same bytes for the same event.md.
  `make:event`, `make:permission`, `check:events` and the new `event:sheet` rebuild it. The pre-commit hook rebuilds
  it from the staged event.md and stages it in the same commit. A hand-made sheet with another name is left alone.
- **`make:ai` adds `skill/` and `scripts/`:**
  - `skill/permission.md` covers the ask → deny_1st → deny_2nd → back → Settings flow.
  - `skill/analytics_events.md` covers wiring, naming, and keeping event.md and the sheet in sync.
  - `skill/crash_hardening.md` covers guards, narrow catches, logging and fallbacks.
  - `scripts/README.md` gives the script rules; `scripts/recolor.py` makes theme image variants.
  - The workspace README has a section for each.
- **`make:ai` on an existing workspace** now adds only what it's missing (skills, scripts, the sheet) instead of
  failing, and never overwrites a file.
- **`make:permission [Screen] [key=PERM[,PERM]]...`** generates the permission flow:
  - It writes `PermissionFlow.kt` once per app, holding `PermissionFlow`, `PermissionGroup` and `PermissionPrefs`.
    The flow keeps Deny/Done prefs, debounces `ask()`, rotates the order, classifies each result with the
    rationale/deny table, handles the API-33 notification gate, and shows a Settings dialog with a callback to
    replace it.
  - It calls the app's own `firebaseEvent`, whether it's an extension or top-level.
  - It adds the five events per key plus the three Settings events to event.md and the sheet, after checking each name.
  - It adds the missing `<uses-permission>` lines and prints the property to paste.

## 0.9.0: the :ai site is gone

- Removed `ai:site` and the workspace site. `make:ai` writes only the notes (README, `workflow/`, `plan/`,
  `event/event.md`, `assets/`) and asks only for the version folder again.
- The workspace README is regrouped by category: a quick map (folder, what goes there, the artisan command), a
  start-here checklist, one section per folder, writing notes, analytics event sync and the rules.
- Existing workspaces from 0.8.0 can delete `index.html`, `site/`, `app.json`, `requests/`, `reports/` and
  `workflow/*/release.json`.

## 0.8.0: the :ai workspace as a site

- `make:ai` now adds a site to the workspace: one `index.html` (Tailwind + Alpine.js from a CDN, no build step)
  with a public view (home, releases, coming soon, request form) and a dev view (dashboard, workflow, plans,
  events, assets, requests inbox, work reports). It asks four plain questions first (app name, one line about the
  app, main colour as a word or a hex, main parts of the app), each pre-filled from the project. On a project that
  already has `ai/`, it adds only the site.
- `ai:site [--port 5173] [--no-open]`: serves the workspace on 127.0.0.1 and opens it. Edits to the notes show up
  live; the request form and work reports save plain `.md` files.

## 0.7.0: the daily Android loop

**Generators**
- `make:string <key> "text"`: adds the string to `values/` and every `values-xx/` in one go (English, marked
  `<!-- artisan: translate -->`); `check:strings` lists what's waiting for translation.
- `make:event <Screen> <name> "<when>" [--from x]`: checks the naming rules (snake_case, under 30 characters,
  `<screen>_<thing>_<action>`; older PascalCase files keep their style), adds the row to event.md and prints the
  `firebaseEvent(...)` line. `check:events`: code vs event.md both ways, plus names that break the rules.
- event.md (from `make:ai`) now explains how `firebaseEvent` and the event box are wired, the naming rules as a
  table, the row format (`Event name | Fired from | When`), and sample sections (lifecycle, a permission flow,
  dialogs and ads). Samples (`## Example: ...`) are never counted as real events.
- `make:analytics`: adds `firebaseEvent()`, `logging()` and the floating event box (`EventLogBox`,
  `ENABLE_EVENT_BOX`) to an app that has none.
- `make:screen [activity|fragment|dialog|sheet] <Name>`: class + layout (+ manifest entry), ViewBinding when the
  module has it on. `stub:publish` copies the templates to `artisan/stubs/` so the team's own base classes are used.
- `bump [patch|minor|major|code]`: versionName / versionCode in the app build file, plus the next workflow folder.
- `make:bundle <feature> --since <tag>`: snapshots what changed since a tag into a `plan/<feature>/` re-apply bundle
  with a generated `apply_bundle.ps1` (dry run, `-Apply`, `-IncludeModified`, backups) and a filled overview.
- `make:plan` writes one plain `plan/<name>.md` (Goal, Context, Steps, Verification, Notes for the next agent).

**Phone, no Settings taps and no clipboard**
- `app:text "..."` types on the phone, `app:open <deeplink>` (deep links from the manifest are suggested),
  `app:grant` / `app:revoke <permission>` (from the manifest), `app:reset-perms`, `app:clear`, `app:demo on|off`
  (clean status bar for store screenshots), `app:mirror` (scrcpy, installs it if missing).
- `make:bug --shot` takes a screenshot and links it from the bug line.

**Clickable paths**
- Files artisan makes or finds print as full paths that are clickable in Windows Terminal, iTerm2, kitty and
  WezTerm. `build:release` asks to show the APK/AAB in Explorer / Finder (`--open` to skip the question);
  `open:folder [apk|bundle|assets|plan|workflow|res|reports|root]`.

**Terminal**
- Hotkeys: Ctrl+g then a key runs a command (`i` install, `s` shot, `l` logcat, `d` dark toggle, `b` bug, `t` status,
  `o` folder, `a` search, `?` list). Change them in `artisan.json` `"hotkeys"`; `artisan hotkeys` lists them.
- Prompt status: `[v1.7(42) phase_3 · 5 open · 2 verify]` in front of your prompt inside an Android project.
- `hooks install`: the pre-commit hook stops commits where `firebaseEvent` calls and event.md disagree, or a new
  string is missing in a locale (`check:staged`); checkout/merge refresh the prompt status.
- All of it comes with `completion --install` (PowerShell, bash, zsh; fish gets the project values) and reads
  `.gradle/artisan/` in the project, so the shell never waits for Java. Suggestions and Tab now include the project's
  locales, permissions, deep links, event screens and plans.
- Options like `--since v1.6`, `--module :core`, `--open` are parsed properly.

## 0.6.0

- **Suggestions while you type at the normal prompt**, no Tab needed. Type `artisan da` and the best match shows as
  gray text after the cursor (`rk [on|off]`); → accepts it (and adds a space when the command takes a value, so its
  values show next). They come with the shell completion (`artisan completion --install`):
  - **Windows PowerShell 5.1:** artisan draws them itself: the gray text plus up to five matches with descriptions
    under the line. Only keys that still have PSReadLine's default binding are used; yours are left alone.
  - **PowerShell 7.2+:** a predictor module (`predictor/ArtisanPredictor.dll` in the release zip) plugs into
    PSReadLine's own predictions: the same gray text, and F2 switches to the list view.
  - **zsh** with zsh-autosuggestions: completions are added as a suggestion source. **fish** does this by itself.
  - `ARTISAN_NO_LIVE_HINTS=1` turns them off.

## 0.5.0

- **Search as you type.** Plain `artisan` (or `artisan find <words>`) opens a live search over every command: each
  key filters the list, ↑/↓ moves, **Tab** fills in the command and then its values (`on`/`off`,
  `land`/`port`/`auto`, Firebase pages, ...), **Enter** runs it and prints the direct command so you learn it, Esc
  quits. Matches by prefix, by word (`dark` → `app:dark`), by initials (`cs` → `check:strings`), by description
  (`translation` → `check:strings`) and through typos. With no person at a terminal (pipes, CI, AI agents) it
  prints the list or the matches instead.
- **Tab completion** for PowerShell, bash, zsh and fish: `artisan completion --install` (or `artisan setup`, or the
  installers) adds one line to your shell profile. Completes commands with their descriptions (PowerShell shows a
  menu), their values, flags, and the `commands` of the nearest `artisan.json`. The script is static, so Tab never
  waits for Java, and artisan rewrites it after an update. `artisan completion <shell>` prints it instead.
- Unknown command: a single clear match (`artisan app:drak`) asks `Run artisan app:dark? [Y/n]`; otherwise the best
  five matches are shown with their descriptions.
- `make:ai` always creates `event/event.md` (an empty table when the app has no `firebaseEvent` calls yet) and
  `plan/MASTER_OVERVIEW.md`, the entry point for re-applying shipped features to a new copy of the project.
- In the `:ai` workspace, `make:plan <feature>` creates a re-apply bundle, `plan/<feature>/overview.md` +
  `reference/`, and adds it to the `MASTER_OVERVIEW.md` feature index. `list:plans` lists bundles too.
- `doctor` has a Tab completion row; `setup` offers to turn it on.

## 0.4.0

- `artisan make:ai`: adds an `:ai` agent-workspace module (README with agent rules, `workflow/`, `assets/`,
  `event/event.md` pre-filled from `firebaseEvent(...)` calls) and includes it in the settings file.
- Notes commands understand the `:ai` layout: version folders with a stage (`v_1_8_alpha`), `plan/` as well as
  `plans/`, `[]` as an open item, and `ai/src/main/java/ai` is found without `artisan.json`.
  `make:version 1.9 alpha` creates a staged folder.
- Windows installer sets up Java 17+ and adb when they're missing. It reuses Android Studio's JDK and the SDK's
  `platform-tools` when present, otherwise installs them with `winget` (asks first; `ARTISAN_YES=1` skips the
  questions).
- `install.sh` prints the brew/apt commands for a missing Java or adb.
- New setup guide: [docs/setup.md](docs/setup.md).
- `artisan setup`: puts adb on PATH (SDK copy, else `winget` / `brew`) and sets `JAVA_HOME` (Android Studio's
  `jbr`), asking first. `make:ai` runs it at the end when adb or `JAVA_HOME` is missing.
- Windows app-execution aliases (such as `winget.exe`) are now found on PATH.
- When adb is missing, `doctor` and the `app:*` commands say how to fix it. The `doctor` Java row shows `JAVA_HOME`.

## 0.3.0

- Plain output: when stdout isn't a terminal (pipe, file, AI agent), tables print as compact tab-separated rows
  with no borders and no truncation, about half the size. `--plain` / `--table` and `ARTISAN_PLAIN=1|0` override it.
- Terminal detection uses Mordant instead of `System.console()`, which reports a console even for pipes on JDK 22+.

## 0.2.0

- `artisan self:update`: installs the latest GitHub release in place (Windows-safe: the swap happens after the
  command exits).
- Once-a-day update notice after commands (stderr, never slows a command by more than ~1.5 s, off on CI and with
  `ARTISAN_NO_UPDATE_CHECK=1`); `artisan version` shows the latest release when it's newer.
- If you're on 0.1.0, update once by re-running the install command; from 0.2.0 on, `artisan self:update` is enough.

## 0.1.0

First release: a Kotlin rewrite of a PowerShell project script.

- Project detection: root, modules (Kotlin + Groovy DSL, `projectDir` overrides), app module, applicationId,
  versionName/versionCode, Firebase project ID; optional `artisan.json`.
- Group pickers, value pickers, Enter-to-cancel, typo suggestions, `-y`, coloured boxed tables (ASCII fallback).
- Commands: `list`, `version`, `doctor`, `init [notes]`, `status`, `stats`, `make:plan|version|phase|bug`,
  `del:asset`, `check:links|assets|strings`, `list:verify|plans|todo`,
  `app:install|logcat|clean|shot|record|lang|dark|light|font|rotate`,
  `open:firebase|play|admob|app|studio|report`, `build:release`, plus custom commands from `artisan.json`.
