# Skill: save data on the phone (Room)

Use it when the app keeps data on the phone: a new table, a column, a query, a repository over a table, or a screen
showing rows. The app has `:core:foundation:database` (package `<app>.database`), from `artisan make:database`.

## 1. Look first

- `core/foundation/database/src/main/java/<app>/database/AppDatabase.kt`: the tables (the `entities` list) and the
  version. Each table is a folder: `photo/Photo.kt` (the entity), `photo/PhotoDao.kt` (its queries).
- `data/.../DatabaseServiceProvider.kt`: ONE `AppDatabase` (a container `singleton`) and a `bind` per DAO.
- `config/database.kt` (`DatabaseConfig`): the file name, the debug wipe.

## 2. A new table: generate it, never by hand

```sh
artisan make:database --tables album --columns "album=name,cover:string?,count:int"
```

It writes the entity and the DAO, adds them to `AppDatabase` and the provider, raises the version and writes the
`Migration` that creates the table, with the exact SQL Room expects. Types: `string`, `int`, `long`, `bool`, `float`,
`double`, `date`; `?` = nullable. `id` and `createdAt` come with every table.

## 3. A new column (by hand, three places)

1. The field in the entity, with a default: `val caption: String = "",`.
2. `version = n + 1` in `AppDatabase`.
3. In `migrations/Migrations.kt`, above the marker:
   `migration(n, n + 1, "ALTER TABLE `photo` ADD COLUMN `caption` TEXT NOT NULL DEFAULT ''"),`

Build once: Room writes `schemas/<n + 1>.json`. Its `createSql` is the truth: a NOT NULL column needs a DEFAULT in
the ALTER. Commit `schemas/`.

## 4. Use a table: the DAO goes into a repository, never into a screen

```kotlin
// :data (or the feature's data/), the repository takes the DAO as a constructor parameter
class PhotoRepositoryImpl(private val dao: PhotoDao) : PhotoRepository {
    override fun photos(): Flow<List<Photo>> = dao.all()
    override suspend fun save(photo: Photo) { dao.save(photo) }
}

// its ServiceProvider
singleton<PhotoRepository> { PhotoRepositoryImpl(dao = get()) }

// the ViewModel collects the Flow in onStart(); the screen shows state
```

A query is a function in the DAO: `@Query("SELECT * FROM photo WHERE favourite = 1 ORDER BY createdAt DESC") fun favourites(): Flow<List<Photo>>`.
Reads that change over time return `Flow`; one-off reads and writes are `suspend`.

## 5. Rules

- Never `AppDatabase.create(...)` or `Room.databaseBuilder` outside `AppDatabase`: two instances of one file break
  Room's change tracking. Always `Container.get()` (through the provider).
- Every schema change ships with its Migration. `DESTRUCTIVE_IN_DEBUG` only hides a missing one in debug builds: a
  release build without it crashes on update.
- Never edit an old migration that shipped; add the next one.
- Entities stay in the database module; the domain models in `:domain` can differ (map in the repository) when the
  screen needs another shape.

## 6. Test

```kotlin
Container.fake<AppDatabase>(AppDatabase.inMemory(context))   // a fresh database per test (Robolectric or instrumented)
val dao = Container.get<AppDatabase>().photoDao()
dao.save(Photo(title = "a"))
dao.all().first().size shouldBe 1
```

A repository test with no database at all: a fake DAO (`class FakePhotoDao : PhotoDao`) as the constructor parameter.

## 7. Remove

`artisan purge database` (stops while code still uses it).

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "keep ... on the phone"` |
| Commands | `artisan make:database`, `artisan list:bindings` |
| Prove it | `artisan check:health container`, and the test of section 6 |
| Next to it | [container.md](container.md), [feature.md](feature.md), [testing.md](testing.md) |
