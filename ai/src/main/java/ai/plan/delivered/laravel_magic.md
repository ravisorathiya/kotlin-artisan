# Laravel magic: container, config:show, about, route:list, flags, database, testing, CI and lint

Version: 0.27.0
Workflow: v_0_17
Summary: A service container with providers, `config:show` / `about` / `route:list`, feature flags, `make:database`, a thin App.kt, skills to match (testing and `make:ci` / `make:lint` come later)
Status: `[x]` (2026-12-23)

Decided with the user on 2026-12-21 and 2026-12-22. **No version bump** until the user asks: each part is built, installed locally, tried on their projects, then kept or dropped. CHANGELOG lines go under `## Unreleased` above the top version.

What the user asked: more Laravel-style magic (they like the per-file config); a service container with manual DI (no Hilt or Koin); `make:database` asks the db name, then tables, then columns (no sample Notes table), one proper singleton; testing as fun as Pest (on 2026-12-22 they chose Android's own JUnit 4 over Kotest: the Pest feel comes from artisan, not the library), with tests generated in sync by every generator, mirrored across modules; every test kind (unit, feature, Robolectric, screenshot, instrumented, startup); `artisan test` per feature, by name, or all; docs written after each part, including why testing matters before production; agent skills (`install:skills`) updated with each part so an agent writes code the artisan way and tests it.

## Done

**Published in 0.27.0 (2026-12-23):** steps 1 to 4c below. Steps 5 (`make:ci` / `make:lint`) and 6 (testing) did
not ship: they're the next work ([next.md](../next.md)), planned further down in this file.

- **1. The container (2026-12-22).** `templates/domain/Container.kt.stub` (singleton, bind, get, boot, fake, reset,
  `inject()`, `ServiceProvider`); `data/DataServiceProvider.kt.stub`, `feature/layers/ServiceProvider.kt.stub`,
  `app/Providers.kt.stub`; Locator.kt / Data.kt stubs removed. `Features.kt`: `GenPlan.provider()` (Container.kt
  when missing, Providers.kt line, the boot line), `addContainerBoot`, `addProviderLine`, purge removes the provider
  line. Older apps keep `Locator` and get the container next to it. Tests in `FeaturesTest` (boot line, provider
  line, the old-app upgrade, purge). Skill `container.md` (new, in `AGENT_SKILLS`), `feature`, `app_map`,
  `testing`, README rows. Docs: `architecture/container.md` + SIDEBAR; modules, screens, build/screens, generators.
  README section, CHANGELOG `## Unreleased`.
- **Docs: The Override (2026-12-22, the user's name for it).** `architecture/override.md` + SIDEBAR: how
  `screenConfig` / `viewModelConfig` replace `if (this is X)` in base classes; linked from screens and philosophy.
- **The Screen Pipeline (2026-12-22, added on the way).** Its own plan: [screen_pipeline.md](screen_pipeline.md).
- **2. `about`, `config:show`, `route:list` (2026-12-22).** `commands/Inspect.kt`, registered in Main.kt. Read-only:
  - `config:show [file]`: one table per config file (`declarations()` + `resolveConfig()`), `ads` / `ads.kt` /
    `AdsConfig` all work. `releaseIssues()` = checkReleaseSwitches' rules (EVENT_BOX, LIVE_ADS, APP_ID_LIVE,
    REMOTE_AUDIT_IN_RELEASE). A switch that follows another shows `= AppConfig.EVENT_BOX`; an expression shows as written.
  - `about`: Application (app_name, package, version), Build (AGP and Kotlin from the catalog's `[plugins]` or the
    root build; "built into AGP" on AGP 9 without the Kotlin plugin; SDKs only when plain numbers), artisan (core
    modules, features, routes, providers, screen pipes, workspace), Release (switches, signing.properties).
  - `route:list`: Routes.kt consts joined with App.kt's `route(Routes.X, XActivity::class.java)` and its import; the
    module from the class's file. A route with no `route(...)` line is flagged.
  - Tests: `InspectTest`. Docs: `commands/checks.md` "The app at a glance", index.md, README rows. Skills: `artisan.md`
    (new "Look before you change"), `app_map.md`, `release_build.md`. CHANGELOG `## Unreleased`.
  - Scratch app: all three print right (3 routes with modules, 48 switches, 3 not ready).
- **3. Feature flags + `AdsConfig.ADS_ENABLED` (2026-12-22).** No `make:flags` (direction.md: no one-item
  generators): flags come with the config module.
  - `templates/config/Flags.kt.stub` (managed): `Flag` (`isOn` / `isOff`), `flag(default, key)` delegate,
    `FlagSource`, `Flags` (`all`, `init(context, remote)`, `fake`, `reset`, `parse`, `phoneValue`). Order: a test's
    fake → the phone (shared_prefs/artisan_flags.xml, debuggable builds only) → Remote Config → the default.
  - `templates/config/features.kt.stub` (app-owned, in CONFIG_FILES): `object FeaturesConfig`, examples in comments.
  - Firebase: `Analytics.init` calls `Flags.init(app) { RemoteConfig.string(key) }`; the RemoteConfigAudit lists flags;
    `buildMode()` says when ads are off. `debug_config.gradle`: exportRemoteConfig adds the flags (BOOLEAN); the
    release guard warns on `ADS_ENABLED = false`. artisan's `remoteConfigJson` adds them too.
  - `app:flag [name] [on|off|reset]` (`commands/Flags.kt`): `adb push` + `run-as cp` into shared_prefs (no receiver,
    release builds ignore it), then force-stop + launch. No name: the table (flag, key, default, phone).
  - `config:show features` (one row per flag), `about` ("Feature flags"), `releaseIssues` (ADS_ENABLED).
  - `ADS_ENABLED` (config/ads.kt, true): `Ads.isEnabled` = it && setEnabled; `Ads.init` returns before the SDK
    (event `ads_disabled`); `Ads.consent`, `GDPRConsentManager.load/show`, `loadAppOpen` answer at once.
  - Old apps: make:firebase / make:ads add ads.kt's switch (with its comment now: `addMissingSwitches` carries the
    template's `//` lines), `features.kt` and `Flags.kt` (`upgradeToConfig` refreshes the config code).
  - Tests: `FlagsTest`; ConfigModuleTest (features.kt starts empty); ADS_EVENTS has `ads_disabled`.
  - Docs: new `architecture/flags.md` + SIDEBAR; the config folder page (ADS_ENABLED, features.kt); phone.md
    `## Feature flags`; index, README, CHANGELOG. Skills: new `flags.md` (AGENT_SKILLS when config exists), `ads.md`,
    `artisan.md`; the config module's README.
  - Scratch app: make:firebase + make:ads upgraded it (ads.kt switch with comment, features.kt, Flags.kt added);
    with two flags, one read in a screen, and ADS_ENABLED = false, `:app:compileDebugKotlin` passed; exportRemoteConfig
    wrote new_editor / paywall_two; the release guard warned about ADS_ENABLED.
  - VERIFY ON DEVICE: `artisan app:flag new_editor on` then off and reset (debug build); ADS_ENABLED = false: no ad
    requests in logcat, no consent form, the splash goes straight on.

- **4. make:database** (installed locally, unreleased): `commands/Database.kt`.
  - Asks the name (Enter = `<app_name>.db`), the tables (plurals made singular), each table's columns
    (`name[:type][?]`, types string/int/long/bool/float/double/date). Flags: `--name`, `--tables`, `--columns
    "photo=title,size:long;album=name"`. Needs `:domain` + `:data`.
  - Writes `:core:foundation:database` (Room 2.8.x + KSP 2.3.x plugins added in the project's style; `room {
    schemaDirectory }`, `room.generateKotlin`), the entity + DAO per table (folder per table), AppDatabase (markers for
    entities / daos, `create()` with `DESTRUCTIVE_IN_DEBUG` in debuggable builds only, `inMemory()`), Converters
    (Date), `migrations/Migrations.kt` (`migration(from, to, sql...)`), `config/database.kt`, and
    `DatabaseServiceProvider` in `:data` (singleton + a `bind` per DAO) with its line in Providers.kt.
  - No ModuleKind for it (plain `DB_MODULE`): the code is generated from answers, not templates; nothing to refresh.
  - Again: only new tables; version + 1; one Migration whose CREATE TABLE equals Room's `createSql` (checked against
    `schemas/2.json` in the scratch app for every column type).
  - `purge database`: module, config file, provider + Providers line, Room/KSP plugins when unused; blocks on code
    using `<app>.database.` or `DatabaseConfig`.
  - Skill `database.md` (AGENT_SKILLS when the module exists). Docs: new `basics/database.md` + SIDEBAR,
    generators.md, index.md, README, CHANGELOG. Tests in FeaturesTest.
  - Scratch app: two tables then a third; `:core:foundation:database` and `:data` compile; schemas 1.json / 2.json.
  - VERIFY ON DEVICE: install a build with v1 data, add a table, update: the data stays (the migration runs).

- **4b. A thin App.kt** (installed locally, unreleased; asked 2026-12-22).
  - `App.kt` = `Bootstrap.inject(this)`. `boot/AppBoot.kt` holds `fun Bootstrap.inject(app: Application)` (an
    extension on the Bootstrap object, so App.kt reads exactly as the user asked), then `RoutesBoot` (`val routes:
    Navigator.() -> Unit`), `AnalyticsBoot.eventBox(app)`, `AdsBoot.ads`, `PlayStoreBoot.playStore`,
    `UpdateBoot.start(app)`, `Providers.kt` (package `<app>.boot`). No ThemeBoot: the theme is one line in AppBoot.
  - Resolvers in Features.kt: `startFile` (boot/AppBoot.kt, else App.kt), `routesBootFile`, `providersFile`; used by
    make:feature / make:screen routes, `GenPlan.provider` (+ `addContainerBoot(.., app = "app")`), purge feature,
    route:list, about. An app without boot/ gets Providers.kt in the app package (its package line fixed).
  - make:firebase: `Bootstrap ... .inject(` counts as "Analytics starts in Bootstrap" (else it would wire twice).
  - Tests: AppSetupTest (App.kt one line, every XBoot AppBoot names has its file), FeaturesTest (routes / providers
    / container in boot/, an old-style App.kt still gets them), FirebaseUpdateTest (thin App.kt left alone).
  - Scratch `fx2` (fresh make:app --multi): `:app:compileDebugKotlin` passed; then make:feature editor --layers and
    make:database: App.kt untouched, RoutesBoot + boot/Providers changed, still compiles; route:list reads RoutesBoot.
  - Docs: lifecycle (section 1 rewritten), container, modules, structure, generators, checks, integrations, README,
    app.js. Skills: bootstrap (section 1: the boot/ table), app_map, feature, container, wire_ad; stubs' comments.
  - VERIFY ON DEVICE: a fresh make:app runs as before (splash → language → main, the update dialog, ads).
- **Event sheet look** (asked 2026-12-22, from the user's styled VideoMetting sheet): No. column, Lexend 13, a
  six-colour palette per screen (band + tint), the block framed in its colour, row heights from the text (88 chars a
  line). Generated from VideoMetting's event.md: identical cell by cell to the hand-styled sheet except the header's
  vertical centring and the font of the empty merged cells.

## Verify

- 2026-12-22: the scratch app's full `:app` compile found App.kt couldn't see `Container` (`:data` takes `:domain` as
  implementation, so it isn't passed on). Fixed: `GenPlan.provider` adds `implementation(project(":domain"))` to `:app`;
  FeaturesTest checks it. `:app:compileDebugKotlin` then passed.

- `./gradlew test installDist` passes.
- Scratch (a Studio-style project made in the scratchpad): `make:app --multi` → `make:feature editor --layers`:
  Providers.kt lists DataServiceProvider and EditorServiceProvider, App.kt boots them. `:domain`, `:data` and the
  editor's domain / data modules compile. The first build caught `type in bindings` on a ConcurrentHashMap
  (`containsValue`): fixed with `containsKey`.
- Found, not from this work: on the scratch project (AGP 9.0.0 and 9.5.3, Kotlin 2.2) the full `assembleDebug` stops in
  `:core:integration:firebase`: Firebase BOM 35.3.0 (measurement 24.0.0) is compiled with Kotlin 2.4 metadata. Open:
  pin the BOM, or raise Kotlin. The user decides.
- Still to do by the user: the container on their own project (a screen gets its repository).

## Order (each ends installed locally: `./gradlew test installDist` + release.md's install step)

### 1. The service container (Locator v2)
The Laravel magic, without reflection (R8-safe, no keep rules):
- `templates/domain/Locator.kt.stub` → `Container` API, with `Locator` kept as a typealias or wrapper so 0.25+
  apps still compile:
  - `singleton<T> { ... }` makes one instance and keeps it (today's `provide`). `bind<T> { ... }` makes a new one
    on every `get()`.
  - `get()` inside a lambda resolves by type: `singleton<EditorRepository> { EditorRepositoryImpl(get(), get()) }`.
  - `by inject<T>()` is a lazy property delegate for Activities, Workers and Services.
  - `ServiceProvider` interface with `register()` (bindings) and `boot()` (runs after every register).
- **Package discovery, done by artisan:** every data or feature module gets a `XServiceProvider`. `make:feature`,
  `make:network` and `make:database` add it to a generated `Providers.kt` list (between artisan markers). App.kt
  calls `Container.boot(Providers.all)` once. Adding a module never needs a hand edit, which is the "magic".
- A wiring mistake fails at startup in debug with "Nothing bound for X, add it to XServiceProvider".
- Migration: an existing `Locator.provide(...)` keeps working. Re-running `make:feature` turns its `provide()` into a
  provider.
- Files: `templates/domain/`, `templates/data/Data.kt.stub`, `templates/feature/layers/Data.kt.stub`,
  `base/ScreenViewModels.kt.stub`, `commands/Features.kt` (`addRouteLine`-style marker inserts reuse
  `insertBeforeMarker`), `:ai` skills `feature.md` and `testing.md` (`Container.fake<T>()` swaps in a fake for tests).

### 2. `config:show [file]` + `about` + `route:list` (read-only, in `commands/Status.kt` or a new `Inspect.kt`)
- `config:show` reads every `config/*.kt` (the parse in `commands/ConfigModule.kt`) and prints a table per file:
  switch, value, comment. Release-unsafe switches are flagged with the rules `checkReleaseSwitches` already uses.
  `config:show ads` shows one file.
- `about`: artisan version, AGP, Kotlin, compile, min and target SDK, the modules, the installed artisan modules
  (`ModuleKind`), config state, the provider count.
- `route:list`: `Routes.kt` consts joined with App.kt's `route(Routes.X, XActivity)` lines (`routesFile()` in
  `Features.kt`): route, activity, module.

### 3. Feature flags (Laravel Pennant): `make:flags`
- `config/features.kt`: `object FeaturesConfig { val NEW_EDITOR by flag(false) }`, one line per flag, owned by the
  app (written once).
- The config module defines `flag()` with a `FlagSource` chain. The order: debug override (PrefStore), then Remote
  Config (Firebase installs its source in `Analytics.init`, reusing the `remoteString` machinery), then the default.
  Without Firebase the default is used.
- `app:flag [name] [on|off|reset]` sets the override on the phone through a debug-only broadcast receiver.
- The `RemoteConfigJson` export includes the flags. `config:show features` lists them.

### 4. `make:database`: `:core:foundation:database`
- Room + KSP, `room { schemaDirectory }` export, `AppDatabase` built **once**: a `DatabaseServiceProvider` binds
  it as a container `singleton`. No hand-rolled `@Volatile INSTANCE`: the container is the singleton, so a test
  can bind an in-memory one.
- DAOs are bound with `bind { get<AppDatabase>().photoDao() }`. There's a sample entity, DAO and migration test, and
  `config/database.kt` (`NAME`, `FALLBACK_DESTRUCTIVE_IN_DEBUG`).
- Wiring in the project's own style (catalog or not, Kotlin or Groovy DSL). The KSP plugin is checked against the
  Kotlin version. `purge database` removes it. A wiring-guide docs page.

**Questions it asks (no sample Note table):**
```
$ artisan make:database
 Database name? (photocraft.db) ›                     Enter = <app>.db, goes to DatabaseConfig.NAME
 Tables? (comma separated, Enter for none) › photo, album
 Columns for photo? (Enter = id, createdAt) › title, path, sizeBytes:long, favourite:bool
 Columns for album? (Enter = id, createdAt) › name
 ✔ :core:foundation:database · Photo + PhotoDao · Album + AlbumDao · bound in DatabaseServiceProvider
```
- Every table gets `id: Long` (auto) and `createdAt: Long`. A column is `name` (String) or `name:type`
  (string, int, long, bool, float, date). Flags skip the questions: `make:database --name app.db --tables photo,album`.
- With no tables, Room still needs one entity, so artisan writes a small internal `DbInfo` row (artisan:managed).
  The first real table replaces it.
- Running it again on an existing database only asks "More tables?". It adds each new entity and DAO, the line in
  `@Database(entities)`, the DAO binding, bumps the version and writes a `Migration(n, n+1)` with the `CREATE TABLE`
  in `Migrations.kt`. A table that's already there is left alone. This is a re-run of the setup, not a one-table
  command.
- Generated DAO per table: `all(): Flow<List<T>>`, `byId(id)`, `@Upsert save`, `@Delete delete`.

### 4b. A thin App.kt: `Bootstrap.inject(this)`, the setup in `boot/` (the user asked, 2026-12-22, during step 4)

The user: "a long builder in the App class grows huge as features grow: a dedicated place, where App calls
`Bootstrap.inject(this)`, so it scales there instead of editing the App class each time."

Proposed (do after make:database, confirm the names with the user first):
- `App.onCreate` = `super.onCreate(); Bootstrap.inject(this)`. Nothing else, ever edited.
- The app's own part moves to `app/.../boot/`, one file per concern, like `config/` and the pipes:
  `ThemeBoot.kt`, `RoutesBoot.kt` (make:feature adds routes here, not App.kt), `AnalyticsBoot.kt` (the event box
  look), `AdsBoot.kt` (colours, texts, enabled), `PlayStoreBoot.kt`, `UpdateBoot.kt` (the force-update dialog
  callbacks), plus `Providers.kt` (the container) moved next to them. `boot/AppBoot.kt` lists them in order.
- What changes with it: make:app templates (App.kt, the new boot/ files), make:feature / make:screen route insert
  (`addRoute` target), `addContainerBoot`, `routeInfos` (route:list, about), purge feature, `GenPlan.provider`
  (Providers.kt path), docs (app setup pages, the container), skills (app_map, feature, artisan).
- Old apps keep their App.kt: every reader looks in boot/ first, then App.kt.

### 5. `make:ci` + `make:lint`
- `make:ci`: `.github/workflows/android.yml` builds, tests and signs from GitHub secrets (the names
  `signing.properties` uses, from make:apk). Optional: an AAB artifact and a Play internal upload.
- `make:lint`: detekt + ktlint (Gradle plugins), a config in `config/detekt/`, a baseline, a CI step if
  `make:ci` ran.

## Previews

### The container in the app
```kotlin
// :feature:editor:data · EditorServiceProvider.kt (written by make:feature)
class EditorServiceProvider : ServiceProvider {
    override fun register() {
        singleton<EditorRepository> { EditorRepositoryImpl(get(), get()) }   // get() = PhotoDao, Api: by type
    }
}

// :core:platform:bootstrap · Providers.kt (artisan:managed, artisan adds a line per module)
object Providers {
    val all = listOf(
        DatabaseServiceProvider(),
        NetworkServiceProvider(),
        EditorServiceProvider(),
        // ➕ artisan:providers
    )
}

// App.kt: one line
Container.boot(this, Providers.all)

// A screen: nothing new to learn
private val viewModel by screenViewModel { handle -> EditorViewModel(handle, get()) }
// An Activity, Worker or Service
private val repo: EditorRepository by inject()
// A test
Container.fake<EditorRepository>(FakeEditorRepository())
```

### `artisan config:show`
```
 config/app.kt                     AppConfig
   EVENT_BOX            true       ⚠ release: set false
   LIVE_ADS             false      ⚠ release: set true

 config/splash.kt                  SplashConfig
   MIN_MILLIS           2000
 config/language.kt                LanguageConfig
   LOADER               RADAR
   SHOW_FIRST_LAUNCH    true
 config/features.kt                FeaturesConfig
   NEW_EDITOR           false      remote: new_editor
 ...
 9 files · 34 switches · 2 not ready for a release (artisan config:show app)
```

### `artisan about`
```
 Application
   Name ................ PhotoCraft
   Package ............. com.ravi.photocraft
   Version ............. 1.4.0 (14)
 Build
   AGP / Kotlin ........ 9.0.0 / 2.2.20
   SDK ................. compile 36 · target 36 · min 26
   DSL / catalog ....... Kotlin · libs.versions.toml
 artisan
   Version ............. 0.26.0
   Modules ............. config network firebase ads database
   Features ............ editor gallery settings
   Providers ........... 6
 Release
   Switches ............ ⚠ 2 not ready (artisan config:show app)
   Signing ............. release/signing.properties ✔
```

### `artisan route:list`
```
 ROUTE           ACTIVITY                 MODULE
 SPLASH          SplashActivity           :app
 LANGUAGE        LanguageActivity         :app
 MAIN            MainActivity             :app
 PHOTO_EDITOR    PhotoEditorActivity      :feature:photo-editor
 GALLERY         GalleryActivity          :feature:gallery
 5 routes · open one with open(Routes.PHOTO_EDITOR)
```

### `artisan app:flag`
```
$ artisan app:flag new_editor on
 NEW_EDITOR = on on the phone (debug override). Restart the app: artisan app:open
$ artisan app:flag
 FLAG          DEFAULT  REMOTE  PHONE   NOW
 NEW_EDITOR    false    —       on      on
```
App code: `if (FeaturesConfig.NEW_EDITOR.isOn) ...`

### `make:database`: the generated code
```
core/foundation/database/src/main/java/<app>/database/
  AppDatabase.kt                 artisan:managed · the entity list and version
  DatabaseServiceProvider.kt     artisan:managed · the singleton
  Converters.kt                  yours · Date, List<String>
  migrations/Migrations.kt       yours · add Migration(1, 2) here
  photo/Photo.kt, PhotoDao.kt    yours · one folder per table you named
  schemas/                       Room's exported JSON (commit it)
config/database.kt
```
```kotlin
// config/database.kt
object DatabaseConfig {
    const val NAME = "app.db"
    const val DESTRUCTIVE_IN_DEBUG = true    // 🧪 debug: a schema change wipes the db instead of crashing
    const val LOG_QUERIES = false            // 🔍 debug: every SQL statement in logcat (tag Database)
}

// AppDatabase.kt
@Database(entities = [Note::class /* ➕ artisan:entities */], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    // ➕ artisan:daos
}

