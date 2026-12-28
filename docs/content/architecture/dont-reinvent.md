# Don’t Reinvent Android

::: picture
Your new flat has a tap. Somebody builds a pump, a tank and a control panel next to it. It took a month, and it looks clever. It's
the same water, and now only one person can fix it.
:::

Android is the tap. It already opens screens, starts them, pads them and prints your logs, and every Android developer knows how.
artisan doesn't build a second one. **It takes the work you repeat in every app, gives it one place and one name, and leaves the rest
to Android.**

> **Use** what Android has. **Generate** what you repeat. **Invent** only what's missing.

## No-Purpose Code

The pump has a name here: **No-Purpose Code**. Fancy syntax that solves no real issue. **It looks great on day one, and it ends in a
rewrite.**

**artisan is strictly against it.** It does write boilerplate, and every line of that has a purpose you can say in one sentence:

| | No-Purpose Code | artisan's boilerplate |
|---|---|---|
| Why it's there | It looked clever | It solves something every app runs into |
| What it gives you | A new name for what Android already does | One place, one name, one short call |
| Can you say what it's for? | "It's... our base class" | "It pads every screen for the system bars" |
| Take it away | Nothing is missing | You'd write it again, in every screen |

## The problem

Every example here comes from a real app, shortened and renamed to PhotoCraft. Nothing in it is hard. It only looks hard, because
somebody built around Android instead of with it.

### A base Activity with its own lifecycle

```kotlin title="BaseActivity.kt, no-purpose code"
abstract class BaseActivity<VB : ViewBinding>(val inflater: (LayoutInflater) -> VB) : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ...
        initView(savedInstanceState)
        initDataCollect(savedInstanceState)
    }

    /** This method is exactly like onCreate. */
    abstract fun initView(savedInstanceState: Bundle?)

    abstract fun initDataCollect(savedInstanceState: Bundle?)
}
```

Read the comment again: *exactly like onCreate*. Then why isn't it `onCreate`?

The second method is worse. It's abstract, so each of the app's 21 screens has to write it. This is what they wrote:

```kotlin title="All 21 screens"
override fun initDataCollect(savedInstanceState: Bundle?) {}
```

Twenty-one screens, twenty-one empty methods. A new developer learns two names Android never had, and gets nothing for it.

**The house rule: Android's names stay Android's.** A screen is a normal Activity, and says only what's different about it:

```kotlin title="EditorActivity.kt, with artisan"
class EditorActivity : BaseActivity() {

    override val screenConfig
        get() = super.screenConfig.copy(keepScreenOn = true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // a normal Android screen from here
    }
}
```

Nothing different to say? Leave `screenConfig` out. No house rule ever asks you for an empty method.

### Three ways to write a log

```kotlin title="Extensions.kt, no-purpose code"
private val lifecycleEvent = Regex("On(Create|Resume|Pause|Back|Destroy)$")

fun trackLog(name: String) { Log.e(TAG, name) }

fun trackAdLog(name: String) { Log.e(TAG, name); eventViewer.log(name) }

fun trackFireLog(name: String) {
    Log.e(TAG, name)
    analytics.logEvent(name, Bundle())
    if (!lifecycleEvent.containsMatchIn(name)) eventViewer.log(name)
}
```

The app calls these 461 times. Look at what you get:

- **Everything is an error.** `Log.e` prints a tap as red as a crash, so the real error is one red line among hundreds.
- **The name decides where it goes.** Rename an event so it ends in `OnBack`, and it vanishes from the viewer. Nothing tells you.
- **Users get it too.** Nothing removes the lines, so the release build prints them on every phone.

**The house rule: an event is an event, a log is a log, an error is an error.** The word says which one:

```story
Something the user did | Goes to Firebase, and you can count it. | firebaseEvent("editor_save_click")
Something you want to see | Printed while you build. Removed from the release. | logDebug("saved $id")
Something that went wrong | Red while you build. In Crashlytics after the release. | logging("Editor.save", e)
```

### A helper to open a screen

```kotlin title="Extensions.kt, no-purpose code"
fun Context.startIntent(screen: Class<*>) {
    Intent(this, screen).also { startActivity(it) }
}
```

It's `startActivity` with another name, and it does less: it can't pass an extra. So it was used twice, and the other screens went
back to `startActivity`. Now the app has two ways to open a screen, and you have to know both.

**The house rule: a helper must do something Android doesn't.** A feature module can't see another module's Activity, and Android has no short
answer to that. That's worth a helper:

```kotlin title="routes.kt, with artisan"
Routes.EDITOR opens EditorActivity::class needs "id"
```

