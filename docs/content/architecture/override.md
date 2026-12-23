# The Override

::: tip Defaults everywhere, one line where a screen differs.
Every screen starts from the same good defaults. A screen that needs something else says so in one line, in its
own file. The base classes never ask "which screen is this?".
:::

Some screens act differently. The video player turns and keeps the screen on. The QR ticket goes to full brightness.
The payment screen blocks screenshots. The splash shows no app-open ad. The usual way to handle that is with `if`s, and
they grow until nobody wants to touch them:

```kotlin title="Without the Override: the base class knows every screen" diff
  open class BaseActivity : AppCompatActivity() {
      override fun onCreate(savedInstanceState: Bundle?) {
          super.onCreate(savedInstanceState)
-         if (this is PlayerActivity || this is GalleryActivity) requestedOrientation = SCREEN_ORIENTATION_SENSOR
-         if (this is PlayerActivity) window.addFlags(FLAG_KEEP_SCREEN_ON)
-         if (this is TicketActivity) window.attributes = window.attributes.apply { screenBrightness = 1f }
-         if (this is PaymentActivity) window.setFlags(FLAG_SECURE, FLAG_SECURE)
-         if (this !is SplashActivity && this !is PaymentActivity) Ads.allowAppOpen(this)
      }
  }
```

Each new screen adds a branch to a file it shouldn't know about, and one wrong `!is` shows an ad over a payment.

With the Override, the base class reads one setting per behaviour, and each screen sets only what it changes:

```kotlin title="With the Override: each screen says what it needs"
class PlayerActivity : BaseActivity() {
    override val screenConfig get() = super.screenConfig.copy(
        orientation = Orientation.SENSOR,
        keepScreenOn = true,
    )
}

class TicketActivity : BaseActivity() {
    override val screenConfig get() = super.screenConfig.copy(brightness = Brightness.MAX)
}

class PaymentActivity : BaseActivity() {
    override val screenConfig get() = super.screenConfig.copy(blockScreenshots = true, showAppOpenAd = false)
}
```

`BaseActivity` has no `if (this is ...)`. A new screen never touches it, and deleting a screen deletes its settings
with it.

## How it works

1. **One data class of settings**, every field with the default a plain screen wants: `ScreenConfig` for the Activity,
   `ViewModelConfig` for the ViewModel.
