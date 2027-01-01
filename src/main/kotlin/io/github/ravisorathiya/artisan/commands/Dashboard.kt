package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.VERSION
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Proc
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/*
 * app:dashboard: the app on one page, in the workspace's dashboard/ folder (git-ignored). No server: PAGE_FILES are a
 * Vue + Tailwind page from templates/dashboard/, and data.js is what the list: and check: commands read, as JSON. The open page
 * looks at stamp.js (a hash of the data) every two seconds and loads data.js again when it changed.
 */

@Serializable
internal class AppInfo(
    val name: String, val packageName: String?, val versionName: String?, val versionCode: String?,
    val compileSdk: String?, val targetSdk: String?, val minSdk: String?, val artisan: String, val projectArtisan: String?,
)

@Serializable
internal class ConfigFileInfo(val file: String, val name: String, val switches: List<ConfigSwitch>)

/** One analytics event, from the code, event.md or both. */
@Serializable
internal class EventInfo(val name: String, val screen: String, val whenText: String, val inCode: Boolean, val inDoc: Boolean, val problem: String?)

@Serializable
internal class PlanInfo(val name: String, val title: String, val version: String?, val mark: String, val status: String?, val summary: String?, val file: String)

@Serializable
internal class OpenItem(val text: String, val file: String, val line: Int)

@Serializable
internal class FileInfo(val file: String, val lines: Int)

/** The command that shows one part of the page in the terminal. [part] is also its name in [DashboardData.failed]. */
@Serializable
internal class DataSource(val part: String, val command: String, val what: String)

/** Part of the page to the command that prints the same. The page shows it next to the data. */
internal val DASHBOARD_SOURCES = linkedMapOf(
    "app" to "about",
    "health" to "check:health",
    "tests" to "test",
    "screens" to "list:screens",
    "routes" to "route:list",
    "modules" to "list:modules",
    "files" to "stats",
    "bindings" to "list:bindings",
    "placements" to "list:placements",
    "keys" to "list:keys",
    "config" to "config:show",
    "flags" to "config:show features",
    "events" to "check:events",
    "languages" to "check:strings",
    "pipeline" to "list:pipes",
    "plans" to "list:plans",
    "open items" to "status",
    "todos" to "list:todo",
)

private fun dataSources(): List<DataSource> = DASHBOARD_SOURCES.map { (part, command) ->
    DataSource(part, command, Registry.find(command.substringBefore(' '))?.description.orEmpty())
}

/** Everything the page shows. Null or empty: the app doesn't have that part, and the page leaves the section out. */
@Serializable
internal class DashboardData(
    val app: AppInfo,
    val health: List<HealthIssue>,
    val screens: List<ScreenInfo>,
    val routes: List<RouteInfo>?,
    val modules: List<ModuleInfo>,
    val bindings: List<BindingInfo>?,
    val placements: List<PlacementInfo>?,
    val keys: List<KeyInfo>?,
    val config: List<ConfigFileInfo>,
    val flags: List<FeatureFlag>,
    val events: List<EventInfo>,
    val languages: List<ModuleStrings>,
    val waiting: List<WaitingStrings>,
    val pipes: List<PipeInfo>,
    val plans: List<PlanInfo>,
    val openItems: List<OpenItem>,
    val todos: List<TodoHit>,
    val biggest: List<FileInfo>,
    /** The parts that couldn't be read: name to reason. */
    val failed: Map<String, String>,
    val sources: List<DataSource>,
    /** What the "copy prompt" buttons put around the issues' own prompts. */
    val prompts: PromptParts,
    /** What "copy context" copies: a screen's or a module's name to its text. */
    val contexts: Map<String, String>,
    val tests: List<TestInfo>,
    /** Null: the project has no tests. */
    val testRun: TestRunInfo?,
)

