# Skill: Screen behaviours through the Screen Pipeline (ScreenConfig, pipes, make:pipe)

Use it whenever a screen should behave differently from the others at the Activity or window level: orientation,
window flags, the bars, insets, Back, picture-in-picture, privacy, brightness, an idle timeout, anything set in
`onCreate`, `onResume` or on the window. The rule: **a screen behaviour is a pipe, and a new pipe starts with
`artisan make:pipe`**. You never write an `if` in `BaseActivity`, and never `if (this is SomeScreen)` anywhere.

The two sources of truth, always read them instead of guessing:

- `core/platform/pipeline/.../pipeline/pipeline.kt`: the timetable, which pipe runs when, in order.
- `artisan list:pipes`: every pipe, when it runs, its `ScreenConfig` setting and the screens that set it.

This skill deliberately doesn't list the app's pipes, because a list here would go stale. Run the command.

## 1. The shape

```
core/platform/base/.../base/            the engine (artisan's)
├── BaseActivity.kt          flow(Moment.X) at each step; never edited for a behaviour
├── ScreenConfig.kt          the settings, one line each, no comments (the app's file)
└── screen/
    ├── ScreenPipe.kt        interface ScreenPipe { fun handle(screen, config) }
    └── ScreenPipeline.kt    the words: pipeline { }, runs, and, the moments

core/platform/pipeline/.../pipeline/    the behaviours (:core:platform:pipeline)
├── pipeline.kt              the timetable: `KeepScreenOnPipe runs onCreate` (the app's file)
├── Window.kt                the shared verbs: keepScreenOn(), turn(...), blockScreenshots()...
├── PipelineInitializer.kt   installs the timetable at start-up: nothing to call
└── pipes/<X>Pipe.kt         one `object XPipe : ScreenPipe` each
```

A pipe says what (`override fun handle(screen, config)`), the timetable says when. A pipe at two moments: `IdleLockPipe runs onResume and onTouch`.

A screen uses settings in one line: `override val screenConfig get() = super.screenConfig.copy(keepScreenOn = true)`.
That's the Override. The pipe that reads the setting does the work.

## 2. Decide: is it a pipe?

| What you're adding | Where it goes |
|---|---|
| How the Activity or window behaves, and a screen may differ (flags, orientation, bars, Back, PiP, privacy) | **a pipe**: `artisan make:pipe` |
| The same for every screen, switchable for the app | a pipe whose default is "on", or a switch in `config/*.kt` that the pipe reads |
| Data, loading, logic | the ViewModel (feature skill), never a pipe |
| A view inside one layout | the layout / the screen's `onCreate`, never a pipe |
| One screen, never reused, one or two lines | that screen's `onCreate` after `super`; it becomes a pipe the day a second screen wants it |

If you're unsure, it's a pipe. A pipe costs one small file, and an `if` in a base class costs every later change.

## 3. Find before you add

1. Run `artisan list:pipes`.
2. Already there? Set it: `super.screenConfig.copy(<setting> = ...)`. Done.
3. Close to one (same concern, another variant)? Add a value to that setting's enum in `ScreenConfig.kt` and a
   branch to its pipe. Don't make a second pipe for the same concern.
4. Not there: step 4.

## 4. Add: `artisan make:pipe <name>`

Pick the kind from what screens will say:

| A screen says | Kind | Example | Written for you |
|---|---|---|---|
| "do it" / "don't" | `on-off` | `copy(pip = true)` | `val pip: Boolean = false` and `if (config.pip) pip(screen)` |
| "this one of these" | `one-of` | `copy(backPress = BackPress.BLOCK)` | the enum (first value = default) and a `when` with every branch |
| "these several" | `several` | `copy(privacy = setOf(Privacy.NO_SCREENSHOTS))` | the enum, a `Set` (empty = default) and one `if (X in ...)` per value |
| "this much" | `value` | `copy(idleLockMillis = 60_000)` | `val idleLockMillis: Long? = null` (null = off) and `config.idleLockMillis?.let { idleLockMillis(screen, it) }` |
| "use this bundle" | `none` | `copy(pipes = pipeline { FullScreenVideoPipe runs onCreate })` | the pipe only, no timetable line: screens opt in |

Pick the moment (`--when`, comma separated for more) from when it must happen:

| Moment | When | Safe to do there |
|---|---|---|
| `beforeCreate` | before `super.onCreate` | the theme (`delegate.localNightMode`), window features. No views. |
| `onCreate` | after `super.onCreate` | window flags, orientation, soft input, `onBackPressedDispatcher` callbacks |
| `onContent` | after each `setContentView` | insets, the cutout, anything that needs the root view. Runs again on every setContentView. |
| `onResume` | every `onResume` | the bars, anything the user may have changed while away |
| `onLeave` | `onUserLeaveHint` | picture-in-picture |
| `onTouch` | `onUserInteraction` | restart idle timers |

