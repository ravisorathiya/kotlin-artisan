# Preferences

::: demo
PhotoCraft keeps the language and the theme in `AppPrefs`. Its own setting, the last brightness, would be one more line there.
:::

::: picture
You set a game to hard, and turn the music off. Next week you open it again, and it remembers.
:::

An app remembers a few things like that: the language, the theme, whether the first-run screen was shown. On plain Android, each one is
a key, a default, a Context to open the file with, and an `apply()` that's easy to forget.

In an artisan app, each one is a line in `AppPrefs`. The line holds the key, the type and the default, and the rest of
your code sees an ordinary variable. It comes with `:core:foundation:prefs`, which `make:app` writes.

## How it connects

```story
Before your app's first line | The saved values are ready, so there's nothing to init. | PrefsInitializer
Read it like a variable | From any screen or module. | AppPrefs.theme
Write it like a variable | It's saved. | AppPrefs.theme = mode
A screen that cares redraws | A setting with a flow tells it. | AppPrefs.premiumFlow
```

## Use it

Reading a setting looks like reading any other variable, because `AppPrefs` is a plain Kotlin object. You don't pass a
Context, and there's nothing to wait for:

```kotlin
if (!AppPrefs.languageDone) start<LanguageActivity>()
```

Writing works the same way. The assignment is the save:

```kotlin
AppPrefs.languageDone = true
```

How does it know which file to open, with no Context? `PrefsInitializer` gave it the application's one through App
Startup, before `Application.onCreate` ran. That's why even the first line of your `App.kt` can read a setting.

`make:app` writes four of them: `language`, `languageDone`, `theme` and `notificationsAsked`. Sooner or later you need
one of your own.

## Add a setting

Say the gallery should remember how it was sorted. Add one line to `AppPrefs`. The file is yours, and artisan never
rewrites it:

```kotlin title="core/foundation/prefs/.../AppPrefs.kt" {5}
object AppPrefs : PrefStore("app") {
    var languageDone by boolean("language_done", false)
    var language by stringOrNull("language")

    var sortOrder by string("sort_order", "date")
}
```

`string` is the type, `"sort_order"` is the key on disk, and `"date"` is what you get until something is saved. The
other types work the same way: `boolean`, `int`, `long`, `float`, `stringOrNull` and `stringSet`.

That covers a value you read when you need it. But what about a screen that's already open when the setting changes? A
user who buys Premium shouldn't have to leave the screen to lose the ads. For that, name the preference first, and
expose its `flow` next to the variable:

```kotlin title="core/foundation/prefs/.../AppPrefs.kt"
private val premiumPref = boolean("premium", false)
var premium by premiumPref
val premiumFlow get() = premiumPref.flow
```

You still write `AppPrefs.premium = true`. The difference is that `premiumFlow` is a `StateFlow`, so every write now
reaches whoever is collecting it. A screen collects it the way it collects its own state:

```kotlin
AppPrefs.premiumFlow.flowWithLifecycle(lifecycle)
    .onEach { premium -> redraw(premium) }
    .launchIn(lifecycleScope)
```

::: warning A key is forever
Rename the Kotlin variable whenever you like, but leave the key in quotes alone. A new key is a new setting, and what
your users saved under the old one is lost.
:::

## Rules

Not every setting belongs in `AppPrefs`. It holds what several modules read. A setting that only one module uses goes in
that module's own `PrefStore`, declared the same way under its own name. The Play Store module does this with
`PlayPrefs`, so nothing outside it can depend on its counters.

Saving a value also doesn't act on it. `AppPrefs.theme = mode` remembers the choice, but the colours on screen stay as
they are. `AppTheme.switchTo` does both, so use that one when the user picks a [theme](#/basics/theme).

## From here

Preferences are for a few small values. Once you have rows, lists or something to search, move to the
[Database](#/basics/database). And if you should decide the value, not the user, it belongs in
[Remote Config](#/integrations/remote-config).
