package io.github.ravisorathiya.artisan.commands

import com.github.ajalt.mordant.rendering.TextColors.black
import com.github.ajalt.mordant.rendering.TextColors.brightWhite
import com.github.ajalt.mordant.rendering.TextColors.green
import com.github.ajalt.mordant.rendering.TextColors.red
import com.github.ajalt.mordant.rendering.TextColors.yellow
import com.github.ajalt.mordant.rendering.TextStyle
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Os
import io.github.ravisorathiya.artisan.core.Proc
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.Element
import java.io.File
import java.net.URLDecoder
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/*
 * artisan test: the project's tests (src/test, no phone), in the words of the app. Gradle runs them; this file finds the
 * test classes, reads Gradle's XML reports, and puts each test in a group (Features, App start, Foundation), a part
 * (Editor) and a row (Rules, Data, Screen, Wiring). The last run is saved, so a prompt (TestPrompt.kt) needs no new run.
 */

// ---------- what there is to run ----------

/** A test function. [cases]: the edge cases named in a comment above it (`// TC-164`). */
internal class TestFun(val name: String, val line: Int, val todo: Boolean, val cases: List<String>)

/** A test class in a module's src/test. [file] is relative to the project. */
internal class TestClass(val module: String, val file: String, val fqn: String, val tests: List<TestFun>) {
    val name get() = fqn.substringAfterLast('.')
    val place by lazy { placeOf(module, fqn) }
}

private val TEST_FUN = Regex("""\bfun\s+(?:<[^>]+>\s*)?(?:`([^`]+)`|(\w+))\s*\(|\bvoid\s+(\w+)\s*\(""")
/** Not indented: a helper class inside the test class doesn't take its tests. */
private val TEST_CLASS = Regex("""^(?:(?:public|internal|final|open|private)\s+)*class\s+(\w+)""")
private val CASE_ID = Regex("""\b(?:TC|APP)-\d+\b""")

/** The test classes of one source file (Kotlin or Java). */
internal fun parseTests(text: String, module: String, file: String): List<TestClass> {
    val pkg = Regex("""(?m)^\s*package\s+([\w.]+)""").find(text)?.groupValues?.get(1).orEmpty()
    val found = linkedMapOf<String, MutableList<TestFun>>()
    var cls: String? = null
    var isTest = false
    var todo = false
    var allTodo = false
    val cases = mutableListOf<String>()
    fun reset() { isTest = false; todo = false; cases.clear() }
    text.lines().forEachIndexed { i, raw ->
        val line = raw.trim()
        val comment = line.startsWith("//") || line.startsWith("/*") || line.startsWith("*")
        if (comment) { cases += CASE_ID.findAll(line).map { it.value }; return@forEachIndexed }
        if (Regex("""@(?:org\.junit\.(?:jupiter\.api\.)?)?Test\b""").containsMatchIn(line)) isTest = true
        if (Regex("""@(?:org\.junit\.)?(?:Ignore|Disabled)\b""").containsMatchIn(line)) todo = true
        TEST_CLASS.find(raw)?.let { cls = it.groupValues[1]; allTodo = todo; reset(); return@forEachIndexed }
        val f = TEST_FUN.find(line)
        val c = cls
        if (f != null && isTest && c != null) {
            cases += CASE_ID.findAll(line.substringAfter("//", "")).map { it.value }
            found.getOrPut(c) { mutableListOf() } += TestFun(f.groupValues.drop(1).first { it.isNotEmpty() }, i + 1, todo || allTodo, cases.distinct())
        }
        // an annotation and a comment belong to what comes next
        if (f != null || (line.isNotEmpty() && !line.startsWith("@"))) reset()
    }
    return found.map { (name, tests) -> TestClass(module, file, if (pkg.isEmpty()) name else "$pkg.$name", tests) }
}

internal fun testClasses(p: Project): List<TestClass> = p.modules.flatMap { m ->
    File(m.dir, "src").listFiles { f -> f.isDirectory && Regex("test(?:Debug)?").matches(f.name) }.orEmpty().flatMap { set ->
        set.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }.sortedBy { it.path }
            .flatMap { parseTests(it.readText(), m.name, p.rel(it)) }
    }
}

// ---------- names and groups: the terminal, the prompts and the dashboard use the same ----------

/** Where a test belongs. [layer]: the row in a developer's word. */
internal data class Place(val group: String, val part: String, val row: String, val layer: String)

internal val TEST_GROUPS = listOf("Features", "App start", "Foundation")
/** The rows, with the question each one answers. */
internal val TEST_ROWS = linkedMapOf(
    "Rules" to "Is the logic right?", "Data" to "Does it load and save?", "Screen" to "Does it react correctly?", "Wiring" to "Does everything get what it needs?",
)
private val LAYER_OF = mapOf("Rules" to "domain", "Data" to "data", "Screen" to "viewmodel", "Wiring" to "container")
private val START_SCREENS = setOf("splash", "language", "settings")
/** The shared modules, by what they do. Others go by their own name. */
private val FOUNDATION_NAMES = mapOf("common" to "Helpers", "anim" to "Motion", "config" to "Flags", "testing" to "Screen base", "domain" to "Shared rules", "data" to "Shared data", "prefs" to "Preferences")

