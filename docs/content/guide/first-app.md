# Your first app

`artisan make:app` turns a new Android Studio project into a whole app that builds and runs. This page takes five
minutes. The [Architecture](#/architecture/lifecycle) pages explain what you got.

::: tip What you'll have at the end
- An app that runs: Splash → Language (first launch) → Main ↔ Settings, with a force-update dialog ready.
- Firebase (events, Crashlytics, Remote Config, logging, the event box), every ad format with Google test ads, GDPR
  consent, in-app update and review, saved settings, light and dark, animations, 12 languages.
- One dependency in the app (`:core:platform:bootstrap`) and one chain in `App.kt` that starts everything.
- The `:ai` workspace, with every event the app fires listed in `event.md`.
:::

::: steps
### Create the project

In Android Studio: **File → New → New Project → Empty Views Activity**, language Kotlin. Let it sync once.

`make:app` only works on a fresh project. On an app you already have, use [make:firebase](#/integrations/firebase)
and [make:ads](#/integrations/ads) instead.

### Run make:app

```sh
cd MyApp
artisan make:app                   # asks for the colour
artisan make:app --color blue      # a preset by name
artisan make:app --color "#6750A4" # your own
```

The 12 presets are Red, Pink, Purple, Indigo, Blue, Sky, Teal, Green, Lime, Amber, Orange and Brown. Each one is
readable on light and dark backgrounds and comes with an accent that suits it.

It fetches the latest stable version of every library, writes the modules and the screens, then builds the app:

```text
== make:app: the core modules ==
Module                       Files     Package
:core:foundation:common      16 files  com.demo.myapp.common
:core:foundation:prefs       5 files   com.demo.myapp.prefs
:core:foundation:anim        55 files  com.demo.myapp.anim
:core:foundation:theme       11 files  com.demo.myapp.theme
:core:integration:firebase   18 files  com.demo.myapp.firebase
:core:integration:ads        65 files  com.demo.myapp.ads
:core:integration:playstore  8 files   com.demo.myapp.playstore
:core:platform:base          8 files   com.demo.myapp.base
:core:platform:bootstrap     4 files   com.demo.myapp.bootstrap
...
== Verify ==
  Every library fits compileSdk 36: OK
:app:assembleDebug: OK
```

`--no-verify` skips the build at the end.

### Run it

Sync Gradle in Android Studio, then:

```sh
artisan app:install
```

First launch: the splash, then the language list with a test native under a radar loader. Pick a language and tap
Done: a test interstitial, then Main with a test banner. Back on Main opens the exit sheet. The event box bubble
shows every event as it fires.

### Connect Firebase

1. Firebase console → Project settings → Your apps → add the Android app → download `google-services.json` into `app/`.
2. Run `artisan make:firebase`. It adds the google-services and Crashlytics plugins and leaves the rest alone.

### Build your first screen

Read [Screens](#/basics/screens): a screen is five files in `feature/<name>/`, and `artisan make:screen <name>` writes them. Then add an ad slot with
[Ads](#/integrations/ads#placements-adplacements-kt), and an event with [Firebase](#/integrations/firebase#events).
:::

## What changed in your project

| File | What changed |
|---|---|
| `settings.gradle.kts` | the 10 core modules, grouped by layer; `:ai`; JitPack (for Event Box) |
| `app/build.gradle.kts` | view binding, SDK 36 / 36 / 26, `implementation(project(":core:platform:bootstrap"))`, the switches script on the last line |
| `AndroidManifest.xml` | `.App`, `AppTheme`, the locale config, `POST_NOTIFICATIONS`, the AdMob id from `AppSwitches`, the four screens (Splash is the launcher) |
| `res/values*/strings.xml` | the screens' texts in 12 languages. Your strings stay |
| `MainActivity.kt`, `activity_main.xml` | Studio's are replaced by `feature/main/`. If you had changed them, make:app asks first |

Every version is the latest stable, fetched when you run it. Two checks keep the build working. When the newest
Firebase BOM needs a newer Kotlin than your project has, artisan steps down to the newest one that compiles. When a
library needs a compileSdk above 36, artisan steps it down to one that fits.

## Before a release

In `AppSwitches.kt`: `ENABLE_EVENT_BOX = false`, `ENABLE_LIVE_AD = true`, and your `ADMOB_APP_ID_LIVE`. In
`AdsConstant.kt`: every `live = ""` ad unit, `PRIVACY_POLICY` and `FEEDBACK_EMAIL`. A release build warns about any
you missed. See [Ship a release](#/recipes/release).
