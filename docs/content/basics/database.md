# Database

::: demo
PhotoCraft keeps its edits on the phone: a `photo` table (the file, its size, a favourite flag) and an `album`
table. One command writes both, and the editor's repository takes `PhotoDao` as a constructor parameter.
:::

`:core:foundation:database` is the app's Room database: one entity and one DAO per table, `AppDatabase`, its
migrations. There is ONE database for the app: the container makes it the first time something asks and hands out the
same one after that. No `@Volatile INSTANCE`, no `synchronized`, no DI library.

```sh
artisan make:database     # asks the name, the tables, then each table's columns
```

```
Database name? [photo_craft.db] ›
Tables? (comma separated, e.g. photo, album) › photos, albums
Columns for photo? (name or name:type, types string/int/long/bool/float/double/date) › title, path, sizeBytes:long, favourite:bool
Columns for album? › name, cover:string?
```

No questions: `artisan make:database --name photos --tables photo,album --columns "photo=title,path,sizeBytes:long;album=name"`.
It needs the multi-module app (`:domain` and `:data`, from `make:app`).

## What it writes

```tree
core/foundation/database/
├── build.gradle.kts                 # Room + KSP, in your build's style (catalog or not, Kotlin or Groovy DSL)
├── schemas/                         # each version's schema, written by Room on build: commit it
└── src/main/java/<app>/database/
    ├── AppDatabase.kt               # the tables, the version, create() and inMemory()
    ├── Converters.kt                # Date ↔ Long (yours: add more)
    ├── migrations/Migrations.kt     # every schema change, in order (yours)
    ├── photo/Photo.kt               # @Entity: id, your columns, createdAt
    ├── photo/PhotoDao.kt            # all(): Flow, byId, save (@Upsert), delete, clear
    └── album/…
config/…/database.kt # DatabaseConfig: NAME, DESTRUCTIVE_IN_DEBUG
data/…/DatabaseServiceProvider.kt    # ONE AppDatabase (singleton), a bind per DAO
app/…/Providers.kt                   # + DatabaseServiceProvider(app),
```

## How it connects

```flow
App.onCreate --> Container.boot(Providers.all(this)) // DatabaseServiceProvider registers, nothing opens yet
  --> "singleton<AppDatabase> { AppDatabase.create(app) }" // made the first time something asks, then kept
    --> "bind<PhotoDao> { get<AppDatabase>().photoDao() }"
      --> PhotoRepositoryImpl(dao = get()) // the repository takes the DAO
        --> "the ViewModel collects dao.all() (a Flow) in onStart()"
          --> "the screen shows the state; a save updates it by itself"
```

```kotlin
// data/.../DatabaseServiceProvider.kt (written by artisan)
class DatabaseServiceProvider(private val app: Context) : ServiceProvider {
    override fun register() {
        singleton<AppDatabase> { AppDatabase.create(app) }

        bind<PhotoDao> { get<AppDatabase>().photoDao() }
        bind<AlbumDao> { get<AppDatabase>().albumDao() }
        // artisan make:database adds a dao binding here
    }
}
```

## Use a table

```kotlin
// :data: the repository takes the DAO as a constructor parameter
class PhotoRepositoryImpl(private val dao: PhotoDao) : PhotoRepository {
    override fun photos(): Flow<List<Photo>> = dao.all()
    override suspend fun save(photo: Photo) { dao.save(photo) }
}

// its ServiceProvider
singleton<PhotoRepository> { PhotoRepositoryImpl(dao = get()) }

// the ViewModel
override suspend fun onStart() {
    repository.photos().collect { _state.value = State.Ready(it) }
}
```

A query is a function in the DAO:

```kotlin
@Query("SELECT * FROM photo WHERE favourite = 1 ORDER BY createdAt DESC")
fun favourites(): Flow<List<Photo>>
```

## Columns

| You write | Kotlin | SQLite |
|---|---|---|
| `title` or `title:string` | `String = ""` | `TEXT NOT NULL` |
| `count:int` / `sizeBytes:long` | `Int = 0` / `Long = 0L` | `INTEGER NOT NULL` |
| `favourite:bool` | `Boolean = false` | `INTEGER NOT NULL` |
| `ratio:float` / `price:double` | `Float = 0f` / `Double = 0.0` | `REAL NOT NULL` |
| `takenAt:date` | `Date = Date()` (through `Converters`) | `INTEGER NOT NULL` |
| `note:string?` | `String? = null` | `TEXT` |

Every table also has `id` (`@PrimaryKey(autoGenerate = true)`) and `createdAt`.

## Change it later

**A table:** run `artisan make:database` again. It asks "More tables?", then writes the entity and the DAO, adds
them to `AppDatabase` and the provider, raises the version and adds the migration:

```kotlin
// migrations/Migrations.kt
val all: Array<Migration> = arrayOf(
    // 1 → 2: tag (artisan make:database)
    migration(
        1, 2,
        "CREATE TABLE IF NOT EXISTS `tag` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
    ),
    // artisan make:database adds a migration here
)
```

**A column:** by hand, in three places: the field in the entity (with a default), `version = n + 1` in
`AppDatabase`, and `migration(n, n + 1, "ALTER TABLE `photo` ADD COLUMN `caption` TEXT NOT NULL DEFAULT ''")`.
Build once and compare with `schemas/<n + 1>.json`: its `createSql` is what Room expects.

::: tip Debug builds forgive, release builds don't
With `DatabaseConfig.DESTRUCTIVE_IN_DEBUG = true`, a debug build whose migration is missing starts with an empty
database instead of crashing. A release build never does that: users would lose their data. Every schema change
ships with its migration.
:::

## Test

```kotlin
Container.fake<AppDatabase>(AppDatabase.inMemory(context))   // a fresh, empty database for this test
val dao = Container.get<AppDatabase>().photoDao()
dao.save(Photo(title = "sunset"))
dao.all().first().size shouldBe 1
```

A repository test needs no database at all: pass a fake DAO as the constructor parameter.

## Rules

- One database: never `Room.databaseBuilder` or `AppDatabase.create` outside the provider. Two instances of one
  file break Room's change tracking.
- The DAO goes into a repository, never into a screen or a ViewModel directly.
- Never edit a migration that shipped; add the next one.
- Commit `schemas/`.
- Agents: the `database` skill (`artisan install:skills`).

## Remove it

`artisan purge database` takes out the module, `config/database.kt`, the provider and its line in `Providers.kt`, and
the Room and KSP plugins when nothing else uses them. It stops while your code still uses the database.
