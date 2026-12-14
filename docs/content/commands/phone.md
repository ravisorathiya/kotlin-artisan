# Phone (`app:`)

Every `app:*` command talks to the phone through adb. Connect a phone with USB debugging on, or start an emulator. With more than one device connected, artisan asks which one to use.

```sh
artisan app          # numbered picker of every phone command
```

## See what each one does

<div class="walk phone-sim" role="group" aria-label="What each app: command does to the phone">
<input type="radio" name="ph" id="ph-1" checked aria-label="app:dark on"><input type="radio" name="ph" id="ph-2" aria-label="app:font 1.5"><input type="radio" name="ph" id="ph-3" aria-label="app:rotate land"><input type="radio" name="ph" id="ph-4" aria-label="app:lang hi"><input type="radio" name="ph" id="ph-5" aria-label="app:demo on"><input type="radio" name="ph" id="ph-6" aria-label="app:text &quot;hello@example.com&quot;"><input type="radio" name="ph" id="ph-7" aria-label="app:grant android.permission.CAMERA"><input type="radio" name="ph" id="ph-8" aria-label="app:shot home">
<div class="ph-tabs">
<span class="ph-group">Display</span>
<label for="ph-1"><code>app:dark</code><small>Ctrl+g d toggles</small></label>
<label for="ph-2"><code>app:font</code><small>0.85 to 2.0, or reset</small></label>
<label for="ph-3"><code>app:rotate</code><small>land, port, auto</small></label>
<label for="ph-4"><code>app:lang</code><small>Android 13+</small></label>
<label for="ph-5"><code>app:demo</code><small>demo off to go back</small></label>
<span class="ph-group">Input</span>
<label for="ph-6"><code>app:text</code><small>any text</small></label>
<span class="ph-group">Permissions</span>
<label for="ph-7"><code>app:grant</code><small>revoke, reset-perms</small></label>
<span class="ph-group">Capture</span>
<label for="ph-8"><code>app:shot</code><small>Ctrl+g s</small></label>
</div>
<div class="ph-stage">
<div class="ph-term"><span class="ph-dots"><i></i><i></i><i></i></span><code class="p1"><b>$</b> artisan app:dark on</code><code class="p2"><b>$</b> artisan app:font 1.5</code><code class="p3"><b>$</b> artisan app:rotate land</code><code class="p4"><b>$</b> artisan app:lang hi</code><code class="p5"><b>$</b> artisan app:demo on</code><code class="p6"><b>$</b> artisan app:text &quot;hello@example.com&quot;</code><code class="p7"><b>$</b> artisan app:grant android.permission.CAMERA</code><code class="p8"><b>$</b> artisan app:shot home</code></div>
<div class="ph-device">
<div class="ph-phone">
<span class="ph-island"><span class="ph-island-shot">◉ saved home.png</span></span>
<div class="ph-status"><span class="ph-time"><span class="t-now">10:07</span><span class="t-demo">12:00</span></span><span class="ph-icons"><i class="ph-notif">✉</i><i class="ph-notif">⬇</i><span class="ph-bars">▂▄▆█</span><span class="ph-bat"><em></em></span></span></div>
<div class="ph-appbar"><span class="en">My App</span><span class="hi" lang="hi">मेरा ऐप</span></div>
<div class="ph-body">
<p class="ph-title"><span class="en">Welcome back</span><span class="hi" lang="hi">फिर से स्वागत है</span></p>
<p class="ph-text"><span class="en">Sign in to sync your notes on every device.</span><span class="hi" lang="hi">हर डिवाइस पर नोट्स सिंक करने के लिए साइन इन करें।</span></p>
<span class="ph-field"><span class="ph-placeholder"><span class="en">Email</span><span class="hi" lang="hi">ईमेल</span></span><span class="ph-typed">hello@example.com</span></span>
<span class="ph-btn"><span class="en">Continue</span><span class="hi" lang="hi">जारी रखें</span></span>
</div>
<div class="ph-dialog"><p><b>App info › Permissions</b></p><span class="ph-perm"><span>Camera</span><span class="ph-switch"><i></i></span></span><span class="ph-perm off"><span>Location</span><span class="ph-switch"><i></i></span></span><small>granted over adb: no dialog to tap</small></div>
<span class="ph-flash"></span>
<span class="ph-home" aria-hidden="true"></span>
</div>
</div>
<p class="ph-say p1">The phone switches to the dark theme: check every screen in dark mode in a second.</p>
<p class="ph-say p2">Huge system font: see which texts overflow or get cut.</p>
<p class="ph-say p3">Locks landscape: does the layout still hold?</p>
<p class="ph-say p4">The app in another of its languages, without touching system settings.</p>
<p class="ph-say p5">A clean status bar for store screenshots: 12:00, full battery and signal.</p>
<p class="ph-say p6">Types into the focused field from your keyboard: no clipboard, no tapping.</p>
<p class="ph-say p7">Grants a permission the manifest asks for, over adb: no dialog to tap through.</p>
<p class="ph-say p8">A screenshot, straight into the workspace assets folder (assets/home.png).</p>
<span class="walk-progress" aria-hidden="true"><i></i></span>
</div>
</div>
<p class="cap" style="text-align:center">Pick a command, or watch them play. Every one works on any connected phone or emulator; with several, artisan asks which.</p>

## Build and run

```sh
artisan app:install          # gradlew installDebug, then launch      (Ctrl+g i)
artisan app:clean            # gradlew clean (asks first)
artisan app:clear            # wipe the app's data (asks), then launch it fresh
```

## Logcat

```sh
artisan app:logcat                              # pick: this app / crashes only / your tags
artisan app:logcat GlobalFirebaseEventNameTag   # one tag: every analytics event
```

Add your own tags to the picker with `logcat.tags` in [artisan.json](#/guide/configuration).

## Display

| Command | Values |
|---|---|
| `app:dark [on\|off\|toggle]` | Dark theme. `app:dark` alone shows the choices with the current one; Ctrl+g d toggles |
| `app:light` | Light theme |
| `app:font [scale]` | `0.85` small, `1.0` default, `1.15` large, `1.3` larger, `1.5` huge, `2.0` maximum, `reset` |
| `app:rotate [mode]` | `land` lock landscape, `port` lock portrait, `auto` auto-rotate on |
| `app:lang [code]` | One of the app's languages (from its `values-xx/`), or `reset`. Android 13+ |
| `app:demo [on\|off]` | Clean status bar for store screenshots: 12:00, full battery and signal |

## Capture

```sh
artisan app:shot                 # screenshot, named for you   (Ctrl+g s)
artisan app:shot home_dark       # your name
artisan app:record               # screen recording; Enter stops   (Ctrl+g r)
artisan app:record repro 20      # 20 seconds
```

Files go to the notes workspace's `assets/` folder (or the `:ai` workspace's). `artisan open:folder assets` shows them, and `artisan del:asset` deletes them.

## Input

```sh
artisan app:text "hello@example.com"     # type into the focused field (no clipboard)
artisan app:open https://example.com/p/1 # open a URL or deep link in the app
artisan app:open myapp://settings
```

## Permissions

```sh
artisan app:grant                # pick one of the permissions the manifest asks for
artisan app:grant android.permission.CAMERA
artisan app:revoke               # the app restarts
artisan app:reset-perms          # revoke all of them: the first-run flow again
```

## Mirror

```sh
artisan app:mirror               # show and control the phone on this computer (scrcpy)
```
