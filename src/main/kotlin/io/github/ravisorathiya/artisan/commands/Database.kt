package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * make:database: :core:foundation:database, the app's Room database, set up from the answers:
 *   - the database name (config/database.kt, DatabaseConfig.NAME), then the tables, then each table's columns;
 *   - per table: an entity and a DAO (all, byId, save, delete, clear) in its own folder;
 *   - AppDatabase (the entity list, the version), Converters, Migrations;
 *   - ONE instance for the app: DatabaseServiceProvider in :data binds it as a container singleton, and each DAO.
 * Run again, it adds tables: each new entity and DAO, its lines, the version + 1 and a Migration with the CREATE TABLE.
 * The module stays in foundation (Room and config only); :data, above it, holds the provider (the settings layering).
 */

/** Where make:database adds lines. */
internal const val DB_ENTITY_MARKER = "// artisan make:database adds an entity here"
internal const val DB_DAO_MARKER = "// artisan make:database adds a dao here"
internal const val DB_BINDING_MARKER = "// artisan make:database adds a dao binding here"
internal const val DB_MIGRATION_MARKER = "// artisan make:database adds a migration here"

/** A column's kind: what `name:kind` says, its Kotlin type, its default, its SQLite type. */
internal enum class ColumnType(val key: String, val kotlin: String, val default: String, val sql: String) {
    STRING("string", "String", "\"\"", "TEXT"),
    INT("int", "Int", "0", "INTEGER"),
    LONG("long", "Long", "0L", "INTEGER"),
    BOOL("bool", "Boolean", "false", "INTEGER"),
    FLOAT("float", "Float", "0f", "REAL"),
    DOUBLE("double", "Double", "0.0", "REAL"),
    DATE("date", "Date", "Date()", "INTEGER"),
    ;

    companion object {
        private val aliases = mapOf("text" to STRING, "str" to STRING, "integer" to INT, "boolean" to BOOL, "real" to DOUBLE, "time" to DATE, "datetime" to DATE)
        fun of(raw: String): ColumnType = entries.firstOrNull { it.key == raw.lowercase() } ?: aliases[raw.lowercase()]
            ?: throw CliError("\"$raw\" isn't a column type. One of: ${entries.joinToString { it.key }}.")
    }
}

/** One column: `title`, `sizeBytes:long`, `note:string?` (nullable, null by default). */
internal data class DbColumn(val name: String, val type: ColumnType, val nullable: Boolean = false) {
    val kotlinDecl get() = "val $name: ${type.kotlin}${if (nullable) "? = null" else " = ${type.default}"},"
    val sqlDecl get() = "`$name` ${type.sql}${if (nullable) "" else " NOT NULL"}"
}

/** One table: its name (photo), its columns; `id` and `createdAt` come with every table. */
internal data class DbTable(val name: FeatureName, val columns: List<DbColumn>) {
    val entity get() = name.pascal
    val dao get() = "${name.pascal}Dao"
    val table get() = name.snake

    /** Room's CREATE TABLE for this entity, as its migration runs it. */
    val createSql: String
        get() = "CREATE TABLE IF NOT EXISTS `$table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            columns.joinToString("") { it.sqlDecl + ", " } + "`createdAt` INTEGER NOT NULL)"
}

private val KOTLIN_WORDS = setOf("as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while")

/** The last word made singular: photos → photo, categories → category, boxes → box; status, address, news stay. */
internal fun singular(words: String): String {
    val w = words.substringAfterLast(' ').lowercase()
    val keep = words.dropLast(w.length)
    val cut = when {
        w.length < 4 || w.endsWith("ss") || w.endsWith("us") || w.endsWith("is") || w == "news" || w == "series" -> 0
        w.endsWith("ies") -> return keep + words.takeLast(w.length).dropLast(3) + "y"
        Regex("""(ses|xes|zes|ches|shes)$""").containsMatchIn(w) -> 2
        w.endsWith("s") -> 1
        else -> 0
    }
    return words.dropLast(cut)
}

