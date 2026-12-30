# The Container

::: picture
You order a burger in an app, and it arrives. You don't know who made it, or where the buns came from. If the kitchen changes the
baker, you still just order a burger.
:::

PhotoCraft's `EditorViewModel` does the same. It asks for an `EditorRepository`, and never knows how one is made. The kitchen is the
**container**: one small class that knows how to make things, so your screens don't have to.

## The problem

The editor needs a repository. The repository needs the database, and the database needs a `Context`. So the screen makes all of it:

```kotlin title="EditorActivity.kt, making its own"
val database = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "photocraft.db").build()
val repository = EditorRepositoryImpl(applicationContext, database.photoDao())
val viewModel = EditorViewModel(repository)
```

It works. Then the gallery needs the same repository, and the export screen too, so these lines get copied. Now the app opens its
database three times. And when `EditorRepositoryImpl` needs one more thing, you go and find every screen that makes one.

The editor only wanted to edit photos. It shouldn't know what a database is called.

## The command to remember

Ask for the feature with its layers, and the kitchen comes with it:

```live
make:feature editor --layers
```

Hear "this screen needs data from somewhere"? Your fingers type `make:feature --layers`.

It's for a [multi-module](#/architecture/modules) app, the kind `artisan make:app --multi` makes.

## What it adds

Four small pieces, and each has one purpose:

```story
The promise | What the editor can ask for. | interface EditorRepository
The work | Who really does it. No screen ever names this class. | EditorRepositoryImpl
The recipe card | How to make one. The only place that knows. | EditorServiceProvider
The line on the list | The kitchen has this card now. | EditorServiceProvider(app)
```

artisan writes all four, and connects them. You write what the repository does.

## How it connects

The recipe card says: when someone asks for an `EditorRepository`, make this one.

```kotlin title="EditorServiceProvider.kt" {3}
class EditorServiceProvider(private val app: Context) : ServiceProvider {
    override fun register() {
        singleton<EditorRepository> { EditorRepositoryImpl(app) }
    }
}
```

The screen asks, in the one place where its ViewModel is made:

```kotlin title="EditorActivity.kt"
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, Container.get()) }
```

`Container.get()` doesn't say what it wants. It doesn't have to: Kotlin reads it from the ViewModel's constructor. And the ViewModel just
gets its burger:

```kotlin title="EditorViewModel.kt" {3}
class EditorViewModel(
    private val handle: SavedStateHandle,
    private val repository: EditorRepository,
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState())
```

Look at what isn't here: no container, no database, no `Impl`.

Now the repository needs one more thing, a DAO. If every screen made its own repository, the gallery, the editor and the export would all
have to change. Here it's one line on the recipe card, `EditorRepositoryImpl(app, get())`, and no screen notices.

## Add as many as you like

Each new thing is one line on a recipe card, and you can read what the app is made of:

```story
One for the whole app | Made the first time somebody asks, then shared. | singleton<EditorRepository> { EditorRepositoryImpl(app) }
One that needs another | It asks the kitchen too. | singleton<PhotoRepository> { PhotoRepositoryImpl(get()) }
A fresh one each time | For something cheap that nobody should share. | bind<ExportSession> { ExportSession() }
```

And all the cards are on one list, so nothing is hidden:

```kotlin title="app/.../boot/Providers.kt"
return listOf(
    DataServiceProvider(app),
    GalleryServiceProvider(app),
    EditorServiceProvider(app),
    // artisan adds a provider here
)
```

When the app starts, it reads the cards and makes nothing yet. So twenty of them don't slow the start down.

## What you win

For one screen with one repository, making it yourself is fine. Then the app grows:

| Later | Each screen makes its own | The container makes it |
|---|---|---|
| A second screen wants it | Copy the lines | `Container.get()` |
| The repository needs one more thing | Change every screen that makes one | Change one line |
| You swap Room for something else | Search for every `Impl` | One line on the recipe card |
| A test wants a fake | Start a real database | Pass the fake to the constructor |
| Something isn't there | A crash, somewhere | A message that says which line to add |

## To look things up

::: details Android makes my class, so I have no constructor
Activities, Workers, Services and BroadcastReceivers are made by Android. They ask with `inject()`:

```kotlin
private val repository: EditorRepository by inject()
```

It asks the first time you read `repository`, not when the class is made.
:::

::: details I made a module myself
Write an `XServiceProvider` like the one above, and add it to `Providers.kt`. A card that isn't on the list is never read. Leave the
`// artisan adds a provider here` comment where it is: it's how artisan finds the place for the next one.

Bind with the Application (`app`), never an Activity or a View. A singleton outlives them.
:::

::: details Nothing bound for EditorRepository
You asked for something no card makes. The app stops, and the message says where to fix it:

```text
Nothing bound for EditorRepository: add singleton<EditorRepository> { ... } to its module's ServiceProvider, listed in Providers.kt
```
:::

::: details How do I test with it?
A unit test doesn't need the container. It calls the constructor, with a fake. A test that starts the real app can swap one
thing, and clear everything when it's done:

```kotlin
Container.fake<EditorRepository>(FakeEditorRepository())
// ... the test ...
Container.reset()
```

One test comes with the app: `ContainerWiringTest` makes everything `Providers.kt` lists, once. A binding you forgot, or two that
need each other, fails there with its name, before a user opens the screen that needs it.
:::

::: details In what order does it start?
`boot/AppBoot.kt` calls `Container.boot(Providers.all(app))`. It runs every provider's `register()` first, and only then every
`boot()`. So in a `boot()` everything is there already, and the order of the list doesn't matter.
:::

::: details Where is it on disk?
```tree
domain/src/main/java/com/demo/photocraft/domain/
└── Container.kt               Container · ServiceProvider · inject()
data/src/main/java/com/demo/photocraft/data/
└── DataServiceProvider.kt     The shared repositories (empty at first)
feature/editor/data/src/main/java/com/demo/photocraft/feature/editor/data/
└── EditorServiceProvider.kt   The editor's own repository
app/src/main/java/com/demo/photocraft/boot/
├── Providers.kt               Every provider, one line each
└── AppBoot.kt                 Container.boot(Providers.all(app))
```
:::

::: details Why not Hilt or Koin?
It's the idea behind Laravel's service container, written by hand for Android. It's short enough to read over a coffee, and it does what
an app this size needs: one instance, wiring per module, fakes in tests. There's no annotation processor to slow the build,
and every binding is a plain lambda, so R8 needs no keep rule.
:::

::: details An app made before the container (0.25 – 0.26, with Locator)
It gets the container on its first `make:feature --layers`. Its `Locator` and the `XData.provide(this)` lines stay and keep
working.
:::

::: details Take it out
The container comes with `:domain`. `artisan purge feature editor` removes the editor's modules; take its line out of
`Providers.kt` with them.
:::

## From here

The first thing you'll bind is probably a repository over the [Network](#/basics/network) or the
[Database](#/basics/database), and `make:database` writes that line for you. When one interface has two
implementations, and a config line should choose, that's [a driver](#/architecture/drivers).
