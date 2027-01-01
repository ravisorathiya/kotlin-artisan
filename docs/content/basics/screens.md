# Screens

::: demo
Gallery, Editor and Preview are three screens of five files each. The editor's slider sends `EditorAction.Brightness`, `EditorViewModel` updates `EditorState`, and the screen draws it. Built in [step 2](#/build/screens).
:::

A screen starts small: one Activity that loads something and shows it. Then the phone is rotated and it loads again. The
user leaves halfway through a save. A second person adds a third way to do the same thing. Soon every screen in the app
works a little differently.

In an artisan app they all work the same way. The Activity draws, the ViewModel decides, and what's on screen is one
data class between them. `BaseActivity` and `BaseViewModel` (in `:core:platform:base`) do the parts that never change,
so your files hold only what makes this screen different.

## How it connects

```story in order
The screen opens | Already in the user's language, before the first frame. | attachBaseContext
It says how it's different | Most screens say nothing. | screenConfig
The ViewModel loads | Once, the first time somebody is looking. | onStart()
The user taps | The screen doesn't decide. It passes the wish on. | onAction(EditorAction.Save)
The state changes | One data class, one place. | _state.update { it.copy(saving = true) }
The screen draws it | And only while it's visible. | flowWithLifecycle
```

## Add a screen

You don't start from an empty file. One command writes the Activity, the ViewModel, the State, the Action, the Event
and the layout. It also adds the manifest entry, the title in every language folder and the events in `event.md`:

```sh
artisan make:screen preview
```

