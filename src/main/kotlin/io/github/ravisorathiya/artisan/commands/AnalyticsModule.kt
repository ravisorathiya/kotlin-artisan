package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

/*
 * make:firebase (alias make:analytics) builds an Android library module (default :core:firebase, like the Zombie app) that holds
 * firebaseEvent() and the Event Box setup, and wires it into every Android module. Everything about it is worked out
 * from the project itself:
 *   - plugins in the app's own style (version-catalog alias or id), adding the library plugin where it's missing;
 *   - compileSdk / minSdk / compileOptions / Kotlin target copied from the app;
 *   - Firebase Analytics from the app's own lines (BOM or version), else the latest from Google Maven;
 *   - Event Box from the app's version, else the latest from JitPack; JitPack added to the repositories.
 * The whole change is planned first (text in, text out) and written only when every piece is ready.
 */

internal const val MAVEN_FIREBASE_BOM = "https://dl.google.com/dl/android/maven2/com/google/firebase/firebase-bom/maven-metadata.xml"
internal const val MAVEN_GOOGLE_SERVICES = "https://dl.google.com/dl/android/maven2/com/google/gms/google-services/maven-metadata.xml"
internal const val MAVEN_CRASHLYTICS_PLUGIN = "https://dl.google.com/dl/android/maven2/com/google/firebase/firebase-crashlytics-gradle/maven-metadata.xml"
internal const val MAVEN_PERF_PLUGIN = "https://dl.google.com/dl/android/maven2/com/google/firebase/perf-plugin/maven-metadata.xml"
internal const val MAVEN_TIMBER = "https://repo1.maven.org/maven2/com/jakewharton/timber/timber/maven-metadata.xml"
internal const val MAVEN_COROUTINES = "https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-android/maven-metadata.xml"
internal const val JITPACK_EVENT_BOX = "https://jitpack.io/api/builds/com.github.JpOriginDev/event-box/latest"

/** Used only when the version can't be fetched (offline) and the project has none. */
internal const val FIREBASE_BOM_FALLBACK = "35.3.0"
internal const val TIMBER_FALLBACK = "5.0.1"
internal const val COROUTINES_FALLBACK = "1.11.0"
internal const val GOOGLE_SERVICES_FALLBACK = "4.6.0"
internal const val CRASHLYTICS_PLUGIN_FALLBACK = "3.0.8"
internal const val PERF_PLUGIN_FALLBACK = "2.0.2"

/** The app's Firebase Gradle plugins: id, where its latest version is, the offline version, the catalog key. */
internal val FIREBASE_PLUGINS = listOf(
    listOf("com.google.gms.google-services", MAVEN_GOOGLE_SERVICES, GOOGLE_SERVICES_FALLBACK, "google-services"),
    listOf("com.google.firebase.crashlytics", MAVEN_CRASHLYTICS_PLUGIN, CRASHLYTICS_PLUGIN_FALLBACK, "firebase-crashlytics"),
    listOf("com.google.firebase.firebase-perf", MAVEN_PERF_PLUGIN, PERF_PLUGIN_FALLBACK, "firebase-perf"),
)

/** The app, root and catalog texts after [addFirebasePlugins]. */
internal class FirebasePlugins(val app: String, val root: String?, val toml: String?, val added: List<String>)

/**
 * Adds the [FIREBASE_PLUGINS] the app lacks: to the app's `plugins { }` and, `apply false` at the latest version, to
 * the root build, in the project's style (catalog alias or `id(...)`). Only with google-services.json: without it the
 * build breaks, so [notes] says what to add instead.
 */
internal fun addFirebasePlugins(
    app: String, appKts: Boolean, appName: String, hasJson: Boolean, root: String?, toml: String?,
    latest: (String) -> String?, notes: MutableList<String>,
): FirebasePlugins {
    var appText = app; var rootBuild = root; var catalog = toml
    val missing = FIREBASE_PLUGINS.filter { (id) -> pluginLines(appText).none { pluginIdOf(it, catalog) == id } && id !in appText }
    if (missing.isEmpty()) return FirebasePlugins(app, root, toml, emptyList())
    if (!hasJson) {
        notes += "No google-services.json in $appName yet. Add it from the Firebase console, then the plugins ${missing.joinToString(" and ") { it[0] }} to $appName (Firebase needs them)."
        return FirebasePlugins(app, root, toml, emptyList())
    }
    for ((id, url, fallback, newKey) in missing) {
        val version = latest(url) ?: fallback.also { notes += "Offline: plugin $id pinned to $it." }
        val useAlias = catalog != null && Regex("""libs\.plugins\.""").containsMatchIn(pluginLines(appText).joinToString("\n"))
        if (useAlias) {
            val key = pluginKey(catalog!!, id) ?: newKey.also { catalog = addTomlEntry(catalog!!, "plugins", "$it = { id = \"$id\", version = \"$version\" }") }
            val acc = catalogAccessor(key)
            appText = addToPluginsBlock(appText, "alias(libs.plugins.$acc)")
            rootBuild = rootBuild?.let { r -> if ("libs.plugins.$acc" in r) r else addToPluginsBlock(r, "alias(libs.plugins.$acc) apply false") }
        } else {
            appText = addToPluginsBlock(appText, if (appKts) "id(\"$id\")" else "id '$id'")
            rootBuild = rootBuild?.let { r -> if (id in r) r else addToPluginsBlock(r, if (appKts) "id(\"$id\") version \"$version\" apply false" else "id '$id' version '$version' apply false") }
        }
        notes += "Added the $id plugin to $appName."
    }
    return FirebasePlugins(appText, rootBuild, catalog, missing.map { it[0] })
}

/** True when [app] (its module directory) has google-services.json. */
internal fun hasGoogleServicesJson(app: File): Boolean =
    File(app, "google-services.json").isFile || File(app, "src").walkTopDown().maxDepth(3).any { it.name == "google-services.json" }

/** The newest stable version in a Maven metadata file (no -alpha / -RC), or JitPack's `latestOk`. */
internal fun latestStable(body: String): String? {
    Regex(""""latestOk"\s*:\s*"([^"]+)"""").find(body)?.let { return it.groupValues[1] }
    val stable = Regex("""<version>([^<]+)</version>""").findAll(body).map { it.groupValues[1].trim() }
        .filter { Regex("""^\d+(\.\d+)*$""").matches(it) }.toList()
    return stable.maxWithOrNull(::compareVersions)
        ?: Regex("""<release>([^<]+)</release>""").find(body)?.groupValues?.get(1)
}

/** What was fetched in this run: make:app asks for the same libraries from several modules. */
private val fetched = java.util.concurrent.ConcurrentHashMap<String, String>()

/** The body at [url], or null (offline, timeout). A slow answer is asked for twice. */
internal fun fetchBody(url: String): String? = fetched[url] ?: (fetchOnce(url) ?: fetchOnce(url))?.also { fetched[url] = it }

private fun fetchOnce(url: String): String? = runCatching {
    val c = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
        connectTimeout = 3000
        readTimeout = 3000
        setRequestProperty("User-Agent", "kotlin-artisan")
    }
    c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
}.getOrNull()

/** The latest stable version at [url]. Null when offline. */
internal fun fetchLatestVersion(url: String): String? = fetchBody(url)?.let { latestStable(it) }

/** The catalog's version for `group:name`: `version = "x"` on its line, or the `[versions]` entry it refers to. */
internal fun catalogVersion(toml: String, lib: String): String? {
    val line = libraryKey(toml, lib)?.let { tomlEntries(toml, "libraries")[it] } ?: return null
    Regex("""\bversion\s*=\s*"([^"]+)"""").find(line)?.let { return it.groupValues[1] }
    val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line)?.groupValues?.get(1) ?: return null
    return tomlEntries(toml, "versions")[ref]?.trim('"')
}

/**
 * Moves the catalog's version of `group:name` up to [version] (never down), on its own line or in the `[versions]`
 * entry it refers to. Returns the new text and the old version, or (text, null) when nothing changed.
 */
internal fun bumpCatalogVersion(toml: String, lib: String, version: String): Pair<String, String?> {
    val key = libraryKey(toml, lib) ?: return toml to null
    val line = libraryLine(toml, key) ?: return toml to null
    Regex("""\bversion\s*=\s*"([^"]+)"""").find(line.value)?.let { v ->
        if (compareVersions(version, v.groupValues[1]) <= 0) return toml to null
        return toml.replaceRange(line.range, line.value.replaceRange(v.groups[1]!!.range, version)) to v.groupValues[1]
    }
    val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line.value)?.groupValues?.get(1) ?: return toml to null
    if (refUses(toml, ref) > 1) {
        // shared with other libraries: don't move them; this entry gets its own version
        val old = tomlEntries(toml, "versions")[ref]?.trim('"') ?: return toml to null
        if (compareVersions(version, old) <= 0) return toml to null
        return detachVersion(toml, key, version) to old
    }
    var inside = false
    var offset = 0
    for (l in toml.split('\n')) {
        val t = l.trim()
        if (t.startsWith("[")) inside = t == "[versions]"
        else if (inside) Regex("""^(\s*${Regex.escape(ref)}\s*=\s*")([^"]+)(".*)$""").find(l.trimEnd('\r'))?.let { m ->
            if (compareVersions(version, m.groupValues[2]) <= 0) return toml to null
            val start = offset + m.groups[2]!!.range.first
            return toml.replaceRange(start, start + m.groupValues[2].length, version) to m.groupValues[2]
        }
        offset += l.length + 1
    }
    return toml to null
}

/** The line of [key] in `[libraries]`: a version may have the same name (`material = "1.13.0"`). */
private fun libraryLine(toml: String, key: String): MatchResult? =
    Regex("""(?m)^(\s*${Regex.escape(key)}\s*=.*)$""").find(toml, toml.indexOf("[libraries]").coerceAtLeast(0))

