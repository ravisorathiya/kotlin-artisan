package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File

/*
 * How to fix a health issue, in the app's own code: the file, the line, the old text and the new one. It only reads.
 * Two rules: a change is shown only where the exact line was found, and a value only the developer knows is a
 * placeholder (CodeLine.fill), never a guess.
 */

/** What an issue is about: [guideFor] finds the lines to change from it. */
internal sealed interface Fault {
    class Switch(val key: String) : Fault
    class LiveIds(val keys: List<KeyInfo>) : Fault
    class Unlisted(val binding: BindingInfo) : Fault
    class Unbound(val asks: List<ContainerAsk>) : Fault
    class NoActivity(val route: String) : Fault
    class NoName(val route: String) : Fault
    class Circle(val modules: List<String>) : Fault
    class FeatureUse(val module: String, val other: String) : Fault
    class Unused(val module: String) : Fault
    class Events(val kind: String, val list: List<EventProblem>) : Fault
    class Hidden(val placement: PlacementInfo) : Fault
    class Missing(val lang: String) : Fault
    object Waiting : Fault
    class Giant(val file: String) : Fault
    class Comments(val list: List<TodoHit>) : Fault
    class NoRoute(val screens: List<ScreenInfo>) : Fault
}

/** SAME: around it. OUT / IN: the old line and the new one. MARK: look here. GAP: lines left out. */
@Serializable
internal enum class Kind { SAME, OUT, IN, MARK, GAP }

/** A line of code. [fill]: the part of it the developer types in. [note]: said beside it, not part of the code. */
@Serializable
internal data class CodeLine(val kind: Kind, val n: Int? = null, val text: String = "", val fill: String = "", val note: String = "")

/** One place to change. [or]: another way, instead of the step before. [more]: what didn't fit. */
@Serializable
internal data class FixStep(
    val title: String, val file: String = "", val line: Int = 0, val code: List<CodeLine> = emptyList(),
    val note: String = "", val command: String = "", val more: String = "", val or: Boolean = false,
)

@Serializable
internal data class FixGuide(val why: String, val steps: List<FixStep>, val check: String = "check:health")

// ---------- code windows ----------

/** The most lines a step shows. */
internal const val FIX_LINES = 40
/** Lines of the file shown above and below a change. */
private const val AROUND = 5

/** A string after a word like password never gets on the page, not even as a line around a change. */
private val SECRET = Regex("""(?i)((?:password|secret|token|api_?key)\w*\b[^"'\n]*)(["'])[^"'\n]+\2""")
private fun shown(line: String) = SECRET.replace(line, "$1$2•••$2").take(300)

/** One change: the lines [out] go, [put] come in their place, or after line [after] when nothing goes. Lines count from 1. */
private class CodeEdit(val out: IntRange? = null, val put: List<CodeLine> = emptyList(), val after: Int = 0, val mark: Boolean = false, val note: String = "", val above: Int = AROUND, val below: Int = AROUND) {
    val first get() = out?.first ?: after
    val last get() = out?.last ?: after
}

private fun put(text: String, fill: String = "") = CodeLine(Kind.IN, text = text, fill = fill)

/** [lines] around the [changes], with a gap where something is left out. */
private fun window(lines: List<String>, changes: List<CodeEdit>): List<CodeLine> {
    val sorted = changes.sortedBy { it.first }
    val show = sortedSetOf<Int>()
    for (c in sorted) {
        val top = if (c.out == null) c.after - c.above + 1 else c.first - c.above
        for (n in top..c.last + c.below) if (n in 1..lines.size) show += n
    }
    val out = mutableListOf<CodeLine>()
    sorted.filter { it.out == null && it.after == 0 }.forEach { out += it.put }
    var before = 0
    for (n in show) {
        if (before != 0 && n > before + 1) out += CodeLine(Kind.GAP)
        val c = sorted.firstOrNull { it.out != null && n in it.out }
        out += CodeLine(if (c == null) Kind.SAME else if (c.mark) Kind.MARK else Kind.OUT, n, shown(lines[n - 1]), note = c?.note.orEmpty().takeIf { n == c?.first }.orEmpty())
        // a line that takes the old one's place has its number
        if (c != null && n == c.last) out += c.put.mapIndexed { i, l -> if (i < c.last - c.first + 1) l.copy(n = c.first + i) else l }
        sorted.filter { it.out == null && it.after == n }.forEach { out += it.put }
        before = n
    }
    return out
}

/** A step for [changes] in [f], or one without code when there are none. */
private fun step(p: Project, title: String, f: File?, changes: List<CodeEdit>, note: String = "", or: Boolean = false, more: String = ""): FixStep {
    if (f == null || !f.isFile) return FixStep(title, note = note, or = or, more = more)
    if (changes.isEmpty()) return FixStep(title, p.rel(f), note = note, or = or, more = more)
    return FixStep(title, p.rel(f), changes.minOf { it.first }.coerceAtLeast(1), window(f.readLines(), changes), note, more = more, or = or)
}

