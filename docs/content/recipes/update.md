# Keep a project up to date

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
artisan version            # kotlin-artisan and project versions
```

### Update the Firebase module

```sh
artisan make:firebase
```

It's the same command that created the module. On a project that already has it, it doesn't stop. It brings the module to this version:

```text
:core:integration:firebase is already here: bringing it up to this artisan (your config and AdsConstant values stay as they are).
== make:firebase: update :core:integration:firebase ==
File                                      What
.../crash/Crash.kt                        updated (you hadn't changed it)
.../Analytics.kt                          builder added (setIcon, bubble style, setRemoteHolders); the rest kept
.../events/FirebaseEvents.kt.new          you changed this file: the new version is next to it, merge then delete the .new
app/src/main/java/com/demo/App.kt         changed
.../firebase/AppSwitches.kt               split into config/ (0.26.0); your values kept, then removed
.../remote/AdsConstant.kt                 interWaitLoader / interWaitMillis moved to config/ads.kt; the rest kept
core/integration/firebase/build.gradle.kts  Performance Monitoring added (firebase-perf)
app/build.gradle.kts                      Performance Monitoring added (firebase-perf)
.../remote/RemoteValue.kt                 already current
```

Every line in that list follows one of four rules:

| Your file | What happens |
|---|---|
| Missing | Added |
| Written by artisan and not changed since | Replaced with the new version |
| Changed by you | Kept. The new version goes next to it as `.new` |
| `config/*.kt`, `AdsConstant.kt` | Your settings: your values are never changed. A switch or key the new code needs is added, one the code no longer reads as a key is moved (see below) |

What that looks like in a config file after an update (`config/splash.kt` here):

```kotlin title="config/.../config/splash.kt" diff
  const val AD_WAIT_MILLIS = 6000L      // your value: kept

+ // region ➕ Added by artisan
+ const val MIN_MILLIS = 0L              // new: the shortest the splash shows
+ // endregion
```

### From 0.26

- **The config module.** New apps get `:config` at the root, next to `:app`. Yours stays at
  `:core:foundation:config`, and every command still finds it there. Nothing to move.
- **The Screen Pipeline.** Your next `make:screen` or `make:pipe` brings it in: base gets the engine, and a new
  `:core:platform:pipeline` module gets the pipes and `pipeline.kt`. `ScreenConfig.kt` keeps your values.

### From 0.25

`make:firebase` (or `make:ads`) on an app made before 0.26.0 moves the switches out of the Firebase module:

- `AppSwitches.kt` becomes the `:config` module, one file per concern. Every value carries over
  (`ENABLE_LIVE_AD = true` becomes `AppConfig.LIVE_ADS = true`, `LANG_RADAR_SHOW = false` becomes
  `LanguageConfig.LOADER = LangLoader.NONE`). A switch of your own goes to `config/app.kt`.
- Every `AppSwitches.X` in your code is rewritten to the new name, imports included. Then `AppSwitches.kt` is deleted.
- The Firebase module gets `api(project(":config"))`, so a module that sees Firebase sees the config.
- The name map is on the [Configuration](#/architecture/configuration) page.

### From 0.24.0

What `make:firebase` and `make:ads` do on a project from 0.24.0 or older:

- **Performance Monitoring:** `firebase-perf` goes into the Firebase module next to `firebase-config`, in the file's
  own style. With `google-services.json`, the `com.google.firebase.firebase-perf` plugin goes into the app, and the
  root build gets it at the latest version, `apply false`.
- **The wait loader:** `interWaitLoader` / `interWaitMillis` leave `AdsConstant` and become
  `AdsConfig.INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS`, with the values you had. Delete the two keys in the
  Firebase console if you set them there: the app no longer reads them.
- **Test ad units:** `AdsConfig.TEST_IDS` (`NEXT_GEN` or `ADMOB`) is added, for `TestAdIds`.
- **remote_config.json:** with an `:ai` workspace, `ai/src/main/java/ai/assets/remote_config.json` appears, and every
  build rewrites it. See [Publish Remote Config](#/recipes/release).
- **Ad events:** `make:ads` swaps the old rows in event.md (`_nat_*`, `inter_*`, `splash_ad_*`, `ads_init`) for the
  `<where>_<ad>_<what>` names, and `check:events` knows them. See [Ads › Events](#/integrations/ads).

### From 0.24.1

- **Routes:** an app made before 0.25.0 has no `Routes.kt`, so `make:feature` and `make:screen --route` add no
  route there. They say so, and you open the screen with `start<EditorActivity>()` from its module.
- **ScreenConfig v2** is in apps made with 0.24.2 or newer; an older app keeps its own `:core:platform:base`. The
  renames, if you move a screen to it: `allowRotation = true` → `orientation = Orientation.SENSOR`;
  `hideNavigationBar` / `hideStatusBar` → `systemBars`; `forceDarkStatusAndNavBar = true` → `barIcons = BarIcons.LIGHT`;
  `edgeToEdge(binding.root)` goes (BaseActivity does it); `visibleIf` → `isVisible`.
- **Agent skills:** run `artisan install:skills` once. After that, generators keep them current. [How the skills stay current](#/workspace/skills#how-a-skill-stays-current).

### Merge any .new files

A `.new` file means you and artisan both changed the same thing, and only you know which one is right.

Compare `FirebaseEvents.kt` with `FirebaseEvents.kt.new`, take what you need, then delete the `.new`.

### Update the agent workspace

Your agent works from written skills, and those get better too:

```sh
artisan make:ai                     # adds missing skills, scripts and the sheet
artisan make:ai --refresh-skills    # also brings existing skills up to date
artisan install:skills              # the agents' own copies (.claude, .agents, .cursor)
```

A skill you edited is kept, with the new version next to it as `.new`.

### Update libraries

Last, the libraries underneath:

```sh
artisan event:box
```

That moves Event Box to its latest version, and `Analytics.kt` to its calls. Firebase follows its BOM. Change the version in one place and every Firebase library moves with it.
:::

::: info How artisan knows you changed a file
Files it writes start with a marker such as `// artisan:managed 3f9a0c1b2d4e`. That's a hash of the content. If the file no longer matches its hash, you edited it, and artisan won't overwrite it.
:::
