# Animation

`:core:foundation:anim` is every animation in the app behind one-line calls: `view.fadeIn()`, `pin.shake()`,
`cta.pressBounce()`, `coins.countTo(1200)`, `list.animateItems()`, `finishWith(Screen.FADE)`, and a spotlight tour.
It's View-based (no Compose, no Lottie), uses AndroidX only, and handles RTL.

## How it connects

```text
AppSwitches (✨ Animations) ──▶ Bootstrap.init ── Anim.setEnabled / setCategory / setSpeed
                                                 └ setEvents { firebaseEvent } · setLogger { logging }
theme ── android:windowAnimationStyle = @style/Animation.Anim.Screen ──▶ every screen slides in and out
screens ── import <app>.anim.* ──▶ one call each; off = the end state at once
```

Nothing to wire by hand: it comes through bootstrap, and Bootstrap sets it up from `AppSwitches`.

## Use it

| You want | Write | Package |
|---|---|---|
| show / hide with motion | `view.fadeIn()`, `view.fadeOut()`, `view.showAnimated(visible)` | `anim.view` |
| slide / pop / reveal | `slideIn(Edge.BOTTOM)`, `slideOut(Edge.END)`, `popIn()`, `reveal()` | `anim.view` |
| one thing becomes another | `text.swapText("…")`, `image.swapImage(R.drawable.x)`, `showState(loading, content, empty, State.EMPTY)` | `anim.view` |
| "look here" / wrong input | `view.pulse()`, `view.shake(haptic = true)`, `wiggle()`, `bounce()`, `heartbeat()`, `nudge(Edge.END)` | `anim.attention` |
| a loop | `val h = icon.spin()` … `h.stop()`, `art.breathe().bindTo(this)`, `float()`, `blink()` | `anim.loop` |
| press feedback | `cta.pressBounce()`, `pressFeedback(a, b, c)` | `anim.touch` |
| a number, text or progress that runs up | `coins.countTo(1200) { "%,d".format(it) }`, `typewriter("…")`, `bar.animateTo(80)` | `anim.value` |
| a list that arrives | `binding.list.animateItems()` once after the adapter, `motion.replay()` on reload | `anim.list` |
| a group's children one by one | `binding.menu.staggerIn()` | `anim.list` |
| a screen's own transition | `screenMotion(Screen.RISE)` in `onCreate` | `anim.nav` |
| open / close with a style | `startWith<X>(Screen.FADE) { putExtra(K, v) }`, `startFrom<X>(rowView)`, `finishWith(Screen.FADE)` | `anim.nav` |
| a full-screen wait | `<…anim.loader.RadarLoader />` as the last child, `show()`, `hide(fast = true)` | `anim.loader` |
| radar / pulse widgets | `<…anim.widget.RadarView />`, `PulseRingView` | `anim.widget` |
| the app's timing | `Duration.SHORT`, `Ease.EMPHASIZED` (never a raw 300 or interpolator) | `anim` |

The Language screen uses `RadarLoader` while its native loads, and the theme switch crossfades with `Duration` and
`Ease`: both are live examples.

## A spotlight tour

```kotlin
guide("home_v1") {
    step(binding.search) { title(R.string.tour_search_title); text(R.string.tour_search_text) }
    step(binding.fab) { circle(); tapHint(); title(R.string.tour_fab_title) }
    onFinish { }
}.showOnce()                       // safe in every onResume: a seen tour costs one prefs read
```

It never starts on a paused screen or under a dialog, sheet or ad. It scrolls a target into view and ends with the
screen. Bump the key (`_v1` → `_v2`) to show a changed tour to everyone again. Its events
(`guide_<key>_show`, `_step_<n>`, `_skip`, `_done`) go to Firebase: add them to `event.md`.

## Configure

| `AppSwitches` | Off means |
|---|---|
| `ENABLE_ANIMATIONS` | no motion anywhere |
| `ANIM_LIST` | lists and groups just appear |
| `ANIM_NAVIGATION` | `startWith` / `screenMotion` / `finishWith` use the system default |
| `ANIM_GUIDE` | the tour still shows, without motion |
| `ANIM_LOOPS` | loops and widgets stand still |
| `ANIM_SPEED` | `1.0f` as designed, `2.0f` slow motion (to check one), `0.5f` twice as fast |

Developer options › "Remove animations" always wins. The guide's look: `Bootstrap.setAnim { setGuideStyle { ctx -> GuideStyle(...) } }`
in `App.kt`. The module's colours, guide texts (12 languages) and `res/anim` transitions are defaults: redefine an
`anim_*` name in the app to change one.

## Rules

- **Off always lands on the end state.** A switched-off call sets the final values at once and still runs `onEnd`.
- **No stacking.** A new animation on a view replaces the running one from where it is: no jump.
- **Nothing outlives its view.** Leaving the window ends every animation on it; `bindTo(this)` stops a loop with the screen.
- Never `view.animate()` or `ObjectAnimator` in a screen: the switches and the clean-up only apply through the module.
- `animateItems()` once per list. After a reload, call `replay()`.

A new animation is one `Effect` plus one extension in its package. The module's `README.md` shows how.