/** A table name: words in any style ("photo", "PhotoAlbum", "photo album"), never a Kotlin word or SQLite's own. */
internal fun tableName(raw: String): FeatureName {
    val n = pipeName(singular(raw.trim()))
    if (n.camel in KOTLIN_WORDS || n.snake.startsWith("sqlite_") || n.snake == "room_master_table") throw CliError("\"$raw\" can't be a table name: pick another.")
    return n
}

/** The columns of one answer: "title, path, sizeBytes:long, favourite:bool, note:string?". `id` / `createdAt` are skipped. */
internal fun parseColumns(text: String): List<DbColumn> {
    val out = mutableListOf<DbColumn>()
    for (part in text.split(',').map { it.trim() }.filter { it.isNotEmpty() }) {
        val name = part.substringBefore(':').trim()
        var type = part.substringAfter(':', "string").trim()
        val nullable = type.endsWith("?") || name.endsWith("?")
        type = type.removeSuffix("?")
        val camel = pipeName(name.removeSuffix("?")).camel
        if (camel in KOTLIN_WORDS) throw CliError("\"$name\" can't be a column name (a Kotlin word): pick another.")
        if (camel == "id" || camel == "createdAt") continue
        if (out.any { it.name == camel }) throw CliError("Column \"$camel\" is there twice.")
        out += DbColumn(camel, ColumnType.of(type), nullable)
    }
    return out
}

/** The tables of one answer: "photo, album" (a plural is made singular: photos → Photo). */
internal fun parseTables(text: String): List<FeatureName> =
    text.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map(::tableName).distinctBy { it.pascal }

// ---------- the files ----------

internal fun entityFile(pkg: String, t: DbTable): String {
    val date = t.columns.any { it.type == ColumnType.DATE }
    return buildString {
        append("package $pkg.${t.name.pkg}\n\n")
        append("import androidx.room.Entity\nimport androidx.room.PrimaryKey\n")
        if (date) append("import java.util.Date\n")
        append("\n/** A row of the `${t.table}` table (artisan make:database). Add a column: a field here, then a Migration (Migrations.kt). */\n")
        append("@Entity(tableName = \"${t.table}\")\n")
        append("data class ${t.entity}(\n")
        append("    @PrimaryKey(autoGenerate = true) val id: Long = 0,\n")
        t.columns.forEach { append("    ").append(it.kotlinDecl).append("\n") }
        append("    val createdAt: Long = System.currentTimeMillis(),\n")
        append(")\n")
    }
}

internal fun daoFile(pkg: String, t: DbTable): String {
    val v = t.name.camel
    return """
        |package $pkg.${t.name.pkg}
        |
        |import androidx.room.Dao
        |import androidx.room.Delete
        |import androidx.room.Query
        |import androidx.room.Upsert
        |import kotlinx.coroutines.flow.Flow
        |
        |/**
        | * The `${t.table}` table's queries (artisan make:database). A repository takes it as a constructor parameter:
        | * `${t.entity}RepositoryImpl(dao = get())` in a ServiceProvider. Add a query here as a function.
        | */
        |@Dao
        |interface ${t.dao} {
        |    /** Every row, newest first; emits again on each change. */
        |    @Query("SELECT * FROM `${t.table}` ORDER BY createdAt DESC")
        |    fun all(): Flow<List<${t.entity}>>
        |
        |    @Query("SELECT * FROM `${t.table}` WHERE id = :id")
        |    suspend fun byId(id: Long): ${t.entity}?
        |
        |    /** Inserts a new row (id 0) or updates the one with its id. Returns the row id. */
        |    @Upsert
        |    suspend fun save($v: ${t.entity}): Long
        |
        |    @Delete
        |    suspend fun delete($v: ${t.entity})
        |
        |    @Query("DELETE FROM `${t.table}`")
        |    suspend fun clear()
        |}
        |""".trimMargin()
}

