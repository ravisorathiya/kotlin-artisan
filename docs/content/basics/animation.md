# Animation

::: demo
PhotoCraft's screens slide in and out with no code. The gallery grid can come in with `animateItems()`, and a one-time guide (`guide("gallery_v1")`) can point at the first photo.
:::

`:core:foundation:anim` is every animation an app needs, as one-line calls: `view.fadeIn()`, `pin.shake()`,
`coins.countTo(1200)`, `list.animateItems()`, `startWith<X>(Screen.RISE)`, a loader and a spotlight tour. View-based
(no Compose, no Lottie), AndroidX only, RTL-aware, and every call obeys one set of switches. Write the motion once, in
the module, and stop writing it again in every app.

## Why not write it yourself

You can. Here is PhotoCraft's Saved badge popping in and the export counting up to 100%, by hand, the way most apps do it:

**By hand, in every screen** (about 25 lines):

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

- a second tap stacks a second animation: it jumps
- "Remove animations" on: still waits, or never lands
- leave the screen mid-way: a leak, or a crash in the listener
- 350 here, 300 there: the app feels uneven

**With artisan** (2 lines):

```kotlin
savedBadge.popIn { savedBadge.heartbeat() }
percent.countTo(100) { "$it%" }
```

- a new call on a view replaces the running one from where it is
- off (a switch, or the system setting) lands on the end state at once, and `onEnd` still runs
- leaving the window ends every animation on it
- every duration and curve comes from `Duration` and `Ease`: the whole app moves alike
- RTL, haptics and Firebase events already handled

## The switches

Every call obeys `config/anim.kt`. `SPEED` scales every duration (`2.0f` is slow motion, good for checking one), and
`ENABLED = false` lands everything on its end state at once: nothing is lost, nothing waits, and `onEnd` still runs.

```kotlin title="core/foundation/config/src/main/java/<app>/config/anim.kt"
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

Every screen slides in and out through the theme (`Screen.SLIDE`) without a line of code. Pick another one where a
screen needs it.

| Style | What it does, and where |
|---|---|
| `Screen.SLIDE` | the default: in from the end edge, the old screen steps back. Most screens. |
| `Screen.RISE` | up from the bottom, like a sheet: pickers, editors, "new item". |
| `Screen.FADE` | a quiet change: splash to main, settings, after login. |
| `Screen.ZOOM` | grows in place: a photo, a full-screen player. |
| `Screen.NONE` | no motion: a screen that replaces itself. |

```kotlin
startWith<EditorActivity>(Screen.RISE) { putExtra(EXTRA_ID, id) }   // open with a style
startFrom<PhotoActivity>(rowView)                                  // grow out of the tapped view
finishWith(Screen.FADE)                                            // close with a style

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    screenMotion(Screen.RISE)    // this screen always opens and closes this way, whoever starts it
}
```

## Loaders and widgets

`RadarLoader` is the full-screen wait: drop it in as the last child, `show()` while you load, `hide()` when it's
there. It opens with a circle, sweeps, changes its caption as time passes, and its bar creeps toward 90 % until
`hide()` fills it. The Language screen uses it while its native ad loads.


```xml
<!-- last child of the screen's root, so it covers everything -->
<com.demo.photocraft.anim.loader.RadarLoader
    android:id="@+id/loader"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

```kotlin
binding.loader.show()
viewModel.ready.observe(this) { binding.loader.hide(fast = true) }
```

## A spotlight tour

A first-run tour that points at real views: a rectangle or a circle, a title and text, an optional tap hint. It never
starts on a paused screen or under a dialog, sheet or ad, scrolls a target into view, and ends with the screen.


```kotlin
guide("gallery_v1") {
    step(binding.search) { title(R.string.tour_search_title); text(R.string.tour_search_text) }
    step(binding.avatar) { circle(); title(R.string.tour_profile_title); text(R.string.tour_profile_text) }
    step(binding.fab) { circle(); tapHint(); title(R.string.tour_fab_title); text(R.string.tour_fab_text) }
    onFinish { }
}.showOnce()                       // safe in every onResume: a seen tour costs one prefs read
```

Step options: `circle()`, `rounded(cornerDp)`, `padding(dp)`, `tapHint()`. On the guide: `onStep { i -> }`,
`onSkip { i -> }`, `onFinish { }`, `startDelay(ms)`, `show()` (always) and `dismiss()`. Bump the key (`_v1` →
`_v2`) to show a changed tour to everyone again. Its events (`guide_<key>_show`, `_step_<n>`, `_skip`, `_done`) go
to Firebase: add them to `event.md`.

## Timing: Duration and Ease