A whole [feature](#/architecture/modules), with a module of its own in a multi-module app, is `make:feature`:

```sh
artisan make:feature editor
```

The screen runs as it is. The rest of this section walks through what you just got, in the order you'd fill it in, with
PhotoCraft's editor as the example.

::: steps
### The State and the Action

Start with two questions. What can this screen show? What can the user do on it? The answers are the first two files:

```kotlin
data class EditorState(val title: String = "", val saving: Boolean = false)

sealed interface EditorAction {
    data class Rename(val title: String) : EditorAction
    data object Save : EditorAction
}
```

Every field has a default, so the screen has something to draw before anything is loaded. And reading `EditorAction`
tells you everything a user can do here, without opening the layout.

### The ViewModel

Now something has to turn an Action into a new State. That's the ViewModel's whole job:

```kotlin {7}
class EditorViewModel(
    private val handle: SavedStateHandle,
) : BaseViewModel<EditorState, EditorAction, Nothing>(EditorState(title = handle["title"] ?: "")) {

    override fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.Rename -> _state.update { it.copy(title = action.title) }
            EditorAction.Save -> firebaseEvent("editor_save_click")
        }
    }
}
```

The ViewModel never touches a view. It copies the state with one thing changed, and the screen follows. `handle` already
holds the Intent's extras, which is why the title can come from the screen that opened this one. `Nothing` says this
screen has no one-time events, like a toast. A screen that has them, and a repository that answers, is followed step by step in
[The Screen Cycle](#/basics/screen-cycle).

What about data that has to be loaded first? Take a repository in the constructor, and override `onStart()`:

```kotlin {3,6-8}
class EditorViewModel(
    private val handle: SavedStateHandle,
    private val repository: EditorRepository,
) : BaseViewModel<EditorState, EditorAction, Nothing>(EditorState()) {

    override suspend fun onStart() {
        _state.update { it.copy(title = repository.loadTitle()) }
    }
```

Nobody calls `onStart()`. It runs when the screen starts watching the state, so the Activity has no load call to forget.

### How `state` and `onStart()` run

That raises a fair question: if it runs when the screen starts watching, does it run again each time Android rebuilds
the Activity? No. The state stays alive for 5 seconds after the screen stops watching, and a rebuild is over long before
that:

```story in order
The screen opens | It starts watching the state, and `onStart()` runs. | onStart()
The screen is rebuilt | A rotation, a new theme or language. It's back within 5 seconds, so nothing loads again.
The user is away for longer | The state stops. A load that's still running is cancelled.
The user comes back | `onStart()` runs again, so the data is fresh. | onStart()
The screen is closed | The ViewModel is cleared, and everything stops.
```

There's no trick behind it. `BaseViewModel` runs `onStart()` next to `_state`, so the screen draws the loading too, and
shares the result with `stateIn`:

```kotlin title="core/platform/base/.../BaseViewModel.kt" {5}
protected val _state = MutableStateFlow(initial)

open val state: StateFlow<S> by lazy {
    val config = viewModelConfig
    (if (config.loadOnStart) _state.withLoad { onStart() } else _state)
        .stateIn(viewModelScope, config.sharing.started(config.stopTimeoutMs), initial)
}
```

So there are two of them: `_state` is the one your ViewModel changes, and `state` is the one the screen draws.

### Take control when a screen needs it

Loading again after 5 seconds suits most screens. A heavy download that never changes is different, and one line in that
ViewModel says so:

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)
```

The other switches are under [`ViewModelConfig`](#viewmodelconfig) below. When a switch isn't enough, `state` is open,
and you can write the whole chain. Here the gallery sorts again whenever the setting changes:

```kotlin
override val state: StateFlow<GalleryState> =
    combine(_state, settings.sortOrder) { s, order -> s.copy(items = s.items.sortedBy(order)) }
        .withLoad { load() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _state.value)
```

Either way, the Activity doesn't change. It watches `viewModel.state` and can't tell the difference.

### The Activity

With the deciding done elsewhere, two things are left for the Activity: send what the user did, and draw what comes back:

```kotlin {10,12-14}
class EditorActivity : BaseActivity() {
    private lateinit var binding: ActivityEditorBinding
    private val viewModel by screenViewModel { handle -> EditorViewModel(handle) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.save.onClick { viewModel.onAction(EditorAction.Save) }

        viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
            binding.title.text = state.title
        }.launchIn(lifecycleScope)
    }
}
```

Line 10 is the way in, and lines 12 to 14 are the way out. A new button is one more line like the first, and a new field
is one more line inside the second. You also won't find any code for the status bar here: `BaseActivity` pads the content
after `setContentView`.

### The manifest, the strings, the events

`make:screen` did these three for you. If you add a screen by hand, Android needs to know the Activity exists:

```xml
<activity android:name=".feature.editor.EditorActivity" />
```

Its texts go in `values/strings.xml` and the 11 `values-xx` folders, and its events go in `event.md`. You don't have to
keep track of what's missing, because two commands do:

```sh
artisan check:strings
artisan check:events
```

### Open it

The screen is ready, so open it from another one:

```kotlin
start<EditorActivity>()
```

With a transition and an extra, which arrives in the ViewModel's `handle`:

```kotlin
startWith<EditorActivity>(Screen.FADE) { putExtra("id", id) }
```

After an interstitial ad:

```kotlin
Ads.inter(this, "editor_export") { start<PreviewActivity>() }
```

These lines name the Activity, so they only work when you can see it. A screen in another feature module can't, so it
asks for a route:

```kotlin
open(Routes.EDITOR, "id" to id)
```

Which screen a route opens, and what it takes, is in [Navigation](#/architecture/navigation).
:::

::: agent
The screen is there, and empty. Say what it should show, and hand it over:

```sh
artisan prompt gallery "show my photos in a grid"
```
:::

## `ScreenConfig`

So far the editor behaves like every other screen. What if it shouldn't? Say an app-open ad must not cover a photo that's
being edited. The screen says how it's different, and nothing else:

```kotlin
override val screenConfig get() = super.screenConfig.copy(showAppOpenAd = false)
```

A screen that's different in more ways lists them. A video player could look like this:

```kotlin
override val screenConfig get() = super.screenConfig.copy(
    orientation = Orientation.LANDSCAPE,
    systemBars = SystemBars.IMMERSIVE,
    themeLock = ThemeLock.ALWAYS_DARK,
    keepScreenOn = true,
)
```

There's nothing to undo when the screen closes, because each setting belongs to this screen only. This idea, a default
everywhere and one line where a screen differs, is [House Rules](#/architecture/override).

::: details Every field
| Field | Default | Values |
|---|---|---|
| `showAppOpenAd` | `true` | `false`: no app-open ad when the app comes back to this screen |
| `orientation` | `NOSENSOR` | `NOSENSOR` never turns · `SENSOR` follows the device (auto-rotate setting) · `PORTRAIT` · `LANDSCAPE` (either way up) |
| `systemBars` | `SHOWN` | `SHOWN` · `HIDE_NAVIGATION` · `HIDE_STATUS` · `IMMERSIVE` (both hidden; a swipe shows them for a moment) |
| `barIcons` | `AUTO` | `AUTO` follows the theme · `LIGHT` (a dark picture behind the bars) · `DARK` (a light picture) |
| `insets` | `ALL` | Which bars pad the content: `ALL` · `TOP_ONLY` · `BOTTOM_ONLY` · `NONE` (the screen draws under the bars, or calls `edgeToEdge(view)` for one view) |
| `transition` | `null` | How the screen comes in and goes out, an anim `Screen`: `SLIDE` · `RISE` · `FADE` · `ZOOM` · `NONE`. `null`: the app-wide default |
| `themeLock` | `FOLLOW_APP` | `FOLLOW_APP` · `ALWAYS_DARK` (camera, video) · `ALWAYS_LIGHT`. The app's own mode doesn't change |
| `cutout` | `DEFAULT` | The notch: `DEFAULT` the window runs under it · `SHORT_EDGES` only in portrait · `NEVER` a black band. Matters with `insets = NONE` or hidden bars |
| `keyboard` | `RESIZE` | `RESIZE` the content shrinks above the keyboard · `PAN` the screen slides up · `SHOW_ON_OPEN` resize, and the keyboard opens with the screen |
| `brightness` | `SYSTEM` | `SYSTEM` · `MAX` while the screen is open (a QR code, a ticket) |
| `keepScreenOn` | `false` | `true`: the screen never dims or locks while this screen is open (a player, a reader) |
| `blockScreenshots` | `false` | `true`: no screenshots or screen recording, and a blank preview in Recents |
| `screenName` | `null` | The name in front of this screen's ad events (`editor_inter_show`). `null`: the class name, snake_case, without `Activity` |
:::

Splash, Language and Settings already set `showAppOpenAd = false`. Language also sets `insets = Insets.NONE` and pads its
content itself, so the radar loader covers the bars too. That's the only case where a screen calls `edgeToEdge`:
everywhere else, `BaseActivity` has done it.

::: info No screen rotates
`make:app` writes `android:screenOrientation="nosensor"` for each activity, and `BaseActivity` sets it again unless the
screen picks another `orientation`. A phone stays in portrait. On Android 16 and up, large screens (600dp and wider)
ignore this: that's a platform rule.
:::

And if the setting you need isn't in the list? Each one is done by a single pipe, and `artisan make:pipe <name>` adds
yours. See [the Screen Pipeline](#/architecture/pipeline).

## `ViewModelConfig`

What `ScreenConfig` is to the Activity, `ViewModelConfig` is to the ViewModel. You've seen `sharing`. This one keeps the
state for 30 seconds, for a user who takes a call and comes back:

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(stopTimeoutMs = 30_000)
```

