# Firebase: the full guide

`artisan make:firebase` gives an app one module for all of Firebase, wired into every Android module. Analytics,
Crashlytics, Remote Config, Cloud Messaging, logging and the testers' event box are on the latest stable versions,
with one file of switches.

This guide follows one app from a plain project to everything wired: **NotesDemo**, package `com.demo.notes`, with
a `MainActivity` and a `SettingsActivity`. Every output below is real: it's what artisan printed for that app. Your
package name goes where `com.demo.notes` is.

::: tip What you'll have at the end
- Events from any screen, with a floating box that shows them to testers.
- Remote Config values you read like normal properties.
- Crash reports with breadcrumbs.
- Logs that never reach a release build.
- Two switches between a QA build and the Play Store.
:::

## 1. Before you start

- An Android project that builds (Kotlin or Groovy DSL, with or without a version catalog).
- For Firebase to send anything: `google-services.json` from the Firebase console (Project settings → Your apps →
  download), in `app/`. Without it the module still builds, and artisan tells you what's missing.
- Optional: the `:ai` workspace (`artisan make:ai`), so events get an `event.md` and a sheet for product and QA.

## 2. Run it

From anywhere in the project:

```sh
artisan make:firebase
```

```text
Fetching the latest versions (Firebase BOM, Timber, coroutines, Event Box, plugins)...
== make:firebase: :core:firebase ==
File                                                                  What
core/firebase/build.gradle.kts                                        created
core/firebase/README.md                                               created
core/firebase/src/main/java/com/demo/notes/firebase/Analytics.kt      created
core/firebase/src/main/java/com/demo/notes/firebase/DebugConfig.kt    created
core/firebase/src/main/java/com/demo/notes/firebase/events/FirebaseEvents.kt   created
core/firebase/src/main/java/com/demo/notes/firebase/remote/AdsConstant.kt      created
core/firebase/src/main/java/com/demo/notes/firebase/remote/RemoteValue.kt      created
core/firebase/src/main/java/com/demo/notes/firebase/remote/RemoteConfig.kt     created
core/firebase/src/main/java/com/demo/notes/firebase/crash/Crash.kt             created
core/firebase/src/main/java/com/demo/notes/firebase/messaging/Messaging.kt     created
core/firebase/src/main/java/com/demo/notes/firebase/log/Logging.kt             created
core/firebase/src/main/java/com/demo/notes/firebase/log/AppLogger.kt           created
core/firebase/src/main/java/com/demo/notes/firebase/log/AppLog.kt              created
core/firebase/src/main/java/com/demo/notes/firebase/log/LogFlow.kt             created
core/firebase/consumer-rules.pro                                      created
core/firebase/debug_config.gradle                                     created
app/src/main/java/com/demo/notes/App.kt                               created
settings.gradle.kts                                                   changed
app/build.gradle.kts                                                  changed
build.gradle.kts                                                      changed
gradle/libs.versions.toml                                             changed
app/src/main/AndroidManifest.xml                                      changed
```

| Option | Effect |
|---|---|
| `--path :core:x` | another module path (default `:core:firebase`) |
| `--no-verify` | don't build the module afterwards |
| `--build` | also assemble it |

After writing, artisan builds the module once with your Kotlin and AGP. If the newest Firebase needs a newer Kotlin
than the project has, it steps the BOM down to the newest one that builds.

## 3. What changed in your project

Nothing is hidden: these are the edits to files you already had.

**`settings.gradle.kts`**: the module, and JitPack for the Event Box:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")       // + added
    }
}
include(":app")
include(":core:firebase")                 // + added
```

**`gradle/libs.versions.toml`**: the latest versions, fetched when you ran it:

```toml
firebase-bom = { module = "com.google.firebase:firebase-bom", version = "35.2.0" }
firebase-analytics = { module = "com.google.firebase:firebase-analytics" }
firebase-crashlytics = { module = "com.google.firebase:firebase-crashlytics" }
firebase-messaging = { module = "com.google.firebase:firebase-messaging" }
firebase-config = { module = "com.google.firebase:firebase-config" }
timber = { module = "com.jakewharton.timber:timber", version = "5.0.1" }
kotlinx-coroutines-android = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version = "1.11.0" }
event-box = { module = "com.github.JpOriginDev:event-box", version = "1.5.0" }
android-library = { id = "com.android.library", version.ref = "agp" }   # [plugins]
```

**`app/build.gradle.kts`**: the dependency, and the DebugConfig script:

```kotlin
dependencies {
    implementation(project(":core:firebase"))     // + added
    implementation(libs.androidx.core.ktx)
}