// DatabaseServiceProvider.kt: ONE instance for the whole app, made the first time it's asked for
class DatabaseServiceProvider : ServiceProvider {
    override fun register() {
        singleton<AppDatabase> {
            Room.databaseBuilder(app, AppDatabase::class.java, DatabaseConfig.NAME)
                .addMigrations(*Migrations.all)
                .apply { if (BuildConfig.DEBUG && DatabaseConfig.DESTRUCTIVE_IN_DEBUG) fallbackToDestructiveMigration(true) }
                .apply { if (BuildConfig.DEBUG && DatabaseConfig.LOG_QUERIES) setQueryCallback(SqlLog, Dispatchers.IO.asExecutor()) }
                .build()
        }
        bind { get<AppDatabase>().noteDao() }   // a DAO is cheap: Room hands back the same one
        // ➕ artisan:dao-bindings
    }
}

// sample/NoteDao.kt
@Dao
interface NoteDao {
    @Query("SELECT * FROM note ORDER BY updatedAt DESC") fun all(): Flow<List<Note>>
    @Upsert suspend fun save(note: Note)
    @Delete suspend fun delete(note: Note)
}

// A feature's repository: the DAO comes from the container
class NotesRepositoryImpl(private val dao: NoteDao) : NotesRepository {
    override val notes = dao.all()
    override suspend fun save(note: Note) = safeIo { dao.save(note) }
}
// test: Container.fake<AppDatabase>(Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build())
```
Why the container and not `@Volatile INSTANCE` + `synchronized`: the container already makes one instance
thread-safely (`lazy`). The same line also gives tests an in-memory database. A Room "companion object
getInstance()" can't be swapped out.

## 6. Testing that feels like Pest, on Android's own JUnit: `artisan test`, tests from every generator

**Moved (2026-12-30):** built in [testing.md](../testing.md), which decides. What follows is the design it started from.

**Decided 2026-12-22: JUnit 4, not Kotest.** Kotest runs only on the JVM. Robolectric (ViewModels on `Application`,
Activities), `androidTest` (`AndroidJUnitRunner`) and Compose rules all need JUnit 4, so Kotest would mean two styles
in every project, JUnit 5 + vintage engine in every module, an IDE plugin for the run icons, and a style agents write
less reliably. The Pest feel comes from artisan instead: backtick names, generated tests and fakes, `artisan test`
with Pest-like output and filters.

Built on **JUnit 4** + **Truth** (`assertThat(x).isEqualTo(y)`) + **Turbine** (Flows) + kotlinx-coroutines-test +
Robolectric. One style for unit, Robolectric and device tests. artisan adds a thin layer shaped like our structure:
one test per layer (screen ViewModel, domain, data). The layer lives in `:core:foundation:testing` (JUnit rules and
small base classes that every module's `testImplementation` gets).

### Manual DI keeps tests easy (no Hilt or Koin, ever)
Our container is hand-written Kotlin, and every class gets what it needs **through its constructor**. A test never
starts the container: it calls the constructor with a fake. That's all the "injection" a test needs.
```kotlin
// the app: the container passes the real ones
singleton<EditorRepository> { EditorRepositoryImpl(get<PhotoDao>(), get<Api>()) }
// the test: you pass the fakes, plain Kotlin
val vm = EditorViewModel(handleOf("id" to 7L), FakeEditorRepository(photos = listOf(photo(7))))
```
Generated fakes are plain classes (no mocking library), one per repository interface, owned by you:
```kotlin
// :feature:editor:data · src/testFixtures · FakeEditorRepository.kt (written by make:feature, yours after that)
class FakeEditorRepository(
    var photos: List<Photo> = emptyList(),
    var failSave: Boolean = false,                    // flip to test the error path
) : EditorRepository {
    val calls = mutableListOf<String>()               // assertThat(repo.calls).containsExactly("load", "save")
    override suspend fun load(id: Long) = photos.first { it.id == id }.also { calls += "load" }
    override suspend fun save(p: Photo) { calls += "save"; if (failSave) error("save failed") }
}
```
`photo(id = 7)` comes from a generated `TestData.kt` (one maker per entity, with defaults), like Laravel factories.

### The helpers, matched to the 5 files (Screen · ViewModel · State · Action · Event)
```kotlin
class EditorViewModelTest {
    private val repo = FakeEditorRepository(photos = listOf(photo(id = 7)))

