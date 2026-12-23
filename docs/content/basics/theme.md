# Theme

::: demo
PhotoCraft is Purple: one brand colour, the same in light and dark, with only the surfaces changing. The editor's toolbar, the Save button and the ad cards all read `?attr/app*`. Picked in [step 1](#/guide/first-app).
:::

Every colour in a make:app project comes from one scheme of theme attributes, `?attr/app*`, that resolves per mode.
The same layout is right in light and in dark, with no `values-night` copy. One file holds the colours.

`artisan make:app` writes it as `:core:foundation:theme`, from the colour you pick (12 presets or your own
`#RRGGBB`). `make:ads` adds it to an older project, since the ads read their colours from it.

```tree
core/foundation/theme/src/main/
├── res/values/attrs.xml          the scheme: appPrimary, appCard, appTextPrimary, ... (17 roles)
├── res/values/app_colors.xml     the palette: the brand once, light_* / dark_* surfaces. Rebrand here (yours)
├── res/values/themes.xml         Base.AppTheme (Material mapped onto the scheme, once) and AppTheme (light)
├── res/values-night/themes.xml   AppTheme with the dark values
└── java/<pkg>/theme/
    ├── AppTheme.kt               color(ctx, attr), isDark, light / dark / current(ctx), switchTo(activity, mode)
    └── ThemeSwap.kt              the crossfade when the mode changes
```

## The scheme

| Attr | For |
|---|---|
| `appPrimary` / `appOnPrimary` | the brand colour (buttons, selected rows, titles) and text / icons on it |
| `appPrimaryContainer` / `appOnPrimaryContainer` | a soft brand fill (chips, badges) and what sits on it |
| `appAccent` / `appOnAccent` | a second highlight (progress, stars) and what sits on it |
| `appBackground` | the screen background |
| `appCard` / `appCardHigh` / `appCardHighest` | surfaces, from flat to raised |
| `appAdCard` | the ad card: a step off the background so ads stand out |
| `appTextPrimary` / `appTextSecondary` | body text, then hints and subtitles |
| `appIconTint` | plain icons (toolbar, chevrons) |
| `appOutline` / `appDivider` | strokes and unselected marks, then thin lines between rows |
| `appOnImage` / `appScrim` | text over a picture, the dim behind a dialog (the same in both modes) |

## The palette from one colour

**The brand is one colour in both modes.** `primary` and `accent` (and the text on them) are the same in light and
dark, so the app looks like itself either way. Only the primary *containers*, the backgrounds, the cards and the text
change per mode.

```xml title="core/foundation/theme/src/main/res/values/app_colors.xml"
<!-- the Blue preset. brand: both modes -->
<color name="primary">#FF1E88E5</color>
<color name="on_primary">#FFFFFFFF</color>
<color name="accent">#FFFFB300</color>
<color name="on_accent">#FF422F00</color>

<!-- light -->
<color name="light_primary_container">#FFD1E7FA</color>
<color name="light_background">#FFFAFAFA</color>
<color name="light_card">#FFF4F4F5</color>
...
<!-- dark -->
<color name="dark_primary_container">#FF105089</color>
<color name="dark_background">#FF09090B</color>
...
```

make:app builds it from the colour you pick:

- **The 12 presets** are vibrant and still readable on both `#FAFAFA` and `#09090B`. Each has an accent that suits it:
  Red / amber, Pink / amber, Purple / yellow, Indigo / amber, Blue / amber, Sky / yellow, Teal / coral,
  Green / yellow, Lime / violet, Amber / teal, Orange / yellow, Brown / amber.
- **Your own `#RRGGBB`** keeps its exact value and gets a warm yellow accent.
- The text on the brand (`on_primary`) is white or black, whichever reads better.
- The containers keep the hue: a light tint in light mode, a deep tone in dark mode.
- The neutrals (background, cards, `ad_card`, text, lines) are the same zinc scale in every app.

To rebrand later, change `primary` (and `accent`) once. Nothing else names a colour.

## Use it

```xml
<!-- layouts, drawables, styles: always ?attr/app*, never a hex, @color/... or ?attr/colorPrimary -->
android:textColor="?attr/appTextPrimary"
app:tint="?attr/appIconTint"
<solid android:color="?attr/appCard" />
```

```kotlin
import com.demo.photocraft.core.theme.R as ThemeR

val primary = AppTheme.color(context, ThemeR.attr.appPrimary)   // the mode in use, from any context
val card = activity.themeColor(ThemeR.attr.appCard)              // a themed context (an Activity)
val dark = AppTheme.dark(context).themeColor(ThemeR.attr.appCard)
```

## Wire it

- `boot/AppBoot.kt` sets it first in the chain: `Bootstrap.setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)`. The saved
  light / dark / system mode applies before any screen opens.
- The ads take their colours from it: `setAds { setColors { AdColors(background = themeColor(ThemeR.attr.appCard), ...) } }`.
  The block runs once in light and once in dark.
- Settings › Theme is a bottom sheet with an OK button. It saves the mode (`AppPrefs.theme`) and calls
  `AppTheme.switchTo(activity, mode)`: the open screens restart in the new mode, the visible one crossfading. Never
  call `AppCompatDelegate.setDefaultNightMode` yourself.

## A new colour role

1. `attrs.xml`: `<attr name="appWarning" format="color" />`.
2. `app_colors.xml`: `light_warning` and `dark_warning` (or one `warning` when it's the same in both modes).
3. Both `themes.xml` (`values` and `values-night`): `<item name="appWarning">@color/light_warning</item>` / `dark_`.
4. Use `?attr/appWarning`.

## Gotchas

- `@color/light_*` in a layout looks right in light and wrong in dark: the palette is only for `themes.xml`.
- The launch splash (`AppTheme.Splash`, in the app) is drawn before `AppTheme` exists: it uses
  `@color/light_background` / `@color/dark_background`.
- A `Context` that isn't themed (the `Application`) has no `?attr` values: use `AppTheme.color(context, attr)`.

## Takeaways

- Layouts use `?attr/app*` only; `app_colors.xml` holds every colour.
- `Bootstrap.setTheme(...)` comes first; the ads follow the theme in both modes.
- A theme change goes through `AppTheme.switchTo`.