The whole app moves on five durations and six curves. Never a raw `300` or a new interpolator in a screen: change a
token and every screen follows.

| Duration | ms | For |
|---|---|---|
| `QUICK` | 150 | a press, a tiny change |
| `SHORT` | 250 | fades, swaps, most small moves |
| `MEDIUM` | 350 | pops, reveals, a pulse |
| `LONG` | 500 | shakes, a count-up, bigger moves |
| `STAGGER` | 40 | the gap between list items |

| Ease | Feels like | The module uses it for |
|---|---|---|
| `STANDARD` | settles softly | most moves: slides, pulses, lists |
| `EMPHASIZED` | slow start, decisive | reveals, the tour's spotlight |
| `DECELERATE` | arrives and slows | things coming in: `fadeIn` |
| `ACCELERATE` | leaves and speeds up | things going out: every exit |
| `OVERSHOOT` | goes past, springs back | `popIn`, `pressBounce`: playful and small |
| `LINEAR` | a machine | shakes, spins, the typewriter |

## The API you work with

Every call above is built from the same few pieces. Learn these and you can read, change or add any animation.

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
| `view.play(effect, Spec(...), onEnd)` | runs any `Effect` on a view: replaces the one in its slot, settles when off, ends on detach |
| `effect(Category.VIEW, start = { }, end = { }) { view, spec -> animator }` | an `Effect` from three lambdas: start values, the end state (also the "off" state), the motion |
| `view.tween(spec) { f -> }` | any value from 0 to 1 on the view's clock: a colour, a corner radius, a custom view's field |
| `Spec(duration, delay, ease, repeat, reverse)` | how it runs; `spec.on(animator)` puts it on an `Animator` |
| `effect.under(Category.LIST)` | the same effect, obeying another switch |

## Pick by use case

| The moment | Reach for |
|---|---|
| a wrong PIN, an empty required field | `field.shake(haptic = true)` + `error.fadeIn()` |
| "Save" → "Saved" | `button.pressBounce()`, then `text.swapText(getString(R.string.saved))` |
| a badge, a cart count | `badge.popIn()`, then `count.countTo(n)` and `badge.pulse()` |
| a like or a favourite | `heart.heartbeat()` (or the jelly below) |
| loading, then a list or an empty state | `showState(loading, list, empty, state)` + `motion.replay()` |
| a feed or a settings menu arriving | `list.animateItems()` / `menu.staggerIn()` |
| working in the background | `icon.spin()` … `h.stop()` |
| an upgrade or claim button that should be noticed | `cta.breathe().bindTo(this)` |
| a panel from the button that opened it | `panel.reveal(x, y)` |
| a sheet-like screen | `startWith<X>(Screen.RISE)` |
| a photo from its thumbnail | `startFrom<PhotoActivity>(thumb)` |
| a long first load | `RadarLoader.show()` … `hide()` |
| a new feature nobody has found | `guide("x_v1") { step(...) }.showOnce()` |
| progress, a level, a score | `bar.animateTo(p)`, `score.countTo(n)` |

## Grow the package

The module is a starting set, not a fence. Each app asks for something new: a jelly like-button, a stamp, a
countdown. Add it once, the module's way, and it gets the switches, the off state, the clean-up and the timing tokens
like everything else. Then the next app gets it too. You, or your agent, pick the level:

1. **One screen needs it**: Write it where it's used, with `effect { }` or `tween { }`. No module change. a one-off celebration, a custom view's own value.
2. **Two screens or more**: Make it a module entry: an `Effect` and one extension in its package, with `Duration` / `Ease` defaults. `view.jelly()`, `view.stamp()`, a row in the module README.
3. **A new kind of motion**: A new `Category` + package + `AnimConfig` line, or one of the module's extension points: a drawn loop: extend `LoopView`, draw one frame for `phase`, a screen transition: a `Screen` entry + 4 `res/anim` files, a list entrance: an `Entrance` entry.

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
workspace's bootstrap skill points agents at it. So a request in plain words is enough:

> Add a **jelly()** attention animation to :core:foundation:anim: squash and stretch on scaleX / scaleY, Duration.LONG, Ease.LINEAR. Follow the module README's "Add an animation", add its row, and use it on the like button in FeedActivity.

It lands as an `Effect` + one extension in `attention/`, under `Category.ATTENTION` (off with `ENABLE_ANIMATIONS`), with a README row: the same shape as every animation above.

## Every call, with its defaults

::: details Every call
The same calls as the Studio, as a table to scan. Every one also takes `duration`, `delay` (where it makes sense) and
`onEnd`, and returns an `AnimHandle`.

