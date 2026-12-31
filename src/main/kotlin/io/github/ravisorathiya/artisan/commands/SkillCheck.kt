package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * check:skills: an outdated skill is worse than none, because an agent follows it. This reads what the skills name and looks
 * for it: the artisan commands, the members of the app's own objects (Ads.inter), the files and the screens.
 * artisan's text has examples in it (Routes.EDITOR, a PhotoDao), so there only what can't be an example is checked. A line the
 * team added is about this app: every file and class in it has to exist.
 */

internal class SkillProblem(val file: String, val line: Int, val what: String, val fix: String)

/** What the code has. [types]: its classes and objects. [words]: every name in it. [files]: their paths, with /. */
internal class CodeNames(val types: Set<String>, val words: Set<String>, val files: Set<String>) {
    fun hasFile(path: String) = files.any { it == path || it.endsWith("/$path") }
}

internal fun codeNames(code: List<String>, files: Set<String>): CodeNames = CodeNames(
    code.flatMap { t -> Regex("""\b(?:class|object|interface)\s+([A-Z]\w+)""").findAll(t).map { it.groupValues[1] } }.toSet(),
    code.flatMap { t -> Regex("""\w+""").findAll(t).map { it.value } }.toSet(), files,
)

/** Objects whose names the app picks: a skill shows made-up ones. */
private val APP_NAMED = setOf("Routes", "AdPlacements", "AdsConstant", "FeaturesConfig", "AppPrefs")
private val FILE_ENDS = setOf("kt", "java", "xml", "kts", "gradle", "toml", "json", "md", "pro")
private val COMMAND = Regex("""(?:`|^\s*\$ )artisan ([a-z]+(?::[a-z][a-z-]*)?)""")
/** In a code block a command starts the line. In text it can be the word artisan after a line break. */
private val COMMAND_LINE = Regex("""^\s*artisan ([a-z]+(?::[a-z][a-z-]*)?)""")
private val MEMBER = Regex("""(?<![\w.`/])`?([A-Z]\w+)\.([A-Za-z]\w+)""")
private val APP_CLASS = Regex("""\b[A-Z]\w*(?:Activity|ViewModel|Repository|RepositoryImpl|ServiceProvider|Guard|Pipe|Dao)\b""")

/** Lines that say something is gone, or belongs to an older app. */
private val ABOUT_OLD = Regex("""(?i)\bolder app|\bno longer|\bremoved in|\bused to\b""")

/** What [text] names and the project doesn't have. [own]: the lines of the team, by index. */
internal fun skillProblems(file: String, text: String, commands: Set<String>, code: CodeNames, own: (String) -> Boolean = { false }): List<SkillProblem> {
    val out = mutableListOf<SkillProblem>()
    val groups = commands.filter { ':' in it }.map { it.substringBefore(':') }.toSet()
    var old = false // a table about an older app, up to the empty line after it
    var table = false
    var fence = false
    text.replace("\r\n", "\n").lines().forEachIndexed { i, line ->
        fun add(what: String, fix: String) { out += SkillProblem(file, i + 1, what, fix) }
        if (ABOUT_OLD.containsMatchIn(line)) { old = true; table = false }
        if (line.startsWith("|")) table = true else if (table || line.startsWith("#")) old = ABOUT_OLD.containsMatchIn(line).also { table = false }
        if (line.trimStart().startsWith("```")) fence = !fence
        (COMMAND.findAll(line) + if (fence) COMMAND_LINE.findAll(line) else emptySequence()).map { it.groupValues[1] }.filter { it !in commands && it !in groups }.forEach { add("artisan $it is not a command", "artisan find ${it.substringAfter(':')}") }
        if (old) return@forEachIndexed
        MEMBER.findAll(line).map { it.groupValues[1] to it.groupValues[2] }
            .filter { (type, member) -> type in code.types && type !in APP_NAMED && member.length > 1 && member !in FILE_ENDS && member !in code.words }
            .forEach { (type, member) -> add("$type.$member is not in the code", "find what replaced it, or take the line out") }
        if (!own(line)) return@forEachIndexed
        Regex("""`([\w./-]+\.(?:${FILE_ENDS.joinToString("|")}))(?::\d+)?`""").findAll(line).map { it.groupValues[1].removePrefix("./") }.filter { !code.hasFile(it) }
            .forEach { add("$it is not a file here", "write its new path, or take the line out") }
        APP_CLASS.findAll(line).map { it.value }.filter { it !in code.types && !line.contains("$it.kt") }.distinct()
            .forEach { add("$it is not a class here", "write its new name, or take the line out") }
    }
    return out.distinctBy { it.line to it.what }
}