```kotlin title="Any screen, in any module"
open(Routes.EDITOR, "id" to photo.id)
```

It opens a screen this module can't import, and it says no when the `id` is missing. Inside one module, plain `startActivity` is still
fine. [Navigation](#/architecture/navigation)

### A global flag for everything

```kotlin title="Constants.kt, no-purpose code"
object Constants {
    var isIntentNext = false
    var pauseResume = false
    var isInterLoadFromLang = false
    var languageScreenSkipDoneFromSplash = false
}
```

```kotlin title="SplashActivity.kt, no-purpose code"
if (Constants.languageScreenSkipDoneFromSplash) {
    if (!Constants.isIntentNext) openMain()
} else if (!Constants.pauseResume) {
    openLanguage()
}
```

Read that name aloud: *language screen skip done from splash*. Is `true` good or bad? Who sets it? Who sets it back?

- **Any file can change it.** To know its value, you have to read the whole app.
- **Android forgets it.** When the system closes the app in the background, every flag is `false` again, and the user sees the wrong screen.
- **They multiply.** Four flags make sixteen combinations. Nobody tested sixteen.

**The house rule: every answer has one address.** By convention, the kind of question decides where the answer lives. You don't invent a flag, and you don't
search for one:

```story
Did it happen already? | Saved on the phone. It's still true tomorrow. | AppPrefs.languageDone
Does this app do it at all? | A switch in the config folder, set before you build. | LanguageConfig.SHOW_FIRST_LAUNCH
What is this screen doing? | In the screen's own State. No other screen can touch it. | state.destination
What does the next screen need? | Handed over when you open it. | open(Routes.EDITOR, "id" to photo.id)
May this user go in? | A guard at the door, not an if in every screen. | behind(PremiumGuard) { ... }
```

So the splash asks its question once, in one place, and it reads like a sentence:

```kotlin title="SplashViewModel.kt, with artisan"
val firstLanguage
    get() = !AppPrefs.languageDone && LanguageConfig.SHOW_FIRST_LAUNCH

destination =
    if (firstLanguage) SplashDestination.LANGUAGE
    else SplashDestination.MAIN
```

There's still an `if`. There always will be. But it's one, and you can read it.

## It never stops at four

Once an app starts building its own Android, it keeps going:

| Built by hand | What it really does | What was there already |
|---|---|---|
| The base class pads the screen for the system bars | 17 of the 21 screens pad themselves again | One pipe for every screen, and `insets = Insets.NONE` for the exception |
| A timeout, made of a `Handler`, a counter and a flag | After 120 seconds it writes a log and stops itself. The request carries on | Kotlin's `withTimeoutOrNull` |
| A system broadcast, to show the app's own update dialog | On Android 13 and up it's registered as exported, so other apps can send it too | A function call: `RemoteConfig.onApplied { ... }` |
| A loader, a fallback and four states in each banner screen | Four screens of 375 to 441 lines, and each bug is fixed four times | `Ads.banner(this, AdPlacements.home, binding.homeBanner)` |

Each one was more work than the simple way. That's the sad part.

## How it ends

Nobody plans the rewrite. It arrives like this:

```story in order
Day one | It looks great. Everybody is impressed. |
Month two | A new screen doesn't fit, so the base class gets a flag. |
Month six | A small fix breaks two other screens. Only one person knows why. |
Year one | That person leaves. Every change starts with "don't touch that". |
The end | "Let's rewrite it." Months of work, and the user gets the same app. |
```

**Simple code gets changed. Fancy code gets replaced.** In an artisan app a screen is a normal Android screen, and each job has one place. When a
part gets old, you replace that part, and the rest of the app doesn't notice.

## The house rules

Six sentences, and you know how an artisan app is written:

```story
Android's name wins | If Android has a word for it, use that word. | onCreate, startActivity
Say only what's different | A normal screen asks for nothing. | screenConfig.copy(keepScreenOn = true)
One job, one place | A bug is fixed once. | Ads.banner(...)
No global flags | Every answer has one address. | AppPrefs.languageDone
Every line has a purpose | It does something Android doesn't, or it goes. | open(Routes.EDITOR, "id" to photo.id)
No empty methods | A base class gives. It doesn't hand out homework. |
```

## A good tool has a real job

"Don't reinvent" isn't "don't use anything". Some tools exist because something really was missing.

[Event Box](https://github.com/JpOriginDev/event-box) is one. You tap Save in PhotoCraft. Did the event fire? Was the name right? Logcat needs a
cable, and your tester doesn't have one. The Firebase reports can take hours. **Event Box shows the event on the phone, as you tap.** It solves one
very specific problem, and Android has nothing for it.

So artisan doesn't write its own. It sets the good one up:

```live
make:firebase
```

```story in order
It's there | Added and wired. There's no setup to copy. | artisan make:firebase
It just works | Your event goes to Firebase and to the box, from one line. | firebaseEvent("editor_save_click")
Users never see it | One switch, before the release. | AppConfig.EVENT_BOX = false
It stays fresh | One command brings the newest version. | artisan event:box
```

The other tools are in the box for the same reason. Each has one hard job, and artisan does the wiring:

| The tool | Its job | Set up by |
|---|---|---|
| Room | A database that checks your queries when you build | `make:database` |
| Retrofit | Turns a web API into Kotlin functions | `make:network` |
| Firebase | Events, crashes and remote values | `make:firebase` |
| Timber | Logs with the right tag, in debug builds only | `make:firebase` |
| Google's ad SDK | The only way to show its ads | `make:ads` |

Put the two next to each other. A helper that renames `startActivity` answers a question nobody asked. Event Box answers one you couldn't answer
before. **One has a purpose, the other has syntax.** More on choosing: [when a library is the right call](#/architecture/not-a-library#when-a-library-is-the-right-call).

## Our own code needs a purpose too

Sometimes Android has no answer, and no tool does it either. Then we write it. `ActivityStack` is ours, and it exists for one very specific job:
**closing the screens you choose.**

On the first run, PhotoCraft goes from the splash to the language screen to Main. Once Main is open, Back must not lead to the language screen again.
And when the splash opens a second time, from a notification for example, the user should land on the Main that's already there, not on a second one.

Android closes the screen you're in with `finish()`, and all of them with `finishAffinity()`. Intent flags bring you back to one screen. But it has no short
answer to "is Main open?", or to "close these two and keep the rest". `ActivityStack` has:

```kotlin title="Main is already open: go back to it"
if (ActivityStack.isOpen(MainActivity::class.java)) {
    ActivityStack.finishAllExcept(MainActivity::class.java)
}
```

It has a few more, and each one says what it does:

```kotlin title="You choose what closes"
// close these two, keep the rest
ActivityStack.finish(
    CropActivity::class.java,
    FilterActivity::class.java,
)

// back to Main, close everything else
ActivityStack.finishAllExcept(MainActivity::class.java)
```

Why isn't this No-Purpose Code?

- **You can say its job in one sentence.** It closes the screens you choose.
- **It speaks Android.** `finish` is still called `finish`.
- **It's one small file.** It comes with `make:ads`, and it never keeps a closed screen in memory.
- **Take it away, and something is missing.** The splash and the language screen would each need their own version.

And when you only want to close the screen you're in? Then `finish()` is enough, and `ActivityStack` stays out of it.

## "But artisan has a base Activity too"

It does. And a logger, and a navigator. The difference is what you have to learn before you can read a screen.

- `onCreate` is still `onCreate`. `startActivity` still works. Nothing you know about Android stops being true.
- What artisan adds has no Android name, because Android doesn't do it: house rules for every screen, routes between modules.
- It's plain Kotlin in your project. Open `BaseActivity.kt` and read it: it has no `if` for a screen.

## The honest bill

artisan isn't free. A screen is five files, and ads are a whole module. On the first day, that's more code than you'd write yourself.

But there are two kinds of extra code. **Boilerplate with a purpose is the same everywhere, so you read it once. No-Purpose Code is
different everywhere, so you read it every time.**

| | No-Purpose Code | artisan's boilerplate |
|---|---|---|
| Day one | Fun to write | More files than you'd like |
| The tenth screen | Copy the ninth, with its bugs | One command, the shape you know |
| Somebody new joins | They learn your private Android | They know Android, so they can start |
| Android changes | Find every place that worked around it | Usually one file |
| Two years later | You rewrite the whole app | You change one file |

For a demo you'll throw away, write whatever is fun. An app people use is read far more often than it's written, and that's where the simple way pays you back.

## Before you write something clever

::: steps
1. **Does Android or Kotlin have it?** Search first. Ten minutes there can save ten files here.
2. **Does a good tool already do it?** Set that up instead of writing a small copy.
3. **Does mine do more than rename?** If it only gives Android a new name, delete it.
4. **Can somebody new read it in one sitting?** If they need you beside them, it isn't clever yet.
:::

Four good answers? Then write it, once, in one place, and be proud of it. That's how `ActivityStack` got in. When it's about how a screen behaves, that place is
[a pipe](#/architecture/pipeline).

## From here

[House Rules](#/architecture/override) shows how a screen says what's different about it.
[Why the Artisan Way](#/guide/artisan-way) follows one app for a year, and shows when the boilerplate pays back.
