# Generators (`make:`)

artisan generates whole setups: a module with its wiring, every language at once, the version bump. Each one is
work you'd otherwise copy from your last app and adjust by hand. It writes in the project's own style (Kotlin or
Groovy DSL, version catalog or not) and tells you what to wire next.

Single items (one string, one event) you add in the code yourself; `check:strings` and `check:events` keep them
honest. A screen is more than one item (five classes, a layout, the manifest, its texts and events), so
`make:screen` and `make:feature` write it whole.

```sh
artisan make         # picker of every generator
```

## make:app

```sh
artisan make:app                    # a new Studio project becomes the whole app: asks for the colour
artisan make:app --color teal       # a preset: Red, Pink, Purple, Indigo, Blue, Sky, Teal, Green, Lime, Amber, Orange, Brown
artisan make:app --color "#6750A4"  # your own
artisan make:app --multi            # multi-module: :app is the launcher, Main in :feature:main, :domain and :data
artisan make:app --single           # one app module, no question
```

In a new Android Studio project ("Empty Views Activity"), it writes 10 core modules in 3 layers
(`:core:foundation:{common,prefs,anim,theme}`, `:core:integration:{firebase,ads,playstore}`,
`:core:platform:{base,bootstrap}`), a theme from the colour (the brand the same in light and dark, see
[Theme](#/basics/theme)), 4 connected screens (Splash, Language, Main and Settings), the force-update dialog and the
`:ai` workspace.
No ad on Settings. No screen rotates (`nosensor`; `ScreenConfig(orientation = Orientation.SENSOR)` opts a screen out). Backup is off:
`allowBackup="false"` plus `backup_rules.xml` / `data_extraction_rules.xml` that exclude everything, so a reinstall
or a new phone starts clean, with no old prefs. `network_remote_config.xml` allows plain HTTP to the More Apps and
remote servers only. The app depends on `:core:platform:bootstrap` only, and `App.kt` starts every module
with one chain. SDK levels: compileSdk and targetSdk 36, minSdk 26. It ends with a build of the app
(`--no-verify` skips it).

After the colour it asks **Multi-module?** (Enter = no). No: everything above, in `:app`. Yes: `:app` keeps App.kt,
Splash, Language, Settings and the update dialog (the launcher); Main moves to `:feature:main`; `:domain`
(models, repository interfaces, `Locator`) and `:data` (their implementations, `Data.provide(this)` in App.kt) are
added at the top level. Screens of another module open by route: `open(Routes.SETTINGS)`. See
[Modules and features](#/architecture/modules).

It refuses a project that already has a core module or its own Application class: use `make:firebase` and
`make:ads` there. Step by step: [Your first app](#/guide/first-app); how it fits together:
[Architecture](#/architecture/lifecycle).

## make:feature

```sh
artisan make:feature editor                 # :feature:editor, wired in
artisan make:feature "photo editor"         # :feature:photo-editor, PhotoEditorActivity, Routes.PHOTO_EDITOR
artisan make:feature                        # asks the name
artisan make:feature editor --layers        # feature/editor/: :presentation, :domain and :data side by side
artisan make:feature editor --context       # EditorViewModel gets the Application (BaseAndroidViewModel)
```

Writes `EditorActivity`, `EditorViewModel`, `EditorState`, `EditorAction`, `EditorEvent` and
`activity_editor.xml` (a toolbar with back, view binding). The ViewModel gets its `SavedStateHandle` and its
dependencies through `screenViewModel { handle -> EditorViewModel(handle) }`: no factory to write.

Any name form works: `photo editor`, `PhotoEditor`, `photo-editor`, `photo_editor`. A trailing Activity / Screen /
Feature is dropped; up to 20 characters.

- **Multi-module app** (it has `:feature:*` modules): its own module `:feature:<name>` in the app's build style, the
  activity in the module's manifest, its title in every language folder, the include in the feature group,
  `implementation(project(":feature:editor"))` in `:app`, `Routes.EDITOR` and its `route(...)` line in App.kt, its
  events in `event.md`. Open it from any module: `open(Routes.EDITOR)`.
- **`--layers`** (or yes to the question): `feature/editor/` becomes a folder with three modules side by side:
  `:feature:editor:presentation` (the screens, package `...feature.editor.presentation`), `:feature:editor:domain`
  (`EditorRepository`, `EditorItem`) and `:feature:editor:data` (`EditorRepositoryImpl`, `EditorData.provide(this)`
  in App.kt). For code only this feature uses; shared code goes in `:domain` / `:data`.
- **Single-module app:** the same files in `app/.../feature/editor/`, the activity in the app manifest, and a route.

`artisan purge feature editor` takes it out again.

## make:screen

```sh
artisan make:screen preview                       # asks which module, when there are several
artisan make:screen preview --module :feature:editor
artisan make:screen                               # asks the name
artisan make:screen gallery --context             # BaseAndroidViewModel
artisan make:screen gallery --route               # also Routes.GALLERY, to open it from other modules
```

One screen, the same five classes and layout as `make:feature`, in the module you pick from `:app` and the
`:feature:*` modules. In `:app` its package is `feature.preview`; in `:feature:editor` it's `feature.editor.preview`.
It adds the manifest entry in that module, its title, its events, and `viewBinding = true` when the module lacks it.
Open it from its module: `start<PreviewActivity>()`.

## make:firebase and make:ads

```sh
artisan make:firebase          # :core:integration:firebase: Analytics, Crashlytics, Performance, Remote Config, Messaging, Timber, event box
artisan make:ads               # :core:integration:ads: banner, native, interstitial, app open, splash, More Apps
```

| Flag | Effect |
|---|---|
| `--path :core:x` | Another module path |
| `--no-verify` | Skip the build check after writing |
| `--build` | (`make:firebase`) also assemble the module |

The module pages: [Firebase](#/integrations/firebase) · [Ads](#/integrations/ads).

On a project that already has the Firebase module, `make:firebase` updates it instead. See [Keep a project up to date](#/recipes/update).

The same goes for `make:ads`: on a project that already has the ads module, it updates the files artisan owns, adds the missing `AdsConstant` keys and the placement events to event.md, and puts the shimmer library back if it's gone. It never touches `AdPlacements.kt`. A file you changed is kept, with the new version next to it as `.new`.

`make:firebase` also adds one line to the app's build file, `apply(from = rootProject.file("core/integration/firebase/debug_config.gradle"))`. Through it the AdMob app id comes from `AppSwitches` (the manifest reads `${admobAppId}`), and the release guards run: `checkReleaseSwitches` (warns) and `checkLogging` (fails a release on `android.util.Log`, `printStackTrace()` or `println()` in app code). `AppSwitches.ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD` switch between a QA build (event box, test ads) and the release.

The same file runs `exportRemoteConfig` before every build. It writes every `AdsConstant` key with its default to
`ai/src/main/java/ai/assets/remote_config.json`, in the `:ai` workspace, ready for the console's Publish from a file.
Without the workspace it writes nothing. See [Firebase › Publish the keys](#/integrations/firebase).

With `google-services.json` in the app, `make:firebase` adds the Firebase Gradle plugins the app lacks:
google-services, Crashlytics and Performance (`com.google.firebase.firebase-perf`). Each goes into the app's
`plugins { }` and, at the latest version from Google Maven, into the root build as `apply false`, in your style
(catalog alias or `id(...)`). Without the json it adds none and says which to add: the build would fail without it.
On an update it also adds Performance Monitoring to an older module, and moves the wait loader to
`AppSwitches.INTER_WAIT_*` (see [Keep a project up to date](#/recipes/update)).

## make:network

```sh
artisan make:network           # :core:foundation:network: Retrofit, OkHttp, Gson, coroutines, safeCall
```

One OkHttp client for the app, a Retrofit per base URL, and `safeCall { }`, which gives an `ApiResult`: retries,
"no internet" at once, never a crash. Its `consumer-rules.pro` keeps what Retrofit, Gson and OkHttp need in release
builds. Every Android module gets `implementation(project(":core:foundation:network"))`. `make:app` and `make:ads`
write it too: More Apps fetches its feed through it. Run again, it updates the module's code. The page:
[Network](#/basics/network).

## make:lang

```sh
artisan make:lang                     # the 12 languages: values/ + ar bn de es fr hi ja pt ru ur zh
artisan make:lang de pt-BR            # just these
artisan make:lang --module :core:ui   # one module (default: every module with values/strings.xml)
```

Each new `values-xx/strings.xml` gets every translatable string of `values/strings.xml`, in English, marked for translation. Escapes, plurals and string arrays are copied as written, and `translatable="false"` strings stay out. A language that's already there gets only the strings it's missing, so running it again is safe.

It also writes `res/xml/locales_config.xml` with every language and sets `android:localeConfig` in the manifest, so the app's language can be picked in Android 13+ Settings. An existing locale config is extended, and a module with `generateLocaleConfig = true` is left to the Gradle plugin.

::: tip Your own set
`"languages": ["ar", "de", "pt-BR"]` in `artisan.json` replaces the default list.
:::

From adding the languages to translating and checking: [Languages](#/basics/languages).

## bump

```sh
artisan bump patch       # 1.7 -> 1.7.1, versionCode +1
artisan bump minor       # 1.7 -> 1.8,   versionCode +1
artisan bump major       # 1.7 -> 2.0,   versionCode +1
artisan bump code        # versionCode +1 only
```

With a notes or `:ai` workspace, it also starts the next workflow folder.

## make:bundle

```sh
artisan make:bundle onboarding --since v1.7
```

It snapshots what changed since a tag or commit into `plan/onboarding/`, with an `apply_bundle.ps1` that re-applies it. Use it to port a shipped feature into another copy of the project.

## Notes and plans

```sh
artisan make:plan dark-theme       # plans/dark-theme.md (plan/ in the :ai workspace)
artisan make:version 1.9 beta      # workflow/v_1_9_beta/ with overview.md + phase_1.md
artisan make:phase "Login fixes"   # the next phase_<n>.md + its overview row
artisan make:bug --shot            # a bug line in the latest phase, with a screenshot
```

See [Notes workspace](#/workspace/notes).
