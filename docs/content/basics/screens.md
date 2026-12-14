# Screens

Every screen is an Activity on `BaseActivity`, a ViewModel on `BaseViewModel`, a State and an Action, with an XML
layout and view binding. The base classes live in `:core:platform:base`, so the app and any feature module have
them through bootstrap.

## How it connects

```text
EditorActivity : BaseActivity ── attachBaseContext ──▶ AppLocale.wrap (the saved language, before the first frame)
       │                       ── screenConfig ──────▶ Ads.setNoAppOpenOn, the bars
       │ onAction(EditorAction.Save)
       ▼
EditorViewModel : BaseViewModel<EditorState, EditorAction, Nothing>
       │ onStart()  ── the first time the state is collected: loads the data
       │ _state.update { ... }
       ▼
state: StateFlow<EditorState> ── flowWithLifecycle ──▶ the Activity draws it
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
open(Routes.EDITOR)                                            // from another module: by its route (Navigator)
startWith<EditorActivity>(Screen.FADE) { putExtra("id", id) }   // anim: with a transition
Ads.inter(this, "main_open_editor") { start<EditorActivity>() } // an interstitial first
```
:::

## `ScreenConfig`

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

Splash, Language and Settings set `showAppOpenAd = false`. Language sets `insets = Insets.NONE` and pads its content
view itself, so the radar loader covers the bars too.

Edge-to-edge is on for every screen: `BaseActivity` applies it after `setContentView`. A screen doesn't call
`edgeToEdge` unless it pads one view of its own (`insets = Insets.NONE`).

No screen rotates. `make:app` writes `android:screenOrientation="nosensor"` for each activity, and `BaseActivity`
sets it again unless the screen sets another `orientation`. `nosensor` keeps the device's natural orientation (portrait on a phone)
and ignores the rotation sensor. On Android 16+, large screens (600dp and wider) ignore it: that's a platform rule.

## `BaseViewModel` and `BaseAndroidViewModel`

| Member | What it is |
|---|---|
| `state` | a `StateFlow<S>` the screen draws, kept through rotation, theme and language changes |
| `_state` | the ViewModel's writable copy: `_state.update { it.copy(...) }` |
| `onStart()` | loads the screen's data. It runs by itself the first time the state is collected, so there is no `savedInstanceState` check and no load call in the Activity. It runs again only after the screen has been gone for 5 s |
| `onAction(action)` | what the user did (a retry button sends `Refresh`, which calls the same load) |
| `event` | one-time things the screen handles once (a toast, a navigation), as a `Flow<E>` |
| `context` | `BaseAndroidViewModel` only: the Application (files, resources, a content resolver). Never an Activity, so nothing leaks |

A ViewModel that needs a Context extends `BaseAndroidViewModel<S, A, E>(app, initial)`; the rest is the same.

## `screenViewModel { }`: the SavedStateHandle and the dependencies

No factory class to write. The lambda builds the ViewModel, once (not on every rotation):

```kotlin
private val viewModel by screenViewModel { handle -> EditorViewModel(handle) }
private val viewModel by screenViewModel { handle -> GalleryViewModel(application, handle) }    // BaseAndroidViewModel
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Locator.get()) }  // a repository
```

- `handle` already holds the Intent's extras: `handle.get<String>("id")`. What you put in it survives process death:
  `handle["query"] = text`, `handle.getStateFlow("query", "")`.
- A dependency is a constructor parameter, so a test builds the ViewModel with `SavedStateHandle()` and a fake.
- `Locator` (in `:domain`) hands out the repositories a data module provided: see
  [Modules and features](#/architecture/modules).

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
