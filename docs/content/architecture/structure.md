# The structure

A make:app project is the app plus ten core modules in three layers. **A module depends only on its own layer or
the ones below it**: platform → integration → foundation. That one rule keeps every module small, and lets you reuse
the same `core/` folder in your next app.

<div class="stack" role="img" aria-label="Four layers, top to bottom: your app, platform, integration, foundation. A module depends only on the layers below it.">
<div class="stack-row is-app" style="--n:0"><span class="stack-name">your app</span><span class="stack-chips"><i style="--k:0">:app</i><i style="--k:1">App.kt</i><i style="--k:2">:feature:*</i></span><span class="stack-note">depends on bootstrap only</span></div>
<div class="stack-row is-platform" style="--n:1"><span class="stack-name">platform</span><span class="stack-chips"><a href="#/basics/screens" style="--k:0">base</a><a href="#/architecture/lifecycle" style="--k:1">bootstrap</a></span><span class="stack-note">screen bases, the one init chain</span></div>
<div class="stack-row is-integration" style="--n:2"><span class="stack-name">integration</span><span class="stack-chips"><a href="#/integrations/firebase" style="--k:0">firebase</a><a href="#/integrations/ads" style="--k:1">ads</a><a href="#/integrations/playstore" style="--k:2">playstore</a></span><span class="stack-note">one SDK each, wrapped</span></div>
<div class="stack-row is-foundation" style="--n:3"><span class="stack-name">foundation</span><span class="stack-chips"><a href="#/basics/helpers" style="--k:0">common</a><a href="#/basics/preferences" style="--k:1">prefs</a><a href="#/basics/theme" style="--k:2">theme</a><a href="#/basics/animation" style="--k:3">anim</a><a href="#/basics/network" style="--k:4">network</a></span><span class="stack-note">no ad or Firebase SDKs</span></div>
<span class="stack-drop" aria-hidden="true"></span>
</div>
<p class="cap" style="text-align:center">The red dot is a dependency: it only ever falls. Click a module for its page.</p>

::: details The same, as text
```text
                 :app  ──implementation──▶  :core:platform:bootstrap
                                                 │ api (re-exports every module below)
  ┌─ platform ────────────────────────────────────────────────────────────────┐
  │   base        BaseActivity, BaseViewModel, ScreenConfig, routes           │
  │   bootstrap   the one init chain                                          │
  └───────────────────────────────────────────────────────────────────────────┘
  ┌─ integration (one SDK each, wrapped) ─────────────────────────────────────┐
  │   firebase    events, logs, Crashlytics, Remote Config, AppSwitches       │
  │   ads ──▶ firebase       every ad format, AppActions, ActivityStack       │
  │   playstore ──▶ firebase in-app update, in-app review                     │
  └───────────────────────────────────────────────────────────────────────────┘
  ┌─ foundation (no ad / Firebase SDKs) ──────────────────────────────────────┐
  │   common      stateless helpers         prefs   saved settings            │
  │   anim        every animation           theme ──▶ anim, common            │
  │   network ──▶ common   Retrofit, OkHttp, safeCall (ads: More Apps)        │
  └───────────────────────────────────────────────────────────────────────────┘
```
:::

## The modules

| Module | Package | What it owns | Page |
|---|---|---|---|
| `:core:foundation:common` | `<app>.common` | `onClick`, `toast`, `16.dp`, `start<X>()`, `edgeToEdge`, `isOnline`, `themeColor` | [Helpers](#/basics/helpers) |
| `:core:foundation:prefs` | `<app>.prefs` | `PrefStore`, `AppPrefs` | [Preferences](#/basics/preferences) |
| `:core:foundation:anim` | `<app>.anim` | `fadeIn`, `pulse`, `startWith`, `animateItems`, the guide tour, `RadarLoader` | [Animation](#/basics/animation) |
| `:core:foundation:network` | `<app>.network` | `Network.api<T>(baseUrl)`, `safeCall { }`, `ApiResult` (Retrofit, OkHttp, Gson) | [Network](#/basics/network) |
| `:core:foundation:theme` | `<app>.theme` | the `?attr/app*` scheme, `app_colors.xml`, `AppTheme` | [Theme](#/basics/theme) |
| `:core:integration:firebase` | `<app>.firebase` | `firebaseEvent`, `logging`, `Crash`, `RemoteConfig`, `AdsConstant`, `AppSwitches` | [Firebase](#/integrations/firebase) |
| `:core:integration:ads` | `<app>.ads` | `Ads.*`, `AdPlacements`, the exit sheet, GDPR, More Apps, `AppActions` | [Ads](#/integrations/ads) |
| `:core:integration:playstore` | `<app>.playstore` | `InAppUpdate`, `InAppReview` | [Play Store](#/integrations/playstore) |
| `:core:platform:base` | `<app>.base` | `BaseActivity`, `BaseViewModel`, `BaseAndroidViewModel`, `screenViewModel { }`, `ScreenConfig`, `AppLocale`, the routes (`Navigator`, `Routes`) | [Screens](#/basics/screens) |
| `:core:platform:bootstrap` | `<app>.bootstrap` | `Bootstrap`: starts and connects the others | [The lifecycle](#/architecture/lifecycle) |

The Kotlin package is `<app>.<module>`. The Gradle namespace (where `R` and the bindings live) is
`<app>.core.<module>`. In `App.kt` the theme's R is imported as `ThemeR`.

## The folders

```text
MyApp/
├── app/src/main/java/<pkg>/
│   ├── App.kt                         the one chain
│   └── feature/
│       ├── splash/    language/    main/    settings/    update/
├── core/
│   ├── foundation/  common/  prefs/  anim/  theme/
│   ├── integration/ firebase/  ads/  playstore/
│   └── platform/    base/  bootstrap/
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
- **No setup in screens.** Everything is set up once, in `App.kt` and `Bootstrap`. Screens only call.
- **A new SDK gets a module.** Wrap it in `core/integration/<name>`, start it from `Bootstrap`, and call it from
  screens. Never add an SDK to `:app` directly.
