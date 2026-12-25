# The structure

In a year this app will have thirty screens and four SDKs. What decides if it's still easy to change is not the code in each
part. It's which part knows about which.

A `make:app` project is the app, `:config` (every switch) and eleven core modules in three layers, with one rule. **A module
depends only on its own layer or the ones below it**: platform → integration → foundation. That keeps every module small, and
lets you take the same `core/` folder to your next app:

```layers
# Your app // screens and features. It asks for one module, `bootstrap`, and gets the rest
:app | the launcher, `boot/`, your screens
:config | every switch, one file per concern
# Platform // what every screen plugs into
base | `BaseActivity`, `BaseViewModel`, routes
pipeline | what a screen can do, one pipe each
bootstrap | starts everything, once
# Integration // one SDK each, wrapped
firebase | events, logs, crashes, Remote Config
ads | every ad format
playstore | in-app update and review
# Foundation // no SDK of ads or Firebase in here
common | small helpers
prefs | saved settings
anim | every animation
theme | the colours, light and dark
network | HTTP that never throws
```

Read it from the top: each layer may use the ones under it, never the ones above.

What goes *inside* them, problem by problem: [Building blocks](#/architecture/building-blocks).

## The modules

Looking for a function and not sure who owns it? This table answers that:

| Module | Package | What it owns | Page |
|---|---|---|---|
| `:config` | `<app>.config` | Every switch: `app.kt`, `ads.kt`, `splash.kt`, `language.kt`, `anim.kt`, ... (`AppConfig`, `AdsConfig`, ...) | [The config folder](#/architecture/configuration) |
| `:core:foundation:common` | `<app>.common` | `onClick`, `toast`, `16.dp`, `start<X>()`, `edgeToEdge`, `isOnline`, `themeColor` | [Helpers](#/basics/helpers) |
| `:core:foundation:prefs` | `<app>.prefs` | `PrefStore`, `AppPrefs` | [Preferences](#/basics/preferences) |
| `:core:foundation:anim` | `<app>.anim` | `fadeIn`, `pulse`, `startWith`, `animateItems`, the guide tour, `RadarLoader` | [Animation](#/basics/animation) |
| `:core:foundation:network` | `<app>.network` | `Network.api<T>(baseUrl)`, `safeCall { }`, `ApiResult` (Retrofit, OkHttp, Gson) | [Network](#/basics/network) |
| `:core:foundation:theme` | `<app>.theme` | The `?attr/app*` scheme, `app_colors.xml`, `AppTheme` | [Theme](#/basics/theme) |
| `:core:integration:firebase` | `<app>.firebase` | `firebaseEvent`, `logging`, `Crash`, `RemoteConfig`, `AdsConstant` | [Firebase](#/integrations/firebase) |
| `:core:integration:ads` | `<app>.ads` | `Ads.*`, `AdPlacements`, the exit sheet, GDPR, More Apps, `AppActions` | [Ads](#/integrations/ads) |
| `:core:integration:playstore` | `<app>.playstore` | `InAppUpdate`, `InAppReview` | [Play Store](#/integrations/playstore) |
| `:core:platform:base` | `<app>.base` | `BaseActivity`, `BaseViewModel`, `BaseAndroidViewModel`, `screenViewModel { }`, `ScreenConfig`, `AppLocale`, the routes (`Navigator`, `Routes`) | [Screens](#/basics/screens) |
| `:core:platform:pipeline` | `<app>.pipeline` | The screen pipes (`object XPipe : ScreenPipe`), `pipeline.kt` (when each runs), the window verbs | [The Screen Pipeline](#/architecture/pipeline) |
| `:core:platform:bootstrap` | `<app>.bootstrap` | `Bootstrap`: starts and connects the others | [The lifecycle](#/architecture/lifecycle) |

The Kotlin package is `<app>.<module>`. The Gradle namespace (where `R` and the bindings live) is
`<app>.core.<module>`. In `boot/` the theme's R is imported as `ThemeR`.

## The folders

On disk, the folders follow the layers:

```tree
PhotoCraft/
├── app/src/main/java/<pkg>/
│   ├── App.kt                         One line: Bootstrap.inject(this)
│   ├── boot/                          The start, one file per concern (AppBoot runs them)
│   └── feature/                       Splash, language, main, settings, update
├── config/                            Every switch, one file per concern (app.kt, ads.kt, splash.kt...)
├── core/
│   ├── foundation/                    Common, prefs, anim, theme, network
│   ├── integration/                   Firebase, ads, playstore
│   └── platform/                      Base, pipeline, bootstrap
├── ai/                                The agent workspace (skills, plans, event.md, assets/remote_config.json)
└── settings.gradle.kts                The modules, grouped by layer
```

Each core module has a `README.md` in its folder: the same reference as its page here, next to the code.

A multi-module app (`make:app --multi`) adds `feature/main/` (Main), `domain/` and `data/` next to `core/`, and
`make:feature` adds a folder under `feature/` for each feature. See [Modules and features](#/architecture/modules).

## Three rules

The layers only hold while everybody keeps to them. Three habits are enough:

- **The app has one core dependency.** `:core:platform:bootstrap` declares the others as `api`, so every import works
  in `:app`. Never add `project(":core:integration:ads")` to the app. A feature module does the same: it depends on
  bootstrap only.
- **No setup in screens.** Everything is set up once, in `boot/` and `Bootstrap`. Screens only call.
- **A new SDK gets a module.** Wrap it in `core/integration/<name>`, start it from `Bootstrap`, and call it from
  screens. Never add an SDK to `:app` directly.

## From here

The rules above keep modules apart. [Modules and features](#/architecture/modules) adds yours next to them, and
[the container](#/architecture/container) hands each one what it needs.
