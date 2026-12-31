package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.io.File

/*
 * check:health: every check in one list, the worst first. It reports; it never fails a build.
 */

/** How much it matters: broken or not ready for a release, worth a look, good to know. */
@Serializable
internal enum class Level { FIX, LOOK, NOTE }

@Serializable
internal data class HealthIssue(
    val level: Level, val area: String, val what: String, val where: String, val fix: String,
    /** The same for the same issue from one run to the next, whatever its counts say. */
    val id: String = "",
    /** What to change, in the app's code (withGuides). */
    val guide: FixGuide? = null,
    /** The same for an AI agent, without its title (withPrompts). */
    val prompt: String = "",
    @Transient val fault: Fault? = null,
)

/** A Kotlin file from this many lines on is hard to work in. */
internal const val GIANT_FILE = 1000

/** What the checks read. Null: the app doesn't have that part. */
internal class HealthInput(
    val config: Map<String, String>? = null,
    val configPath: (String) -> String = { it },
    val configName: (String) -> String = { it },
    val keys: List<KeyInfo>? = null,
    val bindings: List<BindingInfo>? = null,
    /** What the code asks the container for and nobody binds. */
    val unbound: List<ContainerAsk> = emptyList(),
    val placements: List<PlacementInfo>? = null,
    val routes: List<RouteInfo>? = null,
    val screens: List<ScreenInfo> = emptyList(),
    val modules: List<ModuleInfo> = emptyList(),
    val events: List<EventProblem>? = null,
    val strings: List<ModuleStrings> = emptyList(),
    val waiting: List<WaitingStrings> = emptyList(),
    val todos: List<TodoHit> = emptyList(),
    val giants: List<Pair<String, Int>> = emptyList(),
)

