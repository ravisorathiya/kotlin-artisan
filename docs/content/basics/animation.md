# Animation

::: demo
PhotoCraft's screens slide in and out with no code. The gallery grid can come in with `animateItems()`, and a one-time guide (`guide("gallery_v1")`) can point at the first photo.
:::

A small movement tells the user what just happened: the badge arrived, the PIN was wrong, the total went up. It's also the
code that gets copied from app to app, a little different every time.

`:core:foundation:anim` has those movements as one-line calls: `view.fadeIn()`, `pin.shake()`, `coins.countTo(1200)`,
`list.animateItems()`. They work on plain Views, with no Compose and no Lottie. They follow the reading direction in Arabic,
and they all obey one set of switches.

## Why not write it yourself

You can. Here's PhotoCraft's Saved badge popping in while the export counts up to 100%, the way most apps do it. By hand,
that's about 25 lines, in every screen that wants it:

```kotlin
savedBadge.alpha = 0f; savedBadge.scaleX = 0.6f; savedBadge.scaleY = 0.6f
savedBadge.animate().alpha(1f).scaleX(1f).scaleY(1f)
    .setDuration(350)
    .setInterpolator(OvershootInterpolator(1.6f))
    .withEndAction {
        // heartbeat: three more animators…
    }
    .start()
val counter = ValueAnimator.ofInt(0, 100).apply {
    duration = 1000
    addUpdateListener {
        percent.text = "${it.animatedValue}%"
    }
}
counter.start()
// onDestroy: counter.cancel(), savedBadge.animate().cancel()…
```

It works on your desk. Then a second tap starts a second animation on top of the first, and the badge jumps. Someone with
"Remove animations" turned on waits for nothing. Someone leaves halfway, and the listener touches a screen that's gone.

With artisan it's two lines:

```kotlin
savedBadge.popIn { savedBadge.heartbeat() }
percent.countTo(100) { "$it%" }
```

All of that is handled inside. A new call on a view takes over from where the old one is, so nothing jumps. With animations
off, the view lands on its end state at once, and `onEnd` still runs. Leaving the screen ends everything on it.

## The switches

How do you turn them off, or slow one down to look at it? Every call obeys one file. `SPEED` scales every duration, so `2.0f`
plays the whole app in slow motion:

```kotlin title="config/src/main/java/<app>/config/anim.kt"
object AnimConfig {
    const val ENABLED = true      // false: every animation lands on its end state at once
    const val LIST = true         // list entrances
    const val NAVIGATION = true   // screen transitions
    const val GUIDE = true        // the spotlight tour
    const val LOOPS = true        // spinners, rings, breathing buttons
    const val SPEED = 1.0f        // 2.0f = slow motion
    val LIST_STYLE = ListStyle.SLIDE_UP
}
```

## Screen transitions

You've already seen this one without writing it: every screen slides in and out through the theme. Some screens deserve
something else. A picker comes up from the bottom, a photo grows out of its thumbnail:

| Style | What it does, and where |
|---|---|
| `Screen.SLIDE` | The default: in from the end edge, the old screen steps back. Most screens. |
| `Screen.RISE` | Up from the bottom, like a sheet: pickers, editors, "new item". |
| `Screen.FADE` | A quiet change: splash to main, settings, after login. |
| `Screen.ZOOM` | Grows in place: a photo, a full-screen player. |
| `Screen.NONE` | No motion: a screen that replaces itself. |

```kotlin
startWith<EditorActivity>(Screen.RISE) { putExtra(EXTRA_ID, id) }   // open with a style
startFrom<PhotoActivity>(rowView)                                  // grow out of the tapped view
finishWith(Screen.FADE)                                            // close with a style
```

Those choose the style where the screen is opened. If a screen should always arrive the same way, whoever opens it, let
the screen say so:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    screenMotion(Screen.RISE)
}
```

## Loaders and widgets

Sometimes there's nothing to move yet, because the data isn't there. `RadarLoader` is the full-screen wait. It sweeps,
changes its caption as time passes, and its bar creeps toward 90 % until you say it's done. The Language screen uses it
while its native ad loads.

Put it last in the layout, so it covers everything:

```xml
<com.demo.photocraft.anim.loader.RadarLoader
    android:id="@+id/loader"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

