# Animation

`:core:foundation:anim` is every animation an app needs, behind one-line calls: `view.fadeIn()`, `pin.shake()`,
`cta.pressBounce()`, `coins.countTo(1200)`, `list.animateItems()`, `finishWith(Screen.FADE)`, a spotlight tour, and
a loader. It's View-based (no Compose, no Lottie), uses AndroidX only, handles RTL, and every call obeys one set of
switches. Write the motion once, in the module, and stop writing it again in every app.

Everything on this page is live: tap a tile to play it. The demos use the module's own durations, curves and
keyframes, so what you see is what your app does.

<div class="ad ad-hero not-prose">
<div class="ad-hero-phone">
<div class="ad-hero-top"><div class="ad-obj round ad-coin">★</div><div><div class="ad-coins">0</div><small>coins this week</small></div></div>
<div class="ad-hero-track"><div class="ad-hero-fill"></div></div>
<div class="ad-perks"><div>Daily streak</div><div>Level 4 unlocked</div><div>No ads today</div></div>
<div class="ad-claim">Claim reward</div>
</div>
<div class="ad-hero-code">
<div class="ln"><span class="n">binding</span>.coin.<span class="f">popIn</span> { binding.coin.<span class="f">heartbeat</span>() }</div>
<div class="ln"><span class="n">binding</span>.coins.<span class="f">countTo</span>(<span class="s">1200</span>) { <span class="s">"%,d"</span>.format(it) }</div>
<div class="ln"><span class="n">binding</span>.level.<span class="f">animateTo</span>(<span class="s">80</span>)</div>
<div class="ln"><span class="n">binding</span>.perks.<span class="f">staggerIn</span>()</div>
<div class="ln"><span class="n">binding</span>.claim.<span class="f">breathe</span>().<span class="f">bindTo</span>(<span class="k">this</span>)</div>
<div class="ln c">// off, slow, fast: one switch in AppSwitches</div>
</div>
<div class="ad-hero-actions"><small>Five lines, one scene. No animator, no listener, no clean-up.</small><button class="ad-btn primary" data-fx="hero">▶ Replay</button></div>
</div>

## Why not write it yourself

You can. Here is the coin above, by hand, the way most apps do it:

<div class="ad ad-vs not-prose">
<div class="bad"><h4>By hand, in every screen <span>~25 lines</span></h4>
<pre>coin.alpha = 0f; coin.scaleX = 0.6f; coin.scaleY = 0.6f
coin.animate().alpha(1f).scaleX(1f).scaleY(1f)
    .setDuration(350)
    .setInterpolator(OvershootInterpolator(1.6f))
    .withEndAction {
        // heartbeat: three more animators…
    }
    .start()
val counter = ValueAnimator.ofInt(0, 1200).apply {
    duration = 1000
    addUpdateListener {
        coins.text = "%,d".format(it.animatedValue as Int)
    }
}
counter.start()
// onDestroy: counter.cancel(), coin.animate().cancel()…</pre>
<ul><li>a second tap stacks a second animation: it jumps</li><li>"Remove animations" on: still waits, or never lands</li><li>leave the screen mid-way: a leak, or a crash in the listener</li><li>350 here, 300 there: the app feels uneven</li></ul></div>
<div class="good"><h4>With artisan <span>2 lines</span></h4>
<pre>coin.popIn { coin.heartbeat() }
coins.countTo(1200) { "%,d".format(it) }</pre>
<ul><li>a new call on a view replaces the running one from where it is</li><li>off (a switch, or the system setting) lands on the end state at once, and <code>onEnd</code> still runs</li><li>leaving the window ends every animation on it</li><li>every duration and curve comes from <code>Duration</code> and <code>Ease</code>: the whole app moves alike</li><li>RTL, haptics and Firebase events already handled</li></ul></div>
</div>

## Try the switches

