# Firebase

::: demo
PhotoCraft logs `gallery_photo_click`, `editor_save_click` and `preview_export_click`, and the console switches the editor's native with `showEditorNativeAd`. Built in [step 4](#/build/firebase).
:::

`:core:integration:firebase` is the app's single place for Firebase, and for the two files every other module reads
its values from: the config files in `:config` (build-time switches) and `AdsConstant` (Remote Config keys). It holds:

- analytics events, through `firebaseEvent()` and the event box for testers;
- Crashlytics, Performance Monitoring, Remote Config and Cloud Messaging;
- the Remote Config defaults as a file you can publish, rewritten on every build;
- logging: logDebug / logError / logging / logFlow, with a volume switch and release guards.

Every Android module depends on it, so this all works from anywhere.
make:app writes it. In an app you already have, `artisan make:firebase` creates it and wires it into every module.

## How it connects

```flow
boot/AnalyticsBoot.kt --setAnalytics(AnalyticsBoot.eventBox(app))--> Bootstrap.init --> Analytics.init(app) // first, before every other module
  ads | playstore | anim --firebaseEvent / logging--> Firebase Analytics | Crashlytics | logcat | "the event box"
  ads --RemoteConfig.awaitFetch / onApplied--> AdsConstant // every `by remote...` property, live
  app/build.gradle.kts --debug_config.gradle--> config/*.kt // the AdMob app id, the release guards
```

The code is under package `com.demo.photocraft.firebase`, one folder (subpackage) per feature:

```tree
com.demo.photocraft.firebase
├── Analytics.kt          Analytics.init(app), setIcon, setRemoteHolders, setUserId, setUserProperty
├── events/
│   └── FirebaseEvents.kt  firebaseEvent(name, bundle)
├── remote/
│   ├── AdsConstant.kt    ad units and remote switches: one line per key
│   ├── RemoteValue.kt    remoteString / remoteAdUnit / remoteInt / remoteLong / remoteDouble / remoteBoolean
│   └── RemoteConfig.kt   fetch + live updates of every `by remote...` property, awaitFetch, onApplied, the audit
├── crash/
│   └── Crash.kt          Crash.log, Crash.record, Crash.setKey
├── messaging/
│   └── Messaging.kt      Messaging.token, subscribe, unsubscribe, setAutoInit
└── log/
    ├── Logging.kt        logging(message), logging(tag, throwable): breadcrumbs and non-fatals in release
    ├── AppLogger.kt      logDebug / logInfo / logWarn / logError, with the caller's class and File.kt:line
    ├── AppLog.kt         AppLog.d(...) / AppLog.tag(T).e(...): Timber calls
    └── LogFlow.kt        logFlow("Name").step() / .fail() / .end(), maskNumber()
```

Next to the code: `consumer-rules.pro` (R8 strips logDebug / Timber from release builds) and `debug_config.gradle`
(applied by the app: the AdMob app id from `config/ads.kt`, the release guards). See "Debug config and release" below.

Imports (Android Studio adds them on its own):

```kotlin
import com.demo.photocraft.firebase.Analytics
import com.demo.photocraft.firebase.events.firebaseEvent
import com.demo.photocraft.firebase.remote.AdsConstant
import com.demo.photocraft.firebase.remote.RemoteConfig
import com.demo.photocraft.firebase.crash.Crash
import com.demo.photocraft.firebase.messaging.Messaging
import com.demo.photocraft.firebase.log.logging
import com.demo.photocraft.firebase.log.logDebug
```

A new feature goes in its own folder (e.g. `ads/`, `billing/`) with a matching package.

## Dependencies

::: details The dependencies
Everything Firebase comes from **one BOM** (`firebase-bom` (latest)), declared here as `api`. Every module that
depends on this one gets the same versions:

| Library | Use |
|---|---|
| `firebase-analytics` | events |
| `firebase-crashlytics` | crash and non-fatal reports |
| `firebase-messaging` | push |
| `firebase-config` | Remote Config |
| `firebase-perf` | Performance Monitoring (app start, screens, network) |
| `timber` | logging (`api`, so every module can call `Timber` too) |
| `kotlinx-coroutines-android` + `-play-services` | background work, `await()` on Firebase tasks |
| `com.github.JpOriginDev:event-box` | the floating event box (JitPack) |

