# Navigation

::: picture
You tap a friend's @name, and their profile opens. You don't need to know where they live. They move to another city, and the @name
still works.
:::

A **route** is that @name. Screens say where they want to go, and one file, `routes.kt`, knows where that is.

## The problem

Tapping a photo opens the editor. That's three lines, and they're easy to write:

```kotlin title="GalleryActivity.kt, finding its own way"
val intent = Intent(this, EditorActivity::class.java)
intent.putExtra("photo_id", photo.id)
if (Premium.active) startActivity(intent) else startActivity(Intent(this, PaywallActivity::class.java))
```

Then the search opens the editor too, and the notification, and the preview. Four copies. One of them writes `"photoId"`, so the editor
opens empty. Another forgets the premium check, so the editor is free from there.

*What do I need to open the editor?* No file answers that. You'd have to read all four.

## The command to remember

One reads you every name in the app. The other puts a check in front of one, like the age check before a video:

```live
route:list
make:guard premium --on editor
```

Hear "only for paying users"? Your fingers type `make:guard`.

## What it adds

Three small pieces, and each has one purpose:

```story
The name | What everyone says. Any module can use it. | Routes.EDITOR
The line on the map | Where it is, and what it takes to get in. | Routes.EDITOR opens EditorActivity::class
The check in front | One question, asked before the screen opens. | PremiumGuard.kt
```

You rarely write the first two yourself: `make:feature` adds them with the feature. `make:guard` writes the third, and leaves you its
one question.

## How it connects

The gallery says the word, and what it brings:

```kotlin title="GalleryActivity.kt"
open(Routes.EDITOR, "id" to photo.id)
```

The map says the rest. Read it aloud: *editor opens EditorActivity, needs an id, behind the premium guard.*

```kotlin title="routes.kt"
Routes.EDITOR opens EditorActivity::class needs "id" behind PremiumGuard
```

And the guard answers its one question:

```kotlin title="PremiumGuard.kt"
/** Paid screens. Everyone else meets the paywall first. */
object PremiumGuard : Guard {
    override fun check(route: String) =
        if (Premium.active) letThrough() else sendTo(Routes.PAYWALL)
}
```

Four places open the editor now, and none of them knows it's a paid one. The same tap has two
endings: a paying user lands in the editor, and a free user on the paywall, not in silence. The gallery did nothing special for
either of them.

## Add as many as you like

Every screen is a sentence, so the file stays readable with fifty of them. On the right is PhotoCraft's `routes.kt`:

```story
Always open | From anywhere in the app. | Routes.SETTINGS opens SettingsActivity::class
Needs something | Without a photo there's nothing to edit. | Routes.EDITOR opens EditorActivity::class needs "id"
Not ready yet | It opens when the flag is on. | Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
Only for some | The guard decides, and knows where to send the others. | Routes.EXPORT_HD opens ExportHdActivity::class behind PremiumGuard
```

You haven't opened a single screen, and you know what this app has, what's still hidden, and what's paid.

## What you win

For an app with two screens, an `Intent` is fine. Then the app grows:

| Later | An Intent in every screen | A route |
|---|---|---|
| A fourth screen opens the editor | Copy the lines, spell the extra right | `open(Routes.EDITOR, "id" to photo.id)` |
| The editor becomes a paid screen | Find every tap that opens it | `artisan make:guard premium --on editor` |
| You replace the editor | Find every `EditorActivity::class` | One line in `routes.kt` |
| Someone forgets the id | An empty screen, or a crash | It stays shut, and the log says why |
| The editor moves to its own module | The gallery can't see it any more | The gallery doesn't notice |
| "Which screens are paid?" | Search, and hope | `artisan route:list` |

## The rules, one by one

`open` asks, in order: is there a screen for the name? Does its `onlyWhen` hold? Do its guards let it through? Are its extras
there? Any "no" leaves the user where they are, returns `false`, and logs which file to fix.

