# House Rules

::: picture
Leave your phone alone, and the screen goes dark. Every app follows that rule. But play a video, and it stays on. The video app asked
for that. You changed no setting, and no other app noticed.
:::

Screens in an artisan app work exactly like that. The house rules are the good defaults every screen starts with. The player needs one
exception, so it says so, in its own file:

```kotlin title="PlayerActivity.kt" {2-3}
class PlayerActivity : BaseActivity() {
    override val screenConfig
        get() = super.screenConfig.copy(keepScreenOn = true)
}
```

Read it aloud: *the house rules for me too, but keep the screen on.* That's the whole idea. You learn it once,
here, and every screen you ever change is this same sentence with another word in it.

## The problem

Without house rules, the base class makes the exceptions. The first one is a single `if`, and it's never the last. The player stays
awake, the QR ticket goes to full brightness, the payment screen blocks screenshots:

```kotlin title="BaseActivity.kt, a few months in" diff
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

Now the base class knows every screen in the app. To learn what the payment screen does, you read a file about all of them.
And one wrong `!is` shows an ad over a payment.

## The command to remember

You write an exception by hand, in the screen. Later you'll wonder who asked for what. artisan keeps a list:

```live
list:pipes
```

"Used by" is every screen that asked.

## What it adds

Nothing to install: it's `override`, plain Kotlin. Every artisan app has these three parts, and each has one purpose:

```story
The house rules | What a normal screen wants. | data class ScreenConfig(val keepScreenOn: Boolean = false)
The exception | A screen copies the rules, and changes what it names. | super.screenConfig.copy(keepScreenOn = true)
The housekeeper | Does what the result says. It never asks which screen it's on. | if (config.keepScreenOn) screen.keepScreenOn()
```

## How it connects

Each screen asks in its own file, and the base class knows no screen at all:

```kotlin title="Each in its own file"
class TicketActivity : BaseActivity() {
    override val screenConfig
        get() = super.screenConfig.copy(brightness = Brightness.MAX)
}

class PaymentActivity : BaseActivity() {
    override val screenConfig
        get() = super.screenConfig.copy(blockScreenshots = true, showAppOpenAd = false)
}
```

Open `PaymentActivity`, and you know what's special about it. Delete it, and its exceptions are gone too.

It works in the other direction as well. One line in `CameraActivity`, and only the camera is dark. One new default in `ScreenConfig`,
and every screen follows, except the one that asked for something else. That's the whole app changed in one line, so do it on purpose.

::: warning Write it with get()
`override val screenConfig get() = ...`, not `= ...`. The base class can ask for the config before your screen's own fields are set.
:::

## Add as many as you like

One screen can ask for several things, and it's still one sentence. These are the exceptions screens ask for most:

```story
A player | Stays awake, and turns with the phone. | copy(keepScreenOn = true, orientation = Orientation.SENSOR)
A camera | Always dark, right up to the edges. | copy(themeLock = ThemeLock.ALWAYS_DARK, insets = Insets.NONE)
A ticket | As bright as it goes. | copy(brightness = Brightness.MAX)
A payment | No screenshots, and no ad on coming back. | copy(blockScreenshots = true, showAppOpenAd = false)
A search | The keyboard is there already. | copy(keyboard = Keyboard.SHOW_ON_OPEN)
Everything else | Asks for nothing. The rules are what a normal screen wants. |
```

A wish that isn't there yet? [`artisan make:pipe`](#/architecture/pipeline) adds a new one.

## What you win

With two screens, an `if` in the base class does no harm. Then the app grows:

| Later | With ifs in the base class | With house rules |
|---|---|---|
| Screen number thirty | The file knows thirty screens | It costs what screen two did |
| "What's special about the payment screen?" | Read a file about all of them | Open `PaymentActivity` |
| You delete a screen | Its `if` stays behind | Its exceptions go with it |
| You want another default for every screen | Check every `if` first | One line in `ScreenConfig.kt` |
| Somebody new joins | They learn your base class | They know the sentence already |

## The same move, everywhere

Once your hand knows it, it works in more than one place. A ViewModel says it the same way as an Activity:

```kotlin title="ReportViewModel.kt"
override val viewModelConfig
    get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)
```

And your own base classes can, too.

::: details Show me: house rules for my bottom sheets
Say PhotoCraft gets three bottom sheets, and one of them opens at full height. Don't add a constructor flag or an `if`. Make the
same three parts:

```kotlin title="BaseSheet.kt" {1-4,7,11-13}
data class SheetConfig(
    val fullHeight: Boolean = false,
    val canDismiss: Boolean = true,
)

abstract class BaseSheet : BottomSheetDialogFragment() {
    open val sheetConfig get() = SheetConfig()

    override fun onStart() {
        super.onStart()
        isCancelable = sheetConfig.canDismiss
        if (sheetConfig.fullHeight)
            (dialog as? BottomSheetDialog)?.behavior?.state = BottomSheetBehavior.STATE_EXPANDED
    }
}

class FiltersSheet : BaseSheet() {
    override val sheetConfig
        get() = super.sheetConfig.copy(fullHeight = true)
}
```

Whoever opens `FiltersSheet` next year has seen this sentence a hundred times.
:::

## To look things up

::: details Everything a screen can ask for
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
:::

::: details Everything a ViewModel can ask for
| Setting | Default | Change it for |
|---|---|---|
| `sharing` | `WHILE_VISIBLE` | `ONCE` (a heavy fetch: load once), `EAGER` (start before the screen collects) |
| `stopTimeoutMs` | `5_000` | Longer: a long call the user steps away from |
| `loadOnStart` | `true` | `false`: a button loads, not the screen opening |
:::

::: details My screen wants something that isn't in the list
Pick the smallest thing that does it:

- **Other screens could want it too.** Teach it to all of them: [`artisan make:pipe`](#/architecture/pipeline) adds the setting,
  even if one screen uses it today.
- **Only this screen, ever.** Override `onCreate`, call `super`, and add your lines after it. That's plain Android, and it's fine.
- **A ViewModel that mixes another flow into its state.** Override `state` itself ([Screens](#/basics/screens)).
:::

## From here

Why a screen is still a normal Activity, with no `initView()` to learn: [Don't Reinvent Android](#/architecture/dont-reinvent).

A screen says *what* it wants. *Who* does it, and when, is [the Screen Pipeline](#/architecture/pipeline).
