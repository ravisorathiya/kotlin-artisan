# Navigation

::: tip One file to read first, and every line of it is a sentence.
`app/.../navigation/routes.kt` names every screen of the app and what it takes to open it, like Laravel's
`routes/web.php`. Read it aloud: "editor opens EditorActivity, needs an id".
:::

## The Laravel map

How many screens does the app have, and what does each need to open? Usually nobody knows without a search for `Intent(`. In a Laravel app you open one file. It starts in `public/index.php`, is wired in `bootstrap/`, and shows its pages in `routes/web.php`. An
artisan app has the same three places, in `:app`. (These are Laravel's PHP paths. The routes file is
`src/routes/web.rs` in Laravel Rust and `routes/web.go` in Laravel Go.)

| Laravel | artisan | What it holds |
|---|---|---|
| `public/index.php` | `App.kt` | One line: `Bootstrap.inject(this)` |
| `bootstrap/` | `boot/` | The start, one file per concern ([The lifecycle](#/architecture/lifecycle)) |
| `routes/web.php` | `navigation/routes.kt` | Every screen, and what it takes to open it |
| Middleware | `navigation/guards/` | A question asked before a screen opens |

```tree
app/src/main/java/<pkg>/
├── App.kt                 Bootstrap.inject(this)
├── boot/                  AppBoot · AnalyticsBoot · AdsBoot · PlayStoreBoot · UpdateBoot · Providers
└── navigation/
    ├── routes.kt          Every screen: Routes.X opens XActivity::class
    └── guards/            PremiumGuard.kt, one question each (artisan make:guard)
```

The routes file lives in `:app` because `:app` is the only module that sees every screen. The names stay in
`:core:platform:base` (`Routes.kt`), so any feature module can say `open(Routes.EDITOR)` without seeing the editor.

## The routes file

This is PhotoCraft's, after a few features. Read it from top to bottom, and you've seen the whole app:

```kotlin title="app/src/main/java/<pkg>/navigation/routes.kt"
val appRoutes = routes {

    Routes.MAIN opens MainActivity::class
    Routes.SETTINGS opens SettingsActivity::class
    Routes.LANGUAGE opens LanguageActivity::class

    Routes.EDITOR opens EditorActivity::class needs "id"
    Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS

    behind(PremiumGuard) {
        Routes.EXPORT_HD opens ExportHdActivity::class
        Routes.BATCH opens BatchActivity::class
    }

    // artisan make:feature adds a route here
}
```

- `make:feature` and `make:screen --route` add a line, lined up with the others. `--needs id` ends it in `needs "id"`.
- `purge feature` takes the line out, and the rest line up again.
- `boot/AppBoot.kt` hands it over once: `.setRoutes(appRoutes)`.

## Opening a screen

The names are in the file, so any module can use them:

```kotlin
open(Routes.SETTINGS)
open(Routes.EDITOR, "id" to photo.id)
open(Routes.EDITOR) { putExtra("id", photo.id) }     // the long way, same thing
```

`open` asks, in order: is there a screen for the name? Does its `onlyWhen` hold? Do its guards let it through? Are
its extras there? Any "no" leaves the user where they are, returns `false` and logs one line that says which file to
fix. Nothing crashes on a tap.

## needs

The first of those rules is about extras. You write what a screen can't live without:

```kotlin
Routes.EDITOR opens EditorActivity::class needs "id"
Routes.COMPARE opens CompareActivity::class needs("left", "right")
```

A screen that needs an id and gets none would open half-empty. With `needs`, it stays shut and the log says
`"editor" didn't open: it needs "id"`. The screen reads it from its `SavedStateHandle` as before.

## onlyWhen

Some screens shouldn't open yet, or not for everyone:

```kotlin
Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
Routes.TOUR opens TourActivity::class onlyWhen { !AppPrefs.toured }
```

A [feature flag](#/architecture/flags) that's off makes the screen not exist for the user, on every button that
opens it, with no `if` at the call sites. Turn the flag on in Remote Config and the screen is there.

## Guards

`onlyWhen` can only say no. But a user who taps a Pro feature shouldn't meet silence. They should meet the paywall. A guard is asked on the tap, before a screen behind it opens. It answers one of three things:

| Answer | What happens |
|---|---|
| `letThrough()` | The screen opens |
| `sendTo(Routes.PAYWALL)` | That screen opens instead (once: a guard can't bounce the user around) |
| `stop("why")` | Nothing opens, the reason goes to the log |

It's one small object with one question:

```kotlin title="app/src/main/java/<pkg>/navigation/guards/PremiumGuard.kt"
/** Paid screens. Everyone else meets the paywall first. */
object PremiumGuard : Guard {
    override fun check(route: String) =
        if (Premium.active) letThrough() else sendTo(Routes.PAYWALL)
}
```

Put it in front of a group, `behind(PremiumGuard) { ... }`, or one route, `... behind PremiumGuard`. Several guards
are asked in order: `behind(SignedInGuard, PremiumGuard) { ... }`.

One command writes the guard and puts it in front of the routes you name. Another takes both out again:

```sh
artisan make:guard premium --on export_hd,batch   # the file, and behind PremiumGuard on those routes
artisan purge guard premium                       # the file, and every behind PremiumGuard
```

A guard runs on the main thread when the user taps: read a value, don't load one. For a check that changes how a
screen behaves once it's open (brightness, screenshots), use a [screen pipe](#/architecture/pipeline) instead.

## See it all

You don't even have to open the file. Ask for the map:

```sh
$ artisan route:list
 Route      Value      Screen              Module            Needs   Only when     Behind
 MAIN       main       MainActivity        :feature:main     -       -             -
 EDITOR     editor     EditorActivity      :feature:editor   "id"    -             -
 FILTERS    filters    FiltersActivity     :feature:editor   -       NEW_FILTERS   -
 EXPORT_HD  export_hd  ExportHdActivity    :feature:export   -       -             PremiumGuard
 4 routes. Open one with open(Routes.MAIN).
```

A name with no line in routes.kt, or a line whose name isn't in `Routes.kt`, is flagged in yellow.

## Takeaways

- Read `navigation/routes.kt` first: it is the app's map.
- One line per screen, a sentence each. artisan writes and lines them up.
- `needs`, `onlyWhen` and guards keep the rules about opening a screen in that one file, not at every call site.