internal fun appDatabaseFile(pkg: String, configPkg: String, tables: List<DbTable>): String = buildString {
    append("package $pkg\n\n")
    append("import android.content.Context\nimport android.content.pm.ApplicationInfo\nimport androidx.room.Database\nimport androidx.room.Room\nimport androidx.room.RoomDatabase\nimport androidx.room.TypeConverters\n")
    append("import $configPkg.DatabaseConfig\n")
    append("import $pkg.migrations.Migrations\n")
    tables.forEach { append("import $pkg.${it.name.pkg}.${it.entity}\nimport $pkg.${it.name.pkg}.${it.dao}\n") }
    append(
        """
        |
        |// ╔══════════════════════════════════════════════════════════════╗
        |// ║ 🗄️ DATABASE · the app's Room database (artisan make:database) ║
        |// ║ 🔁 ONE for the app: Container.get<AppDatabase>(), or a DAO:  ║
        |// ║    Container.get<PhotoDao>() (DatabaseServiceProvider, :data) ║
        |// ║ ➕ A table: artisan make:database again (entity, DAO,        ║
        |// ║    version + 1, its Migration). A column: by hand + Migration║
        |// ║ ⚙️ Name, debug wipe: DatabaseConfig (config/database.kt)     ║
        |// ║ 📸 schemas/ holds each version's schema: commit it           ║
        |// ╚══════════════════════════════════════════════════════════════╝
        |@Database(
        |    entities = [
        |""".trimMargin(),
    )
    tables.forEach { append("        ${it.entity}::class,\n") }
    append("        $DB_ENTITY_MARKER\n")
    append("    ],\n    version = 1,\n    exportSchema = true,\n)\n")
    append("@TypeConverters(Converters::class)\n")
    append("abstract class AppDatabase : RoomDatabase() {\n")
    tables.forEach { append("    abstract fun ${it.name.camel}Dao(): ${it.dao}\n") }
    append("    $DB_DAO_MARKER\n\n")
    append(
        """
        |    companion object {
        |        /**
        |         * Opens the database. Only DatabaseServiceProvider calls it, once: everything else asks the container
        |         * (Container.get<AppDatabase>()), so the app never has two. A schema change needs a Migration
        |         * (Migrations.kt); a debug build with DatabaseConfig.DESTRUCTIVE_IN_DEBUG wipes the data instead of crashing.
        |         */
        |        fun create(context: Context): AppDatabase {
        |            val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        |            return Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DatabaseConfig.NAME)
        |                .addMigrations(*Migrations.all)
        |                .apply { if (debuggable && DatabaseConfig.DESTRUCTIVE_IN_DEBUG) fallbackToDestructiveMigration(dropAllTables = true) }
        |                .build()
        |        }
        |
        |        /** A database in memory, for a test: `Container.fake<AppDatabase>(AppDatabase.inMemory(context))`. */
        |        fun inMemory(context: Context): AppDatabase =
        |            Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java).allowMainThreadQueries().build()
        |    }
        |}
        |""".trimMargin(),
    )
}

internal fun convertersFile(pkg: String): String = """
    |package $pkg
    |
    |import androidx.room.TypeConverter
    |import java.util.Date
    |
    |/**
    | * How Room stores what SQLite has no type for (yours: add one as a pair of functions). A `date` column is a Date,
    | * kept as its milliseconds.
    | */
    |class Converters {
    |    @TypeConverter
    |    fun fromDate(value: Date?): Long? = value?.time
    |
    |    @TypeConverter
    |    fun toDate(value: Long?): Date? = value?.let { Date(it) }
    |}
    |""".trimMargin()

internal fun migrationsFile(pkg: String): String = """
    |package $pkg.migrations
    |
    |import androidx.room.migration.Migration
    |import androidx.sqlite.db.SupportSQLiteDatabase
    |
    |/**
    | * Every schema change, in order (yours). artisan make:database adds one for each new table; a new column you add
    | * yourself: `db.execSQL("ALTER TABLE photo ADD COLUMN caption TEXT NOT NULL DEFAULT ''")` in a Migration(n, n + 1),
    | * and the version in AppDatabase + 1.
    | */
    |object Migrations {
    |    val all: Array<Migration> = arrayOf(
    |        $DB_MIGRATION_MARKER
    |    )
    |}
    |
    |/** A migration that runs [sql], in order. */
    |internal fun migration(from: Int, to: Int, vararg sql: String): Migration = object : Migration(from, to) {
    |    override fun migrate(db: SupportSQLiteDatabase) {
    |        sql.forEach { db.execSQL(it) }
    |    }
    |}
    |""".trimMargin()

