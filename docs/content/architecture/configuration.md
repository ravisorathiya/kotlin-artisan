# The Config Folder

::: picture
Wi-Fi off, dark mode on, do not disturb. You don't open ten apps for that. You swipe down, and every switch is right there, with its
name.
:::

"Where do I turn the ads off?" has the same kind of answer here. Every switch of the app lives in one folder, `config/`, one file
per concern. You open the file named after the thing you want to change.

## The problem

Settings like to hide where they're used. Each of these looked fine on the day it was written:

```kotlin title="Four files, four switches nobody can find"
delay(3000)                                   // SplashViewModel.kt: wait for the ad
val showLoader = true                         // LanguageActivity.kt
private const val TEST_ADS = true             // AdsManager.kt: TODO false before release!!!
animator.duration = 300 * 2                   // PhotoAdapter.kt: slower, the boss asked
```

*What do I have to change before a release?* Nobody can say, so somebody greps for "TODO" and hopes. One missed line, and the app
goes to the store with test ads.

## The command to remember

You can open the folder, or have it read to you:

```live
config:show app
```

The day before a release, this is the one to run. Its note says what each switch should be.

## What it adds

One small file per concern, so the file's name is the answer to "where is it?":

```story
The release | The two switches to flip before the store. | config/app.kt
Ads | On or off, your app id, which test ads. | config/ads.kt
The splash | How long it waits, how long it shows. | config/splash.kt
The language screen | On first launch or not, and its loader. | config/language.kt
Motion | On or off, how fast, how lists come in. | config/anim.kt
New features | Built, but not open to everybody yet. | config/features.kt
The consent form | How it behaves while you test. | config/gdpr.kt
Logs | What goes to logcat, and how much. | config/logging.kt
Crashes and Remote Config | When they report and fetch. | config/firebase.kt
The event box | What testers see, and for how long. | config/events.kt
```

You don't create them. `artisan make:app` does, each switch with a comment that says what it does.

## How it connects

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

You didn't open the language screen. It reads the switch itself. And your code isn't the only reader: Gradle reads the same
line when it builds the app. Flip `LIVE_ADS` to `true` and both change together: your code loads your ads instead of Google's test
ads, and the manifest gets your app id instead of the test one. Nobody typed it twice, so they can't disagree.

## Add as many as you like

The files are yours, so a switch of your own is one more line, in the file of its concern:

```kotlin title="config/language.kt"
const val LOADER_HAPTIC = true
```

The rest of the app reads it as `LanguageConfig.LOADER_HAPTIC`. Which kind do you need?

```story
Yes or no | The most common one. | const val SHOW_FIRST_LAUNCH = true
How much | A time, a speed, a size. | const val MIN_MILLIS = 2000L
Which one | More than two choices: an enum. | val LOADER = LangLoader.NONE
Not for everybody yet | A flag, which can change without a new version. | val NEW_EDITOR by flag(false)
A new concern | A file of its own. | config/billing.kt
```

Four habits keep the switches easy to read:

- One switch per line, in capitals, so Gradle can read it too.
- Only values here. The code that acts on them lives with its feature.
- Change a switch in its file, never in the code that reads it.
- Two features share it? Then it goes in `app.kt`.

## What you win

For an app with one setting, a constant in the screen is fine. Then the app grows:

| Later | Settings where they're used | The config folder |
|---|---|---|
| Release day | Search for "TODO", and hope | `artisan config:show`, and it says what isn't ready |
| "Make the splash shorter" | Find the right `3000` | `config/splash.kt` |
| A demo without ads | Comment out calls | `ADS_ENABLED = false` |
| The manifest needs it too | Write it twice | Gradle reads the same line |
| Somebody new joins | They ask you | They read ten short files |

## To look things up

