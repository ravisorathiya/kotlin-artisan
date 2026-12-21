# Preferences

::: demo
PhotoCraft keeps the language and the theme in `AppPrefs`. Its own setting, the last brightness, would be one more line there.
:::

`:core:foundation:prefs` saves settings: one line per value, typed, each with a `StateFlow` to redraw on change.
It's ready before `Application.onCreate` (App Startup), so there's nothing to init.

## How it connects

```flow
PrefsInitializer --opens, before onCreate--> PrefStore("app") // SharedPreferences "app", via App Startup
  --> AppPrefs : PrefStore("app") // the settings several modules read
    languageDone, language --> base/AppLocale | Splash | Language
    theme --> Bootstrap.setTheme | Settings › Theme
    notificationsAsked --> Main // Android 13+ permission, asked once
  --> PlayPrefs : PrefStore(...) // a module's own settings stay in that module
```

## Use it

```kotlin
if (!AppPrefs.languageDone) ...        // read
AppPrefs.languageDone = true           // write
```

## Add a setting

One line in `core/foundation/prefs/.../AppPrefs.kt` (yours, artisan never rewrites it):

```kotlin
object AppPrefs : PrefStore("app") {
    var languageDone by boolean("language_done", false)
    var language by stringOrNull("language")
    var theme by int("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    var sortOrder by string("sort_order", "date")              // new: one line

    private val premiumPref = boolean("premium", false)          // new, with a flow to redraw on change
    var premium by premiumPref
    val premiumFlow get() = premiumPref.flow
}
```

```kotlin
AppPrefs.premiumFlow.flowWithLifecycle(lifecycle).onEach { premium -> redraw(premium) }.launchIn(lifecycleScope)
```

Types: `boolean`, `int`, `long`, `float`, `string`, `stringOrNull`, `stringSet`.

## Rules

- **Shared settings go in `AppPrefs`.** A setting only one module uses goes in that module's own `PrefStore`
  (like the Play Store module's `PlayPrefs`).
- Keys are snake_case and never change. Renaming one loses what users saved.
- Saving the theme doesn't apply it: `AppTheme.switchTo` does (see [Theme](#/basics/theme)).