private fun indentOf(line: String) = line.takeWhile { it == ' ' || it == '\t' }
private fun more(all: Int, shown: Int, what: String) = if (all > shown) "and ${all - shown} more $what" else ""

/** Where a new line goes: right before the line with [marker], else right after the last line [like] matches. (after, indent) */
private fun placeFor(lines: List<String>, marker: String, like: Regex): Pair<Int, String>? {
    lines.indexOfFirst { marker in it }.takeIf { it >= 0 }?.let { return it to indentOf(lines[it]) }
    return lines.indexOfLast { like.containsMatchIn(it) }.takeIf { it >= 0 }?.let { it + 1 to indentOf(lines[it]) }
}

/** The change that adds `import [fqn]`, or null when the file has it or is in the same package. */
private fun importChange(lines: List<String>, fqn: String): CodeEdit? {
    val pkg = lines.firstNotNullOfOrNull { Regex("""^package\s+([\w.]+)""").find(it)?.groupValues?.get(1) }
    if ('.' !in fqn || pkg == fqn.substringBeforeLast('.') || lines.any { it.trim() == "import $fqn" }) return null
    val last = lines.indexOfLast { it.startsWith("import ") }.takeIf { it >= 0 } ?: lines.indexOfFirst { it.startsWith("package ") }
    return CodeEdit(put = listOf(put("import $fqn")), after = last + 1, above = 1, below = 0)
}

/** The class a file declares, with its package. */
private fun fqnOf(f: File): String {
    val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(f.readText())?.groupValues?.get(1)
    return listOfNotNull(pkg, f.nameWithoutExtension).joinToString(".")
}

// ---------- modules ----------

/** The lines of [module]'s build file that depend on [other]. */
private fun dependencyLines(p: Project, module: String, other: String): Pair<File, List<Int>>? {
    val f = p.modules.firstOrNull { it.name == module }?.buildFile ?: return null
    val names = p.modules.map { it.name }
    return f to withoutComments(f.readText()).lines().mapIndexedNotNull { i, l -> (i + 1).takeIf { other in moduleDependencies(l, names) } }
}

private fun dependsOn(build: File, module: String) = if (build.name.endsWith(".kts")) "implementation(project(\"$module\"))" else "implementation project('$module')"

/** The change that makes [build] depend on [module], or null without a dependencies block. */
private fun dependencyChange(build: File, module: String): CodeEdit? {
    val lines = build.readLines()
    val at = lines.indexOfFirst { Regex("""^\s*dependencies\s*\{\s*$""").containsMatchIn(it) }.takeIf { it >= 0 } ?: return null
    val indent = lines.drop(at + 1).firstOrNull { it.isNotBlank() && it.trim() != "}" }?.let(::indentOf) ?: "    "
    return CodeEdit(put = listOf(put(indent + dependsOn(build, module))), after = at + 1)
}

/** Whether [from] reaches [to] through the modules it uses. */
private fun reaches(modules: List<ModuleInfo>, from: String, to: String): Boolean {
    val uses = modules.associate { it.name to it.uses }
    val seen = mutableSetOf(from)
    val todo = ArrayDeque(listOf(from))
    while (todo.isNotEmpty()) uses[todo.removeFirst()].orEmpty().forEach { if (seen.add(it)) todo += it }
    return to in seen
}

// ---------- the guides ----------

private val SWITCH_WHY = mapOf(
    "AppConfig.EVENT_BOX" to "Your users would see the testers' event box floating over every screen.",
    "AppConfig.LIVE_ADS" to "The release would show Google's test ads. They earn nothing.",
    "AdsConfig.APP_ID_LIVE" to "Without your own AdMob app id, the ads in a release aren't yours.",
    "AdsConfig.ADS_ENABLED" to "The release would show no ads at all.",
    "FirebaseConfig.REMOTE_AUDIT_IN_RELEASE" to "The release would print every Remote Config key and value in logcat, where anyone with a cable can read them.",
)
private const val APP_ID_SHAPE = "ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX"
private const val UNIT_ID_SHAPE = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"

/** The name [key] (`AppConfig.EVENT_BOX`) has in the app: an older one keeps it in AppSwitches.kt as ENABLE_EVENT_BOX. */
internal fun switchName(p: Project, key: String): String =
    if (configDir(p) != null) key else SWITCH_RENAMES.entries.firstOrNull { "${it.value.first}.${it.value.second}" == key }?.key ?: key

