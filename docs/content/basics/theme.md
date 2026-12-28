# Theme

::: demo
PhotoCraft is Purple: one brand colour, the same in light and dark, with only the surfaces changing. The editor's toolbar, the Save button and the ad cards all read `?attr/app*`. Picked in [step 1](#/guide/first-app).
:::

::: picture
You give your game character a new skin. It's still the same character, with the same moves. Only the look changed, and it changed
everywhere.
:::

An artisan app changes its look like that. A layout never names a colour, it names a role: this is a card, this is body text. The role finds the right
colour for the mode the phone is in, so one layout is right in light and dark. No white card shines out of a black screen at
night, and one file holds all the colours.

`artisan make:app` writes all of this as `:core:foundation:theme`, from the colour you pick. `make:ads` adds it to an
older project, because the ads read their colours from it too.

```tree
core/foundation/theme/src/main/
├── res/values/attrs.xml          The scheme: appPrimary, appCard, appTextPrimary, ... (17 roles)
├── res/values/app_colors.xml     The palette: the brand once, light_* / dark_* surfaces. Rebrand here (yours)
├── res/values/themes.xml         Base.AppTheme (Material mapped onto the scheme, once) and AppTheme (light)
├── res/values-night/themes.xml   AppTheme with the dark values
└── java/<pkg>/theme/
    ├── AppTheme.kt               color(ctx, attr), isDark, light / dark / current(ctx), switchTo(activity, mode)
    └── ThemeSwap.kt              The crossfade when the mode changes
```

## The command to remember

Is every tin labelled? Turn the lights off and look:

```live
app:dark on
app:light
```

A white card in the dark is a colour that was named by hand.

## The scheme

A role is a theme attribute that starts with `app`. There are 17, and most screens use five or six of them:

| Attr | For |
|---|---|
| `appPrimary` / `appOnPrimary` | The brand colour (buttons, selected rows, titles) and text / icons on it |
| `appPrimaryContainer` / `appOnPrimaryContainer` | A soft brand fill (chips, badges) and what sits on it |
| `appAccent` / `appOnAccent` | A second highlight (progress, stars) and what sits on it |
| `appBackground` | The screen background |
| `appCard` / `appCardHigh` / `appCardHighest` | Surfaces, from flat to raised |
| `appAdCard` | The ad card: a step off the background so ads stand out |
| `appTextPrimary` / `appTextSecondary` | Body text, then hints and subtitles |
| `appIconTint` | Plain icons (toolbar, chevrons) |
| `appOutline` / `appDivider` | Strokes and unselected marks, then thin lines between rows |
| `appOnImage` / `appScrim` | Text over a picture, the dim behind a dialog (the same in both modes) |

## The palette from one colour

Where do the colours behind those roles come from? You pick one, and `make:app` works out the rest.

**The brand is that one colour, in both modes.** `primary`, `accent` and the text on them never change, so the app looks
like itself day and night. The containers, backgrounds, cards and text do change, so each has a light and a dark value:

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

What `make:app` decides for you:

- **The 12 presets** are vibrant and still readable on both `#FAFAFA` and `#09090B`. Each has an accent that suits it:
  Red / amber, Pink / amber, Purple / yellow, Indigo / amber, Blue / amber, Sky / yellow, Teal / coral,
  Green / yellow, Lime / violet, Amber / teal, Orange / yellow, Brown / amber.
- **Your own `#RRGGBB`** keeps its exact value and gets a warm yellow accent.
- The text on the brand (`on_primary`) is white or black, whichever reads better.
- The containers keep the hue: a light tint in light mode, a deep tone in dark mode.
- The neutrals (background, cards, `ad_card`, text, lines) are the same zinc scale in every app.

A new brand colour next year is one edit: change `primary` (and `accent`) in this file. Nothing else in the project names
a colour, so nothing else has to change.

## Use it

In a layout, a drawable or a style, write `?attr/` and the role:

```xml
android:textColor="?attr/appTextPrimary"
app:tint="?attr/appIconTint"
<solid android:color="?attr/appCard" />
```

You'll never write a hex value, `@color/...` or `?attr/colorPrimary` in a layout again. If a colour seems to be missing, look
for its role in the table above.

Sometimes a colour is needed in Kotlin, for a chart or a custom view. The roles work there too:

```kotlin
import com.demo.photocraft.core.theme.R as ThemeR

val primary = AppTheme.color(context, ThemeR.attr.appPrimary)
val card = activity.themeColor(ThemeR.attr.appCard)
```

The first works from any context, even the `Application`, which has no theme of its own. The second is shorter, and needs
an Activity. To ask for a mode the phone isn't in, say which one:

```kotlin
val darkCard = AppTheme.dark(context).themeColor(ThemeR.attr.appCard)
```

## Wire it

`make:app` has wired it already, so this is what to look at when something seems off.

The saved mode is applied before any screen opens, so the app never starts light and then turns dark. That's why the theme
comes first in the chain in `boot/AppBoot.kt`:

```kotlin title="app/.../boot/AppBoot.kt"
Bootstrap.setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)
```

The [ads](#/integrations/ads#the-look) come after it and take their colours from the same roles. Their `setColors { }`
block runs once in light and once in dark, so an ad card always matches the screen around it.

And when the user picks a mode? Settings › Theme is a bottom sheet with an OK button. It ends in one call:

```kotlin
AppTheme.switchTo(activity, mode)
```

That saves nothing by itself, so the sheet also sets `AppPrefs.theme`. The open screens restart in the new mode, and the
one you're looking at crossfades.

::: warning Don't switch the mode yourself
`AppCompatDelegate.setDefaultNightMode` skips the crossfade. Always go through `AppTheme.switchTo`.
:::

## A new colour role

The 17 roles cover a normal app. When yours needs one more, say a warning colour, it takes four small steps, from the name
to the first use:

1. `attrs.xml`: `<attr name="appWarning" format="color" />`.
2. `app_colors.xml`: `light_warning` and `dark_warning` (or one `warning` when it's the same in both modes).
3. Both `themes.xml` (`values` and `values-night`): `<item name="appWarning">@color/light_warning</item>` / `dark_`.
4. Use `?attr/appWarning`.

## Gotchas

- `@color/light_*` in a layout looks right in light and wrong in dark: the palette is only for `themes.xml`.
- The launch splash (`AppTheme.Splash`, in the app) is drawn before `AppTheme` exists: it uses
  `@color/light_background` / `@color/dark_background`.
- A `Context` that isn't themed (the `Application`) has no `?attr` values: use `AppTheme.color(context, attr)`.

## What it affects

A colour is never only a colour here. This is what moves when you touch one:

| You change | It also changes | Look at it with |
|---|---|---|
| `primary` or `accent` | Every button, title and selected row, and [the ads](#/integrations/ads#the-look), in both modes | `artisan app:dark on` |
| A `light_*` or `dark_*` colour | Only that mode. The other keeps its own value | `artisan app:light` |
| `light_background` or `dark_background` | The launch splash too, before the app has started | `artisan app:install` |
| `AppPrefs.theme` alone | Nothing yet: it's only saved, and used [at the next start](#/architecture/lifecycle). `AppTheme.switchTo` changes the open screens | |

`app_colors.xml` is yours, so updating artisan leaves it alone.

## From here

The colours are right in both modes. Make them move with [Animation](#/basics/animation), and look at the result in
dark mode with a big font: [QA on a Phone](#/recipes/qa).

## Takeaways

- The label says what it's for, never which colour: layouts use `?attr/app*` only; `app_colors.xml` holds every colour.
- `Bootstrap.setTheme(...)` comes first; the ads follow the theme in both modes.
- A theme change goes through `AppTheme.switchTo`.
