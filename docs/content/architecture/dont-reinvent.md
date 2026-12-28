# Don’t Reinvent Android

::: picture
Your phone is at 2%. Five friends around you have a charger, all USB-C. But your phone has its own special plug, because somebody thought it looked cool.
It's the same electricity. And your phone just died.
:::

Android is the USB-C. It already opens screens, starts them, pads them and prints your logs, and every Android developer knows how.
artisan doesn't build a second one. **It takes the work you repeat in every app, gives it one place and one name, and leaves the rest
to Android.**

> **Use** what Android has. **Generate** what you repeat. **Invent** only what's missing.

## No-Purpose Code

That special plug has a name here: **No-Purpose Code**. Fancy syntax that solves no real issue. **It looks great on day one, and it ends in a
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

This is the worst one. The others waste your time. **Global flags make code hell to read.**

```kotlin title="Constants.kt, no-purpose code"
object Constants {
    var isIntentNext = false
    var pauseResume = false
    var isShowingAd = false
    var isInterLoadFromLang = false
    var languageScreenSkipDoneFromSplash = false
}
```

```kotlin title="SplashActivity.kt, no-purpose code"
if (Constants.languageScreenSkipDoneFromSplash) {
    if (!Constants.isIntentNext) openMain()
} else if (!Constants.pauseResume) {
    if (!Constants.isShowingAd) openLanguage()
}
```

Now answer one simple question: **which screen opens?** You can't. Nobody can, not even the person who wrote it. The answer isn't in this file. It's in
every file that ever touched one of these flags, and in the order they ran.

Then read the names. *Language screen skip done from splash.* Skipped, or done? Is `true` good or bad? That isn't a name, it's a bug report squeezed into
a variable. And `pauseResume` is two opposite words. What does `false` mean?

It gets worse. After a while the flags start to **lie**:

```kotlin title="When the phone's screen turns off, no-purpose code"
Constants.isShowingAd = true   // there is no ad
```

No ad is showing. Somebody needed to stop one, found a flag that did it, and set it. Now `isShowingAd` means "an ad is showing, or the phone was locked, or
a dialog is open, or somebody tapped a link". From that day on, nobody can trust it, and everybody still has to check it.

| What a global flag does | What it costs you |
|---|---|
| Any file can change it | To understand one `if`, you read the whole app |
| It never says who changed it | You search, and get forty results. All of them look innocent |
| Somebody forgets to set it back | A bug that comes once a day, and never on your phone |
| Android closes the app in the background | Every flag is `false` again, and the user lands on the wrong screen |
| Each new one doubles the cases | Five flags are thirty-two combinations. You tested two |
| The fix is always one more flag | That's how you got five |

A flag like this isn't a shortcut. It's a decision nobody wanted to make, left lying in the middle of the room for everyone to trip over. **If you're about to
write `var isSomethingFromSomewhere`, stop.** You haven't solved the problem. You've hidden it.

**The house rule: every answer has one address.** By convention, the kind of question decides where the answer lives. You don't invent a flag, and you don't
search for one:

```story
Did it happen already? | Saved on the phone. It's still true tomorrow. | AppPrefs.languageDone
Does this app do it at all? | A switch in the config folder, set before you build. | LanguageConfig.SHOW_FIRST_LAUNCH
What is this screen doing? | In the screen's own State. No other screen can touch it. | state.destination
What does the next screen need? | Handed over when you open it. | open(Routes.EDITOR, "id" to photo.id)
May this user go in? | A guard at the door, not an if in every screen. | behind(PremiumGuard) { ... }
```

So which screen opens? Ask the splash. It answers in one place, and it reads like a sentence:

```kotlin title="SplashViewModel.kt, with artisan"
val firstLanguage
    get() = !AppPrefs.languageDone && LanguageConfig.SHOW_FIRST_LAUNCH

destination =
    if (firstLanguage) SplashDestination.LANGUAGE
    else SplashDestination.MAIN
```

Two names, one `if`, and no other file to open. A new developer answers the question in ten seconds.