The bar stays at the top while you scroll. It does what `AppSwitches` does in the app: `ANIM_SPEED` scales every
duration (`2.0f` is slow motion, good for checking one), and `ENABLE_ANIMATIONS = false` puts everything on its end
state at once. Turn it off and tap a few tiles: nothing is lost, nothing waits.

<div class="ad not-prose">
<div class="ad-bar" role="group" aria-label="Animation switches">
<b>ANIM_SPEED</b>
<span class="seg"><button class="ad-btn" data-speed="0.5">0.5f</button><button class="ad-btn is-on" data-speed="1">1.0f</button><button class="ad-btn" data-speed="2">2.0f</button><button class="ad-btn" data-speed="4">4.0f</button></span>
<button class="ad-switch" data-off aria-pressed="false"><i></i>ENABLE_ANIMATIONS = false</button>
</div>
</div>

## Enter and exit

Show and hide with motion. Every one has `duration`, `delay` and `onEnd`; exits take `gone = true` (the view ends
`GONE`, or `INVISIBLE` with `false`).

<div class="ad not-prose">
<div class="ad-grid">
<div class="ad-tile" role="button" tabindex="0" data-fx="fadeIn"><div class="ad-stage"><div class="ad-obj">A</div></div><div class="ad-call"><code>fadeIn()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="fadeOut"><div class="ad-stage"><div class="ad-obj">A</div></div><div class="ad-call"><code>fadeOut()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="popIn"><div class="ad-stage"><div class="ad-obj round">+</div></div><div class="ad-call"><code>popIn()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="popOut"><div class="ad-stage"><div class="ad-obj round">+</div></div><div class="ad-call"><code>popOut()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="slideIn-BOTTOM"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>slideIn(Edge.BOTTOM)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="slideIn-TOP"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>slideIn(Edge.TOP)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="slideIn-START"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>slideIn(Edge.START)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="slideOut-END"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>slideOut(Edge.END)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="reveal"><div class="ad-stage"><div class="ad-obj card" style="width:9rem;height:5rem">Tap anywhere</div></div><div class="ad-call"><code>reveal(x, y)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="conceal"><div class="ad-stage"><div class="ad-obj card" style="width:9rem;height:5rem">Tap anywhere</div></div><div class="ad-call"><code>conceal(x, y)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="showAnimated"><div class="ad-stage"><div class="ad-obj" data-visible="true">!</div></div><div class="ad-call"><code>view.showAnimated(false)</code></div></div>
</div>
<p class="ad-note"><b>showAnimated</b>: tap twice fast. The second call starts from where the first one is: no jump. That's "no stacking", for every call in the module.</p>
</div>

`Entrance` is the same five motions as a value, for one call that picks: `view.enter(Entrance.POP)`, and the lists
below take one too.

<div class="ad not-prose">
<div class="ad-grid">
<div class="ad-tile" role="button" tabindex="0" data-fx="enter-FADE"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>Entrance.FADE</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="enter-SLIDE_UP"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>Entrance.SLIDE_UP</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="enter-SLIDE_START"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>Entrance.SLIDE_START</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="enter-POP"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>Entrance.POP</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="enter-ZOOM"><div class="ad-stage"><div class="ad-obj card"><i></i><i></i></div></div><div class="ad-call"><code>Entrance.ZOOM</code></div></div>
</div>
</div>

| Call | Defaults | Use it for |
|---|---|---|
| `fadeIn()` / `fadeOut(gone = true)` | `Duration.SHORT`, decelerate in, accelerate out | anything that appears or goes: hints, banners, buttons |
| `slideIn(Edge.BOTTOM, distanceDp = 24f)` / `slideOut(...)` | `SHORT`, `Ease.STANDARD` | bars, snackbars, a panel from its own side (START / END follow RTL) |
| `popIn(fromScale = 0.6f)` / `popOut()` | `MEDIUM`, `Ease.OVERSHOOT` | badges, FABs, a "new" dot, a check mark |
| `reveal(x, y)` / `conceal(x, y)` | `MEDIUM`, `Ease.EMPHASIZED`; centre when `x`, `y` are null | a panel opening from the button you tapped |
| `showAnimated(visible)` | fade, `SHORT` | one line for `if (x) show else hide` |
| `enter(Entrance.POP)` | `SHORT`, `STANDARD` | the same motion a list uses, on one view |