internal fun databaseConfigFile(configPkg: String, name: String): String = """
    |package $configPkg
    |
    |// ╔══════════════════════════════════════════════════════════════╗
    |// ║ 🗄️ DATABASE · the Room database (artisan make:database)      ║
    |// ║ 📌 Keep each const val one line (read by Gradle)             ║
    |// ╚══════════════════════════════════════════════════════════════╝
    |object DatabaseConfig {
    |
    |    // region 🗄️ Database
    |    // ┌────────────────────────────┐
    |    // │ 🗄️ Database                │
    |    // └────────────────────────────┘
    |    // 📁 the file on the phone; changing it starts an empty database
    |    const val NAME = "$name"
    |    // 🧪 debug builds: a schema change without its Migration wipes the data instead of crashing (release: never)
    |    const val DESTRUCTIVE_IN_DEBUG = true
    |    // endregion
    |}
    |""".trimMargin()

internal fun databaseProviderFile(dataPkg: String, dbPkg: String, tables: List<DbTable>): String = buildString {
    append("package $dataPkg\n\n")
    append("import android.content.Context\n")
    append("import $dbPkg.AppDatabase\n")
    tables.forEach { append("import $dbPkg.${it.name.pkg}.${it.dao}\n") }
    val domain = dataPkg.removeSuffix(".data") + ".domain"
    append("import $domain.ServiceProvider\nimport $domain.bind\nimport $domain.singleton\n\n")
    append(
        """
        |/**
        | * The database for the whole app (artisan make:database): ONE AppDatabase, made the first time something asks
        | * for it, then the same one every time. No `@Volatile INSTANCE`: the container is the singleton, and a test
        | * swaps in AppDatabase.inMemory(context) with Container.fake. Each DAO is bound too, so a repository takes one:
        | * `singleton<PhotoRepository> { PhotoRepositoryImpl(dao = get()) }`.
        | */
        |class DatabaseServiceProvider(private val app: Context) : ServiceProvider {
        |    override fun register() {
        |        singleton<AppDatabase> { AppDatabase.create(app) }
        |
        |""".trimMargin(),
    )
    tables.forEach { append("        bind<${it.dao}> { get<AppDatabase>().${it.name.camel}Dao() }\n") }
    append("        $DB_BINDING_MARKER\n    }\n}\n")
}

// ---------- the plan ----------

/** The database module's Gradle path, folder and package for [ns]. */
internal const val DB_MODULE = ":core:foundation:database"
private fun dbPaths(ns: String) = Triple(DB_MODULE, "core/foundation/database", "$ns.database")

/** The tables already in AppDatabase.kt (its entity list). */
internal fun existingTables(appDatabase: String): List<String> =
    Regex("""(\w+)::class,\s*\n""").findAll(appDatabase.substringBefore("abstract class")).map { it.groupValues[1] }.toList()

/** AppDatabase.kt's version. */
internal fun databaseVersion(appDatabase: String): Int = Regex("""\bversion\s*=\s*(\d+)""").find(appDatabase)?.groupValues?.get(1)?.toInt() ?: 1

/**
 * AppDatabase.kt, DatabaseServiceProvider.kt and Migrations.kt with [tables] added (their entity, DAO, binding),
 * the version + 1 and one Migration creating them. Returns null for a file whose marker is gone.
 */
