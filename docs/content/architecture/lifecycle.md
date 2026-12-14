# The lifecycle

What runs, in order, from the moment the app starts until the user is on Main. Once you know this you know where to
look for anything: a setting goes into the chain, a screen decision into its ViewModel, and shared wiring into
`Bootstrap`.

<div class="flow chain" style="--steps:10" role="img" aria-label="Start-up order: Application.onCreate, App.kt, then Bootstrap.init starts Theme, Analytics, Anim, Ads, PlayStore, then Splash, then Main.">
<span class="flow-node" style="--n:0"><b>1</b>Application.onCreate</span>
<span class="flow-node" style="--n:1"><b>2</b>App.kt chain</span>
<span class="flow-node" style="--n:2"><b>3</b>Theme</span>
<span class="flow-node" style="--n:3"><b>4</b>Analytics</span>
<span class="flow-node" style="--n:4"><b>5</b>Anim</span>
<span class="flow-node" style="--n:5"><b>6</b>Ads</span>
<span class="flow-node" style="--n:6"><b>7</b>PlayStore</span>
<span class="flow-node" style="--n:7"><b>8</b>Splash</span>
<span class="flow-node" style="--n:8"><b>9</b>Main</span>
</div>
<p class="cap chain-cap" style="text-align:center">Watch the order: 3 to 7 run inside <code>Bootstrap.init</code>, each only if its <code>setX { }</code> is in the chain. Language comes between Splash and Main on the first launch only.</p>

::: details The same, as text
```text
Application.onCreate
  └─ App.kt ── Bootstrap.setTheme().setAnalytics{}.setAds{}.setPlayStore{}.init(this)
                   └─ init: Theme → Analytics → Anim → Ads → PlayStore
SplashActivity ──first launch──▶ LanguageActivity ──Done──▶ MainActivity ◀──▶ SettingsActivity
       └──────────────── later launches ────────────────────▶┘
UpdateDialog: over any screen while Remote Config says updateNow = yes
```
:::

## 1. `App.kt`: the app's part

`App.kt` is yours. artisan writes it once and never changes it.

```kotlin title="app/src/main/java/<pkg>/App.kt"
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.adoptSystemPick()          // Android 13+: the language picked in system settings

        Bootstrap
            .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)   // first: every module reads the theme
            .setAnalytics { setIcon(...).setShake(...) }               // the event box testers see
            .setAds { setColors { ... }.setTexts(AdTexts(...)) }        // how ads look, when they show
            .setPlayStore { setTexts(PlayTexts(...)) }                  // in-app update and review
            .init(this)                                                 // last, once

        // the force-update dialog: on every screen as it comes to the front
        registerActivityLifecycleCallbacks(...) { UpdateDialog.onResumed(activity) }
        RemoteConfig.onApplied { UpdateDialog.showOnCurrent() }
    }
}
```

Each `setX { }` block is the **app's** part: colours, texts, switches. Inside the block, `this` is the module's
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
3. **Anim**: the switches from `AppSwitches` (`ENABLE_ANIMATIONS`, `ANIM_*`). The guide's events go to Firebase.
4. **Ads**, only when `setAds` is in the chain: your block, then the shared wiring, then `Ads.init(app)`.
5. **PlayStore**, only when `setPlayStore` is in the chain.

What Bootstrap passes for you, the same in every app:

| Into | Bootstrap passes | So that |
|---|---|---|
| Ads | `setAppId(AdsConstant.APP_ID)` | the test id in a QA build, the live one with `ENABLE_LIVE_AD = true` |
| Ads | `setEvents { firebaseEvent(name, params) }` | every ad load, show, fail and click reaches Firebase |
| Ads | `setLogger { tag, e -> logging(tag, e) }` | ad errors reach logcat and Crashlytics |
| Ads | `setConfigReady { RemoteConfig.awaitFetch() }` | the splash ad waits for the console's unit and switch |
| Ads | `setOnConfigChanged { RemoteConfig.onApplied(it) }` | a change in the console applies while the app is open |
| Ads | `setSplashTimeout { AppSwitches.SPLASH_AD_WAIT_MILLIS }` | how long the splash waits for its ad |
| Anim | `setEnabled`, `setCategory`, `setSpeed` from `AppSwitches` | motion switched from one file |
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

```kotlin title="app/src/main/java/<pkg>/App.kt" diff
  Bootstrap
      .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)
      .setPlayStore { setTexts(PlayTexts(...)) }
+     .setBilling { setProducts("premium_monthly") }   // the app's part, like every setX { }
      .init(this)
```

## 3. Splash

The launcher. No app-open ad here.

- `SplashViewModel` decides where to go: **Language** until the user has finished it once
  (`AppPrefs.languageDone`), then **Main**.
- On the first launch it starts loading the language screen's native right away (`Ads.preload`), so the ad is ready
  when that screen opens (`AppSwitches.PRELOAD_LANGUAGE_AD`).
- `Ads.splash(this) { ... }` shows the splash app-open ad. It waits for Remote Config, then for the ad, for at most
  `SPLASH_AD_WAIT_MILLIS`. Then it runs the block.
- The loading bar belongs to `SplashViewModel`. It creeps toward 95% over the splash timer and holds while the ad is
  up. When the ad closes, or the ad step is done, it runs to 100% and sends `Go`. The screen opens the next one only
  while it's in front, so closing the ad never leaves the splash stuck.
- With a force update on (`updateNow = yes`), there's no splash ad: the splash stays behind the update dialog.

## 4. Language

- **From the splash** (first launch): a radar loader covers the screen while the preloaded native arrives, for at
  most `LANG_RADAR_DURATION_MAX`. Done saves the language, shows an interstitial, then opens Main.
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
