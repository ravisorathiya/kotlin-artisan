package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File

/*
 * What's in this app: list:screens (every Activity and what it's made of) and list:modules (who uses whom).
 */

// ---------- list:screens ----------

@Serializable
internal data class ScreenInfo(
    val name: String, val module: String, val route: String?,
    /** activity_main, "Compose", or null when the code doesn't say. */
    val layout: String?, val viewModel: String?,
    /** Its own events (the ads module's per-screen ones left out). */
    val events: List<String>,
    /** Placements it shows, and `inter: <place>` for each interstitial. */
    val ads: List<String>,
    /** Screens its code opens, by route or by Intent. */
    val opens: List<String>,
    val pipes: List<String>,
    val launcher: Boolean, val exported: Boolean, val file: String, val lines: Int,
)

/** One `<activity>` of a manifest. */
internal class ManifestActivity(val fqn: String, val launcher: Boolean, val exported: Boolean)

/** The activities of [manifest]; [namespace] completes `.feature.MainActivity`. */
internal fun manifestActivities(manifest: String, namespace: String): List<ManifestActivity> {
    val xml = manifest.replace(Regex("""<!--[\s\S]*?-->"""), "")
    return Regex("""<activity\b(?:[^>]*/>|[\s\S]*?</activity>)""").findAll(xml).mapNotNull { m ->
        val name = Regex("""android:name\s*=\s*"([^"]+)"""").find(m.value)?.groupValues?.get(1) ?: return@mapNotNull null
        val fqn = when { name.startsWith(".") -> namespace + name; '.' in name -> name; else -> "$namespace.$name" }
        ManifestActivity(fqn, "android.intent.category.LAUNCHER" in m.value, Regex("""android:exported\s*=\s*"true"""").containsMatchIn(m.value))
    }.toList()
}

/** What one Activity's code says about itself. Pass code without comments. */
internal class ScreenCode(code: String) {
    private val body = code.lines().filterNot { it.startsWith("import ") }.joinToString("\n")
    val viewModel: String? = Regex("""\b([A-Z]\w*ViewModel)\b""").findAll(body).map { it.groupValues[1] }.firstOrNull { it != "BaseViewModel" && it != "BaseAndroidViewModel" && it != "AndroidViewModel" }
    val layout: String? =
        Regex("""\b(Activity\w+)Binding\s*\.\s*inflate""").find(body)?.let { snakeCase(it.groupValues[1]) }
            ?: Regex("""setContentView\(\s*R\.layout\.(\w+)""").find(body)?.groupValues?.get(1)
            ?: Regex("""\b(\w+)Binding\s*\.\s*inflate\(\s*layoutInflater\s*\)""").find(body)?.let { snakeCase(it.groupValues[1]) }
            ?: "Compose".takeIf { Regex("""\bsetContent\s*(\{|\()""").containsMatchIn(body) }
    val routes: List<String> = Regex("""\bRoutes\.(\w+)""").findAll(body).map { it.groupValues[1] }.distinct().toList()
    /** `XActivity::class`, `XActivity.intent(...)`, `start<XActivity>()`. */
    val intents: List<String> = Regex("""\b(\w+Activity)::class|\b([A-Z]\w*Activity)\.\w+\(|<(\w+Activity)>""").findAll(body)
        .map { m -> m.groupValues.drop(1).first { it.isNotEmpty() } }.filter { it != "BaseActivity" }.distinct().toList()
    val placements: Set<String> = placementUses(body)
    val inters: List<String> = Regex("""\bAds\.inter\(\s*\w+\s*,\s*"([^"]+)"""").findAll(body).map { "inter: ${it.groupValues[1]}" }.distinct().toList() +
        listOfNotNull("splash".takeIf { Regex("""\bAds\.splash\s*\(""").containsMatchIn(body) })
}

/** Every Activity in the modules' manifests that has its source in this project. */
internal fun screenInfos(p: Project): List<ScreenInfo> {
    val sources = p.modules.associateWith { m -> sourceFiles(m, listOf(glob("*.kt"), glob("*.java"))) }
    fun source(fqn: String): Pair<Module, File>? {
        val path = "/" + fqn.replace('.', '/')
        for ((m, files) in sources) files.firstOrNull { it.invariantSeparatorsPath.substringBeforeLast('.').endsWith(path) }?.let { return m to it }
        return null
    }
    val routes = routesFile(p)?.let { r -> routeInfos(r.readText(), routesMapFile(p)?.readText()) }.orEmpty()
    val routeOf = routes.filter { it.activity != null }.associate { it.activity!! to it.route }
    val screenOf = routes.filter { it.activity != null }.associate { it.route to it.activity!! }
    val events = firebaseEvents(p).orEmpty()
    val adEvents = projectAdScreens(p).associate { (cls, screen, _) -> cls to screenAdEvents(screen).map { it.first }.toSet() }
    val pipes = runCatching { pipeInfos(p) }.getOrDefault(emptyList())

    return p.modules.flatMap { m ->
        val manifest = File(m.dir, "src/main/AndroidManifest.xml").takeIf { it.isFile }?.readText() ?: return@flatMap emptyList()
        manifestActivities(manifest, m.buildFile?.readText()?.let { Gradle.namespace(it) }.orEmpty())
    }.distinctBy { it.fqn }.mapNotNull { a ->
        val (module, file) = source(a.fqn) ?: return@mapNotNull null
        val name = a.fqn.substringAfterLast('.')
        val text = file.readText()
        val code = ScreenCode(withoutComments(text))
        ScreenInfo(
            name = name, module = module.name, route = routeOf[name], layout = code.layout, viewModel = code.viewModel,
            events = events[name].orEmpty().filter { it !in adEvents[name].orEmpty() },
            ads = code.placements.sorted() + code.inters,
            opens = (code.routes.map { screenOf[it] ?: "Routes.$it" } + code.intents).filter { it != name }.distinct(),
            pipes = pipes.filter { name in it.usedBy }.map { it.name },
            launcher = a.launcher, exported = a.exported, file = p.rel(file), lines = text.lines().size,
        )
    }.sortedWith(compareBy({ !it.launcher }, { it.name }))
}

// ---------- list:modules ----------

@Serializable
internal data class ModuleInfo(
    val name: String,
    /** app, core/foundation, feature, ... : the folders above it. */
    val layer: String,
    val uses: List<String>, val usedBy: List<String>, val files: Int, val lines: Int, val problems: List<String>,
)

/** The modules a build file depends on (tests left out): `project(":x")`, `project(path: ':x')`, `projects.core.x`. */
internal fun moduleDependencies(build: String, modules: Collection<String>): List<String> {
    val code = withoutComments(build)
    val found = Regex("""\b(\w+)\s*\(?\s*project\(\s*(?:path\s*[:=]\s*)?["'](:?[\w.\-:]+)["']""").findAll(code)
        .map { it.groupValues[1] to it.groupValues[2].let { n -> if (n.startsWith(":")) n else ":$n" } }
    // Gradle's typed accessors: :core:my-lib is projects.core.myLib
    val accessors = modules.associateBy { m -> m.trim(':').split(':').joinToString(".") { part -> part.replace(Regex("""[-_.](\w)""")) { it.groupValues[1].uppercase() } } }
    val typed = Regex("""\b(\w+)\s*\(?\s*projects\.([\w.]+)""").findAll(code).mapNotNull { m -> accessors[m.groupValues[2]]?.let { m.groupValues[1] to it } }
    return (found + typed)
        .filter { (how, to) -> to in modules && (how == "api" || how == "compileOnly" || how.lowercase().endsWith("implementation")) && !how.startsWith("test") && !how.startsWith("androidTest") }
        .map { it.second }.distinct().toList()
}

/** `:core:foundation:theme` -> core/foundation, `:feature:editor:data` -> feature/editor, `:app` -> app. */
internal fun moduleLayer(name: String): String = name.trim(':').split(':').let { if (it.size == 1) it[0] else it.dropLast(1).joinToString("/") }

/** The groups of modules that depend on each other in a circle. */
internal fun moduleCycles(uses: Map<String, List<String>>): List<List<String>> {
    fun reach(from: String): Set<String> {
        val seen = linkedSetOf<String>()
        val todo = ArrayDeque(uses[from].orEmpty())
        while (todo.isNotEmpty()) todo.removeFirst().let { if (seen.add(it)) todo += uses[it].orEmpty() }
        return seen
    }
    val all = uses.keys.associateWith(::reach)
    return uses.keys.filter { it in all.getValue(it) }.map { m -> uses.keys.filter { it == m || (it in all.getValue(m) && m in all.getValue(it)) }.sorted() }.distinct()
}

internal fun moduleInfos(p: Project): List<ModuleInfo> {
    val names = p.modules.map { it.name }.toSet()
    val builds = p.modules.associate { it.name to it.buildFile?.readText().orEmpty() }
    val uses = builds.mapValues { (name, text) -> moduleDependencies(text, names).filter { it != name } }
    // :core:platform:testing: only the tests use it, and that is its job
    val forTests = builds.values.flatMap { Regex("""test(?:Fixtures)?Implementation\s*\(?\s*project\s*\(\s*(?:path\s*[:=]\s*)?["']([^"']+)""").findAll(it).map { m -> m.groupValues[1] } }.toSet()
    val cycles = moduleCycles(uses)
    return p.modules.map { m ->
        val usedBy = uses.filterValues { m.name in it }.keys.toList()
        val feature = m.name.takeIf { it.startsWith(":feature:") }?.split(':')?.get(2)
        val problems = buildList {
            cycles.firstOrNull { m.name in it }?.let { add("in a circle: ${it.joinToString(" ")}") }
            uses.getValue(m.name).filter { feature != null && it.startsWith(":feature:") && it.split(':')[2] != feature }.forEach { add("a feature that uses another feature: $it") }
            if (usedBy.isEmpty() && m.name != ":ai" && m != p.appModule && m.name !in forTests && !Gradle.isApplication(builds.getValue(m.name))) add("nothing uses it")
        }
        val kt = kotlinFiles(m)
        ModuleInfo(m.name, moduleLayer(m.name), uses.getValue(m.name), usedBy, kt.size, kt.sumOf { it.lines }, problems)
    }
}

// ---------- the commands ----------

internal fun registerScreens() {
    Registry.add("list:screens", "list:screens", "Every screen: its module, route, layout, ViewModel, events, ads, and the screens it opens") { ctx ->
        val rows = screenInfos(ctx.project)
        fun words(list: List<String>) = list.joinToString(", ").ifEmpty { "-" }
        Ui.table(
            "Screens", listOf("Screen", "Module", "Route", "Layout", "ViewModel", "Events", "Ads", "Opens", "Lines"),
            rows.map { s ->
                Row(
                    listOf(s.name + if (s.launcher) " (start)" else "", s.module, s.route ?: "-", s.layout ?: "-", s.viewModel ?: "-", "${s.events.size}", words(s.ads), words(s.opens), "${s.lines}"),
                    colors = listOf(Tone.OK, Tone.DIM, null, null, null, null, null, null, Tone.DIM),
                )
            },
            right = setOf(5, 8), empty = "No Activity of this project in its manifests.",
        )
        Ui.say("${rows.size} screens. The same as a page: artisan app:dashboard. A new one: artisan make:screen <name>", Tone.DIM)
    }

    Registry.add("list:modules", "list:modules", "Every module: what it uses, what uses it, its size; circles and unused ones flagged") { ctx ->
        val rows = moduleInfos(ctx.project)
        fun words(list: List<String>) = list.joinToString(" ").ifEmpty { "-" }
        Ui.table(
            "Modules", listOf("Module", "Uses", "Used by", "Files", "Lines", "Note"),
            rows.map { m ->
                Row(
                    listOf(m.name, words(m.uses), words(m.usedBy), "${m.files}", "%,d".format(m.lines), m.problems.joinToString("; ")),
                    colors = listOf(Tone.OK, null, Tone.DIM, null, null, Tone.WARN),
                )
            },
            right = setOf(3, 4),
        )
        val bad = rows.count { it.problems.isNotEmpty() }
        Ui.say("${rows.size} modules${if (bad > 0) ", $bad to look at" else ""}. Read from the build files; a dependency a convention plugin adds isn't seen.", if (bad > 0) Tone.WARN else Tone.DIM)
    }
}
