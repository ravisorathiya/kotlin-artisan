# Keep a Project Up to Date

::: demo
When artisan updates, PhotoCraft's core modules update with one command. The gallery and editor code is yours, and artisan never touches it.
:::

The code artisan wrote is yours, so you changed it. Then a new artisan brings a fix for the same files. Do you lose your
changes, or miss the fix? Neither: artisan can tell which files you touched, and leaves those alone.

::: steps
### Update artisan

The project can only get what your artisan knows, so update that first:

```sh
artisan self:update
```

### Update the project

Commit your work, so the update is a diff of its own. Then, in the project:

```sh
artisan project:update              # --dry-run shows it first and changes nothing
```

```text
This project: artisan 0.25.10 -> 0.28.0
  Modules to refresh: common prefs theme anim network firebase ads playstore base bootstrap
...
== Update to 0.28.0 ==
  merge   core/platform/base/.../BaseActivity.kt.new
  2 step(s) to check by hand, from 0.26.0, 0.27.0:
  0.26.0  Search for `AppSwitches` in Gradle files, scripts, CI and docs, ...
  0.27.0  If there is a `BaseActivity.kt.new`: move your own `if` / `when` ...
Your agent can finish it. Ask: "finish the artisan update"
When it's all done: artisan project:update --done
```

It brings every module artisan made, the `:ai` workspace and the agent skills to this version, then builds the app.
Each file follows one of four rules:

| Your file | What happens |
|---|---|
| Missing | Added |
| Written by artisan and not changed since | Replaced with the new version |
| Changed by you | Kept. If artisan's version changed too, it goes next to yours as `.new` |
| `config/*.kt`, `AdsConstant.kt` | Your settings: your values are never changed. A switch or key the new code needs is added |

What that looks like in a config file after an update (`config/splash.kt` here):

```kotlin title="config/.../config/splash.kt" diff
  const val AD_WAIT_MILLIS = 6000L      // your value: kept

+ // region ➕ Added by artisan
+ const val MIN_MILLIS = 0L              // new: the shortest the splash shows
+ // endregion
```

### Finish it, or let your agent