### needs

What a screen can't live without:

```kotlin
Routes.EDITOR opens EditorActivity::class needs "id"
Routes.COMPARE opens CompareActivity::class needs("left", "right")
```

Without its id, the editor stays shut and the log says `"editor" didn't open: it needs "id"`. The screen reads the value from its
`SavedStateHandle`.

### onlyWhen

Some screens shouldn't open yet, or not for everyone:

```kotlin
Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
Routes.TOUR opens TourActivity::class onlyWhen { !AppPrefs.toured }
```

Turn the [flag](#/architecture/flags) on in Remote Config, and every button that opens the screen works.

### Guards

`onlyWhen` can only say no. A guard can also send the user somewhere better. It has three answers:

| Answer | What happens |
|---|---|
| `letThrough()` | The screen opens |
| `sendTo(Routes.PAYWALL)` | That screen opens instead (once: a guard can't bounce the user around) |
| `stop("why")` | Nothing opens, the reason goes to the log |

It runs on the tap, on the main thread. So read a value there, don't load one.

A guard can stand in front of a whole group, and two guards are asked in order:

```kotlin
behind(SignedInGuard, PremiumGuard) {
    Routes.EXPORT_HD opens ExportHdActivity::class
    Routes.BATCH opens BatchActivity::class
}
```

`artisan purge guard premium` takes the guard out again, with every `behind PremiumGuard`. And a check that changes how a screen
behaves once it's open isn't a guard, it's a [pipe](#/architecture/pipeline).

## To look things up

::: details What does route:list show?
```sh
$ artisan route:list
 Route      Value      Screen              Module            Needs   Only when     Behind
 MAIN       main       MainActivity        :feature:main     -       -             -
 EDITOR     editor     EditorActivity      :feature:editor   "id"    -             -
 FILTERS    filters    FiltersActivity     :feature:editor   -       NEW_FILTERS   -
 EXPORT_HD  export_hd  ExportHdActivity    :feature:export   -       -             PremiumGuard
 4 routes. Open one with open(Routes.MAIN).
```

A name with no line in `routes.kt`, or a line whose name isn't in `Routes.kt`, is flagged in yellow.
:::

::: details Where is it on disk?
```tree
app/src/main/java/<pkg>/
├── App.kt                 Bootstrap.inject(this)
├── boot/                  AppBoot · AnalyticsBoot · AdsBoot · PlayStoreBoot · UpdateBoot · Providers
└── navigation/
    ├── routes.kt          Every screen: Routes.X opens XActivity::class
    └── guards/            PremiumGuard.kt, one question each (artisan make:guard)
```

`routes.kt` lives in `:app`, the only module that sees every screen. The names are in `:core:platform:base` (`Routes.kt`), so a
feature can say `open(Routes.EDITOR)` without seeing the editor. `boot/AppBoot.kt` hands the map over once:
`.setRoutes(appRoutes)`.
:::

::: details I need more than a few extras
Fill the `Intent` yourself. The rules are the same:

```kotlin
open(Routes.EDITOR) { putExtra("id", photo.id) }
```
:::

::: details I know Laravel. What is what?
| Laravel | artisan | What it holds |
|---|---|---|
| `public/index.php` | `App.kt` | One line: `Bootstrap.inject(this)` |
| `bootstrap/` | `boot/` | The start, one file per concern ([The Lifecycle](#/architecture/lifecycle)) |
| `routes/web.php` | `navigation/routes.kt` | Every screen, and what it takes to open it |
| Middleware | `navigation/guards/` | A question asked before a screen opens |

These are Laravel's PHP paths. The routes file is `src/routes/web.rs` in Laravel Rust and `routes/web.go` in Laravel Go.
:::

## From here

A screen behind a route is still one screen: [Screens](#/basics/screens) shows what's inside. A feature in a box of its own, with a
route as the only way in, is [a module](#/architecture/modules).
