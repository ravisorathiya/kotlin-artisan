# The container

Every dependency in a multi-module artisan app comes from one small class, the `Container` in `:domain`. It's
Laravel's service container for Android, written by hand: no Hilt, no Koin, no annotations, no code generation. Each
module binds what it makes in its own `ServiceProvider`. `Providers.kt` lists them, and `boot/AppBoot.kt` boots them with one line.
Classes take what they need as constructor parameters.

```tree
domain/src/main/java/com/example/photocraft/domain/
└── Container.kt               Container · ServiceProvider · inject()
data/src/main/java/com/example/photocraft/data/
└── DataServiceProvider.kt     the shared repositories
feature/editor/data/src/main/java/com/example/photocraft/feature/editor/data/
└── EditorServiceProvider.kt   the editor's own repository (make:feature editor --layers)
app/src/main/java/com/example/photocraft/
├── Providers.kt               every provider, one line each (artisan adds them)
└── boot/AppBoot.kt            Container.boot(Providers.all(app))
```

## Run it

```sh
artisan make:app --multi                 # :domain with the Container, :data with DataServiceProvider, Providers.kt
artisan make:feature editor --layers     # EditorServiceProvider, and its line in Providers.kt
```

An app made before the container (0.25 – 0.26, with `Locator`) gets the container on its first `make:feature --layers`.
Its `Locator` and the `XData.provide(this)` lines stay and keep working.

## What it changed in your project

| File | What |
|---|---|
| `domain/.../Container.kt` | the container: `singleton`, `bind`, `get`, `boot`, `inject()`, `fake` |
| `data/.../DataServiceProvider.kt` | the shared repositories' bindings (empty at first) |
| `feature/<name>/data/.../<Name>ServiceProvider.kt` | `singleton<EditorRepository> { EditorRepositoryImpl(app) }` |
| `app/.../Providers.kt` | `DataServiceProvider(app),` `EditorServiceProvider(app),` above `// artisan adds a provider here` |
| `app/.../boot/AppBoot.kt` | `Container.boot(Providers.all(app))`, before the Bootstrap chain (App.kt in apps made before `boot/`) |

## Wire it

::: steps

### Bind a repository

The interface lives in `:domain` (or the feature's own `domain`). Its implementation is bound in the data module's
provider, one line:

```kotlin title="feature/editor/data/.../EditorServiceProvider.kt"
class EditorServiceProvider(private val app: Context) : ServiceProvider {
    override fun register() {
        singleton<EditorRepository> { EditorRepositoryImpl(app, get()) }   // get(): anything bound, by type
    }
}
```

### Ask for it in the screen

The `screenViewModel { }` lambda is the only place that asks the container:

```kotlin title="feature/editor/presentation/.../EditorActivity.kt"
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }
```

### Take it in the constructor

```kotlin title="feature/editor/presentation/.../EditorViewModel.kt"
class EditorViewModel(
    private val handle: SavedStateHandle,
    private val repository: EditorRepository,     // a plain parameter: a test passes a fake
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState())
```

### No constructor of your own? `inject()`

An Activity, a Worker, a Service or a BroadcastReceiver is made by Android, so it asks with a delegate:

```kotlin
private val repository: EditorRepository by inject()
```

### A module you add by hand

Write its `XServiceProvider` and add `XServiceProvider(app),` above `// artisan adds a provider here` in `Providers.kt`.

:::

## How it works

- **`singleton<T> { }`** makes `T` once, the first time something asks for it, then keeps it. It's thread-safe
  (`lazy`). Use it for repositories, the database, Retrofit, anything with state or a cost.
- **`bind<T> { }`** makes a new `T` on every `get()`. Use it for cheap objects with state per use.
- **`get()`** inside a binding resolves by type, so a binding reads like the constructor it calls.
- **`Container.boot(providers)`** runs every provider's `register()`, then every `boot()`. Nothing is made at boot:
  bindings run when first asked for, so start-up stays fast.
- **A mistake says where to fix it.** Nothing bound for a type fails with
  `Nothing bound for EditorRepository: add singleton<EditorRepository> { ... } to its module's ServiceProvider, listed in Providers.kt`.
- **No reflection.** Every binding is a plain lambda, so R8 needs no keep rule and nothing breaks in release.
- **Tests skip it.** A unit test calls the constructor with a fake. A test that starts the real wiring can swap one
  binding with `Container.fake<EditorRepository>(FakeEditorRepository())`, then `Container.reset()`.

Why by hand and not Hilt or Koin: the container is about 60 lines you can read in a minute. It does what an app this
size needs (one instance, wiring per module, fakes in tests), with no annotation processor and no build time.

## Takeaways

- A new dependency is one `singleton<Interface> { Impl(get()) }` line in its module's ServiceProvider.
- Classes take dependencies in the constructor. Only `screenViewModel { }` and `by inject()` ask the container.
- One interface, two implementations, and a config line to choose: [Swap a driver](#/architecture/drivers).
- `Providers.kt` lists every provider. artisan adds a line for each module it makes.
- Bind with the Application (`app`), never an Activity or a View: a singleton outlives them.

## Remove it

The container comes with `:domain`. `artisan purge feature editor` removes the editor's modules; take its line out of
`Providers.kt` with them.