/** The skills a project has, in the workspace and in the agents' folders: the file and its artisan text ("" for the team's own). */
private fun projectSkills(p: Project): List<Pair<File, String>> {
    val ws = p.notes?.dir?.let { File(it, "skill") }?.listFiles { f -> f.isFile && f.extension == "md" }.orEmpty()
        .map { f -> f to "skill/${f.name}".let { path -> if (path in AI_TEMPLATE_FILES) aiTemplate(path) else "" } }
    val installed = SkillAgent.entries.flatMap { agent -> AGENT_SKILLS.mapNotNull { s -> agent.file(p.root, s).takeIf { it.isFile }?.let { it to agent.frontmatter(s) + skillBody(s, agent, p) } } }
    // a skill of the team, next to artisan's
    val theirs = listOf(".claude/skills", ".agents/skills").flatMap { dir ->
        File(p.root, dir).listFiles { f -> f.isDirectory && !f.name.startsWith("artisan-") }.orEmpty().map { File(it, "SKILL.md") }.filter { it.isFile }.map { it to "" }
    }
    val front = AGENT_FILES.map { File(p.root, it.second) }.filter { it.isFile }.map { it to agentsBlock(AGENT_SKILLS) + "\n" + agentsBlock(AGENT_SKILLS, list = false) }
    return (ws + installed + theirs + front).sortedBy { p.rel(it.first) }
}

private val SKIPPED = setOf("build", "node_modules", "dashboard")

internal fun checkSkills(p: Project, commands: Set<String>): List<SkillProblem> {
    val files = p.root.walkTopDown().onEnter { it == p.root || it.name !in SKIPPED && !it.name.startsWith(".") }.filter { it.isFile }.map { p.rel(it) }.toSet()
    val src = p.codeModules.filter { it.name != ":ai" }.flatMap { m -> sourceFiles(m, listOf(glob("*.kt"), glob("*.xml"))) } // tests and themes too
    val code = codeNames(src.map { if (it.extension == "kt") withoutComments(it.readText()) else it.readText() }, files)
    val ws = p.notes?.dir
    val out = mutableListOf<SkillProblem>()
    val stale = mutableListOf<Pair<Boolean, String>>()
    for ((f, template) in projectSkills(p)) {
        val text = f.readText()
        val name = p.rel(f)
        val inWorkspace = ws != null && f.startsWith(ws)
        if (File(f.path + ".new").isFile) out += SkillProblem(name, 1, "a newer version waits next to it", "merge the .new, then delete it")
        val unedited = when {
            template.isEmpty() || AGENT_FILES.any { it.second == f.name } -> false
            inWorkspace -> managedState(text).second
            else -> skillState(text).second
        }
        // artisan's own text from another version: a refresh is the whole fix, so its lines aren't read
        if (unedited && !sameText(text, template, inWorkspace)) { stale += inWorkspace to name; continue }
        val known = template.replace("\r\n", "\n").lines().toSet()
        out += skillProblems(name, text, commands, code) { line -> line !in known && "artisan:" !in line }
    }
    stale.groupBy { it.first }.forEach { (workspace, l) ->
        out += SkillProblem(l.first().second, 1, "from another artisan version" + if (l.size > 1) ", and ${l.size - 1} more" else "", if (workspace) "artisan make:ai --refresh-skills" else "artisan install:skills")
    }
    // a skill is in the workspace and in every agent's folder: the same problem is one row
    return out.sortedBy { if (it.file.startsWith(ws?.let(p::rel) ?: "ai/")) 0 else 1 }.distinctBy { skillName(it.file) to it.what }
}

/** `.claude/skills/artisan-wire-ad/SKILL.md`, `.cursor/rules/artisan-wire-ad.mdc` and `skill/wire_ad.md` are one skill. */
private fun skillName(path: String) = path.removeSuffix("/SKILL.md").substringAfterLast('/').substringBeforeLast('.').removePrefix("artisan-").replace('_', '-')

private fun sameText(text: String, template: String, workspace: Boolean): Boolean {
    fun body(t: String) = if (workspace) managedState(t).first else skillState(t).first
    fun plain(t: String) = t.replace("\r\n", "\n").trim()
    return plain(body(text)).let { it == plain(template) || it == plain(body(template)) }
}

internal fun registerSkillCheck() {
    Registry.add("check:skills", "check:skills", "The agent skills against the code: commands, files and classes they name that are gone, and skills from an older artisan") { ctx ->
        val p = ctx.project
        val found = checkSkills(p, Registry.all().map { it.name }.toSet() + "help")
        Ui.table("Agent skills", listOf("File", "Line", "What", "Fix"),
            found.map { Row(listOf(it.file, "${it.line}", it.what, it.fix), colors = listOf(null, Tone.DIM, Tone.WARN, null)) }, right = setOf(1), empty = "They match the code")
        if (found.isNotEmpty()) Ui.say("  An agent follows a skill to the letter: fix these first. The text of artisan's skills comes back with artisan install:skills.", Tone.DIM)
    }
}