- **Update Firebase:** change the BOM version in one place. Every Firebase library follows.
- **Update Event Box:** `artisan event:box` moves it to the latest version. On 1.5.0 or later it also moves
  `Analytics.kt` to the new calls (`setAvailability`, `setBubbleStyle`). `Analytics.kt` needs 1.5.0 or later.
- **Gradle plugins in the app module:**
  - `com.google.gms.google-services` and `google-services.json` are required;
  - `com.google.firebase.crashlytics` is needed for crash reports with readable stack traces;
  - `com.google.firebase.firebase-perf` adds the automatic network traces at build time.

  artisan adds each one at the latest version (Google Maven) in the root build (`apply false`) and the app.
- **Feature modules:** one line, `implementation(project(":core:platform:bootstrap"))` (or this module). The libraries
  come with it (`api`); the plugins stay in the app module only.
:::

## What it changed in your project

::: details Every file it changed
| File | Change |
|---|---|
| `settings.gradle(.kts)` | `include(":core:integration:firebase")`, and JitPack for the Event Box |
| `gradle/libs.versions.toml` (if you use one) | the Firebase BOM, Timber, Event Box, the Google Services / Crashlytics / Performance plugins |
| the app and each Android library's build file | `implementation(project(":core:integration:firebase"))` |
| the app's build file | `apply(from = rootProject.file("core/integration/firebase/debug_config.gradle"))`, the plugins when `google-services.json` is there |
| `AndroidManifest.xml` | the AdMob app id reads `${admobAppId}` |
| your `Application` (or a new `App.kt`) | `Analytics...init(this)` in `onCreate()` |
:::

## Wire it, step by step

The module is already in every module and started from your Application. These are the steps left to you, in the
order you'd do them. The sections after this one explain each part.

::: steps
### Sync and run a debug build

Gradle sync, then run the app. The event box bubble shows on every screen, and logcat prints the mode in one line:
`QA build · ads TEST · logging FULL · event box ON`.

### Log your first event

Call it where the user acts, then add its row to event.md under the screen's table:

```kotlin
binding.editorSave.setOnClickListener { firebaseEvent("editor_save_click") }
```

`artisan check:events` compares the code with event.md. Tap the button: the event shows in the box.

### Add a Remote Config key

One line in `remote/AdsConstant.kt`, in the region it belongs to. Read it like a normal property:

```kotlin
var showRateDialog by remoteBoolean(true)      // AdsConstant
if (AdsConstant.showRateDialog) showRate()     // anywhere
```

Add the same key in the Firebase console when you want to change it remotely, or publish them all from
`ai/src/main/java/ai/assets/remote_config.json` (see [Publish the keys](#publish-the-keys)). The `RemoteConfigAudit` logcat table
shows what each key is using.

### Log through the module

Replace `Log.d` / `printStackTrace()` with `logDebug("...")` / `logging("Tag", e)`. `./gradlew checkLogging` lists
what's left; a release build fails until it's clean.

### Get ready for the Play Store

Your id in `AdsConfig.APP_ID_LIVE` (`config/ads.kt`), then `EVENT_BOX = false` and `LIVE_ADS = true` (`config/app.kt`).
The build's `Release guard:` line says when it's ready.
:::

## Set up

`artisan make:firebase` wires this into your Application (or creates `App.kt` and names it in the manifest):

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics                                         // Firebase, Timber (debug builds), Crashlytics, the event box,
            .setIcon(R.mipmap.ic_launcher)                // and Remote Config for every property in AdsConstant
            .setBubbleIconScaleType(ImageView.ScaleType.CENTER_CROP)
            .setBubbleBackgroundColor(Color.parseColor("#0D9379"))
            .setBubbleBorderColor(Color.parseColor("#CCE6E1"))
            .setBubbleBorderWidthDp(1.5f)
            .setBubbleCornerRadiusDp(-1f) // -1 = fully round
            .init(this)
    }
}
```

- The builder calls go before `init`. Each one is optional: one left out keeps the default shown above (the icon:
  the library's own).
- `setDeltaTime(buttonVisible = true, shown = true)`: the clock button and the `+1.2s` times between events (off by
  default since Event Box 1.5.0). `setStartState(expanded = true, pinned = true)`: how the box opens.
- `setShake(enabled = true, canShakeDisabled = true)`: shake the phone to bring the box back (a shake button in its
  header); `canShakeDisabled` also hides it on a shake, `canShakeEndSession` ends the session and clears the log.
  `sensitivity = Analytics.ShakeSensitivity.LIGHT / MEDIUM / HARD`. Off by default (Event Box 1.6.0).
- `setRemoteHolders(AdsConstant, FeatureFlags)` does the same as `Analytics.init(this, AdsConstant, FeatureFlags)`.
- The switches (event box on/off, session hours, Crashlytics in debug) stay in the config files (`config/events.kt`, `config/firebase.kt`).
- After `artisan self:update`, run `artisan make:firebase` again: files you haven't changed move to the new version, an
  edited one gets the new version next to it as `.new`, and the config files / `AdsConstant` are never touched (a switch the new code needs is added, values kept).
  - An edited `Analytics.kt` on the old Event Box calls is moved to `setAvailability` / `setBubbleStyle` in place,
    and Event Box goes up to 1.5.0 or later.

A new module that should log events or use Firebase: `implementation(project(":core:integration:firebase"))`.

## Events

```kotlin
firebaseEvent("editor_save_click")
firebaseEvent("gallery_photo_click", bundleOf("source" to "grid"))
```

Every `firebaseEvent(...)` the app fires is documented in one file, and a sheet for product and QA is generated from
it. artisan keeps the three in sync:

```tree
ai/src/main/java/ai/event/
├── event.md            one table per screen: event, fired from, when
└── event_sheet.xlsx    No., Event Name, Description, one colour per screen (generated, never edited by hand)
```

### Name rules

| Rule | Example |
|---|---|
| snake_case: lowercase letters, digits and `_`, starting with a letter | `splash_on_create`, not `SplashActivity_onCreate` |
| under 30 characters (Firebase allows 40, the house rule is 29) | `perm_contact_deny_2nd` |
| `<screen>_<thing>_<action>` | `editor_save_click` |

Long words get short forms: activity → act, fragment → frag, dialog → dlg, permission → perm, notification → noti,
button → btn, settings → setting, language → lang, interstitial → inter, native → nat.

### Add an event

Two lines in the same change: the call in the code, and its row in `event.md` under the screen's table (create the
table when the screen is new).

```markdown
## EditorActivity