And this one waits for a button instead of loading by itself:

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(loadOnStart = false)
```

Write both configs with `get()`, as above.

::: details Every field
| Field | Default | Values |
|---|---|---|
| `sharing` | `WHILE_VISIBLE` | `WHILE_VISIBLE` (`WhileSubscribed`): loads when the screen shows, again after `stopTimeoutMs` out of sight · `ONCE` (`Lazily`): loads at the first show, never again · `EAGER` (`Eagerly`): loads when the ViewModel is made, before the screen shows |
| `stopTimeoutMs` | `5_000` | `WHILE_VISIBLE` only: how long the state outlives the screen. 5 s covers a rotation |
| `loadOnStart` | `true` | `false`: `onStart()` doesn't run by itself; the screen starts with the initial state and a `Refresh` loads |
:::

## `BaseViewModel` and `BaseAndroidViewModel`

Most ViewModels extend `BaseViewModel`. One that reads files or resources needs a Context, and an Activity's would leak.
`BaseAndroidViewModel` gives it the Application's instead, and the rest is the same. Ask for it when you make the screen:

```sh
artisan make:screen gallery --context
```

::: details Every member
| Member | What it is |
|---|---|
| `state` | A `StateFlow<S>` the screen draws, kept through rotation, theme and language changes. Open: override it for a chain of your own |
| `_state` | The ViewModel's writable copy: `_state.update { it.copy(...) }` |
| `viewModelConfig` | The state's switches (above) |
| `onStart()` | Loads the screen's data. It runs by itself when the screen starts collecting the state, so there is no `savedInstanceState` check and no load call in the Activity. With the default it runs again after the screen has been gone for 5 s |
| `onAction(action)` | What the user did (a retry button sends `Refresh`, which calls the same load) |
| `event` | One-time things the screen handles once (a toast, a navigation), as a `Flow<E>` |
| `context` | `BaseAndroidViewModel` only: the Application (files, resources, a content resolver). Never an Activity, so nothing leaks |

A ViewModel that needs a Context extends `BaseAndroidViewModel<S, A, E>(app, initial)`; the rest is the same.
:::

## `screenViewModel { }`: the SavedStateHandle and the dependencies

A ViewModel with constructor parameters normally needs a factory class. Here the lambda is the factory. It runs once, not
on every rotation:

```kotlin
private val viewModel by screenViewModel { handle -> EditorViewModel(handle) }
```

When the ViewModel takes a repository, [the container](#/architecture/container) hands it over:

```kotlin
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }
```

And a `BaseAndroidViewModel` takes the Application first:

```kotlin
private val viewModel by screenViewModel { handle -> GalleryViewModel(application, handle) }
```

In all three, `handle` does more than carry the extras. What you put in it survives even when Android kills the app in the
background, so a half-typed search is still there when the user comes back:

```kotlin
handle["query"] = text
val query = handle.getStateFlow("query", "")
```

## Test it without a phone

Because everything arrives through the constructor, a test builds the same ViewModel with a fake. Every screen artisan
writes brings its test:

```kotlin title="EditorViewModelTest.kt"
@get:Rule
val screen = ScreenRule { handle -> EditorViewModel(handle, repo) }

