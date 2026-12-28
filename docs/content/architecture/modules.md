# Modules and Features

::: demo
PhotoCraft has two features: `:feature:gallery` (with its own domain and data) and `:feature:editor` (Editor and Preview). Main opens the gallery by route. Built in [step 2](#/build/screens).
:::

## What it sets up

::: picture
You can paint the kitchen while somebody sleeps in the bedroom, because there's a wall between them. And you go from one to the
other through the hallway, not through the wall.
:::

In a small app, one big room is fine. Later the build gets slow, and nobody can change the gallery without waking up the
editor. A module is the wall, and a [route](#/architecture/navigation) is the hallway.

`make:app` can write the app as one module (the default) or as **many modules**: `:app` is the launcher, each feature
is its own module, and the shared business logic is in `:domain` and `:data`. `make:feature` adds a feature, and
`make:screen` adds one screen to a module you pick. No module depends on another feature or on the app: screens
open each other **by route**, and repositories come from the **[Container](#/architecture/container)**. There's no DI library and no factory class.

```tree
PhotoCraft/
├── app/                      The launcher: App.kt (one line), boot/, Splash, Language, Settings, the update dialog
├── feature/
│   ├── main/                 MainActivity (make:app)
│   ├── editor/               make:feature editor: one module, its screens
│   └── gallery/              make:feature gallery --layers: a folder with three modules side by side
│       ├── presentation/     GalleryActivity, ViewModel, State, Action, Event, layout, strings
│       ├── domain/           GalleryRepository, GalleryItem (plain Kotlin)
│       └── data/             GalleryRepositoryImpl, GalleryServiceProvider
├── domain/                   Shared: models, repository interfaces, the Container (plain Kotlin)
├── data/                     Shared: the repository implementations, DataServiceProvider
├── config/                   Every switch, one file per concern (app.kt, ads.kt ...)
└── core/                     The 11 core modules (the same in every app)
```

<figure class="mods">
<svg viewBox="0 0 640 270" role="img" aria-label="The app depends on each feature. Every feature depends on the shared domain and on the core modules through bootstrap. Data depends on domain. Features never depend on each other: they open each other by route.">
<defs><marker id="mods-arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path class="arrow-head" d="M0 0L10 5L0 10z"/></marker></defs>
<path class="edge" d="M320 50 L105 106" marker-end="url(#mods-arrow)"/>
<path class="edge" d="M320 50 L320 106" marker-end="url(#mods-arrow)"/>
<path class="edge" d="M320 50 L535 106" marker-end="url(#mods-arrow)"/>
<path class="edge" d="M105 146 L105 182 L535 182"/>
<path class="edge" d="M320 146 L320 182"/>
<path class="edge" d="M535 146 L535 182"/>
<path class="edge" d="M105 182 L105 216" marker-end="url(#mods-arrow)"/>
<path class="edge" d="M535 182 L535 216" marker-end="url(#mods-arrow)"/>
<path class="edge" d="M255 238 L174 238" marker-end="url(#mods-arrow)"/>
<g class="no-link"><path d="M388 128 L467 128"/><text class="no-x" x="427" y="134">✕</text><text class="no-label" x="427" y="104">by route only</text></g>
<g class="node app" style="--n:0"><rect x="250" y="14" width="140" height="36" rx="9"/><text x="320" y="37">:app</text></g>
<g class="node" style="--n:1"><rect x="40" y="110" width="130" height="36" rx="9"/><text x="105" y="133">:feature:main</text></g>
<g class="node" style="--n:2"><rect x="255" y="110" width="130" height="36" rx="9"/><text x="320" y="133">:feature:editor</text></g>
<g class="node" style="--n:3"><rect x="470" y="110" width="130" height="36" rx="9"/><text x="535" y="133">:feature:gallery</text></g>
<g class="node shared" style="--n:4"><rect x="40" y="220" width="130" height="36" rx="9"/><text x="105" y="243">:domain</text></g>
<g class="node shared" style="--n:5"><rect x="255" y="220" width="130" height="36" rx="9"/><text x="320" y="243">:data</text></g>
<g class="node core" style="--n:6"><rect x="470" y="220" width="130" height="36" rx="9"/><text x="535" y="243">:core (bootstrap)</text></g>
</svg>
<figcaption>Arrows flow the way dependencies point. Features meet only below them, in <code>:domain</code> and the core; never each other.</figcaption>
</figure>

::: details The same, as text
```layers
# :app // the launcher. It knows every feature, and binds what they need
:feature:main | the first screen
:feature:editor | one feature, one module
:feature:gallery | presentation, domain and data side by side (`--layers`)
# :domain and :data // what features share, without knowing each other
:domain | the interfaces and the container
:data | the classes behind them
# :core // comes whole, through `bootstrap`
:core:platform:bootstrap | every core module, in one line
```

A feature never depends on another feature. It opens one [by its route](#/architecture/navigation), and shares through
`:domain`.
:::

Why `:domain` and `:data` aren't under `core/`: core is infrastructure that's the same in every app (theme, ads,
Firebase). `domain` and `data` are this app's own logic.

## Run it

A new room, with its walls and its door to the hallway:

```live
make:feature editor
```

You decide once, when you create the app. After that, each feature is one command:

```sh
artisan make:app                          # asks the colour, then "Multi-module?" (Enter = no)
artisan make:app --multi                  # multi-module, no question
artisan make:feature editor               # a feature: its module (or feature/editor in a one-module app)
artisan make:feature "photo editor"       # :feature:photo-editor, PhotoEditorActivity, Routes.PHOTO_EDITOR
artisan make:feature editor --layers      # feature/editor/: :presentation, :domain and :data side by side
artisan make:screen preview               # one screen, in the module you pick
artisan make:screen gallery --context     # its ViewModel gets the Application
```

With no name, `make:feature` and `make:screen` ask for one. Every form of a name works: `photo editor`,
`PhotoEditor`, `photo-editor`, `photo_editor`.

## What it changed in your project

A new module touches more files than you'd like to remember. These are all of them:

| File | Change |
|---|---|
| `settings.gradle(.kts)` | `// feature:` and `// data:` groups of includes, after the core block |
| `app/build.gradle(.kts)` | `implementation(project(":feature:<name>"))` (with `--layers`: `:feature:<name>:presentation` and `:feature:<name>:data`), `implementation(project(":data"))` |
| `feature/<name>/build.gradle(.kts)` (with `--layers`: `feature/<name>/presentation/`, `domain/`, `data/`) | A library module in the app's style (plugins, compileSdk, minSdk, JVM target, catalog), `viewBinding = true` |
| `feature/<name>/src/main/AndroidManifest.xml` | The feature's activity (`nosensor`, like every screen) |
| `core/platform/base/.../nav/Routes.kt` | `const val EDITOR = "editor"` (yours: never overwritten) |
| `app/.../navigation/routes.kt` | `Routes.EDITOR opens EditorActivity::class`; with `--layers`, `EditorServiceProvider(app)` in `boot/Providers.kt` |
| `values*/strings.xml` | `editor_title`, `editor_back`, in English in every language folder: translate them there |
| `ai/.../event/event.md` | `editor_on_create`, `editor_on_resume`, `editor_on_pause`, `editor_on_destroy`, `editor_back_click` |

## Wire it

::: steps
### Open the feature from another module

Main can't import the gallery's Activity, because it doesn't know that module. So it asks for the screen by name:

```kotlin
binding.mainEdit.onClick { open(Routes.GALLERY) }                   // Main → Gallery
open(Routes.EDITOR) { putExtra("id", photo.id) }                     // Gallery → Editor, with the photo
Ads.inter(this, "main_open_gallery") { open(Routes.GALLERY) }        // an interstitial first
```

`open` is in `<app>.base.nav`. Inside the same module, open a screen directly: `start<PreviewActivity>()`.

### Read what it was opened with

The editor now has an id to look up. It doesn't have to dig in the Intent: the extras are in the ViewModel's handle:

```kotlin
class EditorViewModel(
    private val handle: SavedStateHandle,
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState()) {
    private val id: Long = handle["id"] ?: 0L
    val query = handle.getStateFlow("query", "")
    fun search(text: String) { handle["query"] = text }
}
```

`query` goes in the same handle, so what the user typed is still there after Android kills the app in the background.

### Give it a repository

An id is not a photo. Something has to load it, and that's a repository. The interface goes in `:domain` (or the feature's own `domain`), the implementation in `:data`, bound once:

```kotlin
// :domain
interface PhotoRepository { suspend fun all(): List<Photo> }

// :data, DataServiceProvider.kt (listed in Providers.kt)
singleton<PhotoRepository> { PhotoRepositoryImpl(app) }

// the screen
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }
```

### A ViewModel that needs a Context

Most ViewModels don't need one. When yours does, to read a file or a system service, take the Application:

```kotlin
class GalleryViewModel(app: Application, private val handle: SavedStateHandle) :
    BaseAndroidViewModel<GalleryState, GalleryAction, GalleryEvent>(app, GalleryState())

private val viewModel by screenViewModel { handle -> GalleryViewModel(application, handle) }
```

`context` in it is the Application: safe to keep, unlike an Activity.

### Sync Gradle

New modules only exist for Android Studio after a sync, so do it once, then run the app.
:::

## How it works

- **Routes.** `Navigator` (in `:core:platform:base`) maps a route name to an Activity class. `:app` is the only
  module that sees every Activity, so [`navigation/routes.kt`](#/architecture/navigation) fills the map before any
  screen opens. A feature calls `open(Routes.X)`: it never imports another module's Activity, so there's no cycle.
  `open` returns `false` and logs why when a screen stays shut (no line for it, a flag off, a guard, a missing
  extra). `Navigator.screen(route)` (used by Splash and Language) fails with a message naming routes.kt, because
  that's a wiring mistake.
- **`screenViewModel { }`.** It's `by viewModels { viewModelFactory { initializer { create(createSavedStateHandle()) } } }`:
  the lambda is the factory, and it runs once per ViewModel. `createSavedStateHandle()` fills the handle with the
  Intent's extras and saves it with the Activity's state.
- **The Container.** A map from an interface to its maker. Each data module binds its own in a `ServiceProvider`;
  `boot/Providers.kt` lists them, and `boot/AppBoot.kt` boots them once. A `singleton` is made the first time it's asked for, then
  kept. Nothing bound fails with a message naming the ServiceProvider. A test never touches it: it passes a fake to
  the ViewModel's constructor. More in [The Container](#/architecture/container).
- **The markers.** `make:feature` writes in `Routes.kt`, `navigation/routes.kt` and `boot/Providers.kt` before the lines
  `// artisan make:feature adds a route here` and `// artisan adds a provider here`. Keep them.

## Takeaways

- Walls between features, one hallway for all: a feature depends on `:core:platform:bootstrap` and `:domain`, never on another feature.
- Another module's screen opens with `open(Routes.X)`; a screen in the same module with `start<X>()`.
- A dependency is a ViewModel constructor parameter; `screenViewModel { handle -> X(handle, Container.get()) }`
  passes it.
- Shared logic goes in `:domain` / `:data`; logic only one feature uses goes in its own `--layers` modules.

## Remove it

```sh
artisan purge feature editor     # its folder, includes, the app dependency, the route, the provide line, events
```

Code that still calls `open(Routes.EDITOR)` won't compile until you remove those calls.