internal fun addTables(
    appDatabase: String, provider: String?, migrations: String, dbPkg: String, tables: List<DbTable>,
): Triple<String, String?, String> {
    val from = databaseVersion(appDatabase)
    var db = appDatabase
    var prov = provider
    for (t in tables) {
        db = insertBeforeMarker(db, DB_ENTITY_MARKER, "${t.entity}::class,") ?: throw CliError("No \"$DB_ENTITY_MARKER\" line in AppDatabase.kt: add it in the entities list.")
        db = insertBeforeMarker(db, DB_DAO_MARKER, "abstract fun ${t.name.camel}Dao(): ${t.dao}") ?: throw CliError("No \"$DB_DAO_MARKER\" line in AppDatabase.kt.")
        db = addImport(addImport(db, "$dbPkg.${t.name.pkg}.${t.entity}"), "$dbPkg.${t.name.pkg}.${t.dao}")
        prov = prov?.let { pv ->
            val withLine = insertBeforeMarker(pv, DB_BINDING_MARKER, "bind<${t.dao}> { get<AppDatabase>().${t.name.camel}Dao() }")
                ?: throw CliError("No \"$DB_BINDING_MARKER\" line in DatabaseServiceProvider.kt.")
            addImport(withLine, "$dbPkg.${t.name.pkg}.${t.dao}")
        }
    }
    db = db.replaceFirst(Regex("""\bversion\s*=\s*\d+"""), "version = ${from + 1}")
    val sql = tables.joinToString(",\n            ") { "\"${it.createSql.replace("\"", "\\\"")}\"" }
    val names = tables.joinToString(", ") { it.table }
    val mig = insertBeforeMarker(migrations, DB_MIGRATION_MARKER, "// $from → ${from + 1}: $names (artisan make:database)\n        migration(\n            $from, ${from + 1},\n            $sql,\n        ),")
        ?: throw CliError("No \"$DB_MIGRATION_MARKER\" line in Migrations.kt: add it in the list.")
    return Triple(db, prov, mig)
}

