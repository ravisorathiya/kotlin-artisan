# Ship a release

::: demo
PhotoCraft's release: the two switches, the AdMob app id, the live units for the gallery banner and the editor native, then `make:aab`. The short version is [step 5](#/build/ship).
:::

From "it works" to an AAB ready for the Play Console. Most of the work is the config folder: `core/foundation/config/.../config/`, one file per concern (`app.kt`,
`ads.kt`, `logging.kt`, ...). It holds every switch the app has, and a new app starts as
a **QA build**: the event box on and Google's test ads. This page goes through every value in it, file by file,
and says what it must be for the Play Store.

::: steps
### Check everything is in sync

```sh
artisan check:strings          # no missing translations
artisan check:events           # code and event.md agree
artisan list:todo              # nothing you meant to fix first
```

### Flip the two main switches

`config/app.kt`. These two are the release:

```kotlin
const val EVENT_BOX = false   // was true
const val LIVE_ADS = true      // was false
```

| Switch | QA build (default) | Play Store | What it changes |
|---|---|---|---|
| `AppConfig.EVENT_BOX` | `true` | **`false`** | `true` shows the testers' event box on every screen, in debug **and** release builds. It also turns on Timber and full logging (they follow it). |
| `AppConfig.LIVE_ADS` | `false` | **`true`** | `false` uses Google's test ad units and test app id, and the console can't change them. `true` uses your `live =` units and `AdsConfig.APP_ID_LIVE`, and Remote Config can change them. |

::: danger Both, every time
A Play Store build with `EVENT_BOX = true` shows the event box to every user. One with `LIVE_ADS = false`
earns nothing: every ad is a test ad.
:::

### Put in your AdMob app id

`config/ads.kt`:

| Value | Release | Notes |
|---|---|---|
| `AdsConfig.APP_ID_LIVE` | **your app id** (`ca-app-pub-xxxxxxxx~yyyyyyyy`) | AdMob > Apps > App settings. Empty = the test id is used even with live ads on, and the build warns. |
| `AdsConfig.APP_ID_TEST` | leave it | Google's test app id. |
| `AdsConfig.APP_ID` | leave it (`🔗 auto`) | The live id when `LIVE_ADS = true` and the live id isn't empty, else the test id. The manifest gets it through `${admobAppId}`: never put a literal id back in the manifest. |
| `AdsConfig.TEST_IDS` | leave it | Which of Google's test unit sets the test build uses (`NEXT_GEN` or `ADMOB`). Ignored with live ads on. |
| `INTER_WAIT_LOADER` | your choice | `true` shows a short "Loading ad" screen before each interstitial. A local switch: the console can't change it. |
| `INTER_WAIT_MILLIS` | leave it | How long that screen shows (ms, 5000 at most). |

### Put in your live ad units

In `remote/AdsConstant.kt`, every `remoteAdUnit(test = "...", live = "")` needs its `live =` id:

```kotlin
var interstitialAds by remoteAdUnit(
    test = "ca-app-pub-3940256099942544/1033173712",
    live = "ca-app-pub-xxxxxxxx/zzzzzzzz"       // was ""
)
```

- An empty `live = ""` with live ads on starts from the **test** id. Only the Firebase console can then set the real
  one. So either fill in every `live =`, or set every unit key in the Remote Config console before you publish.
- In a debug build, the `RemoteConfigAudit` logcat table shows each key's value (`MISSING` = not in the console,
  the code's value is used).
- The More Apps feed (`moreAppUrl`, `moreAccountName`) works the same way when it has a `test` / `live` pair.

### Publish Remote Config

Every build writes every `AdsConstant` key with its default to `ai/src/main/java/ai/assets/remote_config.json` (the
`:ai` workspace; it never ships in the app). Ad units and the feed follow `AppConfig.LIVE_ADS`, so build once with live
ads on, then publish it:

```sh
./gradlew exportRemoteConfig        # or any build
```

In the Firebase console: **Remote Config › ⋮ › Publish from a file**, pick `remote_config.json`, review, publish. The
console now has every key, with your live ids. Keys only in the console stay; the audit lists them as
`LOCAL MISSING`.

### Logcat: leave it as it is

`config/logging.kt`. Release builds never print: Timber isn't planted, and R8 strips `logDebug` / Timber calls
(`consumer-rules.pro`). Most values follow the main switch on their own.

| Value | Default | Release |
|---|---|---|
| `LoggingConfig.TIMBER` | `= EVENT_BOX` (`🔗 auto`) | `false` by itself once the event box is off |
| `LoggingConfig.VOLUME` | `🔗 auto`: `FULL` with the event box, else `NONE` | `NONE` by itself. To debug a QA build: `FULL` (everything), `MEDIUM` (info and up), `LOW` (everything until `LOW_FULL_UNTIL_SCREEN` opens, then warnings and errors) |
| `LOW_FULL_UNTIL_SCREEN` | `"MainActivity"` | only used by `LOW` |
| `LoggingConfig.CALLER_LOCATION` | `true` | no effect in release |
| `PRINT_CONFIG_ON_START` | `true` | no effect in release. In a debug build, the first line in logcat is the mode: `QA build · ads TEST · logging FULL · event box ON`. Check it says `ads LIVE · event box OFF` before you build. |
| `TAG_EVENT`, `TAG_DEBUG` | `GlobalFirebaseEventNameTag`, `GlobalAppDebugLogger` | the logcat tags; leave them |
| `FAIL_RELEASE_ON_RAW_LOGS` | `true` | **keep `true`**: a release build fails on `android.util.Log`, `printStackTrace()` or `println()` in app code. `false` only warns. |

### Crashlytics: check, usually leave

