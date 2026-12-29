# Skill: Navigation (app/navigation/routes.kt, `open(Routes.X)`, needs, onlyWhen, guards)

## 0. Read the map first

`app/.../navigation/routes.kt` is the app's map, like Laravel's `routes/web.php`: every screen another module opens,
one sentence each. Read it before you add a screen or a button that opens one. `artisan route:list` prints it with the
module of each screen and its rules.

```kotlin
val appRoutes = routes {

    Routes.MAIN opens MainActivity::class
    Routes.EDITOR opens EditorActivity::class needs "id"
    Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS

    behind(PremiumGuard) {
        Routes.EXPORT_HD opens ExportHdActivity::class
    }

    // artisan make:feature adds a route here
}
```

The names live in `core/platform/base/.../nav/Routes.kt` (feature modules can't see `:app`). `boot/AppBoot.kt` hands
the map over with `.setRoutes(appRoutes)`.

## 1. Open a screen

| From | Write |
|---|---|
| the same module | `start<PreviewActivity>()` |
| another module | `open(Routes.EDITOR, "id" to photo.id)` |
| no extras | `open(Routes.SETTINGS)` |

`open` returns `false` and logs `Navigator: "editor" didn't open: <why>` when the screen stays shut. Never check a flag,
premium or an extra before calling `open`: the route's rules do it, in one place.

## 2. Add a screen: let artisan write the line

```sh
artisan make:feature editor --needs id      # Routes.EDITOR, and: Routes.EDITOR opens EditorActivity::class needs "id"
artisan make:screen gallery --route         # a screen in an existing module, with its route
```

artisan lines the columns up. When you write a line by hand, keep it lined up: the file is meant to be read.

## 3. Pick the right rule

| The rule | Write | Not |
|---|---|---|
| it needs an extra to make sense | `needs "id"` | a null check in the screen that finishes it |
| it exists only while a flag is on | `onlyWhen FeaturesConfig.X` | `if (FeaturesConfig.X.isOn) open(...)` at each button |
| something else decides, read on the tap | `onlyWhen { AppPrefs.onboarded }` | |
| some users go somewhere else first (paywall, sign-in) | a guard: `artisan make:guard premium --on export_hd` | `if (!Premium.active)` before each `open` |
| the screen behaves differently once open (brightness, landscape, no screenshots) | a screen pipe (`screen_pipeline` skill) | a guard |

## 4. Guards

```kotlin
// app/.../navigation/guards/PremiumGuard.kt (artisan make:guard premium)
/** Paid screens. Everyone else meets the paywall first. */
object PremiumGuard : Guard {
    override fun check(route: String) =
        if (Premium.active) letThrough() else sendTo(Routes.PAYWALL)
}
```

- Answers: `letThrough()`, `sendTo(Routes.X)` (once: a second redirect is refused), `stop("why")` (logged).
- It runs on the main thread, on the tap: read a value, never load one (no network, no disk).
- One question per guard. Two questions: two guards, `behind(SignedInGuard, PremiumGuard) { }`, asked in order.
- In front of a group: `behind(PremiumGuard) { ... }`. In front of one route: `... behind PremiumGuard`.
- Removing one: `artisan purge guard premium` (the file, and every `behind PremiumGuard`).

## 5. Write it like a sentence

Every line of routes.kt reads aloud: "filters opens FiltersActivity, only when new filters is on". Keep it that way:
infix words (`opens`, `needs`, `onlyWhen`, `behind`), no `::class.java`, columns lined up, a comment only to say why.

## Gotchas

- `open(Routes.X)` does nothing: read the log line. No line in routes.kt, the flag is off, a guard said no, or an
  extra in `needs` wasn't passed.
- A name in `Routes.kt` with no line in routes.kt: `artisan route:list` shows it in yellow.
- An older app keeps `route(Routes.X, XActivity::class.java)` in App.kt; artisan writes that form there. Guards,
  `needs` and `onlyWhen` need navigation/routes.kt (make:app 0.27+).

## Connected

| | |
|---|---|
| Start from | `artisan prompt routes` (what is broken), `artisan prompt <screen> "..."` |
| Commands | `artisan route:list`, `artisan make:feature`, `artisan make:guard` |
| Prove it | `artisan check:health routes` |
| Next to it | [feature.md](feature.md), [flags.md](flags.md) |