/** What make:database writes: the module (first run) or the new tables (a later run). */
internal fun planDatabase(p: Project, dbName: String?, tables: List<DbTable>, latest: (String) -> String? = ::fetchLatestVersion): GenPlan {
    if (p.modules.none { it.name == ":data" } || p.modules.none { it.name == ":domain" }) {
        throw CliError("make:database needs :domain and :data (the container and where the database is bound): a multi-module app, artisan make:app --multi.")
    }
    if (tables.isEmpty()) throw CliError("A database needs at least one table.")
    val ns = appNamespace(p)
    val (path, dir, dbPkg) = dbPaths(ns)
    val configDir = configDir(p) ?: throw CliError("No config folder (:config): artisan make:app writes it.")
    val configPkg = Regex("""(?m)^package\s+([\w.]+)""").find(File(configDir, "app.kt").readText())?.groupValues?.get(1) ?: "$ns.config"
    val src = "$dir/src/main/java/${dbPkg.replace('.', '/')}"
    val dataPkg = "$ns.data"
    val dataSrc = "data/src/main/java/${dataPkg.replace('.', '/')}"
    val plan = GenPlan(p)
    val existing = plan.text("$src/AppDatabase.kt")

    if (existing != null) {
        // a later run: only the tables that aren't there
        val have = existingTables(existing).toSet()
        val new = tables.filter { it.entity !in have }
        tables.filter { it.entity in have }.forEach { plan.notes += "${it.entity} is already a table: left as it is." }
        if (new.isEmpty()) return plan
        new.forEach { t ->
            plan.put("$src/${t.name.pkg}/${t.entity}.kt", entityFile(dbPkg, t))
            plan.put("$src/${t.name.pkg}/${t.dao}.kt", daoFile(dbPkg, t))
        }
        val provPath = "$dataSrc/DatabaseServiceProvider.kt"
        val migPath = "$src/migrations/Migrations.kt"
        val (db, prov, mig) = addTables(existing, plan.text(provPath), plan.text(migPath) ?: migrationsFile(dbPkg), dbPkg, new)
        plan.put("$src/AppDatabase.kt", db)
        prov?.let { plan.put(provPath, it) } ?: plan.notes.add("No DatabaseServiceProvider.kt in :data: bind the new DAOs yourself.")
        plan.put(migPath, mig)
        return plan
    }

    // the first run: the module, its build, the wiring
    val style = moduleStyle(p, latest, plan.notes)
    fun v(lib: String, url: String, fallback: String) = style.resolve(lib, url, fallback)
    val room = style.appVersion("androidx.room:room-runtime") ?: v("androidx.room:room-runtime", mavenMetadata("androidx.room:room-runtime"), ROOM_FALLBACK)
    val ksp = latest(KSP_METADATA) ?: KSP_FALLBACK.also { plan.notes += "Offline: KSP pinned to $it." }
    val kspLine = addPlugin(style, "com.google.devtools.ksp", ksp, "ksp")
    val roomLine = addPlugin(style, "androidx.room", room, "room")
    val deps = listOf(
        "// its switches (DatabaseConfig: the name, the debug wipe)",
        style.project("implementation", ModuleKind.CONFIG.pathIn(p) ?: ModuleKind.CONFIG.defaultPath),
        "",
        "// Room: the database, the DAOs' suspend / Flow calls, the code KSP writes for them",
        style.coordinate("api", "androidx.room:room-runtime", "androidx-room-runtime", room),
        style.coordinate("api", "androidx.room:room-ktx", "androidx-room-ktx", room),
        style.coordinate("ksp", "androidx.room:room-compiler", "androidx-room-compiler", room),
    )
    val header = "// The app's Room database: one entity and DAO per table, AppDatabase, its migrations (artisan make:database).\n" +
        "// ONE instance for the app: DatabaseServiceProvider in :data binds it in the container. See README.md.\n"
    var build = style.buildFile(header, path, coreNamespace(ns, path), deps)
    build = addToPluginsBlock(addToPluginsBlock(build, kspLine), roomLine)
    val roomBlock = if (style.kts) "room {\n    // each version's schema, for migrations and their tests: commit this folder\n    schemaDirectory(\"\$projectDir/schemas\")\n}\n\nksp {\n    arg(\"room.generateKotlin\", \"true\")\n}\n\n"
    else "room {\n    // each version's schema, for migrations and their tests: commit this folder\n    schemaDirectory \"\$projectDir/schemas\"\n}\n\nksp {\n    arg('room.generateKotlin', 'true')\n}\n\n"
    build = build.replaceFirst("\ndependencies {", "\n$roomBlock" + "dependencies {")
    plan.put("$dir/${if (style.kts) "build.gradle.kts" else "build.gradle"}", build)
    plan.put("$dir/.gitignore", "/build\n")
    plan.put("$dir/README.md", fillCore(templateText("database/README.md.stub"), ns, dbPkg))
    plan.put("$src/AppDatabase.kt", appDatabaseFile(dbPkg, configPkg, tables))
    plan.put("$src/Converters.kt", convertersFile(dbPkg))
    plan.put("$src/migrations/Migrations.kt", migrationsFile(dbPkg))
    tables.forEach { t ->
        plan.put("$src/${t.name.pkg}/${t.entity}.kt", entityFile(dbPkg, t))
        plan.put("$src/${t.name.pkg}/${t.dao}.kt", daoFile(dbPkg, t))
    }
    plan.put(p.rel(File(configDir, "database.kt")), databaseConfigFile(configPkg, dbName ?: defaultDbName(p)))
    plan.put("$dataSrc/DatabaseServiceProvider.kt", databaseProviderFile(dataPkg, dbPkg, tables))
    plan.include(path, "foundation", "what everything stands on")
    // :data binds it; every feature's data module can take a DAO; the app lists the provider
    plan.depend(":data", path)
    p.modules.filter { it.name.startsWith(":feature:") && it.name.endsWith(":data") }.forEach { plan.depend(it.name, path) }
    style.putShared(plan.changed)
    plan.provider(ns, "$dataPkg.DatabaseServiceProvider")
    return plan
}

/** `<app>.db` from the app's name: "Photo Craft" → photo_craft.db. */
internal fun defaultDbName(p: Project): String {
    val label = p.appModule?.let { File(it.dir, "src/main/res/values/strings.xml") }?.takeIf { it.isFile }?.readText()
        ?.let { Regex("""<string\s+name="app_name"[^>]*>([^<]*)</string>""").find(it)?.groupValues?.get(1) }
    val base = (label ?: p.root.name).lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifEmpty { "app" }
    return "$base.db"
}

