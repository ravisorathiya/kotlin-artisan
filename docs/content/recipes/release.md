# Ship a Release

::: demo
PhotoCraft's release: the two switches, the AdMob app id, the live units for the gallery banner and the editor native, then `make:aab`. The short version is [step 5](#/build/ship).
:::

Between "it works on my phone" and the Play Store lie a handful of small things, and forgetting one hurts. Leave test ads on,
and the release earns nothing. Leave the event box on, and every user sees it.

A new app starts as a **QA build**, with both of those on. Almost all of the work is turning that around in
[the config folder](#/architecture/configuration), `config/.../config/`, one file per concern. This page goes through it
value by value, and says what each must be for the Play Store. Only a few need a change.

::: steps
### Check everything is in sync

Start with one list of everything that isn't ready, the worst first:

```sh
artisan check:health
```

Not sure how to fix a line? `artisan app:dashboard` shows the same list, and the **?** next to each issue
[plays the fix](#/recipes/dashboard) in your own code. Then the details a release can't fix afterwards: a missing translation, an undocumented event, a to-do you forgot.

```sh
artisan check:strings          # no missing translations
artisan check:events           # code and event.md agree
artisan list:todo              # nothing you meant to fix first
```

::: agent
Everything between you and a release, with the exact lines. The ids only you have, it asks for:

```sh
artisan prompt release
```
:::

### Flip the two main switches

If you remember one step from this page, make it this one. In `config/app.kt`:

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

Live ads are on, but whose are they? Tell the app in `config/ads.kt`. Only the first row needs you:

| Value | Release | Notes |
|---|---|---|
| `AdsConfig.APP_ID_LIVE` | **your app id** (`ca-app-pub-xxxxxxxx~yyyyyyyy`) | AdMob > Apps > App settings. Empty = the test id is used even with live ads on, and the build warns. |
| `AdsConfig.APP_ID_TEST` | Leave it | Google's test app id. |
| `AdsConfig.APP_ID` | Leave it (`🔗 auto`) | The live id when `LIVE_ADS = true` and the live id isn't empty, else the test id. The manifest gets it through `${admobAppId}`: never put a literal id back in the manifest. |
| `AdsConfig.TEST_IDS` | Leave it | Which of Google's test unit sets the test build uses (`NEXT_GEN` or `ADMOB`). Ignored with live ads on. |
| `INTER_WAIT_LOADER` | Your choice | `true` shows a short "Loading ad" screen before each interstitial. A local switch: the console can't change it. |
| `INTER_WAIT_MILLIS` | Leave it | How long that screen shows (ms, 5000 at most). |

### Put in your live ad units

The app id says who earns. The units say where. There's one per [placement](#/integrations/ads), and in
`remote/AdsConstant.kt` every `remoteAdUnit(test = "...", live = "")` needs its `live =` id:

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

The units are now in the code. The [console](#/integrations/remote-config#publish-the-keys) should start from the same values, or it can overrule them with old ones.

Every build writes every `AdsConstant` key with its default to `ai/src/main/java/ai/assets/remote_config.json` (the
`:ai` workspace; it never ships in the app). Ad units and the feed follow `AppConfig.LIVE_ADS`, so build once with live
ads on, then publish it:

```sh
./gradlew exportRemoteConfig
```

In the Firebase console: **Remote Config › ⋮ › Publish from a file**, pick `remote_config.json`, review, publish. The
console now has every key, with your live ids. Keys only in the console stay; the audit lists them as
`LOCAL MISSING`.

### Logcat: leave it as it is

You may want to go through your logs now. You don't have to. Release builds never print: Timber isn't planted, and R8 strips `logDebug` / Timber calls
(`consumer-rules.pro`). Most values in `config/logging.kt` follow the main switch on their own.

| Value | Default | Release |
|---|---|---|
| `LoggingConfig.TIMBER` | `= EVENT_BOX` (`🔗 auto`) | `false` by itself once the event box is off |
| `LoggingConfig.VOLUME` | `🔗 auto`: `FULL` with the event box, else `NONE` | `NONE` by itself. To debug a QA build: `FULL` (everything), `MEDIUM` (info and up), `LOW` (everything until `LOW_FULL_UNTIL_SCREEN` opens, then warnings and errors) |
| `LOW_FULL_UNTIL_SCREEN` | `"MainActivity"` | Only used by `LOW` |
| `LoggingConfig.CALLER_LOCATION` | `true` | No effect in release |
| `PRINT_CONFIG_ON_START` | `true` | No effect in release. In a debug build, the first line in logcat is the mode: `QA build · ads TEST · logging FULL · event box ON`. Check it says `ads LIVE · event box OFF` before you build. |
| `TAG_EVENT`, `TAG_DEBUG` | `GlobalFirebaseEventNameTag`, `GlobalAppDebugLogger` | The logcat tags; leave them |
| `FAIL_RELEASE_ON_RAW_LOGS` | `true` | **keep `true`**: a release build fails on `android.util.Log`, `printStackTrace()` or `println()` in app code. `false` only warns. |

### Crashlytics: check, usually leave

After the release, crash reports are how you hear from users. The `💥 Crashlytics` region of `config/firebase.kt` is already right for that:

| Value | Default | Release |
|---|---|---|
| `RECORD_CAUGHT_ERRORS` | `true` | Keep: `logging(tag, e)` sends a non-fatal |
| `CRASHLYTICS_IN_DEBUG` | `false` | Doesn't matter for a release build; keep `false` so debug crashes stay out of the dashboard |
| `CRASH_RECORD_MAX_PER_TAG` | `3` | Non-fatals per tag per app start; raise it only if a tag hides real errors |
| `CRASHLYTICS_BREADCRUMBS` | `true` | Keep: `logging(message)` and `logFlow` steps show up as breadcrumbs on each report |
| `TRACK_SCREENS` | `true` | Keep: each report says which screen was open |

### Remote Config: check the audit is off

One value here must not slip through, because it would print every key to logcat. It's in the `🌐 Remote Config` region of `config/firebase.kt`:

| Value | Default | Release |
|---|---|---|
| `FirebaseConfig.REMOTE_LIVE_UPDATES` | `true` | Keep: a value you publish in the console applies while the app is open |
| `AWAIT_REMOTE_FETCH_MILLIS` | `3000L` | How long `awaitFetch()` (the splash) waits before going on with the defaults |
| `FirebaseConfig.REMOTE_FETCH_INTERVAL_SECONDS` | `3600L` | Release builds fetch at most this often; debug builds always fetch |
| `FirebaseConfig.REMOTE_AUDIT_IN_RELEASE` | `false` | **must be `false`**: `true` prints every key and value to logcat in the release, and the build warns |

### Event box: nothing to do

`config/events.kt` (`EventsConfig.BOX_SESSION_HOURS`, `EventsConfig.BOX_BYPASS`, `BYPASS_SUFFIXES`, `BYPASS_PREFIXES`,
`BYPASS_NAMES`, `ALWAYS_SHOW`) only decides what testers see in the box. With `EVENT_BOX = false` none of it
runs. Events still go to Firebase either way.

### Build once and read the release guard

```sh
artisan make:aab --release
```

That's a lot to remember, so the build remembers it for you. Every release build runs two checks from `core/integration/firebase/debug_config.gradle`:

- **`checkReleaseSwitches`** warns (it never fails) on each item that isn't ready:
  - `EVENT_BOX = true`;
  - `LIVE_ADS = false`;
  - An empty `AdsConfig.APP_ID_LIVE`;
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

The Play Store refuses a versionCode it has seen before:

```sh
artisan bump minor
```

That takes 1.7 to 1.8 and raises the versionCode by one. The others:

| | Before | After |
|---|---|---|
| `bump patch` | 1.7 | 1.7.1 |
| `bump minor` | 1.7 | 1.8 |
| `bump major` | 1.7 | 2.0 |
| `bump code` | versionCode 41 | versionCode 42 only |

With a notes or `:ai` workspace, it also starts the next workflow folder (`workflow/v_1_8/`). Build again after the
bump: `artisan make:aab --release` puts the bundle in the `:ai` workspace's `release/aab/`, named
`<YourName>_<App>_v_<versionName>_DD_MM_YYYY.aab`, signed with the key in `release/` (the first run creates or copies
the key, and asks your name once: [Build an APK or AAB](#/recipes/build)).

### R8 rules and obfuscation

R8 makes the app smaller by renaming and removing code, and it can remove something you need. A release build makes sure the app has `app/proguard-rules.pro` (Retrofit, Gson, enums, Lifecycle, Glide, no
`android.util.Log` calls, classes moved into the app's package) and `release/obfuscation-dictionary.txt`, the names R8
gives the classes (`O0o0O...`, committed). A file with your own rules is kept; artisan's goes next to it as
`proguard-rules.pro.new`. Classes read by reflection (Gson / Firestore models) need `@Keep`: the `r8-keep` skill.
Try the release on a phone before you upload: `artisan make:apk --release --install`.

### Upload

The bundle is signed and named, and you've tried it on a phone. Off it goes:

```sh
artisan open:play
```

### After the release: back to QA

Tomorrow you'll build again, with your own fingers on those ads. Set `EVENT_BOX = true` and `LIVE_ADS = false` again for the next round of testing, so testers never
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
- [ ] Every `live =` in `AdsConstant` filled in (or set in the Remote Config console)
- [ ] `remote_config.json` built with live ads on and published in the console (Publish from a file)
- [ ] `REMOTE_AUDIT_IN_RELEASE = false`, `FAIL_RELEASE_ON_RAW_LOGS = true`
- [ ] The build prints `Release guard: the config is release-ready`
- [ ] Version bumped, AAB built, uploaded
- [ ] Switches back to QA for the next round

A project made before 0.26.0 has one `AppSwitches.kt` in the Firebase module instead of the folder: `artisan make:firebase`
splits it into the config files and keeps every value (see [Configuration](#/architecture/configuration)).

## From here

It's out. Watch the [events](#/integrations/events) arrive, ask for a [review](#/integrations/playstore) at a happy
moment, and [keep the project up to date](#/recipes/update) for the next one.
