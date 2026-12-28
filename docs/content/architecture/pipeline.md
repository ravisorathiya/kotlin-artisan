# The Screen Pipeline

::: picture
There's a list on the fridge. *Morning: open the curtains, water the plants. Leaving: lights off.* Each job is small, and anyone
can read the list and know what happens when.
:::

A screen has jobs like that too: stay awake, hide the bars, block screenshots. In an artisan app each job is one small file, called
a **pipe**, and `pipeline.kt` is the list on the fridge.

## The problem

Every app has a `BaseActivity`, and it's the handy place to put things. The player must stay awake? One `if`. The payment screen
must block screenshots? One more. Each of them is reasonable. A year later, the file looks like this:

```kotlin title="BaseActivity.kt, with an if for everything"
override fun onCreate(savedInstanceState: Bundle?) {
    if (this is CameraActivity || this is PlayerActivity) setTheme(R.style.Dark) // must be before super!
    super.onCreate(savedInstanceState)
    if (this is PlayerActivity || this is ReaderActivity) {
        window.addFlags(FLAG_KEEP_SCREEN_ON)
    }
    if (this is PaymentActivity || (this is ProfileActivity && !BuildConfig.DEBUG)) {
        window.setFlags(FLAG_SECURE, FLAG_SECURE)
    }
    if (this !is SplashActivity && this !is PlayerActivity) {
        requestedOrientation = SCREEN_ORIENTATION_PORTRAIT
    }
}

override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (this is PlayerActivity && Build.VERSION.SDK_INT >= 26) enterPictureInPictureMode(pipParams())
}
```

Try to answer from it: *what does the player do that other screens don't?* It's in four places. *Can I delete the camera line?* Nobody
dares. And every new screen has to open this file, so every new screen can break the others.

## The command to remember

Give the job a name instead. One command puts it on the list, the other reads the list to you:

```live
make:pipe pip
list:pipes
```

Hear "this screen should also…"? Your fingers type `make:pipe`.

## What it adds

Three small pieces, and each has one purpose:

```story
The wish | What a screen can ask for. Off, until a screen asks. | val pip: Boolean = false
The job | How it's done. The only place that knows. | PipPipe.kt
The line on the list | When it's done. | PipPipe runs onLeave
```

`make:pipe` writes the wish, the line, and the job with its `if`. You write what the job does.

## How it connects

The player asks, with one word. That's [House Rules](#/architecture/override):

```kotlin title="PlayerActivity.kt"
override val screenConfig get() = super.screenConfig.copy(pip = true)
```

The list says when. Read it aloud:

```kotlin title="pipeline.kt"
PipPipe runs onLeave
```

And when the user leaves, the pipe does its job. It never asks *who are you?*, only *did you ask for this?*

```kotlin title="PipPipe.kt"
object PipPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        if (config.pip) pip(screen)
    }
}
```

What's left in `BaseActivity`? One line per moment, `flow(Moment.CREATE)`. It doesn't know any of the jobs, so it doesn't grow with
them. With ifs, every new behaviour would land in this file, tangled with the others.

## Add as many as you like

This is where it gets nice. The tenth pipe is as easy to read as the first, because each one is a line with a purpose. Here's what
every new app starts with. On the right is `pipeline.kt`, word for word:

```story
# Before the screen is made
Stay dark, or light | A camera that is always dark. | ThemeLockPipe runs beforeCreate
# When it opens
Which way it turns | A player that follows the phone. | OrientationPipe runs onCreate
Room for the keyboard | A chat, a search. | KeyboardPipe runs onCreate
Full brightness | A QR code, a ticket. | BrightnessPipe runs onCreate
Stay awake | A player, a reader. | KeepScreenOnPipe runs onCreate
No screenshots | A payment, private photos. | SecurePipe runs onCreate
How it slides in | A preview that comes from below. | TransitionPipe runs onCreate
No ad on coming back | The splash, the settings. | AppOpenAdPipe runs onCreate
# When its layout is there
Room for the system bars | Every screen, unless it says no. | InsetsPipe runs onContent
Around the camera hole | A photo on the full screen. | CutoutPipe runs onContent
# Each time the user comes back
Bars shown or hidden | A video, a game. | SystemBarsPipe runs onResume
```

You never opened a single pipe, and you know what this app's screens can do. So does the person who joins next month.

Yours go under them. Some that apps often want:

| You hear | You type |
|---|---|
| "Back should ask first, or do nothing during a payment" | `artisan make:pipe back press` |
| "Lock the account after a quiet minute" | `artisan make:pipe idle lock millis` |
| "Hide it in Recents, and block overlays" | `artisan make:pipe privacy` |

## What you win

A pipe is more files than an `if`, that's true. For one behaviour in a tiny app, the `if` wins. Then the app grows:

| Later | With ifs in BaseActivity | With pipes |
|---|---|---|
| A second screen wants it | One more `or` in the `if` | One word in that screen |
| It breaks on a new Android | Find every `if` that touches it | Open one file |
| "Which screens block screenshots?" | Search, and hope | `artisan list:pipes` |
| Two behaviours fight | Nobody knows who runs first | The order is in the list |
| Two people add one each | They edit the same method | Two new files |
| You don't need it any more | Nobody dares | `artisan purge pipe` |

You pay once, and the command pays most of it. The `if` looks free, and you pay each time somebody reads the file.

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

## A new behaviour: `artisan make:pipe` first

The command asks what kind of wish it is. There are five, and here's each one with a real job in it:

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

::: details Which moment does it need?
| Moment | When | What goes there |
|---|---|---|
| `beforeCreate` | Before `super.onCreate` | The theme, window features (no views yet) |
| `onCreate` | After `super.onCreate` | Window flags, orientation, keyboard, back handling |
| `onContent` | After each `setContentView` | Insets, the cutout, the content view |
| `onResume` | Every `onResume` | The bars, what may have changed while away |
| `onLeave` | `onUserLeaveHint` (Home, Recents) | Picture-in-picture |
| `onTouch` | Any touch or key | Idle timers |

Two moments? Say so in the line: `IdleLockMillisPipe runs onResume and onTouch`.
:::

::: details Where is it on disk?
```tree
core/platform/base/src/main/java/<app>/base/          The engine (artisan's)
├── BaseActivity.kt          One line per step: flow(Moment.CREATE) ...
├── ScreenConfig.kt          The house rules (yours)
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
:::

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

## What it affects

| You change | It also changes | Look at it with |
|---|---|---|
| What a pipe does | Every screen that set it, and no other | `artisan list:pipes` |
| The order in `pipeline.kt` | Pipes that touch the same thing, like `InsetsPipe` and `CutoutPipe` | The screen itself, on a phone with a notch |
| A line taken out of `pipeline.kt` | The setting still compiles, and does nothing any more | `artisan list:pipes` |

## From here

The pipes run at the steps of a screen's life; [Screens](#/basics/screens) shows the screen they run on. Something that
should happen *before* a screen opens isn't a pipe, it's a guard: [Navigation](#/architecture/navigation).