private fun switchGuide(p: Project, key: String): FixGuide {
    val f = File(p.root, configPathOf(p, key)).takeIf { it.isFile }
    val name = switchName(p, key).substringAfter('.')
    val lines = f?.readLines().orEmpty()
    val decl = Regex("""^(\s*(?:\w+\s+)*val\s+$name\b[^=]*=\s*)(true|false|"")(?=\s*(?://.*)?$)""")
    val at = lines.indexOfFirst { decl.containsMatchIn(it) }
    val live = key == "AdsConfig.APP_ID_LIVE"
    val value = if (live) "\"$APP_ID_SHAPE\"" else if (key == "AppConfig.LIVE_ADS" || key == "AdsConfig.ADS_ENABLED") "true" else "false"
    val note = if (live) "Yours is in AdMob: Apps, your app, App settings. It has a ~ in the middle; an ad unit id has a /." else ""
    if (at < 0) {
        // it follows another switch (= AppConfig.EVENT_BOX) or is worked out: show it, the change is the developer's
        val seen = lines.indexOfFirst { Regex("""\bval\s+$name\b""").containsMatchIn(it) }
        return FixGuide(SWITCH_WHY.getValue(key), listOf(step(p, "$name has to come out as $value", f, if (seen < 0) emptyList() else listOf(CodeEdit(seen + 1..seen + 1, mark = true)), note.ifEmpty { "Its value comes from somewhere else. Change it there." })))
    }
    val new = decl.replace(lines[at]) { it.groupValues[1] + value }
    val title = if (live) "Put in your AdMob app id" else "Set $name to $value"
    return FixGuide(SWITCH_WHY.getValue(key), listOf(step(p, title, f, listOf(CodeEdit(at + 1..at + 1, listOf(put(new, if (live) APP_ID_SHAPE else "")))), note)))
}

private fun liveIdsGuide(p: Project, keys: List<KeyInfo>): FixGuide {
    val steps = keys.groupBy { it.file }.map { (path, list) ->
        val f = File(p.root, path)
        val lines = f.takeIf { it.isFile }?.readLines().orEmpty()
        val changes = list.mapNotNull { k ->
            // from the key's own line to where the next one starts
            val end = (k.line until lines.size).firstOrNull { Regex("""\bby\s+remote\w+\s*\(""").containsMatchIn(lines[it]) } ?: lines.size
            val named = (k.line - 1 until end).firstOrNull { Regex("""\blive\s*=\s*""""").containsMatchIn(lines[it]) }
            val at = named ?: (k.line - 1).takeIf { it in lines.indices && Regex(""",\s*""\s*\)""").containsMatchIn(lines[it]) } ?: return@mapNotNull null
            val new = if (named != null) lines[at].replace(Regex("""(\blive\s*=\s*)"""""), "$1\"$UNIT_ID_SHAPE\"") else lines[at].replace(Regex("""(,\s*)""(\s*\))"""), "$1\"$UNIT_ID_SHAPE\"$2")
            CodeEdit(at + 1..at + 1, listOf(put(new, UNIT_ID_SHAPE)), above = (at + 1 - k.line).coerceIn(0, 4), below = 0)
        }
        // one ad unit is one thing to do: more of them fit than lines of a long list
        val some = changes.take(FIX_LINES)
        step(p, if (list.size == 1) "Put in the live id" else "Put in the ${list.size} live ids", f, some,
            "Each is in AdMob: Apps, your app, Ad units. It has a / in the middle.", more = more(changes.size, some.size, "in this file"))
    }
    return FixGuide(
        "In a release these places show no ad, so they earn nothing.",
        steps + FixStep("Set them in the Remote Config console", or = true, note = "A parameter with the same name, like ${keys.first().key}, wins over the code, without a release. Health reads only the code, so the issue stays on this list."),
    )
}

private fun unlistedGuide(p: Project, input: HealthInput, b: BindingInfo): FixGuide {
    val why = "The container never hears of it. The first screen that asks for one of its types crashes."
    val f = providersFile(p) ?: return FixGuide(why, listOf(FixStep("Add ${b.provider} to Providers.kt")))
    val own = File(p.root, b.file)
    val lines = f.readLines()
    // the class says what it takes: X(context) or nothing
    val takes = Regex("""\bclass\s+${b.provider}\s*\(\s*([^)]*)\)""").find(withoutComments(own.readText()))?.groupValues?.get(1)?.isNotBlank() == true
    val call = b.provider + if (takes) "(app)" else "()"
    val off = lines.indexOfFirst { Regex("""^\s*//+\s*${b.provider}\s*\(""").containsMatchIn(it) }
    val change = if (off >= 0) CodeEdit(off + 1..off + 1, listOf(put(lines[off].replace(Regex("""//+\s*"""), ""))))
    else placeFor(lines, PROVIDER_MARKER, Regex("""^\s*\w+ServiceProvider\s*\("""))?.let { (after, indent) -> CodeEdit(put = listOf(put("$indent$call,")), after = after) }
    val steps = mutableListOf(step(p, "Add it to the list", f, listOfNotNull(change?.let { importChange(lines, fqnOf(own).substringBeforeLast('.', "").let { pkg -> if (pkg.isEmpty()) b.provider else "$pkg.${b.provider}" }) }, change)))
    val app = p.appModule
    if (app != null && !reaches(input.modules, app.name, b.module)) app.buildFile?.let { build ->
        steps.add(0, step(p, "Let ${app.name} see ${b.module}", build, listOfNotNull(dependencyChange(build, b.module))))
    }
    return FixGuide(why, steps)
}

