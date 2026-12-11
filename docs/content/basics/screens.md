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
       │ _state.update { ... }
       ▼
state: StateFlow<EditorState> ── flowWithLifecycle ──▶ the Activity draws it
```

## Add a screen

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
class EditorViewModel : BaseViewModel<EditorState, EditorAction, Nothing>(EditorState()) {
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
    private val viewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        edgeToEdge(binding.root)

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
startWith<EditorActivity>(Screen.FADE) { putExtra("id", id) }   // anim: with a transition
Ads.inter(this, "main_open_editor") { start<EditorActivity>() } // an interstitial first
```
:::

## `ScreenConfig`

A screen changes what `BaseActivity` does by overriding one property:

```kotlin
override val screenConfig get() = super.screenConfig.copy(showAppOpenAd = false)
```

| Field | Default | What it does |
|---|---|---|
| `showAppOpenAd` | `true` | `false`: no app-open ad when the app comes back to this screen |
| `allowRotation` | `false` | `true`: the screen follows the device rotation. Otherwise it doesn't rotate (`nosensor`) |
| `keepScreenOn` | `false` | `true`: the screen never dims or locks while this screen is open (a player, a reader) |
| `blockScreenshots` | `false` | `true`: no screenshots or screen recording, and a blank preview in Recents |
| `hideNavigationBar` | `false` | hides the navigation bar on this screen |
| `hideStatusBar` | `false` | hides the status bar on this screen (a swipe shows it for a moment) |
| `forceDarkStatusAndNavBar` | `false` | light bar icons whatever the theme |
| `screenName` | `null` | the name in front of this screen's ad events (`editor_inter_show`). `null`: the class name, snake_case, without `Activity` |

Splash and Settings set `showAppOpenAd = false`.

No screen rotates. `make:app` writes `android:screenOrientation="nosensor"` for each activity, and `BaseActivity`
sets it again unless `allowRotation = true`. `nosensor` keeps the device's natural orientation (portrait on a phone)
and ignores the rotation sensor. On Android 16+, large screens (600dp and wider) ignore it: that's a platform rule.

## `BaseViewModel`

| Member | What it is |
|---|---|
| `state` | a `StateFlow<S>` the screen draws, kept through rotation, theme and language changes |
| `_state` | the ViewModel's writable copy: `_state.update { it.copy(...) }` |
| `onAction(action)` | what the user did |
| `event` | one-time things the screen handles once (a toast, a navigation), as a `Flow<E>` |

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