2. **An `open val` on the base class**, holding the defaults: `open val screenConfig = ScreenConfig()`.
3. **The screen overrides it with `copy()`**, changing only the fields it names. Everything else keeps its default.
4. **A pipe does the work**, reading the setting, never the screen's type: `if (config.keepScreenOn) window.addFlags(...)`.
   The pipes live in [the Screen Pipeline](#the-screen-pipeline-who-does-the-work), not in `BaseActivity`.

Write the override with `get()`, as above. The base class reads it in its constructor or `onCreate`, before an
initialiser (`= ...`) in the subclass would be set.

## `ScreenConfig`: the Activity

| Setting | Default | Change it for |
|---|---|---|
| `showAppOpenAd` | `true` | `false`: splash, payment, a screen that opens other apps |
| `orientation` | `NOSENSOR` | `SENSOR` (gallery, reader), `PORTRAIT`, `LANDSCAPE` (video, game) |
| `systemBars` | `SHOWN` | `IMMERSIVE` (full-screen content), `HIDE_STATUS`, `HIDE_NAVIGATION` |
| `barIcons` | `AUTO` | `LIGHT` / `DARK`: a picture behind the bars |
| `insets` | `ALL` | `NONE` (content under the bars), `TOP_ONLY`, `BOTTOM_ONLY` |
| `transition` | app-wide | `Screen.RISE` and the others: how this screen comes in and goes out |
| `themeLock` | `FOLLOW_APP` | `ALWAYS_DARK` (camera, video), `ALWAYS_LIGHT` |
| `cutout` | `DEFAULT` | `SHORT_EDGES`, `NEVER`: the notch |
| `keyboard` | `RESIZE` | `PAN`, `SHOW_ON_OPEN` (a search screen) |
| `brightness` | `SYSTEM` | `MAX`: a QR code, a ticket |
| `keepScreenOn` | `false` | `true`: a player, a reader |
| `blockScreenshots` | `false` | `true`: payment, private content |
| `screenName` | the class name | the name in front of this screen's ad events |

## `ViewModelConfig`: the ViewModel

| Setting | Default | Change it for |
|---|---|---|
| `sharing` | `WHILE_VISIBLE` | `ONCE` (a heavy fetch: load once), `EAGER` (start before the screen collects) |
| `stopTimeoutMs` | `5_000` | longer: a long call the user steps away from |
| `loadOnStart` | `true` | `false`: a button loads, not the screen opening |

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)
```

## The Screen Pipeline: who does the work

::: tip The Override sets it, a pipe handles it.
Each setting has one small object, a pipe, that applies it in its `handle()`. One file, the timetable, says when each pipe runs.
`BaseActivity` only says "now" at each step of a screen's life, so it never grows, however many settings
`ScreenConfig` gets.
:::

The pipes have a module of their own, `:core:platform:pipeline`, so new behaviours never crowd the base module.
Its `pipeline.kt`, the timetable, is the file to read first, the way `navigation/routes.kt` is for screens. One
sentence per pipe, in the order they run:

```kotlin title="core/platform/pipeline/.../pipeline/pipeline.kt"
val appPipeline = pipeline {

    ThemeLockPipe runs beforeCreate
    OrientationPipe runs onCreate
    KeyboardPipe runs onCreate
    BrightnessPipe runs onCreate
    KeepScreenOnPipe runs onCreate
    SecurePipe runs onCreate
    TransitionPipe runs onCreate
    AppOpenAdPipe runs onCreate
    InsetsPipe runs onContent
    CutoutPipe runs onContent // after InsetsPipe: edge-to-edge sets its own cutout mode
    SystemBarsPipe runs onResume
    // artisan make:pipe adds a pipe here
}
```

A pipe that runs at two moments says so in its line: `IdleLockPipe runs onResume and onTouch`.

| Moment | When | What goes there |
|---|---|---|
| `beforeCreate` | before `super.onCreate` | the theme, window features (no views yet) |
| `onCreate` | after `super.onCreate` | window flags, orientation, keyboard, back handling |
| `onContent` | after each `setContentView` | insets, the cutout, the content view |
| `onResume` | every `onResume` | the bars, what may have changed while away |
| `onLeave` | `onUserLeaveHint` (Home, Recents) | picture-in-picture |
| `onTouch` | any touch or key | idle timers |

```
core/platform/base/src/main/java/<app>/base/          the engine (artisan's)
├── BaseActivity.kt          one line per step: flow(Moment.CREATE) ...
├── ScreenConfig.kt          the settings (the Override, yours)
└── screen/
    ├── ScreenPipe.kt        interface ScreenPipe { fun handle(screen, config) }
    └── ScreenPipeline.kt    the words the timetable is written in: pipeline { }, runs, and

core/platform/pipeline/src/main/java/<app>/pipeline/  the behaviours (yours)
├── pipeline.kt              the timetable: which pipe runs when
├── Window.kt                the verbs the pipes are written in: keepScreenOn(), turn(...), blockScreenshots()...
├── PipelineInitializer.kt   installs the timetable at start-up (App Startup): nothing to call
└── pipes/
    ├── ThemeLockPipe.kt       themeLock
    ├── OrientationPipe.kt     orientation
    ├── ...
    └── SystemBarsPipe.kt      systemBars, barIcons
```

The engine stays in base because `BaseActivity` calls it and `ScreenConfig` holds a screen's own pipes; the module
only adds to it, the way `routes.kt` adds to the Navigator.

A pipe says what, the timetable says when. One pipe is one `object` with one method, knows one thing, and reads
aloud: "if the config keeps the screen on, keep the screen on".

```kotlin title="pipeline/pipes/KeepScreenOnPipe.kt"
object KeepScreenOnPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        if (config.keepScreenOn) screen.keepScreenOn()
    }
}
```

`handle` gets two things: `screen`, the screen it works on, and `config`, that screen's settings. The how (window
flags, API levels) has a name of its own in `pipeline/Window.kt`, or in a private verb in the pipe's file.

### A new behaviour: `artisan make:pipe` first

A new behaviour touches three places in a set order: the setting with its default, a pipe, and its line in the
timetable. `make:pipe` writes all three, with the branches of the setting filled in, so you only write what
each branch does. Five kinds of setting:

::: details On/off: picture-in-picture when the user leaves a player
```sh
artisan make:pipe pip --kind on-off --when onLeave
```
```kotlin
// ScreenConfig.kt: val pip: Boolean = false,
// pipeline.kt:     PipPipe runs onLeave
object PipPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        if (config.pip) pip(screen)
    }
}

