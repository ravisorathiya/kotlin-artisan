# Conventions

::: demo
Every PhotoCraft screen follows these: Gallery, Editor and Preview are five files each, its events read like `editor_save_click`, and its colours are `?attr/app*`.
:::

The rules behind all of this, and why artisan is opinionated: [Convention over configuration](#/architecture/philosophy).

A make:app project does the same thing the same way everywhere. Learn these once and every screen, module and
generator reads the same.

Why one way matters for a team: [One way, every day](#/guide/steering-wheel).

## A screen is five files

`artisan make:screen editor` (or `make:feature editor`) writes them, with the layout, the manifest entry, the texts
and the events:

```tree
app/src/main/java/<pkg>/feature/editor/
├── EditorActivity.kt     extends BaseActivity: view binding, draws the state, sends actions
├── EditorViewModel.kt    extends BaseViewModel<EditorState, EditorAction, EditorEvent>: the logic
├── EditorState.kt        data class: everything the screen draws
├── EditorAction.kt       sealed interface: everything the user can do
└── EditorEvent.kt        sealed interface: one-time effects (a toast, open another screen)
```

The Activity draws `viewModel.state` and sends clicks as `viewModel.onAction(EditorAction.Save)`. The ViewModel owns
the logic, loads the screen's data itself in `onStart()`, and survives rotation, theme and language changes. Layouts are XML with view binding. Details:
[Screens](#/basics/screens).

One tap, one way round:

::: steps
### 1. The Activity sends an action

The user taps Save. The Activity doesn't change anything itself: it tells the ViewModel what happened.

```kotlin title="EditorActivity.kt"
binding.save.onClick { viewModel.onAction(EditorAction.Save) }
```

### 2. The ViewModel updates the state

The logic lives here. It never touches a view.

```kotlin title="EditorViewModel.kt"
override fun onAction(action: EditorAction) {
    when (action) {
        EditorAction.Save -> _state.update { it.copy(saved = true) }
    }
}
```

### 3. The screen draws the new state

The Activity collects `state` and draws it, every time it changes.

```kotlin title="EditorActivity.kt"
viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
    binding.save.text = getString(if (state.saved) R.string.saved else R.string.save)
}.launchIn(lifecycleScope)
```
:::

On open, `onStart()` loads the data the same way: it updates the state, and the screen draws it.


## artisan's files and yours

| Whose | How you tell | What happens on the next `make:firebase` / `make:ads` |
|---|---|---|
| **artisan's** | first line `// artisan:managed <hash>` (`<!-- -->` in XML) | updated when you didn't change it; when you did, the new version goes next to it as `.new` |
| **yours** | no marker | never touched again |

```kotlin title="core/integration/ads/.../Ads.kt"
// artisan:managed 4f9c2a1e7b03     ← the first line: the hash of what artisan wrote
package com.demo.photocraft.ads
```

Change anything below that line and artisan treats the file as yours to merge: the next version arrives as
`Ads.kt.new`, next to it. Delete the marker line and the file is yours for good.

Yours: `App.kt`, `boot/` and everything in `:app`, the `:feature:*`, `:domain` and `:data` modules, `Routes.kt`, `Bootstrap.kt`, the `config/` files, `AdsConstant.kt`, `AdPlacements.kt`,
`AppPrefs.kt`, `app_colors.xml`, `ExitSheetLook.kt`. Everything else in `core/` is artisan's library code. To change
how an ad looks, copy its layout into the app instead of editing the module (see [Ads](#/integrations/ads#the-look)).

## Switches and remote values

Two files hold every value you'd want to change, both in the Firebase module:

| File | What goes in it | Changed by |
|---|---|---|
| `config/*.kt` | build-time switches, one file per concern: `AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`, the AdMob app id, splash timings, `AnimConfig.ENABLED` | you, before a build. One `const val` per line (Gradle reads them) |
| `AdsConstant.kt` | Remote Config keys with their defaults: ad units (test and live), `show...` switches, `updateNow`, the privacy link | the Firebase console, live |

A Remote Config key is one line: the property name is the key, the value is the default.

```kotlin title="core/integration/firebase/.../remote/AdsConstant.kt"
var showEditorNativeAd by remoteString("yes")
var editorNativeAd by remoteAdUnit(test = "/21775744923/example/native", live = "")
```

## Names

| Thing | Pattern | Example |
|---|---|---|
| Event | `<screen>_<thing>_<action>`, snake_case, under 30 characters | `editor_save_click` |
| Lifecycle events | `<screen>_on_create`, `_on_resume`, `_on_pause`, `_on_destroy` | `editor_on_resume` |
| Ad placement | `val <screen>` in `AdPlacements`, name ≤ 16 characters | `val editor = Placement.native("editor", ...)` |
| Ad keys | `<screen>NativeAd`, `show<Screen>NativeAd` | `editorNativeAd`, `showEditorNativeAd` |
| Strings | `<screen>_<what>` | `editor_title` |
| Colours | only `?attr/app*` in layouts | `?attr/appTextPrimary` |

Every event the code fires has a row in `ai/.../event/event.md`. `artisan check:events` compares the two.

## Colours, texts, logs

- **Colours**: layouts and drawables use `?attr/app*` only, never a hex or `@color/`. See [Theme](#/basics/theme).
- **Texts**: every user-facing string in `values/strings.xml` and in each `values-xx`. Core modules have no strings
  of their own: the app passes its ids (`AdTexts`, `PlayTexts`). `artisan check:strings` lists what's missing.
- **Logs**: `logDebug(...)`, or `logging("Where", e)` for a caught error. Never `Log.d`, `println` or
  `printStackTrace`: a release build fails on them.

```kotlin diff
- Log.d("Editor", "saved $id")
+ logDebug("saved $id")                 // tag = the calling class; R8 strips it in release
  try { save() } catch (e: IOException) {
-     e.printStackTrace()
+     logging("Editor.save", e)         // logcat in debug, Crashlytics in release
  }
```

```xml diff
  <TextView
-     android:textColor="#222222"
+     android:textColor="?attr/appTextPrimary"
      android:text="@string/editor_title" />
```