    @get:Rule val screen = ScreenRule { handle -> EditorViewModel(handle, repo) }   // same lambda as screenViewModel { }
        .extras("id" to 7L)                                                        // Main dispatcher + SavedStateHandle

    @Test fun `loads the photo on start`() = screen.test {
        start()                                                  // runs onStart() like the Activity would
        assertThat(state.photo?.id).isEqualTo(7)
    }

    @Test fun `saves and says so`() = screen.test {
        start()
        send(EditorAction.Save)                                  // onAction
        assertThat(state.saving).isFalse()
        assertThat(nextEvent()).isEqualTo(EditorEvent.Saved)     // next one-time event (Turbine under the hood)
    }

    @Test fun `rejects an empty title`() = screen.test {
        withEach("", " ", "\n") { title ->                       // Pest datasets: a failure names the value
            send(EditorAction.Rename(title))
            assertThat(state.error).isEqualTo(R.string.title_empty)
        }
    }

    @Test fun `keeps the state through a rotation`() = screen.test {
        start(); send(EditorAction.Select(3))
        rotate()                                                 // stops collecting < 5 s and comes back: no reload
        assertThat(state.selected).isEqualTo(3)
        assertThat(repo.calls.count { it == "load" }).isEqualTo(1)
    }

    @Ignore("artisan: write it") @Test fun `Select`() = screen.test {
        TODO("send(EditorAction.Select(..)) and check the state")   // pending, like Pest's todo()
    }
}
```
- `ScreenRule` handles the Main dispatcher, the `SavedStateHandle` and a fresh container per test
  (`Container.fake`, `Container.reset` after), so nothing leaks between tests.
- Domain and data: `DaoRule` (an in-memory Room database from the container, per test).
  ```kotlin
  @RunWith(RobolectricTestRunner::class)
  class PhotoDaoTest {
      @get:Rule val db = DaoRule()
      @Test fun `upserts and lists newest first`() = runTest {
          db.dao<PhotoDao>().save(Photo(title = "a")); db.dao<PhotoDao>().save(Photo(title = "b"))
          assertThat(db.dao<PhotoDao>().all().first().map { it.title }).containsExactly("b", "a").inOrder()
      }
  }
  ```
- Fakes are plain classes, generated for each repository interface by make:feature, and yours to edit.

### The test kinds (the user picked all of them)
| Kind | Where | Runs on | Helper | Who writes it | Command |
|---|---|---|---|---|---|
| **Unit** | `src/test` | JVM, ms | `ScreenRule`, plain JUnit | make:screen, make:feature | `artisan test` |
| **Feature** (Laravel's Feature tests) | `src/test` | Robolectric, about 1 s | `FeatureRule` | make:feature | `artisan test` |
| **Robolectric data** | `src/test` | Robolectric | `DaoRule`, `PrefRule` | make:database, make:app | `artisan test` |
| **Screenshot** | `src/test` | Roborazzi on the JVM | `ShotRule` | make:screen | `artisan test --shots [--record]` |
| **Instrumented** | `src/androidTest` | phone or emulator | `FlowRule` (Espresso), `MigrationTestHelper` | make:screen, make:database | `artisan test --device` |
| **Startup** | `:baselineprofile` | phone | Macrobenchmark + profile | `make:baseline` | `artisan test --startup` |

**A Feature test, like Laravel's.** It uses the real ViewModel, the real repository and a real in-memory Room
database, all wired by the real `EditorServiceProvider`. It fakes only the edges: network (MockWebServer), clock,
Firebase and ads. One test proves the whole feature works together:
```kotlin
@RunWith(RobolectricTestRunner::class)
class EditorFeatureTest {
    @get:Rule val app = FeatureRule(DatabaseServiceProvider(), EditorServiceProvider())   // real wiring, in-memory db
        .fakeApi { get("/photos/7") returns json("photo_7.json") }

