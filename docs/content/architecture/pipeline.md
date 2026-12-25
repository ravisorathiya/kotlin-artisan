# The Screen Pipeline

With [the Override](#/architecture/override), a screen says what it wants in one line. This page is the other half: who
does it, when, and how to teach every screen something new with one command.

```sh
artisan make:pipe        # a new screen behaviour: its setting, its pipe, its line in the timetable
```

::: tip The Override sets it, a pipe handles it.
Each setting has one small object, a pipe, that applies it in its `handle()`. One file, the timetable, says when each pipe runs.
`BaseActivity` only says "now" at each step of a screen's life, so it never grows, however many settings
`ScreenConfig` gets.
:::

So who does what the screen asked for? The pipes, and they have a module of their own, `:core:platform:pipeline`, so new behaviours never crowd the base module.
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

Which moment does a behaviour need? Six to pick from:

| Moment | When | What goes there |
|---|---|---|
| `beforeCreate` | Before `super.onCreate` | The theme, window features (no views yet) |
| `onCreate` | After `super.onCreate` | Window flags, orientation, keyboard, back handling |
| `onContent` | After each `setContentView` | Insets, the cutout, the content view |
| `onResume` | Every `onResume` | The bars, what may have changed while away |
| `onLeave` | `onUserLeaveHint` (Home, Recents) | Picture-in-picture |
| `onTouch` | Any touch or key | Idle timers |

In the project, the machinery and the behaviours are kept apart. The first is artisan's, the second is yours:

```tree
core/platform/base/src/main/java/<app>/base/          The engine (artisan's)
├── BaseActivity.kt          One line per step: flow(Moment.CREATE) ...
├── ScreenConfig.kt          The settings (the Override, yours)
└── screen/
    ├── ScreenPipe.kt        Interface ScreenPipe { fun handle(screen, config) }
    └── ScreenPipeline.kt    The words the timetable is written in: pipeline { }, runs, and

core/platform/pipeline/src/main/java/<app>/pipeline/  The behaviours (yours)
├── pipeline.kt              The timetable: which pipe runs when
├── Window.kt                The verbs the pipes are written in: keepScreenOn(), turn(...), blockScreenshots()...
├── PipelineInitializer.kt   Installs the timetable at start-up (App Startup): nothing to call
└── pipes/
    ├── ThemeLockPipe.kt       themeLock
    ├── OrientationPipe.kt     Orientation
    ├── …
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

## A new behaviour: `artisan make:pipe` first

A new behaviour touches three places in a set order: the setting with its default, a pipe, and its line in the
timetable. `make:pipe` writes all three, with the branches of the setting filled in, so you only write what
each branch does. Five kinds of setting:

::: details On/off: picture-in-picture when the user leaves a player
```sh
artisan make:pipe pip --kind on-off --when onLeave
```

The command writes the setting, the line and the `if`. The body of `pip()` is yours:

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

Each value becomes a branch, and the first one, the default, does nothing:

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

A screen may want more than one of these at once, so the setting is a set:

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

The setting is a number, and `null` means off. It runs at two moments, so every touch starts the minute again:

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

Nothing is added to `ScreenConfig` here. The screens that want it name the pipe themselves:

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

## See them all: `artisan list:pipes`

After ten of them, who uses which? The code knows, so ask it:

```sh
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

## By hand, and taking one out

Without the command it's the same three steps: a field in `ScreenConfig` with its default, a pipe in `pipeline/pipes/`,
and its line in `pipeline.kt`. `artisan purge pipe privacy` undoes them; a screen that
still sets `privacy` then won't compile, which shows you what to remove. A behaviour your app never uses: delete its
line and its file.

## The rules that keep it scaling

- A pipe reads `config` and works on `screen`. It never asks `screen is X`.
- At its default, a pipe does nothing. That way a new pipe can't change the screens that don't set it.
- One concern per pipe. Close to an existing one? Add a value to its enum instead of a second pipe.
- No state in the `object`: it serves every screen. Keep per-screen state on the screen.
- API checks go inside the pipe, so screens never think about them.
- Order matters where two pipes touch the same thing: `CutoutPipe` runs after `InsetsPipe`.

`ScreenConfig.kt` and `pipeline.kt` are your app's files: artisan writes them once and adds lines with
`make:pipe`, never replaces them. The built-in pipes stay artisan's and are kept up to date.

## From here

The pipes run at the steps of a screen's life; [Screens](#/basics/screens) shows the screen they run on. Something that
should happen *before* a screen opens isn't a pipe, it's a guard: [Navigation](#/architecture/navigation).