// DebugConfig in the build: the AdMob app id and the release guards (artisan make:firebase)
apply(from = rootProject.file("core/firebase/debug_config.gradle"))
```

Every other Android library module in the project gets the same `implementation(project(":core:firebase"))`, so
`firebaseEvent` and the logging work from any of them.

**`AndroidManifest.xml`** + **`App.kt`**: NotesDemo had no Application class, so artisan wrote one and named it in
the manifest (`android:name=".App"`). With an Application of your own, the same lines go into its `onCreate()`.

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics
            .setIcon(R.mipmap.ic_launcher)                              // the event box bubble: your launcher icon
            .setBubbleIconScaleType(ImageView.ScaleType.CENTER_CROP)
            .setBubbleBackgroundColor(Color.parseColor("#0D9379"))
            .setBubbleBorderColor(Color.parseColor("#CCE6E1"))
            .setBubbleBorderWidthDp(1.5f)
            .setBubbleCornerRadiusDp(-1f) // -1 = fully round
            .init(this)                                                // Firebase, Crashlytics, Remote Config, Timber, the box
    }
}
```

**With `google-services.json`** in `app/`, artisan also adds the `com.google.gms.google-services` and
`com.google.firebase.crashlytics` plugins in your style (catalog alias or id). Without it, it says:

```text
No google-services.json in :app yet. Add it from the Firebase console, then the plugins
com.google.gms.google-services and com.google.firebase.crashlytics to :app (Firebase needs them).
```

Run `artisan make:firebase` again after adding the file: it adds the plugins and changes nothing else.

## 4. The module you got

```text
core/firebase/src/main/java/com/demo/notes/firebase/
├── Analytics.kt          the init you saw in App.kt; setUserId, setUserProperty
├── DebugConfig.kt        every switch: QA or release, logging, Crashlytics, Remote Config, the event box
├── events/FirebaseEvents.kt   firebaseEvent(name, bundle)
├── remote/AdsConstant.kt      your Remote Config keys, one line each
├── remote/RemoteValue.kt      remoteString / remoteBoolean / remoteInt / remoteLong / remoteDouble / remoteAdUnit
├── remote/RemoteConfig.kt     fetch, live updates, awaitFetch, onApplied, the audit table
├── crash/Crash.kt             Crash.log / record / setKey
├── messaging/Messaging.kt     Messaging.token / subscribe / unsubscribe
└── log/                       logDebug / logError / logging / logFlow, R8-stripped in release
```

You edit two of these files: `DebugConfig.kt` (switches) and `remote/AdsConstant.kt` (keys). The rest is artisan's,
and `make:firebase` updates it later (see "Keep it up to date" below).

::: steps
### Sync and run

Sync Gradle in Android Studio, then:

```sh
artisan app:install          # build, install and launch the debug app
```

The first line in logcat is the build's mode:

```text
QA build · ads TEST · logging FULL · event box ON
```

A floating bubble (your launcher icon) sits on every screen. Tap it: it's the event box, empty for now.

### Log your first events

`MainActivity` before:

```kotlin
binding.btnNewNote.setOnClickListener { /* open the editor */ }
binding.btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
```

After: one call where the user acts. Android Studio adds the import.

```kotlin
import com.demo.notes.firebase.events.firebaseEvent

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        firebaseEvent("main_on_create")

        binding.btnNewNote.setOnClickListener {
            firebaseEvent("main_new_note_click")
            openEditor()
        }
        binding.btnSettings.setOnClickListener {
            firebaseEvent("main_settings_click", bundleOf("from" to "toolbar"))
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
}
```

- Names: snake_case, under 30 characters, `<screen>_<thing>_<action>`. Debug builds warn in logcat when a name breaks
  the rule.