/** Where it is asked for, and the line to add in the provider of the module that makes it. */
private fun unboundGuide(p: Project, input: HealthInput, asks: List<ContainerAsk>): FixGuide {
    val type = asks.first().type
    val code = appCode(p)
    // the class that is one: `class XImpl(...) : X`, or X itself when it's a class
    val made = Regex("""(?m)^\s*(?:(?:internal|private|public|open)\s+)?class\s+(\w+)\s*(?:\(([^)]*)\))?\s*:[^{\n]*\b${Regex.escape(type)}\b""")
    val itself = Regex("""(?m)^\s*(?:(?:internal|public|open)\s+)?class\s+(${Regex.escape(type)})\b\s*(?:\(([^)]*)\))?""")
    val maker = listOf(made, itself).firstNotNullOfOrNull { r -> code.mapNotNull { (f, t) -> r.find(t)?.let { f to it } }.singleOrNull() }
    val steps = mutableListOf<FixStep>()
    asks.first().let { a -> steps += step(p, "${a.by} asks for it here", File(p.root, a.file), listOf(CodeEdit(a.line..a.line, mark = true, note = "needs a $type"))) }
    val call = maker?.second?.let { m -> m.groupValues[1] + topLevelParts(m.groupValues[2]).joinToString(", ", "(", ")") { if (plainType(it.substringAfter(':').substringBefore('=')) == "Context") "app" else "get()" } }
    val line = "singleton<$type> { ${call ?: "TODO()"} }"
    val module = maker?.first?.let { f -> p.codeModules.filter { f.startsWith(it.dir) }.maxByOrNull { it.dir.path.length } }
    val provider = code.map { it.first }.filter { it.name.endsWith("ServiceProvider.kt") && (module == null || it.startsWith(module.dir)) }.singleOrNull()
    val place = provider?.readLines()?.let { lines -> lines to lines.indexOfFirst { Regex("""\bfun\s+register\s*\(\s*\)\s*\{\s*$""").containsMatchIn(it) } }?.takeIf { it.second >= 0 }
    steps += if (place != null) step(p, "Bind it", provider, listOfNotNull(
        maker?.let { importChange(place.first, fqnOf(it.first).substringBeforeLast('.', "") + "." + it.second.groupValues[1]) },
        CodeEdit(put = listOf(put(indentOf(place.first[place.second]) + "    " + line, if (call == null) "TODO()" else "")), after = place.second + 1),
    ), note = if (call == null) "No class here is a $type yet: write it, then make it in this line." else "")
    else FixStep("Bind it in the ServiceProvider of ${module?.name ?: "the module that makes it"}", code = listOf(put(line, if (call == null) "TODO()" else "")), note = "And list that provider in Providers.kt.")
    return FixGuide("Container.get() has nothing to give, so the app crashes when this opens. The tests don't see it: they pass a fake.", steps, "check:health container")
}

