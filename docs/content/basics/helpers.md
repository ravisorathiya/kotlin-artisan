# Helpers

::: demo
The editor's Save, Share and Export buttons are four helpers in one short screen. [See the code](#/basics/helpers#in-photocraft).
:::

Every project grows a `Utils.kt`: the click that ignores a double tap, the dp to px, the "is there internet". Then it goes
to the next project, with half of it changed.

`:core:foundation:common` is that file, written once and in its own module. It holds **pure functions and extensions
only**. You add the import and call it. There's no setup and nothing to wire.

## How it connects

Every other module can use it, and it uses none of them. So it can't [log](#/integrations/firebase#logging) a problem either,
because logging lives higher up. A call that can fail hands you the error instead, and you decide what to do with it:

```kotlin
if (!isOnline { logging("Main.isOnline", it) }) toast(R.string.offline)
```

## In PhotoCraft

The editor has a preview, and buttons for Save, Share and Export. This is the part of its screen that reacts to taps:

```kotlin title="feature/editor/.../EditorActivity.kt" {2,4,9-10,13-14}
// in onCreate(), after setContentView(binding.root)
binding.editorPhoto.updatePadding(top = 16.dp)

binding.editorSave.onClick {
    firebaseEvent("editor_save_click")
    viewModel.onAction(EditorAction.Save)
}

binding.editorShare.onClick {
    if (copyToClipboard(shareText)) toast(R.string.editor_copied)
}

binding.editorExport.onClick {
    start<PreviewActivity> { putExtra("id", photoId) }
}
```

Read it aloud and it says what happens. This is what the user gets from each line:

| The line | On the phone |
|---|---|
| `binding.editorSave.onClick { }` | A quick double tap on Save saves once |
| `copyToClipboard(shareText)` | The text is ready to paste. It's `false` when the phone has no clipboard |
| `toast(R.string.editor_copied)` | "Copied", in the user's language |
| `start<PreviewActivity> { }` | The preview opens with the photo's id, from the screen's state |
| `16.dp` | The same space on every screen density |

### The same screen without them

So what did they save you? Here are Save and Export again, in plain Android:

```kotlin
private var lastSave = 0L

binding.editorSave.setOnClickListener {
    val now = SystemClock.elapsedRealtime()
    if (now - lastSave < 600) return@setOnClickListener
    lastSave = now
    firebaseEvent("editor_save_click")
    viewModel.onAction(EditorAction.Save)
}

binding.editorExport.setOnClickListener {
    val intent = Intent(this, PreviewActivity::class.java)
    intent.putExtra("id", photoId)
    startActivity(intent)
}
```

It isn't wrong. But every button needs its own `lastSave`, and Export forgot it, so a double tap opens two previews.

## Use it

You need nothing but the import. `start<...>()` opens a screen of the same module. For another module's screen, open its
[route](#/architecture/navigation) instead.

Here's the whole set. Look here before you write one:

| Package | Helper | Use |
|---|---|---|
| `ui` | `edgeToEdge(view, top, bottom, keyboard)` | Edge to edge, the system bars, the cutout and an open keyboard as padding. `BaseActivity` calls it from `ScreenConfig.insets`: call it yourself only for one view |
| `ui` | `view.onClick { }` (`debounceMs = 600`) | A click that ignores double taps |
| `ui` | `view.showKeyboard()` / `hideKeyboard()` | The soft keyboard |
| `ui` | `16.dp`, `1.5f.dp` | dp → px |
| `context` | `toast("Saved")`, `toast(R.string.saved, long = true)` | Toasts |
| `context` | `copyToClipboard(text)` | The clipboard |
| `context` | `start<SettingsActivity>()`, `start<X> { putExtra("id", id) }` | Open a screen in the same module (another module's: [a route](#/architecture/navigation)) |
| `context` | `isDarkMode`, `themed(style, night)`, `themeColor(attr)` | The theme from code |
| `context` | `intent.parcelable<T>(key)`, `bundle.parcelable<T>(key)` | A typed Parcelable on every API level |
| `net` | `isOnline(onError = { })` | Internet now |
| `text` | `maskNumber(phone)`, `"splashOnCreate".camelToSnake()` | "•••••••123", "splash_on_create" |
| `text` | `size.toReadableSize()`, `millis.toClock()`, `millis.toDate()` | "1.2 MB", "01:23", "08 Dec 2026" |
| `func` | `once { value -> }` | A callback that runs at most once |

Looking for show and hide? Those are in core-ktx, so common doesn't repeat them: `view.isVisible = x` (GONE when false),
`view.isInvisible = x`.

## Add a helper

Generic and stateless? It goes here, in the file for its topic, with a line in the module's `README.md`. Keep the rules:

- **No global state**: no `object` with a `var`, no cached `Context`.
- **No project dependency**, so no logging: take `onError: (Exception) -> Unit = {}`.
- **AndroidX only.** Don't re-add what core-ktx has (`isVisible`, `bundleOf`, `toUri`, `doOnLayout`).
- **Generic only.** Anything about ads, analytics or one app's screens stays in its own module.
- A unit test when it's pure Kotlin.

## From here

Helpers are the words; a [screen](#/basics/screens) is the sentence. A helper that moves something is an
[animation](#/basics/animation), and one that talks to a server goes through [Network](#/basics/network).
