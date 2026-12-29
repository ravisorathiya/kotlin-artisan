# Skill: Colours and the theme (`?attr/app*`, `:core:foundation:theme`)

Use it whenever a layout, drawable, style or Kotlin code needs a colour, when a screen gets a light / dark switch, or
when the app is rebranded. Every colour in the app comes from one scheme of theme attributes, `?attr/app*`, that
resolves per mode: the same layout is right in light and in dark without a `values-night` copy.

The code wins over this file. If a name here disagrees with the code, follow the code and fix this file in the same
change.

---

## 1. Where it lives

| File (in `core/foundation/theme/src/main/`) | What it holds |
|---|---|
| `res/values/attrs.xml` | the scheme: the only colour names layouts, drawables and code use (`appPrimary`, `appCard`, ...) |
| `res/values/app_colors.xml` | the palette behind it. The brand (`primary`, `on_primary`, `accent`, `on_accent`) is one value for both modes; containers, surfaces and text are `light_*` / `dark_*`. **Rebrand here**, nowhere else |
| `res/values/themes.xml` | `Base.AppTheme` (Material mapped onto the scheme, once) and `AppTheme` (light values) |
| `res/values-night/themes.xml` | `AppTheme` with the dark values |
| `java/<pkg>/theme/AppTheme.kt` | `AppTheme.color(ctx, attr)`, `isDark`, `light / dark / current(ctx)`, `switchTo(activity, mode)` |

The app's own `res/values/themes.xml` only has `AppTheme.Splash` (the launch splash, plain colours: it's drawn before
`AppTheme` exists).

## 2. The scheme

| Attr | For |
|---|---|
| `appPrimary` / `appOnPrimary` | the brand colour (buttons, selected rows, titles) and text / icons on it |
| `appPrimaryContainer` / `appOnPrimaryContainer` | a soft brand fill (chips, badges) and what sits on it |
| `appAccent` / `appOnAccent` | a second highlight (progress, stars) and what sits on it |
| `appBackground` | the screen background |
| `appCard` / `appCardHigh` / `appCardHighest` | surfaces, from flat to raised (cards, selected rows, pressed) |
| `appTextPrimary` / `appTextSecondary` | body text, then hints and subtitles |
| `appIconTint` | plain icons (toolbar, chevrons) |
| `appOutline` / `appDivider` | strokes and unselected marks, then thin lines between rows |
| `appOnImage` / `appScrim` | text over a picture, the dim behind a dialog (same in both modes) |

**The brand is the same colour in light and dark.** `appPrimary` and `appAccent` don't change with the mode, so the
app looks like itself in both. To rebrand, change `primary` (and `accent`) once. Only the backgrounds, cards, text and the
primary *containers* have light and dark values.

## 3. Use it

```xml
<!-- layouts, drawables, styles: always ?attr/app*, never a hex, @color/... or ?attr/colorPrimary -->
android:textColor="?attr/appTextPrimary"
app:tint="?attr/appIconTint"
<solid android:color="?attr/appCard" />
```

```kotlin
// code: the mode in use, from any module
val primary = AppTheme.color(context, ThemeR.attr.appPrimary)   // import <app>.core.theme.R as ThemeR
val c = context.themeColor(ThemeR.attr.appCard)                  // a themed context (an Activity) already has it
AppTheme.dark(context).themeColor(ThemeR.attr.appCard)           // a given mode
```

Settings › Theme saves the mode (`AppPrefs.theme`) and calls `AppTheme.switchTo(activity, mode)`: the open screens
restart in it, the visible one crossfading. Never call `AppCompatDelegate.setDefaultNightMode` yourself.

## 4. A new colour role

1. `attrs.xml`: `<attr name="appWarning" format="color" />`.
2. `app_colors.xml`: `light_warning` and `dark_warning`.
3. Both `themes.xml` (`values` and `values-night`): `<item name="appWarning">@color/light_warning</item>` / `dark_`.
4. Use `?attr/appWarning`.

## Checklist

1. No hex colour, `@color/...` or Material `?attr/color...` in a layout, drawable or style: `?attr/app*` only.
2. A new role is in all four files (attrs, palette light + dark, both themes).
3. Check the screen in light and in dark (Settings › Theme).

## Gotchas

- `@color/light_*` in a layout looks right in light and wrong in dark: the palette is only for `themes.xml`.
- The launch splash (`AppTheme.Splash`) can't read `?attr/app*`: it uses `@color/light_background` /
  `@color/dark_background` in `values` / `values-night`.
- A `Context` that isn't themed (the `Application`) has no `?attr` values: use `AppTheme.color(context, attr)`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."` |
| Commands | `artisan app:dark on`, `artisan app:light` |
| Prove it | `artisan app:shot` in light and in dark |
| Next to it | [figma_screen.md](figma_screen.md) |
