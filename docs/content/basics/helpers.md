# Helpers

::: demo
PhotoCraft's screens use them on every line: `binding.editorSave.onClick { }`, `toast(...)`, `start<PreviewActivity>()`, `16.dp`.
:::

`:core:foundation:common` holds the small helpers every screen and module ends up writing, written once. They're
**pure functions and extensions only**: add the import and call it. There's no setup and nothing to wire.

## How it connects

Every other module depends on it, and the app gets it through bootstrap. It depends on nothing in the project, and
it doesn't log: a call that can fail takes `onError`, and the caller logs.

```kotlin
if (!isOnline { logging("Main.isOnline", it) }) toast(R.string.offline)
```

## Use it

| Package | Helper | Use |
|---|---|---|
| `ui` | `edgeToEdge(view, top, bottom, keyboard)` | edge to edge, the system bars, the cutout and an open keyboard as padding. `BaseActivity` calls it from `ScreenConfig.insets`: call it yourself only for one view |
| `ui` | `view.onClick { }` (`debounceMs = 600`) | a click that ignores double taps |
| `ui` | `view.showKeyboard()` / `hideKeyboard()` | the soft keyboard |
| `ui` | `16.dp`, `1.5f.dp` | dp → px |
| `context` | `toast("Saved")`, `toast(R.string.saved, long = true)` | toasts |
| `context` | `copyToClipboard(text)` | the clipboard |
| `context` | `start<SettingsActivity>()`, `start<X> { putExtra("id", id) }` | open a screen |
| `context` | `isDarkMode`, `themed(style, night)`, `themeColor(attr)` | the theme from code |
| `context` | `intent.parcelable<T>(key)`, `bundle.parcelable<T>(key)` | a typed Parcelable on every API level |
| `net` | `isOnline(onError = { })` | internet now |
| `text` | `maskNumber(phone)`, `"splashOnCreate".camelToSnake()` | "•••••••123", "splash_on_create" |
| `text` | `size.toReadableSize()`, `millis.toClock()`, `millis.toDate()` | "1.2 MB", "01:23", "08 Dec 2026" |
| `func` | `once { value -> }` | a callback that runs at most once |

Show and hide with core-ktx: `view.isVisible = x` (GONE when false), `view.isInvisible = x`. Common doesn't repeat
what core-ktx has.

In a screen, they read like the sentence they do:

```kotlin title="feature/editor/EditorActivity.kt"
binding.save.onClick {                                   // a double tap saves once
    if (!isOnline { logging("Editor.isOnline", it) }) {
        toast(R.string.offline)                          // a string id or plain text
        return@onClick
    }
    viewModel.onAction(EditorAction.Save)
}
binding.share.onClick { copyToClipboard(binding.title.text) }
binding.settings.onClick { start<SettingsActivity>() }   // or start<X> { putExtra("id", id) }
binding.card.updatePadding(top = 16.dp)                  // dp → px
```

## Add a helper

Generic and stateless? It goes here, in the file for its topic, with a line in the module's `README.md`. Keep the rules:

- **No global state**: no `object` with a `var`, no cached `Context`.
- **No project dependency**, so no logging: take `onError: (Exception) -> Unit = {}`.
- **AndroidX only.** Don't re-add what core-ktx has (`isVisible`, `bundleOf`, `toUri`, `doOnLayout`).
- **Generic only.** Anything about ads, analytics or one app's screens stays in its own module.
- A unit test when it's pure Kotlin.
