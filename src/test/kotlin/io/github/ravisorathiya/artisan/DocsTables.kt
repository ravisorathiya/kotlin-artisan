package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.PAGE_FILES
import io.github.ravisorathiya.artisan.commands.upgradeNote
import io.github.ravisorathiya.artisan.commands.upgradeVersions
import io.github.ravisorathiya.artisan.core.Command
import io.github.ravisorathiya.artisan.core.Registry
import java.io.File
import kotlin.system.exitProcess

/**
 * The parts of the docs that come from the code, and new docs pages. Test sources: not shipped with artisan.
 *
 * `./gradlew docs`     writes the command tables (README.md, docs/content/commands/index.md), the site's version, and the
 *                      page of the dashboard demo (docs/demo/dashboard/; its data.js is made by hand).
 * `./gradlew newPage`  makes a page from a template in ai/.../skill/docs_templates/, with its sidebar entry.
 *
 * Only the text between `<!-- commands:<section> -->` and `<!-- /commands -->` is replaced. [DocsSyncTest] fails
 * when a file differs from what [generated] returns.
 */
object DocsTables {
    const val INDEX = "docs/content/commands/index.md"
    private const val README = "README.md"
    private const val APP_JS = "docs/app.js"
    private const val DEMO = "docs/demo/dashboard"
    private const val UPDATE = "docs/content/recipes/update.md"
    private const val TEMPLATES = "ai/src/main/java/ai/skill/docs_templates"

    /** The index page's sections, each split by what you want to do: that is how people look for a command. */
    private val SECTIONS = linkedMapOf(
        "generators" to linkedMapOf(
            "Build the app" to "make:app make:feature make:screen make:pipe make:guard",
            "Add a service" to "make:firebase make:ads make:network make:database make:lang",
            "Ship it" to "make:apk make:aab bump",
            "Plan the work" to "make:ai make:cases make:plan make:version make:phase make:bug make:bundle",
        ),
        "phone" to linkedMapOf(
            "Run and watch" to "app:install app:logcat app:mirror app:clean",
            "Capture" to "app:shot app:record app:demo",
            "Change how it looks" to "app:dark app:light app:font app:rotate app:lang",
            "Test a flow" to "app:open app:text app:flag app:grant app:revoke app:reset-perms app:clear",
        ),
        "checks" to linkedMapOf(
            "Before you ship" to "test check:health check:strings check:events check:skills check:staged config:show list:verify",
            "See what's there" to "app:dashboard list:screens route:list list:modules list:bindings list:pipes list:placements list:keys list:cases list:todo list:plans",
            "Keep files in sync" to "plan:set plan:sync event:sheet event:box",
            "Tidy the notes" to "check:links check:assets del:asset",
        ),
        "open" to linkedMapOf(
            "In the browser" to "open:firebase open:play open:admob open:report",
            "On your computer and phone" to "open:studio open:folder open:app",
        ),
        "general" to linkedMapOf(
            "Find your way" to "find list about status stats version",
            "Set up this computer" to "setup doctor completion hotkeys self:update",
            "Work with your agent" to "prompt install:skills",
            "Set up a project" to "init hooks project:update purge",
        ),
    )

    private val VERSION = Regex("""(const FALLBACK_VERSION = ')[^']*(';)""")

    fun commands(): List<Command> {
        registerBuiltIns()
        val all = Registry.all().filter { !it.custom }
        Registry.clear() // the registry is global: don't leak every group into other tests
        return all
    }

