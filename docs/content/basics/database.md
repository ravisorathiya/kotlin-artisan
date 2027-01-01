# Database

::: demo
PhotoCraft keeps its edits on the phone: a `photo` table (the file, its size, a favourite flag) and an `album`
table. One command writes both, and the editor's repository takes `PhotoDao` as a constructor parameter.
:::

::: picture
Your gallery has albums: trips, food, screenshots. You close the app, and tomorrow they're all still there. You add a new album, and
the old ones don't lose a single photo.
:::

What the user makes belongs in a place like that, so it's still there tomorrow, with or without internet. On Android that place is Room, and it's
a lot of work before the first row is saved: an entity, a DAO, a database class, a singleton that's safe between threads,
and a **migration** for every table you add later.

`make:database` asks what you want to keep and writes all of it, as `:core:foundation:database`:

```sh
artisan make:database
```

```text
Database name? [photo_craft.db] ›
Tables? (comma separated, e.g. photo, album) › photos, albums
Columns for photo? (name or name:type, types string/int/long/bool/float/double/date) › title, path, sizeBytes:long, favourite:bool
Columns for album? › name, cover:string?
```

Those four answers are the whole setup. If you'd rather not be asked, for a script or an agent, give them up front:

```sh
artisan make:database --name photos --tables photo,album --columns "photo=title,path,sizeBytes:long;album=name"
```

