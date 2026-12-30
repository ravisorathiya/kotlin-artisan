# Skill: The app map (how the pieces connect, how to build on it)

Read this first on any task in an app `artisan make:app` made. It is the map. The other skills are for when you need
details: [bootstrap.md](bootstrap.md) (every core call), [wire_ad.md](wire_ad.md) (an ad in a screen), [theme.md](theme.md)
(colours), [analytics_events.md](analytics_events.md) (events), [logging.md](logging.md) (logs).

To see this app as it is now: `artisan about` (modules, features, routes, providers), `artisan route:list` (every
route and its Activity), `artisan config:show` (every switch). If the code disagrees with this file, the code wins. Fix this file in the same change. `<app>` is the app's package.

---

## 1. The layers

```
:app ──► :core:platform:bootstrap        (the app depends on this one module only: it re-exports the rest)

platform     base (BaseActivity, BaseViewModel, ScreenConfig, AppLocale) · bootstrap (the one init chain)
   ▼
integration  firebase (events, logs, Crashlytics, Remote Config) · ads (every ad, AppActions) · playstore (update, review)
   ▼
foundation   common (helpers) · prefs (AppPrefs, PrefStore) · theme (?attr/app*, AppTheme) · anim (every animation)
```

:config, at the root next to :app and :ai: every switch, one file per concern. Every module reads it.

A module uses only its own layer or the ones below. Never add a `project(":core:...")` line to `:app`, and never let a
foundation module import an integration one.