| Event name          | Fired from   | When            |
|---------------------|--------------|-----------------|
| `editor_on_create`  | `onCreate()` | Editor opened   |
| `editor_save_click` | btn_save     | Save tapped     |
```

The **When** column becomes the sheet's Description, so write it for product and QA.

### Keep them in sync

```sh
artisan check:events     # code vs event.md, both ways, and names that break the rules
artisan hooks install    # a commit stops when they disagree; the hook rebuilds and stages the sheet
artisan event:sheet      # rebuild the sheet by hand
```

### Watch them

- **The event box:** a floating bubble with every event, on while `AppConfig.EVENT_BOX = true`. Shake the
  phone to bring it back. Set it to `false` before a release.
- **Logcat:** `artisan app:logcat GlobalFirebaseEventNameTag`.

Events work from any thread. Debug builds warn in logcat when a name breaks the rules.

### What the event box shows (bypass)

::: details What it shows
Edit `config/events.kt`. Left-out events still go to Firebase and logcat.

| Setting | Default | Effect |
|---|---|---|
| `EventsConfig.BOX_BYPASS` | `true` | `false` shows every event |
| `BYPASS_SUFFIXES` | lifecycle: `_on_create`, `_on_resume`, `_on_pause`, `_on_destroy`, `_on_backpress`, ... | name endings left out |
| `BYPASS_PREFIXES` | none | name starts left out, e.g. `appopen_` |
| `BYPASS_NAMES` | none | exact names left out |
| `ALWAYS_SHOW` | none | exact names always shown, even when a rule above leaves them out |
:::

## Crashlytics

```kotlin
Crash.log("opened settings")                 // breadcrumb on the next report
Crash.setKey("screen", "editor")
try { load() } catch (e: IOException) { Crash.record(e, "PlayerActivity.load") }
Analytics.setUserId(user.id)                 // your own id, never an email or phone number
```

- Debug builds don't send reports (`FirebaseConfig.CRASHLYTICS_IN_DEBUG`).
- `logging(tag, throwable)` also records a non-fatal in release builds (`FirebaseConfig.RECORD_CAUGHT_ERRORS`).

## Performance

Automatic, nothing to call: app start, screen rendering and network requests (the plugin instruments them when the
app builds). Your own trace, from any module:

```kotlin
val trace = Firebase.performance.newTrace("load_feed")
trace.start(); loadFeed(); trace.stop()
```

Results are in the Firebase console › Performance, a few hours after the first runs.

## Remote Config

**Add a key in one line, in `AdsConstant`** (or in your own object). That's all the code there is:

```kotlin
object AdsConstant {
    // HOME: HomeActivity
    var editorNativeAd by remoteAdUnit(test = "ca-app-pub-3940256099942544/2247696110", live = "ca-app-pub-xxx/yyy")   // key: "editorNativeAd"
    var showEditorNativeAd by remoteString("yes")
    var interGapSeconds by remoteLong(30L)
}
```

Then add the same key in the Firebase console (Remote Config) when you want to change it remotely. Read it anywhere,
like a normal property:

```kotlin
if (AdsConstant.showEditorNativeAd == "yes") loadNative(AdsConstant.editorNativeAd)
```

What happens:

1. Until Remote Config answers, every property has its default (the value in the code).
2. `Analytics.init` fetches. Each registered key then takes its Firebase value, and an empty value keeps the
   default. Text that isn't a number becomes `invalidFallback`.
3. With **live updates** on (`FirebaseConfig.REMOTE_LIVE_UPDATES`), a change published in the console applies
   while the app is open.
4. Debug builds log the **audit table** (logcat tag `RemoteConfigAudit`), most important first:

```text
REMOTE CONFIG: 9 keys, 1 local missing, 1 override, 2 missing, 5 match
STATUS        | KEY              | LOCAL         | FIREBASE      | APPLIED
--------------+------------------+---------------+---------------+--------
LOCAL MISSING | oldBannerAd      | <no property> | "ca-app-..."  | <not used>
OVERRIDE      | interGapSeconds  | "30"          | "45"          | "45"
MISSING       | showEditorNativeAd | "yes"         | -             | "yes"
MATCH         | editorNativeAd     | "ca-app-..."  | "ca-app-..."  | "ca-app-..."
```

| Status | Means | Do |
|---|---|---|
| `LOCAL MISSING` | a key in Firebase with no property | add the property, or delete the key in the console |
| `OVERRIDE` | Firebase differs from the default | expected: the Firebase value is in use |
| `MISSING` | a property not set in Firebase | fine, the default is in use; add it in the console to control it remotely |
| `MATCH` | Firebase equals the default | nothing |

| Delegate | Type | Empty Firebase value | Bad value |
|---|---|---|---|
| `remoteString(default, keepCurrentWhenEmpty = true, legacyKeys = [])` | `String` | keeps the current value (`false`: becomes `""`) | n/a |
| `remoteAdUnit(default)` | `String` | keeps the current id | n/a |
| `remoteInt(default, invalidFallback)` / `remoteLong` / `remoteDouble` | number | keeps the current value | `invalidFallback` |
| `remoteBoolean(default)` | `Boolean` (`true/false`, `yes/no`, `1/0`) | keeps the current value | keeps the current value |

### Keys every app has

::: details The keys
`AdsConstant` starts with the keys every app uses. Keep their names, because the Firebase console uses the same ones:

| Section | Keys |
|---|---|
| Splash | `splashAppOpenAd`, `showSplashAppOpenAd`, `onlineSplashAppOpen` |
| App open (on resume) | `googleAppOpen` |
| Interstitial | `interstitialAds`, `googleInterMaxInterAdsShow`, `googleInterGapBetweenTwoInter`, `googleInterCountDownTimer` |
| Language screen | `langBigNativeBanner`, `languageSmallNativeAd`, `showBigNativeLanguage`, `showLanguageNativeAd`, `showMoreAppLanguage`, `onlyShowMoreAppLanguage` |
| Exit dialog | `nativeExitDialogAds`, `showAdsExitDialog`, `showMoreAppNative`, `onlyShowMoreAppNative` |
| Main native banner (sample) | `mainNativeAd`, `showMainNativeAd`: copy per screen |
| More Apps for banners | `showMoreAppBanner`, `onlyShowMoreAppBanner` |
| More Apps for natives | `showMoreAppNativeBanner`, `onlyShowMoreAppNativeBanner` |
| More Apps feed, update, store | `moreAppUrl`, `moreAccountName` (legacy `moreAppAccountName`), `updateNow`, `playStoreLink` |
| Flags | `firstTime` |

**More Apps** (your own cross-promotion ad), per placement:

- `showMoreApp...` = `"yes"`: when the Google ad **fails**, a More Apps ad shows there instead (fallback).
- `onlyShowMoreApp...` = `"yes"`: the More Apps ad **always** shows there, never the Google one (forced).

```kotlin
when {
    AdsConstant.onlyShowMoreAppBanner == "yes" -> showMoreAppsBanner()
    AdsConstant.showGalleryBannerAd == "yes" -> loadBanner(AdsConstant.galleryBannerAd, onFailed = {
        if (AdsConstant.showMoreAppBanner == "yes") showMoreAppsBanner()
    })
}
```

`moreAppUrl` is `http://` by default. Android blocks plain HTTP unless the app's network security config allows that
host, so use `https://`, or allow the host in the config.

