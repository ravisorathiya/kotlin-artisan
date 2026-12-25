# Conventions

::: demo
Every PhotoCraft screen follows these: Gallery, Editor and Preview are five files each, its events read like `editor_save_click`, and its colours are `?attr/app*`.
:::

Open a file in somebody else's app, and you first have to learn how that person thinks. Open one in a `make:app` project, and
you already know. The same thing is done the same way everywhere, so once you've seen one screen, you've seen them all.
This page is the list of those ways. Not sure where something goes? [Building blocks](#/architecture/building-blocks) has
the list. Why there's only one way: [Convention over configuration](#/architecture/philosophy), and
[One way, every day](#/guide/steering-wheel) for a team.

## A screen is five files

`artisan make:screen editor` (or `make:feature editor`) writes them, with the layout, the manifest entry, the texts
and the events:

```tree
app/src/main/java/<pkg>/feature/editor/
├── EditorActivity.kt     Extends BaseActivity: view binding, draws the state, sends actions
├── EditorViewModel.kt    Extends BaseViewModel<EditorState, EditorAction, EditorEvent>: the logic
├── EditorState.kt        Data class: everything the screen draws
├── EditorAction.kt       Sealed interface: everything the user can do
└── EditorEvent.kt        Sealed interface: one-time effects (a toast, open another screen)
```

Why five? Because each answers one question, so you know which to open. The Activity draws `viewModel.state` and sends clicks as `viewModel.onAction(EditorAction.Save)`. The ViewModel owns
the logic, loads the screen's data itself in `onStart()`, and survives rotation, theme and language changes. Layouts are XML with view binding. Details:
[Screens](#/basics/screens).

Follow one tap through them, and you've understood every screen in the app:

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

artisan will come back to this project, to update a module. So how does it know what it may touch? By the first line of the
file:

| Whose | How you tell | What happens on the next `make:firebase` / `make:ads` |
|---|---|---|
| **artisan's** | First line `// artisan:managed <hash>` (`<!-- -->` in XML) | Updated when you didn't change it; when you did, the new version goes next to it as `.new` |
| **yours** | No marker | Never touched again |

That first line holds a hash of what artisan wrote:

```kotlin title="core/integration/ads/.../Ads.kt" {1}
// artisan:managed 4f9c2a1e7b03
package com.demo.photocraft.ads
```

Change anything below that line and artisan treats the file as yours to merge: the next version arrives as
`Ads.kt.new`, next to it. Delete the marker line and the file is yours for good.

Yours: `App.kt`, `boot/` and everything in `:app`, the `:feature:*`, `:domain` and `:data` modules, `Routes.kt`, `Bootstrap.kt`, the `config/` files, `AdsConstant.kt`, `AdPlacements.kt`,
`AppPrefs.kt`, `app_colors.xml`, `ExitSheetLook.kt`. Everything else in `core/` is artisan's library code. To change
how an ad looks, copy its layout into the app instead of editing the module (see [Ads](#/integrations/ads#the-look)).

## Switches and remote values

Which value changes with a build, and which one while the app is running? That decides which of two files it goes in:

| File | What goes in it | Changed by |
|---|---|---|
| `config/*.kt` | Build-time switches, one file per concern: `AppConfig.EVENT_BOX`, `AppConfig.LIVE_ADS`, the AdMob app id, splash timings, `AnimConfig.ENABLED` | You, before a build. One `const val` per line (Gradle reads them) |
| `AdsConstant.kt` | Remote Config keys with their defaults: ad units (test and live), `show...` switches, `updateNow`, the privacy link | The Firebase console, live |

A Remote Config key is one line: the property name is the key, the value is the default.

```kotlin title="core/integration/firebase/.../remote/AdsConstant.kt"
var showEditorNativeAd by remoteString("yes")
var editorNativeAd by remoteAdUnit(test = "/21775744923/example/native", live = "")
```

## Names

A name you can guess is a name you don't have to look up:

| Thing | Pattern | Example |
|---|---|---|
| Event | `<screen>_<thing>_<action>`, snake_case, under 30 characters | `editor_save_click` |
| Lifecycle events | `<screen>_on_create`, `_on_resume`, `_on_pause`, `_on_destroy` | `editor_on_resume` |
| Ad placement | `val <screen>` in `AdPlacements`, name ≤ 16 characters | `val editor = Placement.native("editor", ...)` |
| Ad keys | `<screen>NativeAd`, `show<Screen>NativeAd` | `editorNativeAd`, `showEditorNativeAd` |
| Strings | `<screen>_<what>` | `editor_title` |
| Colours | Only `?attr/app*` in layouts | `?attr/appTextPrimary` |

Every event the code fires has a row in `ai/.../event/event.md`. `artisan check:events` compares the two.

## Colours, texts, logs

- **Colours**: layouts and drawables use `?attr/app*` only, never a hex or `@color/`. See [Theme](#/basics/theme).
- **Texts**: every user-facing string in `values/strings.xml` and in each `values-xx`. Core modules have no strings
  of their own: the app passes its ids (`AdTexts`, `PlayTexts`). `artisan check:strings` lists what's missing.
- **Logs**: `logDebug(...)`, or `logging("Where", e)` for a caught error. Never `Log.d`, `println` or
  `printStackTrace`: a release build fails on them.

Two small changes show most of it. A log line:

```kotlin diff
- Log.d("Editor", "saved $id")
+ logDebug("saved $id")                 // tag = the calling class; R8 strips it in release
  try { save() } catch (e: IOException) {
-     e.printStackTrace()
+     logging("Editor.save", e)         // logcat in debug, Crashlytics in release
  }
```

And a colour in a layout:

```xml diff
  <TextView
-     android:textColor="#222222"
+     android:textColor="?attr/appTextPrimary"
      android:text="@string/editor_title" />
```