- It works from any thread and any module: `firebaseEvent(...)` is a top-level function, and `Context.firebaseEvent`
  exists too.
- A Bundle carries details (`bundleOf("from" to "toolbar")`). Never put an email, a phone number or a note's text in it.

Run the app and tap **New note**: `main_new_note_click` shows in the box. `main_on_create` doesn't, on purpose: the
box hides lifecycle events (see "Tune what the event box shows" below). Every event still goes to Firebase and to logcat:

```sh
artisan app:logcat GlobalFirebaseEventNameTag
```

### Document them in event.md

With the `:ai` workspace, add a row per event under the screen's table in `ai/src/main/java/ai/event/event.md`:

```markdown
## MainActivity

`app/src/main/java/com/demo/notes/MainActivity.kt`

| Event name            | Fired from        | When                           |
|-----------------------|-------------------|--------------------------------|
| `main_on_create`      | `onCreate()`      | Home screen opened             |
| `main_new_note_click` | btnNewNote click  | User taps New note             |
| `main_settings_click` | btnSettings click | User opens Settings. `from`: toolbar |
```

Then check that the code and the file agree, both ways:

```sh
artisan check:events
artisan hooks install        # optional: a commit stops when they disagree, and the sheet is rebuilt
```

`event_sheet.xlsx` (Event Name, Description) is generated from event.md for product and QA.

### Add a Remote Config value

Say Settings shows a "Rate us" row only when the console says so. One line in `remote/AdsConstant.kt`, in its
`🧠 Local State` region or a region of your own:

```kotlin
var showRateRow by remoteBoolean(true)          // Firebase key: "showRateRow"
var notesPerPage by remoteInt(defaultValue = 20, invalidFallback = 20)
```

Read it like a normal property, anywhere:

```kotlin
class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding.rowRate.isVisible = AdsConstant.showRateRow
    }
}
```

What happens at run time:

1. Until Remote Config answers, every property has its default (`true`, `20`).
2. `Analytics.init` fetches. Each key takes its Firebase value; an empty one keeps the default, and text that isn't
   a number becomes `invalidFallback`.
3. A change you publish in the console applies **while the app is open** (`REMOTE_CONFIG_LIVE_UPDATES`).

To control it, add the same key in the Firebase console → Remote Config: `showRateRow` = `false`.

### Check every key in the audit table

Debug builds print what each key is using:

```sh
artisan app:logcat RemoteConfigAudit
```

```text
STATUS   | KEY          | LOCAL | FIREBASE | APPLIED
---------+--------------+-------+----------+--------
OVERRIDE | showRateRow  | true  | false    | false
MISSING  | notesPerPage | 20    | -        | 20
...                                                  (one row per key, most important first)
```

`MISSING` is fine: the code's default is in use. `LOCAL MISSING` means a key in the console with no property in the
code: add one or delete the key.

### Wait for the first fetch on a splash

When a screen must use the console's value from the first frame, wait for it (at most
`REMOTE_CONFIG_TIMEOUT_MILLIS`, 3 s):

```kotlin
class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            RemoteConfig.awaitFetch()                       // true = fetched, false = timed out (defaults stay)
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            finish()
        }
    }
}
```

To react when values change later: `RemoteConfig.onApplied { refreshUi() }` (main thread, after each fetch and live
update).

### Report crashes with context

Crashes are reported on their own. Add context, and send the errors you catch:

```kotlin
Analytics.setUserId(account.id)            // your own id: never an email or a phone number
Crash.setKey("notes", notes.size.toLong())

fun saveNote(note: Note) {
    try {
        repository.save(note)
    } catch (e: IOException) {
        logging("NoteEditor.save", e)      // logcat in debug; a non-fatal in Crashlytics in release
        showError()
    }
}
```

- `logging(tag, e)` is the one call for a caught error. `Crash.record(e, "where")` is the same without the log.
- `logging("Saved note")` and `logFlow` steps become **breadcrumbs**: the last things that happened, on the next report.
- Debug builds don't report (`CRASHLYTICS_IN_DEBUG = false`), so test crashes stay off the dashboard.

### Log through the module

Replace `Log.d` / `printStackTrace()`:

```kotlin
logDebug("Loaded ${notes.size} notes")                // debug only, stripped from release by R8
logError("Sync failed", e)

val flow = logFlow("Export")                           // a flow over several callbacks
flow.step("picked ${files.size} files")
try { export(files); flow.end("done") } catch (e: Exception) { flow.fail("write", e) }
```

Every line shows its caller's class and `File.kt:line`, clickable in Studio (`LOG_CALLER_LOCATION`). How much prints is
`DebugConfig.LOGGING_VOLUME`: `FULL`, `MEDIUM`, `LOW` or `NONE`.

```sh
artisan app:logcat GlobalAppDebugLogger
./gradlew checkLogging       # app code that still logs the old way
```

A **release** build fails while app code calls `android.util.Log`, `printStackTrace()` or `println()`
(`FAIL_RELEASE_ON_RAW_LOGS`), and lists each `file:line`.

### Tune what the event box shows

The `📦 Event box` region of `DebugConfig.kt`. Left-out events still go to Firebase and logcat.

```kotlin
const val EVENT_BOX_BYPASS = true                       // false = show every event
val BYPASS_SUFFIXES = listOf("_on_create", "_on_resume", /* ... */)   // lifecycle, hidden by default
val BYPASS_PREFIXES = listOf("remote_cfg_")             // e.g. hide the Remote Config events
val ALWAYS_SHOW = setOf("main_on_create")               // shown even when a rule hides it
```

Restyle the bubble in `App.kt` (the `setBubble...` lines). `.setDeltaTime(buttonVisible = true, shown = true)` adds
the time between events; `.setStartState(expanded = true, pinned = true)` opens the box expanded.

### Push: the token and topics

```kotlin
lifecycleScope.launch {
    val token = Messaging.token()          // null when it fails; never throws
    Messaging.subscribe("news")
}
```

Android 13+ needs the `POST_NOTIFICATIONS` permission before a notification shows: ask for it on the screen that
needs it.

### Release

In `DebugConfig.kt`: `ENABLE_EVENT_BOX = false` and `ENABLE_LIVE_AD = true`, then build. Every value is explained in
[Ship a release](#/recipes/release). The build prints when it's ready:

```text
Release guard: DebugConfig is release-ready (live ads, live app id, no event box).
```

### Keep it up to date

After `artisan self:update`, run `artisan make:firebase` again in the project.

- Files you haven't changed move to the new version.
- An edited file gets the new version next to it as `.new`.
- `DebugConfig.kt` and `AdsConstant.kt` are never touched.

Event Box alone: `artisan event:box`.
:::

## How it works

- **One BOM.** Every Firebase library comes from `firebase-bom`, declared `api` in the module, so every module that
  depends on it gets matching versions.
- **The switches are read twice.** The app reads `DebugConfig` in code. Gradle reads the same file as text
  (`debug_config.gradle`) for the AdMob app id in the manifest and the release guards. That's why each switch is a
  one-line `const val`.
- **Remote values are delegates.** `by remoteBoolean(true)` registers the property under its own name. `Analytics.init`
  passes `AdsConstant` to `RemoteConfig.start`, which fetches, applies each key, and listens for live updates.
- **Release builds are quiet.** Timber isn't planted, and `consumer-rules.pro` lets R8 strip `logDebug` and Timber
  calls. Crashlytics still gets breadcrumbs and non-fatals.

Full reference: [Firebase module](#/modules/firebase).

## Takeaways

- An event is `firebaseEvent("<screen>_<thing>_<action>")` plus its row in event.md; `check:events` keeps them equal.
- A remote value is one line in `AdsConstant`, read like a property. Nothing else reads Remote Config.
- A caught error is `logging("Where", e)`. A log line is `logDebug(...)`, never `android.util.Log`.
- `DebugConfig` holds every switch; `ENABLE_EVENT_BOX` and `ENABLE_LIVE_AD` flip for a release.
- Run `make:firebase` again to update; your switches and keys stay.

## Remove it

```sh
artisan purge firebase --dry-run     # what would go
artisan purge firebase
```

It stops while your code still calls the module (`firebaseEvent(...)`, imports), and lists each `file:line`.