/** Picture-in-picture when the user leaves a player. */
private fun pip(screen: BaseActivity) {
    // ← you write this
    if (Build.VERSION.SDK_INT >= 26) {
        screen.enterPictureInPictureMode(PictureInPictureParams.Builder().build())
    }
}
// PlayerActivity: override val screenConfig get() = super.screenConfig.copy(pip = true)
```
:::

::: details One of: what Back does
```sh
artisan make:pipe back press --kind one-of --values DEFAULT,CONFIRM_EXIT,DOUBLE_TAP_EXIT,BLOCK
```
```kotlin
// ScreenConfig.kt: val backPress: BackPress = BackPress.DEFAULT,
//                  enum class BackPress { DEFAULT, CONFIRM_EXIT, DOUBLE_TAP_EXIT, BLOCK }
// pipeline.kt:     BackPressPipe runs onCreate
object BackPressPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        when (config.backPress) {
            BackPress.DEFAULT -> Unit // the default: nothing changes
            BackPress.CONFIRM_EXIT -> confirmExit(screen)
            BackPress.DOUBLE_TAP_EXIT -> doubleTapExit(screen)
            BackPress.BLOCK -> blockScreen(screen)
        }
    }
}

private fun confirmExit(screen: BaseActivity) = screen.onBack { ExitSheet.show(screen) }

private fun doubleTapExit(screen: BaseActivity) = screen.onBack { screen.backTwiceToLeave() }

// a payment in progress
private fun blockScreen(screen: BaseActivity) = screen.onBack { }
// MainActivity:     copy(backPress = BackPress.DOUBLE_TAP_EXIT)
// CheckoutActivity: copy(backPress = BackPress.BLOCK)
```
:::

::: details Several of: privacy for sensitive screens
```sh
artisan make:pipe privacy --kind several --values NO_SCREENSHOTS,HIDE_OVERLAYS,HIDE_IN_RECENTS
```
```kotlin
// ScreenConfig.kt: val privacy: Set<Privacy> = emptySet(),
//                  enum class Privacy { NO_SCREENSHOTS, HIDE_OVERLAYS, HIDE_IN_RECENTS }
object PrivacyPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        if (Privacy.NO_SCREENSHOTS in config.privacy) noScreenshots(screen)
        if (Privacy.HIDE_OVERLAYS in config.privacy) hideOverlays(screen)
        if (Privacy.HIDE_IN_RECENTS in config.privacy) hideInRecents(screen)
    }
}

private fun noScreenshots(screen: BaseActivity) = screen.blockScreenshots()

private fun hideOverlays(screen: BaseActivity) {
    if (Build.VERSION.SDK_INT >= 31) screen.window.setHideOverlayWindows(true)
}

private fun hideInRecents(screen: BaseActivity) {
    if (Build.VERSION.SDK_INT >= 33) screen.setRecentsScreenshotEnabled(false)
}
// WalletActivity: copy(privacy = setOf(Privacy.NO_SCREENSHOTS, Privacy.HIDE_OVERLAYS))
```
:::

::: details A value: lock a banking screen after a minute idle
```sh
artisan make:pipe idle lock millis --kind value --type Long --when onResume,onTouch
```
```kotlin
// ScreenConfig.kt: val idleLockMillis: Long? = null, (null = off)
// pipeline.kt:     IdleLockMillisPipe runs onResume and onTouch
object IdleLockMillisPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        config.idleLockMillis?.let { idleLockMillis(screen, it) } // null: off
    }
}