::: details What happens when I flip...
| You change | Who reads it | What you see |
|---|---|---|
| `LanguageConfig.LOADER = LangLoader.NONE` | `LanguageActivity.startLoader()` | The language list at once, no radar |
| `LanguageConfig.SHOW_FIRST_LAUNCH = false` | `SplashViewModel` | The splash goes straight to Main; Settings › Language still opens the screen |
| `SplashConfig.MIN_MILLIS = 2000L` | The splash | The splash shows for at least 2 s |
| `AnimConfig.LIST_STYLE = ListStyle.POP` | `:core:foundation:anim` | Every list's items pop in |
| `AppConfig.LIVE_ADS = true` | Gradle (the manifest's AdMob app id) and the ads module | Real ads, your ad units |
| `AppConfig.EVENT_BOX = false` | `Analytics` in `:core:integration:firebase` | No event box for testers |
| `AdsConfig.ADS_ENABLED = false` | The ads module | No ads at all: no SDK, no requests, no consent form; the splash goes straight on |
:::

::: details app.kt: the release
| Switch | Default | What it does |
|---|---|---|
| `EVENT_BOX` | `true` | The event box on every screen, in debug and release builds. Timber and full logging follow it |
| `LIVE_ADS` | `false` | `false`: Google's test units and app id. `true`: your live units and `AdsConfig.APP_ID_LIVE` |

These two are the release: `EVENT_BOX = false`, `LIVE_ADS = true`. See [Ship a Release](#/recipes/release).
:::

::: details ads.kt
| Switch | Default | What it does |
|---|---|---|
| `ADS_ENABLED` | `true` | The master switch. `false`: no ads anywhere. The SDK isn't started, nothing loads, no consent form, no More Apps; every placement hides and the splash goes on. For a demo, a store video, or testing a flow without ads in the way. The release build and `artisan config:show` warn while it's off |
| `APP_ID_LIVE` | `""` | Your AdMob app id |
| `APP_ID` | Follows `LIVE_ADS` | The id the app and the manifest use. `🔗 auto` |
| `TEST_IDS` | `NEXT_GEN` | Google's sample units: `NEXT_GEN` or `ADMOB` |
| `INTER_WAIT_LOADER` / `INTER_WAIT_MILLIS` | `false` / `1000L` | The short "Loading ad" screen before an interstitial |

`ADS_ENABLED` is the build's switch. A premium user is the app's own rule, set at run time:
`Bootstrap.setAds { setEnabled { !Premium.active } }`. Ads show only when both say yes.
:::

::: details splash.kt
| Switch | Default | What it does |
|---|---|---|
| `AD_WAIT_MILLIS` | `3000L` | The longest the splash waits for its ad |
| `LOAD_DURING_FETCH` | `true` | Load the ad while Remote Config fetches |
| `OFFLINE_MILLIS` | `1000L` | How long it shows with no network |
| `MIN_MILLIS` | `0L` | The shortest it shows. `0` = off |
:::

::: details language.kt
| Switch | Default | What it does |
|---|---|---|
| `SHOW_FIRST_LAUNCH` | `true` | The language screen on first launch. `false` goes straight to Main |
| `PRELOAD_AD` | `true` | Preload its native ad during the splash |
| `LOADER` | `LangLoader.RADAR` | What shows while the native loads: `RADAR` or `NONE` |
| `LOADER_MAX_MILLIS` | `3000L` | The longest the loader shows |
:::

::: details anim.kt
| Switch | Default | What it does |
|---|---|---|
| `ENABLED` | `true` | Every animation. `false` = none |
| `LIST` / `NAVIGATION` / `GUIDE` / `LOOPS` | `true` | One kind of motion each |
| `SPEED` | `1.0f` | Scales every duration (`2.0f` is slow motion) |
| `LIST_STYLE` | `ListStyle.SLIDE_UP` | How list rows come in: `FADE`, `SLIDE_UP`, `SLIDE_START`, `POP`, `ZOOM`, `NONE` |
:::

::: details gdpr.kt, logging.kt, firebase.kt and events.kt
The consent form while testing (`DEBUG_GEOGRAPHY`, `RESET_ON_START`); logcat (`TIMBER`, `VOLUME`, the tags,
`FAIL_RELEASE_ON_RAW_LOGS`); Crashlytics and Remote Config (`CRASHLYTICS_IN_DEBUG`, `REMOTE_LIVE_UPDATES`,
`AWAIT_REMOTE_FETCH_MILLIS`, `REMOTE_AUDIT_IN_RELEASE`, ...); the event box (`BOX_SESSION_HOURS`, `BOX_BYPASS`, the
bypass lists). Each file says what every line does. The module's own `README.md` has the full table.
:::

::: details Who reads it, exactly?
- **Kotlin.** Config is the lowest module: `common`, `anim`, `firebase`, `ads` and the features all see it (Firebase
  and Bootstrap re-export it as `api`). `Anim` reads `AnimConfig` itself; `AdsConstant.APP_ID` is `AdsConfig.APP_ID`.
- **Gradle.** `debug_config.gradle` (applied by the app) reads every `config/*.kt` as text, so the manifest gets
  `${admobAppId}` and every release build checks `AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`, `AdsConfig.APP_ID_LIVE`,
  `AdsConfig.ADS_ENABLED` and `FirebaseConfig.REMOTE_AUDIT_IN_RELEASE`. It also puts every flag of `features.kt` in
  `remote_config.json`. That's why each switch is a one-line `const val`.
:::

::: details Where is it on disk?
```tree
config/src/main/java/com/demo/photocraft/config/
├── app.kt        AppConfig
├── ads.kt        AdsConfig
├── splash.kt     SplashConfig
└── …             One object per file, named after it
```

It's a module of its own, `:config`, next to `app/` and `ai/`: Laravel's `config/` folder, for Android. An app made with 0.26.0 has it
at `:core:foundation:config`. It stays there: every command finds it in either place.
:::

::: details What does a newer artisan do to my values?
Nothing. artisan writes each file once and never changes a value. When a newer artisan has a new switch, `make:firebase` and
`make:ads` add it at the end of the file, in a `➕ Added by artisan` region.
:::

::: details My app still has AppSwitches.kt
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
:::

## From here

A switch that changes without a new version is [a feature flag](#/architecture/flags). And when one line should pick a whole
implementation, you [swap a driver](#/architecture/drivers).
