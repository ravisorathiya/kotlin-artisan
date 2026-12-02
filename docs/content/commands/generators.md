# Generators (`make:`)

artisan generates whole setups: a module with its wiring, every language at once, the version bump. Each one is
work you'd otherwise copy from your last app and adjust by hand. It writes in the project's own style (Kotlin or
Groovy DSL, version catalog or not) and tells you what to wire next.

Single items (one string, one event, one screen) you add in the code yourself; `check:strings` and `check:events`
keep them honest.

```sh
artisan make         # picker of every generator
```

## make:firebase and make:ads

```sh
artisan make:firebase          # :core:firebase: Analytics, Crashlytics, Remote Config, Messaging, Timber, event box
artisan make:ads               # :core:ads: banner, native, interstitial, app open, splash, More Apps
```

| Flag | Effect |
|---|---|
| `--path :core:x` | Another module path |
| `--no-verify` | Skip the build check after writing |
| `--build` | (`make:firebase`) also assemble the module |
| `--ui views\|compose\|both` | (`make:ads`) skip the UI question |

**Full guides**, from a plain app to everything wired, with real output and code:
[Firebase](#/generators/firebase) · [Ads](#/generators/ads). The module pages are the reference:
[Firebase module](#/modules/firebase), [Ads module](#/modules/ads).

On a project that already has the Firebase module, `make:firebase` updates it instead. See [Keep a project up to date](#/recipes/update).

The same goes for `make:ads`: on a project that already has the ads module, it updates the files artisan owns, adds the missing `AdsConstant` keys and the placement events to event.md, and puts the shimmer library back if it's gone. It never touches `AdPlacements.kt`. A file you changed is kept, with the new version next to it as `.new`.

`make:firebase` also adds one line to the app's build file, `apply(from = rootProject.file("core/firebase/debug_config.gradle"))`. Through it the AdMob app id comes from `DebugConfig` (the manifest reads `${admobAppId}`), and the release guards run: `checkReleaseSwitches` (warns) and `checkLogging` (fails a release on `android.util.Log`, `printStackTrace()` or `println()` in app code). `DebugConfig.ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD` switch between a QA build (event box, test ads) and the release.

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

The full guide, from adding the languages to translating and checking: [Languages](#/generators/languages).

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
