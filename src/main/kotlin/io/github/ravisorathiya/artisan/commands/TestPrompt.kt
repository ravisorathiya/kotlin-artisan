package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Proc
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * artisan prompt tests / test:<Class>: what an agent needs to fix a failed test without searching. The test's own code,
 * what was expected and what came, the app's line it broke in, the files it tests, and the check. From the last run.
 */

/** A value that looks like a key or a token: it may be in a log or a message, and a prompt leaves this computer. */
private val SECRET_VALUE = Regex("""AIza[\w-]{20,}|\bey[\w-]{10,}\.[\w-]{10,}\.[\w-]*|\b(?:sk|pk|ghp|gho|xox[abp])[-_][\w-]{12,}|(?i)(?<=bearer )[\w.~+/-]{8,}=*|(?i)(?<=(?:password|secret|token|api_?key)["']?\s?[=:]\s?["']?)[^\s"',;)&]{4,}""")

internal fun hideSecrets(text: String): String = SECRET_VALUE.replace(text, "<HIDDEN>")

/** Tests that broke for one reason: the same exception, words and line of the app. An assertion stands alone. */
internal fun sameCause(failed: List<TestResult>): List<List<TestResult>> =
    failed.groupBy { t -> if (t.expected != null || t.frames.isEmpty() && "Assertion" in t.type) "${t.fqn}.${t.name}" else "${t.type}|${t.error}|${t.frames.firstOrNull()}" }.values.toList()

/** The lines of the function that starts at [line] (1-based), up to its closing brace. */
internal fun functionAt(lines: List<String>, line: Int): IntRange {
    var from = line - 1
    while (from > 0 && lines[from - 1].trim().let { it.startsWith("@") || it.startsWith("//") }) from--
    val indent = lines[line - 1].takeWhile { it == ' ' || it == '\t' }
    val to = (line until lines.size).firstOrNull { lines[it].startsWith("$indent}") }
        ?: (line until lines.size).firstOrNull { lines[it].isBlank() }?.minus(1) ?: (line - 1)
    return from..(if ('{' in lines[line - 1] || to < line + 30) to else line - 1)
}

/** The project's files whose class the test names, the tested one first. */
private fun filesUnderTest(p: Project, test: File, frames: List<String>): List<String> {
    val text = test.takeIf { it.isFile }?.readText().orEmpty()
    val tested = test.nameWithoutExtension.removeSuffix("Test")
    val words = Regex("""\b[A-Z]\w+""").findAll(text).map { it.value }.toSet() + tested
    val broke = frames.map { it.substringAfter(' ').substringBefore(':') }.toSet()
    val sources = p.modules.filter { !it.name.endsWith(":testing") && it.name != ":ai" }.flatMap { m ->
        listOf("main", "testFixtures").map { File(m.dir, "src/$it") }.filter { it.isDirectory }.flatMap { d -> d.walkTopDown().filter { it.extension == "kt" || it.extension == "java" } }
    }.filter { it.nameWithoutExtension in words || it.name in broke }
    fun rank(f: File) = when { f.name in broke -> 0; f.nameWithoutExtension == tested -> 1; f.nameWithoutExtension.startsWith(tested.removeSuffix("ViewModel").removeSuffix("Repository").ifEmpty { "-" }) -> 2; else -> 3 }
    return sources.sortedBy(::rank).map { p.rel(it) }.distinct().take(8)
}

private fun changedFiles(p: Project): Set<String> = runCatching {
    val top = Proc.run("git", "rev-parse", "--show-toplevel", dir = p.root).takeIf { it.ok }?.out ?: return emptySet()
    Proc.run("git", "status", "--porcelain", "-uall", dir = p.root).takeIf { it.ok }?.out.orEmpty().lines().filter { it.length > 3 }
        .map { p.rel(File(top, it.trim().substringAfter(' ').trim().substringAfter(" -> ").trim('"'))) }.toSet()
}.getOrDefault(emptySet())

private fun fenced(lines: List<String>): String = "```kotlin\n${lines.joinToString("\n")}\n```"