## Swap one thing for another

When the view stays and its content changes.

<div class="ad not-prose">
<div class="ad-grid wide">
<div class="ad-tile" role="button" tabindex="0" data-fx="swapText"><div class="ad-stage"><div class="ad-obj text" data-texts="Save|Saving…|Saved ✓">Save</div></div><div class="ad-call"><code>text.swapText("Saved ✓")</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="crossfade"><div class="ad-stage"><div class="ad-xf is-shown"><div class="ad-obj round">☀</div></div><div class="ad-xf"><div class="ad-obj round" style="background:#1e293b">☾</div></div></div><div class="ad-call"><code>crossfade(sun, moon)</code></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-panel is-shown" data-panel="LOADING"><div class="ad-spinner ad-obj" data-loop="spin" style="background:none;box-shadow:none;width:1.6rem;height:1.6rem"></div><small>Loading</small></div><div class="ad-panel" data-panel="CONTENT"><div class="lines"><i></i><i></i><i></i></div></div><div class="ad-panel" data-panel="EMPTY">📭<small>Nothing here yet</small></div><div class="ad-panel" data-panel="ERROR">⚠️<small>Couldn't load. Try again.</small></div></div><div class="ad-call" style="flex-wrap:wrap"><span class="ad-row-btns" style="margin:0"><button class="ad-btn is-on" data-state-btn data-state="LOADING">LOADING</button><button class="ad-btn" data-state-btn data-state="CONTENT">CONTENT</button><button class="ad-btn" data-state-btn data-state="EMPTY">EMPTY</button><button class="ad-btn" data-state-btn data-state="ERROR">ERROR</button></span></div></div>
</div>
</div>

```kotlin
binding.save.swapText(getString(R.string.saved))          // fades out, changes, fades in
binding.photo.swapImage(R.drawable.avatar_new)
crossfade(binding.sun, binding.moon)                       // one goes, the other comes
showState(binding.loading, binding.list, binding.empty, State.CONTENT, error = binding.error)
```

`showState` is the one call for a screen with four faces: it crossfades from whichever is showing to the one you
name, and does nothing when it's already there (call it from every state update).

## Look here

A short motion that asks for attention, then returns to rest. `times` repeats it.

<div class="ad not-prose">
<div class="ad-grid">
<div class="ad-tile" role="button" tabindex="0" data-fx="pulse"><div class="ad-stage"><div class="ad-obj round">3</div></div><div class="ad-call"><code>pulse()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="shake"><div class="ad-stage"><div class="ad-obj field">1234</div><span class="ad-err">Wrong PIN</span></div><div class="ad-call"><code>shake(haptic = true)</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="wiggle"><div class="ad-stage"><div class="ad-obj ghost">🔔</div></div><div class="ad-call"><code>wiggle()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="bounce"><div class="ad-stage"><div class="ad-obj round">↓</div></div><div class="ad-call"><code>bounce()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="heartbeat"><div class="ad-stage"><div class="ad-obj ghost" style="color:#ff2d20">♥</div></div><div class="ad-call"><code>heartbeat()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="nudge"><div class="ad-stage"><div class="ad-obj text">Swipe →</div></div><div class="ad-call"><code>nudge(Edge.END)</code></div></div>
</div>
</div>

