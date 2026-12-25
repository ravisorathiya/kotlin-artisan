# The container

PhotoCraft's editor needs an `EditorRepository`. The repository needs a Context, and maybe the database. If
`EditorViewModel` builds all of that itself, it has to know how each piece is made, and a test can't give it a fake.

So the ViewModel only says what it needs, as a constructor parameter, and something else hands it over. In a
[multi-module](#/architecture/modules) artisan app, that something is the `Container`: one small class in `:domain`.
Each module tells it what it makes, in its own `ServiceProvider`. It's the idea behind Laravel's service container,
written by hand for Android: no Hilt, no Koin, no annotations, no generated code.

```tree
domain/src/main/java/com/example/photocraft/domain/
└── Container.kt               Container · ServiceProvider · inject()
data/src/main/java/com/example/photocraft/data/
└── DataServiceProvider.kt     The shared repositories
feature/editor/data/src/main/java/com/example/photocraft/feature/editor/data/
└── EditorServiceProvider.kt   The editor's own repository (make:feature editor --layers)
app/src/main/java/com/example/photocraft/
├── Providers.kt               Every provider, one line each (artisan adds them)
└── boot/AppBoot.kt            Container.boot(Providers.all(app))
```

## Run it

You don't create any of these files by hand. A multi-module app starts with the container in it:

```sh
artisan make:app --multi
```

After that, each feature made with `--layers` brings its own provider, and artisan adds its line to `Providers.kt`:

```sh
artisan make:feature editor --layers
```

::: details An app made before the container (0.25 – 0.26, with `Locator`)
It gets the container on its first `make:feature --layers`. Its `Locator` and the `XData.provide(this)` lines stay and
keep working.
:::

## What it changed in your project

| File | What |
|---|---|
| `domain/.../Container.kt` | The container: `singleton`, `bind`, `get`, `boot`, `inject()`, `fake` |
| `data/.../DataServiceProvider.kt` | The shared repositories' bindings (empty at first) |
| `feature/<name>/data/.../<Name>ServiceProvider.kt` | `singleton<EditorRepository> { EditorRepositoryImpl(app) }` |
| `app/.../Providers.kt` | `DataServiceProvider(app),` `EditorServiceProvider(app),` above `// artisan adds a provider here` |
| `app/.../boot/AppBoot.kt` | `Container.boot(Providers.all(app))`, before the Bootstrap chain (App.kt in apps made before `boot/`) |

## Wire it

A dependency makes the same short trip every time: bound in its module, asked for in the screen, taken in a constructor.
Let's follow the editor's repository.

::: steps

### Bind a repository

The interface, `EditorRepository`, lives in `domain`, where everyone can see it. The class that does the work lives in
`data`, and no screen ever names it. The provider sits next to that class and joins the two:

```kotlin title="feature/editor/data/.../EditorServiceProvider.kt" {3}
class EditorServiceProvider(private val app: Context) : ServiceProvider {
    override fun register() {
        singleton<EditorRepository> { EditorRepositoryImpl(app) }
    }
}
```

Read line 3 as "when someone asks for an `EditorRepository`, make this one". Nothing is made yet. The braces run the
first time somebody asks, and `singleton` keeps the result for everyone after that.

What if the implementation has a dependency of its own? Ask for it with `get()`, and the container finds it by type:

```kotlin
singleton<EditorRepository> { EditorRepositoryImpl(app, get()) }
```

### Ask for it in the screen

The repository is bound, so now somebody has to ask for it. That happens in one place, the `screenViewModel { }` lambda,
where the ViewModel is built:

```kotlin title="feature/editor/presentation/.../EditorActivity.kt"
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }
```

`Container.get()` doesn't name a type, because Kotlin reads it from the constructor. Add a dependency later, and this
line gets one more `Container.get()`.

### Take it in the constructor

On the other side, the ViewModel receives a plain parameter:

```kotlin title="feature/editor/presentation/.../EditorViewModel.kt" {3}
class EditorViewModel(
    private val handle: SavedStateHandle,
    private val repository: EditorRepository,
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState())
```

Look at what isn't here: `EditorViewModel` never mentions the container, or `EditorRepositoryImpl`. A test calls the
same constructor with a fake.

### No constructor of your own? `inject()`

That works for every class you build yourself. But Android builds your Activities, Workers, Services and
BroadcastReceivers, so you can't add a parameter to those. They ask with a delegate instead:

```kotlin
private val repository: EditorRepository by inject()
```

It asks the first time you read `repository`, not when the class is made.

### A module you add by hand

artisan writes the provider for the modules it makes. For one of your own, write an `XServiceProvider` like the one in
step 1, then list it, because a provider that isn't in this file never runs:

```kotlin title="app/.../Providers.kt" {4}
return listOf(
    DataServiceProvider(app),
    EditorServiceProvider(app),
    FiltersServiceProvider(app),
    // artisan adds a provider here
)
```

Leave the comment where it is. It's how artisan finds the place for the next one.

:::

## How it works

When the app starts, `AppBoot.kt` calls `Container.boot(...)`. It runs every provider's `register()` first, and only then
every `boot()`. So by the time a `boot()` runs, everything is bound, and the order of the list doesn't matter. Start-up
stays fast too, because registering only stores the lambdas.

You've met `singleton`, which makes one and keeps it. That's right for anything with state or a cost: a repository, the
database, Retrofit. For something cheap that each user should have to themselves, `bind` makes a new one on every
`get()`:

```kotlin
bind<ExportSession> { ExportSession() }
```

And when you ask for something nobody bound? The app stops, and the message says where to fix it:

```text
Nothing bound for EditorRepository: add singleton<EditorRepository> { ... } to its module's ServiceProvider, listed in Providers.kt
```

A unit test doesn't need any of this, since it calls the constructor itself. A test that starts the real app can swap one
binding, and clear them all when it's done:

```kotlin
Container.fake<EditorRepository>(FakeEditorRepository())
// ... the test ...
Container.reset()
```

Why by hand, and not Hilt or Koin? The container is short enough to read over a coffee, and it does what an app this size
needs: one instance, wiring per module, fakes in tests. There's no annotation processor to slow the build. Every binding
is a plain lambda, so R8 needs no keep rule and nothing breaks only in release.

## From here

The first thing you'll bind is probably a repository over the [Network](#/basics/network) or the
[Database](#/basics/database), and `make:database` writes that line for you. When one interface has two
implementations, and a config line should choose, that's [a driver](#/architecture/drivers).

## Takeaways

- A new dependency is one `singleton<Interface> { Impl(get()) }` line in its module's ServiceProvider.
- Classes take dependencies in the constructor. Only `screenViewModel { }` and `by inject()` ask the container.
- Bind with the Application (`app`), never an Activity or a View: a singleton outlives them.

## Remove it

The container comes with `:domain`. `artisan purge feature editor` removes the editor's modules; take its line out of
`Providers.kt` with them.
