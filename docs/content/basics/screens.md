# Screens

::: demo
Gallery, Editor and Preview are three screens of five files each. The editor's slider sends `EditorAction.Brightness`, `EditorViewModel` updates `EditorState`, and the screen draws it. Built in [step 2](#/build/screens).
:::

Every screen is an Activity on `BaseActivity`, a ViewModel on `BaseViewModel`, a State and an Action, with an XML
layout and view binding. The base classes live in `:core:platform:base`, so the app and any feature module have
them through bootstrap.

## How it connects

```flow
EditorActivity : BaseActivity --attachBaseContext--> AppLocale.wrap // the saved language, before the first frame
  --screenConfig--> Ads.setNoAppOpenOn | "the bars"
EditorActivity --onAction(EditorAction.Save)--> EditorViewModel : BaseViewModel<EditorState, EditorAction, Nothing>
  --onStart()--> "loads the data, the first time the state is collected"
EditorViewModel --_state.update { }--> state: StateFlow<EditorState> --flowWithLifecycle--> "the Activity draws it"
```

## Add a screen

One command writes the whole set (Activity, ViewModel, State, Action, Event, the layout with view binding, the
manifest entry, its title in every language folder, its events in `event.md`):

```sh
artisan make:screen preview                   # asks the module when there are several
artisan make:screen gallery --context         # its ViewModel gets the Application (BaseAndroidViewModel)
artisan make:feature editor                   # a whole feature: its own module in a multi-module app
```