- **Renamed a key in the console?** Use `legacyKeys = listOf("oldName")`: the old key is read while the new one is empty.
- **Splash screen:** wait for the first fetch, at most `FirebaseConfig.AWAIT_REMOTE_FETCH_MILLIS`:
  ```kotlin
  lifecycleScope.launch { RemoteConfig.awaitFetch(); if (AdsConstant.showSplashAppOpenAd == "yes") showAppOpen() }
  ```
- **React to changes:** `RemoteConfig.onApplied { refreshAds() }` runs on the main thread after each fetch and live update.
- **Your own holder object:** `Analytics.init(this, AdsConstant, FeatureFlags)`. Every key must be unique across holders.
- **A one-off key without a property:** `RemoteConfig.string("welcome_text", "Hi")`, plus `bool`, `long`, `double`.
- **Events** (already in event.md): `remote_cfg_load_start`, `_load_success`, `_load_failed`, `_timeout`,
  `_live_applied`, `_live_failed`.
- The ids in `AdsConstant` are Google's **test ids**. Replace them, or set them in the console, before a release.
:::

### Publish the keys

No more typing keys into the console one by one. Every build writes
`ai/src/main/java/ai/assets/remote_config.json`, in the `:ai` workspace (`artisan make:ai`; it never ships in the
app): each `by remote...` key of `AdsConstant` with its default, in Firebase's template format.