It needs the [multi-module app](#/architecture/modules), because the database is handed out through `:domain` and `:data`.

## The command to remember

A new database is one line. So is the next table:

```live
make:database --tables photo
```

Hear "it should still be there tomorrow"? Your fingers type `make:database`.

## What it writes

Each table gets a folder with its entity and its DAO. The rest is written once for the whole app:

```tree
core/foundation/database/
├── build.gradle.kts   Room + KSP, in your build's style (catalog or not, Kotlin or Groovy DSL)
├── schemas/   Each version's schema, written by Room on build: commit it
└── src/main/java/<app>/database/
    ├── AppDatabase.kt   The tables, the version, create() and inMemory()
    ├── Converters.kt   Date ↔ Long (yours: add more)
    ├── migrations/Migrations.kt   Every schema change, in order (yours)
    ├── photo/Photo.kt   @Entity: id, your columns, createdAt
    ├── photo/PhotoDao.kt   all(): Flow, byId, save (@Upsert), delete, clear
    └── album/…
config/…/database.kt   DatabaseConfig: NAME, DESTRUCTIVE_IN_DEBUG
data/…/DatabaseServiceProvider.kt   ONE AppDatabase (singleton), a bind per DAO
app/…/Providers.kt   + DatabaseServiceProvider(app),
```

## How it connects

```story in order
The app starts | The database is registered. Nothing opens yet, so the start stays fast. | Container.boot(Providers.all(app))
Something asks for photos | Now the database is made, once, and kept. | singleton<AppDatabase> { }
The repository gets its DAO | As a constructor parameter. It never sees the database. | PhotoRepositoryImpl(dao = get())
The ViewModel listens | `all()` is a Flow: it speaks up on every change. | dao.all()
The user saves, the list updates | By itself. Nobody calls refresh. | dao.save(photo)
```

There's one database for the whole app, and this is the file that makes sure of it. [The Container](#/architecture/container)
runs the `singleton` line the first time something asks, and hands out the same database after that:

```kotlin title="data/.../DatabaseServiceProvider.kt" {3}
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

The tables exist, and nothing uses them yet. A screen shouldn't talk to a DAO, so a repository goes in between. It takes
the DAO as a constructor parameter:

```kotlin title="data/.../PhotoRepositoryImpl.kt"
class PhotoRepositoryImpl(private val dao: PhotoDao) : PhotoRepository {
    override fun photos(): Flow<List<Photo>> = dao.all()
    override suspend fun save(photo: Photo) { dao.save(photo) }
}
```

Bind it next to the other repositories, in the module's own provider. `get()` finds the `PhotoDao` that artisan bound for
you:

```kotlin title="data/.../DataServiceProvider.kt"
singleton<PhotoRepository> { PhotoRepositoryImpl(dao = get()) }
```

Now the ViewModel can listen:

```kotlin
override suspend fun onStart() {
    repository.photos().collect { _state.value = State.Ready(it) }
}
```

Look at what's missing: nobody asks for the list again after a save. `all()` returns a `Flow`, so Room sends a new list each
time the table changes, and the screen follows.

`all()` gives you everything. For anything more special, write a function in the DAO, and Room checks the SQL when you
build:

```kotlin
@Query("SELECT * FROM photo WHERE favourite = 1 ORDER BY createdAt DESC")
fun favourites(): Flow<List<Photo>>
```

::: agent
The table is there, and no screen uses it yet:

```sh
artisan prompt gallery "keep favourites in the database"
```
:::

## Columns

When `make:database` asks for the columns, a name alone is text. Add a type after a colon for the rest, and a `?` when the
value may be missing:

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

Your app is on people's phones, with their photos in it, and now you need a new table. The data must survive the update.
That's what a migration is for, and for a new table artisan writes it.

**A table:** run `artisan make:database` again. It asks "More tables?", writes the entity and the DAO, adds them to
`AppDatabase` and the provider, raises the version, and adds the migration:

```kotlin title="core/foundation/database/.../migrations/Migrations.kt"
val all: Array<Migration> = arrayOf(
    // 1 → 2: tag (artisan make:database)
    migration(
        1, 2,
        "CREATE TABLE IF NOT EXISTS `tag` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
    ),
    // artisan make:database adds a migration here
)
```

**A column:** this one is yours, in three places. Add the field to the entity, with a default. Raise `version` in
`AppDatabase` by one. Then add the migration that takes the old version to the new one:

```kotlin
migration(2, 3, "ALTER TABLE `photo` ADD COLUMN `caption` TEXT NOT NULL DEFAULT ''"),
```

Not sure the SQL is right? Build once and open `schemas/3.json`. Its `createSql` is what Room expects.

::: warning Debug builds forgive, release builds don't
With `DatabaseConfig.DESTRUCTIVE_IN_DEBUG = true`, a debug build whose migration is missing starts with an empty
database instead of crashing. A release build never does that: users would lose their data. Every schema change
ships with its migration.
:::

## Test

To test a query, swap the real database for one that lives in memory. It's empty at the start and gone at the end:

```kotlin
Container.fake<AppDatabase>(AppDatabase.inMemory(context))
val dao = Container.get<AppDatabase>().photoDao()
dao.save(Photo(title = "sunset"))
dao.all().first().size shouldBe 1
```

A repository test needs no database at all: pass a fake DAO as the constructor parameter.

## Rules

- Never call `Room.databaseBuilder` or `AppDatabase.create` outside the provider. Two instances of one file break Room's
  change tracking, and lists stop updating.
- The DAO goes into a repository, never straight into a screen or a ViewModel.
- Never edit a migration that shipped. Phones have already run it, so add the next one.
- Commit `schemas/`: it's how you compare one version with another.
- Working with an agent? The `database` skill teaches it these rules (`artisan install:skills`).

## What it affects

The code is on your computer, but the data is on your users' phones. So look twice at anything that touches a table:

| You change | It also changes | Look at it with |
|---|---|---|
| A field in an entity | The table. It needs a higher `version` and a migration, or the app stops when it opens the database | `schemas/`, after a build |
| `version` without a migration | A release crashes for everybody who updates. A debug build starts empty, so you may not notice | `artisan app:install`, over the old version |
| `DatabaseConfig.NAME` | Room opens a new, empty file. The old data is still on the phone, and nobody reads it | A phone that had the old version |
| A function in a DAO | The repository that calls it, and the fake DAO in its test | `artisan test` |
| A converter | Every column of that type, and the rows that are already saved | A phone with old data on it |
| A new table | `AppDatabase`, the provider, the version and the migration: `make:database` does all four | `artisan list:bindings` |

## From here

The data has a home. Show it on a [screen](#/basics/screens), fill it from a server with [Network](#/basics/network), or
put it behind an interface so you can [swap it](#/architecture/drivers) later. One small setting doesn't need a table:
[Preferences](#/basics/preferences).

## Remove it

`artisan purge database` takes out the module, `config/database.kt`, the provider and its line in `Providers.kt`, and
the Room and KSP plugins when nothing else uses them. It stops while your code still uses the database.