| Call | Defaults | Use it for |
|---|---|---|
| `fadeIn()` / `fadeOut(gone = true)` | `Duration.SHORT`; decelerate in, accelerate out | anything that appears or goes |
| `slideIn(Edge.BOTTOM, distanceDp = 24f)` / `slideOut(...)` | `SHORT`, `Ease.STANDARD` | bars, snackbars, a panel from its side (START / END follow RTL) |
| `popIn(fromScale = 0.6f)` / `popOut()` | `MEDIUM`, `Ease.OVERSHOOT` | badges, a FAB, a check mark |
| `reveal(x, y)` / `conceal(x, y)` | `MEDIUM`, `Ease.EMPHASIZED`; the centre when null | a panel from the button that opened it |
| `showAnimated(visible)` | a fade, `SHORT` | one line for `if (x) show else hide` |
| `enter(Entrance.POP)` | `SHORT` | the motion a list uses, on one view |
| `swapText(text)`, `swapImage(res)`, `crossfade(a, b)` | `SHORT` | content that changes in place |
| `showState(loading, content, empty, state, error)` | `SHORT` | a screen with four faces |
| `pulse(scale = 1.08f, times = 1)` | `MEDIUM` | a count that changed |
| `shake(distanceDp = 8f, haptic = false)` | `LONG` | wrong input |
| `wiggle(degrees = 6f)`, `bounce(heightDp = 10f)` | `LONG` | a bell with news, "scroll down" |
| `heartbeat(times = 1)` | `LONG + QUICK` | a like, a reward |
| `nudge(Edge.END, distanceDp = 10f, times = 2)` | `MEDIUM + QUICK` | "swipe me" |
| `spin(periodMs = 1000)`, `breathe(scale = 1.06f)`, `float(heightDp = 6f)`, `blink(minAlpha = 0.3f)` | loops until `stop()` | working, "notice me", alive, live |
| `pressScale(0.95f)`, `pressBounce(0.92f)`, `pressFeedback(a, b, c)` | installed once | every touch after |
| `countTo(to, from, format)`, `typewriter(text, perCharMs = 35)`, `ProgressBar.animateTo(p)` | `LONG * 2`, 35 ms a letter, `MEDIUM` | numbers, a message, progress |
| `animateItems(Entrance.SLIDE_UP)` + `replay()`, `staggerIn(maxItems = 12)`, `smoothItemChanges()` | 40 ms apart, up to 14 | lists and groups |
:::

## How it connects

```flow
config/anim.kt (AnimConfig) --read at start--> Anim // Anim.setEnabled / setCategory / setSpeed change it at run time
  --> setEvents { firebaseEvent } | setLogger { logging }
theme --android:windowAnimationStyle--> @style/Animation.Anim.Screen --> "every screen slides in and out"
screens --import <app>.anim.*--> "one call each; off = the end state at once"
```

Nothing to wire by hand: `make:app` adds the module, `Anim` reads `config/anim.kt` itself.

| Package | What's in it |
|---|---|
| `anim` | `Anim` (the switches), `Duration`, `Ease`, `Category` |
| `anim.view` | enter / exit, `reveal`, `showAnimated`, `enter(Entrance)`, `swapText`, `swapImage`, `crossfade`, `showState` |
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

| `AnimConfig` | Off means |
|---|---|
| `AnimConfig.ENABLED` | no motion anywhere |
| `AnimConfig.LIST` | lists and groups just appear |
| `AnimConfig.NAVIGATION` | `startWith` / `screenMotion` / `finishWith` use the system default |
| `AnimConfig.GUIDE` | the tour still shows, without motion |
| `AnimConfig.LOOPS` | loops and widgets stand still |
| `AnimConfig.SPEED` | `1.0f` as designed, `2.0f` slow motion (to check one), `0.5f` twice as fast |

Developer options › "Remove animations" always wins. The guide's look: `Bootstrap.setAnim { setGuideStyle { ctx -> GuideStyle(...) } }`
in `App.kt`. The module's colours, guide texts (12 languages) and `res/anim` transitions are defaults: redefine an
`anim_*` name in the app to change one.

## Rules

- **Off always lands on the end state.** A switched-off call sets the final values at once and still runs `onEnd`.
- **No stacking.** A new animation on a view replaces the running one from where it is: no jump.
- **Nothing outlives its view.** Leaving the window ends every animation on it; `bindTo(this)` stops a loop with the screen.
- Never `view.animate()` or `ObjectAnimator` in a screen: build it inside an `effect { }` so the switches and the
  clean-up apply.
- `animateItems()` once per list. After a reload, call `replay()`.
- Durations and curves come from `Duration` and `Ease`, never a number.