| Call | Defaults | Use it for |
|---|---|---|
| `pulse(scale = 1.08f, times = 1)` | `MEDIUM` | a count that changed, a field that's now ready |
| `shake(distanceDp = 8f, haptic = false)` | `LONG` | wrong input: PIN, password, a required field |
| `wiggle(degrees = 6f)` | `LONG` | a bell with news, an icon asking to be tapped |
| `bounce(heightDp = 10f)` | `LONG` | "scroll down", a pull handle |
| `heartbeat(times = 1)` | `LONG + QUICK` | a like, a favourite, a reward |
| `nudge(Edge.END, times = 2)` | `MEDIUM + QUICK` | "swipe me", "there's more this way" |

## Loops

Motion that runs until you stop it. Every loop returns an `AnimHandle`: `stop()` lands it at rest, and
`bindTo(this)` stops it with the screen. Tap a tile to stop and start it.

<div class="ad not-prose">
<div class="ad-grid">
<div class="ad-tile" role="button" tabindex="0" data-fx="loop"><div class="ad-stage"><div class="ad-obj round" data-loop="spin">↻</div></div><div class="ad-call"><code>val h = icon.spin()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="loop"><div class="ad-stage"><div class="ad-obj text" data-loop="breathe">Upgrade</div></div><div class="ad-call"><code>breathe()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="loop"><div class="ad-stage"><div class="ad-obj ghost" data-loop="float">🎈</div></div><div class="ad-call"><code>float()</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="loop"><div class="ad-stage"><div class="ad-obj text" data-loop="blink" style="background:#ef4444">● REC</div></div><div class="ad-call"><code>blink()</code></div></div>
</div>
</div>

```kotlin
val sync = binding.syncIcon.spin()            // while it works
viewModel.synced.observe(this) { sync.stop() } // lands upright, no snap

binding.upgrade.breathe().bindTo(this)         // stops in onStop, no leak
```

## Press feedback

Hold these down. `pressScale` shrinks a little; `pressBounce` shrinks more and springs back with an overshoot.
Both are installed once and work for every touch after.

<div class="ad not-prose">
<div class="ad-grid">
<div class="ad-tile"><div class="ad-stage"><button class="ad-press scale">Hold me</button></div><div class="ad-call"><code>pressScale()</code></div></div>
<div class="ad-tile"><div class="ad-stage"><button class="ad-press bounce">Hold me</button></div><div class="ad-call"><code>pressBounce()</code></div></div>
<div class="ad-tile"><div class="ad-stage"><div class="ad-row-btns" style="margin:0"><button class="ad-press plain">A</button><button class="ad-press plain">B</button><button class="ad-press plain">C</button></div></div><div class="ad-call"><code>pressFeedback(a, b, c)</code></div></div>
</div>
</div>

```kotlin
binding.cta.pressBounce(haptic = true)
pressFeedback(binding.cardA, binding.cardB, binding.cardC)
binding.cta.clearPress()    // remove it again
```

## Numbers, text and progress

<div class="ad not-prose">
<div class="ad-grid wide">
<div class="ad-tile" role="button" tabindex="0" data-fx="count"><div class="ad-stage"><div class="ad-obj big-text" data-to="1200" data-count-now>0</div></div><div class="ad-call"><code>coins.countTo(1200) { "%,d".format(it) }</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="type"><div class="ad-stage"><div class="ad-obj big-text" style="font-size:1rem;font-weight:600" data-text="Hi! I'm your new assistant.">Hi! I'm your new assistant.</div></div><div class="ad-call"><code>typewriter("Hi! I'm…")</code></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="progress"><div class="ad-stage"><div style="width:80%"><div class="ad-hero-track" style="height:.7rem"><div class="ad-obj ad-progress-fill" style="width:20%;height:100%;border-radius:inherit;box-shadow:none;display:block"></div></div><div class="ad-progress-label" style="margin-top:.4rem;font-weight:700;text-align:center">20%</div></div></div><div class="ad-call"><code>bar.animateTo(80)</code></div></div>
</div>
</div>

`countTo` takes `from` (else the number on screen), `duration` and a `format`. `typewriter` runs at `perCharMs = 35`.
`ProgressBar.animateTo` clamps to the bar's `min` and `max`.