@Test
fun `a failed load can be tried again`() = screen.test {
    repo.fails = true
    start()
    repo.fails = false
    send(EditorAction.Refresh)
    assertThat(state.error).isNull()
}
```

```sh
artisan test editor
```

It fails? The last line of the output is a prompt for your agent: [test](#/commands/checks#test).

## The language

Every screen opens in the user's language, and none of them has code for it. `AppLocale` keeps the choice in
`AppPrefs.language` and applies it in `attachBaseContext`, before the first frame, so there's no restart and no flash. On
Android 13 and up, a language picked in the phone's own settings is taken over too.

The 12 languages and their flags are in `AppLanguage`, in the app. To add one, see [Languages](#/basics/languages).

## The screens make:app writes

| Screen | Package | What it shows |
|---|---|---|
| Splash | `feature/splash` | The splash ad, then Language or Main ([lifecycle](#/architecture/lifecycle#3-splash)) |
| Language | `feature/language` | 12 languages, a native, the radar loader on first launch |
| Main | `feature/main` | The empty shell: toolbar, banner, exit sheet, update check |
| Settings | `feature/settings` | Language, theme sheet, share, rate, privacy, GDPR options. No ad |
| Update dialog | `feature/update` | The force update, on any screen, when `updateNow = yes` |

## What it affects

The five files of a screen know each other, and a few others know the screen:

| You change | It also changes | Look at it with |
|---|---|---|
| A new `EditorAction` | The ViewModel: its `when` doesn't compile until it handles it | `artisan app:install` |
| The ViewModel's constructor | The Activity's `screenViewModel { }`, the test, and [the container](#/architecture/container) when it's a new type | `artisan check:health` |
| The Activity's class name | The manifest, its line in [`routes.kt`](#/architecture/navigation), and the names of its ad events | `artisan route:list` |
| `screenName` | The screen's ad events, and nothing the user sees | `artisan check:events` |
| An extra's name, like `"id"` | Everybody who opens the screen, and `handle["id"]` in the ViewModel | `artisan route:list` |
| `sharing` or `stopTimeoutMs` | When `onStart()` runs again, so how fresh the data is | The screen itself: leave it, wait, come back |
| `insets` to `NONE` | Your layout is under the system bars now, and has to make room itself | `artisan app:shot editor` |
| `BaseActivity` or `BaseViewModel` | Every screen. For one screen, use its [`screenConfig`](#/architecture/override) | `artisan test` |

## From here

The editor opens, draws and saves, but its data has to come from somewhere: a server ([Network](#/basics/network)) or the
phone itself ([Database](#/basics/database)). Once you have a few screens, [Navigation](#/architecture/navigation) shows
how they open each other without knowing each other.