```kotlin
binding.loader.show()
// ... the data arrives
binding.loader.hide(fast = true)
```

## A spotlight tour

A new user doesn't know that the round button adds a photo. A tour can point at it: the screen dims, a light falls on the
real view, and a sentence says what it does. You list the stops, and the module does the careful part. It scrolls a target
into view, and it never starts under a dialog, a sheet or an ad:

```kotlin
guide("gallery_v1") {
    step(binding.search) { title(R.string.tour_search_title); text(R.string.tour_search_text) }
    step(binding.avatar) { circle(); title(R.string.tour_profile_title); text(R.string.tour_profile_text) }
    step(binding.fab) { circle(); tapHint(); title(R.string.tour_fab_title); text(R.string.tour_fab_text) }
    onFinish { }
}.showOnce()
```

Call it in every `onResume` if you like: a tour that was seen costs one read of a setting. When the tour changes, bump its
key (`_v1` → `_v2`), and everyone sees it again.

Step options: `circle()`, `rounded(cornerDp)`, `padding(dp)`, `tapHint()`. On the guide: `onStep { i -> }`,
`onSkip { i -> }`, `onFinish { }`, `startDelay(ms)`, `show()` (always) and `dismiss()`. Its events (`guide_<key>_show`,
`_step_<n>`, `_skip`, `_done`) go to Firebase: add them to `event.md`.

## Timing: Duration and Ease

Why does one app feel calm and another nervous? Often it's 350 ms here and 300 there. So the module has five durations and
six curves, and every call uses them. Never write a raw `300` in a screen. Change a token, and the whole app follows.

| Duration | ms | For |
|---|---|---|
| `QUICK` | 150 | A press, a tiny change |
| `SHORT` | 250 | Fades, swaps, most small moves |
| `MEDIUM` | 350 | Pops, reveals, a pulse |
| `LONG` | 500 | Shakes, a count-up, bigger moves |
| `STAGGER` | 40 | The gap between list items |

| Ease | Feels like | The module uses it for |
|---|---|---|
| `STANDARD` | Settles softly | Most moves: slides, pulses, lists |
| `EMPHASIZED` | Slow start, decisive | Reveals, the tour's spotlight |
| `DECELERATE` | Arrives and slows | Things coming in: `fadeIn` |
| `ACCELERATE` | Leaves and speeds up | Things going out: every exit |
| `OVERSHOOT` | Goes past, springs back | `popIn`, `pressBounce`: playful and small |
| `LINEAR` | A machine | Shakes, spins, the typewriter |

## The API you work with

Every call above is built from the same few pieces. Learn these four, and you can read, change or add any animation:

```kotlin
// 1. Every call returns an AnimHandle
val h: AnimHandle = icon.spin()
h.isRunning      // moving, or waiting for its delay
h.stop()         // = end(): jump to the end state now, run onEnd. The way to stop a loop
h.cancel()       // freeze where it is: no end state, no onEnd
h.bindTo(this)   // end() when this screen stops or is destroyed

// 2. Every call takes the same three: duration, delay, onEnd
title.fadeIn(duration = Duration.MEDIUM, delay = Duration.STAGGER * 2) {
    subtitle.slideIn(Edge.BOTTOM)          // chain: start the next one in onEnd
}

// 3. Tokens, never numbers
Duration.QUICK / SHORT / MEDIUM / LONG / STAGGER
Ease.STANDARD / EMPHASIZED / DECELERATE / ACCELERATE / OVERSHOOT / LINEAR

// 4. Switches: one Category per package, one AnimConfig line each
Anim.setEnabled(false)                     // ENABLED
Anim.setCategory(Category.LOOP, false)     // LOOPS
Anim.setSpeed(2f)                          // SPEED: slow motion
```

And the pieces to make your own, with the same switches, clean-up and off state for free:

| Piece | What it is |
|---|---|
| `view.play(effect, Spec(...), onEnd)` | Runs any `Effect` on a view: replaces the one in its slot, settles when off, ends on detach |
| `effect(Category.VIEW, start = { }, end = { }) { view, spec -> animator }` | An `Effect` from three lambdas: start values, the end state (also the "off" state), the motion |
| `view.tween(spec) { f -> }` | Any value from 0 to 1 on the view's clock: a colour, a corner radius, a custom view's field |
| `Spec(duration, delay, ease, repeat, reverse)` | How it runs; `spec.on(animator)` puts it on an `Animator` |
| `effect.under(Category.LIST)` | The same effect, obeying another switch |

## Pick by use case

You rarely think "I need an overshoot". You think "the PIN was wrong". So start from the moment:

| The moment | Reach for |
|---|---|
| A wrong PIN, an empty required field | `field.shake(haptic = true)` + `error.fadeIn()` |
| "Save" → "Saved" | `button.pressBounce()`, then `text.swapText(getString(R.string.saved))` |
| A badge, a cart count | `badge.popIn()`, then `count.countTo(n)` and `badge.pulse()` |
| A like or a favourite | `heart.heartbeat()` (or the jelly below) |
| Loading, then a list or an empty state | `showState(loading, list, empty, state)` + `motion.replay()` |
| A feed or a settings menu arriving | `list.animateItems()` / `menu.staggerIn()` |
| Working in the background | `icon.spin()` … `h.stop()` |
| An upgrade or claim button that should be noticed | `cta.breathe().bindTo(this)` |
| A panel from the button that opened it | `panel.reveal(x, y)` |
| A sheet-like screen | `startWith<X>(Screen.RISE)` |
| A photo from its thumbnail | `startFrom<PhotoActivity>(thumb)` |
| A long first load | `RadarLoader.show()` … `hide()` |
| A new feature nobody has found | `guide("x_v1") { step(...) }.showOnce()` |
| Progress, a level, a score | `bar.animateTo(p)`, `score.countTo(n)` |

## Grow the package

The module is a starting set, not a fence. Sooner or later an app wants a jelly like-button, a stamp or a countdown. Add it
the module's way, and it gets the switches, the off state and the clean-up like everything else. How far you go depends on
how many screens need it:

1. **One screen needs it.** Write it where it's used, with `effect { }` or `tween { }`. The module doesn't change.
2. **Two screens or more.** Make it part of the module: an `Effect` and one extension in its package, with `Duration` and
   `Ease` defaults, and a row in the module's README.
3. **A new kind of motion.** Add a `Category`, a package and a line in `AnimConfig`. Or use an extension point: `LoopView` for
   a drawn loop, a `Screen` entry with 4 `res/anim` files for a transition, an `Entrance` entry for lists.

### Ideas

::: details The list
All built from the public pieces above.

**Jelly**: two scales against each other. One file, level 2, next to `pulse` in the `attention` package:

```kotlin title="core/foundation/anim/src/main/java/<app>/anim/attention/Attention.kt"
/** Squash and stretch: a like, a tap on a mascot. */
fun View.jelly(duration: Long = Duration.LONG): AnimHandle = play(Jelly, Spec(duration, ease = Ease.LINEAR))

// region 🧩 Effects
internal object Jelly : Effect {
    override val category = Category.ATTENTION
    override fun animator(view: View, spec: Spec): Animator = spec.on(
        ObjectAnimator.ofPropertyValuesHolder(
            view,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.25f, 0.85f, 1.1f, 0.95f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.75f, 1.15f, 0.9f, 1.05f, 1f),
        ),
    )
    override fun settle(view: View) { view.scaleX = 1f; view.scaleY = 1f }   // rest, and the "off" state
}
```

**Stamp**: in from big and tilted, overshoot, then a small shake. Level 1, in the screen:

```kotlin
private val Stamp = effect(
    Category.ATTENTION,
    start = { it.alpha = 0f; it.scaleX = 2.2f; it.scaleY = 2.2f },
    end = { it.alpha = 1f; it.scaleX = 1f; it.scaleY = 1f },
) { v, spec ->
    spec.on(ObjectAnimator.ofPropertyValuesHolder(v,
        PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
        PropertyValuesHolder.ofFloat(View.SCALE_X, 2.2f, 1f),
        PropertyValuesHolder.ofFloat(View.SCALE_Y, 2.2f, 1f)))
}

binding.paid.play(Stamp, Spec(Duration.MEDIUM, ease = Ease.OVERSHOOT)) { binding.paid.shake(distanceDp = 3f) }
```