/** [told]: the heading that already named a class's files. */
private fun oneCause(p: Project, n: Int, tests: List<TestResult>, changed: Set<String>, told: MutableMap<String, Int>): String {
    val t = tests.first()
    val out = mutableListOf("## $n. ${t.name}", "${t.place.part}, ${t.place.row.lowercase()}: ${t.cls} in ${t.file}:${t.at}")
    if (t.expected != null && t.actual != null) out += listOf("Expected: ${t.expected}", "But was:  ${t.actual}")
    else out += "Error: " + (if (t.type in t.error) "" else "${t.type}: ") + t.error
    if (t.frames.isNotEmpty()) out += "It broke here, the first line first:\n" + t.frames.joinToString("\n") { "- $it" }
    if (tests.size > 1) out += "The same cause breaks ${tests.size - 1} more: ${tests.drop(1).joinToString(", ") { "\"${it.name}\" (${it.cls})" }}"
    if (t.cases.isNotEmpty()) out += "The edge case it stands for: ${t.cases.joinToString(", ")}"
    val file = File(p.root, t.file)
    val lines = file.takeIf { it.isFile }?.readLines().orEmpty()
    if (t.line in 1..lines.size) out += "The test:\n" + fenced(functionAt(lines, t.line).map { i -> (if (i + 1 == t.at) "> " else "  ") + lines[i] })
    val files = filesUnderTest(p, file, t.frames)
    val before = told[t.file + files]
    // when every file changed (a project with no commit yet) the mark says nothing
    if (before != null) out += "What it tests: the files under $before."
    else if (files.isNotEmpty()) {
        out += "What it tests:\n" + files.joinToString("\n") { "- $it" + if (it in changed && !changed.containsAll(files)) " (changed since the last commit)" else "" }
        told[t.file + files] = n
    }
    out += "Check: artisan test ${t.cls}"
    return out.joinToString("\n")
}

/** `tests` or `test:<Class>`: a prompt from the last run. Null when nothing failed. */
internal fun testPrompt(p: Project, what: String, also: String = ""): String? {
    val run = lastRun(p) ?: throw CliError("The tests haven't run here yet: artisan test")
    val cls = what.substringAfter(':', "")
    val failed = if (cls.isEmpty()) run.failed else run.failed.filter { it.cls.equals(cls, ignoreCase = true) || it.cls.equals(cls + "Test", ignoreCase = true) }
    val errors = if (cls.isEmpty()) run.errors else emptyList()
    if (failed.isEmpty() && errors.isEmpty()) {
        if (cls.isEmpty() || run.results.any { it.cls.equals(cls, true) || it.cls.equals(cls + "Test", true) }) return null
        throw CliError("No test class called '$cls' in the last run.\nFailed now: ${run.failed.map { it.cls }.distinct().joinToString(", ").ifEmpty { "none" }}")
    }
    val changed = changedFiles(p)
    val causes = sameCause(failed)
    val told = mutableMapOf<String, Int>()
    val count = listOfNotNull(
        errors.size.takeIf { it > 0 }?.let { "$it compile ${if (it == 1) "error" else "errors"}" },
        failed.size.takeIf { it > 0 }?.let { "$it failed ${if (it == 1) "test" else "tests"}" },
    ).joinToString(" and ")
    val body = listOfNotNull(
        errors.takeIf { it.isNotEmpty() }?.let { list ->
            "## The code doesn't compile\nFix these first: ${if (run.stopped.isEmpty()) "tests" else "the tests of ${run.stopped.joinToString(", ")}"} can't run before that.\n" +
                list.take(20).joinToString("\n") { "- ${it.file}:${it.line} ${it.message}" + if (it.file in changed) " (changed since the last commit)" else "" } + "\nCheck: artisan test"
        },
    ) + causes.take(MAX_CAUSES).mapIndexed { i, l -> oneCause(p, i + 1, l, changed, told) } +
        listOfNotNull((causes.size - MAX_CAUSES).takeIf { it > 0 }?.let { "And $it more. Fix these, then run artisan test and artisan prompt tests again." })
    val layers = failed.map { it.place.row }.distinct()
    val skills = listOfNotNull("testing", "container".takeIf { "Wiring" in layers }, "database".takeIf { failed.any { t -> "Dao" in t.cls } }, "network".takeIf { failed.any { t -> t.module.endsWith(":network") } })
        .mapNotNull { s -> skillPath(p, s)?.let { "- $s: $it" } }
    val parts = failed.filter { it.place.group != "Foundation" }.map { it.place.part.lowercase() }.distinct()
    return hideSecrets((listOf("Fix $count in the Android app ${appTitle(p)}. Work from the project's root folder.\nartisan ran the tests on ${run.time}. If a line has moved, find it by its text.") + body +
        listOfNotNull(skills.takeIf { it.isNotEmpty() }?.let { "## Skills for this job\n" + it.joinToString("\n") }) +
        listOf("""
            |## Rules
            |- Fix the code, not the test. Never delete, skip or loosen a test to get green.
            |- If the test itself is wrong, say why and wait for my yes before you change it.
            |- Change only what these failures need. Keep the file's own style.
            |- When done, run the checks above, then ${if (parts.size == 1) "artisan test ${parts.single()}, and at the end " else ""}artisan test. Tell me what was wrong and what you changed.
        """.trimMargin()) + listOfNotNull(also.takeIf { it.isNotEmpty() }?.let { "Also: $it" })).joinToString("\n\n"))
}

private const val MAX_CAUSES = 10