internal const val KSP_METADATA = "https://repo1.maven.org/maven2/com/google/devtools/ksp/com.google.devtools.ksp.gradle.plugin/maven-metadata.xml"
internal const val KSP_FALLBACK = "2.3.16"
internal const val ROOM_FALLBACK = "2.8.5"

/** The module's line for plugin [id], declared at the root (`apply false`) in the project's style when it isn't. */
private fun addPlugin(style: ModuleStyle, id: String, version: String, key: String): String {
    val alias = style.libLine.startsWith("alias(") && style.toml != null
    if (alias) {
        val k = pluginKey(style.toml!!, id) ?: key.also { style.toml = addTomlEntry(style.toml!!, "plugins", "$it = { id = \"$id\", version = \"$version\" }") }
        val acc = catalogAccessor(k)
        style.rootBuild = style.rootBuild?.let { r -> if ("libs.plugins.$acc" in r) r else addToPluginsBlock(r, "alias(libs.plugins.$acc) apply false") }
        return "alias(libs.plugins.$acc)"
    }
    style.rootBuild = style.rootBuild?.let { r -> if (Regex("""["']${Regex.escape(id)}["']""").containsMatchIn(r)) r else addToPluginsBlock(r, if (style.kts) "id(\"$id\") version \"$version\" apply false" else "id '$id' version '$version' apply false") }
    return if (style.kts) "id(\"$id\")" else "id '$id'"
}

// ---------- the command ----------

private fun askTables(ctx: Ctx, existing: List<String>): List<DbTable> {
    val names = ctx.option("--tables")?.let(::parseTables)
        ?: if (Ui.canAsk) parseTables(Ui.ask(if (existing.isEmpty()) "Tables? (comma separated, e.g. photo, album)" else "More tables? (there: ${existing.joinToString()}; Enter = none)"))
        else throw CliError("Give the tables: --tables photo,album")
    // --columns "photo=title,path,sizeBytes:long;album=name"
    val given = ctx.option("--columns")?.split(';')?.mapNotNull { part -> part.split('=', limit = 2).takeIf { it.size == 2 }?.let { tableName(it[0]).pascal to it[1] } }?.toMap().orEmpty()
    return names.filter { it.pascal !in existing }.map { n ->
        val text = given[n.pascal] ?: if (Ui.canAsk) Ui.ask("Columns for ${n.snake}? (name or name:type, types ${ColumnType.entries.joinToString("/") { it.key }}; id and createdAt come with it)") else ""
        DbTable(n, parseColumns(text))
    }
}

private fun makeDatabase(ctx: Ctx) {
    val p = ctx.project
    val ns = appNamespace(p)
    val src = File(p.root, "core/foundation/database/src/main/java/${ns.replace('.', '/')}/database")
    val existing = File(src, "AppDatabase.kt").takeIf { it.isFile }?.readText()?.let(::existingTables)
    val name = if (existing != null) null else ctx.option("--name")?.let { if (it.endsWith(".db")) it else "$it.db" }
        ?: if (Ui.canAsk) Ui.ask("Database name?", defaultDbName(p)).let { if (it.endsWith(".db")) it else "$it.db" } else defaultDbName(p)
    val tables = askTables(ctx, existing.orEmpty())
    if (existing != null && tables.isEmpty()) { Ui.say("No new tables: nothing to do. (artisan make:database --tables x adds one.)", Tone.DIM); return }
    if (existing == null && !ctx.has("--offline")) Ui.say("Fetching the latest versions (Room, KSP)...", Tone.DIM)
    val plan = planDatabase(p, name, tables, if (ctx.has("--offline")) { _ -> null } else ::fetchLatestVersion)
    plan.apply()
    Ui.table(
        "artisan make:database", listOf("File", "Action"),
        plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } + plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    plan.notes.forEach { Ui.say("  $it", Tone.WARN) }
    val first = tables.firstOrNull()
    if (first != null) {
        Ui.say("Tables: ${tables.joinToString { "${it.entity} (${it.columns.size + 2} columns)" }}. One AppDatabase for the app, bound in DatabaseServiceProvider (:data).", Tone.OK)
        Ui.say("Use a table: a repository takes the DAO, singleton<${first.entity}Repository> { ${first.entity}RepositoryImpl(dao = get()) }. Sync Gradle.", Tone.OK)
        suggestPrompt("\"show the ${first.entity} rows of the database on a screen\"")
    }
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory }?.let { ws ->
        val r = refreshAiTemplates(ws, listOf("skill/database.md", "skill/README.md"))
        (r.added + r.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in r.added) "added" else "updated"} (the database skill for agents)", Tone.DIM) }
    }
}