```sh
./gradlew exportRemoteConfig        # just the file, without a full build
```

In the console: **Remote Config › ⋮ › Publish from a file**, and pick that file. Without the `:ai` workspace, nothing
is written.

::: warning Build with live ads on before you publish
Ad units and the More Apps feed follow `AppConfig.LIVE_ADS`: the live values when it's on (the test value
where a live one is empty), the test values when it's off. A file built in QA mode would put Google's test ids in
your production console.
:::

Local switches (the config files, like `AdsConfig.INTER_WAIT_LOADER`) are not in it: they never come from the console.

## Cloud Messaging

```kotlin
lifecycleScope.launch {
    val token = Messaging.token()            // send to your server
    Messaging.subscribe("news")
}
```

To show pushes while the app is open, add your own service to the app module and declare it in its manifest:

```kotlin
class PushService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) { /* build a notification */ }
    override fun onNewToken(token: String) { /* send to your server */ }
}
```

```xml
<service android:name=".PushService" android:exported="false">
    <intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter>
</service>
```

Android 13+ needs `POST_NOTIFICATIONS`: ask for it first (the `:ai` workspace's `skill/permission.md` has the flow).

## Logging

Agents: `ai/.../skill/logging.md` (added by `make:ai` and `make:firebase`) has the rules (which call, where, what never goes in a log).

```kotlin
logDebug("banner loaded")                    // D/GlobTag HomeActivity: banner loaded  ·  onLoaded(HomeActivity.kt:88)
logWarn("cache empty, using defaults")       // also logVerbose / logInfo / logError / logWtf
logging("Checkout_PaymentStarted")           // a line; in release a Crashlytics breadcrumb
logging("SyncWorker.run", e)                 // a caught error: logcat, plus a Crashlytics non-fatal in release
AppLog.tag("Player").d("seek %d", ms)        // Timber-style calls, without depending on Timber

val flow = logFlow("Upload")                 // one id on every line: filter logcat by "Upload#3fa1"
flow.step("picked 3 files"); flow.end("ok")  // flow.fail("api", e) on errors; release: breadcrumbs + key flow_Upload
```

- Debug builds print, release builds don't: R8 strips `logDebug` and Timber there (`consumer-rules.pro`). Only
  `logging(...)` and `logFlow` reach release, as Crashlytics breadcrumbs and non-fatals (at most
  `CRASH_RECORD_MAX_PER_TAG` per tag).
- How much prints: `LoggingConfig.VOLUME`, which is `FULL`, `MEDIUM` (info and up, no lifecycle events), `LOW` (full
  until `LOW_FULL_UNTIL_SCREEN` opens, then warnings and errors) or `NONE`.
- Logcat tags: `GlobTag <Class>` (logDebug ...), `GlobalAppDebugLogger` (logging), `Flow`, `GlobalFirebaseEventNameTag`
  (events), `RemoteConfigAudit`. `artisan app:logcat <tag>`.
- Never in a log: phone numbers, emails, names, tokens. Use ids, counts, `maskNumber(n)`.

Not for analytics: use `firebaseEvent` for events.

## Debug config and release

The switches live in `:config`, one file per concern ([Configuration](#/architecture/configuration)). **Two are flipped for a release**, in `config/app.kt`:

| | QA (the default) | Play Store |
|---|---|---|
| `AppConfig.EVENT_BOX` | `true`: the event box on every screen | `false` |
| `AppConfig.LIVE_ADS` | `false`: Google's test units and app id; the console can't change them | `true`: the `live =` units and `AdsConfig.APP_ID_LIVE`; the console can |

**Which test units:** `AdsConfig.TEST_IDS` (in `config/ads.kt`) picks Google's sample set for a test build.
`NEXT_GEN` (the default) uses `/21775744923/example/…`: `adaptive-banner`, `fixed-size-banner`, `native`,
`interstitial`, `app-open`, `rewarded`. `ADMOB` uses the classic `ca-app-pub-3940256099942544/…` ids. `AdsConstant` reads
them through `TestAdIds` (`test = TestAdIds.native`). With `LIVE_ADS = true` they're not used.
`make:firebase` adds a switch a config file lacks, and splits an older `AppSwitches.kt` into the files.

Values marked `🔗 auto` follow those two (`LoggingConfig.TIMBER`, `LoggingConfig.VOLUME`, `AdsConfig.APP_ID`): give one its own value to
break away. At start-up a debug build logs its mode in one line (`PRINT_CONFIG_ON_START`), e.g.
`QA build · ads TEST · logging FULL · event box ON`.

Every file of this module opens with a box saying what it is, how to use it and where to look in logcat, and is
split into `// region` blocks (Android Studio folds them: Ctrl+Shift+- / Ctrl+Shift++). In the config files and
`AdsConstant` add a key in the region it belongs to.

`debug_config.gradle` (in this folder) is applied by the app's build file. It reads the config files as text, so keep
each switch a one-line `const val`:

- **The AdMob app id:** the manifest's `com.google.android.gms.ads.APPLICATION_ID` reads `${admobAppId}`, which
  is the test or live id from `config/ads.kt`. Don't put a literal id back in the manifest.
- **`checkReleaseSwitches`** runs before every release build and warns when the config isn't ready: the event
  box on, test ads, an empty `AdsConfig.APP_ID_LIVE`, or the audit on in release. It never fails the build.
- **`checkLogging`** finds app code that logs around this module: `android.util.Log`, `printStackTrace()`,
  `println()`, or `stackTraceToString()` in a log call. Release builds fail on it, debug builds warn.
  `LoggingConfig.FAIL_RELEASE_ON_RAW_LOGS = false` makes it a warning everywhere. Run it any time: `./gradlew checkLogging`.

Before a release: your ids in `AdsConfig.APP_ID_LIVE` and each `live = ""` in `AdsConstant` (or the console), then
`EVENT_BOX = false` and `LIVE_ADS = true`, then build. The `Release guard:` line says when it's ready.

## Takeaways

- An event is `firebaseEvent("<screen>_<thing>_<action>")` plus its row in event.md.
- A remote value is one line in `AdsConstant`. Nothing else reads Remote Config.
- The config folder holds every switch, one file per concern; two of them (`AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`) flip for a release.
- Logs go through `logDebug` / `logging`, never `android.util.Log`.
- Running `artisan make:firebase` again updates the module and never changes a value in the config files or `AdsConstant`.

## Rules

- Keep app logic out of this module: it's Firebase and logging only.
- Only one place calls `Analytics.init`: `Application.onCreate()`.
- `AppConfig.EVENT_BOX = false` and `LIVE_ADS = true` in every Play Store build.
- App code logs through this module only (`checkLogging`).

## Remove it

```sh
artisan purge firebase --dry-run
```

It removes the module, its include and dependency lines, the catalog entries nothing else uses and its events in event.md (and the Analytics call it added to your Application). Calls you added (`firebaseEvent(...)`) stop it, with each `file:line` listed. See [purge](#/commands/tools).