/** Reads the whole app. One part failing never stops the others. */
internal fun dashboardData(p: Project): DashboardData {
    val failed = linkedMapOf<String, String>()
    fun fail(part: String, e: Throwable) { failed.putIfAbsent(part, e.message ?: e.javaClass.simpleName) }
    fun <T> read(part: String, empty: T, block: () -> T): T = runCatching(block).onFailure { fail(part, it) }.getOrDefault(empty)

    val input = healthInput(p, ::fail)
    val appBuild = p.appModule?.buildFile?.takeIf { it.isFile }?.readText().orEmpty()
    val health = withPrompts(p, withGuides(p, input, healthIssues(input)))
    val (tests, testRun) = read("tests", emptyList<TestInfo>() to null) { testInfos(p) }
    return DashboardData(
        app = AppInfo(
            name = read("app", null) { appName(p) } ?: p.root.name, packageName = p.packageName, versionName = p.versionName, versionCode = p.versionCode,
            compileSdk = buildNumber(appBuild, "compileSdk"), targetSdk = buildNumber(appBuild, "targetSdk"), minSdk = buildNumber(appBuild, "minSdk"),
            artisan = VERSION, projectArtisan = read("app", null) { artisanVersionText(p)?.first },
        ),
        health = health,
        screens = input.screens, routes = input.routes, modules = input.modules, bindings = input.bindings,
        placements = input.placements, keys = input.keys,
        config = read("config", emptyList()) { configInfo(p) },
        flags = read("flags", emptyList()) { projectFlags(p) },
        events = read("events", emptyList()) { eventInfos(p, input.events.orEmpty()) },
        languages = input.strings, waiting = input.waiting,
        pipes = read("pipeline", emptyList()) { pipeInfos(p) },
        plans = read("plans", emptyList()) {
            sortPlans(p.notes?.planHeaders().orEmpty()).map { PlanInfo(it.name, it.title, it.version, it.mark.toString(), it.status, it.summary, p.rel(it.file)) }
        },
        openItems = read("open items", emptyList()) {
            val latest = p.notes?.versionFolders()?.lastOrNull()
            latest?.let(::phaseFiles).orEmpty().flatMap { f -> openLines(f).map { OpenItem(stripMarkup(stripBullet(it.text)), p.rel(f), it.line) } }
        },
        todos = input.todos,
        biggest = read("files", emptyList()) { p.codeModules.flatMap(::kotlinFiles).sortedByDescending { it.lines }.take(10).map { FileInfo(p.rel(it.file), it.lines) } },
        failed = failed, sources = dataSources(),
        prompts = promptParts(p), contexts = read("screens", emptyMap()) { contexts(p, input, health) },
        tests = tests, testRun = testRun,
    )
}

private fun configInfo(p: Project): List<ConfigFileInfo> {
    val dir = configDir(p) ?: return emptyList()
    val all = resolveConfig(configTexts(dir))
    return READABLE_CONFIG_FILES.mapNotNull { (file, name) ->
        val f = File(dir, file).takeIf { it.isFile && name != "FeaturesConfig" } ?: return@mapNotNull null
        ConfigFileInfo(p.rel(f), name, configSwitches(f.readText(), all))
    }.filter { it.switches.isNotEmpty() }
}

private fun eventInfos(p: Project, problems: List<EventProblem>): List<EventInfo> {
    val code = firebaseEvents(p).orEmpty().flatMap { (cls, names) -> names.map { it to cls } }.toMap()
    val doc = eventFile(p)?.takeIf { it.isFile }?.let { sheetScreens(it.readText()) }.orEmpty().flatMap { it.rows }.associateBy { it.name }
    // "not in event.md" and "not in the code" show as inDoc / inCode
    val wrong = problems.filter { !it.kind.startsWith("not in ") }.associate { it.name to it.kind }
    return (doc.keys + code.keys).map { name ->
        EventInfo(name, doc[name]?.screen ?: code.getValue(name), doc[name]?.whenText.orEmpty(), name in code, name in doc, wrong[name])
    }
}

private val dashboardJson = Json { encodeDefaults = true }

/** The data as JSON that is also safe inside a script file or tag. */
internal fun dashboardJson(data: DashboardData): String = dashboardJson.encodeToString(DashboardData.serializer(), data)
    .replace("<", "\\u003c").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")