## Lists and groups

`animateItems()` once, after the adapter is set: the first screenful arrives one row after another, 40 ms apart, and
rows that scroll in later arrive the same way. After a reload, `replay()`.

<div class="ad not-prose">
<div class="ad-grid wide">
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-list" id="ad-list-1"><div class="ad-row"><i></i><span>Inbox</span></div><div class="ad-row"><i></i><span>Starred</span></div><div class="ad-row"><i></i><span>Sent</span></div><div class="ad-row"><i></i><span>Drafts</span></div><div class="ad-row"><i></i><span>Archive</span></div></div></div><div class="ad-call"><code>motion.replay()</code><button class="ad-btn" data-fx="stagger" data-target="#ad-list-1">Replay</button></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-menu" id="ad-menu-1"><i></i><i></i><i></i><i></i><i></i><i></i></div></div><div class="ad-call"><code>menu.staggerIn(Entrance.POP)</code><button class="ad-btn" data-fx="stagger" data-entrance="POP" data-max="12" data-target="#ad-menu-1">Play</button></div></div>
<div class="ad-tile"><div class="ad-stage tall" style="place-items:start center"><div class="ad-rows"><div class="ad-row"><i></i><span>Item 3</span><b data-fx="removeRow" role="button" tabindex="0" aria-label="Remove">×</b></div><div class="ad-row"><i></i><span>Item 2</span><b data-fx="removeRow" role="button" tabindex="0" aria-label="Remove">×</b></div><div class="ad-row"><i></i><span>Item 1</span><b data-fx="removeRow" role="button" tabindex="0" aria-label="Remove">×</b></div></div></div><div class="ad-call"><code>smoothItemChanges()</code><button class="ad-btn" data-fx="addRow">+ Add</button></div></div>
</div>
</div>

```kotlin
binding.list.adapter = adapter
val motion = binding.list.animateItems()              // Entrance.SLIDE_UP, 40 ms apart, up to 14
// after a pull to refresh:
adapter.submitList(items) { motion.replay() }

binding.menu.staggerIn(Entrance.POP, maxItems = 12)   // a ViewGroup's children, one by one
```

`animateItems()` also turns on `smoothItemChanges()`: inserts, removals and moves animate on their own.

## Screen transitions

Every screen slides in and out through the theme (`Screen.SLIDE`) without a line of code. Pick another one where a
screen needs it. Tap a style, or a row for `startFrom`.

<div class="ad not-prose">
<div class="ad-screens">
<div class="ad-phone">
<div class="ad-scr ad-scr-a"><h5>Messages</h5><div class="ad-row" data-fx="startFrom" role="button" tabindex="0"><i></i><span>Riya · see you at 7</span></div><div class="ad-row" data-fx="startFrom" role="button" tabindex="0"><i></i><span>Team · build is green</span></div><div class="ad-row" data-fx="startFrom" role="button" tabindex="0"><i></i><span>Mom · call me</span></div><div class="ad-row" data-fx="startFrom" role="button" tabindex="0"><i></i><span>Bank · OTP 4821</span></div></div>
<div class="ad-scr ad-scr-b"><h5>Detail</h5><div class="hero-img"></div><div class="ad-screen-mock"><i></i><i></i><i></i><i></i></div><div class="ad-scr-call">startWith&lt;DetailActivity&gt;(Screen.SLIDE)</div></div>
</div>
<dl>
<div><dt><button class="ad-btn" data-screen="SLIDE">SLIDE</button></dt><dd>the default: in from the end edge, the old screen steps back. Most screens.</dd></div>
<div><dt><button class="ad-btn" data-screen="RISE">RISE</button></dt><dd>up from the bottom, like a sheet: pickers, editors, "new item".</dd></div>
<div><dt><button class="ad-btn" data-screen="FADE">FADE</button></dt><dd>a quiet change: splash to main, settings, after login.</dd></div>
<div><dt><button class="ad-btn" data-screen="ZOOM">ZOOM</button></dt><dd>grows in place: a photo, a full-screen player.</dd></div>
<div><dt><button class="ad-btn" data-screen="NONE">NONE</button></dt><dd>no motion: a screen that replaces itself.</dd></div>
</dl>
</div>
</div>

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