    @Test fun `opens a photo, renames it, and it's saved`() = app.test {
        open(Routes.PHOTO_EDITOR, "id" to 7L)                          // launches EditorActivity (Robolectric)
        onScreen { binding.etTitle.type("Sunset"); binding.btnSave.tap() }
        assertThat(nextEvent()).isEqualTo(EditorEvent.Saved)
        assertThat(db<PhotoDao>().byId(7)?.title).isEqualTo("Sunset")  // really in the database
    }
}
```

**One feature, start to finish: what you do vs what artisan does**
```
$ artisan make:feature editor --layers            artisan writes: 5 files, provider, Fake, TestData,
                                                  EditorViewModelTest (a pending @Ignore test per Action),
                                                  EditorRepositoryTest, EditorFeatureTest, EditorShotTest,
                                                  EditorFlowTest (androidTest), the Gradle lines
you: write EditorViewModel / Repository code
$ artisan test:sync                               a new Action case → one more pending test
you: fill the pending tests (3–5 lines each)
$ artisan test editor                             unit + feature + robolectric, Pest-style output
$ artisan test editor --shots --record            first time: saves the images (light/dark × langs × font)
$ artisan test editor --shots                     later: fails on a visual change, writes a diff image
$ artisan test editor --device                    Espresso flow on the connected phone
$ artisan make:baseline   (once per app)          then: artisan test --startup → cold start ms
```

### The bare minimum each generator writes (real, passing tests, not empty ones)
| Generator | Tests written | What each proves |
|---|---|---|
| `make:screen editor` | `EditorViewModelTest` | starts with the default state · `onStart()` runs once and survives a rotation · one pending `@Ignore` test per Action |
| | `EditorShotTest` | the screen draws in light and dark (languages and font scale come from `config/testing.kt`) |
| | `EditorFlowTest` (androidTest) | the Activity opens from its route and shows its layout without crashing |
| `make:feature editor --layers` | the 3 above + `EditorRepositoryTest` | the repository maps data → domain, and an error comes back as a failure, not a crash |
| | `EditorFeatureTest` | the real provider wires everything (nothing missing in the container) and the screen opens with real data |
| `make:database` | `<Table>DaoTest` per table | save → byId → all → delete round trip |
| | `MigrationTest` (androidTest) | every `Migration(n, n+1)` keeps existing rows (on a version bump) |
| | `DatabaseWiringTest` | one `AppDatabase` instance (the same object twice) |
| `make:network` | `SafeCallTest` | 200 → data · 500 → failure · no internet → `NoInternet` · it retries |
| `make:flags` | `FeaturesTest` | the remote value wins over the default, and the phone override wins over both |
| `make:app` | `AppWiringTest`, `RoutesTest`, `ConfigReleaseTest` | every provider resolves · every route opens an Activity · `config:show`'s release rules as a test |
| `make:baseline` | `StartupBenchmark` | cold start time and the profile generated |
So a fresh app with one feature has about 12 tests green on day one, and `artisan test` passes before anyone writes
a line.

### Tests for artisan itself (this repo, `src/test/kotlin`, JUnit as today)
- A parser test per command: `config:show` (values, enums, the release flags), `route:list` (the Routes and App.kt
  join), `about`, `app:flag` arguments, `artisan test` arguments to Gradle tasks + filters, and the JUnit XML report →
  Pest output.
- Generator file-edit tests: the provider line in `Providers.kt` (idempotent), `Locator.provide` → provider
  migration, a database table added on re-run (entity list, version bump, migration SQL), test-fixture Gradle lines
  in Kotlin and Groovy DSL, catalog and no catalog, `test:sync` adding only missing pending tests, purge removing tests.
- Template tests: every generated test file compiles against the stubs it uses (the reference check that
  `ConfigModuleTest` already does).
- Scratch project (asked first): the generated app's own `./gradlew test` passes, with the about 12 tests green.

### Where tests live: mirrored, module by module (the generators write it this way)
A test sits in **the module it tests**, in the same package. A fake sits in **the module that owns the interface**,
in `testFixtures`, so every module that depends on it can use the fake without copying it. A feature scales by adding
modules, and its tests come with it: removing a feature removes its tests too.
```
core/foundation/testing/                         ScreenRule · FeatureRule · DaoRule · ShotRule · handleOf · withEach · MainDispatcherRule
core/foundation/database/
  src/main/…/database/photo/Photo.kt, PhotoDao.kt
  src/test/…/database/photo/PhotoDaoTest.kt      DaoRule, in-memory db
  src/testFixtures/…/database/TestData.kt        photo(), album(): Laravel-style factories