/** Writes [text] in one step, so the open page never reads half a file. */
private fun replaceFile(f: File, text: String) {
    val tmp = File(f.parentFile, ".${f.name}.tmp")
    tmp.writeText(text)
    try {
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING)
    } catch (_: java.io.IOException) { // Windows: the browser has it open right now
        f.writeText(text)
        tmp.delete()
    }
}

/** The page itself, from templates/dashboard/. */
internal val PAGE_FILES = listOf("app.css", "graph.js", "prompt.js", "ui.js", "app.js", "index.html")

internal fun dashboardDir(p: Project): File = File(p.requireNotes().dir, "dashboard")

/** Writes the page and [data]. The data's stamp. */
internal fun writeDashboard(dir: File, data: DashboardData): String {
    dir.mkdirs()
    val json = dashboardJson(data)
    val stamp = shortHash(json)
    val made = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    File(dir, ".gitignore").takeIf { !it.exists() }?.writeText("*\n")
    PAGE_FILES.forEach { replaceFile(File(dir, it), templateText("dashboard/$it")) }
    replaceFile(File(dir, "data.js"), "window.ARTISAN = {\"stamp\":\"$stamp\",\"made\":\"$made\",\"data\":$json};\n")
    // last: a new stamp says data.js is ready
    replaceFile(File(dir, "stamp.js"), "window.ARTISAN_STAMP = \"$stamp\";\n")
    return stamp
}

private val WATCH_SKIP = setOf("build", ".git", ".gradle", ".idea", ".kotlin", "node_modules", "release")

/** Changes when a file of the project does. [skip] is the dashboard's own folder. */
internal fun projectFingerprint(root: File, skip: File): Int {
    var sum = 0
    root.walkTopDown().onEnter { it.name !in WATCH_SKIP && it != skip }.filter { it.isFile }
        .forEach { sum += (it.path.hashCode() * 31 + it.lastModified().hashCode()) * 31 + it.length().hashCode() }
    return sum
}

private fun dashboard(ctx: Ctx) {
    val p = ctx.project
    val dir = dashboardDir(p)
    val page = File(dir, "index.html")
    var seen = projectFingerprint(p.root, dir)
    val data = dashboardData(p)
    var stamp = writeDashboard(dir, data)
    val fix = data.health.count { it.level == Level.FIX }
    Ui.say("${data.screens.size} screens, ${data.modules.size} modules, ${if (fix > 0) "$fix to fix" else "nothing to fix"}.", if (fix > 0) Tone.WARN else Tone.OK)
    data.failed.forEach { (part, why) -> Ui.say("  Couldn't read the $part: $why", Tone.WARN) }
    Ui.sayFile("Dashboard", page)
    if (!ctx.has("--no-open")) Proc.open("file://" + page.toURI().rawPath)
    if (!ctx.has("--watch")) {
        Ui.say("  Run it again after a change: the open page updates itself. Or keep it running: artisan app:dashboard --watch", Tone.DIM)
        return
    }

    Ui.say("Watching the code. Ctrl+C stops.", Tone.DIM)
    while (true) {
        Thread.sleep(1000)
        var now = projectFingerprint(p.root, dir)
        if (now == seen) continue
        // wait until the files are quiet: a generator or a git checkout writes many
        do { seen = now; Thread.sleep(1000); now = projectFingerprint(p.root, dir) } while (now != seen)
        runCatching { writeDashboard(dir, dashboardData(Project.find(p.root) ?: p)) }
            .onSuccess { if (it != stamp) { stamp = it; Ui.say("  Updated ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))}", Tone.OK) } }
            .onFailure { Ui.say("  Couldn't read the project: ${it.message}. Trying again on the next change.", Tone.WARN) }
    }
}

internal fun registerDashboard() {
    Registry.add(
        "app:dashboard", "app:dashboard [--watch] [--no-open]",
        "The whole app on one page in your browser: screens, routes, modules, ads, events, and what to fix",
    ) { dashboard(it) }
}