### The screen nobody wants to open

Put it all together, and this is where it leads. The first version of the editor had a photo and a button. Then the flags came, and the ad code, and the
bars, and a check for each of them. The main screen of this app has 958 lines, and that's a small one. Most of us have met the others: a simple
screen with **two thousand lines. Three thousand. Five.**

You know how it feels. You scroll for a minute to find `onCreate`. You change one line, hold your breath, and run the app. Nobody reviews it, because nobody
can. New work goes to whoever complains least. **Code that hurts to look at doesn't get fixed. It only gets longer.**

And the screen itself is still a photo and a button. With artisan, that's what the file says:

```kotlin title="EditorActivity.kt, with artisan"
binding.save.onClick   { viewModel.onAction(EditorAction.Save) }
binding.export.onClick { viewModel.onAction(EditorAction.Export) }

Ads.banner(this, AdPlacements.editor, binding.editorBanner)

viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
    binding.photo.alpha    = state.brightness
    binding.save.isEnabled = state.canSave
}.launchIn(lifecycleScope)
```

Read it aloud. *On save, save. On export, export. Show the banner. When something changes, draw it.* **It reads like a poem**, and somebody who has never
seen this app can tell you what the screen does.

The other thousands of lines didn't move to a cleverer place. Each went to its own address, once, for every screen:

```story
Loading an ad, and the fallback | In the ads module. The screen says which one, and where. | Ads.banner(...)
Bars, brightness, rotation | A house rule, and one line for the exception. | screenConfig.copy(...)
What to do on a tap | In the ViewModel, where a test can reach it. | onAction(action)
What the screen shows right now | One State, instead of a pile of flags. | EditorState
Opening the next screen | One map of the whole app. | open(Routes.PREVIEW)
```

## It never stops there

Once an app starts building its own Android, it keeps going:

| Built by hand | What it really does | What was there already |
|---|---|---|
| The base class pads the screen for the system bars | 17 of the 21 screens pad themselves again | One pipe for every screen, and `insets = Insets.NONE` for the exception |
| A timeout, made of a `Handler`, a counter and a flag | After 120 seconds it writes a log and stops itself. The request carries on | Kotlin's `withTimeoutOrNull` |
| A system broadcast, to show the app's own update dialog | On Android 13 and up it's registered as exported, so other apps can send it too | A function call: `RemoteConfig.onApplied { ... }` |
| A loader, a fallback and four states in each banner screen | Four screens of 375 to 441 lines, and each bug is fixed four times | `Ads.banner(this, AdPlacements.home, binding.homeBanner)` |

Each one was more work than the simple way. That's the sad part.

## It takes your freedom

Android gives you a lot of freedom. A needless abstraction takes it away, and calls that "simpler". **First it squeezes the framework. Then it
squeezes you.**

| You want to | Android says | The wrapper says |
|---|---|---|
| Send an id to the next screen | `putExtra("id", photo.id)` | `startIntent(EditorActivity::class.java)` has no room for it |
| Get a picked photo back | `registerForActivityResult(...)` | It never heard of results |
| Do something before the layout is set | Write it above `setContentView` | The base class already called it |
| Write one screen in Compose | `setContent { ... }` | Every screen must have a `ViewBinding` |

None of these is a special wish. They're a normal Tuesday. Android could do all of them on the day you started, and now you have two choices: go around
the wrapper, or make it bigger. So it gets one more parameter, then one more, until it's a bad copy of the thing it was hiding.

**A good tool adds a door. A bad one builds a wall.** That's the test for everything artisan generates:

```story
You need something else | It's a normal Activity. Write normal Android, today. | onCreate(...)
One screen is different | Say it in that screen. The others don't notice. | screenConfig.copy(...)
You don't like how it works | The file is in your project. Open it and change it. | BaseActivity.kt
```

You can always walk past artisan's code and use Android directly. Nothing breaks, and nobody has to ask for permission.

## The swamp