/** Lock the screen after a quiet minute. */
private fun idleLockMillis(screen: BaseActivity, idleLockMillis: Long) {
    screen.idleTimer.restart(idleLockMillis) { screen.open(Routes.LOCK) }
}
// AccountActivity: copy(idleLockMillis = 60_000)
```
:::

::: details None: one pipe a screen opts into
```sh
artisan make:pipe full screen video --kind none
```
```kotlin
// no setting, no line in the timetable: a screen opts in, in the same words
object FullScreenVideoPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        screen.turn(Orientation.LANDSCAPE)
        screen.keepScreenOn()
    }
}
// PlayerActivity, TrailerActivity: copy(pipes = pipeline { FullScreenVideoPipe runs onCreate })
```
:::

Then each screen is still one line, however many behaviours the app has:

```kotlin
class PlayerActivity : BaseActivity() {
    override val screenConfig get() = super.screenConfig.copy(orientation = Orientation.SENSOR, keepScreenOn = true, pip = true)
}
class WalletActivity : BaseActivity() {
    override val screenConfig get() = super.screenConfig.copy(
        privacy = setOf(Privacy.NO_SCREENSHOTS), idleLockMillis = 60_000, backPress = BackPress.BLOCK,
    )
}
```

### See them all: `artisan list:pipes`

```
$ artisan list:pipes
 Pipe                 Runs                  Setting          Used by
 OrientationPipe      onCreate              orientation      GalleryActivity, PlayerActivity
 KeepScreenOnPipe     onCreate              keepScreenOn     PlayerActivity
 PipPipe              onLeave               pip              PlayerActivity
 BackPressPipe        onCreate              backPress        CheckoutActivity, MainActivity
 IdleLockMillisPipe   onResume and onTouch  idleLockMillis   AccountActivity
 FullScreenVideoPipe  a screen's own        (opt-in)         PlayerActivity, TrailerActivity
```

It reads the code each time, so it can't go stale: the order and the moments from `pipeline.kt`, and
the screens from every `screenConfig.copy(...)`.

### By hand, and taking one out

Without the command it's the same three steps: a field in `ScreenConfig` with its default, a pipe in `pipeline/pipes/`,
and its line in `pipeline.kt`. `artisan purge pipe privacy` undoes them; a screen that
still sets `privacy` then won't compile, which shows you what to remove. A behaviour your app never uses: delete its
line and its file.

### The rules that keep it scaling

- A pipe reads `config` and works on `screen`. It never asks `screen is X`.
- At its default, a pipe does nothing. That way a new pipe can't change the screens that don't set it.
- One concern per pipe. Close to an existing one? Add a value to its enum instead of a second pipe.
- No state in the `object`: it serves every screen. Keep per-screen state on the screen.
- API checks go inside the pipe, so screens never think about them.
- Order matters where two pipes touch the same thing: `CutoutPipe` runs after `InsetsPipe`.

`ScreenConfig.kt` and `pipeline.kt` are your app's files: artisan writes them once and adds lines with
`make:pipe`, never replaces them. The built-in pipes stay artisan's and are kept up to date.

## Past one line

The Override covers the settings. When a screen needs more than that, override the member itself, which is the escape
hatch:

- a ViewModel that mixes another flow into its state overrides `state` ([Screens](#/basics/screens));
- a behaviour other screens could use is a pipe (`artisan make:pipe`), even if one screen uses it today;
- a one-off for one screen, never reused, overrides `onCreate`, calls `super`, and adds its lines after.

## Takeaways

- A screen that differs says so in its own file: `super.screenConfig.copy(...)`, one line.
- Base classes read settings, never `this is SomeScreen`. A pipe per setting does the work; `BaseActivity` never grows.
- A new screen behaviour starts with `artisan make:pipe`. `artisan list:pipes` shows what's there.
- Every default is what a plain screen wants, so most screens override nothing.
- The same pattern works for your own base classes: a data class of settings, an `open val`, `copy()`.
