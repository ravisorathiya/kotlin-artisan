# The config folder

"Where do I turn the ads off?" In most apps the answer is a search through four files, and a hope that you found them all.

In an artisan app every switch lives in one module, `:config`, one file per concern. It's Laravel's `config/` folder for
Android, and it sits at the root of the project next to `app/` and `ai/`. Open the file named after the thing you want to
change, change one line, build:

```tree
config/src/main/java/com/example/app/config/
├── app.kt        AppConfig        The two release flips: EVENT_BOX, LIVE_ADS
├── ads.kt        AdsConfig        Ads on or off, the AdMob app id, which test units, the wait loader
├── splash.kt     SplashConfig     How long the splash waits for its ad, the shortest it shows
├── language.kt   LanguageConfig   First launch, the native preload, the loader
├── anim.kt       AnimConfig       Motion on/off by kind, speed, the list entrance
├── gdpr.kt       GdprConfig       The consent form while testing
├── logging.kt    LoggingConfig    Logcat: Timber, volume, tags, the raw-log check
├── firebase.kt   FirebaseConfig   Crashlytics and Remote Config
├── events.kt     EventsConfig     The event box: session, which events it hides
└── features.kt   FeaturesConfig   Feature flags: val NEW_EDITOR by flag(false)
```

## Flip a switch, see what changes

One line in one file is enough, because the module that owns the feature reads it, and Gradle reads the same file at build time:

| You change | Who reads it | What you see |
|---|---|---|
| `LanguageConfig.LOADER = LangLoader.NONE` | `LanguageActivity.startLoader()` | The language list at once, no radar |
| `LanguageConfig.SHOW_FIRST_LAUNCH = false` | `SplashViewModel` | The splash goes straight to Main; Settings › Language still opens the screen |
| `SplashConfig.MIN_MILLIS = 2000L` | The splash | The splash shows for at least 2 s |
| `AnimConfig.LIST_STYLE = ListStyle.POP` | `:core:foundation:anim` | Every list's items pop in |
| `AppConfig.LIVE_ADS = true` | Gradle (the manifest's AdMob app id) and the ads module | Real ads, your ad units |
| `AppConfig.EVENT_BOX = false` | `Analytics` in `:core:integration:firebase` | No event box for testers |
| `AdsConfig.ADS_ENABLED = false` | The ads module | No ads at all: no SDK, no requests, no consent form; the splash goes straight on |

Say the loader on the language screen feels slow. This is the whole change:

```kotlin title="config/src/main/java/<app>/config/language.kt" diff
  object LanguageConfig {
      const val SHOW_FIRST_LAUNCH = true
      const val PRELOAD_AD = true
-     val LOADER = LangLoader.RADAR
+     val LOADER = LangLoader.NONE
      const val LOADER_MAX_MILLIS = 3000L
  }
```

## Who reads it

Why are these plain `const val` lines and not something smarter? Because two very different readers share them:

- **Kotlin.** Config is the lowest module: `common`, `anim`, `firebase`, `ads` and the features all see it (Firebase
  and Bootstrap re-export it as `api`). `Anim` reads `AnimConfig` itself; `AdsConstant.APP_ID` is `AdsConfig.APP_ID`.
- **Gradle.** `debug_config.gradle` (applied by the app) reads every `config/*.kt` as text, so the manifest gets
  `${admobAppId}` and every release build checks `AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`, `AdsConfig.APP_ID_LIVE`,
  `AdsConfig.ADS_ENABLED` and `FirebaseConfig.REMOTE_AUDIT_IN_RELEASE`. It also puts every flag of `features.kt` in
  `remote_config.json`. That's why each switch is a one-line `const val`.

```story
You flip a switch | One line, in plain Kotlin. | config/app.kt
The code reads it | In every module, as a constant. | AppConfig.LIVE_ADS
The build reads it too | For the manifest's ad id, and to warn you before a release. | debug_config.gradle
```

An app made with 0.26.0 has the module at `:core:foundation:config`. It stays there: every command finds it in either place.

## The files

You don't need to read these now. Come back when you're looking for one switch.

### app.kt: the release

| Switch | Default | What it does |
|---|---|---|
| `EVENT_BOX` | `true` | The event box on every screen, in debug and release builds. Timber and full logging follow it |
| `LIVE_ADS` | `false` | `false`: Google's test units and app id. `true`: your live units and `AdsConfig.APP_ID_LIVE` |

These two are the release: `EVENT_BOX = false`, `LIVE_ADS = true`. See [Ship a release](#/recipes/release).

### ads.kt

| Switch | Default | What it does |
|---|---|---|
| `ADS_ENABLED` | `true` | The master switch. `false`: no ads anywhere. The SDK isn't started, nothing loads, no consent form, no More Apps; every placement hides and the splash goes on. For a demo, a store video, or testing a flow without ads in the way. The release build and `artisan config:show` warn while it's off |
| `APP_ID_LIVE` | `""` | Your AdMob app id |
| `APP_ID` | Follows `LIVE_ADS` | The id the app and the manifest use. `🔗 auto` |
| `TEST_IDS` | `NEXT_GEN` | Google's sample units: `NEXT_GEN` or `ADMOB` |
| `INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS` | `false` / `1000L` | The short "Loading ad" screen before an interstitial |

`ADS_ENABLED` is the build's switch. A premium user is the app's own rule, set at run time:
`Bootstrap.setAds { setEnabled { !Premium.active } }`. Ads show only when both say yes.

### features.kt: feature flags

One line per flag: `val NEW_EDITOR by flag(false)`, read with `FeaturesConfig.NEW_EDITOR.isOn`. Remote Config can
turn it on for everyone and `artisan app:flag` on your phone. See [Feature flags](#/architecture/flags).

### splash.kt

| Switch | Default | What it does |
|---|---|---|
| `AD_WAIT_MILLIS` | `3000L` | The longest the splash waits for its ad |
| `LOAD_DURING_FETCH` | `true` | Load the ad while Remote Config fetches |
| `OFFLINE_MILLIS` | `1000L` | How long it shows with no network |
| `MIN_MILLIS` | `0L` | The shortest it shows. `0` = off |

### language.kt

| Switch | Default | What it does |
|---|---|---|
| `SHOW_FIRST_LAUNCH` | `true` | The language screen on first launch. `false` goes straight to Main |
| `PRELOAD_AD` | `true` | Preload its native ad during the splash |
| `LOADER` | `LangLoader.RADAR` | What shows while the native loads: `RADAR` or `NONE` |
| `LOADER_MAX_MILLIS` | `3000L` | The longest the loader shows |

### anim.kt

| Switch | Default | What it does |
|---|---|---|
| `ENABLED` | `true` | Every animation. `false` = none |
| `LIST` / `NAVIGATION` / `GUIDE` / `LOOPS` | `true` | One kind of motion each |
| `SPEED` | `1.0f` | Scales every duration (`2.0f` is slow motion) |
| `LIST_STYLE` | `ListStyle.SLIDE_UP` | How list rows come in: `FADE`, `SLIDE_UP`, `SLIDE_START`, `POP`, `ZOOM`, `NONE` |

### gdpr.kt, logging.kt, firebase.kt, events.kt

The consent form while testing (`DEBUG_GEOGRAPHY`, `RESET_ON_START`); logcat (`TIMBER`, `VOLUME`, the tags,
`FAIL_RELEASE_ON_RAW_LOGS`); Crashlytics and Remote Config (`CRASHLYTICS_IN_DEBUG`, `REMOTE_LIVE_UPDATES`,
`AWAIT_REMOTE_FETCH_MILLIS`, `REMOTE_AUDIT_IN_RELEASE`, ...); the event box (`BOX_SESSION_HOURS`, `BOX_BYPASS`, the
bypass lists). Each file says what every line does. The module's own `README.md` has the full table.

## A new switch

The files are yours, so a switch of your own is one more line, in the file of its concern and the region it belongs to:

```kotlin title="config/language.kt"
// region 🌐 Loader
val LOADER = LangLoader.RADAR
const val LOADER_MAX_MILLIS = 3000L
const val LOADER_HAPTIC = true
// endregion
```

That's all. The rest of the app reads it as `LanguageConfig.LOADER_HAPTIC`. Three habits keep the folder easy to read:

- `const val NAME` in capitals, one per line, so Gradle can read it too.
- A choice of more than two is an enum next to it (`LangLoader`, `ListStyle`): a new kind is one value and one
  `when` branch. The same line can pick a whole implementation: [Swap a driver](#/architecture/drivers).
- A new concern gets a new file: `config/billing.kt` with `object BillingConfig`.

The files are yours: artisan writes each one once and never changes a value. When a newer artisan adds a switch,
`make:firebase` / `make:ads` add it at the end of the file in a `➕ Added by artisan` region.

## From AppSwitches

Before 0.26.0 every switch was in one `AppSwitches.kt` in the Firebase module. `make:firebase` or `make:ads` on such an
app makes the config module, moves every value to its file, rewrites each `AppSwitches.X` in your code with its import,
then deletes `AppSwitches.kt`. A switch of your own goes to `config/app.kt`. A second run changes nothing.

| AppSwitches | Now |
|---|---|
| `ENABLE_EVENT_BOX`, `ENABLE_LIVE_AD` | `AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS` |
| `ADMOB_APP_ID_LIVE`, `TEST_AD_IDS`, `INTER_WAIT_*` | `AdsConfig.APP_ID_LIVE`, `AdsConfig.TEST_IDS`, `AdsConfig.INTER_WAIT_*` |
| `SPLASH_AD_WAIT_MILLIS`, `SPLASH_LOAD_DURING_FETCH`, `SPLASH_OFFLINE_MILLIS` | `SplashConfig.AD_WAIT_MILLIS`, `LOAD_DURING_FETCH`, `OFFLINE_MILLIS` |
| `PRELOAD_LANGUAGE_AD`, `LANG_RADAR_SHOW`, `LANG_RADAR_DURATION_MAX` | `LanguageConfig.PRELOAD_AD`, `LOADER` (`false` → `NONE`), `LOADER_MAX_MILLIS` |
| `ENABLE_ANIMATIONS`, `ANIM_*` | `AnimConfig.ENABLED`, `AnimConfig.*` |
| `GDPR_*` | `GdprConfig.*` |
| `ENABLE_TIMBER`, `LOGGING_VOLUME`, `LOG_CALLER_LOCATION`, `TAG_*` | `LoggingConfig.TIMBER`, `VOLUME`, `CALLER_LOCATION`, `TAG_*` |
| Crashlytics, `REMOTE_CONFIG_*` | `FirebaseConfig.*` (`REMOTE_LIVE_UPDATES`, `REMOTE_FETCH_INTERVAL_SECONDS`, `REMOTE_AUDIT_IN_RELEASE`) |
| `EVENT_BOX_SESSION_HOURS`, `EVENT_BOX_BYPASS`, `BYPASS_*`, `ALWAYS_SHOW` | `EventsConfig.BOX_SESSION_HOURS`, `BOX_BYPASS`, `BYPASS_*`, `ALWAYS_SHOW` |

## Rules

- Change a switch in its file, never in the code that reads it.
- One concern, one file. A switch two features share goes in `app.kt`.
- No logic here: values only. The code that acts on a value lives in the module that owns the feature.
