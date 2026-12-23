# The structure

A make:app project is the app, `:config` (every switch) and eleven core modules in three layers. **A module depends only on its own layer or
the ones below it**: platform → integration → foundation. That one rule keeps every module small, and lets you reuse
the same `core/` folder in your next app.


```flow
:app --implementation--> :core:platform:bootstrap // api: re-exports every module below
# platform
base // BaseActivity, BaseViewModel, ScreenConfig, routes
pipeline --> base // the screen pipes and their timetable
bootstrap // the one init chain
# integration // one SDK each, wrapped
firebase // events, logs, Crashlytics, Remote Config
ads --> firebase // every ad format, AppActions, ActivityStack
playstore --> firebase // in-app update, in-app review
# foundation // no ad / Firebase SDKs
common // stateless helpers
prefs // saved settings
anim // every animation
theme --> anim | common
network --> common // Retrofit, OkHttp, safeCall (ads: More Apps)
# root // next to :app and :ai: yours to open first
config // every switch, one file per concern: every module reads it
```

## The modules

| Module | Package | What it owns | Page |
|---|---|---|---|
| `:config` | `<app>.config` | every switch: `app.kt`, `ads.kt`, `splash.kt`, `language.kt`, `anim.kt`, ... (`AppConfig`, `AdsConfig`, ...) | [The config folder](#/architecture/configuration) |
| `:core:foundation:common` | `<app>.common` | `onClick`, `toast`, `16.dp`, `start<X>()`, `edgeToEdge`, `isOnline`, `themeColor` | [Helpers](#/basics/helpers) |
| `:core:foundation:prefs` | `<app>.prefs` | `PrefStore`, `AppPrefs` | [Preferences](#/basics/preferences) |
| `:core:foundation:anim` | `<app>.anim` | `fadeIn`, `pulse`, `startWith`, `animateItems`, the guide tour, `RadarLoader` | [Animation](#/basics/animation) |
| `:core:foundation:network` | `<app>.network` | `Network.api<T>(baseUrl)`, `safeCall { }`, `ApiResult` (Retrofit, OkHttp, Gson) | [Network](#/basics/network) |
| `:core:foundation:theme` | `<app>.theme` | the `?attr/app*` scheme, `app_colors.xml`, `AppTheme` | [Theme](#/basics/theme) |
| `:core:integration:firebase` | `<app>.firebase` | `firebaseEvent`, `logging`, `Crash`, `RemoteConfig`, `AdsConstant` | [Firebase](#/integrations/firebase) |
| `:core:integration:ads` | `<app>.ads` | `Ads.*`, `AdPlacements`, the exit sheet, GDPR, More Apps, `AppActions` | [Ads](#/integrations/ads) |
| `:core:integration:playstore` | `<app>.playstore` | `InAppUpdate`, `InAppReview` | [Play Store](#/integrations/playstore) |
| `:core:platform:base` | `<app>.base` | `BaseActivity`, `BaseViewModel`, `BaseAndroidViewModel`, `screenViewModel { }`, `ScreenConfig`, `AppLocale`, the routes (`Navigator`, `Routes`) | [Screens](#/basics/screens) |
| `:core:platform:pipeline` | `<app>.pipeline` | the screen pipes (`object XPipe : ScreenPipe`), `pipeline.kt` (when each runs), the window verbs | [The Override](#/architecture/override) |
| `:core:platform:bootstrap` | `<app>.bootstrap` | `Bootstrap`: starts and connects the others | [The lifecycle](#/architecture/lifecycle) |

The Kotlin package is `<app>.<module>`. The Gradle namespace (where `R` and the bindings live) is
`<app>.core.<module>`. In `boot/` the theme's R is imported as `ThemeR`.

## The folders

```tree
PhotoCraft/
├── app/src/main/java/<pkg>/
│   ├── App.kt                         one line: Bootstrap.inject(this)
│   ├── boot/                          the start, one file per concern (AppBoot runs them)
│   └── feature/                       splash, language, main, settings, update
├── config/                            every switch, one file per concern (app.kt, ads.kt, splash.kt...)
├── core/
│   ├── foundation/                    common, prefs, anim, theme, network
│   ├── integration/                   firebase, ads, playstore
│   └── platform/                      base, pipeline, bootstrap
├── ai/                                the agent workspace (skills, plans, event.md, assets/remote_config.json)
└── settings.gradle.kts                the modules, grouped by layer
```

Each core module has a `README.md` in its folder: the same reference as its page here, next to the code.

A multi-module app (`make:app --multi`) adds `feature/main/` (Main), `domain/` and `data/` next to `core/`, and
`make:feature` adds a folder under `feature/` for each feature. See [Modules and features](#/architecture/modules).

## Three rules

- **The app has one core dependency.** `:core:platform:bootstrap` declares the others as `api`, so every import works
  in `:app`. Never add `project(":core:integration:ads")` to the app. A feature module does the same: it depends on
  bootstrap only.
- **No setup in screens.** Everything is set up once, in `boot/` and `Bootstrap`. Screens only call.
- **A new SDK gets a module.** Wrap it in `core/integration/<name>`, start it from `Bootstrap`, and call it from
  screens. Never add an SDK to `:app` directly.