**Selected chip** and **rubber band**: `tween` from where the view is now, so a second tap or a new drag never jumps:

```kotlin
fun View.scaleTo(target: Float, ease: TimeInterpolator = Ease.OVERSHOOT): AnimHandle {
    val from = scaleX
    return tween(spec = Spec(Duration.MEDIUM, ease = ease), slot = "scaleTo") { f ->
        val s = from + (target - from) * f
        scaleX = s; scaleY = s
    }
}
chips.forEach { it.scaleTo(if (it == selected) 1.12f else 1f) }

// rubber band: on ACTION_UP after a drag past the edge
val pulled = card.translationX
card.tween(spec = Spec(Duration.LONG, ease = Ease.OVERSHOOT), slot = "rubber") { f -> card.translationX = pulled * (1 - f) }
```

**Countdown** and **breathe when idle**: chains of calls the module already has:

```kotlin
fun TextView.countdown(from: Int, onDone: () -> Unit) {
    if (from == 0) return onDone()
    text = from.toString()
    popIn(fromScale = 1.8f) { postDelayed({ countdown(from - 1, onDone) }, Duration.LONG) }
}

binding.trial.postDelayed({ binding.trial.breathe(scale = 1.04f).bindTo(this) }, 1_200)
```
:::

### Let your agent add it

The module ships its own instructions (`core/foundation/anim/README.md` › "Add an animation"), and the `:ai`
workspace's bootstrap skill points agents at it. So plain words are enough:

> Add a **jelly()** attention animation to :core:foundation:anim: squash and stretch on scaleX / scaleY, Duration.LONG, Ease.LINEAR. Follow the module README's "Add an animation", add its row, and use it on the like button in FeedActivity.

It lands as an `Effect` + one extension in `attention/`, under `Category.ATTENTION` (off with `ENABLE_ANIMATIONS`), with a README row: the same shape as every animation above.

## Every call, with its defaults

::: details Every call
Every one also takes `duration`, `delay` (where it makes sense) and `onEnd`, and returns an `AnimHandle`.

| Call | Defaults | Use it for |
|---|---|---|
| `fadeIn()` / `fadeOut(gone = true)` | `Duration.SHORT`; decelerate in, accelerate out | Anything that appears or goes |
| `slideIn(Edge.BOTTOM, distanceDp = 24f)` / `slideOut(...)` | `SHORT`, `Ease.STANDARD` | Bars, snackbars, a panel from its side (START / END follow RTL) |
| `popIn(fromScale = 0.6f)` / `popOut()` | `MEDIUM`, `Ease.OVERSHOOT` | Badges, a FAB, a check mark |
| `reveal(x, y)` / `conceal(x, y)` | `MEDIUM`, `Ease.EMPHASIZED`; the centre when null | A panel from the button that opened it |
| `showAnimated(visible)` | A fade, `SHORT` | One line for `if (x) show else hide` |
| `enter(Entrance.POP)` | `SHORT` | The motion a list uses, on one view |
| `swapText(text)`, `swapImage(res)`, `crossfade(a, b)` | `SHORT` | Content that changes in place |
| `showState(loading, content, empty, state, error)` | `SHORT` | A screen with four faces |
| `pulse(scale = 1.08f, times = 1)` | `MEDIUM` | A count that changed |
| `shake(distanceDp = 8f, haptic = false)` | `LONG` | Wrong input |
| `wiggle(degrees = 6f)`, `bounce(heightDp = 10f)` | `LONG` | A bell with news, "scroll down" |
| `heartbeat(times = 1)` | `LONG + QUICK` | A like, a reward |
| `nudge(Edge.END, distanceDp = 10f, times = 2)` | `MEDIUM + QUICK` | "swipe me" |
| `spin(periodMs = 1000)`, `breathe(scale = 1.06f)`, `float(heightDp = 6f)`, `blink(minAlpha = 0.3f)` | Loops until `stop()` | Working, "notice me", alive, live |
| `pressScale(0.95f)`, `pressBounce(0.92f)`, `pressFeedback(a, b, c)` | Installed once | Every touch after |
| `countTo(to, from, format)`, `typewriter(text, perCharMs = 35)`, `ProgressBar.animateTo(p)` | `LONG * 2`, 35 ms a letter, `MEDIUM` | Numbers, a message, progress |
| `animateItems(Entrance.SLIDE_UP)` + `replay()`, `staggerIn(maxItems = 12)`, `smoothItemChanges()` | 40 ms apart, up to 14 | Lists and groups |
:::

