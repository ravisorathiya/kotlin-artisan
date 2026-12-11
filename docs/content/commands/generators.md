# Generators (`make:`)

artisan generates whole setups: a module with its wiring, every language at once, the version bump. Each one is
work you'd otherwise copy from your last app and adjust by hand. It writes in the project's own style (Kotlin or
Groovy DSL, version catalog or not) and tells you what to wire next.

Single items (one string, one event, one screen) you add in the code yourself; `check:strings` and `check:events`
keep them honest.

```sh
artisan make         # picker of every generator
```

## make:app

```sh
artisan make:app                    # a new Studio project becomes the whole app: asks for the colour
artisan make:app --color teal       # a preset: Red, Pink, Purple, Indigo, Blue, Sky, Teal, Green, Lime, Amber, Orange, Brown
artisan make:app --color "#6750A4"  # your own
```

In a new Android Studio project ("Empty Views Activity"), it writes 9 core modules in 3 layers
(`:core:foundation:{common,prefs,anim,theme}`, `:core:integration:{firebase,ads,playstore}`,
`:core:platform:{base,bootstrap}`), a theme from the colour (the brand the same in light and dark, see
[Theme](#/basics/theme)), 4 connected screens (Splash, Language, Main and Settings), the force-update dialog and the
`:ai` workspace.
No ad on Settings. No screen rotates (`nosensor`; `ScreenConfig(allowRotation = true)` opts a screen out). Backup is off:
`allowBackup="false"` plus `backup_rules.xml` / `data_extraction_rules.xml` that exclude everything, so a reinstall
or a new phone starts clean, with no old prefs. `network_remote_config.xml` allows plain HTTP to the More Apps and
remote servers only. The app depends on `:core:platform:bootstrap` only, and `App.kt` starts every module
with one chain. SDK levels: compileSdk and targetSdk 36, minSdk 26. It ends with a build of the app
(`--no-verify` skips it).

It refuses a project that already has a core module or its own Application class: use `make:firebase` and
`make:ads` there. Step by step: [Your first app](#/guide/first-app); how it fits together:
[Architecture](#/architecture/lifecycle).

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