Some things need someone who reads the code: a file you and artisan both changed, or a setting with a new name in your
screens. With the [agent skills](#/workspace/skills) installed, ask your agent:

```text
finish the artisan update
```

The skill `artisan-project-update` has the steps, and what changed between **your** version and the new one. By
hand it's the same work:

1. Compare each `.new` with your file and take what you need. Move its first line (`artisan:managed ...`) over too, so
   artisan knows which version you merged. Delete the `.new`.
2. Do the steps the command listed. The details are under [What changed in each version](#/recipes/update#what-changed-in-each-version).

### Say it's done

```sh
artisan project:update --done
```

The new version goes into `artisan.json`, and the skill says "up to date" again. When nothing was left to do, artisan
did this by itself.
:::

## How artisan knows your version

`make:app` writes `"artisan": "0.28.0"` in [`artisan.json`](#/guide/configuration), and `project:update` moves it. Commit the file: your
team is on the same version then. `artisan about` shows it, and tells you when the project is behind.

A project from before this has no version written down. artisan estimates it from the files and says so. You know better?
`artisan project:update --from 0.25.10`.

::: info How artisan knows you changed a file
Files it writes start with a marker such as `// artisan:managed 3f9a0c1b2d4e`. That's a hash of the content. If the file no longer matches its hash, you edited it, and artisan won't overwrite it.
:::

## One module at a time

`make:firebase`, `make:ads` and `make:network` still update their own module when you run them again. The version in
`artisan.json` stays where it is, since the rest of the project hasn't moved.

Libraries are apart from this. `artisan event:box` moves Event Box to its latest version, and Firebase follows its BOM.

## What changed in each version

What artisan does for you, and what is left to you. Your project's own part is in the skill, and in `artisan project:update --dry-run`.
The old and new name of every switch are on the [Configuration](#/architecture/configuration) page.

<!-- commands:upgrade -->

### 0.31.1: sorted plans, and config/database.kt

**New:** a long `plan/` can be sorted in folders: make `plan/queue/` and `plan/delivered/`, run `artisan plan:sync`, and each plan goes to the folder of its stage.
`artisan config:show` and the dashboard list `config/database.kt`.

**artisan does:**
- Updates the workspace's `workflow` skill, which says how the folders work.

**By hand:** nothing. Without those folders, `plan/` stays as it is.

### 0.31.0: edge cases, and ads right to left

**New:** ads mirror in Arabic and Urdu. 207 edge cases by area in the `:ai` workspace (`test/cases/`), `artisan list:cases`, and the skill `artisan-edge-cases`.
`CLAUDE.md` and `AGENTS.md` tell every agent what artisan is, to read the edge cases before it builds, and to keep the plans itself.
`artisan check:health` finds a `Container.get()` nobody binds, `artisan check:skills` finds what a skill names and the code no longer has, and `--json` works on
every `list:` and `check:` command.

**artisan does:**
- Adds `test/test_cases.md`, `test/cases/` and the skill to the workspace. `test/cases/app.md` is yours from then on.
- Adds `test/cases/apps/phone_call.md` (31 cases) when the manifest asks for call permissions. Otherwise `artisan make:cases phone_call` does.
- Adds its part to `CLAUDE.md` and refreshes the one in `AGENTS.md`, when the project has artisan's agent skills. Your own text stays.
- Fixes a crash: `more_apps_small`, `_medium`, `_big` and `_full` in your app had a `FrameLayout` root where the ads module needs a
  `LinearLayout`, and `_medium` had no `ads_more_image`.
- Hides an ad's icon or image when there is none or it can't be loaded, instead of leaving an empty space.
- Makes the ad layouts follow right-to-left languages, in the ads module and in your app's copies (`native_*`, `shimmer_native_*`, `more_apps_*`). Google's "i" stays at the top
  right. It tells you when the app manifest has no `android:supportsRtl="true"`: without it nothing mirrors. A copy you restyled is left as it is: the update names it and says which lines to change.

**By hand:** nothing. No agent skills in this project yet? Run `artisan install:skills` once.

### 0.30.0: proven code

**New:** every screen, feature and core module comes with tests that pass, on the new `:core:platform:testing` module.
`artisan test` runs them live, every test by name; `artisan prompt tests` hands a failure to your agent; the dashboard has a Tests page.

**artisan does:**
- Adds `:core:platform:testing`, the core modules' tests and what they need in each build file.
- Fixes the first load of a screen: `loading = true` reaches the screen now (`withLoad` in the base module).
- Adds `Container.verify()` and `ContainerWiringTest`, when your `Container.kt` is the one artisan wrote.

**By hand:**
- A ViewModel that overrides `state` with `.onStart { load() }`: write `.withLoad { load() }`, or its loading state never shows.
- Only if you want it: `MainActivity` asks for notifications on the first start. A new app doesn't any more. Take out `askNotificationsOnce()`,
  `notificationPermission`, `AppPrefs.notificationsAsked` and the two `main_notifications_` events.
- In `SplashViewModel` read `_state.value`, not `state.value`: `state` stops while an ad covers the splash.

**Stays as it is:** your SDK levels and library versions, your screens, and Splash, Language and Settings (they are yours). `make:app` now
uses compileSdk and targetSdk 37 and minSdk 28; move an older app when you are ready.

### 0.29.0: a prompt for your agent

**New:** `artisan prompt` copies a prompt for your AI agent: the files, the skills and the checks for a task, or the exact fix of an issue. Every
skill ends with **Connected**: the prompt to start from, its commands, the check that proves the work, and the skills next to it.

**artisan does:**
- Refreshes the skills, in the `:ai` workspace and in the agents' own folders. One you edited gets a `.new` to merge.

**By hand:** nothing.

### 0.28.0: see your whole app

**New:** `artisan project:update` moves a project to a newer artisan, and the skill `artisan-project-update` finishes it. The project's version is in
`artisan.json`. `artisan app:dashboard` shows the whole app on one page; `check:health` and `list:screens`, `list:modules`,
`list:bindings`, `list:placements`, `list:keys` print its parts.

**artisan does:**
- Writes the version into `artisan.json`. Commit it.

**By hand:** nothing.

### 0.27.1: artisan first

**artisan does:**
- Updates the `artisan` skill: look for a command first.

**By hand:** nothing.

### 0.27.0: the Screen Pipeline, a container, routes.kt

**New:** `make:pipe`, `make:guard`, `make:database`, feature flags (`config/features.kt`), `about`, `config:show`, `route:list`.

**artisan does:**
- Adds `:core:platform:pipeline`. What `BaseActivity` did for each `ScreenConfig` setting is a pipe there now.
- Adds `AdsConfig.ADS_ENABLED` and `config/features.kt`.

**By hand:**
- If there is a `BaseActivity.kt.new`: move your own `if` / `when` from `BaseActivity.kt` to a pipe.
  `artisan make:pipe <name>` writes the setting and the pipe. Then take the `.new`.

**Stays as it is:** a config module at `:core:foundation:config`, routes and the start-up in `App.kt`, and `Locator`. New apps have
`:config`, `navigation/routes.kt`, `boot/` and `Container`; every command works with both.

### 0.26.0: the config folder

**New:** every switch in one file per concern: `config/app.kt`, `config/ads.kt`, `config/splash.kt`...

**artisan does:**
- Splits the old switches file (`AppSwitches`) into the `:config` module with your values, rewrites every use of it in the
  code, then deletes the file. `ENABLE_LIVE_AD` is `AppConfig.LIVE_ADS`, `ENABLE_EVENT_BOX` is `AppConfig.EVENT_BOX`. A switch of your
  own goes to `config/app.kt`.

**By hand:**
- Search for `AppSwitches` in Gradle files, scripts, CI and docs, and use the new names.
  artisan rewrites Kotlin code only. `artisan config:show` lists every switch and its value.

### 0.25.10: a ViewModel's state

**New:** `viewModelConfig` changes how a ViewModel's `state` is shared.

**artisan does:**
- Adds `ViewModelConfig.kt` to the base module.

**By hand:**
- Delete `ScreenStore.kt` in the base module, when nothing in the code uses it.

### 0.25.9: screens load their own data

**New:** `onStart()` in a ViewModel loads the screen's data the first time it shows.

**artisan does:**
- Updates `BaseViewModel` and `BaseAndroidViewModel`.

**By hand:** nothing. A ViewModel that loads from its Activity with a `Load` action keeps working.

### 0.25.7: More Apps on Retrofit

**New:** `:core:foundation:network` (`make:network`), for calls to a server.

**artisan does:**
- Adds the network module when the project has ads, and moves More Apps to it.

**By hand:** nothing.

### 0.25.5: a release that crashed on launch

**artisan does:**
- Adds the Kotlin keep rule to the Firebase module's `consumer-rules.pro`. Without it, a release built with AGP 9's
  `packageScope` crashes on launch (`IllegalAccessError ... kotlin.text`).

**By hand:**
- Install a release build and open it once, if the app's build file has `packageScope`.

### 0.25.4: make:apk and make:aab

**New:** `make:apk` / `make:aab --release` build into the `:ai` workspace's `release/` folder, with the signing key there.

**By hand:**
- Replace `artisan build:release` with `artisan make:aab --release` in scripts, CI and `artisan.json` commands.

### 0.25.3: safer Remote Config switches

**New:** `.isOn` takes `yes`, `Yes `, `true`, `1` and `on`.

**artisan does:**
- Adds `String.isOn` to the Firebase module (`remote/RemoteValue.kt`).

**By hand:**
- Replace `== "yes"` on `AdsConstant` keys with `.isOn`.
  A `Yes` typed in the console turned the switch off before. Import `isOn` from the Firebase module's `remote` package.

### 0.25.0: features, screens and routes

**New:** `make:feature`, `make:screen`, `open(Routes.X)` between modules, `BaseAndroidViewModel`, `screenViewModel { }`.

**artisan does:**
- Adds `Routes.kt` and `Navigator` to the base module.

**By hand:** nothing. A one-module app stays one module, and screens opened with `start<XActivity>()` keep working.

### 0.24.3: a plan's status is written once

**artisan does:**
- Adds the `workflow` skill to the `:ai` workspace.

**By hand:** nothing. Optional: `artisan plan:sync` writes the plan tables from the plan files.

### 0.24.2: ScreenConfig v2

**New:** `insets`, `transition`, `themeLock`, `cutout`, `keyboard` and `brightness` in `ScreenConfig`, each with a default that
keeps a plain screen as it was.

**artisan does:**
- Replaces `ScreenConfig.kt` when you never edited it. An edited one gets a `.new`.
- Applies edge-to-edge in `BaseActivity`, after `setContentView`.

**By hand:**
- Rename the old `ScreenConfig` settings in every screen (search for `screenConfig`).

  | Before | After |
  |---|---|
  | `allowRotation = true` | `orientation = Orientation.SENSOR` |
  | `hideNavigationBar = true` | `systemBars = SystemBars.HIDE_NAVIGATION` |
  | `hideStatusBar = true` | `systemBars = SystemBars.HIDE_STATUS` |
  | both hidden | `systemBars = SystemBars.IMMERSIVE` |
  | `forceDarkStatusAndNavBar = true` | `barIcons = BarIcons.LIGHT` |

- Remove `edgeToEdge(binding.root)` from the screens that extend `BaseActivity` (search for `edgeToEdge(`).
  Left in, the content is padded twice. A screen that pads another view (`edgeToEdge(binding.langContent)` in the Language
  screen) keeps the call and sets `insets = Insets.NONE` in its `screenConfig`.
- Replace `visibleIf` / `invisibleIf` with core-ktx `isVisible` / `isInvisible`.
  `view.visibleIf(x)` becomes `view.isVisible = x`, with `import androidx.core.view.isVisible`.

### 0.24.1: no rotation, clean ad events

**New:** Performance Monitoring, `remote_config.json` written on every build, Google's test ad units in one switch.

**artisan does:**
- Adds `firebase-perf` to the Firebase module, and its plugin to the app when `google-services.json` is there.
- Moves `interWaitLoader` / `interWaitMillis` out of `AdsConstant` into `AdsConfig.INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS`,
  with your values.
- Swaps the old ad event rows in event.md (`_nat_*`, `inter_*`, `splash_ad_*`, `ads_init`) for `<where>_<ad>_<what>`.

**By hand:**
- Tell the user the ad events have new names in Firebase, for example `inter_show` is now `language_inter_show`.
  Funnels, audiences and dashboards built on the old names need the new ones. The history doesn't carry over.
- Ask the user to delete `interWaitLoader` and `interWaitMillis` in the Firebase console, if they are set there.
  The app no longer reads them.

### 0.24.0: the reference app's core modules

**New:** `:core:foundation:anim` (every animation behind a one-line call), a force-update dialog from Remote Config
(`updateNow`), one brand colour for light and dark.

**artisan does:**
- Adds the anim module when the theme needs it.
- Renames the ad layouts: `ads_native_<size>` is `native_<size>`, `ads_more_apps_<size>` is `more_apps_<size>`. An old one you
  never edited is removed.

**By hand:**
- Move your changes from any restyled `ads_native_*.xml` / `ads_more_apps_*.xml` to the new name.
  Look in `core/integration/ads/src/main/res/layout` and in the app's `res/layout`. The binding needs every id of the new
  layout. Then delete the old file.

<!-- /commands -->