    /** Path to its up-to-date text, for each file with a generated part. */
    fun generated(root: File, commands: List<Command> = commands()): Map<String, String> {
        val placed = SECTIONS.values.flatMap { it.values }.flatMap { it.split(' ') }
        val lost = commands.map { it.name } - placed.toSet()
        require(lost.isEmpty()) { "Say where these commands belong in DocsTables.SECTIONS: $lost" }
        val byName = commands.associateBy { it.name }
        fun of(names: String) = names.split(' ').mapNotNull { byName[it] }
        val version = Regex("""(?m)^version\s*=\s*"([^"]+)"""").find(read(root, "build.gradle.kts"))!!.groupValues[1]
        val app = read(root, APP_JS)
        require(VERSION.containsMatchIn(app)) { "No FALLBACK_VERSION in $APP_JS" }
        return mapOf(
            INDEX to SECTIONS.entries.fold(read(root, INDEX)) { text, (section, jobs) ->
                val tables = jobs.mapNotNull { (job, names) -> of(names).ifEmpty { null }?.let { "### $job\n\n${indexTable(it)}" } }
                between(text, section, tables.joinToString("\n"), INDEX)
            },
            README to between(read(root, README), "all", readmeTable(SECTIONS.values.flatMap { it.entries }.associate { it.key to of(it.value) }), README),
            UPDATE to between(read(root, UPDATE), "upgrade", upgradeNotes(), UPDATE),
            APP_JS to VERSION.replace(app) { "${it.groupValues[1]}v$version${it.groupValues[2]}" },
        ) + PAGE_FILES.associate { "$DEMO/$it" to read(root, "src/main/resources/templates/dashboard/$it") }
    }

    /** templates/upgrade/, newest first, without the versions that ask nothing and bring nothing new. */
    private fun upgradeNotes(): String = upgradeVersions().reversed().map { upgradeNote(it) }.filter { "**artisan does:**" in it || "- [ ] " in it }
        .joinToString("\n\n") { note -> "#$note".replace("\n- [ ] ", "\n- ") } + "\n"

    fun indexTable(commands: List<Command>): String = buildString {
        append("| Command | What it does |\n|---|---|\n")
        for (c in commands) append("| `${c.usage.pipes()}` | ${prose(c.description)} |\n")
    }

    /** One row per job, names only: the arguments are on the site. */
    fun readmeTable(jobs: Map<String, List<Command>>): String = buildString {
        append("| To | Run `artisan ...` |\n|---|---|\n")
        for ((job, list) in jobs) if (list.isNotEmpty()) append("| **$job** | ${list.joinToString(" · ") { "`${it.name}`" }} |\n")
    }

    private fun String.pipes() = replace("|", "\\|")

    /** A Registry description as Markdown: `<name>` outside code isn't an HTML tag, `->` is an arrow. */
    private fun prose(text: String): String = text.split('`').mapIndexed { i, part ->
        if (i % 2 == 1) part else part.replace("->", "→").replace("<", "&lt;").replace(">", "&gt;").replace("_", "\\_").replace("*", "\\*")
    }.joinToString("`").pipes()

    fun between(text: String, name: String, table: String, file: String): String {
        val open = "<!-- commands:$name -->\n"
        val close = "<!-- /commands -->"
        val from = text.indexOf(open)
        val to = if (from < 0) -1 else text.indexOf(close, from)
        require(to >= 0) { "$file needs `${open.trim()}` and `$close` around its table" }
        return text.substring(0, from + open.length) + "\n" + table + "\n" + text.substring(to)
    }

    /** Makes docs/content/[page].md from the [kind] template and lists it last in its sidebar section. */
    fun newPage(root: File, page: String, title: String, kind: String) {
        require(Regex("[a-z0-9-]+/[a-z0-9-]+").matches(page)) { "The page is <section>/<name>, e.g. basics/camera (got: $page)" }
        val template = File(root, "$TEMPLATES/$kind.md")
        require(template.isFile) {
            "No template $kind. Pick one: " + File(root, TEMPLATES).listFiles().orEmpty().filter { it.extension == "md" }.map { it.nameWithoutExtension }.sorted()
        }
        val file = File(root, "docs/content/$page.md")
        require(!file.exists()) { "docs/content/$page.md is already there" }
        val sidebar = addToSidebar(read(root, APP_JS), page, title) // first: an unknown section must leave nothing behind
        file.parentFile.mkdirs()
        file.writeText(read(root, "$TEMPLATES/$kind.md").replace("{{title}}", title))
        File(root, APP_JS).writeText(sidebar)
    }

    fun addToSidebar(app: String, page: String, title: String): String {
        val section = page.substringBefore('/')
        val start = app.indexOf("section: '$section', items: [\n")
        require(start >= 0) { "No section '$section' in SIDEBAR ($APP_JS)" }
        val end = app.indexOf("\n  ] },", start) + 1
        val text = title.replace("\\", "\\\\").replace("'", "\\'")
        return app.substring(0, end) + "    { text: '$text', path: '/$page', file: '$page.md' },\n" + app.substring(end)
    }

    fun read(root: File, path: String) = File(root, path).readText().replace("\r\n", "\n")
}

/** `docs`, or `newPage <section/name> <title> <template>`: run by the Gradle tasks of the same names. */
fun main(args: Array<String>) {
    val root = File("").absoluteFile
    try {
        when (args.firstOrNull()) {
            "docs" -> {
                val stale = DocsTables.generated(root).filter { (path, text) -> !File(root, path).isFile || DocsTables.read(root, path) != text }
                stale.forEach { (path, text) -> File(root, path).writeText(text) }
                println(if (stale.isEmpty()) "The docs are up to date." else "Updated ${stale.keys.joinToString()}")
            }
            "newPage" -> {
                val (page, title, kind) = args.drop(1)
                require(page.isNotEmpty() && title.isNotEmpty()) { "Usage: ./gradlew newPage -Ppage=basics/camera -Ptitle=\"Camera\" [-Pkind=module]" }
                DocsTables.newPage(root, page, title, kind)
                println("Made docs/content/$page.md, listed in docs/app.js. Fill it in, then move its sidebar line if the order matters.")
            }
            else -> error("docs or newPage")
        }
    } catch (e: IllegalArgumentException) {
        System.err.println(e.message)
        exitProcess(1)
    }
}