/** How many catalog entries (libraries and plugins) use `version.ref = "[ref]"`. */
internal fun refUses(toml: String, ref: String): Int = Regex("""\bversion\.ref\s*=\s*"${Regex.escape(ref)}"""").findAll(toml).count()

/** The entry [key] gets its own `version = "[version]"` in place of a shared `version.ref`. */
internal fun detachVersion(toml: String, key: String, version: String): String {
    val line = libraryLine(toml, key) ?: return toml
    return toml.replaceRange(line.range, line.value.replace(Regex("""\bversion\.ref\s*=\s*"[^"]+""""), "version = \"$version\""))
}

/** Adds [line] as the last entry of the top-level `plugins { }` block (with the block's indent). */
internal fun addToPluginsBlock(build: String, line: String): String {
    val start = Regex("""(?m)^plugins\s*\{""").find(build) ?: return build
    var depth = 0
    var close = -1
    for (i in start.range.first until build.length) {
        when (build[i]) {
            '{' -> depth++
            '}' -> { depth--; if (depth == 0) { close = i; break } }
        }
    }
    if (close < 0) return build
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val inner = build.substring(start.range.last + 1, close)
    val indent = Regex("""(?m)^([ \t]+)\S""").find(inner)?.groupValues?.get(1) ?: "    "
    val lineStart = build.lastIndexOf('\n', close - 1) + 1
    val before = build.substring(0, lineStart)
    return before + indent + line + nl + build.substring(lineStart)
}

// ---------- version catalog ----------

/** Entries of `[section]` in a version catalog: key -> value text, in file order. */
internal fun tomlEntries(toml: String, section: String): LinkedHashMap<String, String> {
    val out = LinkedHashMap<String, String>()
    var inside = false
    for (line in toml.lines()) {
        val t = line.trim()
        if (t.startsWith("[")) { inside = t == "[$section]"; continue }
        if (!inside) continue
        Regex("""^([\w.\-]+)\s*=\s*(.+?)\s*$""").find(t)?.let { out[it.groupValues[1]] = it.groupValues[2] }
    }
    return out
}

/** `android-library` -> `android.library` (what `libs.plugins.` / `libs.` use). */
internal fun catalogAccessor(key: String) = key.replace('-', '.').replace('_', '.')

/** The `[plugins]` key whose id is [id]. */
internal fun pluginKey(toml: String, id: String): String? =
    tomlEntries(toml, "plugins").entries.firstOrNull { Regex("""\bid\s*=\s*"${Regex.escape(id)}"""").containsMatchIn(it.value) }?.key

/** The `[libraries]` key for `group:name` (written as `module = "g:n"` or `group = "g", name = "n"`). */
internal fun libraryKey(toml: String, module: String): String? =
    tomlEntries(toml, "libraries").entries.firstOrNull { (_, v) ->
        "\"$module\"" in v || (module.contains(':') && "\"${module.substringBefore(':')}\"" in v && "\"${module.substringAfter(':')}\"" in v)
    }?.key

/** Adds `line` at the end of `[section]` (creating it at the end of the file when missing). */
internal fun addTomlEntry(toml: String, section: String, line: String): String {
    val nl = if ("\r\n" in toml) "\r\n" else "\n"
    val lines = toml.split(Regex("\r?\n")).toMutableList()
    val start = lines.indexOfFirst { it.trim() == "[$section]" }
    if (start < 0) {
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
        return (lines + listOf("", "[$section]", line)).joinToString(nl) + nl
    }
    var last = start
    for (i in start + 1 until lines.size) {
        if (lines[i].trim().startsWith("[")) break
        if (lines[i].isNotBlank() && !lines[i].trim().startsWith("#")) last = i
    }
    lines.add(last + 1, line)
    return lines.joinToString(nl)
}

/** The plugin id behind a `libs.plugins.x.y` accessor, if the catalog has it. */
private fun aliasId(toml: String?, accessor: String): String? = toml?.let {
    tomlEntries(it, "plugins").entries.firstOrNull { e -> catalogAccessor(e.key) == accessor }
        ?.let { e -> Regex("""\bid\s*=\s*"([^"]+)"""").find(e.value)?.groupValues?.get(1) }
}

// ---------- reading build files ----------

/** The statement starting at [start]: one line, or the line and its whole `{ }` block. */
private fun statementAt(text: String, start: Int): String {
    val lineEnd = text.indexOf('\n', start).let { if (it < 0) text.length else it }
    val line = text.substring(start, lineEnd).trimEnd('\r')
    if (!line.trimEnd().endsWith("{")) return line
    var depth = 0
    for (i in start until text.length) {
        when (text[i]) {
            '{' -> depth++
            '}' -> { depth--; if (depth == 0) return text.substring(start, i + 1).replace("\r\n", "\n") }
        }
    }
    return line
}

/** The first statement whose line starts with [keyword] (a regex), at any indent, without its indent. */
internal fun buildStatement(text: String, keyword: String, topLevel: Boolean = false): String? {
    // (?!\w) rather than \b: a keyword may end in "{" (plugins {), where \b never matches
    val m = Regex("""(?m)^${if (topLevel) "" else "[ \\t]*"}(?:$keyword)(?!\w)""").find(text) ?: return null
    val lineStart = text.lastIndexOf('\n', m.range.first).let { it + 1 }
    return statementAt(text, lineStart).trimIndent()
}

/** The lines inside the build file's `plugins { }` block. */
internal fun pluginLines(build: String): List<String> =
    buildStatement(build, "plugins\\s*\\{", topLevel = true)?.lines()?.drop(1)?.dropLast(1)?.map { it.trim() }?.filter { it.isNotEmpty() && !it.startsWith("//") }
        ?: Regex("""(?m)^\s*apply\s+plugin:\s*['"]([^'"]+)['"]""").findAll(build).map { "id '${it.groupValues[1]}'" }.toList()

/** The plugin id a plugins-block line applies: `id 'x'`, `id("x")`, `kotlin("android")`, or an alias resolved through the catalog. */
internal fun pluginIdOf(line: String, toml: String?): String? {
    Regex("""\bid\s*\(?\s*["']([^"']+)["']""").find(line)?.let { return it.groupValues[1] }
    Regex("""\bkotlin\s*\(\s*["']([^"']+)["']\s*\)""").find(line)?.let { return "org.jetbrains.kotlin.${it.groupValues[1]}" }
    Regex("""alias\s*\(\s*libs\.plugins\.([\w.]+)\s*\)""").find(line)?.let { return aliasId(toml, it.groupValues[1]) }
    return null
}

internal val KOTLIN_ANDROID = setOf("org.jetbrains.kotlin.android", "kotlin-android", "com.android.built-in-kotlin")

/** True when the module's build applies an Android plugin (application or library), directly or through the catalog. */
internal fun isAndroidModule(build: String, toml: String?): Boolean =
    pluginLines(build).any { pluginIdOf(it, toml) in setOf("com.android.application", "com.android.library") } ||
        "com.android.application" in build || "com.android.library" in build

// ---------- the plan ----------

/** The module's code files, under <app package>.firebase: one subpackage (folder) per feature. */
internal val ANALYTICS_SOURCES: List<String> by lazy { coreFiles("analytics").filter { it.kind == "src" }.map { it.path } }

/**
 * The core modules artisan builds, grouped by layer like the reference app (foundation → integration → platform; a
 * module uses only its own layer or the ones below): same Gradle handling, their own code (templates/<templates>),
 * dependencies and extras. [legacyPath]: where artisan 0.22 and older put it (still found and updated there).
 * [owned]: files written once, then the app's (never refreshed, no managed marker).
 */
internal enum class ModuleKind(
    val defaultPath: String, val legacyPath: String?, val pkgSuffix: String, val templates: String, val owned: Set<String> = emptySet(),
) {
    // at the root, next to :app and :ai: the app's own switches, the module a dev opens most (0.26.0 had it in foundation)
    CONFIG(":config", ":core:foundation:config", "config", "config", CONFIG_FILES.map { it.first }.toSet()),
    COMMON(":core:foundation:common", ":core:common", "common", "common"),
    PREFS(":core:foundation:prefs", null, "prefs", "prefs", setOf("AppPrefs.kt")),
    THEME(":core:foundation:theme", null, "theme", "theme", setOf("values/app_colors.xml")),
    ANIM(":core:foundation:anim", null, "anim", "anim"),
    NETWORK(":core:foundation:network", null, "network", "network"),
    FIREBASE(":core:integration:firebase", ":core:firebase", "firebase", "analytics", setOf("remote/AdsConstant.kt")),
    ADS(":core:integration:ads", ":core:ads", "ads", "ads", setOf("AdPlacements.kt", "preload/NativePreload.kt", "exit/ExitSheetLook.kt")),
    PLAYSTORE(":core:integration:playstore", ":core:playstore", "playstore", "playstore"),
    BASE(":core:platform:base", null, "base", "base", setOf("nav/Routes.kt", "ScreenConfig.kt")),
    PIPELINE(":core:platform:pipeline", null, "pipeline", "pipeline", setOf("pipeline.kt")),
    BOOTSTRAP(":core:platform:bootstrap", ":core:bootstrap", "bootstrap", "bootstrap", setOf("Bootstrap.kt")),
    // only tests use it. On :core:platform:base (ScreenRule makes a BaseViewModel), so it's in the platform layer
    TESTING(":core:platform:testing", null, "testing", "testing");

    /** Both places this module may be: today's layered path, then the old flat one. */
    val paths: List<String> get() = listOfNotNull(defaultPath, legacyPath)

    /** The module's Gradle path in [p] (layered or old flat), or null when the project doesn't have it. */
    fun pathIn(p: Project): String? = paths.firstOrNull { path -> p.modules.any { it.name == path } }

    /** True when [p] has it, included or only as a folder. */
    fun existsIn(p: Project): Boolean = pathIn(p) != null || paths.any { hasMoreThanBuild(File(p.root, it.trimStart(':').replace(':', '/'))) }
}

/** True when [dir] holds something besides build/: an empty module folder with old build output is what a git undo leaves. */
internal fun hasMoreThanBuild(dir: File): Boolean = dir.listFiles().orEmpty().any { it.name != "build" }

/** A core module's namespace (its R and bindings): <app>.core.<leaf> for a :core:... path, whatever the layer. */
internal fun coreNamespace(app: String, module: String): String =
    if (module.startsWith(":core:")) "$app.core.${module.substringAfterLast(':')}" else "$app.${module.trimStart(':').replace(':', '.')}"

internal const val ADS_SDK = "com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk"
internal const val MAVEN_ADS_SDK = "https://dl.google.com/dl/android/maven2/com/google/android/libraries/ads/mobile/sdk/ads-mobile-sdk/maven-metadata.xml"
internal const val MAVEN_LIFECYCLE_PROCESS = "https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-process/maven-metadata.xml"
internal const val MAVEN_COMPOSE_BOM = "https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/maven-metadata.xml"
internal const val ADS_SDK_FALLBACK = "1.7.0"
internal const val LIFECYCLE_FALLBACK = "2.11.1"

/** Fallback versions (offline) for the libraries the core modules add, as the reference app has them. */
internal val CORE_FALLBACKS = mapOf(
    "androidx.core:core-ktx" to "1.20.0",
    "androidx.activity:activity-ktx" to "1.13.1",
    "androidx.appcompat:appcompat" to "1.8.0",
    "androidx.startup:startup-runtime" to "1.2.0",
    "androidx.core:core-splashscreen" to "1.2.0",
    "androidx.constraintlayout:constraintlayout" to "2.2.2",
    "com.google.android.material:material" to "1.14.0",
    "androidx.recyclerview:recyclerview" to "1.4.0",
    "androidx.lifecycle:lifecycle-viewmodel-ktx" to "2.11.1",
    "androidx.lifecycle:lifecycle-viewmodel-savedstate" to "2.11.1",
    "androidx.lifecycle:lifecycle-runtime-ktx" to "2.11.1",
    "com.google.android.ump:user-messaging-platform" to "4.0.0",
    "com.google.android.play:app-update" to "2.1.0",
    "com.google.android.play:review" to "2.0.2",
    "junit:junit" to "4.13.2",
    "com.google.truth:truth" to "1.4.5",
    "app.cash.turbine:turbine" to "1.2.1",
    "org.robolectric:robolectric" to "4.18.1",
    "com.squareup.retrofit2:retrofit" to "3.0.0",
    "com.squareup.retrofit2:converter-gson" to "3.0.0",
    "com.squareup.okhttp3:okhttp" to "5.5.1",
    "com.squareup.okhttp3:logging-interceptor" to "5.5.1",
)

/** Maven metadata of [lib]: Google Maven for Google / AndroidX groups, else Maven Central. */
internal fun mavenMetadata(lib: String): String {
    val group = lib.substringBefore(':')
    return if (group.startsWith("androidx.") || group.startsWith("com.google.android")) googleMavenMetadata(lib)
    else "https://repo1.maven.org/maven2/${group.replace('.', '/')}/${lib.substringAfter(':')}/maven-metadata.xml"
}

/** The ads module's code files, under <app package>.ads (AdPlacements.kt and the preload helper are the app's). */
internal fun adsSources(): List<String> = coreFiles("ads").filter { it.kind == "src" }.map { it.path }

/** The ads module's resources (src/main/res): layouts, shimmers, the exit sheet. */
internal val ADS_RES: List<String> by lazy { coreFiles("ads").filter { it.kind == "res" }.map { it.path } }

/** The ads module's layouts as 0.21 named them, to today's names (0.24). */
internal val RENAMED_ADS_LAYOUTS: Map<String, String> = buildMap {
    for (s in listOf("small", "medium", "big", "full")) {
        put("ads_native_$s", "native_$s")
        put("ads_native_${s}_shimmer", "shimmer_native_$s")
        put("ads_more_$s", "more_apps_$s")
    }
    put("ads_more_banner", "more_apps_banner")
    put("ads_banner_shimmer", "banner_shimmer")
    put("ads_banner_rect_shimmer", "banner_shimmer_rect")
    put("ads_inter_wait_loader", "inter_loader")
    put("ads_exit_sheet", "exit_sheet")
}

/** The Firebase module (`make:firebase`): its Gradle name, Kotlin package and AdsConstant file, or null. */
internal class FirebaseModule(val name: String, val pkg: String, val adsConstant: File)

internal fun findFirebaseModule(p: Project): FirebaseModule? {
    for (m in p.codeModules.filter { it.name != ":ai" }) {
        val f = sourceFiles(m, listOf(Regex("""^AdsConstant\.kt$"""))).firstOrNull { File(it.parentFile, "RemoteValue.kt").isFile } ?: continue
        val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(f.readText())?.groupValues?.get(1)?.removeSuffix(".remote") ?: continue
        return FirebaseModule(m.name, pkg, f)
    }
    return null
}

/** Keys the ads module reads from AdsConstant, with the line that declares each (for modules made before they existed). */
internal val ADS_KEYS = listOf(
    "splashAppOpenAd" to """var splashAppOpenAd by remoteAdUnit("ca-app-pub-3940256099942544/9257395921")""",
    "showSplashAppOpenAd" to """var showSplashAppOpenAd by remoteString("yes")""",
    "onlineSplashAppOpen" to """var onlineSplashAppOpen by remoteString("no")""",
    "googleAppOpen" to """var googleAppOpen by remoteAdUnit("ca-app-pub-3940256099942544/9257395921")""",
    "interstitialAds" to """var interstitialAds by remoteAdUnit("/21775744923/example/interstitial")""",
    "googleInterMaxInterAdsShow" to """var googleInterMaxInterAdsShow by remoteInt(defaultValue = 1, invalidFallback = 3)""",
    "googleInterGapBetweenTwoInter" to """var googleInterGapBetweenTwoInter by remoteInt(defaultValue = 2, invalidFallback = 2)""",
    "googleInterCountDownTimer" to """var googleInterCountDownTimer by remoteLong(defaultValue = 3000L, invalidFallback = 10_000L)""",
    // More Apps: one pair per kind of placement. The banner and native-banner pairs replace the shared
    // showMoreAppNBanner pair (0.21 and older): its console value keeps working through legacyKeys.
    "showMoreAppLanguage" to """var showMoreAppLanguage by remoteString("yes")""",
    "onlyShowMoreAppLanguage" to """var onlyShowMoreAppLanguage by remoteString("no")""",
    "showMoreAppNative" to """var showMoreAppNative by remoteString("yes")""",
    "onlyShowMoreAppNative" to """var onlyShowMoreAppNative by remoteString("no")""",
    "showMoreAppNativeBanner" to """var showMoreAppNativeBanner by remoteString("yes", legacyKeys = listOf("showMoreAppNBanner"))""",
    "onlyShowMoreAppNativeBanner" to """var onlyShowMoreAppNativeBanner by remoteString("no", legacyKeys = listOf("onlyShowMoreAppNBanner"))""",
    "showMoreAppBanner" to """var showMoreAppBanner by remoteString("yes", legacyKeys = listOf("showMoreAppNBanner"))""",
    "onlyShowMoreAppBanner" to """var onlyShowMoreAppBanner by remoteString("no", legacyKeys = listOf("onlyShowMoreAppNBanner"))""",
    "moreAppUrl" to """var moreAppUrl by remoteString("http://68.183.94.44/moreapps/api/", keepCurrentWhenEmpty = false)""",
    "moreAccountName" to """var moreAccountName by remoteString("xyz", keepCurrentWhenEmpty = false, legacyKeys = listOf("moreAppAccountName"))""",
    "playStoreLink" to """var playStoreLink by remoteString("https://play.google.com/store/apps/details?id=")""",
    // the sample placements of AdPlacements.kt (main native banner, language native, exit sheet)
    "mainNativeAd" to """var mainNativeAd by remoteAdUnit(test = "/21775744923/example/native", live = "")""",
    "showMainNativeAd" to """var showMainNativeAd by remoteString("yes")""",
    "languageSmallNativeAd" to """var languageSmallNativeAd by remoteAdUnit(test = "/21775744923/example/native", live = "")""",
    "langBigNativeBanner" to """var langBigNativeBanner by remoteAdUnit(test = "/21775744923/example/native", live = "")""",
    "showLanguageNativeAd" to """var showLanguageNativeAd by remoteString("yes")""",
    "showBigNativeLanguage" to """var showBigNativeLanguage by remoteString("yes")""",
    "nativeExitDialogAds" to """var nativeExitDialogAds by remoteAdUnit(test = "/21775744923/example/native", live = "")""",
    "showAdsExitDialog" to """var showAdsExitDialog by remoteString("yes")""",
    // fixed values the ads module reads (AppActions, Bootstrap)
    "APP_ID" to """val APP_ID: String get() = AdsConfig.APP_ID""",
    "PRIVACY_POLICY" to """const val PRIVACY_POLICY = "https://www.google.com/"    // ASK DEV for the real link""",
    "FEEDBACK_EMAIL" to """const val FEEDBACK_EMAIL = "support@example.com"    // ASK DEV for the real address""",
)

/** Adds the [ADS_KEYS] an older AdsConstant lacks, in their own section before the object's closing brace. Null when none are missing. */
internal fun addAdsKeys(adsConstant: String): String? {
    val missing = ADS_KEYS.filter { (key, _) -> !Regex("""\b(var|val)\s+$key\b""").containsMatchIn(adsConstant) }
    if (missing.isEmpty()) return null
    val close = adsConstant.trimEnd().lastIndexOf('}')
    if (close < 0) return null
    val nl = if ("\r\n" in adsConstant) "\r\n" else "\n"
    val block = nl + regionHeader("➕ Added by make:ads", 5, "💰 keys the ads module reads · defaults, change them freely", nl) +
        missing.joinToString("") { "    ${it.second}$nl" } + "    // endregion$nl"
    val out = adsConstant.substring(0, close).trimEnd() + nl + block + "}" + adsConstant.substring(close + 1)
    // APP_ID reads AdsConfig (<app>.config, :config)
    val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(out)?.groupValues?.get(1)
    return if (missing.any { it.first == "APP_ID" } && pkg != null && !Regex("""(?m)^import\s+[\w.]+\.AdsConfig\s*$""").containsMatchIn(out))
        addImports(out, listOf("${pkg.removeSuffix(".remote").removeSuffix(".firebase")}.config.AdsConfig"), java = false) else out
}

internal class AnalyticsModulePlan(
    /** The module, e.g. `:core:firebase`. */
    val module: String,
    /** The Kotlin package of firebaseEvent / Analytics. */
    val pkg: String,
    /** New files, project-relative path -> content. */
    val created: LinkedHashMap<String, String>,
    /** Changed files, project-relative path -> new content. */
    val changed: LinkedHashMap<String, String>,
    /** Modules that get `implementation(project(module))`. */
    val wired: List<String>,
    /** Code modules left out (not Android), with why. */
    val skipped: List<Pair<String, String>>,
    /** Things the person still has to do or know. */
    val notes: MutableList<String>,
    /** The Firebase BOM version used, and the file that pins it (the module's build file or the catalog). */
    val bom: String,
    val bomFile: String,
    /** The app's own BOM version before this run, if it had one (a step-down tries it first). */
    val appBom: String?,
    /** Libraries this run pinned (group:name -> version), and the file that holds them (the catalog or the module's build file). */
    val pinned: Map<String, String> = emptyMap(),
    val pinFile: String = "",
)

/**
 * Works out the analytics module for [p] without writing anything. [latest] gives the newest version from a URL
 * (null when offline); tests pass a fake.
 */
internal fun planAnalyticsModule(
    p: Project,
    modulePath: String = ":core:firebase",
    latest: (String) -> String? = ::fetchLatestVersion,
    kind: ModuleKind = ModuleKind.FIREBASE,
    /** Add `implementation(project(module))` to every Android module (false: make:app wires the app to :core:bootstrap only). */
    wire: Boolean = true,
): AnalyticsModulePlan {
    val firebase = if (kind in setOf(ModuleKind.ADS, ModuleKind.PLAYSTORE, ModuleKind.BASE, ModuleKind.BOOTSTRAP)) findFirebaseModule(p)
        ?: throw CliError("No Firebase module yet: run artisan make:firebase first (the ads read their keys from its AdsConstant and log through it).") else null
    /** A core module this one uses, as its Gradle path; it must be in the project already. */
    fun core(k: ModuleKind): String = k.pathIn(p)
        ?: throw CliError("${k.defaultPath} is missing: ${kind.defaultPath} uses it (artisan make:app writes every core module).")
    val common = when (kind) {
        ModuleKind.COMMON -> null
        // a Firebase module from before :core:common gets it when it's there; make:firebase writes it first
        else -> ModuleKind.COMMON.pathIn(p)
    }
    if (kind in setOf(ModuleKind.ADS, ModuleKind.THEME, ModuleKind.NETWORK) && common == null) core(ModuleKind.COMMON)
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val appBuildFile = app.buildFile ?: throw CliError("${app.name} has no build file.")
    val appBuild = appBuildFile.readText().replace("\r\n", "\n")
    val module = if (modulePath.startsWith(":")) modulePath else ":$modulePath"
    val dir = module.trimStart(':').replace(':', '/')
    if (hasMoreThanBuild(File(p.root, dir))) throw CliError("$dir/ already exists.")
    if (p.modules.any { it.name == module }) throw CliError("$module is already included in ${p.settingsFile.name}.")

    val notes = mutableListOf<String>()
    val style = moduleStyle(p, latest, notes)
    val namespace = style.namespace
    val kts = style.kts
    val tomlFile = style.tomlFile
    var toml by style::toml
    val rootBuildFile = style.rootBuildFile
    var rootBuild by style::rootBuild
    val catalogDeps = style.catalogDeps
    fun q(s: String) = style.q(s)
    fun appVersion(lib: String): String? = style.appVersion(lib)
    fun resolve(lib: String, url: String, fallback: String): String = style.resolve(lib, url, fallback)

    val bumped = mutableListOf<String>()

    /** One dependency line: from the catalog (adding the entry, or bumping it to [version]) or as a coordinate. version null = from the BOM. */
    val pinned = linkedMapOf<String, String>()
    fun dep(config: String, lib: String, key: String, version: String?, platform: Boolean = false, bump: Boolean = true): String {
        if (version != null && bump) pinned[lib] = version
        val ref = if (catalogDeps) {
            val existing = libraryKey(toml!!, lib)
            if (existing != null && version != null && bump) {
                val (t, old) = bumpCatalogVersion(toml!!, lib, version)
                if (old != null) { toml = t; bumped += "$lib $old -> $version" }
            }
            val k = existing ?: key.also {
                toml = addTomlEntry(toml!!, "libraries", "$key = { module = \"$lib\"${version?.let { v -> ", version = \"$v\"" } ?: ""} }")
            }
            "libs.${catalogAccessor(k)}"
        } else q(if (version != null) "$lib:$version" else lib)
        return "$config(${if (platform) "platform($ref)" else ref})"
    }

    /** An AndroidX / Google library the app may already have: its catalog entry as it is, else added at the latest. */
    fun lib(config: String, lib: String, key: String): String = style.lib(config, lib, key)
    fun project(config: String, path: String) = style.project(config, path)

    var appBom: String? = null
    var bom = ""
    val deps: List<String> = when (kind) {
        ModuleKind.CONFIG -> listOf(
            "// nothing: every other module reads its switches from here (const vals, enums)",
        )
        ModuleKind.COMMON -> listOf(
            "// AndroidX only: never a project module, never logging (callers pass onError and log it themselves)",
            lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
            "// enableEdgeToEdge (ui/EdgeToEdge)",
            lib("implementation", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
        )
        ModuleKind.PREFS -> listOf(
            lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
            "// each pref's flow (StateFlow)",
            dep("api", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "kotlinx-coroutines-android", resolve("org.jetbrains.kotlinx:kotlinx-coroutines-android", MAVEN_COROUTINES, COROUTINES_FALLBACK)),
            "// PrefsInitializer: opens the stores before Application.onCreate",
            lib("implementation", "androidx.startup:startup-runtime", "androidx-startup-runtime"),
            "// AppPrefs.theme's default (AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, a constant: nothing of AppCompat ships)",
            lib("compileOnly", "androidx.appcompat:appcompat", "androidx-appcompat"),
        )
        ModuleKind.NETWORK -> listOf(
            "// isOnline (safeCall answers NoInternet at once)",
            project("implementation", core(ModuleKind.COMMON)),
            "",
            "// Retrofit and its Gson converter: the API interfaces, the response classes",
            lib("api", "com.squareup.retrofit2:retrofit", "retrofit"),
            lib("api", "com.squareup.retrofit2:converter-gson", "retrofit-converter-gson"),
            "",
            "// OkHttp: the one client (cache, timeouts), the request log in debug builds",
            // (the newest that builds against the app's compileSdk; both at the same version)
            *(appVersion(OKHTTP) ?: okhttpVersion(p, latest(mavenMetadata(OKHTTP)))).let { v ->
                arrayOf(dep("api", OKHTTP, "okhttp", v), dep("implementation", "com.squareup.okhttp3:logging-interceptor", "okhttp-logging-interceptor", v))
            },
            "",
            "// suspend calls, safeCall on Dispatchers.IO",
            dep("api", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "kotlinx-coroutines-android", resolve("org.jetbrains.kotlinx:kotlinx-coroutines-android", MAVEN_COROUTINES, COROUTINES_FALLBACK)),
        )
        ModuleKind.THEME -> listOf(
            "// themed / themeColor",
            project("implementation", core(ModuleKind.COMMON)),
            "// the theme switch crossfade uses the motion tokens (Duration, Ease); the app theme's screen transition",
            "// (@style/Animation.Anim.Screen)",
            project("implementation", core(ModuleKind.ANIM)),
            lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
            "// AppCompatDelegate.setDefaultNightMode (the light / dark / system switch)",
            lib("implementation", "androidx.appcompat:appcompat", "androidx-appcompat"),
            "// Base.AppTheme extends Theme.Material3.DayNight, the sheet overlay ThemeOverlay.Material3.BottomSheetDialog",
            lib("implementation", "com.google.android.material:material", "material"),
        )
        ModuleKind.ANIM -> listOf(
            "// its switches (AnimConfig: on / off, speed, per area, the list style)",
            project("implementation", core(ModuleKind.CONFIG)),
            "",
            "// AndroidX only: no other project module, never logging, never an animation SDK (Lottie, Compose...)",
            lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
            "// the guide closes on back (OnBackPressedDispatcher)",
            lib("implementation", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
            "// AnimHandle.bindTo(lifecycleOwner), the guide ends with its screen",
            lib("implementation", "androidx.lifecycle:lifecycle-runtime-ktx", "androidx-lifecycle-runtime-ktx"),
            "// list/: items animated in as they scroll in, the tuned item animator (api: the extensions take a RecyclerView)",
            lib("api", "androidx.recyclerview:recyclerview", "androidx-recyclerview"),
        )
        ModuleKind.BASE -> listOf(
            "// the saved language (AppPrefs.language)",
            project("api", core(ModuleKind.PREFS)),
            "// AdScreen (BaseActivity names its ad events), logging",
            project("implementation", core(ModuleKind.ADS)),
            "// ScreenConfig.transition is an anim Screen (screenMotion)",
            project("api", core(ModuleKind.ANIM)),
            "",
            lib("api", "androidx.appcompat:appcompat", "androidx-appcompat"),
            lib("api", "androidx.lifecycle:lifecycle-viewmodel-ktx", "androidx-lifecycle-viewmodel-ktx"),
            "// screenViewModel { handle -> ... }: the SavedStateHandle and by viewModels { } (vm/ScreenViewModels)",
            lib("api", "androidx.lifecycle:lifecycle-viewmodel-savedstate", "androidx-lifecycle-viewmodel-savedstate"),
            lib("api", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
            lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
        )
        ModuleKind.PIPELINE -> listOf(
            "// BaseActivity, ScreenConfig and the engine the pipes plug into (ScreenPipe, pipeline { })",
            project("api", core(ModuleKind.BASE)),
            "// Ads.setNoAppOpenOn (AppOpenAdPipe)",
            project("implementation", core(ModuleKind.ADS)),
            "// edgeToEdge (InsetsPipe)",
            project("implementation", core(ModuleKind.COMMON)),
            "",
            "// PipelineInitializer: installs appPipeline before Application.onCreate",
            lib("implementation", "androidx.startup:startup-runtime", "androidx-startup-runtime"),
            lib("implementation", "androidx.appcompat:appcompat", "androidx-appcompat"),
            lib("implementation", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
        )
        ModuleKind.PLAYSTORE -> listOf(
            "// logging and firebaseEvent, like the ads module (no Remote Config here)",
            project("implementation", firebase!!.name),
            "",
            "// its own saved counters (PlayPrefs)",
            project("implementation", core(ModuleKind.PREFS)),
            "",
            "// Play in-app update and in-app review",
            lib("implementation", "com.google.android.play:app-update", "play-app-update"),
            lib("implementation", "com.google.android.play:review", "play-review"),
            "",
            "// registerForActivityResult and lifecycle observers (InAppUpdate), the \"Restart\" Snackbar",
            lib("implementation", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
            lib("implementation", "com.google.android.material:material", "material"),
        )
        ModuleKind.BOOTSTRAP -> listOf(
            "// every core module, re-exported: the app and feature modules depend on ${module} only",
            project("api", core(ModuleKind.CONFIG)),
            project("api", firebase!!.name),
            project("api", core(ModuleKind.ADS)),
            project("api", core(ModuleKind.PLAYSTORE)),
            project("api", core(ModuleKind.COMMON)),
            project("api", core(ModuleKind.THEME)),
            project("api", core(ModuleKind.ANIM)),
            project("api", core(ModuleKind.PREFS)),
            project("api", core(ModuleKind.BASE)),
            project("api", core(ModuleKind.PIPELINE)),
        )
        ModuleKind.TESTING -> listOf(
            "// BaseViewModel and BaseAndroidViewModel, the ViewModels ScreenRule makes",
            project("api", core(ModuleKind.BASE)),
            "",
            "// JUnit runs the tests, Truth checks (assertThat), coroutines-test moves the clock, Turbine reads events",
        ) + listOf("junit", TRUTH, COROUTINES_TEST, TURBINE).map { style.testLib(it, "api") }
        ModuleKind.FIREBASE -> {
            appBom = appVersion("com.google.firebase:firebase-bom")
            bom = resolve("com.google.firebase:firebase-bom", MAVEN_FIREBASE_BOM, FIREBASE_BOM_FALLBACK)
            val coroutines = resolve("org.jetbrains.kotlinx:kotlinx-coroutines-android", MAVEN_COROUTINES, COROUTINES_FALLBACK)
            listOf(
                "// the switches (AppConfig, LoggingConfig, FirebaseConfig, EventsConfig...), for every module that uses this one",
                project("api", core(ModuleKind.CONFIG)),
                "",
            ) + (if (common != null) listOf(
                "// stateless helpers (maskNumber, camelToSnake); app code gets them through :core:bootstrap",
                project("api", common),
                "",
            ) else emptyList()) + listOf(
                "// Firebase: one BOM, so every Firebase library has a matching version",
                dep("api", "com.google.firebase:firebase-bom", "firebase-bom", bom, platform = true),
                dep("api", "com.google.firebase:firebase-analytics", "firebase-analytics", null),
                dep("api", "com.google.firebase:firebase-crashlytics", "firebase-crashlytics", null),
                dep("api", "com.google.firebase:firebase-messaging", "firebase-messaging", null),
                dep("api", "com.google.firebase:firebase-config", "firebase-config", null),
                dep("api", "com.google.firebase:firebase-perf", "firebase-perf", null),
                "",
                "// logging and background work, for every module that uses this one",
                dep("api", "com.jakewharton.timber:timber", "timber", resolve("com.jakewharton.timber:timber", MAVEN_TIMBER, TIMBER_FALLBACK)),
                dep("api", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "kotlinx-coroutines-android", coroutines),
                dep("implementation", "org.jetbrains.kotlinx:kotlinx-coroutines-play-services", "kotlinx-coroutines-play-services", coroutines),
                "",
                "// the floating event box for testers (https://github.com/JpOriginDev/event-box)",
                dep("implementation", EVENT_BOX_GROUP, "event-box", atLeastEventBoxMin(resolve(EVENT_BOX_GROUP, JITPACK_EVENT_BOX, EVENT_BOX_VERSION), notes)),
            )
        }
        ModuleKind.ADS -> listOf(
            "// its switches (AdsConfig, SplashConfig, GdprConfig)",
            project("implementation", core(ModuleKind.CONFIG)),
            "",
            "// firebaseEvent, logging, AdsConstant (the remote ad keys) and Remote Config",
            project("api", firebase!!.name),
            "",
            "// stateless helpers (isOnline, once)",
            project("implementation", common!!),
            "",
            "// the app's theme: setColors { } runs on it in light and dark",
            project("implementation", core(ModuleKind.THEME)),
            "",
            "// More Apps fetches its feed with Retrofit through the shared client (Network.init in Ads.init)",
            project("implementation", core(ModuleKind.NETWORK)),
            "",
            "// Google Mobile Ads (next-gen SDK) and the app-open lifecycle",
            dep("api", ADS_SDK, "ads-mobile-sdk", resolve(ADS_SDK, MAVEN_ADS_SDK, ADS_SDK_FALLBACK)),
            dep("implementation", "androidx.lifecycle:lifecycle-process", "androidx-lifecycle-process", resolve("androidx.lifecycle:lifecycle-process", MAVEN_LIFECYCLE_PROCESS, LIFECYCLE_FALLBACK)),
            "",
            "// the GDPR consent form (gdpr/GDPRConsentManager)",
            lib("implementation", "com.google.android.ump:user-messaging-platform", "ump"),
            "",
            "// the shimmer each slot shows while its ad loads",
            dep("implementation", SHIMMER, "facebook-shimmer", resolve(SHIMMER, MAVEN_SHIMMER, SHIMMER_FALLBACK)),
            "",
            "// the exit sheet (ExitAdDialog): BottomSheetDialog and the back-press callback",
            lib("implementation", "com.google.android.material:material", "material"),
            lib("implementation", "androidx.activity:activity-ktx", "androidx-activity-ktx"),
        )
    }
    val testDeps = style.testBlock(testLibsOf(kind))
    if (bumped.isNotEmpty()) notes += "Catalog moved to the latest: ${bumped.joinToString(", ")}"

    // the module's build file
    val ns = coreNamespace(namespace, module)
    val header = when (kind) {
        ModuleKind.CONFIG -> "// Every switch of the app, one file per concern (app.kt, ads.kt, splash.kt, language.kt, anim.kt...), like Laravel's\n// config/ folder. The lowest module: it depends on nothing, every other module reads it (artisan make:app). See README.md.\n"
        ModuleKind.COMMON -> "// Stateless helpers for every module: pure functions and extensions, no global state, no project dependency (artisan make:app). See README.md.\n"
        ModuleKind.PREFS -> "// Saved settings for every module: PrefStore (one prefs file, typed one-line prefs, each with a StateFlow) and AppPrefs\n// (the settings several modules read). Ready before Application.onCreate (App Startup): no init call (artisan make:app).\n"
        ModuleKind.THEME -> "// The design system: the app's theme for every module. Resources: the ?attr/app* scheme (attrs.xml), its light / dark\n// palette (app_colors.xml: rebrand there), Base.AppTheme / AppTheme. Kotlin: AppTheme (mode, colours, the crossfaded switch) (artisan make:app).\n"
        ModuleKind.NETWORK -> "// Data from an API for every module: one OkHttp client, Retrofit per base URL, safeCall { } -> ApiResult\n// (no crash, retries, no internet) (artisan make:network). See README.md.\n"
        ModuleKind.ANIM -> "// Motion for every module: one Anim API (enter / exit, attention, loops, lists, screen transitions, the guide tour,\n// the radar loader), switched from AnimConfig in :config (artisan make:app). See README.md.\n"
        ModuleKind.BASE -> "// What every screen extends, in any module: BaseActivity (saved language, edge-to-edge, ScreenConfig switches), BaseViewModel /\n// BaseAndroidViewModel, screenViewModel { }, ScreenConfig, AppLocale, and the routes between modules (Navigator) (artisan make:app).\n"
        ModuleKind.PIPELINE -> "// Every screen behaviour, one ScreenPipe object each, and pipeline.kt: when each one runs. Installed at start-up\n// (App Startup); BaseActivity runs it at each step. A new one: artisan make:pipe. See README.md.\n"
        ModuleKind.FIREBASE -> "// Firebase for every module: events, Crashlytics, Performance, Messaging, Remote Config, Timber (artisan make:firebase). See README.md.\n"
        ModuleKind.ADS -> "// Ads for every module: banner, native, interstitial, app open, splash, exit sheet, GDPR, More Apps fallback (artisan make:ads). See README.md.\n"
        ModuleKind.PLAYSTORE -> "// Google Play in-app update and in-app review for every module; logs and sends events through the Firebase module (artisan make:app). See README.md.\n"
        ModuleKind.TESTING -> "// For tests only, never in the app: ScreenRule (a screen's ViewModel on the test's own clock) and withEach\n// (artisan make:app). Use it: testImplementation(project(...)). See README.md.\n"
        ModuleKind.BOOTSTRAP -> "// The glue between the core modules and the app: Bootstrap.setTheme(...).setAnalytics { }.setAnim { }.setAds { }.setPlayStore { }.init(this) (artisan make:app). See README.md.\n"
    }
    // every ad layout (native, More Apps, shimmer, exit sheet, wait loader) is inflated through its generated binding
    val build = style.buildFile(header, module, ns, deps + testDeps, viewBinding = kind == ModuleKind.ADS, consumerRules = kind == ModuleKind.FIREBASE || kind == ModuleKind.NETWORK)

    // the code: <app package>.<suffix>, one subpackage (folder) per feature; files from templates/<kind.templates>
    val pkg = "$namespace.${kind.pkgSuffix}"
    // the templates name the Firebase module by its layered path: the project's own path where it differs
    val firebasePath = if (kind == ModuleKind.FIREBASE) module else firebase?.name ?: ModuleKind.FIREBASE.defaultPath
    fun fill(text: String) = fillCore(
        text.replace("{{APP}}.firebase", firebase?.pkg ?: "$namespace.firebase").replace(ModuleKind.FIREBASE.defaultPath, firebasePath), namespace, ns,
    )
    val src = "$dir/src/main/java/${pkg.replace('.', '/')}"
    val created = linkedMapOf("$dir/${if (kts) "build.gradle.kts" else "build.gradle"}" to build, "$dir/.gitignore" to "/build\n")
    val changed = linkedMapOf<String, String>()
    val files = coreFiles(kind.templates)
    if (files.none { it.kind == "root" && it.path == "src/main/AndroidManifest.xml" } && kind in setOf(ModuleKind.FIREBASE, ModuleKind.ADS)) {
        created["$dir/src/main/AndroidManifest.xml"] = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n\n    <uses-permission android:name=\"android.permission.INTERNET\" />\n    <uses-permission android:name=\"android.permission.ACCESS_NETWORK_STATE\" />\n\n</manifest>\n"
    }
    // library code carries the managed marker, so a later run can update what nobody changed; owned files are the app's
    for (f in files) {
        val text = fill(coreStub(kind.templates, f))
        val path = f.target(dir, pkg.replace('.', '/'))
        created[path] = when {
            f.path in kind.owned -> text
            f.kind == "res" -> managedXml(text)
            f.path.endsWith("AndroidManifest.xml") -> text
            else -> managedSource(f.name, text)
        }
    }
    if (kind == ModuleKind.FIREBASE) {
        // the app's real AdMob app id (its manifest) becomes the live id in config/ads.kt, so live builds keep it
        val configSrc = configDir(p)
        val adsConfig = configSrc?.let { File(it, "ads.kt") }?.takeIf { it.isFile }
        val appManifest = File(app.dir, "src/main/AndroidManifest.xml").takeIf { it.isFile }?.readText()
        liveAppIdOrEmpty(appManifest?.let { manifestAdmobAppId(it) }).takeIf { it.isNotEmpty() }?.let { id ->
            val ads = adsConfig?.readText()
            if (ads != null && "const val APP_ID_LIVE = \"\"" in ads) {
                changed[p.rel(adsConfig)] = ads.replace("const val APP_ID_LIVE = \"\"", "const val APP_ID_LIVE = \"$id\"")
                notes += "AdsConfig.APP_ID_LIVE = $id (from the app manifest)."
            }
        }
        // the Remote Config defaults to publish, in the :ai workspace (debug_config.gradle rewrites it on every build)
        val config = (configSrc?.let { configTexts(it) } ?: emptyList()).let { resolveConfig(it) }
        if (File(p.root, Project.AI_WORKSPACE).isDirectory) created[REMOTE_CONFIG_JSON] = remoteConfigJson(
            created.getValue("$src/remote/AdsConstant.kt"), created.getValue("$src/remote/TestAdIds.kt"), config,
        ).json
    }

    // settings: include + JitPack; root / catalog edits from above
    val settingsKts = p.settingsFile.name.endsWith(".kts")
    var settings = addInclude(p.settingsFile.readText(), settingsKts, module)
    if (kind == ModuleKind.FIREBASE && "jitpack.io" !in settings) {
        addJitpack(settings, settingsKts)?.let { settings = it }
            ?: rootBuild?.takeIf { "jitpack.io" !in it }?.let { r -> addJitpack(r, rootBuildFile!!.name.endsWith(".kts"), anchor = "allprojects")?.let { rootBuild = it } }
            ?: notes.add("Add maven(\"https://jitpack.io\") to your repositories: Event Box is on JitPack.")
    }
    changed[p.rel(p.settingsFile)] = settings

    // every Android module can use it
    val wired = mutableListOf<String>()
    val skipped = mutableListOf<Pair<String, String>>()
    // never the core modules (the ads sit on the Firebase module, Firebase on :core:common: wiring them back would be a cycle)
    val coreNames = ModuleKind.entries.flatMap { it.paths }.toSet() + listOfNotNull(firebase?.name)
    for (m in p.codeModules.filter { wire && it.name != ":ai" && it.name != module && it.name !in coreNames }) {
        val f = m.buildFile ?: continue
        val text = f.readText()
        if (!isAndroidModule(text, toml)) { skipped += m.name to "not an Android module (it can't use an Android library)"; continue }
        if (Regex("""project\(\s*["']${Regex.escape(module)}["']\s*\)""").containsMatchIn(text)) continue
        changed[p.rel(f)] = addDependencyLine(text, "implementation(project(${if (f.name.endsWith(".kts")) "\"$module\"" else "'$module'"}))")
        wired += m.name
    }

    // the app's Firebase Gradle plugins (google-services, crashlytics, perf): only with google-services.json, or the build breaks
    var appText = changed[p.rel(appBuildFile)] ?: appBuildFile.readText()
    if (kind == ModuleKind.FIREBASE) {
        val fp = addFirebasePlugins(appText, appBuildFile.name.endsWith(".kts"), app.name, hasGoogleServicesJson(app.dir), rootBuild, toml, latest, notes)
        appText = fp.app; rootBuild = fp.root; toml = fp.toml
    }
    if (appText != appBuildFile.readText()) changed[p.rel(appBuildFile)] = appText
    // DebugConfig in the build: debug_config.gradle applied from the app, the AdMob app id through ${admobAppId}
    val debugDir = when (kind) {
        ModuleKind.FIREBASE -> File(p.root, dir)
        ModuleKind.ADS -> firebase?.let { fm -> p.modules.firstOrNull { it.name == fm.name }?.dir }
        else -> null
    }
    if (debugDir != null && (kind == ModuleKind.FIREBASE || File(debugDir, DEBUG_CONFIG_SCRIPT).isFile)) {
        val w = planDebugConfigWiring(p, debugDir, changed, addMeta = kind == ModuleKind.ADS)
        changed.putAll(w.changed)
        notes += w.notes
    }
    if (firebase != null) addAdsKeys(firebase.adsConstant.readText())?.let {
        changed[p.rel(firebase.adsConstant)] = it
        notes += "Added the ad keys this module reads to ${p.rel(firebase.adsConstant)} (an AdsConstant from an older make:firebase)."
    }
    if (firebase != null) File(firebase.adsConstant.parentFile.parentFile, APP_SWITCHES).takeIf { it.isFile }?.let { sw ->
        val constant = changed[p.rel(firebase.adsConstant)] ?: firebase.adsConstant.readText()
        val (s, c) = moveInterWaitSwitches(sw.readText(), constant)
        if (s != null) changed[p.rel(sw)] = s
        if (c != null && (s != null || "INTER_WAIT_LOADER" in sw.readText())) changed[p.rel(firebase.adsConstant)] = c
        if (s != null) notes += "The wait loader is a local switch now: AdsConfig.INTER_WAIT_LOADER / INTER_WAIT_MILLIS (no longer Remote Config keys)."
    }
    if (rootBuildFile != null && rootBuild != rootBuildFile.readText()) changed[p.rel(rootBuildFile)] = rootBuild!!
    if (tomlFile != null && toml != tomlFile.readText()) changed[p.rel(tomlFile)] = toml!!
    val bomFile = if (kind == ModuleKind.ADS) "" else if (catalogDeps) p.rel(tomlFile!!) else "$dir/${if (kts) "build.gradle.kts" else "build.gradle"}"
    val pinFile = if (catalogDeps) p.rel(tomlFile!!) else "$dir/${if (kts) "build.gradle.kts" else "build.gradle"}"
    val pins = pinned.mapValues { (lib, v) -> toml?.let { catalogVersion(it, lib) } ?: v }
    return AnalyticsModulePlan(module, pkg, created, changed, wired, skipped, notes, catalogVersion(toml ?: "", "com.google.firebase:firebase-bom") ?: bom, bomFile, appBom, pins, pinFile)
}

/** Writes [plan]. Every file was worked out first, so nothing is half-written when a step can't be planned. */
internal fun applyAnalyticsModule(p: Project, plan: AnalyticsModulePlan) {
    for ((path, text) in plan.created) File(p.root, path).apply { parentFile.mkdirs(); writeText(text) }
    for ((path, text) in plan.changed) File(p.root, path).writeText(text)
}

// ---------- event:box: keep the Event Box library current ----------

/** [version], or [EVENT_BOX_MIN] (with a note) when it's older than the Analytics.kt template needs. */
internal fun atLeastEventBoxMin(version: String, notes: MutableList<String>): String =
    if (compareVersions(version, EVENT_BOX_MIN) >= 0) version
    else EVENT_BOX_MIN.also { notes += "Event Box $version is older than Analytics.kt needs: moved to $it." }

/**
 * Every place [text] pins Event Box: a `group:name:x.y.z` coordinate. Returns (new text, old versions).
 * [onlyUp] leaves a newer version alone.
 */
internal fun bumpEventBoxCoordinate(text: String, version: String, onlyUp: Boolean = false): Pair<String, Set<String>> {
    val re = Regex(Regex.escape(EVENT_BOX_GROUP) + """:([\w.\-]+)""")
    fun moves(v: String) = v != version && (!onlyUp || compareVersions(v, version) < 0)
    val old = re.findAll(text).map { it.groupValues[1] }.filter { moves(it) }.toSet()
    return re.replace(text) { if (moves(it.groupValues[1])) "$EVENT_BOX_GROUP:$version" else it.value } to old
}

/**
 * Moves Event Box to [version] in the catalog (never down) and in every build file's coordinate ([onlyUp]: never
 * down there either). Returns a row per changed file: file, old version(s), new version.
 */
internal fun bumpEventBox(p: Project, version: String, onlyUp: Boolean = false): List<Row> {
    val changes = mutableListOf<Row>()
    val toml = File(p.root, "gradle/libs.versions.toml")
    if (toml.isFile) {
        val (text, old) = bumpCatalogVersion(toml.readText(), EVENT_BOX_GROUP, version)
        if (old != null) { toml.writeText(text); changes += Row(p.rel(toml), old, version) }
    }
    for (m in p.codeModules) {
        val f = m.buildFile ?: continue
        val (text, old) = bumpEventBoxCoordinate(f.readText(), version, onlyUp)
        if (old.isNotEmpty()) { f.writeText(text); changes += Row(p.rel(f), old.joinToString(", "), version) }
    }
    return changes
}

internal fun registerEventBox() {
    Registry.add("event:box", "event:box [version]", "Update the Event Box library to the latest version on JitPack (catalog and build files)") { eventBoxCmd(it) }
}

private fun eventBoxCmd(ctx: Ctx) {
    val p = ctx.project
    val version = ctx.arg(0) ?: fetchLatestVersion(JITPACK_EVENT_BOX)
        ?: throw CliError("Can't reach JitPack. Pass the version: artisan event:box 1.6.0")
    val changes = bumpEventBox(p, version)
    val toml = File(p.root, "gradle/libs.versions.toml")
    // 1.5.0 has setAvailability / setBubbleStyle: the Firebase module's Analytics.kt moves to them
    val migrated = if (compareVersions(version, EVENT_BOX_MIN) >= 0) findFirebaseModule(p)?.let { migrateAnalyticsFile(p, it) } else null
    val uses = eventBoxDefinition(p) != null || (toml.isFile && libraryKey(toml.readText(), EVENT_BOX_GROUP) != null)
    when {
        changes.isNotEmpty() -> {
            Ui.table("Event Box -> $version", listOf("File", "Was", "Now"), changes)
            Ui.say("  Sync Gradle. What's new: https://github.com/JpOriginDev/event-box/releases", Tone.DIM)
        }
        uses -> Ui.say("Event Box is already on $version (the latest).", Tone.OK)
        else -> Ui.say("This project doesn't use Event Box yet: artisan make:firebase adds it (latest version).", Tone.WARN)
    }
    migrated?.let { Ui.say("  $it: moved to Event Box $EVENT_BOX_MIN (setAvailability, setBubbleStyle).", Tone.OK) }
}

// ---------- verify: the latest Firebase may need a newer Kotlin than the project has ----------

/** Stable versions in a Maven metadata file, newest first. */
internal fun stableVersions(body: String): List<String> =
    Regex("""<version>([^<]+)</version>""").findAll(body).map { it.groupValues[1].trim() }
        .filter { Regex("""^\d+(\.\d+)*$""").matches(it) }.distinct().sortedWith { a, b -> compareVersions(b, a) }.toList()

/** BOMs to try after [current] fails: the app's own first, then the newest release of each older major (at most 3). */
internal fun bomStepDowns(current: String, appBom: String?, versions: List<String>): List<String> {
    val majors = versions.filter { compareVersions(it, current) < 0 }.groupBy { it.substringBefore('.') }
        .values.map { it.first() }.filter { it.substringBefore('.') != current.substringBefore('.') }.take(3)
    return (listOfNotNull(appBom?.takeIf { compareVersions(it, current) < 0 }) + majors).distinct()
}

/** Puts [to] where the BOM is pinned: the catalog entry (or the `[versions]` value it refers to), or the coordinate. */
internal fun setBomVersion(text: String, catalog: Boolean, from: String, to: String): String {
    if (!catalog) return text.replace("firebase-bom:$from", "firebase-bom:$to")
    val key = libraryKey(text, "com.google.firebase:firebase-bom") ?: return text
    val line = Regex("""(?m)^(\s*${Regex.escape(key)}\s*=.*)$""").find(text) ?: return text
    val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line.value)?.groupValues?.get(1)
    return if (ref != null) text.replace(Regex("""(?m)^(\s*${Regex.escape(ref)}\s*=\s*")${Regex.escape(from)}(")"""), "$1$to$2")
    else text.replaceRange(line.range, line.value.replace("\"$from\"", "\"$to\""))
}

/**
 * Compiles the new module once. When the latest Firebase was built with a newer Kotlin than the project uses, steps
 * the BOM down until it compiles, and says so. Returns the BOM that works, or null when the build fails for another
 * reason (its output is printed).
 */
internal fun verifyAnalyticsModule(p: Project, plan: AnalyticsModulePlan, versions: () -> List<String>): String? {
    val task = "${plan.module}:compileDebugKotlin"
    fun compile(): io.github.ravisorathiya.artisan.core.ProcResult {
        val args = listOf(p.gradlew.absolutePath, task, "-q")
        val cmd = if (io.github.ravisorathiya.artisan.core.Os.isWindows) listOf("cmd", "/c") + args else args
        return io.github.ravisorathiya.artisan.core.Proc.run(*cmd.toTypedArray(), dir = p.root)
    }
    val file = File(p.root, plan.bomFile)
    val catalog = file.name.endsWith(".toml")
    var bom = plan.bom
    var tries = 0
    var candidates: List<String>? = null
    while (true) {
        Ui.say("  gradlew $task (Firebase BOM $bom)...", Tone.DIM)
        val r = compile()
        if (r.ok) {
            if (bom != plan.bom) {
                Ui.say("  Firebase BOM ${plan.bom} was built with a newer Kotlin than this project uses: using $bom, the newest that builds.", Tone.WARN)
                Ui.say("  Update the Kotlin plugin, then move the BOM up in ${plan.bomFile}.", Tone.WARN)
            } else Ui.say("  $task: OK", Tone.OK)
            return bom
        }
        if (!r.out.contains("incompatible version of Kotlin")) {
            Ui.say(r.out.lines().filter { it.isNotBlank() && !it.startsWith("w:") }.takeLast(15).joinToString("\n"), Tone.BAD)
            Ui.say("  The module didn't compile (see above). Fix it, or rerun with --no-verify to skip this check.", Tone.BAD)
            return null
        }
        val next = (candidates ?: bomStepDowns(plan.bom, plan.appBom, versions()).also { candidates = it }).getOrNull(tries++)
        if (next == null) {
            Ui.say("  No Firebase BOM builds with this project's Kotlin. Update the Kotlin plugin, then sync.", Tone.BAD)
            return null
        }
        file.writeText(setBomVersion(file.readText(), catalog, bom, next))
        bom = next
    }
}

// ---------- the module's own events, in event.md ----------

/** Events the module fires itself (RemoteConfig.kt): (name, fired from, when). */
internal val MODULE_EVENTS = listOf(
    Triple("remote_cfg_load_start", "`RemoteConfig.start()`", "The app started loading its remote settings"),
    Triple("remote_cfg_load_success", "first fetch", "Remote settings loaded and applied"),
    Triple("remote_cfg_load_failed", "first fetch", "Remote settings could not load (offline, or Firebase is not set up); the built-in defaults are used"),
    Triple("remote_cfg_timeout", "`RemoteConfig.awaitFetch()`", "A screen (usually the splash) stopped waiting for remote settings and went on with the defaults; `millis` = how long it waited"),
    Triple("remote_cfg_live_applied", "live update", "Settings changed in the Firebase console were applied while the app was open"),
    Triple("remote_cfg_live_failed", "live update", "A live settings change could not be applied"),
)

/** The ads module's own events, per section (= the class that fires them): (section, file, events). */
internal val ADS_EVENTS: List<Triple<String, String, List<Triple<String, String, String>>>> = listOf(
    Triple("Ads", "/Ads.kt", listOf(
        Triple("ads_disabled", "`Ads.init()`", "AdsConfig.ADS_ENABLED = false: this build shows no ads (the SDK isn't started)"),
        Triple("admob_init", "`Ads.init()`", "The AdMob SDK finished starting"),
    )),
    // interstitial and app-open events carry the screen in front (screenAdEvents); the splash ad is splash_appopen_*
    Triple("SplashAd", "/SplashAd.kt", listOf(
        Triple("splash_offline", "`Ads.splash()`", "No network on the splash: no ad, the app went on"),
    )),
    Triple("ExitAdDialog", "/ExitAdDialog.kt", listOf(
        Triple("exit_dlg_back", "back on the main screen", "User pressed back on the screen with the exit sheet"),
        Triple("exit_dlg_show", "`ExitAdDialog.attach()`", "The exit sheet was shown"),
        Triple("exit_dlg_skip", "`ExitAdDialog.attach()`", "The app closed without the sheet; `reason` = why"),
        Triple("exit_dlg_tap_exit", "the sheet's Exit button", "User tapped Exit on the sheet"),
    )),
    Triple("GDPR", "/GDPRForm.kt", listOf(
        Triple("gdpr_load", "`Ads.init()`", "The consent info started loading"),
        Triple("gdpr_not_required", "consent check", "No consent form needed for this user"),
        Triple("gdpr_form_ready", "consent check", "The consent form loaded"),
        Triple("gdpr_show", "consent / Settings", "A consent form was shown; `form` = consent / privacy_options"),
        Triple("gdpr_dismiss", "the form", "User closed the consent form"),
        Triple("gdpr_error", "update / load / show", "The consent step failed; `stage`, `error`"),
    )),
    Triple("MoreApps", "/MoreApps.kt", listOf(
        Triple("more_apps_load", "`MoreApps.load()`", "The app's own More Apps list started loading"),
        Triple("more_apps_success", "`MoreApps.load()`", "The More Apps list loaded; `count` = how many apps"),
        Triple("more_apps_fail", "`MoreApps.load()`", "The More Apps list could not load; ads fall back to nothing"),
    )),
)

/** The Play Store module's own events, per class: (section, file, events). */
internal val PLAYSTORE_EVENTS: List<Triple<String, String, List<Triple<String, String, String>>>> = listOf(
    Triple("InAppUpdate", "/InAppUpdate.kt", listOf(
        Triple("update_available", "`InAppUpdate.check()`", "Play has a newer version; `type` = flexible / immediate"),
        Triple("update_accepted", "the Play dialog", "User accepted the update"),
        Triple("update_declined", "the Play dialog", "User said no to the update"),
        Triple("update_failed", "the update", "The update failed; `error` = Play's code when there is one"),
        Triple("update_downloaded", "flexible update", "The update finished downloading; the Restart bar shows"),
        Triple("update_installed", "flexible update", "The update was installed"),
    )),
    Triple("InAppReview", "/InAppReview.kt", listOf(
        Triple("review_request", "`InAppReview.request()`", "The app asked Play for the review card"),
        Triple("review_skip", "`InAppReview.request()`", "Not asked this time; `reason` = launches / gap"),
        Triple("review_done", "the review card", "The review flow ended (Play doesn't say whether the card showed)"),
        Triple("review_fail", "`InAppReview.request()`", "Play couldn't start the review flow"),
    )),
)

/** The events make:app's screens fire, per screen: (section, file, events). */
internal val APP_EVENTS: List<Triple<String, String, List<Triple<String, String, String>>>> = listOf(
    Triple("Splash", "/SplashActivity.kt", listOf(
        Triple("splash_on_create", "onCreate", "The splash opened"),
        Triple("splash_on_resume", "onResume", "The splash came to the front"),
        Triple("splash_on_pause", "onPause", "The splash went to the back"),
        Triple("splash_on_destroy", "onDestroy", "The splash closed"),
        Triple("splash_on_backpress", "back", "User pressed back on the splash (ignored)"),
        Triple("splash_to_lang", "after the splash ad", "First launch: the splash went on to the language screen"),
        Triple("splash_to_main", "after the splash ad", "The splash went on to the main screen"),
    )),
    Triple("Language", "/LanguageActivity.kt", listOf(
        Triple("lang_on_create", "onCreate", "The language screen opened; `from` = splash / settings"),
        Triple("lang_on_resume", "onResume", "The language screen came to the front"),
        Triple("lang_on_pause", "onPause", "The language screen went to the back"),
        Triple("lang_on_destroy", "onDestroy", "The language screen closed"),
        Triple("lang_select_click", "a language row", "User picked a language; `lang` = its code"),
        Triple("lang_done_click", "Done", "User confirmed the language; `lang` = its code"),
        Triple("lang_on_backpress", "back", "User pressed back on the language screen"),
        Triple("lang_radar_show", "first launch", "The radar loader covers the screen while the native loads (LanguageConfig.LOADER)"),
        Triple("lang_radar_hide", "ad answered / time up", "The radar loader closed; `timeout` = true when LANG_RADAR_DURATION_MAX ran out"),
    )),
    Triple("Main", "/MainActivity.kt", listOf(
        Triple("main_on_create", "onCreate", "The main screen opened"),
        Triple("main_on_resume", "onResume", "The main screen came to the front"),
        Triple("main_on_pause", "onPause", "The main screen went to the back"),
        Triple("main_on_destroy", "onDestroy", "The main screen closed"),
        Triple("main_settings_click", "toolbar", "User opened Settings"),
    )),
    Triple("Settings", "/SettingsActivity.kt", listOf(
        Triple("settings_on_create", "onCreate", "Settings opened"),
        Triple("settings_on_resume", "onResume", "Settings came to the front"),
        Triple("settings_on_pause", "onPause", "Settings went to the back"),
        Triple("settings_on_destroy", "onDestroy", "Settings closed"),
        Triple("settings_lang_click", "Language row", "User opened the language list"),
        Triple("settings_theme_click", "Theme row", "User opened the theme dialog"),
        Triple("settings_theme_set", "theme dialog", "User picked a theme; `theme` = system / light / dark"),
        Triple("settings_share_click", "Share row", "User tapped Share app"),
        Triple("settings_rate_click", "Rate row", "User tapped Rate us"),
        Triple("settings_privacy_click", "Privacy row", "User opened the privacy policy"),
        Triple("settings_privacy_opt_click", "Privacy options row", "User opened the GDPR privacy options (the row shows only where they apply)"),
    )),
    Triple("Update dialog", "/UpdateDialog.kt", listOf(
        Triple("update_dlg_show", "any screen", "Remote Config updateNow = yes: the force-update dialog showed"),
        Triple("update_dlg_now_click", "Update Now", "User tapped Update Now (opens the Play Store page)"),
    )),
)

/** Adds [sections] to event.md (one section each, its source from [files]) and rebuilds the sheet. The number added, or null. */
internal fun documentEvents(p: Project, sections: List<Triple<String, String, List<Triple<String, String, String>>>>, files: Collection<String>): Int? {
    val doc = eventFile(p)?.takeIf { it.isFile } ?: return null
    var text = doc.readText()
    val have = parseEventDoc(text).values.flatten().map { it.first }.toSet()
    var added = 0
    for ((section, file, events) in sections) {
        val source = files.firstOrNull { it.endsWith(file) }
        for ((name, from, whenText) in events.filter { it.first !in have }) {
            text = addEventRow(text, section, name, from, whenText, source)
            added++
        }
    }
    if (added == 0) return null
    doc.writeText(text)
    syncEventSheet(p)
    return added
}

/** Adds a module's own events to event.md (one section per class) and rebuilds the sheet. The number added, or null. */
internal fun documentModuleEvents(p: Project, plan: AnalyticsModulePlan): Int? {
    val doc = eventFile(p)?.takeIf { it.isFile } ?: return null
    val before = doc.readText()
    // 0.24.1: ads_init is admob_init now
    var text = if (plan.pkg.endsWith(".ads")) renameEventRow(before, "ads_init", "admob_init") else before
    val have = parseEventDoc(text).values.flatten().map { it.first }.toSet()
    val sections = if (plan.pkg.endsWith(".ads")) ADS_EVENTS else listOf(Triple("RemoteConfig", "/RemoteConfig.kt", MODULE_EVENTS))
    var added = 0
    for ((section, file, events) in sections) {
        val source = plan.created.keys.firstOrNull { it.endsWith(file) }
        for ((name, from, whenText) in events.filter { it.first !in have }) {
            text = addEventRow(text, section, name, from, whenText, source)
            added++
        }
    }
    if (added == 0 && text == before) return null
    doc.writeText(text)
    syncEventSheet(p)
    return added
}

// ---------- verify against the app: a dependency may need a newer compileSdk than the app has ----------

/** Puts [to] where `group:name` is pinned: its catalog entry (or the `[versions]` value it refers to), or the coordinate. */
internal fun setLibVersion(text: String, catalog: Boolean, lib: String, from: String, to: String): String {
    if (!catalog) return text.replace("$lib:$from", "$lib:$to")
    val key = libraryKey(text, lib) ?: return text
    val line = Regex("""(?m)^(\s*${Regex.escape(key)}\s*=.*)$""").find(text) ?: return text
    val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line.value)?.groupValues?.get(1)
    return when {
        ref != null && refUses(text, ref) > 1 -> detachVersion(text, key, to)
        ref != null -> text.replace(Regex("""(?m)^(\s*${Regex.escape(ref)}\s*=\s*")${Regex.escape(from)}(")"""), "$1$to$2")
        else -> text.replaceRange(line.range, line.value.replace("\"$from\"", "\"$to\""))
    }
}

/** From an AGP AAR-metadata failure: (the dependency's group, the compileSdk it needs), or null. */
internal fun aarMetadataProblem(out: String): Pair<String, Int>? {
    val m = Regex("""Dependency '([\w.\-]+):[\w.\-]+:[\w.\-]+' requires[\s\S]{0,200}?version (\d+) or later of the\s+Android APIs""").find(out) ?: return null
    return m.groupValues[1] to m.groupValues[2].toInt()
}

/** Versions to try after [current] fails: the newest release of each older minor line (at most 4). */
internal fun minorStepDowns(current: String, versions: List<String>): List<String> {
    fun minor(v: String) = v.split('.').take(2).joinToString(".")
    return versions.filter { compareVersions(it, current) < 0 && minor(it) != minor(current) }
        .groupBy(::minor).values.map { it.first() }.take(4)
}

/** Maven metadata URL of a Google Maven library. */
internal fun googleMavenMetadata(lib: String): String =
    "https://dl.google.com/dl/android/maven2/${lib.substringBefore(':').replace('.', '/')}/${lib.substringAfter(':')}/maven-metadata.xml"

/**
 * Compiles the new module, then checks it against the app (AAR metadata: a library may need a newer compileSdk than the
 * app uses). On that failure, steps the library of that group down, newest older minor first, until the app passes,
 * and says so. True when everything passes.
 */
internal fun verifyAgainstApp(p: Project, plan: AnalyticsModulePlan, versions: (String) -> List<String>): Boolean {
    fun gradle(vararg tasks: String): io.github.ravisorathiya.artisan.core.ProcResult {
        val args = listOf(p.gradlew.absolutePath) + tasks + "-q"
        val cmd = if (io.github.ravisorathiya.artisan.core.Os.isWindows) listOf("cmd", "/c") + args else args
        return io.github.ravisorathiya.artisan.core.Proc.run(*cmd.toTypedArray(), dir = p.root)
    }
    val app = p.appModule?.name ?: return true
    val file = File(p.root, plan.pinFile)
    val catalog = file.name.endsWith(".toml")
    val current = plan.pinned.toMutableMap()
    val tried = mutableMapOf<String, MutableList<String>>()
    repeat(8) {
        Ui.say("  gradlew ${plan.module}:compileDebugKotlin $app:checkDebugAarMetadata...", Tone.DIM)
        val r = gradle("${plan.module}:compileDebugKotlin", "$app:checkDebugAarMetadata")
        if (r.ok) {
            Ui.say("  ${plan.module} compiles and $app accepts its dependencies: OK", Tone.OK)
            return true
        }
        val problem = aarMetadataProblem(r.out)
        val lib = problem?.let { (group, _) -> current.keys.firstOrNull { it.substringBefore(':') == group } }
        if (problem == null || lib == null) {
            Ui.say(r.out.lines().filter { it.isNotBlank() && !it.startsWith("w:") }.takeLast(15).joinToString("\n"), Tone.BAD)
            Ui.say("  Didn't build (see above). Fix it, or rerun with --no-verify.", Tone.BAD)
            return false
        }
        val from = current.getValue(lib)
        val next = minorStepDowns(plan.pinned.getValue(lib), versions(lib)).firstOrNull { it !in tried.getOrPut(lib) { mutableListOf() } && compareVersions(it, from) < 0 }
        if (next == null) {
            Ui.say("  $lib needs compileSdk ${problem.second}; no older version found that fits. Raise compileSdk to ${problem.second}.", Tone.BAD)
            return false
        }
        tried.getValue(lib) += next
        file.writeText(setLibVersion(file.readText(), catalog, lib, from, next))
        current[lib] = next
        Ui.say("  $lib $from needs compileSdk ${problem.second} (the app has less): trying $next", Tone.WARN)
    }
    return false
}