| Module | Owns | You touch it for |
|---|---|---|
| `:config` (root) | `AppConfig`, `AdsConfig`, `SplashConfig`, `LanguageConfig`, `AnimConfig` ... (`config/app.kt`, `ads.kt` ...) | a build switch: one `const val` in its concern's file |
| `foundation:common` | `onClick`, `toast`, `dp`, `edgeToEdge`, `themeColor`, formats | a stateless helper |
| `foundation:prefs` | `AppPrefs` (shared settings), `PrefStore` | a saved value: one line in `AppPrefs` |
| `foundation:theme` | `app_colors.xml`, `?attr/app*`, `AppTheme` | a colour or a rebrand |
| `foundation:anim` | `Anim`, `fadeIn`, `pulse`, `startWith`, `guide`, `RadarLoader` | motion |
| `integration:firebase` | `firebaseEvent`, `logging`, `AdsConstant` | an event, a log, a remote value |
| `integration:ads` | `Ads.*`, `AdPlacements`, `AppActions`, `ActivityStack` | an ad, share / rate / privacy |
| `integration:playstore` | `InAppUpdate`, `InAppReview` | update or review prompts |
| `platform:base` | `BaseActivity`, `BaseViewModel`, `ScreenConfig` + `screen/` (the Screen Pipeline's engine), `ViewModelConfig`, `AppLocale` | every new screen extends these |
| `platform:pipeline` | the screen pipes (`object XPipe : ScreenPipe`), `pipeline.kt` (when each runs), `Window.kt` verbs | a screen behaviour: `artisan make:pipe` |
| `platform:bootstrap` | `Bootstrap` | nothing, unless a module gets a new setting |
| `platform:testing` | `ScreenRule`, `withEach` (tests only, never in the app) | nothing: a test goes next to what it tests ([testing.md](testing.md)) |

## 2. Start-up, in order

1. `App.onCreate`: `AppLanguage.adoptSystemPick()`, then the chain
   `Bootstrap.setTheme(...).setAnalytics { }.setAds { }.setPlayStore { }.init(this)`.
   `init` runs Theme → Analytics → Anim → Ads → PlayStore. App-specific values (texts, colours, the event box look)
   live in `app/.../boot/` (one file per concern: `AnalyticsBoot`, `AdsBoot`, `PlayStoreBoot`, `UpdateBoot`, `Providers`; `AppBoot.kt` runs them in order; the screens are in `navigation/routes.kt`). `App.kt` is one line and never changes. Shared wiring (Firebase events into the ads, Remote Config waits, the switches) lives in
   `Bootstrap.kt`.
2. `App.onCreate` also registers `UpdateDialog`: while Remote Config `updateNow` is `yes`, every screen shows the
   force-update dialog.
3. **Splash** (`AppTheme.Splash`, launcher). It preloads the language native on the first launch
   (`LanguageConfig.PRELOAD_AD`) and shows the splash app-open ad (`Ads.splash`). Then it goes to
   Language (first launch) or Main. With a force update on, it stays behind the update dialog.
4. **Language** (first launch, or from Settings). On first launch the radar loader covers it while the native loads
   (`LanguageConfig.LOADER`). Done → an interstitial → Main.
5. **Main**: the empty shell to build on. It has the toolbar (Settings), the bottom banner (`AdPlacements.main`), the
   exit sheet on back and the Play update check. It never asks for a permission: ask for notifications where the user
   sees why ([permission.md](permission.md)).
6. **Settings**: language, theme (bottom sheet, crossfade), share, rate, privacy, and GDPR options where they apply.
   It has no ads and no app-open ad.

## 3. Add a screen

**Generate it, don't hand-write it:** `artisan make:screen <name>` (one screen, in a module you pick) or
`artisan make:feature <name>` (a feature: its own module in a multi-module app). Both write the five classes, the
layout, the manifest entry, the strings and the events. [feature.md](feature.md) has the module rules, routes and
the Container ([container.md](container.md)). By hand, the shape is:

```
app/src/main/java/<pkg>/feature/<x>/
    XActivity.kt     extends BaseActivity, view binding (BaseActivity does edge-to-edge)
    XViewModel.kt    extends BaseViewModel<XState, XAction, XEvent> (BaseAndroidViewModel when it needs a Context)
    XState.kt        data class: everything the screen draws
    XAction.kt       sealed interface: everything the user can do
```

1. Create the layout `activity_x.xml`. Use only `?attr/app*` colours and `@string/` texts.
2. The Activity sends clicks as `viewModel.onAction(XAction.Y)` and draws `viewModel.state` with
   `flowWithLifecycle(lifecycle).onEach { }.launchIn(lifecycleScope)`. Keep the logic in the ViewModel. The ViewModel
   loads the screen's data itself in `override suspend fun onStart()`: the Activity has no load call and no
   `savedInstanceState` check.
3. Add `<activity android:name=".feature.x.XActivity" />` to the app manifest.
4. Make the ViewModel with `private val viewModel by screenViewModel { handle -> XViewModel(handle) }` (its
   SavedStateHandle and dependencies; never write a factory). Open it with `start<XActivity>()` (same module),
   `open(Routes.X)` (another module), or `startWith<XActivity>(Screen.FADE)` for a different transition. To put an
   interstitial first: `Ads.inter(this, "main_open_x") { start<XActivity>() }`.
5. Screen-level switches go in one line: `override val screenConfig get() = super.screenConfig.copy(showAppOpenAd = false)`.
   Also `orientation`, `systemBars`, `barIcons`, `insets`, `transition`, `themeLock`, `cutout`, `keyboard`,
   `brightness`, `keepScreenOn`, `blockScreenshots`, `screenName` (base/ScreenConfig.kt lists the values). Never
   write that by hand in the Activity (requestedOrientation, window flags, edgeToEdge, screenMotion).
   A behaviour no setting covers yet (Back, picture-in-picture, privacy, an idle lock): `artisan list:pipes`, then
   `artisan make:pipe <name>`: a setting and a pipe in :core:platform:pipeline's pipes/. Never an `if` in BaseActivity (the
   screen-pipeline skill).
   The ViewModel's state has its own switches the same way: `override val viewModelConfig get() =
   super.viewModelConfig.copy(sharing = StateSharing.ONCE)` (load once), `loadOnStart = false` (a button loads),
   `stopTimeoutMs` (base/ViewModelConfig.kt). Only a screen that mixes other flows into its state overrides `state`
   itself (`combine(_state, ...).withLoad { load() }.stateIn(...)`).
6. Add every string to `values/strings.xml` and to the 11 `values-xx` folders. `artisan check:strings` lists the
   missing ones.
7. Add events `x_on_create`, `x_<thing>_click`, ... with `firebaseEvent(...)`, and their rows in `event/event.md`.
   Then run `artisan check:events`.

## 4. Where a thing goes

| You need | Put it in |
|---|---|
| a build-time switch (on/off, a timeout) | the file of its concern in `:config` (`config/splash.kt`, `ads.kt` ...): one `const val` per line |
| a value the server can change | `AdsConstant.kt`: one `remoteString` / `remoteAdUnit` line |
| an ad slot | `AdsConstant` (unit + `show...` switch), one line in `AdPlacements.kt`, one call in the screen ([wire_ad.md](wire_ad.md)) |
| a saved setting several screens read | `AppPrefs.kt`: `var x by boolean("x", false)` |
| a colour | `?attr/app*` in layouts; the value in `app_colors.xml` (brand once, surfaces per mode) |
| motion | `:core:foundation:anim` calls, never `view.animate()` |
| a log / a caught error | `logDebug(...)` / `logging("Where", e)`, never `Log` or `println` |
| a helper with no state | `:core:foundation:common` |
| share / rate / a link | `AppActions` (skips the next app-open ad, toasts when no app can open it) |

## 5. Rules

- **Files with `artisan:managed` on the first line belong to artisan.** Don't edit them. `make:ads` / `make:firebase`
  refresh them, and an edited copy gets a `.new` next to it. The app's own files have no marker: the `config/*.kt` files,
  `AdsConstant.kt`, `AdPlacements.kt`, `Bootstrap.kt`, `AppPrefs.kt`, `app_colors.xml` and everything in `:app`.
- **Ads look:** override a module layout by copying it into `app/src/main/res/layout` under the same name, keeping
  every id. The app already does this for `native_*`, `shimmer_native_*` and `more_apps_*`.
- **Before a release:** `AppConfig.EVENT_BOX = false`, `AppConfig.LIVE_ADS = true`, `AdsConfig.APP_ID_LIVE`, every `live = ""`
  in `AdsConstant`. The release build warns about any you missed.
- No ads in Settings. No new SDK inside `:app`: wrap it in a core module first.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "..."` (it lists the screens and modules) |
| Commands | `artisan about`, `artisan list:screens`, `artisan list:modules` |
| Prove it | `artisan check:health` |
| Next to it | [feature.md](feature.md), [navigation.md](navigation.md), [container.md](container.md) |