## How it connects

```story
One file decides | What moves, how fast, or nothing at all. | config/anim.kt
A screen asks for motion | One call each. | view.fadeIn()
Screens slide in by themselves | The theme does that one. | @style/Animation.Anim.Screen
Animations off? | Everything jumps to its end, and your code stays the same. | AnimConfig.ENABLED = false
```

There's nothing to wire by hand: `make:app` adds the module, and `Anim` reads `config/anim.kt` itself. To find where a call
lives, look for its kind:

| Package | What's in it |
|---|---|
| `anim` | `Anim` (the switches), `Duration`, `Ease`, `Category` |
| `anim.view` | Enter / exit, `reveal`, `showAnimated`, `enter(Entrance)`, `swapText`, `swapImage`, `crossfade`, `showState` |
| `anim.attention` | `pulse`, `shake`, `wiggle`, `bounce`, `heartbeat`, `nudge` |
| `anim.loop` | `spin`, `breathe`, `float`, `blink` |
| `anim.touch` | `pressScale`, `pressBounce`, `pressFeedback`, `clearPress` |
| `anim.value` | `countTo`, `typewriter`, `ProgressBar.animateTo` |
| `anim.list` | `animateItems` (+ `replay`), `smoothItemChanges`, `staggerIn` |
| `anim.nav` | `Screen`, `startWith`, `startFrom`, `screenMotion`, `finishWith` |
| `anim.loader` / `anim.widget` | `RadarLoader`, `RadarView`, `PulseRingView`, `LoopView` |
| `anim.guide` | `guide { step(...) }`, `GuideStyle` |
| `anim.engine` | `play`, `tween`, `effect`, `Effect`, `Spec`, `AnimHandle` |

## Configure

Turning a switch off never breaks a screen. This is what each one leaves you with:

| `AnimConfig` | Off means |
|---|---|
| `AnimConfig.ENABLED` | No motion anywhere |
| `AnimConfig.LIST` | Lists and groups just appear |
| `AnimConfig.NAVIGATION` | `startWith` / `screenMotion` / `finishWith` use the system default |
| `AnimConfig.GUIDE` | The tour still shows, without motion |
| `AnimConfig.LOOPS` | Loops and widgets stand still |
| `AnimConfig.SPEED` | `1.0f` as designed, `2.0f` slow motion (to check one), `0.5f` twice as fast |

Developer options › "Remove animations" always wins. The guide's look: `Bootstrap.setAnim { setGuideStyle { ctx -> GuideStyle(...) } }`
in `boot/AppBoot.kt`. The module's colours, guide texts (12 languages) and `res/anim` transitions are defaults: redefine an
`anim_*` name in the app to change one.

## Rules

- **Off always lands on the end state.** A switched-off call sets the final values at once and still runs `onEnd`.
- **No stacking.** A new animation on a view replaces the running one from where it is: no jump.
- **Nothing outlives its view.** Leaving the window ends every animation on it; `bindTo(this)` stops a loop with the screen.
- Never `view.animate()` or `ObjectAnimator` in a screen: build it inside an `effect { }` so the switches and the
  clean-up apply.
- `animateItems()` once per list. After a reload, call `replay()`.
- Durations and curves come from `Duration` and `Ease`, never a number.

## From here

Every duration and switch here lives in `config/anim.kt`, one file of [the config folder](#/architecture/configuration).
The transition between two screens is a line of the screen's [House Rules](#/architecture/override), and the colours that move come
from the [Theme](#/basics/theme).