private fun some(names: List<String>, max: Int = 4) = names.take(max).joinToString(", ") + if (names.size > max) " and ${names.size - max} more" else ""
private fun count(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

internal fun healthIssues(i: HealthInput): List<HealthIssue> {
    val out = mutableListOf<HealthIssue>()
    fun add(level: Level, area: String, what: String, where: String, fix: String, id: String, fault: Fault) { out += HealthIssue(level, area, what, where, fix, id, fault = fault) }

    i.config?.let(::releaseIssues)?.forEach { (key, fix) ->
        add(Level.FIX, "Release", "${i.configName(key)} isn't ready for a release", i.configPath(key), fix.removePrefix("release: "), "release-${key.substringAfter('.')}", Fault.Switch(key))
    }
    i.keys?.filter { it.needsLive && it.type == "ad unit" }?.takeIf { it.isNotEmpty() }?.let { k ->
        add(Level.FIX, "Ads", "${count(k.size, "ad unit")} with no live id: ${some(k.map { it.key })}", k.first().file + ":" + k.first().line, "fill in live = \"\", or set them in the console", "ads-live-ids", Fault.LiveIds(k))
    }
    i.bindings?.filter { !it.listed }?.groupBy { it.provider }?.forEach { (provider, b) ->
        add(Level.FIX, "Container", "$provider isn't in Providers.kt, so ${some(b.map { it.type })} can't be found at run time", b.first().file, "add $provider(app) to Providers.kt", "container-$provider", Fault.Unlisted(b.first()))
    }
    i.unbound.groupBy { it.type }.forEach { (type, asks) ->
        val first = asks.first()
        add(Level.FIX, "Container", "${some(asks.map { it.by }.distinct())} ${if (asks.map { it.by }.distinct().size == 1) "asks" else "ask"} for $type, and nothing is bound for it: a crash when it opens", "${first.file}:${first.line}",
            "bind it in its module's ServiceProvider: singleton<$type> { ... }", "container-needs-$type", Fault.Unbound(asks))
    }
    i.routes?.filter { it.activity == null }?.forEach { add(Level.FIX, "Routes", "Routes.${it.route} opens nothing", "navigation/routes.kt", "add: Routes.${it.route} opens XActivity::class", "route-${it.route}", Fault.NoActivity(it.route)) }
    i.routes?.filter { it.value == null }?.forEach { add(Level.FIX, "Routes", "${it.route} has a route line but isn't in Routes.kt", "Routes.kt", "add const val ${it.route}", "route-name-${it.route}", Fault.NoName(it.route)) }
    i.modules.flatMap { m -> m.problems.filter { it.startsWith("in a circle") } }.distinct().forEach { add(Level.FIX, "Modules", "Modules $it", "build files", "move the shared code to a module both can use", "circle-" + it.substringAfter(": ").replace(' ', '-'), Fault.Circle(it.substringAfter(": ").split(' '))) }
    i.events?.groupBy { it.kind.substringBefore(" (") }?.forEach { (kind, list) ->
        val broken = kind == "invalid for Firebase" || kind == "too long"
        add(if (broken) Level.FIX else Level.LOOK, "Events", "${count(list.size, "event")} $kind: ${some(list.map { it.name }, 3)}", list.first().where, "artisan check:events", "events-" + kind.replace(' ', '-'), Fault.Events(kind, list))
    }

    i.placements?.filter { it.usedBy.isEmpty() }?.forEach { add(Level.LOOK, "Ads", "The ${it.name} placement is shown nowhere", "${it.file}:${it.line}", "show it with Ads.${it.format}(...), or delete its line", "placement-${it.name}", Fault.Hidden(it)) }
    for (m in i.modules) for (problem in m.problems.filter { !it.startsWith("in a circle") }) {
        add(Level.LOOK, "Modules", "${m.name}: $problem", "its build file", if (problem == "nothing uses it") "depend on it, or remove it" else "open the other feature by route, share code in :domain",
            "module-${m.name}-" + if (problem == "nothing uses it") "unused" else problem.substringAfter(": "), if (problem == "nothing uses it") Fault.Unused(m.name) else Fault.FeatureUse(m.name, problem.substringAfter(": ")))
    }
    i.strings.flatMap { s -> s.per.map { (lang, d) -> Triple(lang, s.module, d.missing.size) } }.filter { it.third > 0 }.groupBy { it.first }.forEach { (lang, l) ->
        add(Level.LOOK, "Languages", "$lang misses ${count(l.sumOf { it.third }, "text")}", some(l.map { it.second }), "artisan check:strings $lang", "language-$lang", Fault.Missing(lang))
    }
    i.waiting.takeIf { it.isNotEmpty() }?.let { w ->
        add(Level.LOOK, "Languages", "${count(w.sumOf { it.keys.size }, "text")} still in English: ${some(w.map { it.lang }.distinct(), 6)}", some(w.map { it.module }.distinct()), "translate the lines marked artisan: translate", "languages-english", Fault.Waiting)
    }
    i.giants.forEach { (file, lines) -> add(Level.LOOK, "Code", "${file.substringAfterLast('/')} has %,d lines".format(lines), file, "split it", "file-$file", Fault.Giant(file)) }
    i.todos.filter { it.kind != "TODO" }.takeIf { it.isNotEmpty() }?.let { t -> add(Level.LOOK, "Code", count(t.size, "FIXME / HACK comment"), "${t.first().file}:${t.first().line}", "artisan list:todo", "comments-fixme", Fault.Comments(t)) }

    if (i.routes != null) i.screens.filter { it.route == null && !it.launcher }.takeIf { it.isNotEmpty() }?.let { s ->
        add(Level.NOTE, "Routes", "${count(s.size, "screen")} without a route: ${some(s.map { it.name })}", "navigation/routes.kt", "only needed when another module opens it", "routes-none", Fault.NoRoute(s))
    }
    i.todos.filter { it.kind == "TODO" }.takeIf { it.isNotEmpty() }?.let { t -> add(Level.NOTE, "Code", count(t.size, "TODO comment"), "${t.first().file}:${t.first().line}", "artisan list:todo", "comments-todo", Fault.Comments(t)) }
    return out.sortedBy { it.level }
}

/** The config file an `Object.NAME` switch is in. */
internal fun configPathOf(p: Project, key: String): String {
    val file = CONFIG_FILES.firstOrNull { it.second == key.substringBefore('.') }?.first
    configDir(p)?.let { d -> file?.let { return p.rel(File(d, it)) } }
    // an app from before the config folder
    return findFirebaseModule(p)?.adsConstant?.parentFile?.parentFile?.let { dir -> listOf(APP_SWITCHES, "DebugConfig.kt").map { File(dir, it) } }?.firstOrNull { it.isFile }?.let { p.rel(it) } ?: APP_SWITCHES
}

/** Reads the app and checks it. A part that can't be read is passed to [failed] and left out. */
internal fun healthInput(p: Project, failed: (String, Throwable) -> Unit = { _, _ -> }): HealthInput {
    fun <T> read(part: String, block: () -> T): T? = runCatching(block).onFailure { failed(part, it) }.getOrNull()
    val fm = read("keys") { findFirebaseModule(p) }
    return HealthInput(
        config = read("config") { projectConfig(p, fm).ifEmpty { null } },
        configPath = { configPathOf(p, it) },
        configName = { switchName(p, it) },
        keys = read("keys") { keyInfos(p) },
        bindings = read("bindings") { bindingInfos(p) },
        unbound = read("bindings") { unboundAsks(p) }.orEmpty(),
        placements = read("placements") { placementInfos(p) },
        routes = read("routes") { projectRoutes(p) },
        screens = read("screens") { screenInfos(p) }.orEmpty(),
        modules = read("modules") { moduleInfos(p) }.orEmpty(),
        events = read("events") { eventFile(p)?.takeIf { it.isFile }?.let { eventProblems(p, it) } },
        strings = read("languages") { moduleStrings(p) }.orEmpty(),
        waiting = read("languages") { waitingStrings(p) }.orEmpty(),
        todos = read("todos") { todoHits(p) }.orEmpty(),
        giants = read("files") { p.codeModules.flatMap(::kotlinFiles).filter { it.lines >= GIANT_FILE }.sortedByDescending { it.lines }.map { p.rel(it.file) to it.lines } }.orEmpty(),
    )
}

/** route:list's rows, or null for an app without routes. */
internal fun projectRoutes(p: Project): List<RouteInfo>? =
    routesFile(p)?.let { r -> routeInfos(r.readText(), routesMapFile(p)?.readText()) { moduleOfClass(p, it) } }

internal fun registerHealth() {
    Registry.add("check:health", "check:health [area|issue]", "Everything to fix in one list: release switches, ad ids, routes, events, languages, modules, big files") { ctx ->
        val failed = linkedMapOf<String, String>()
        val name = ctx.args.joinToString(" ")
        val input = healthInput(ctx.project) { part, e -> failed[part] = e.message ?: e.javaClass.simpleName }
        val issues = issuesNamed(healthIssues(input), name)
        val tone = mapOf(Level.FIX to Tone.BAD, Level.LOOK to Tone.WARN, Level.NOTE to Tone.DIM)
        Ui.table(
            "Health", listOf("Level", "Area", "What", "Where", "Fix"),
            issues.map { i -> Row(listOf(i.level.name.lowercase(), i.area, i.what, i.where, i.fix), colors = listOf(tone[i.level], null, null, Tone.DIM, null)) },
            empty = "nothing to fix",
        )
        failed.forEach { (part, why) -> Ui.say("  Couldn't read the $part: $why", Tone.WARN) }
        val fix = issues.count { it.level == Level.FIX }
        Ui.say("$fix to fix, ${issues.count { it.level == Level.LOOK }} to look at. How to fix each one, in your code: artisan app:dashboard. For your AI agent: artisan prompt ${name.ifEmpty { "all" }}", if (fix > 0) Tone.WARN else Tone.OK)
    }
}
