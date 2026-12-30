# 1. Create PhotoCraft

One command turns a new Android Studio project into a whole app that builds and runs. This is step 1 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
PhotoCraft on your phone: the splash, the language list (first launch), then Main with a test banner, and Settings
from the toolbar. Back on Main opens the exit sheet. A bubble shows every event as it fires.
:::

::: steps
### Create the project

In Android Studio: **File → New → New Project → Empty Views Activity**. Name it **PhotoCraft**, package
`com.demo.photocraft`, language Kotlin. Let it sync once.

`make:app` only works on a fresh project. Do you have an app already? [Add Artisan to Your App](#/guide/existing-app)
says what works there.

### Run make:app

Studio gave you an empty project. In its folder, one command fills it:

```sh
cd PhotoCraft
artisan make:app --multi --color purple
```

`--multi` makes `:app` the launcher and gives each feature its own module (PhotoCraft adds two in step 2). The colour
is one of 12 presets (Red, Pink, Purple, Indigo, Blue, Sky, Teal, Green, Lime, Amber, Orange, Brown) or your own
`"#6750A4"`. Each one reads well on light and dark.

It fetches the latest stable version of every library, writes the modules and the screens, then builds the app:

```text
== make:app: the core modules ==
Module                       Files     Package
:core:foundation:common      16 files  com.demo.photocraft.common
:core:foundation:theme       11 files  com.demo.photocraft.theme
:core:integration:firebase   18 files  com.demo.photocraft.firebase
:core:integration:ads        65 files  com.demo.photocraft.ads
:core:platform:bootstrap     4 files   com.demo.photocraft.bootstrap
...
== Verify ==
  Every library fits compileSdk 37: OK
:app:assembleDebug: OK
```

### Run it

Sync Gradle in Android Studio, then:

```sh
artisan app:install
```

### Connect Firebase

1. Firebase console → Project settings → Your apps → add the Android app (`com.demo.photocraft`) → download
   `google-services.json` into `app/`.
2. Run `artisan make:firebase`. It adds the google-services and Crashlytics plugins and leaves the rest alone.
:::

## Check it

The app opens on the splash, asks for a language once, and lands on Main. If it doesn't:

| You see | Do this |
|---|---|
| `adb not found on PATH` or `No device connected` | Plug the phone in with USB debugging on, then `artisan doctor` |
| `Execution failed` in Android Studio, right after `make:app` | Sync Gradle first: Studio doesn't know the new modules yet |
| No ads in the first seconds | They're test ads and need the internet. The event box shows each one's `load` and `fail` |

## What it affects

Everything, once: `make:app` replaced Studio's empty screen, its theme and its build settings. From now on it's the other
way round. The screens, `config/` and `boot/` are yours, and artisan [never touches them again](#/architecture/conventions#artisans-files-and-yours).

::: details What changed in the project
| File | What changed |
|---|---|
| `settings.gradle.kts` | `:config`, the 12 core modules grouped by layer; `:feature:main`, `:domain`, `:data`, `:ai`; JitPack (for Event Box) |
| `app/build.gradle.kts` | View binding, SDK 37 / 37 / 28, `implementation(project(":core:platform:bootstrap"))`, the switches script on the last line |
| `AndroidManifest.xml` | `.App`, `AppTheme`, the locale config, `POST_NOTIFICATIONS`, the AdMob id from `config/ads.kt`, the screens (Splash is the launcher) |
| `res/values*/strings.xml` | The screens' texts in 12 languages. Your strings stay |
| `MainActivity.kt`, `activity_main.xml` | Studio's are replaced by `feature/main/`. If you had changed them, make:app asks first |

Every version is the latest stable, fetched when you run it. When the newest Firebase BOM needs a newer Kotlin than
your project has, artisan steps down to the newest one that compiles; when a library needs a compileSdk above 37, it
steps that library down too. `--no-verify` skips the build at the end.
:::

## From here

The app runs, and Main is empty: it's waiting for your first screens. That's
[step 2, Gallery, editor, preview](#/build/screens). Curious what just happened between the icon and Main?
[The Lifecycle](#/architecture/lifecycle) goes through it, moment by moment.
