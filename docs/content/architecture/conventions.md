# Conventions

The rules behind all of this, and why artisan is opinionated: [Convention over configuration](#/architecture/philosophy).

A make:app project does the same thing the same way everywhere. Learn these once and every screen, module and
generator reads the same.

## A screen is five files

`artisan make:screen editor` (or `make:feature editor`) writes them, with the layout, the manifest entry, the texts
and the events:

```text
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

<div class="mvi" role="img" aria-label="One tap, played out: the Activity sends EditorAction.Save, the ViewModel updates the state to saved = true, the new state flows back, and the screen draws Saved.">
<div class="mvi-grid">
<div class="mvi-phone">
<span class="mvi-tag">EditorActivity</span>
<span class="mvi-title">My note</span>
<span class="mvi-lines"><i></i><i></i><i></i></span>
<span class="mvi-btn"><span class="mvi-save">Save</span><span class="mvi-saved">Saved ✓</span><span class="mvi-tap"></span></span>
<span class="mvi-num n4">4</span>
</div>
<div class="mvi-lanes">
<div class="mvi-lane to"><span class="mvi-lane-label"><b>1</b> an action</span><span class="mvi-track"></span><code class="mvi-chip">EditorAction.Save</code></div>
<div class="mvi-lane back"><span class="mvi-lane-label"><b>3</b> the new state</span><span class="mvi-track"></span><code class="mvi-chip">saved = true</code></div>
</div>
<div class="mvi-vm">
<span class="mvi-tag">EditorViewModel</span>
<code class="mvi-fn">onAction(Save)</code>
<code class="mvi-fn">_state.update { it.copy(saved = true) }</code>
<span class="mvi-state"><span class="mvi-tag small">EditorState</span><code>title = "My note"</code><code>saved = <span class="mvi-flip"><span class="v-false">false</span><span class="v-true">true</span></span></code></span>
<span class="mvi-num n2">2</span>
</div>
</div>
</div>
<div class="mvi-steps"><span class="st1"><b>1</b> tap: an action</span><span class="st2"><b>2</b> state updated</span><span class="st3"><b>3</b> state flows back</span><span class="st4"><b>4</b> screen redraws</span></div>
<p class="cap" style="text-align:center">One way round. The Activity never changes the state; the ViewModel never touches a view. On open, <code>onStart()</code> loads the same way: down lane 3.</p>

## artisan's files and yours

| Whose | How you tell | What happens on the next `make:firebase` / `make:ads` |
|---|---|---|
| **artisan's** | first line `// artisan:managed <hash>` (`<!-- -->` in XML) | updated when you didn't change it; when you did, the new version goes next to it as `.new` |
| **yours** | no marker | never touched again |

```kotlin title="core/integration/ads/.../Ads.kt"
// artisan:managed 4f9c2a1e7b03     ← the first line: the hash of what artisan wrote
package com.demo.app.ads
```

Change anything below that line and artisan treats the file as yours to merge: the next version arrives as
`Ads.kt.new`, next to it. Delete the marker line and the file is yours for good.

Yours: `App.kt` and everything in `:app`, the `:feature:*`, `:domain` and `:data` modules, `Routes.kt`, `Bootstrap.kt`, `AppSwitches.kt`, `AdsConstant.kt`, `AdPlacements.kt`,
`AppPrefs.kt`, `app_colors.xml`, `ExitSheetLook.kt`. Everything else in `core/` is artisan's library code. To change
how an ad looks, copy its layout into the app instead of editing the module (see [Ads](#/integrations/ads#the-look)).

## Switches and remote values

Two files hold every value you'd want to change, both in the Firebase module:

| File | What goes in it | Changed by |
|---|---|---|
| `AppSwitches.kt` | build-time switches: `ENABLE_EVENT_BOX`, `ENABLE_LIVE_AD`, the AdMob app id, splash timings, `ENABLE_ANIMATIONS` | you, before a build. One `const val` per line (Gradle reads them) |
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
