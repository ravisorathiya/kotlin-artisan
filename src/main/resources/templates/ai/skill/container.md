# Skill: Dependencies through the Container (ServiceProvider, Providers.kt, constructor injection)

Use it whenever code needs something another module makes: a repository, the database, the API, a client. The app has
no DI library on purpose. `:domain` holds a small hand-written `Container`, like Laravel's service container. Each
module binds what it makes in its own `ServiceProvider`. Classes take what they need as constructor parameters.

## 1. The pieces

| Piece | Where | Who writes it |
|---|---|---|
| `Container`, `ServiceProvider`, `inject()` | `domain/.../domain/Container.kt` | artisan (make:app multi-module, or the first make:feature --layers) |
| `<Name>ServiceProvider(app)` | each data module: `:data`, `:feature:<name>:data`, later `:core:foundation:database` / `network` | artisan writes it; you add bindings |
| `Providers.kt` | `:app`, `boot/` (next to App.kt in older apps) | artisan adds a line for each module it makes; you add your own the same way |
| `Container.boot(Providers.all(app))` | `boot/AppBoot.kt`, before the Bootstrap chain (App.kt in older apps) | artisan |

## 2. Bind

```kotlin
class EditorServiceProvider(private val app: Context) : ServiceProvider {
    override fun register() {
        singleton<EditorRepository> { EditorRepositoryImpl(app, get(), get()) }   // made once, kept
        bind<ExportJob> { ExportJob(get()) }                                        // new one on every get()
    }
    override fun boot() { /* runs after every provider registered: needs another module's bindings */ }
}
```

- `singleton` for anything with state or a cost (repositories, the database, Retrofit). `bind` for cheap, per-use objects.
- `get()` inside a binding resolves by type. Bind the **interface** (from `:domain`) to the implementation (`internal` in the data module).
- Nothing is made at boot: each binding runs the first time something asks for it.
- A module you add by hand: write its `XServiceProvider` and add `XServiceProvider(app),` above
  `// artisan adds a provider here` in Providers.kt.

## 3. Use

```kotlin
// a screen: the factory lambda is the only place that asks the container
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }

// an Activity, Worker, Service or BroadcastReceiver (no constructor of its own)
private val repo: EditorRepository by inject()

// everything else: a constructor parameter
class EditorViewModel(private val handle: SavedStateHandle, private val repo: EditorRepository) : BaseViewModel<...>
```

**Never** call `Container.get()` inside a ViewModel, a repository or a use case. Take the dependency as a parameter, so a
test passes a fake.

## 4. Test

```kotlin
val vm = EditorViewModel(SavedStateHandle(mapOf("id" to 7L)), FakeEditorRepository())   // no container at all
```

A test that starts the real wiring (a feature test) can swap one binding: `Container.fake<EditorRepository>(FakeEditorRepository())`,
and `Container.reset()` after it.

## Asked for, and not bound

`ContainerWiringTest` makes everything that is bound. It can't see a screen that asks for something nobody binds: that is `artisan check:health container`,
and the fix is in `artisan prompt container`.

## Checklist

1. The interface in `:domain` (or `:feature:<name>:domain`), the implementation in the data module.
2. One `singleton<Interface> { Impl(get()) }` line in that module's ServiceProvider.
3. The provider is listed in Providers.kt (artisan does this for the modules it makes).
4. The consumer takes it in its constructor; the screen passes `Container.get()` in `screenViewModel { }`.
5. Build: `./gradlew assembleDebug`, then open the screen once.

## Gotchas

- "Nothing bound for X": the binding is missing, or its provider isn't in Providers.kt.
- A binding that asks for itself (A needs B, B needs A) loops: break it with a third type, or `boot()`.
- An app from before the container still has `Locator` and `XData.provide(this)` lines: they keep working. New code
  uses the Container; move an old `Locator.provide` into a ServiceProvider when you touch it.
- Don't keep an Activity, a View or a Fragment in a singleton: it leaks. Bind with the Application (`app`).

## Connected

| | |
|---|---|
| Start from | `artisan prompt container` (what isn't bound), `artisan prompt "..."` |
| Commands | `artisan list:bindings`, `artisan list:modules` |
| Prove it | `artisan check:health container` |
| Next to it | [feature.md](feature.md), [database.md](database.md), [network.md](network.md) |