See [Modules and features](#/architecture/modules). By hand, it's these steps:

::: steps
### The State and the Action

```kotlin
data class EditorState(val title: String = "", val saving: Boolean = false)

sealed interface EditorAction {
    data class Rename(val title: String) : EditorAction
    data object Save : EditorAction
}
```

### The ViewModel

```kotlin
class EditorViewModel(
    private val handle: SavedStateHandle,          // the Intent's extras, kept through process death
) : BaseViewModel<EditorState, EditorAction, Nothing>(EditorState(title = handle["title"] ?: "")) {
    // loads the data by itself the first time the screen shows: the Activity has no load call
    override suspend fun onStart() {
        _state.update { it.copy(title = repo.loadTitle()) }
    }

    override fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.Rename -> _state.update { it.copy(title = action.title) }
            EditorAction.Save -> { firebaseEvent("editor_save_click"); /* save */ }
        }
    }
}
```

### How `state` and `onStart()` run

The base class gives `state` a sensible default: `_state` with `onStart()` in front, shared with `stateIn`.

```kotlin
// BaseViewModel
protected val _state = MutableStateFlow(initial)        // what the ViewModel changes

open val state: StateFlow<S> by lazy {                  // what the screen draws: a new StateFlow, returned by stateIn
    val config = viewModelConfig
    (if (config.loadOnStart) _state.onStart { onStart() } else _state)
        .stateIn(viewModelScope, config.sharing.started(config.stopTimeoutMs), initial)
}
```

`onStart()` is part of the flow, so it runs when the screen starts collecting `state`, not when the ViewModel is made.
With the default (`WHILE_VISIBLE`, 5 s):

```text
screen opens        first collect      -> onStart() runs -> the state reaches the screen
rotation (< 5 s)    collector leaves,  -> state stays alive -> onStart() does NOT run again
                    comes back
out of sight > 5 s  last collector      -> the state stops; a load still running is cancelled
next time it shows  collects again      -> onStart() runs again: fresh data
screen finished     ViewModel cleared   -> everything stops
```

### Take control when a screen needs it

The default fits most screens. When one doesn't, change it in that ViewModel only, from light to full:

```kotlin
// one switch, like screenConfig (see ViewModelConfig below)
override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)   // a heavy fetch: load once
override val viewModelConfig get() = super.viewModelConfig.copy(loadOnStart = false)          // a button loads

// the whole chain: mix in another flow, pick the initial value
override val state: StateFlow<GalleryState> =
    combine(_state, settings.sortOrder) { s, order -> s.copy(items = s.items.sortedBy(order)) }
        .onStart { load() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _state.value)
```

The Activity doesn't change either way: it collects `viewModel.state`.

### The Activity

```kotlin
class EditorActivity : BaseActivity() {
    private lateinit var binding: ActivityEditorBinding
    private val viewModel by screenViewModel { handle -> EditorViewModel(handle) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)   // BaseActivity pads it for the bars (ScreenConfig.insets)

        binding.save.onClick { viewModel.onAction(EditorAction.Save) }
        viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
            binding.title.text = state.title
        }.launchIn(lifecycleScope)
    }
}
```

### The manifest, the strings, the events

```xml
<activity android:name=".feature.editor.EditorActivity" />
```

Add its strings to `values/strings.xml` and the 11 `values-xx` folders (`artisan check:strings` lists what's missing).
Add its events to `event.md` (`artisan check:events` compares).

### Open it

```kotlin
start<EditorActivity>()                                        // common
open(Routes.EDITOR, "id" to id)                                // from another module: by its route (navigation/routes.kt)
startWith<EditorActivity>(Screen.FADE) { putExtra("id", id) }   // anim: with a transition
Ads.inter(this, "editor_export") { start<PreviewActivity>() }  // an interstitial first
```

Which screen a route opens, and what it takes, is in [Navigation](#/architecture/navigation).
:::

## `ScreenConfig`

Both configs follow [The Override](#/architecture/override): defaults everywhere, one line where a screen differs.
Each `ScreenConfig` setting is done by one pipe in the base module; a new behaviour is `artisan make:pipe <name>`
([the Screen Pipeline](#/architecture/override)).

A screen changes what `BaseActivity` does by overriding one property. Every default is what a plain screen wants:
set only what this screen needs.

```kotlin
override val screenConfig get() = super.screenConfig.copy(showAppOpenAd = false)

// a video player
override val screenConfig get() = super.screenConfig.copy(
    orientation = Orientation.LANDSCAPE,
    systemBars = SystemBars.IMMERSIVE,
    themeLock = ThemeLock.ALWAYS_DARK,
    keepScreenOn = true,
)
```

::: details Every field
| Field | Default | Values |
|---|---|---|
| `showAppOpenAd` | `true` | `false`: no app-open ad when the app comes back to this screen |
| `orientation` | `NOSENSOR` | `NOSENSOR` never turns · `SENSOR` follows the device (auto-rotate setting) · `PORTRAIT` · `LANDSCAPE` (either way up) |
| `systemBars` | `SHOWN` | `SHOWN` · `HIDE_NAVIGATION` · `HIDE_STATUS` · `IMMERSIVE` (both hidden; a swipe shows them for a moment) |
| `barIcons` | `AUTO` | `AUTO` follows the theme · `LIGHT` (a dark picture behind the bars) · `DARK` (a light picture) |
| `insets` | `ALL` | which bars pad the content: `ALL` · `TOP_ONLY` · `BOTTOM_ONLY` · `NONE` (the screen draws under the bars, or calls `edgeToEdge(view)` for one view) |
| `transition` | `null` | how the screen comes in and goes out, an anim `Screen`: `SLIDE` · `RISE` · `FADE` · `ZOOM` · `NONE`. `null`: the app-wide default |
| `themeLock` | `FOLLOW_APP` | `FOLLOW_APP` · `ALWAYS_DARK` (camera, video) · `ALWAYS_LIGHT`. The app's own mode doesn't change |
| `cutout` | `DEFAULT` | the notch: `DEFAULT` the window runs under it · `SHORT_EDGES` only in portrait · `NEVER` a black band. Matters with `insets = NONE` or hidden bars |
| `keyboard` | `RESIZE` | `RESIZE` the content shrinks above the keyboard · `PAN` the screen slides up · `SHOW_ON_OPEN` resize, and the keyboard opens with the screen |
| `brightness` | `SYSTEM` | `SYSTEM` · `MAX` while the screen is open (a QR code, a ticket) |
| `keepScreenOn` | `false` | `true`: the screen never dims or locks while this screen is open (a player, a reader) |
| `blockScreenshots` | `false` | `true`: no screenshots or screen recording, and a blank preview in Recents |
| `screenName` | `null` | the name in front of this screen's ad events (`editor_inter_show`). `null`: the class name, snake_case, without `Activity` |
:::

Splash, Language and Settings set `showAppOpenAd = false`. Language sets `insets = Insets.NONE` and pads its content
view itself, so the radar loader covers the bars too.

Edge-to-edge is on for every screen: `BaseActivity` applies it after `setContentView`. A screen doesn't call
`edgeToEdge` unless it pads one view of its own (`insets = Insets.NONE`).

No screen rotates. `make:app` writes `android:screenOrientation="nosensor"` for each activity, and `BaseActivity`
sets it again unless the screen sets another `orientation`. `nosensor` keeps the device's natural orientation (portrait on a phone)
and ignores the rotation sensor. On Android 16+, large screens (600dp and wider) ignore it: that's a platform rule.

## `ViewModelConfig`

What `ScreenConfig` is to the Activity, `ViewModelConfig` is to the ViewModel: switches for its `state`, every default
what a plain screen wants. Write it with `get()`, like `screenConfig`.

```kotlin
override val viewModelConfig get() = super.viewModelConfig.copy(sharing = StateSharing.ONCE)
override val viewModelConfig get() = super.viewModelConfig.copy(stopTimeoutMs = 30_000)   // a long call, then back
```

::: details Every field
| Field | Default | Values |
|---|---|---|
| `sharing` | `WHILE_VISIBLE` | `WHILE_VISIBLE` (`WhileSubscribed`): loads when the screen shows, again after `stopTimeoutMs` out of sight · `ONCE` (`Lazily`): loads at the first show, never again · `EAGER` (`Eagerly`): loads when the ViewModel is made, before the screen shows |
| `stopTimeoutMs` | `5_000` | `WHILE_VISIBLE` only: how long the state outlives the screen. 5 s covers a rotation |
| `loadOnStart` | `true` | `false`: `onStart()` doesn't run by itself; the screen starts with the initial state and a `Refresh` loads |
:::

## `BaseViewModel` and `BaseAndroidViewModel`

::: details Every member
| Member | What it is |
|---|---|
| `state` | a `StateFlow<S>` the screen draws, kept through rotation, theme and language changes. Open: override it for a chain of your own |
| `_state` | the ViewModel's writable copy: `_state.update { it.copy(...) }` |
| `viewModelConfig` | the state's switches (above) |
| `onStart()` | loads the screen's data. It runs by itself when the screen starts collecting the state, so there is no `savedInstanceState` check and no load call in the Activity. With the default it runs again after the screen has been gone for 5 s |
| `onAction(action)` | what the user did (a retry button sends `Refresh`, which calls the same load) |
| `event` | one-time things the screen handles once (a toast, a navigation), as a `Flow<E>` |
| `context` | `BaseAndroidViewModel` only: the Application (files, resources, a content resolver). Never an Activity, so nothing leaks |

A ViewModel that needs a Context extends `BaseAndroidViewModel<S, A, E>(app, initial)`; the rest is the same.
:::

## `screenViewModel { }`: the SavedStateHandle and the dependencies

No factory class to write. The lambda builds the ViewModel, once (not on every rotation):

```kotlin
private val viewModel by screenViewModel { handle -> EditorViewModel(handle) }
private val viewModel by screenViewModel { handle -> GalleryViewModel(application, handle) }    // BaseAndroidViewModel
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }  // a repository
```

- `handle` already holds the Intent's extras: `handle.get<String>("id")`. What you put in it survives process death:
  `handle["query"] = text`, `handle.getStateFlow("query", "")`.
- A dependency is a constructor parameter, so a test builds the ViewModel with `SavedStateHandle()` and a fake.
- The `Container` (in `:domain`) hands out the repositories a data module bound: see
  [The container](#/architecture/container).

## The language

`AppLocale` (in base) keeps the language in `AppPrefs.language` and applies it in `attachBaseContext`. No restart,
so no flash. `AppLanguage` (in the app) lists the 12 languages and their flags. On Android 13+, a language picked
in the system's per-app settings is taken over, both at start and while the app runs. See
[Languages](#/basics/languages) to add one.

## The screens make:app writes

| Screen | Package | What it shows |
|---|---|---|
| Splash | `feature/splash` | the splash ad, then Language or Main ([lifecycle](#/architecture/lifecycle#3-splash)) |
| Language | `feature/language` | 12 languages, a native, the radar loader on first launch |
| Main | `feature/main` | the empty shell: toolbar, banner, exit sheet, update check |
| Settings | `feature/settings` | language, theme sheet, share, rate, privacy, GDPR options. No ad |
| Update dialog | `feature/update` | the force update, on any screen, when `updateNow = yes` |
