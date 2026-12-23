# The lifecycle

What runs, in order, from the moment the app starts until the user is on Main. Once you know this you know where to
look for anything: a setting goes into the chain, a screen decision into its ViewModel, and shared wiring into
`Bootstrap`.


```flow
# The app starts
Application.onCreate --> App.kt: Bootstrap.inject(this) --> boot/AppBoot.kt --> Bootstrap.setTheme().setRoutes().setAnalytics().setAds().setPlayStore().init(app)
  init --> Theme --> Analytics --> Anim --> Ads --> PlayStore
# The screens
SplashActivity --first launch--> LanguageActivity --Done--> MainActivity <--> SettingsActivity
SplashActivity --later launches--> MainActivity
UpdateDialog // over any screen while Remote Config says updateNow = yes
```

## 1. `App.kt` and `boot/`: the app's part

`App.kt` is one line, and it stays one line however much the app grows:

```kotlin title="app/src/main/java/<pkg>/App.kt"
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Bootstrap.inject(this)
    }
}
```

`Bootstrap.inject` is in `boot/AppBoot.kt`, next to one file per concern. Like `config/`, each thing you change at
start has its own small file, so a new route, provider or SDK never means editing the App class:

```tree
app/src/main/java/<pkg>/boot/
├── AppBoot.kt         Bootstrap.inject(app): the steps, in order
├── AnalyticsBoot.kt   the event box testers see
├── AdsBoot.kt         how ads look, their texts, when they show (setEnabled { })
├── PlayStoreBoot.kt   in-app update and review texts
├── UpdateBoot.kt      the force-update dialog on every screen
└── Providers.kt       every module's ServiceProvider (multi-module apps)
```