private val OPENS = Regex("""^\s*(Routes\.\w+\s+opens\b|route\(\s*Routes\.)""")
private val ROUTE_NAME = Regex("""\bconst\s+val\s+\w+\s*=\s*"""")

/** EDITOR for EditorActivity: the screen a route's name points at. */
private fun screenOf(screens: List<ScreenInfo>, route: String) = screens.singleOrNull { it.name.removeSuffix("Activity").replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").uppercase() == route }

private fun opensStep(p: Project, route: String, screen: ScreenInfo?, title: String): FixStep {
    val f = routesMapFile(p)
    val lines = f?.readLines().orEmpty()
    val cls = screen?.name ?: "YourActivity"
    val line = if (isRouteMap(lines.joinToString("\n"))) "Routes.$route opens $cls::class" else "route(Routes.$route, $cls::class.java)"
    val change = placeFor(lines, ROUTE_MARKER, OPENS)?.let { (after, indent) -> CodeEdit(put = listOf(put(indent + line, if (screen == null) cls else "")), after = after) }
    val import = if (screen != null && change != null) importChange(lines, fqnOf(File(p.root, screen.file))) else null
    return step(p, title, f, listOfNotNull(import, change), if (screen == null) "Put in your Activity, and its import." else "")
}

private fun nameStep(p: Project, route: String, title: String): FixStep {
    val f = routesFile(p)
    val change = f?.readLines()?.let { placeFor(it, ROUTE_MARKER, ROUTE_NAME) }?.let { (after, indent) -> CodeEdit(put = listOf(put("${indent}const val $route = \"${route.lowercase()}\"")), after = after) }
    return step(p, title, f, listOfNotNull(change))
}

private fun noActivityGuide(p: Project, input: HealthInput, route: String): FixGuide {
    val names = routesFile(p)
    val at = names?.readLines()?.indexOfFirst { Regex("""\bconst\s+val\s+$route\b""").containsMatchIn(it) } ?: -1
    return FixGuide("open(Routes.$route) goes nowhere: the name is there, the screen isn't.", listOfNotNull(
        opensStep(p, route, screenOf(input.screens, route), "Say which screen it opens"),
        if (at < 0) null else step(p, "Delete the name", names, listOf(CodeEdit(at + 1..at + 1)), "Only when no code calls open(Routes.$route) any more.", or = true),
    ))
}

private fun circleGuide(p: Project, input: HealthInput, circle: List<String>): FixGuide {
    val steps = circle.flatMap { m -> input.modules.first { it.name == m }.uses.filter { it in circle }.map { m to it } }.map { (m, other) ->
        val (f, at) = dependencyLines(p, m, other) ?: (null to emptyList())
        step(p, "$m uses $other", f, at.map { CodeEdit(it..it, mark = true) })
    }
    val home = listOf(":domain", ":core:foundation:common").firstOrNull { d -> input.modules.any { it.name == d } && d !in circle }
    return FixGuide("Gradle can't build modules that need each other. One of these lines has to go.", steps + FixStep("Move what both need to one place",
        note = "Find the classes one module takes from the other. Move them to ${home ?: "a module both can use"}, let both depend on that, then delete one of the lines above."))
}

private fun featureUseGuide(p: Project, input: HealthInput, module: String, other: String): FixGuide {
    val (f, at) = dependencyLines(p, module, other) ?: (null to emptyList())
    val route = input.routes?.firstOrNull { r -> r.module == other && r.value != null }?.route
    val open = if (route == null) FixStep("Open its screen by route", note = "Give the screen a route, then open(Routes.X) works from any module, without the dependency.")
    else FixStep("Open its screen by route", code = listOf(CodeLine(Kind.IN, text = "open(Routes.$route)")), note = "In place of an Intent to the other feature's Activity. It works from any module, without the dependency.")
    val shared = FixStep("Move what they share", note = "A model or a repository both features need belongs in ${if (input.modules.any { it.name == ":domain" }) ":domain" else "a module below both"}, not in one of them.")
    return FixGuide("Features that know each other can't be changed, built or removed on their own.", listOf(open, shared, step(p, "Then delete the dependency", f, at.map { CodeEdit(it..it) })))
}

private fun unusedGuide(p: Project, module: String): FixGuide {
    val build = p.appModule?.buildFile
    val use = step(p, "Use it", build, listOfNotNull(build?.let { dependencyChange(it, module) }), "In ${p.appModule?.name ?: "the app"}, or in the module that needs it.")
    val f = p.settingsFile
    val lines = f.readLines()
    val name = Regex("""["']${Regex.escape(module)}["']""")
    val changes = lines.mapIndexedNotNull { i, l ->
        if (!name.containsMatchIn(l) || l.trimStart().startsWith("//")) return@mapIndexedNotNull null
        // alone on its line it goes; next to others only its name does
        val rest = l.replace(Regex("""${name.pattern}\s*,\s*"""), "").let { if (it == l) l.replace(Regex(""",?\s*${name.pattern}"""), "") else it }
        CodeEdit(i + 1..i + 1, if (Regex("""["']:""").containsMatchIn(rest)) listOf(put(rest)) else emptyList())
    }
    return FixGuide("It's built and kept up to date, but no code of it reaches the app.",
        listOf(use, step(p, "Remove it", f, changes, "Then delete its folder: ${p.modules.firstOrNull { it.name == module }?.let { p.rel(it.dir) }.orEmpty()}", or = true)))
}

private fun missingRowsGuide(p: Project, list: List<EventProblem>): FixGuide {
    val doc = eventFile(p)
    val lines = doc?.takeIf { it.isFile }?.readLines().orEmpty()
    // artisan names the ad events itself, so it knows what to write; the rest is the developer's
    val known = (p.codeModules.flatMap { m -> sourceFiles(m, listOf(Regex("""^AdPlacements\.kt$"""))) }.flatMap { f -> parsePlacements(f.readText()).flatMap { (n, k) -> placementEvents(n, k) } } +
        projectAdScreens(p).flatMap { screenAdEvents(it.second) }).associateBy { it.first }
    fun row(name: String) = known[name]?.let { (_, from, whenText) -> put("| `$name` | $from | $whenText |") }
        ?: put("| `$name` | where in the code | when it fires |", "where in the code | when it fires")
    var left = FIX_LINES
    val steps = mutableListOf<FixStep>()
    var done = 0
    for ((screen, events) in list.groupBy { it.where }) {
        if (left <= 0) break
        val some = events.take(left)
        left -= some.size
        done += some.size
        val head = lines.indexOfFirst { Regex("""^##\s+${Regex.escape(screen)}(\s+ads)?\s*$""").containsMatchIn(it) }
        val end = if (head < 0) -1 else (head + 1 until lines.size).firstOrNull { lines[it].startsWith("## ") } ?: lines.size
        val last = if (head < 0) -1 else (head until end).lastOrNull { lines[it].trimStart().startsWith("|") } ?: -1
        steps += when {
            last >= 0 -> step(p, screen, doc, listOf(CodeEdit(put = some.map { row(it.name) }, after = last + 1)))
            else -> {
                val table = listOf(put("| Event name | Fired from | When |"), put("|---|---|---|")) + some.map { row(it.name) }
                // a heading of its own, with an empty line before the table
                if (head >= 0) step(p, screen, doc, listOf(CodeEdit(put = listOf(put("")) + table, after = head + 1)))
                else step(p, "$screen, a new heading", doc, listOf(CodeEdit(put = listOf(put(""), put("## $screen"), put("")) + table, after = lines.size)))
            }
        }
    }
    if (steps.isNotEmpty()) steps[steps.lastIndex] = steps.last().copy(more = more(list.size, done, "events. Add these, run the check, and the next ones show here"))
    return FixGuide("Nobody can tell from event.md what these events mean, so the numbers in Firebase are hard to read.", steps, "check:events")
}

private fun oldRowsGuide(p: Project, list: List<EventProblem>): FixGuide {
    val doc = eventFile(p)
    val lines = doc?.takeIf { it.isFile }?.readLines().orEmpty()
    val some = list.take(FIX_LINES)
    val changes = some.mapNotNull { e ->
        val head = lines.indexOfFirst { it.trim() == e.where.removePrefix("event.md ") }.coerceAtLeast(0)
        (head until lines.size).firstOrNull { Regex("""^\|\s*`${Regex.escape(e.name)}`\s*\|""").containsMatchIn(lines[it]) }?.let { CodeEdit(it + 1..it + 1, above = 0, below = 0) }
    }
    return FixGuide("event.md promises events the code doesn't send any more.", listOf(
        step(p, "Delete the rows", doc, changes, "Look first: a released version may still send them, or the call has a new name.", more = more(list.size, some.size, "rows"))), "check:events")
}

private fun badNamesGuide(p: Project, kind: String, list: List<EventProblem>): FixGuide {
    val rule = when (kind) {
        "too long" -> "At most $EVENT_MAX characters here, so it stays readable in the console. Firebase itself stops at 40."
        "not snake_case" -> "Small letters and _, like the other names here: settings_theme_click."
        else -> "Letters, digits and _, starting with a letter. Firebase drops every other name."
    }
    val code = appCode(p)
    val fill = "screen_thing_action"
    val some = list.take(8)
    val steps = some.flatMap { e ->
        val quoted = "\"${e.name}\""
        val places = code.mapNotNull { (f, text) ->
            // the code without comments has the same lines: a commented-out call isn't one
            val at = text.lines().mapIndexedNotNull { i, l -> (i + 1).takeIf { quoted in l } }
            if (at.isEmpty()) null else f to at
        }
        val doc = eventFile(p)?.takeIf { it.isFile }
        val rows = doc?.readLines().orEmpty().mapIndexedNotNull { i, l -> (i + 1).takeIf { Regex("""^\|\s*`${Regex.escape(e.name)}`\s*\|""").containsMatchIn(l) } }
        fun swap(f: File, at: List<Int>) = f.readLines().let { lines -> at.map { CodeEdit(it..it, listOf(put(lines[it - 1].replace(e.name, fill), fill))) } }
        if (places.isEmpty()) listOf(FixStep(e.name, note = "This name is put together while the app runs, from the name of its ad placement or screen in ${e.where}. Shorten that one."))
        else places.map { (f, at) -> step(p, e.name, f, swap(f, at)) } + if (rows.isEmpty()) emptyList() else listOf(step(p, "And its row in event.md", doc, swap(doc!!, rows)))
    }
    return FixGuide(rule, listOf(FixStep("Before you rename one", note = "Firebase sees a new name as a new event: the history stays with the old one. An event that is already in a released app is often better left alone.",
        more = more(list.size, some.size, "events. Do these, run the check, and the next ones show here"))) + steps, "check:events")
}

private fun hiddenGuide(p: Project, pl: PlacementInfo): FixGuide {
    val why = "The placement is ready, but no screen asks for it."
    val view = if (pl.format == "banner") "flBanner" else "flNative"
    val show = FixStep("Show it in a screen", note = "$view is an empty FrameLayout in the screen's layout. Put in the id of yours.",
        code = listOf(put("Ads.${pl.format}(this, AdPlacements.${pl.name}, binding.$view)", "binding.$view")))
    val f = File(p.root, pl.file).takeIf { it.isFile } ?: return FixGuide(why, listOf(show))
    val code = withoutComments(f.readText()).lines()
    // the statement ends where its brackets are closed again
    var depth = 0
    var end = pl.line - 1
    for (i in pl.line - 1 until code.size) { depth += code[i].count { it == '(' || it == '{' } - code[i].count { it == ')' || it == '}' }; end = i; if (depth <= 0) break }
    val used = code.indices.filter { it !in pl.line - 1..end && Regex("""\b${pl.name}\b""").containsMatchIn(code[it].replace(Regex(""""[^"]*""""), "")) }
    val note = if (used.isEmpty()) "Its Remote Config keys can go too: ${listOf(pl.unit, pl.switch).filter { it.isNotEmpty() }.joinToString(" and ")}." else "Line ${used.first() + 1} of this file names it too. Change that one first."
    return FixGuide(why, listOf(show, step(p, "Delete it", f, listOf(CodeEdit(pl.line..end + 1, below = 1)), note, or = true)))
}

/** The lines of `<string name="[key]">...` in [lines], to its closing tag. */
private fun stringBlock(lines: List<String>, key: String): IntRange? {
    val at = lines.indexOfFirst { Regex("""<(string|plurals|string-array)\b[^>]*\bname\s*=\s*"${Regex.escape(key)}"""").containsMatchIn(it) }.takeIf { it >= 0 } ?: return null
    val tag = Regex("""<(string-array|string|plurals)\b[^>]*\bname\s*=\s*"${Regex.escape(key)}"""").find(lines[at])!!.groupValues[1]
    val end = (at until lines.size).firstOrNull { "</$tag>" in lines[it] || (it == at && lines[it].trimEnd().endsWith("/>")) } ?: return null
    return at + 1..end + 1
}

private fun missingGuide(p: Project, input: HealthInput, lang: String): FixGuide {
    val name = java.util.Locale.forLanguageTag(lang.removePrefix("b+").replace('+', '-').replace("-r", "-")).getDisplayLanguage(java.util.Locale.ENGLISH).ifEmpty { lang }
    var left = FIX_LINES
    val all = input.strings.mapNotNull { m -> m.per[lang]?.missing?.ifEmpty { null }?.let { m.module to it } }
    var done = 0
    val steps = mutableListOf<FixStep>()
    for ((module, keys) in all) {
        val res = p.modules.firstOrNull { it.name == module }?.let { File(it.dir, "src/main/res") } ?: continue
        val base = File(res, "values/strings.xml").readLines()
        val f = File(res, "values-$lang/strings.xml")
        val new = mutableListOf<CodeLine>()
        for (key in keys) {
            val at = stringBlock(base, key) ?: continue
            if (at.count() > left) break
            left -= at.count()
            done++
            new += at.map { n -> put(base[n - 1], Regex(""">([^<]+)</(string|item)>""").find(base[n - 1])?.groupValues?.get(1).orEmpty()) }
        }
        val close = f.takeIf { it.isFile }?.readLines()?.indexOfLast { "</resources>" in it } ?: -1
        if (new.isNotEmpty()) steps += step(p, "In $module", f, if (close < 0) emptyList() else listOf(CodeEdit(put = new, after = close)))
    }
    if (steps.isNotEmpty()) steps[steps.lastIndex] = steps.last().copy(more = more(all.sumOf { it.second.size }, done, "texts"))
    val copy = FixStep("Let artisan copy the missing texts", command = "make:lang $lang", note = "They come in English, each with a mark, so you can see what is left to translate.")
    return FixGuide("People who use the app in $name see English there.", listOf(copy) + steps.mapIndexed { i, s -> if (i == 0) s.copy(title = "Add them yourself, translated: ${s.title.replaceFirstChar { it.lowercase() }}", or = true) else s }, "check:strings $lang")
}

private fun waitingGuide(p: Project, input: HealthInput): FixGuide {
    var left = FIX_LINES
    var done = 0
    val steps = mutableListOf<FixStep>()
    for (w in input.waiting) {
        if (left <= 0) break
        val f = p.modules.firstOrNull { it.name == w.module }?.let { File(it.dir, "src/main/res/values-${w.lang}/strings.xml") }?.takeIf { it.isFile } ?: continue
        val lines = f.readLines()
        val at = lines.indices.filter { TRANSLATE_MARKER in lines[it] }.take(left)
        left -= at.size
        done += at.size
        steps += step(p, "${w.lang}, in ${w.module}", f, at.map { i ->
            val plain = lines[i].replace(TRANSLATE_MARKER, "").trimEnd()
            val text = Regex(""">([^<]+)<""").find(plain)?.groupValues?.get(1).orEmpty()
            CodeEdit(i + 1..i + 1, listOf(put(if (text.isEmpty()) plain else plain.replaceFirst(">$text<", ">$text, in ${w.lang}<"), if (text.isEmpty()) "" else "$text, in ${w.lang}")), above = 0, below = 0)
        })
    }
    if (steps.isNotEmpty()) steps[steps.lastIndex] = steps.last().copy(more = more(input.waiting.sumOf { it.keys.size }, done, "texts. Do these, run the check, and the next ones show here"))
    return FixGuide("These texts were copied in English to be translated. Write the translation and take the mark away.", steps, "check:strings")
}

/** The biggest functions of a file: (line, lines, head). */
internal fun bigFunctions(kt: String, most: Int = 8): List<Triple<Int, Int, String>> {
    val code = withoutComments(kt).lines()
    return code.indices.filter { Regex("""^\s*(?:@\w+\s+)*(?:(?:private|internal|public|protected|override|suspend|inline|open|final)\s+)*fun\s""").containsMatchIn(code[it]) }.map { at ->
        var depth = 0
        var end = at
        var opened = false
        for (i in at until code.size) {
            for (c in code[i].replace(Regex(""""[^"]*""""), "")) { if (c == '{' || c == '(') { depth++; opened = true } else if (c == '}' || c == ')') depth-- }
            end = i
            if (opened && depth <= 0) break
        }
        Triple(at + 1, end - at + 1, code[at].trim())
    }.sortedByDescending { it.second }.take(most).filter { it.second >= 10 }
}

private fun giantGuide(p: Project, path: String): FixGuide {
    val f = File(p.root, path)
    val big = bigFunctions(f.readText())
    return FixGuide("The bigger a file, the longer every change takes, and the easier it breaks something else.", listOf(
        step(p, if (big.isEmpty()) "Look for the parts that stand alone" else "Its longest functions", f, big.map { (line, n, _) -> CodeEdit(line..line, mark = true, note = "$n lines", above = 0, below = 0) }),
        FixStep("Move one group at a time", note = "Take functions that work on the same thing to a file of their own: what loads data to the ViewModel or a repository, a dialog to its own class, plain helpers to an extension file. Build after each move."),
    ))
}

private fun commentsGuide(p: Project, list: List<TodoHit>): FixGuide {
    val some = list.take(FIX_LINES)
    val steps = some.groupBy { it.file }.map { (path, hits) -> step(p, path.substringAfterLast('/'), File(p.root, path), hits.map { CodeEdit(it.line..it.line, mark = true, above = 0, below = 1) }) }
    return FixGuide("Somebody left these to come back to. Do it and delete the comment, or delete it when it no longer matters.",
        steps.mapIndexed { i, s -> if (i == steps.lastIndex) s.copy(more = more(list.size, some.size, "comments")) else s }, "list:todo")
}

private fun noRouteGuide(p: Project, input: HealthInput, screens: List<ScreenInfo>): FixGuide {
    val s = screens.first()
    val route = s.name.removeSuffix("Activity").replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").uppercase()
    val others = screens.drop(1).joinToString(", ") { it.name }
    return FixGuide("Nothing is wrong. A screen needs a route only when another module opens it.", listOfNotNull(
        // the name may be there already, waiting for its screen
        nameStep(p, route, "Give ${s.name} a name").takeIf { input.routes.orEmpty().none { it.route == route } }, opensStep(p, route, s, "Say what it opens"),
        FixStep("Open it from anywhere", code = listOf(put("open(Routes.$route)")), note = if (others.isEmpty()) "" else "The same for $others."),
    ))
}

/** How to fix [fault], or null when there is nothing to show. */
internal fun guideFor(p: Project, input: HealthInput, fault: Fault): FixGuide = when (fault) {
    is Fault.Switch -> switchGuide(p, fault.key)
    is Fault.LiveIds -> liveIdsGuide(p, fault.keys)
    is Fault.Unlisted -> unlistedGuide(p, input, fault.binding)
    is Fault.Unbound -> unboundGuide(p, input, fault.asks)
    is Fault.NoActivity -> noActivityGuide(p, input, fault.route)
    is Fault.NoName -> FixGuide("The route has a screen but no name, so the app doesn't compile.", listOf(nameStep(p, fault.route, "Add the name")))
    is Fault.Circle -> circleGuide(p, input, fault.modules)
    is Fault.FeatureUse -> featureUseGuide(p, input, fault.module, fault.other)
    is Fault.Unused -> unusedGuide(p, fault.module)
    is Fault.Events -> when (fault.kind) {
        "not in event.md" -> missingRowsGuide(p, fault.list)
        "not in the code" -> oldRowsGuide(p, fault.list)
        else -> badNamesGuide(p, fault.kind, fault.list)
    }
    is Fault.Hidden -> hiddenGuide(p, fault.placement)
    is Fault.Missing -> missingGuide(p, input, fault.lang)
    Fault.Waiting -> waitingGuide(p, input)
    is Fault.Giant -> giantGuide(p, fault.file)
    is Fault.Comments -> commentsGuide(p, fault.list)
    is Fault.NoRoute -> noRouteGuide(p, input, fault.screens)
}

/** [issues] with how to fix each one. An issue whose code can't be read keeps its short hint. */
internal fun withGuides(p: Project, input: HealthInput, issues: List<HealthIssue>): List<HealthIssue> =
    issues.map { i -> i.copy(guide = i.fault?.let { f -> runCatching { guideFor(p, input, f) }.getOrNull() }) }
