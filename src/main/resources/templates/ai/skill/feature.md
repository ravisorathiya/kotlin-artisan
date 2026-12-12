# Skill: Features, screens and modules (make:feature, make:screen, routes, Locator)

Use it when you add a screen or a feature, open a screen of another module, give a screen a repository, or touch the
module structure of a `make:app` app (one module, or `:app` + `:feature:*` + `:domain` + `:data`).

## 1. Is this app multi-module?

`settings.gradle(.kts)` has a `// feature:` group with `include(":feature:main")`: yes. Otherwise every screen is in
`:app` under `feature/<name>/`.

```
:app                 launcher: App.kt, Splash, Language, Settings, update dialog, the route table
:feature:<name>      one feature's screens; depends on :core:platform:bootstrap and :domain only
:feature:<name>:presentation / :domain / :data   (--layers) side by side in feature/<name>/: screens, then code only that feature uses
:domain              shared models, repository interfaces, use cases, Locator: plain Kotlin, no Android types
:data                shared repository implementations; Data.provide(context) registers them
```

**Never** make a feature depend on another feature or on `:app`. **Never** put an SDK in a feature: it goes in a
`core/integration/` module.

## 2. Add one

```sh
artisan make:feature editor            # a feature (module, or package in a one-module app), wired with Routes.EDITOR
artisan make:feature editor --layers   # feature/editor/{presentation,domain,data}: screens in :presentation
artisan make:screen preview            # one screen in a module you pick (--module :feature:editor)
artisan make:screen gallery --context  # the ViewModel gets the Application (BaseAndroidViewModel)
```

It writes `<Name>Activity`, `<Name>ViewModel`, `<Name>State`, `<Name>Action`, `<Name>Event`, `activity_<name>.xml`
(view binding), the manifest entry, `<name>_title` / `<name>_back` in every language folder (English: translate) and
the events `<name>_on_create|resume|pause|destroy`, `<name>_back_click` in `event/event.md`. Then fill in the
State, the Actions and the layout; keep the logic in the ViewModel.

## 3. Open a screen

| From | Call |
|---|---|
| the same module | `start<PreviewActivity>()` / `start<PreviewActivity> { putExtra("id", id) }` |
| another module | `open(Routes.EDITOR)` / `open(Routes.EDITOR) { putExtra("id", id) }` (`<app>.base.nav.open`) |
| behind an interstitial | `Ads.inter(this, "main_open_editor") { open(Routes.EDITOR) }` |

A new route: `const val X = "x"` in `core/platform/base/.../nav/Routes.kt` and `route(Routes.X, XActivity::class.java)`
in `Bootstrap.setRoutes { }` in App.kt (make:feature does both, before the `// artisan make:feature adds a route here`
lines: keep those lines).

## 4. The ViewModel: state, SavedStateHandle, dependencies

```kotlin
class EditorViewModel(
    private val handle: SavedStateHandle,          // Intent extras + survives process death
    private val repository: EditorRepository,      // a dependency: a plain parameter
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState())

// the Activity: the lambda is the factory, it runs once per ViewModel
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Locator.get()) }
```

- `handle.get<Long>("id")` reads an extra; `handle["query"] = text` / `handle.getStateFlow("query", "")` keep a value.
- Needs a Context? `BaseAndroidViewModel<S, A, E>(app, initial)` and `screenViewModel { h -> X(application, h) }`.
  Use `context` (the Application). Never pass an Activity or a View to a ViewModel.
- Never `by viewModels()` with a hand-written `ViewModelProvider.Factory`; never `Locator.get()` inside the ViewModel
  (tests pass fakes through the constructor).

## 5. A repository

1. The interface (and its models) in `:domain`, or in `:feature:<name>:domain` when only that feature uses it.
2. The implementation in `:data` (or `:feature:<name>:data`), `internal`, work on `Dispatchers.IO`.
3. Provide it once in that module's `provide(context)`: `Locator.provide(XRepository::class) { XRepositoryImpl(app) }`.
   App.kt calls `Data.provide(this)` and each `<Name>Data.provide(this)` before Bootstrap.
4. The screen passes `Locator.get()` in `screenViewModel { }`.

## Checklist

1. `artisan make:feature <name>` or `make:screen <name>`; never copy another screen by hand.
2. Fill State / Action / Event and the layout (`?attr/app*` colours, `@string/` texts).
3. Cross-module navigation by route only.
4. Translate the new strings (`artisan check:strings`), add any new event rows (`artisan check:events`).
5. Build: `./gradlew assembleDebug`.

## Gotchas

- A feature module can't see `:app`'s resources (`@string/app_name`, `@drawable/ic_x`): give it its own, or put shared
  ones in a core module. Main's toolbar title comes from `applicationInfo.loadLabel(packageManager)` for that reason.
- `Navigator.screen(Routes.X)` throws when App.kt didn't register the route: add the `route(...)` line.
- `Locator.get()` throws when nothing provided the type: add the `provide` line and make sure App.kt calls it.
- `artisan purge feature <name>` removes a feature; calls to `open(Routes.<NAME>)` must go too.