The screens have a file of their own, the one to read first: [`navigation/routes.kt`](#/architecture/navigation),
like Laravel's `routes/web.php`.

```kotlin title="app/src/main/java/<pkg>/boot/AppBoot.kt"
fun Bootstrap.inject(app: Application) {
    AppLanguage.adoptSystemPick()                 // Android 13+: the language picked in system settings
    Container.boot(Providers.all(app))            // multi-module apps: every module's dependencies

    Bootstrap
        .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)   // first: every module reads the theme
        .setRoutes(appRoutes)                                     // navigation/routes.kt: the screens
        .setAnalytics(AnalyticsBoot.eventBox(app))                // the event box testers see
        .setAds(AdsBoot.ads)                                      // how ads look, when they show
        .setPlayStore(PlayStoreBoot.playStore)                    // in-app update and review
        .init(app)                                                // last, once

    UpdateBoot.start(app)                                         // the force-update dialog, on every screen
    // artisan adds a boot step here
}
```

A new concern (billing, a crash reporter, a push SDK) is a new `XBoot.kt` and one line in `AppBoot.kt`. Apps made
before `boot/` keep the whole chain in `App.kt`, and artisan keeps writing their routes there.

Each `setX(...)` gets the **app's** part from its boot file: colours, texts, switches. Inside those blocks, `this` is the module's
object (`Analytics`, `Ads`, `PlayStore`), so you call its setters directly. A module left out of the chain never
starts. Without `setAds`, `Ads.banner(...)` does nothing.

`AppPrefs` needs no init: it's ready before `onCreate` (App Startup). The language is applied per screen, in
`BaseActivity.attachBaseContext`, so a screen never flashes in the old language.

## 2. `Bootstrap.init`: the shared wiring

`core/platform/bootstrap/.../Bootstrap.kt` connects the modules. They don't know each other's setup: the ads module
doesn't start Firebase, and the Play Store module doesn't know about ads. Bootstrap starts them in this order:

1. **Theme**: `AppTheme.init(app, style, mode)`, the saved light / dark / system mode before any screen.
2. **Analytics**: your block, then `Analytics.init(app)`. Firebase, Crashlytics, Timber, the event box and Remote
   Config's first fetch start here, because everything after this logs and reads remote values through it.
3. **Anim**: reads `config/anim.kt` itself (`AnimConfig.ENABLED`, `AnimConfig.*`). The guide's events go to Firebase.
4. **Ads**, only when `setAds` is in the chain: your block, then the shared wiring, then `Ads.init(app)`.
5. **PlayStore**, only when `setPlayStore` is in the chain.

What Bootstrap passes for you, the same in every app:

| Into | Bootstrap passes | So that |
|---|---|---|
| Ads | `setAppId(AdsConstant.APP_ID)` | the test id in a QA build, the live one with `LIVE_ADS = true` |
| Ads | `setEvents { firebaseEvent(name, params) }` | every ad load, show, fail and click reaches Firebase |
| Ads | `setLogger { tag, e -> logging(tag, e) }` | ad errors reach logcat and Crashlytics |
| Ads | `setConfigReady { RemoteConfig.awaitFetch() }` | the splash ad waits for the console's unit and switch |
| Ads | `setOnConfigChanged { RemoteConfig.onApplied(it) }` | a change in the console applies while the app is open |
| Ads | `setSplashTimeout { SplashConfig.AD_WAIT_MILLIS }` | how long the splash waits for its ad |
| Anim | nothing: `Anim` reads `AnimConfig` (`config/anim.kt`) | motion switched from one file |
| PlayStore | `onExternalFlow = { Ads.noAppOpen() }` | no app-open ad over Play's update and review screens |

### Add a module of your own

Say `:core:integration:billing`. Four small edits, and every screen can call it:

```kotlin title="settings.gradle.kts" diff
  // integration: one third-party SDK each, wrapped
  include(":core:integration:firebase")
  include(":core:integration:ads")
  include(":core:integration:playstore")
+ include(":core:integration:billing")
```

```kotlin title="core/platform/bootstrap/build.gradle.kts" diff
  dependencies {
      api(project(":core:integration:playstore"))
+     api(project(":core:integration:billing"))   // api: every module that uses bootstrap sees it
  }
```

```kotlin title="core/platform/bootstrap/.../Bootstrap.kt" diff
  object Bootstrap {
      private var playStore: (PlayStore.() -> Unit)? = null
+     private var billing: (Billing.() -> Unit)? = null

      fun setPlayStore(setup: PlayStore.() -> Unit = {}): Bootstrap = apply { playStore = setup }
+     fun setBilling(setup: Billing.() -> Unit): Bootstrap = apply { billing = setup }

      fun init(app: Application) {
          // ... Theme, Analytics, Anim, Ads, PlayStore
+         billing?.let { Billing.apply(it).init(app) }
      }
  }
```

```kotlin title="app/src/main/java/<pkg>/boot/AppBoot.kt" diff
  Bootstrap
      .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)
      .setPlayStore(PlayStoreBoot.playStore)
+     .setBilling(BillingBoot.billing)   // the app's part in its own boot/BillingBoot.kt, like every setX
      .init(app)
```

## 3. Splash

The launcher. No app-open ad here.

- `SplashViewModel` decides where to go: **Language** until the user has finished it once
  (`AppPrefs.languageDone`), then **Main**.
- On the first launch it starts loading the language screen's native right away (`Ads.preload`), so the ad is ready
  when that screen opens (`LanguageConfig.PRELOAD_AD`).
- `Ads.splash(this) { ... }` shows the splash app-open ad. It waits for Remote Config, then for the ad, for at most
  `SplashConfig.AD_WAIT_MILLIS`. Then it runs the block.
- The loading bar belongs to `SplashViewModel`. It creeps toward 95% over the splash timer and holds while the ad is
  up. When the ad closes, or the ad step is done, it runs to 100% and sends `Go`. The screen opens the next one only
  while it's in front, so closing the ad never leaves the splash stuck.
- With a force update on (`updateNow = yes`), there's no splash ad: the splash stays behind the update dialog.

## 4. Language

- **From the splash** (first launch): a radar loader covers the screen while the preloaded native arrives, for at
  most `LanguageConfig.LOADER_MAX_MILLIS`. Done saves the language, shows an interstitial, then opens Main.
- **From Settings**: no ads, a back arrow. Done goes back to the Main that's already open. When the language changed,
  that Main is recreated first, hidden under this screen, so it never flashes in the old language. Its ads come back
  from the cache with no new request.

## 5. Main

The empty shell you build on: a toolbar with Settings, the native banner at the bottom (SMALL), the exit sheet on
back, the resume app-open ad's first load (`Ads.loadAppOpen()`), the Play
in-app update check, and the notification permission (asked once, Android 13+). Your content replaces the
`main_content` frame.

## 6. Settings

Language, theme (a bottom sheet, then a crossfade into the new mode); share, rate, privacy policy, and the GDPR
privacy options where they apply; the version at the bottom. **No ad, ever**, and no app-open ad either.

## 7. The force-update dialog

When Remote Config `updateNow` is `yes`, `UpdateDialog` shows on every screen as it comes to the front. It can't be
closed: its button opens the Play Store page. A Remote Config change while the app is open shows it at once.