```sh
artisan make:pipe back press --kind one-of --values DEFAULT,CONFIRM_EXIT,BLOCK --when onCreate --doc "what Back does"
```

Then fill only the marked branches in `pipeline/pipes/<X>Pipe.kt`, and set the setting on the screens that need it.
Without flags it asks each question. When `make:pipe` can't run (no base module), do the same three steps by hand,
in this order: the field in `ScreenConfig` above `// artisan make:pipe adds a setting here`, the pipe file
(`object XPipe : ScreenPipe` in `pipeline/pipes/`), its line `XPipe runs onCreate` above
`// artisan make:pipe adds a pipe here` in `pipeline.kt`.

## 5. The rules (they're what lets this grow to a hundred pipes)

1. A pipe is an `object XPipe : ScreenPipe` with one method, `override fun handle(screen: BaseActivity, config: ScreenConfig)`.
   It reads `config` and works on `screen`: `if (config.keepScreenOn) screen.keepScreenOn()`. It never checks `this is X`
   or a screen's name. A pipe used by one feature's screens only can live in that feature, same shape.
2. At its default, a pipe does nothing. So a new pipe can never change a screen that doesn't set it.
3. One concern per pipe. Two settings that always go together are one setting with an enum.
4. A pipe is an `object` shared by every screen: no fields that hold a screen or its state. Per-screen state lives on
   the screen (a property on `BaseActivity`, a `ViewModel`, a `lifecycle` observer started from the pipe).
5. API-level checks (`Build.VERSION.SDK_INT`) go inside the pipe, never in screens.
6. Order matters only where two pipes touch the same thing. Put the later one's line after it in `pipeline.kt`
   and say why in a comment (as `CutoutPipe` after `InsetsPipe`).
7. Listeners and callbacks a pipe adds are tied to the screen's lifecycle (`addCallback(screen) { }`,
   `screen.lifecycle`), so nothing leaks when it closes.
8. It reads like a sentence. The timetable says when (`PipPipe runs onLeave`); `handle` says what, one line per case: `if (config.keepScreenOn) screen.keepScreenOn()`,
   `BackPress.BLOCK -> blockScreen(screen)`. The how goes in a named verb: a private `fun verb(screen: BaseActivity)` in the pipe's file,
   or one of the shared verbs in `pipeline/Window.kt` (`keepScreenOn()`, `blockScreenshots()`, `turn(...)`,
   `shineAtFullBrightness()`, `skipAppOpenAds()`). make:pipe writes it this way: fill in the verbs.
9. `ScreenConfig.kt` and `pipeline.kt` belong to the app: edit them freely, and keep them plain: no comment per
   field, the names say it. Android Studio's own format: Ctrl+Alt+L changes nothing (no lined-up columns, lines of 100
   at most). The built-in pipes are artisan's
   (`// artisan:managed`): change one only when you mean it, and artisan then leaves it alone.

## 6. Prove it

- `./gradlew :core:platform:base:compileDebugKotlin`, then the app.
- Open one screen that sets it and one that doesn't: the second must behave exactly as before (rule 2).
  `artisan app:shot` for each; `app:rotate`, `app:dark on` when the pipe touches orientation or the theme.
- `artisan list:pipes`: the pipe shows when it runs, its setting, and the screen you set it on.

## 7. Remove

`artisan purge pipe <name>`: its file, its line, and the setting `make:pipe` wrote. The build then fails on every
`copy(<setting> = ...)` left in a screen: take those out. A built-in behaviour the app never uses: delete its line in
`pipeline.kt` and its file.

## Gotchas

- Don't set `requestedOrientation`, window flags, `enableEdgeToEdge` or `screenMotion` in a screen: there's a setting.
- `beforeCreate` has no views and no window content; `onContent` can run more than once per screen.
- A `none` pipe has no timetable line: only the screens that write `copy(pipes = pipeline { X runs onCreate })` run
  it, after the app's.
- A screen's `screenConfig` is read with `get()`; don't store it in a field (an initialiser runs after `onCreate`).
- `ViewModelConfig` has no pipeline yet (three settings); keep its settings read in `BaseViewModel`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."` |
| Commands | `artisan list:pipes`, `artisan make:pipe` |
| Prove it | `artisan list:pipes` shows the screen beside its pipe |
| Next to it | [feature.md](feature.md) |