The `💥 Crashlytics` region of `config/firebase.kt`. These are already right for a release.

| Value | Default | Release |
|---|---|---|
| `RECORD_CAUGHT_ERRORS` | `true` | keep: `logging(tag, e)` sends a non-fatal |
| `CRASHLYTICS_IN_DEBUG` | `false` | doesn't matter for a release build; keep `false` so debug crashes stay out of the dashboard |
| `CRASH_RECORD_MAX_PER_TAG` | `3` | non-fatals per tag per app start; raise it only if a tag hides real errors |
| `CRASHLYTICS_BREADCRUMBS` | `true` | keep: `logging(message)` and `logFlow` steps show up as breadcrumbs on each report |
| `TRACK_SCREENS` | `true` | keep: each report says which screen was open |

### Remote Config: check the audit is off

The `🌐 Remote Config` region of `config/firebase.kt`.

| Value | Default | Release |
|---|---|---|
| `FirebaseConfig.REMOTE_LIVE_UPDATES` | `true` | keep: a value you publish in the console applies while the app is open |
| `AWAIT_REMOTE_FETCH_MILLIS` | `3000L` | how long `awaitFetch()` (the splash) waits before going on with the defaults |
| `FirebaseConfig.REMOTE_FETCH_INTERVAL_SECONDS` | `3600L` | release builds fetch at most this often; debug builds always fetch |
| `FirebaseConfig.REMOTE_AUDIT_IN_RELEASE` | `false` | **must be `false`**: `true` prints every key and value to logcat in the release, and the build warns |

### Event box: nothing to do

`config/events.kt` (`EventsConfig.BOX_SESSION_HOURS`, `EventsConfig.BOX_BYPASS`, `BYPASS_SUFFIXES`, `BYPASS_PREFIXES`,
`BYPASS_NAMES`, `ALWAYS_SHOW`) only decides what testers see in the box. With `EVENT_BOX = false` none of it
runs. Events still go to Firebase either way.

### Build once and read the release guard

```sh
artisan make:aab --release     # or: artisan make:apk --release
```

Every release build runs two checks from `core/integration/firebase/debug_config.gradle`:

- **`checkReleaseSwitches`** warns (it never fails) on each item that isn't ready:
  - `EVENT_BOX = true`;
  - `LIVE_ADS = false`;
  - an empty `AdsConfig.APP_ID_LIVE`;
  - `REMOTE_AUDIT_IN_RELEASE = true`.

  When everything is right it prints:
  `Release guard: the config is release-ready (live ads, live app id, no event box).`
- **`checkLogging`** fails the release on raw logs in app code, with each `file:line`. Run it any time:
  `./gradlew checkLogging`.

::: warning Read the build output
The release guard only warns, so a build with test ads still succeeds. Look for the `Release guard:` line before you
upload.
:::

### Bump the version

```sh
artisan bump minor             # 1.7 -> 1.8, versionCode +1
```

| | Before | After |
|---|---|---|
| `bump patch` | 1.7 | 1.7.1 |
| `bump minor` | 1.7 | 1.8 |
| `bump major` | 1.7 | 2.0 |
| `bump code` | versionCode 41 | versionCode 42 only |

With a notes or `:ai` workspace, it also starts the next workflow folder (`workflow/v_1_8/`). Build again after the
bump: `artisan make:aab --release` puts the bundle in the `:ai` workspace's `release/aab/`, named
`<YourName>_<App>_v_<versionName>_DD_MM_YYYY.aab`, signed with the key in `release/` (the first run creates or copies
the key, and asks your name once: it's kept in `release/developer.properties`).

### R8 rules and obfuscation

A release build makes sure the app has `app/proguard-rules.pro` (Retrofit, Gson, enums, Lifecycle, Glide, no
`android.util.Log` calls, classes moved into the app's package) and `release/obfuscation-dictionary.txt`, the names R8
gives the classes (`O0o0O...`, committed). A file with your own rules is kept; artisan's goes next to it as
`proguard-rules.pro.new`. Classes read by reflection (Gson / Firestore models) need `@Keep`: the `r8-keep` skill.
Try the release on a phone before you upload: `artisan make:apk --release --install`.

### Upload

```sh
artisan open:play              # Google Play Console
```

### After the release: back to QA

Set `EVENT_BOX = true` and `LIVE_ADS = false` again for the next round of testing, so testers never
click your live ads. Keep `AdsConfig.APP_ID_LIVE` and the `live =` ids: they're only used when live ads are on.

### Keep a re-apply bundle (optional)

```sh
artisan make:bundle onboarding --since v1.7
```

It snapshots what changed since `v1.7` into `plan/onboarding/`, with an `apply_bundle.ps1`. A shipped feature can then be ported into another copy of the project without designing it again.
:::

## Checklist

Copy it into the release's notes:

- [ ] `check:strings`, `check:events`, `list:todo` clean
- [ ] `EVENT_BOX = false`
- [ ] `LIVE_ADS = true`
- [ ] `AdsConfig.APP_ID_LIVE` = your AdMob app id
- [ ] every `live =` in `AdsConstant` filled in (or set in the Remote Config console)
- [ ] `remote_config.json` built with live ads on and published in the console (Publish from a file)
- [ ] `REMOTE_AUDIT_IN_RELEASE = false`, `FAIL_RELEASE_ON_RAW_LOGS = true`
- [ ] the build prints `Release guard: the config is release-ready`
- [ ] version bumped, AAB built, uploaded
- [ ] switches back to QA for the next round

A project made before 0.26.0 has one `AppSwitches.kt` in the Firebase module instead of the folder: `artisan make:firebase`
splits it into the config files and keeps every value (see [Configuration](#/architecture/configuration)).
