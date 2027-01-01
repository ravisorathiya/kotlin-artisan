# Firebase

::: demo
PhotoCraft logs `gallery_photo_click`, `editor_save_click` and `preview_export_click`, and the console switches the editor's native with `showEditorNativeAd`. Built in [step 4](#/build/firebase).
:::

The app is out, and it's quiet. Is anyone using the new button? Did it crash for somebody in Brazil? Firebase can tell you,
once you've wired in its libraries, its plugins and its start-up code, in every module that has something to say.

`:core:integration:firebase` is that wiring, in one place. It gives every module:

- **Events**, through `firebaseEvent()`, and an event box for testers.
- **Crashlytics, Performance Monitoring, Remote Config and Cloud Messaging.**
- **Logging** that's loud while you work and silent in a release.
- **The switches.** `:config` holds what you decide when you build, and `AdsConstant` holds what the console can change.

`make:app` writes it. In [an app you already have](#/guide/existing-app), one command creates it and wires it into every module:

```sh
artisan make:firebase
```

Two parts are big enough for a page of their own: [Events](#/integrations/events), what users do, and
[Remote Config](#/integrations/remote-config), what you can change without a release.

## How it connects

```story
It starts before everyone else | So the others can log from their first line. | Analytics.init(app)
Any module says what happened | Events, logs and crashes, from anywhere. | firebaseEvent · logging · Crash
You see it right away | In the event box on the phone, in logcat, and later in the console. | the event box
The console answers back | Change a value there, and the open app follows. | AdsConstant
A release checks itself | Test ads or the event box still on? The build says so. | debug_config.gradle
```

Knowing where a thing lives saves a search. The code is in `com.demo.photocraft.firebase`, one folder per feature:

```tree
com.demo.photocraft.firebase
├── Analytics.kt          Analytics.init(app), setIcon, setRemoteHolders, setUserId, setUserProperty
├── events/
│   └── FirebaseEvents.kt  firebaseEvent(name, bundle)
├── remote/
│   ├── AdsConstant.kt    Ad units and remote switches: one line per key
│   ├── RemoteValue.kt    remoteString / remoteAdUnit / remoteInt / remoteLong / remoteDouble / remoteBoolean
│   └── RemoteConfig.kt   Fetch + live updates of every `by remote...` property, awaitFetch, onApplied, the audit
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

Next to the code sit two files you rarely open. `consumer-rules.pro` strips logDebug and Timber from release builds, and
`debug_config.gradle` sets the AdMob app id and [checks a release](#debug-config-and-release).

Android Studio adds the imports on its own. If you need one by hand:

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
| `firebase-analytics` | Events |
| `firebase-crashlytics` | Crash and non-fatal reports |
| `firebase-messaging` | Push |
| `firebase-config` | Remote Config |
| `firebase-perf` | Performance Monitoring (app start, screens, network) |
| `timber` | Logging (`api`, so every module can call `Timber` too) |
| `kotlinx-coroutines-android` + `-play-services` | Background work, `await()` on Firebase tasks |
| `com.github.JpOriginDev:event-box` | The floating event box, [Event Box](https://github.com/JpOriginDev/event-box) by [Jaydeep Patel](https://github.com/JpOriginDev) (JitPack) |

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
| `gradle/libs.versions.toml` (if you use one) | The Firebase BOM, Timber, Event Box, the Google Services / Crashlytics / Performance plugins |
| The app and each Android library's build file | `implementation(project(":core:integration:firebase"))` |
| The app's build file | `apply(from = rootProject.file("core/integration/firebase/debug_config.gradle"))`, the plugins when `google-services.json` is there |
| `AndroidManifest.xml` | The AdMob app id reads `${admobAppId}` |
| Your `Application` (or a new `App.kt`) | `Analytics...init(this)` in `onCreate()` |
:::

## Wire it, step by step

The module is already in every module and starts with your Application. Five steps are left to you, in this order. The
sections after this one explain each part.

::: steps
### Sync and run a debug build

Sync Gradle, then run the app. An event box bubble shows on every screen, and logcat prints the mode in one line:
`QA build · ads TEST · logging FULL · event box ON`. That line means Firebase is up.

### Log your first event

Call it where the user acts, then add its row to event.md under the screen's table:

```kotlin
binding.editorSave.setOnClickListener { firebaseEvent("editor_save_click") }
```

Tap the button, and the event shows in the box. `artisan check:events` tells you if you forgot the row.

### Add a Remote Config key

One line in `remote/AdsConstant.kt`, in the region it belongs to. Read it like a normal property:

```kotlin
var showRateDialog by remoteBoolean(true)      // AdsConstant
if (AdsConstant.showRateDialog) showRate()     // anywhere
```

Add the same key in the Firebase console when you want to change it remotely, or publish them all from
`ai/src/main/java/ai/assets/remote_config.json` (see [Publish the keys](#/integrations/remote-config#publish-the-keys)). The `RemoteConfigAudit` logcat table
shows what each key is using.

### Log through the module

Replace `Log.d` / `printStackTrace()` with `logDebug("...")` / `logging("Tag", e)`. `./gradlew checkLogging` lists
what's left; a release build fails until it's clean.

### Get ready for the Play Store

Your id in `AdsConfig.APP_ID_LIVE` (`config/ads.kt`), then `EVENT_BOX = false` and `LIVE_ADS = true` (`config/app.kt`).
The build's `Release guard:` line says when it's ready.
:::

## Set up

You didn't write this part: `artisan make:firebase` puts it in your Application, or creates `App.kt` and names it in the
manifest. It's worth a look, because everything else depends on it:

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics
            .setIcon(R.mipmap.ic_launcher)
            .setBubbleIconScaleType(ImageView.ScaleType.CENTER_CROP)
            .setBubbleBackgroundColor(Color.parseColor("#0D9379"))
            .setBubbleBorderColor(Color.parseColor("#CCE6E1"))
            .setBubbleBorderWidthDp(1.5f)
            .setBubbleCornerRadiusDp(-1f) // -1 = fully round
            .init(this)
    }
}
```

That one `init` starts Firebase, Timber (in debug builds), Crashlytics, the event box, and Remote Config for every key in
`AdsConstant`. The lines above it are only the bubble's looks:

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
```

One line where the user acts, and you know if anyone did. How to name them, the sheet your product team reads, and the box
testers watch are in
[Events](#/integrations/events).

## Crashlytics

Uncaught crashes are reported without you. What a report often lacks is the story: what was the user doing? Leave
breadcrumbs, and the next report carries them:

```kotlin
Crash.log("opened settings")
Crash.setKey("screen", "editor")
Analytics.setUserId(user.id)
```

Use your own id there, never an email or a phone number. An error you caught doesn't crash the app, so you'd never hear of
it. Record it, and it shows up next to the real crashes:

```kotlin
try { load() } catch (e: IOException) { Crash.record(e, "PlayerActivity.load") }
```

- Debug builds don't send reports (`FirebaseConfig.CRASHLYTICS_IN_DEBUG`).
- `logging(tag, throwable)` also records a non-fatal in release builds (`FirebaseConfig.RECORD_CAUGHT_ERRORS`).

## Performance

App start, screen rendering and network requests are measured without a line of code: the plugin adds that when the app
builds. To time something of your own, put a trace around it, in any module:

```kotlin
val trace = Firebase.performance.newTrace("load_feed")
trace.start(); loadFeed(); trace.stop()
```

Results are in the Firebase console › Performance, a few hours after the first runs.

## Remote Config

Events tell you what's happening. Remote Config lets you change it, without a release:

```kotlin
var showEditorNativeAd by remoteString("yes")
```

One line in `AdsConstant`, and the console can change it while the app is open. How that works, and how to publish
every key at once: [Remote Config](#/integrations/remote-config).

## Cloud Messaging

To send a push to one phone, your server needs its token. To send one to everybody who cares about a topic, let the app
subscribe:

```kotlin
lifecycleScope.launch {
    val token = Messaging.token()
    Messaging.subscribe("news")
}
```

With the app closed, Android shows the push for you. With the app open, it's up to you. Add a service to the app module and
declare it in its manifest:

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

`Log.d` works until you ship it: the line, and whatever it printed, is then in every user's logcat. These calls look as
simple, and know the difference between your desk and the Play Store:

```kotlin
logDebug("banner loaded")                    // D/GlobTag HomeActivity: banner loaded  ·  onLoaded(HomeActivity.kt:88)
logWarn("cache empty, using defaults")       // also logVerbose / logInfo / logError / logWtf
logging("Checkout_PaymentStarted")           // in release: a Crashlytics breadcrumb
logging("SyncWorker.run", e)                 // a caught error: a Crashlytics non-fatal in release
AppLog.tag("Player").d("seek %d", ms)        // Timber-style calls, without depending on Timber
```

When a job has several steps and two run at once, their lines mix. `logFlow` puts one id on every line of a job, so you can
filter logcat by `Upload#3fa1`:

```kotlin
val flow = logFlow("Upload")
flow.step("picked 3 files")
flow.end("ok")                               // or flow.fail("api", e)
```

- Debug builds print, release builds don't. R8 strips `logDebug` and Timber there (`consumer-rules.pro`). Only
  `logging(...)` and `logFlow` reach release, as Crashlytics breadcrumbs and non-fatals (at most
  `CRASH_RECORD_MAX_PER_TAG` per tag).
- How much prints: `LoggingConfig.VOLUME`, which is `FULL`, `MEDIUM` (info and up, no lifecycle events), `LOW` (full
  until `LOW_FULL_UNTIL_SCREEN` opens, then warnings and errors) or `NONE`.
- Logcat tags: `GlobTag <Class>` (logDebug ...), `GlobalAppDebugLogger` (logging), `Flow`, `GlobalFirebaseEventNameTag`
  (events), `RemoteConfigAudit`. `artisan app:logcat <tag>`.
- Never in a log: phone numbers, emails, names, tokens. Use ids, counts, `maskNumber(n)`.

Logs are for you. For what users do, use `firebaseEvent`. Working with an agent? `ai/.../skill/logging.md` teaches it these
rules (`make:ai` and `make:firebase` add it).

## Debug config and release

While you build, you want test ads and the event box. In the Play Store, you want neither. The switches live in `:config`,
one file per concern ([Configuration](#/architecture/configuration)), and **only two are flipped for a release**, in
`config/app.kt`:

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

## What it affects

Every module stands on this one, so a small change here is heard everywhere:

| You change | It also changes | Look at it with |
|---|---|---|
| `AppConfig.EVENT_BOX` | Logging too: Timber and the logcat volume follow it | `artisan config:show` |
| `google-services.json`, from another project | Where everything goes from now on: events, crashes, pushes and Remote Config | `artisan open:firebase` |
| The BOM's version | Every Firebase library, in every module | `artisan app:install` |
| An event's name | Firebase counts from zero under the new one, and the old row stays in [`event.md`](#/integrations/events) | `artisan check:events` |
| `RECORD_CAUGHT_ERRORS` to `false` | `logging(tag, e)`: the errors you caught no longer reach Crashlytics | `artisan open:firebase crash` |
| `Analytics.setUserId` | The crash reports too, not only the events | `artisan open:firebase crash` |

What one Remote Config key touches is on [its own page](#/integrations/remote-config#what-it-affects).

## From here

The wiring is done. Say what users do with [Events](#/integrations/events), change the app from the console with
[Remote Config](#/integrations/remote-config), or earn from it with [Ads](#/integrations/ads).

## Remove it

```sh
artisan purge firebase --dry-run
```

It removes the module, its include and dependency lines, the catalog entries nothing else uses and its events in event.md (and the Analytics call it added to your Application). Calls you added (`firebaseEvent(...)`) stop it, with each `file:line` listed. See [purge](#/commands/tools).