Bad code is a swamp. You step in with one foot. You push to get out, and you sink deeper. Every push is honest
work, and every push makes it worse.

<figure class="swamp">
<svg viewBox="0 0 640 300" role="img" aria-label="A developer stands in a swamp, holding a laptop up high. With every flag and every copied method that falls in, the developer sinks deeper, until only the laptop is left above the mud.">
<g class="dd-dev">
<path class="dd-leg" d="M308 168V212M332 168V212"/>
<path class="dd-arm dd-wave" d="M300 122L276 146"/>
<path class="dd-arm" d="M340 122L376 82"/>
<rect class="dd-shirt" x="294" y="110" width="52" height="66" rx="15"/>
<circle class="dd-skin" cx="320" cy="86" r="21"/>
<path class="dd-hair" d="M298 86a22 22 0 0 1 44 0c-8-9-30-12-44 0z"/>
<circle class="dd-eye" cx="313" cy="90" r="2.4"/><circle class="dd-eye" cx="328" cy="90" r="2.4"/>
<g class="dd-laptop"><rect x="350" y="38" width="56" height="36" rx="4"/><path d="M342 78H414"/><text x="378" y="62">{ }</text></g>
</g>
<g class="dd-tag" style="--n:0"><rect x="70" y="150" width="170" height="36" rx="8"/><text x="155" y="174">isFromSplash</text></g>
<g class="dd-tag" style="--n:1"><rect x="422" y="150" width="212" height="36" rx="8"/><text x="528" y="174">initDataCollect() {}</text></g>
<g class="dd-tag" style="--n:2"><rect x="40" y="150" width="210" height="36" rx="8"/><text x="145" y="174">isShowingAd = true</text></g>
<g class="dd-tag" style="--n:3"><rect x="420" y="150" width="180" height="36" rx="8"/><text x="510" y="174">+ one more flag</text></g>
<path class="dd-mud" d="M-80 200q20-10 40 0t40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0 40 0V310H-80z"/>
<g class="dd-bubbles"><circle cx="262" cy="222" r="6"/><circle cx="384" cy="230" r="4"/><circle cx="350" cy="218" r="5"/></g>
<text class="dd-cap" style="--n:0" x="320" y="272">Day one: looks great</text>
<text class="dd-cap" style="--n:1" x="320" y="272">A flag, to fix it</text>
<text class="dd-cap" style="--n:2" x="320" y="272">Everybody copies it</text>
<text class="dd-cap" style="--n:3" x="320" y="272">Don't touch that!</text>
<text class="dd-cap" style="--n:4" x="320" y="272">Rewrite it all</text>
</svg>
</figure>

**Fancy code without a convention is never only yours.** It becomes the rule for everybody after you, and nobody ever agreed to it. The next developer may
know better, and it doesn't help. The base class demands `initDataCollect`, so they write an empty one. The ads look at `isShowingAd`, so they set it
too. The code forces them to write bad code.

```story in order
Somebody has a clever idea | There's no convention, so it goes in. |
The next developer needs a screen | That's the only example there is. They copy it. |
Now it's "how we do it here" | Twenty screens do it, so it must be right. |
It breaks | A real fix means twenty screens. A flag means one line. They add the flag. |
The next developer needs a screen | Back to step two. |
```

Look at the app from this page: 21 screens with the same empty method, and one flag set from 59 places in 21 files. Nobody ever decided that.
Everybody copied. Those weren't bad developers. Good ones sink just as deep. **Blame the ground, not the person.**

### Firm ground

You can't stop people from copying what's already there, and you shouldn't try. Give them something good to copy:

```live
make:screen preview
```

The next developer needs a screen, and the example is a clean one. So theirs is clean too, and so is the one after that. It's the same loop, and now it
carries you up. **Bad code spreads by copying. So does good code.** The convention decides which one.

Already in the swamp? Don't fight all of it. Write the next screen the clean way, and move an old one when you have to touch it anyway. One firm step,
then the next.

## How it ends

And if nobody finds firm ground? Nobody plans the rewrite. It arrives like this:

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
