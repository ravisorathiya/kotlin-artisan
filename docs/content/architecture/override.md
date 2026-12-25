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
   The pipes live in [the Screen Pipeline](#/architecture/pipeline), not in `BaseActivity`.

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
| `transition` | App-wide | `Screen.RISE` and the others: how this screen comes in and goes out |
| `themeLock` | `FOLLOW_APP` | `ALWAYS_DARK` (camera, video), `ALWAYS_LIGHT` |
| `cutout` | `DEFAULT` | `SHORT_EDGES`, `NEVER`: the notch |
| `keyboard` | `RESIZE` | `PAN`, `SHOW_ON_OPEN` (a search screen) |
| `brightness` | `SYSTEM` | `MAX`: a QR code, a ticket |
| `keepScreenOn` | `false` | `true`: a player, a reader |
| `blockScreenshots` | `false` | `true`: payment, private content |
| `screenName` | The class name | The name in front of this screen's ad events |

## `ViewModelConfig`: the ViewModel

| Setting | Default | Change it for |
|---|---|---|
| `sharing` | `WHILE_VISIBLE` | `ONCE` (a heavy fetch: load once), `EAGER` (start before the screen collects) |
| `stopTimeoutMs` | `5_000` | Longer: a long call the user steps away from |
| `loadOnStart` | `true` | `false`: a button loads, not the screen opening |

A ViewModel says it the same way as an Activity:

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)
```

## Who does the work

The screen only says what it wants. Each setting has one small object, a **pipe**, that applies it, and one file says
when each pipe runs. So `BaseActivity` never grows, however many settings `ScreenConfig` gets. Want a behaviour that
isn't in the table above? One command adds the setting and its pipe:

```sh
artisan make:pipe
```

That is [the Screen Pipeline](#/architecture/pipeline).

## Past one line

The Override covers the settings. When a screen needs more than that, override the member itself, which is the escape
hatch:

- A ViewModel that mixes another flow into its state overrides `state` ([Screens](#/basics/screens));
- A behaviour other screens could use is a pipe (`artisan make:pipe`), even if one screen uses it today;
- A one-off for one screen, never reused, overrides `onCreate`, calls `super`, and adds its lines after.

## Takeaways

- A screen that differs says so in its own file: `super.screenConfig.copy(...)`, one line.
- Base classes read settings, never `this is SomeScreen`. A pipe per setting does the work; `BaseActivity` never grows.
- A new screen behaviour starts with `artisan make:pipe`. `artisan list:pipes` shows what's there.
- Every default is what a plain screen wants, so most screens override nothing.
- The same pattern works for your own base classes: a data class of settings, an `open val`, `copy()`.