internal fun registerDatabase() {
    Registry.add(
        "make:database", "make:database [--name app.db] [--tables a,b] [--columns \"a=title,size:long;b=name\"]",
        "A :core:foundation:database module (Room): asks the name, the tables and their columns; one entity and DAO per table, one database for the app (a container singleton). Again: adds tables, with their migration",
    ) { makeDatabase(it) }
}

// ---------- purge database ----------

/** The project's database module, or null. */
internal fun databaseModule(p: Project) = p.modules.firstOrNull { it.name == DB_MODULE }

/**
 * purge database: the module, config/database.kt, DatabaseServiceProvider and its line in Providers.kt, the Room and
 * KSP plugins (root, catalog) when no other module applies them. Code that still uses the database stops it.
 */
internal fun planDatabasePurge(run: PurgeRun, plan: PurgePlan, codeUses: (Regex, List<File>) -> List<Triple<File, Int, String>>, module: (Module) -> Unit) {
    val p = run.p
    val m = databaseModule(p) ?: throw CliError("No $DB_MODULE here (artisan make:database writes it).")
    val ns = appNamespace(p)
    val provider = p.modules.firstOrNull { it.name == ":data" }?.let { File(it.dir, "src/main/java/${ns.replace('.', '/')}/data/DatabaseServiceProvider.kt") }?.takeIf { it.isFile }
    val config = configDir(p)?.let { File(it, "database.kt") }?.takeIf { it.isFile }
    codeUses(usesPackage("$ns.database"), run.deleting + m.dir + listOfNotNull(provider)).forEach { (f, n, line) -> plan.blockers += "${p.rel(f)}:$n  $line" }
    codeUses(Regex("""\bDatabaseConfig\b"""), run.deleting + m.dir + listOfNotNull(provider, config)).forEach { (f, n, line) -> plan.blockers += "${p.rel(f)}:$n  $line" }
    run.deleting += m.dir
    module(m)
    provider?.let { plan.delete += it }
    config?.let { plan.delete += it }
    p.appModule?.dir?.walkTopDown()?.firstOrNull { it.name == "Providers.kt" }?.let { f ->
        run.edit(plan, f, removeLinesWith(removeLinesWith(run.text(f), Regex("""\bDatabaseServiceProvider\(app\),""")), Regex("""import\s+${Regex.escape("$ns.data.DatabaseServiceProvider")}\b""")))
    }
    // the plugins: gone from the root and the catalog once no module's build applies them
    val builds = p.modules.filter { it != m && run.deleting.none { d -> isInside(it.dir, d) } }.mapNotNull { it.buildFile }.map { run.text(it) }
    val tomlFile = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }
    val rootFile = listOf("build.gradle.kts", "build.gradle").map { File(p.root, it) }.firstOrNull { it.isFile }
    for (id in listOf("androidx.room", "com.google.devtools.ksp")) {
        val key = tomlFile?.let { pluginKey(run.text(it), id) }
        val ref = key?.let { Regex("""libs\.plugins\.${Regex.escape(catalogAccessor(it))}\b""") } ?: Regex("""["']${Regex.escape(id)}["']""")
        if (builds.any { ref.containsMatchIn(it) }) continue
        rootFile?.let { run.edit(plan, it, removeLinesWith(run.text(it), ref)) }
        if (tomlFile != null && key != null) run.edit(plan, tomlFile, removeLinesWith(run.text(tomlFile), Regex("""^${Regex.escape(key)}\s*=""")))
        plan.kept += "Plugin $id: removed (nothing else applies it)"
    }
    plan.kept += "schemas/ goes with the module; the data on phones stays until the app is reinstalled"
}