<div class="ad not-prose">
<div class="ad-grid wide">
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-screen-mock"><i></i><i></i><i></i><i></i><i></i><i></i></div><div class="ad-loader"><div class="ad-radar"><div class="sweep" data-loop="sweep"></div></div><div class="ad-loader-cap">Getting things ready</div><div class="ad-loader-track"><div class="ad-loader-fill"></div></div></div></div><div class="ad-call"><span class="ad-row-btns" style="margin:0"><button class="ad-btn" data-loader="show">show()</button><button class="ad-btn" data-loader="hide">hide()</button><button class="ad-btn" data-loader="fast">hide(fast = true)</button></span></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-radar" style="width:7rem;height:7rem"><div class="sweep" data-loop="sweep"></div></div></div><div class="ad-call"><code>&lt;…anim.widget.RadarView /&gt;</code></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-rings"><i data-loop="ring" data-rings="3" data-i="0"></i><i data-loop="ring" data-rings="3" data-i="1"></i><i data-loop="ring" data-rings="3" data-i="2"></i><b></b></div></div><div class="ad-call"><code>&lt;…anim.widget.PulseRingView /&gt;</code></div></div>
</div>
</div>

```xml
<!-- last child of the screen's root, so it covers everything -->
<com.example.app.anim.loader.RadarLoader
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

<div class="ad not-prose">
<div class="ad-tour-screen">
<div class="ad-tour-bar"><div class="ad-tour-search" data-tour-step data-title="Search everything" data-text="Notes, people and files, from one box.">Search</div><div class="ad-tour-avatar" data-tour-step data-shape="circle" data-title="Your profile" data-text="Theme, language and backups live here."></div></div>
<div class="ad-tour-body"><i></i><i></i><i></i></div>
<div class="ad-tour-fab" data-tour-step data-shape="circle" data-hint="true" data-title="Make something new" data-text="Tap + to start a note.">+</div>
<div class="ad-spot"></div><div class="ad-taphint"></div>
<div class="ad-bubble"><b></b><span></span><small></small></div>
</div>
<div class="ad-row-btns" style="justify-content:center"><button class="ad-btn primary" data-fx="tour">Start the tour</button><button class="ad-btn" data-fx="tourSkip">Skip</button></div>
</div>

```kotlin
guide("home_v1") {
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

<div class="ad not-prose">
<div class="ad-tracks">
<div class="ad-lane dur"><span>QUICK 150</span><em style="width:30%"></em></div>
<div class="ad-lane dur"><span>SHORT 250</span><em style="width:50%"></em></div>
<div class="ad-lane dur"><span>MEDIUM 350</span><em style="width:70%"></em></div>
<div class="ad-lane dur"><span>LONG 500</span><em style="width:100%"></em></div>
<div class="ad-lane dur"><span>STAGGER 40</span><em style="width:8%"></em></div>
</div>
<p class="ad-note">The race: every dot runs the same 1 s, each on its own <code>Ease</code>. Watch where they are half-way.</p>
<div class="ad-tracks">
<div class="ad-lane"><span>Ease.STANDARD</span><i class="dot" data-track="1000:STANDARD"></i></div>
<div class="ad-lane"><span>Ease.EMPHASIZED</span><i class="dot" data-track="1000:EMPHASIZED"></i></div>
<div class="ad-lane"><span>Ease.DECELERATE</span><i class="dot" data-track="1000:DECELERATE"></i></div>
<div class="ad-lane"><span>Ease.ACCELERATE</span><i class="dot" data-track="1000:ACCELERATE"></i></div>
<div class="ad-lane"><span>Ease.OVERSHOOT</span><i class="dot" data-track="1000:OVERSHOOT"></i></div>
<div class="ad-lane"><span>Ease.LINEAR</span><i class="dot" data-track="1000:LINEAR"></i></div>
</div>
<div class="ad-row-btns"><button class="ad-btn primary" data-fx="tracks">▶ Race</button></div>
</div>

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

// 4. Switches: one Category per package, one AppSwitches line each
Anim.setEnabled(false)                     // ENABLE_ANIMATIONS
Anim.setCategory(Category.LOOP, false)     // ANIM_LOOPS
Anim.setSpeed(2f)                          // ANIM_SPEED: slow motion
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

<div class="ad not-prose">
<div class="ad-levels">
<div class="ad-level"><b class="num">1</b><h4>One screen needs it</h4><p>Write it where it's used, with <code>effect { }</code> or <code>tween { }</code>. No module change.</p><ul><li>a one-off celebration</li><li>a custom view's own value</li></ul></div>
<div class="ad-level"><b class="num">2</b><h4>Two screens or more</h4><p>Make it a module entry: an <code>Effect</code> and one extension in its package, with <code>Duration</code> / <code>Ease</code> defaults.</p><ul><li><code>view.jelly()</code>, <code>view.stamp()</code></li><li>a row in the module README</li></ul></div>
<div class="ad-level"><b class="num">3</b><h4>A new kind of motion</h4><p>A new <code>Category</code> + package + <code>AppSwitches</code> line, or one of the module's extension points:</p><ul><li>a drawn loop: extend <code>LoopView</code>, draw one frame for <code>phase</code></li><li>a screen transition: a <code>Screen</code> entry + 4 <code>res/anim</code> files</li><li>a list entrance: an <code>Entrance</code> entry</li></ul></div>
</div>
</div>

### Ideas, live

All built from the public pieces above. Tap them, then take the code.

<div class="ad not-prose">
<div class="ad-grid wide">
<div class="ad-tile" role="button" tabindex="0" data-fx="heartBurst"><div class="ad-stage tall"><span class="ad-burst"></span><div class="ad-obj ad-heart">♥</div></div><div class="ad-call"><code>heart.jelly()</code><small>squash and stretch</small></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="stamp"><div class="ad-stage tall"><div class="ad-obj ad-stamp">Paid</div></div><div class="ad-call"><code>label.stamp()</code><small>lands, then shudders</small></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="countdown"><div class="ad-stage tall"><div class="ad-obj big-text" style="font-size:2.6rem">3</div></div><div class="ad-call"><code>count.countdown(3)</code><small>each number pops</small></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-chips"><span class="ad-chip is-on" data-fx="magnify" role="button" tabindex="0" style="transform:scale(1.12)">All</span><span class="ad-chip" data-fx="magnify" role="button" tabindex="0">Music</span><span class="ad-chip" data-fx="magnify" role="button" tabindex="0">Podcasts</span><span class="ad-chip" data-fx="magnify" role="button" tabindex="0">Books</span></div></div><div class="ad-call"><code>chip.select()</code><small>tap a chip</small></div></div>
<div class="ad-tile"><div class="ad-stage tall"><div class="ad-rubber">Drag me sideways</div></div><div class="ad-call"><code>tween { }</code><small>rubber band back</small></div></div>
<div class="ad-tile" role="button" tabindex="0" data-fx="idle"><div class="ad-stage tall"><div class="ad-obj text">Start free trial</div></div><div class="ad-call"><code>cta.breatheWhenIdle()</code><small>after 1.2 s still</small></div></div>
</div>
</div>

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

### Scale builder

Pick the motion; the preview plays it and the code under it is ready to paste.

<div class="ad ad-builder not-prose">
<div>
<div class="ad-stage"><div class="ad-obj round">✦</div></div>
<form onsubmit="return false">
<label>from <input type="range" name="from" min="0" max="2" step="0.05" value="0.6"><output data-out="from">0.60</output></label>
<label>to <input type="range" name="to" min="0" max="2" step="0.05" value="1"><output data-out="to">1.00</output></label>
<label>Duration <select name="dur"><option>QUICK</option><option>SHORT</option><option selected>MEDIUM</option><option>LONG</option></select></label>
<label>Ease <select name="ease"><option>STANDARD</option><option>EMPHASIZED</option><option>DECELERATE</option><option>ACCELERATE</option><option selected>OVERSHOOT</option><option>LINEAR</option></select></label>
<label>repeat <input type="range" name="repeat" min="0" max="3" step="1" value="0"><output></output></label>
<label class="check"><input type="checkbox" name="reverse"> reverse (with repeat)</label>
<label class="check"><input type="checkbox" name="fade" checked> fade in too</label>
</form>
</div>
<div class="code-block ad-builder-code"><div class="code-head"><span>kotlin</span><button class="copy-btn" data-copy>Copy</button></div><pre><code class="hljs language-kotlin"></code></pre><textarea class="hidden" aria-hidden="true"></textarea></div>
</div>

### Let your agent add it

The module ships its own instructions (`core/foundation/anim/README.md` › "Add an animation"), and the `:ai`
workspace's bootstrap skill points agents at it. So a request in plain words is enough:

<div class="ad not-prose">
<div class="ad-agent"><i>›_</i><div>
<p>Ask Claude Code, Codex or Cursor:</p>
<q>Add a <b>jelly()</b> attention animation to :core:foundation:anim: squash and stretch on scaleX / scaleY, Duration.LONG, Ease.LINEAR. Follow the module README's "Add an animation", add its row, and use it on the like button in FeedActivity.</q>
<p class="ad-note" style="margin-top:.5rem">It lands as an <code>Effect</code> + one extension in <code>attention/</code>, under <code>Category.ATTENTION</code> (off with <code>ENABLE_ANIMATIONS</code>), with a README row: the same shape as every animation above.</p>
</div></div>
</div>

## Recipes

Small scenes, put together from the calls above.

```kotlin
// Wrong PIN
binding.pin.shake(haptic = true)
binding.error.swapText(getString(R.string.pin_wrong))

// Add to cart
binding.badge.popIn { binding.badge.pulse() }
binding.count.countTo(cart.size)

// Save
binding.save.pressBounce()
binding.save.setOnClickListener {
    binding.saveIcon.spin().also { spin ->
        viewModel.save { spin.stop(); binding.save.swapText(getString(R.string.saved)) }
    }
}

// Pull to refresh
showState(binding.loading, binding.list, binding.empty, State.LOADING)
adapter.submitList(items) {
    showState(binding.loading, binding.list, binding.empty, if (items.isEmpty()) State.EMPTY else State.CONTENT)
    motion.replay()
}

// Premium unlocked
binding.premiumPanel.reveal(x = tapX, y = tapY) { binding.crown.heartbeat(times = 2) }

// First run
binding.menu.staggerIn()
guide("home_v1") { step(binding.fab) { circle(); tapHint(); title(R.string.tour_fab_title) } }.showOnce()
```

## How it connects

```text
AppSwitches (✨ Animations) ──▶ Bootstrap.init ── Anim.setEnabled / setCategory / setSpeed
                                                 └ setEvents { firebaseEvent } · setLogger { logging }
theme ── android:windowAnimationStyle = @style/Animation.Anim.Screen ──▶ every screen slides in and out
screens ── import <app>.anim.* ──▶ one call each; off = the end state at once
```

Nothing to wire by hand: `make:app` adds the module, Bootstrap sets it up from `AppSwitches`.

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
- Never `view.animate()` or `ObjectAnimator` in a screen: build it inside an `effect { }` so the switches and the
  clean-up apply.
- `animateItems()` once per list. After a reload, call `replay()`.
- Durations and curves come from `Duration` and `Ease`, never a number.