private fun titled(s: String) = s.split('-', '_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

internal fun placeOf(module: String, fqn: String): Place {
    val cls = fqn.substringAfterLast('.')
    val path = module.trim(':').split(':')
    val pkg = fqn.substringBeforeLast('.', "").split('.')
    // a module of its own (:feature:editor:data), or a package in the app (com.x.feature.editor)
    val inModule = path.size > 1 && path[0] in setOf("feature", "features")
    val at = pkg.indexOf("feature")
    val feature = if (inModule) path[1] else if (path[0] !in setOf("core", "config", "domain", "data")) pkg.getOrNull(at + 1).takeIf { at >= 0 } else null
    val layer = if (inModule) path.getOrNull(2) else feature?.let { pkg.getOrNull(at + 2) }
    val row = when {
        Regex("Wiring|ServiceProvider|Container").containsMatchIn(cls) -> "Wiring"
        Regex("ViewModel|Activity|Fragment|Screen").containsMatchIn(cls) -> "Screen"
        Regex("Repository|Dao|Api|Database").containsMatchIn(cls) || layer == "data" -> "Data"
        else -> "Rules"
    }
    fun place(group: String, part: String) = Place(group, part, row, LAYER_OF.getValue(row))
    return when {
        feature != null && !inModule && feature in START_SCREENS -> place("App start", titled(feature))
        feature != null -> place("Features", titled(feature))
        cls == "ContainerTest" -> place("Foundation", "Container")
        path[0] == "core" || path[0] in FOUNDATION_NAMES || path.size > 1 -> place("Foundation", FOUNDATION_NAMES[path.last()] ?: titled(path.last()))
        row == "Wiring" -> place("App start", "Wiring")
        else -> place("App start", titled(path.last()))
    }
}

private fun plain(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

/** The classes [words] mean: a group, a part, a row, a layer, a module or a class; more words narrow it (`editor data`). */
internal fun selectTests(all: List<TestClass>, words: List<String>): List<TestClass> {
    if (words.isEmpty()) return all
    fun names(c: TestClass) = with(c.place) { listOf(group, part, row, layer, c.module, c.module.substringAfterLast(':'), c.name, c.name.removeSuffix("Test")) }.map(::plain).toSet()
    val whole = plain(words.joinToString(""))
    return all.filter { whole in names(it) }.ifEmpty { all.filter { c -> names(c).let { n -> words.all { plain(it) in n } } } }
}

/** Features with a ViewModel and not one test. */
internal fun untested(p: Project, classes: List<TestClass>): List<String> {
    val have = classes.map { it.place.part }.toSet()
    return p.modules.flatMap { m -> kotlinFiles(m).filter { it.file.name.endsWith("ViewModel.kt") }.map { f ->
        val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(f.file.readText())?.groupValues?.get(1).orEmpty()
        placeOf(m.name, "$pkg.${f.file.nameWithoutExtension}Test")
    } }.filter { it.group == "Features" }.map { it.part }.distinct().filter { it !in have }
}

// ---------- a run ----------

internal enum class Outcome { PASSED, FAILED, TODO }

/** One test of a run. [at]: its line that failed. [frames]: the app's own lines in the stack trace, the deepest first. */
@Serializable
internal data class TestResult(
    val module: String, val fqn: String, val name: String, val outcome: Outcome, val file: String = "", val line: Int = 0, val at: Int = 0,
    val expected: String? = null, val actual: String? = null, val error: String = "", val type: String = "", val frames: List<String> = emptyList(), val cases: List<String> = emptyList(),
    val seconds: Double = 0.0,
) {
    val cls get() = fqn.substringAfterLast('.')
    val place get() = placeOf(module, fqn)
}

/** A line the compiler refused. */
@Serializable
internal data class CompileError(val file: String, val line: Int, val message: String)

/** The last result of every test. [stopped]: modules whose tests didn't run, because something didn't compile. */
@Serializable
internal data class TestRun(val time: String = "", val results: List<TestResult> = emptyList(), val errors: List<CompileError> = emptyList(), val stopped: List<String> = emptyList()) {
    val failed get() = results.filter { it.outcome == Outcome.FAILED }
    val passed get() = results.count { it.outcome == Outcome.PASSED }
    val todo get() = results.count { it.outcome == Outcome.TODO }
}

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

/** test/last_run.json in the workspace (git-ignored), or build/ in a project without one. */
internal fun lastRunFile(p: Project): File = p.notes?.let { File(it.dir, "test/last_run.json") } ?: File(p.root, "build/artisan/last_run.json")

internal fun lastRun(p: Project): TestRun? = lastRunFile(p).takeIf { it.isFile }?.let { f -> runCatching { json.decodeFromString(TestRun.serializer(), f.readText()) }.getOrNull() }

private fun saveRun(p: Project, run: TestRun) {
    val f = lastRunFile(p)
    f.parentFile.mkdirs()
    if (p.notes != null) File(f.parentFile, ".gitignore").let { g ->
        val text = if (g.isFile) g.readText() else ""
        if (f.name !in text) g.writeText(text + (if (text.isEmpty() || text.endsWith("\n")) "" else "\n") + f.name + "\n")
    }
    f.writeText(json.encodeToString(TestRun.serializer(), run))
}

/** [new] on top of [old]: a run of one feature leaves the others' results, and a test that's gone from the code goes. */
internal fun mergeRuns(old: TestRun?, new: TestRun, ran: List<TestClass>, all: List<TestClass>): TestRun {
    val done = ran.map { it.module to it.fqn }.toSet()
    val exist = all.map { it.module to it.fqn }.toSet()
    val modules = ran.map { it.module }.toSet()
    val kept = old?.results.orEmpty().filter { (it.module to it.fqn).let { k -> k in exist && k !in done } && it.module !in new.stopped }
    return new.copy(results = kept + new.results, stopped = (old?.stopped.orEmpty().filter { it !in modules } + new.stopped).distinct())
}

// ---------- Gradle ----------

/** The Gradle task that runs [m]'s tests on this computer. */
internal fun testTask(m: Module): String {
    val build = m.buildFile?.readText().orEmpty()
    val android = File(m.dir, "src/main/AndroidManifest.xml").isFile || Regex("""com\.android\.|plugins\.android|(?m)^\s*android\s*\{""").containsMatchIn(build)
    // with flavours the name depends on them: `test` runs every variant
    return m.name.trimEnd(':') + if (android && "productFlavors" !in build) ":testDebugUnitTest" else ":test"
}

/** Longer than this and Windows refuses the command. */
private const val MAX_COMMAND = 7000

internal fun testArguments(tasks: Map<String, String>, chosen: List<TestClass>, all: List<TestClass>): List<String> {
    fun of(filter: Boolean) = chosen.groupBy { it.module }.flatMap { (m, list) ->
        listOf(tasks.getValue(m)) + if (!filter || list.size == all.count { it.module == m }) emptyList() else list.flatMap { listOf("--tests", it.fqn) }
    }
    return listOf("--continue", "--console=plain") + of(true).takeIf { it.sumOf { a -> a.length + 1 } < MAX_COMMAND }.let { it ?: of(false) }
}

/** `e: file:///D:/app/X.kt:12:5 Unresolved reference` (Kotlin) and `D:\app\X.java:12: error: ...` (Java). */
internal fun compileErrors(out: String, rel: (File) -> String): List<CompileError> = out.lines().mapNotNull { l ->
    val m = Regex("""^e: (?:file:/+)?(.+?\.kts?):(\d+):\d+:? (.+)""").find(l) ?: Regex("""^(.+?\.java):(\d+): error: (.+)""").find(l) ?: return@mapNotNull null
    val (path, line, message) = m.destructured
    // file:/// leaves "D:/..." on Windows and needs its slash back elsewhere
    val file = runCatching { URLDecoder.decode(path.replace("+", "%2B"), "UTF-8") }.getOrDefault(path).let { if ("file:" in l && !Regex("^[A-Za-z]:").containsMatchIn(it)) "/$it" else it }
    CompileError(rel(File(file)), line.toInt(), message.trim())
}.distinct()

/** What Gradle says when it can't even start: its "What went wrong", without the stack trace. */
internal fun wentWrong(out: String): String =
    out.substringAfter("* What went wrong:", "").substringBefore("* Try:").trim().ifEmpty { out.lines().filter { it.isNotBlank() }.takeLast(15).joinToString("\n") }

// ---------- the reports ----------

private val ASSERTION = Regex("AssertionError|ComparisonFailure|AssertionFailedError|ComparisonFailureWithFacts|AssertionErrorWithFacts")

/** What was expected and what came, from Truth's facts or JUnit's `expected:<1> but was:<2>`. */
internal fun expectedActual(message: String): Pair<String, String>? {
    Regex("""expected:<([\s\S]*?)> but was:<([\s\S]*)>""").find(message)?.let { return it.groupValues[1] to it.groupValues[2] }
    fun fact(vararg names: String) = names.firstNotNullOfOrNull { n -> Regex("""(?m)^${Regex.escape(n)}\s*: ?(.*(?:\n {4}.*)*)""").find(message)?.groupValues?.get(1)?.trim() }
    val was = fact("but was", "but was instance of", "but could not be compared") ?: return null
    val first = message.lines().firstOrNull { it.startsWith("expected") }
    val wanted = fact("expected", "expected instance of", "expected not to be", "expected to contain")
    return (if (first != null && ':' !in first) first.removePrefix("expected ").trim() else wanted ?: return null) to was
}

/** One XML report. [classes]: for each test's own file, line and edge cases. */
/** Robolectric adds the SDK: "it boots[35]". */
internal fun testName(raw: String) = raw.replace(Regex("""\[\d+]$"""), "").removeSuffix("()")

internal fun readReport(xml: File, module: String, classes: Map<String, TestClass>): List<TestResult> {
    val doc = DocumentBuilderFactory.newInstance().apply { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }.newDocumentBuilder().parse(xml)
    val nodes = doc.getElementsByTagName("testcase")
    return (0 until nodes.length).map { nodes.item(it) as Element }.map { t ->
        val fqn = t.getAttribute("classname").substringBefore('$')
        val name = testName(t.getAttribute("name"))
        val source = classes[fqn]
        val f = source?.tests?.firstOrNull { it.name == name }
        val base = TestResult(module, fqn, name, Outcome.PASSED, source?.file.orEmpty(), f?.line ?: 0, cases = f?.cases.orEmpty(), seconds = t.getAttribute("time").toDoubleOrNull() ?: 0.0)
        val bad = (t.getElementsByTagName("failure").item(0) ?: t.getElementsByTagName("error").item(0)) as Element?
        when {
            bad != null -> failure(base, bad)
            t.getElementsByTagName("skipped").length > 0 -> base.copy(outcome = Outcome.TODO)
            else -> base
        }
    }
}

/** A test's name is a sentence, so a class in a frame can have spaces: `EditorViewModelTest$it saves$1`. */
private val FRAME = Regex("""at (?:[\w.@-]+/+)*([^(\n]+)\.[^.(\n]+\((\w+\.(?:kt|java)):(\d+)\)""")

private fun failure(base: TestResult, node: Element): TestResult {
    val trace = node.textContent
    val type = node.getAttribute("type").substringAfterLast('.')
    val full = node.getAttribute("type")
    val message = node.getAttribute("message").removePrefix(full).removePrefix(": ").trim()
    // com.x: an app's package can be that short
    val app = base.fqn.split('.').take(2).joinToString(".")
    // the last "Caused by" is where it began
    val frames = trace.split(Regex("""\nCaused by: """)).reversed().flatMap { part -> FRAME.findAll(part).map { Triple(it.groupValues[1], it.groupValues[2], it.groupValues[3].toInt()) } }
        .filter { it.first.startsWith("$app.") }.distinct()
    val testFile = base.file.substringAfterLast('/')
    val values = if (ASSERTION.containsMatchIn(type)) expectedActual(message) else null
    return base.copy(
        outcome = Outcome.FAILED, at = frames.firstOrNull { it.second == testFile && it.first.startsWith(base.fqn) }?.third ?: base.line,
        expected = values?.first, actual = values?.second,
        error = message.ifEmpty { type }, type = type,
        frames = frames.filter { it.second != testFile && ".testing." !in it.first }.take(5).map { "${it.first.substringBefore('$')} ${it.second}:${it.third}" },
    )
}

/** Runs [chosen] and gives back what happened to them. The saved run gets it too. */
internal fun runTests(p: Project, chosen: List<TestClass>, all: List<TestClass>, live: LiveTests? = null): TestRun {
    if (!p.gradlew.isFile) throw CliError("No ${p.gradlew.name} in ${p.root} - generate the Gradle wrapper first.")
    val modules = p.modules.filter { m -> chosen.any { it.module == m.name } }
    val tasks = modules.associate { it.name to testTask(it) }
    // the same two paths each time, so Gradle's configuration cache keeps working
    val dir = File(p.root, "build/artisan").apply { mkdirs() }
    val script = File(dir, "live.gradle").apply { templateText("testing/live.gradle").let { if (!isFile || readText() != it) writeText(it) } }
    val events = File(dir, "live.txt").apply { writeText("") }
    val args = listOf(p.gradlew.absolutePath, "-I", script.absolutePath) + testArguments(tasks, chosen, all)
    val screen = live?.let { LiveScreen(it, events) }
    val started = mutableSetOf<String>()
    val r = (screen ?: AutoCloseable { }).use { Proc.follow(if (Os.isWindows) listOf("cmd", "/c") + args else args, p.root, mapOf("ARTISAN_LIVE" to events.absolutePath)) { line ->
        val task = Regex("""^> Task (\S+)""").find(line)?.groupValues?.get(1)
        if (task != null) live?.doing = task
        // `:x:test` with flavours stands for :x:testFreeDebugUnitTest and the like
        tasks.entries.firstOrNull { (m, t) -> task == t || (t.endsWith(":test") && task != null && task.substringBeforeLast(':') == m && Regex(""":test\w*UnitTest$""").containsMatchIn(task)) }
            ?.let { started += it.key }
    } }
    val errors = compileErrors(r.out) { p.rel(it) }
    // Gradle didn't get to a module's tests: its old reports say nothing about today's code
    val stopped = if (r.ok) emptyList() else tasks.keys.filter { it !in started }
    if (!r.ok && errors.isEmpty() && started.isEmpty()) throw CliError("Gradle couldn't run the tests:\n${wentWrong(r.out)}")
    val byName = chosen.groupBy { it.module }.mapValues { (_, l) -> l.associateBy { it.fqn } }
    val results = modules.filter { it.name !in stopped }.flatMap { m ->
        File(m.dir, "build/test-results").walkTopDown().filter { it.isFile && it.name.startsWith("TEST-") && it.extension == "xml" }.sortedBy { it.name }
            .flatMap { readReport(it, m.name, byName.getValue(m.name)) }.filter { it.fqn in byName.getValue(m.name) }
            // a test that fails in one flavour failed
            .groupBy { it.fqn to it.name }.map { (_, l) -> l.firstOrNull { it.outcome == Outcome.FAILED } ?: l.first() }
    }
    if (!r.ok && errors.isEmpty() && results.none { it.outcome == Outcome.FAILED }) throw CliError("Gradle couldn't run every test:\n${wentWrong(r.out)}")
    val run = TestRun(promptTime(), results, errors, stopped)
    saveRun(p, mergeRuns(lastRun(p), run, chosen, all))
    return run
}

// ---------- what a person sees ----------

/** A piece of a line, in one colour. */
internal class Bit(val text: String, val style: TextStyle? = null)
internal typealias Line = List<Bit>

private val YES get() = if (Ui.unicode) "✓" else "+"
private val NO get() = if (Ui.unicode) "⨯" else "x"
private val THEN get() = if (Ui.unicode) "›" else ">"

private val PASS_BADGE = black on green
private val FAIL_BADGE = brightWhite on red
private val TODO_BADGE = black on yellow

private fun badge(list: List<TestResult>): Bit = when {
    list.any { it.outcome == Outcome.FAILED } -> Bit(" FAIL ", FAIL_BADGE)
    list.any { it.outcome == Outcome.PASSED } -> Bit(" PASS ", PASS_BADGE)
    else -> Bit(" TODO ", TODO_BADGE)
}

private fun counts(list: List<TestResult>): List<Bit> = listOfNotNull(
    list.count { it.outcome == Outcome.FAILED }.takeIf { it > 0 }?.let { Bit("$NO $it", Tone.BAD) },
    list.count { it.outcome == Outcome.PASSED }.takeIf { it > 0 }?.let { Bit("$YES $it", Tone.OK) },
    list.count { it.outcome == Outcome.TODO }.takeIf { it > 0 }?.let { Bit("$it to write", Tone.WARN) },
).flatMap { listOf(it, Bit("   ")) }.dropLast(1)

private const val PART_WIDTH = 18

/** Where a test's time starts. A longer name pushes its own time to the right. */
private const val TIME_AT = 72

/** `Editor › Screen`, or `Wiring` when the row says the same. */
internal fun title(place: Place) = if (place.part == place.row) place.part else "${place.part} $THEN ${place.row}"

/**
 * A run in groups, the way Laravel shows one: a card per layer with PASS or FAIL and every test by name, then each failure in full,
 * last, next to the totals. [compact]: a line per part instead of the names. [shown]: cards the live view printed already. [source]: a line of a file.
 */
internal fun testLines(run: TestRun, compact: Boolean = false, noTest: List<String> = emptyList(), shown: Set<Place> = emptySet(), source: (String, Int) -> String? = { _, _ -> null }): List<Line> {
    val out = mutableListOf<Line>()
    val groups = run.results.groupBy { it.place.group }
    for (group in TEST_GROUPS) {
        val parts = groups[group].orEmpty().filter { it.place !in shown }.groupBy { it.place.part }
        val without = if (group == "Features") noTest else emptyList()
        if (parts.isEmpty() && without.isEmpty()) continue
        out += listOf(Bit(" " + group.uppercase(), Tone.STRONG))
        if (!compact) out += emptyList<Bit>()
        for ((part, list) in parts) {
            if (compact) {
                out += listOf(Bit("  "), badge(list), Bit("  " + part.padEnd(PART_WIDTH))) + counts(list)
                continue
            }
            for (row in TEST_ROWS.keys) {
                val tests = list.filter { it.place.row == row }.ifEmpty { continue }
                out += cardLines(tests.first().place, tests)
            }
        }
        without.forEach { out += listOf(Bit("  "), Bit(" NONE ", TODO_BADGE), Bit("  " + it.padEnd(PART_WIDTH)), Bit("no test yet", Tone.WARN)) }
        if (compact || without.isNotEmpty()) out += emptyList<Bit>()
    }
    run.failed.forEach { out += whatBroke(it, source) }
    if (run.errors.isNotEmpty() || run.stopped.isNotEmpty()) {
        out += listOf(Bit("  "), Bit(" NOT RUN ", FAIL_BADGE), Bit("  the code doesn't compile"))
        run.errors.take(MAX_ERRORS).forEach { e ->
            out += listOf(Bit("  ${e.file}:${e.line}", Tone.STRONG))
            out += listOf(Bit("    ${e.message}", Tone.BAD))
        }
        if (run.errors.size > MAX_ERRORS) out += listOf(Bit("  and ${run.errors.size - MAX_ERRORS} more", Tone.DIM))
        if (run.stopped.isNotEmpty()) out += listOf(Bit("  Waiting for it: ${run.stopped.joinToString(", ")}", Tone.DIM))
        out += emptyList<Bit>()
    }
    return out
}

private const val MAX_ERRORS = 5

/** One card: PASS or FAIL, and its tests by name. Nothing when a filter left none. */
internal fun cardLines(place: Place, tests: List<TestResult>): List<Line> = if (tests.isEmpty()) emptyList() else
    listOf(listOf(Bit("  "), badge(tests), Bit("  " + title(place), Tone.STRONG), Bit("   " + place.layer, Tone.DIM))) + tests.map(::named) + listOf(emptyList())

/** An old-style name as words: `toClockPadsZero` is "to clock pads zero". A sentence stays as it is. */
internal fun sentence(name: String): String =
    if (' ' in name) name else name.replace('_', ' ').replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ").lowercase()

/** `✓ a double tap on refresh loads once   0.02s`. */
internal fun named(t: TestResult): Line {
    val (mark, tone) = when (t.outcome) { Outcome.PASSED -> YES to Tone.OK; Outcome.FAILED -> NO to Tone.BAD; Outcome.TODO -> "-" to Tone.WARN }
    val tail = if (t.outcome == Outcome.TODO) Bit("to write", Tone.WARN) else Bit(String.format(Locale.ROOT, "%.2fs", t.seconds), Tone.DIM)
    val name = sentence(t.name)
    val case = t.cases.joinToString(" ").let { if (it.isEmpty()) "" else "  $it" }
    return listOf(Bit("  $mark ", tone), Bit(name), Bit(case, Tone.DIM), Bit(" ".repeat((TIME_AT - name.length - case.length).coerceAtLeast(2))), tail)
}

/** A failed test in full: what came, the line that broke with the lines around it, and the way out. */
private fun whatBroke(t: TestResult, source: (String, Int) -> String?): List<Line> {
    fun short(s: String) = s.lines().first().let { if (it.length > 110) it.take(107) + "..." else it }
    val out = mutableListOf<Line>()
    out += listOf(Bit("  "), Bit(" FAILED ", FAIL_BADGE), Bit("  ${title(t.place)} $THEN "), Bit(sentence(t.name), Tone.STRONG), Bit(t.cases.joinToString("") { "  $it" }, Tone.DIM))
    if (t.expected != null && t.actual != null) {
        out += listOf(Bit("  expected   ", Tone.DIM), Bit(short(t.expected), Tone.OK))
        out += listOf(Bit("  but was    ", Tone.DIM), Bit(short(t.actual), Tone.BAD))
    } else ((if (ASSERTION.containsMatchIn(t.type) || t.type in t.error) "" else t.type + ": ") + t.error).lines().filter { it.isNotBlank() }.take(3).forEach { out += listOf(Bit("  " + short(it), Tone.BAD)) }
    out += emptyList<Bit>()
    if (t.file.isNotEmpty()) out += listOf(Bit("  at ", Tone.DIM), Bit("${t.file}:${t.at}", Tone.INFO))
    t.frames.firstOrNull()?.let { out += listOf(Bit("  from ", Tone.DIM), Bit(it.substringAfterLast(' '), Tone.INFO)) }
    val around = (t.at - 2..t.at + 1).mapNotNull { n -> source(t.file, n)?.let { n to it } }
    if (around.any { it.first == t.at }) {
        val indent = around.filter { it.second.isNotBlank() }.minOf { (_, l) -> l.length - l.trimStart().length }
        val width = around.last().first.toString().length
        around.forEach { (n, l) ->
            val here = n == t.at
            out += listOf(Bit(if (here) "  > " else "    ", Tone.BAD), Bit("${n.toString().padStart(width)} | ", Tone.DIM), Bit(l.drop(indent), if (here) null else Tone.DIM))
        }
    }
    out += emptyList<Bit>()
    out += listOf(Bit("  $ artisan prompt test:${t.cls}", Tone.INFO))
    out += emptyList<Bit>()
    return out
}

/** One test on the dashboard. [outcome]: an [Outcome], or NOT_RUN for one the last run didn't have. */
@Serializable
internal data class TestInfo(
    val name: String, val outcome: String, val group: String, val part: String, val row: String, val layer: String, val cls: String, val file: String, val line: Int, val seconds: Double,
    val expected: String?, val actual: String?, val error: String?, val from: String?, val code: List<SourceLine>, val cases: List<String>,
)

@Serializable
internal data class SourceLine(val n: Int, val text: String)

/** The last run. [none]: features without a test. [prompts]: what artisan prompt prints, for `tests` and for `test:<Class>` of each class that failed. */
@Serializable
internal data class TestRunInfo(val time: String?, val errors: List<CompileError>, val stopped: List<String>, val none: List<String>, val prompts: Map<String, String>)

/** The tests in the code, each with its result of the last run. A test that is gone from the code is gone here too. */
internal fun testInfos(p: Project): Pair<List<TestInfo>, TestRunInfo?> {
    val classes = testClasses(p).ifEmpty { return emptyList<TestInfo>() to null }
    val run = lastRun(p)
    val ran = run?.results.orEmpty().groupBy { it.module to it.fqn }
    val list = classes.flatMap { c ->
        val stale = run != null && c.module in run.stopped
        val results = if (stale) emptyList() else ran[c.module to c.fqn].orEmpty()
        val names = c.tests.map { it.name }.toSet()
        // JUnit adds "[0]" to a test that runs once per value
        val kept = results.filter { r -> r.name in names || names.any { r.name.startsWith("$it[") } }
        kept + c.tests.filter { t -> kept.none { it.name == t.name || it.name.startsWith("${t.name}[") } }
            .map { TestResult(c.module, c.fqn, it.name, if (it.todo) Outcome.TODO else Outcome.PASSED, c.file, it.line, type = if (it.todo) "" else NOT_RUN, cases = it.cases) }
    }
    val rows = TEST_ROWS.keys.toList()
    val infos = list.sortedWith(compareBy({ TEST_GROUPS.indexOf(it.place.group) }, { it.place.part }, { rows.indexOf(it.place.row) })).map { t ->
        val failed = t.outcome == Outcome.FAILED
        val lines = if (failed) File(p.root, t.file).takeIf { it.isFile }?.readLines().orEmpty() else emptyList()
        val around = (t.at - 2..t.at + 1).mapNotNull { n -> lines.getOrNull(n - 1)?.let { SourceLine(n, it) } }
        val indent = around.filter { it.text.isNotBlank() }.minOfOrNull { l -> l.text.length - l.text.trimStart().length } ?: 0
        TestInfo(
            sentence(t.name), if (t.type == NOT_RUN) NOT_RUN else t.outcome.name, t.place.group, t.place.part, t.place.row, t.place.layer, t.cls, t.file, if (failed) t.at else t.line, t.seconds,
            t.expected?.let(::hideSecrets), t.actual?.let(::hideSecrets), if (failed && t.expected == null) hideSecrets((if (t.type in t.error) "" else t.type + ": ") + t.error) else null,
            t.frames.firstOrNull()?.substringAfterLast(' '), around.map { SourceLine(it.n, hideSecrets(it.text.drop(indent))) }, t.cases,
        )
    }
    val red = infos.filter { it.outcome == Outcome.FAILED.name }.map { it.cls }.distinct()
    val prompts = if (run == null) emptyMap() else (listOf("tests") + red.map { "test:$it" }).mapNotNull { k -> testPrompt(p, k)?.let { k to it } }.toMap()
    return infos to TestRunInfo(run?.time, run?.errors.orEmpty(), run?.stopped.orEmpty(), untested(p, classes), prompts)
}

private const val NOT_RUN = "NOT_RUN"

/** `Tests:  1 failed, 67 passed, 2 to write (70)`, and the time under it. */
internal fun testSummary(run: TestRun, seconds: Long? = null): List<Line> = listOfNotNull(
    listOf(Bit("  Tests:  ", Tone.DIM)) + listOfNotNull(
        run.failed.size.takeIf { it > 0 }?.let { Bit("$it failed", Tone.BAD) },
        Bit("${run.passed} passed", if (run.passed > 0) Tone.OK else Tone.DIM),
        run.todo.takeIf { it > 0 }?.let { Bit("$it to write", Tone.WARN) },
    ).flatMap { listOf(it, Bit(", ")) }.dropLast(1) + Bit(" (${run.results.size})", Tone.DIM),
    seconds?.let { listOf(Bit("  Time:   ", Tone.DIM), Bit(clock(it))) },
)

internal fun clock(seconds: Long) = if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${seconds % 60}s"

private fun print(line: Line) = Ui.say(line.joinToString("") { b -> b.style?.invoke(b.text) ?: b.text })

/** Runs and prints. The run, with only the tests [filter] names when it's given. */
internal fun testAndShow(p: Project, chosen: List<TestClass>, all: List<TestClass>, compact: Boolean, filter: String? = null, noTest: List<String> = emptyList()): TestRun {
    val modules = chosen.map { it.module }.distinct().size
    Ui.say("Running ${chosen.sumOf { it.tests.size }} tests in $modules ${if (modules == 1) "module" else "modules"}..." + if (File(p.root, ".gradle").isDirectory) "" else " The first run downloads libraries: a few minutes.", Tone.DIM)
    val live = if (LiveScreen.possible) LiveTests(chosen, filter, compact) else null
    if (live != null) Ui.say()
    val t0 = System.currentTimeMillis()
    var run = runTests(p, chosen, all, live)
    if (filter != null) run = run.copy(results = run.results.filter { it.name.contains(filter, ignoreCase = true) })
    if (live == null) Ui.say()
    // a test that ran and left no result must not just be missing from the count
    val silent = if (filter != null) emptyList() else chosen.filter { c -> c.module !in run.stopped && c.tests.isNotEmpty() && run.results.none { it.fqn == c.fqn && it.module == c.module } }
    testLines(run, compact, noTest, live?.shown.orEmpty()) { file, line -> File(p.root, file).takeIf { it.isFile }?.readLines()?.getOrNull(line - 1) }.forEach(::print)
    testSummary(run, (System.currentTimeMillis() - t0) / 1000).forEach(::print)
    if (silent.isNotEmpty()) Ui.say(" No result for: ${silent.joinToString(", ") { it.name }}. Run Gradle's own test task to see why.", Tone.WARN)
    return run
}

/** "1 test failed. ...", or null when all is well. */
internal fun testTrouble(run: TestRun): String? = when {
    run.errors.isNotEmpty() || run.stopped.isNotEmpty() -> "The code doesn't compile, so ${if (run.results.isEmpty()) "no test" else "not every test"} ran."
    run.failed.isNotEmpty() -> "${run.failed.size} ${if (run.failed.size == 1) "test" else "tests"} failed."
    else -> null
}?.let { "$it Hand it to your agent: artisan prompt tests" }

private fun test(ctx: Ctx) {
    val p = ctx.project
    val all = testClasses(p)
    if (all.isEmpty()) throw CliError("No tests in this project yet. make:feature and make:screen write a screen's tests; an app from an older artisan gets them with: artisan project:update")
    val noTest = untested(p, all)
    var chosen = selectTests(all, ctx.args)
    if (chosen.isEmpty()) {
        val asked = ctx.args.joinToString(" ")
        noTest.firstOrNull { plain(it) == plain(asked) }?.let { throw CliError("$it has no test yet. Your agent can write them: artisan prompt $asked \"write its tests\"") }
        throw CliError("No tests called '$asked'.\nTry: ${all.map { it.place }.sortedBy { TEST_GROUPS.indexOf(it.group) }.map { it.part.lowercase() }.distinct().joinToString(", ")}\nOr a group (features, app start, foundation), a row (rules, data, screen, wiring) or a test class.")
    }
    val filter = if (ctx.has("--filter")) ctx.option("--filter")?.takeIf { it.isNotBlank() } ?: throw CliError("--filter needs a text, like --filter \"no internet\"") else null
    if (filter != null) chosen = chosen.filter { c -> c.tests.any { it.name.contains(filter, ignoreCase = true) } }.ifEmpty { throw CliError("No test has '$filter' in its name.") }
    val run = testAndShow(p, chosen, all, ctx.has("--compact"), filter, if (ctx.args.isEmpty() && filter == null) noTest else emptyList())
    testTrouble(run)?.let { throw CliError(it) }
}

/** Before a release build: a red test stops it. */
internal fun testsBeforeRelease(p: Project) {
    val all = testClasses(p).ifEmpty { return }
    Ui.head("Tests")
    testTrouble(testAndShow(p, all, all, compact = true))?.let { throw CliError("$it\nNo build was made. To build anyway: --skip-tests") }
}

/** The end of make:app: the new app proves itself. The app is made, whatever happens here. */
internal fun testNewApp(p: Project) {
    val all = testClasses(p).ifEmpty { return }
    Ui.head("${runCatching { appName(p) }.getOrNull() ?: p.root.name} is ready. Its tests")
    val trouble = runCatching { testTrouble(testAndShow(p, all, all, compact = true)) }.getOrElse { it.message }
    if (trouble != null) Ui.say("  The app is made. $trouble", Tone.WARN)
    else Ui.say("  See every test by name: artisan test", Tone.DIM)
}

internal fun registerTesting() {
    Registry.add(
        "test", "test [feature|group|class] [--filter <text>] [--compact]",
        "Run the tests on this computer: every test by name, passed or failed, and why it failed. --compact: a line per feature",
        choicesFrom = { p -> testClasses(p).groupBy { it.place }.entries.sortedBy { TEST_GROUPS.indexOf(it.key.group) }.groupBy({ it.key.part }) { it.value.sumOf { c -> c.tests.size } }.map { (part, n) -> part.lowercase() to "${n.sum()} tests" } },
    ) { test(it) }
}