core/foundation/network/
  src/test/…/network/SafeCallTest.kt             MockWebServer
feature/editor/
  domain/
    src/main/…/editor/domain/EditorRepository.kt
    src/testFixtures/…/editor/domain/FakeEditorRepository.kt   shared by presentation tests
    src/test/…/editor/domain/…UseCaseTest.kt     (when it has use cases)
  data/
    src/main/…/editor/data/EditorRepositoryImpl.kt, EditorServiceProvider.kt
    src/test/…/editor/data/EditorRepositoryTest.kt             fake DAO / fake Api, both in testFixtures
  presentation/ (the screen module)
    src/main/…/editor/EditorActivity · EditorViewModel · EditorState · EditorAction · EditorEvent
    src/test/…/editor/EditorViewModelTest.kt                   ScreenRule + FakeEditorRepository  (unit)
    src/test/…/editor/EditorFeatureTest.kt                     FeatureRule: real wiring, edges faked
    src/test/…/editor/EditorShotTest.kt                        ShotRule · src/test/snapshots/*.png (committed)
    src/androidTest/…/editor/EditorFlowTest.kt                 FlowRule (Espresso)
baselineprofile/                                             make:baseline: StartupBenchmark, BaselineProfileGenerator
```
- Gradle wiring (written by the generators in the project's own DSL): `java-test-fixtures` / `testFixtures` on the
  domain and database modules, plus `testImplementation(testFixtures(project(":feature:editor:domain")))` and
  `testImplementation(project(":core:foundation:testing"))` in the modules that need them. JUnit 4, Truth, Turbine,
  coroutines-test and Robolectric go in the catalog once, through a `testing` bundle.
- A single-module app (`make:app` without multi-module) uses the same layout under `app/src/test/…/<feature>/`
  and `app/src/testFixtures/`.
- `make:feature` without `--layers`: the fake goes in the feature's own `testFixtures`.
- `purge`, and removing a feature, take its test, fixture and Gradle lines out with it. `test:sync` checks the layout
  and reports a misplaced test, for example a fake under `src/test` that another module needs.
- `artisan test editor` runs the tests of every `:feature:editor:*` module. `artisan test` alone runs only the
  modules changed since the last commit (`--all` runs everything).

### Generators write the tests, and stay in sync
- `make:screen editor` → `EditorViewModelTest` with `` `loads on start` `` and one pending `@Ignore` test per
  `EditorAction` case (`` @Ignore("artisan: write it") @Test fun `Save`() = screen.test { TODO(...) } ``).
- `make:feature --layers` → `FakeEditorRepository` + `EditorRepositoryTest`. `make:database` → a `DaoRule` test per
  table (save, byId, delete, all). `make:network` → a `safeCall` test with a fake server (MockWebServer).
- **Sync:** `artisan test:sync` (also run by every `make:` re-run) reads the code. A new `Action` case gets a pending
  test. A new table gets a DAO test. A screen with no test gets one. Existing test bodies are never touched: only
  missing ones are added, in an `➕ Added by artisan` region, the same rule as the config files.

### `artisan test`: what to run (like `php artisan test` / `pest --filter`)
| Command | Runs |
|---|---|
| `artisan test` | everything on the JVM (unit + feature + Robolectric), every module |
| `artisan test editor` | one feature: every `:feature:editor:*` module (a core name works too: `artisan test database`) |
| `artisan test editor gallery` | several features |
| `artisan test --filter "saves"` | only tests whose name has "saves", in any module (`` `saves and says so` ``; Gradle `--tests "*saves*"`) |
| `artisan test editor --filter "saves"` | that name, only in editor |
| `artisan test EditorViewModelTest` | one test class (a name ending in `Test`) |
| `artisan test --unit` / `--feature` | only unit tests / only Feature tests |
| `artisan test --changed` | only modules changed since the last commit (fast, before a commit) |
| `artisan test --shots [--record]` · `--device` · `--startup` | screenshot / instrumented / startup (combine with a feature: `artisan test editor --device`) |
| `artisan test --all` | everything: JVM + shots + device (when a phone is connected) |
| `artisan test --watch` | re-runs the tests of the module you just saved |
| `artisan test --parallel` | modules in parallel (Gradle `--parallel` + `maxParallelForks`) |
No argument and nothing found → it lists the features and asks (`Ui.pick`), with "All" first.

```
$ artisan test                    # every module · artisan test editor · artisan test --filter "saves"
 PASS  EditorViewModelTest                        :feature:editor
  ✓ loads the photo on start                  12ms
  ✓ saves and says so                          8ms
  ✓ rejects an empty title                     3ms
  - Select                                     pending (@Ignore)
 FAIL  PhotoDaoTest                               :core:foundation:database
  ⨯ upserts and lists newest first
    expected: [b, a]
    but was:  [a, b]
    at PhotoDaoTest.kt:5

 Tests: 1 failed, 4 passed, 1 pending (2.1s)
```
- Runs `test<Variant>UnitTest` on the affected modules and reads the JUnit XML reports to print the lines above.
- `--watch`: watches `src/` and re-runs the tests of the module whose file you saved (with Gradle's configuration
  cache kept warm).
- `--coverage` (optional, later): Kover, with the totals per module.

### Docs (written after the code works, part of the same feature, not optional)
`docs/content/basics/testing.md` + its `SIDEBAR` entry, built around PhotoCraft (memory: docs-photocraft), in this order:
1. **Why test before you ship to production.** Short and concrete, no theory:
   - A crash on Play costs ratings, and Android vitals pushes the app down once the crash rate passes 1.09%. A test
     costs seconds.
   - Ad and premium logic breaks silently: no crash, just lost revenue (premium user sees ads, interstitial never
     shows). Only a test notices.
   - Rotation, process death, 11 languages, dark mode, font scale: things nobody checks by hand on every release.
     The ViewModel and screenshot tests check all of them every time.
   - Room migrations: a wrong one wipes or crashes every updating user, and you can't roll back a Play release.
     `MigrationTest` is the only safety net.
   - Refactoring and agents: with tests green, you (or an agent) can change code and know nothing broke.
   - The rule artisan follows: **`make:apk --release` / `make:aab --release` runs `artisan test` first** and stops
     on a red test (escape hatch: `--skip-tests`, said in one line why it's risky). This joins the 0.31
     check_release gate.
2. What artisan sets up (the test kinds table and the folder tree).
3. Run it (`artisan test` and its flags table).
4. Your first test: PhotoCraft's editor. Unit, then feature, then a screenshot, then the device flow.
5. Fakes and TestData (manual DI: the constructor is the injection).
6. Keeping in sync (`test:sync`), CI (`make:ci` runs `artisan test --unit --feature --shots`).
7. Takeaways · Remove it.
Plus wiring-guide pages for the container (`architecture/container.md`), database, flags, CI/lint and baseline, a
`commands/*.md` section for each new command, the README table and headline sections (container, testing), and
the philosophy page gets one line each: "tests come with every generator", "DI by hand, no library".
The `:ai` skill `testing.md` is rewritten to match (section 7).

## 7. Agent skills keep up (`templates/ai/skill/` → `install:skills`)

Every feature above ships with its skill change **in the same step**, so an agent in the user's app writes code in
the artisan way and proves it with a test. Generators already refresh installed skills after they run
(`commands/Skills.kt` › the post-generator refresh). The new skills are listed in `skill/README.md` and the workspace
`README.md` (DocsSyncTest ✔).

| Skill | New or changed | What the agent learns |
|---|---|---|
| `container.md` | new | Bind in the module's `XServiceProvider` (`singleton`/`bind`), take it through the constructor, never `Container.get` inside a class, how `Providers.kt` gets the line |
| `database.md` | new | Add a table by re-running `make:database`; a migration for every schema change; DAO through the container; the DAO test |
| `flags.md` | new | Add a flag as one line in `config/features.kt`, read `.isOn`, test both values, `app:flag` for QA |
| `config.md` | new | Which `config/*.kt` file a switch belongs to, `const val` one line, `config:show` to check before a release |
| `testing.md` | rewritten | JUnit 4 + Truth, ScreenRule / FeatureRule / DaoRule, plain fakes, `TestData` makers, datasets, `artisan test` |
| `feature.md` | changed | The loop below, and the new 5-file + provider + fake + test layout |
| `artisan.md`, `app_map.md` | changed | The new commands (`about`, `route:list`, `config:show`, `test`, `test:sync`) and when to use each |

**The loop every code skill ends with** (in `feature.md`, linked from the others):
1. `artisan about` + `artisan route:list` to see where the change goes.
2. Generate the setup first (`make:screen`, `make:feature`, `make:database`), then fill it in. Don't hand-write
   what a generator writes.
3. Write the code: constructor parameters, a binding in the provider, switches in `config/`.
4. `artisan test:sync`, then fill each pending test for what changed (state, event, error path).
5. `artisan test <module>` until it's green. Then `assembleDebug`.
6. Tell the user what changed, which tests cover it, and what to check on a device.

## Per feature (CLAUDE.md checklist)
`Registry.add` + `registerBuiltIns()`, README commands table, `docs/content/commands/<group>.md` section, module page
+ `SIDEBAR` for database, flags, container and CI, the `## Unreleased` CHANGELOG line, tests (config parse, routes
join, provider insert idempotent, migration from `Locator.provide`, database wiring in both DSLs), `ai/plan/<feature>.md`
+ `artisan plan:set`. `next.md`: these go before billing, with no versions.

## Verify
- `./gradlew test installDist` green, then `artisan list` shows the new commands.
- Scratch copy (ask first): `make:app` → `make:feature editor` → `make:database` → `assembleDebug` builds. The
  editor ViewModel gets its repository from the container and the DAO is the same instance twice.
  `config:show`, `about` and `route:list` print correctly. Re-running each generator changes nothing.
- An app made with 0.26.0: `make:feature` migrates `Locator.provide` and it builds.
- The user tests on their own projects and decides to keep or drop each one.
