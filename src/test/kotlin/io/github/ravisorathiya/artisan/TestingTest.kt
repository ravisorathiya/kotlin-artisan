package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.Bit
import io.github.ravisorathiya.artisan.commands.LiveTests
import io.github.ravisorathiya.artisan.commands.clip
import io.github.ravisorathiya.artisan.commands.CompileError
import io.github.ravisorathiya.artisan.commands.Outcome
import io.github.ravisorathiya.artisan.commands.Place
import io.github.ravisorathiya.artisan.commands.TestResult
import io.github.ravisorathiya.artisan.commands.TestRun
import io.github.ravisorathiya.artisan.commands.compileErrors
import io.github.ravisorathiya.artisan.commands.expectedActual
import io.github.ravisorathiya.artisan.commands.functionAt
import io.github.ravisorathiya.artisan.commands.hideSecrets
import io.github.ravisorathiya.artisan.commands.lastRunFile
import io.github.ravisorathiya.artisan.commands.mergeRuns
import io.github.ravisorathiya.artisan.commands.parseTests
import io.github.ravisorathiya.artisan.commands.placeOf
import io.github.ravisorathiya.artisan.commands.readReport
import io.github.ravisorathiya.artisan.commands.sameCause
import io.github.ravisorathiya.artisan.commands.selectTests
import io.github.ravisorathiya.artisan.commands.testArguments
import io.github.ravisorathiya.artisan.commands.sentence
import io.github.ravisorathiya.artisan.commands.testInfos
import io.github.ravisorathiya.artisan.commands.testLines
import io.github.ravisorathiya.artisan.commands.testPrompt
import io.github.ravisorathiya.artisan.commands.testSummary
import io.github.ravisorathiya.artisan.commands.testTask
import io.github.ravisorathiya.artisan.commands.testTrouble
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** artisan test: finding the tests, their names and groups, Gradle's reports, and the prompt for a failure. */
class TestingTest {
    private val tmp: File = Files.createTempDirectory("artisan-testing").toFile()

    @AfterTest
    fun cleanup() { tmp.deleteRecursively() }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }

    private val vm = "com.x.feature.editor.presentation.EditorViewModelTest"
    private val source = """
        package com.x.feature.editor.presentation

        class EditorViewModelTest {
            private val repo = FakeEditorRepository()

            // TC-164: the server is down
            @Test
            fun `a failed load can be tried again`() = screen.test {
                repo.fails = true
                assertThat(state.item).isEqualTo(photo)
            }

            @Ignore("later")
            @Test
            fun `it saves offline`() {
            }

            class Helper(val a: Int)

            @Test fun oneLine() = Unit

            fun helper() = 1
        }

        class SecondTest {
            @Test
            fun two() {}
        }
    """.trimIndent()

    @Test
    fun `it finds the tests, what is to write and the edge cases`() {
        val (first, second) = parseTests(source, ":feature:editor:presentation", "E.kt")
        assertEquals(vm, first.fqn)
        assertEquals(listOf("a failed load can be tried again", "it saves offline", "oneLine"), first.tests.map { it.name })
        assertEquals(listOf(false, true, false), first.tests.map { it.todo })
        assertEquals(listOf(listOf("TC-164"), emptyList(), emptyList()), first.tests.map { it.cases })
        assertEquals(8, first.tests.first().line)
        assertEquals(listOf("two"), second.tests.map { it.name })
        assertEquals(listOf("it works"), parseTests("package a;\npublic class JTest {\n  @Test\n  public void works() {}\n}", ":app", "J.java").single().tests.map { "it " + it.name })
    }

    @Test
    fun `a test has the same place in a module and in a single-module app`() {
        assertEquals(Place("Features", "Editor", "Screen", "viewmodel"), placeOf(":feature:editor:presentation", vm))
        assertEquals(Place("Features", "Editor", "Screen", "viewmodel"), placeOf(":app", "com.x.feature.editor.EditorViewModelTest"))
        assertEquals(Place("Features", "Editor", "Data", "data"), placeOf(":feature:editor:data", "com.x.feature.editor.data.EditorRepositoryTest"))
        assertEquals(Place("Features", "Editor", "Rules", "domain"), placeOf(":feature:editor:domain", "com.x.feature.editor.domain.CropTest"))
        assertEquals(Place("App start", "Splash", "Screen", "viewmodel"), placeOf(":app", "com.x.feature.splash.SplashViewModelTest"))
        assertEquals(Place("App start", "Wiring", "Wiring", "container"), placeOf(":app", "com.x.boot.ContainerWiringTest"))
        assertEquals("Container", placeOf(":domain", "com.x.domain.ContainerTest").part)
        assertEquals(Place("Foundation", "Helpers", "Rules", "domain"), placeOf(":core:foundation:common", "com.x.common.text.StringsTest"))
        assertEquals("Foundation" to "Reminders", placeOf(":core:integration:reminders", "com.x.reminders.RemindAtTest").let { it.group to it.part })
    }

    @Test
    fun `words choose a feature, a layer, a group or a class`() {
        fun c(m: String, fqn: String) = parseTests("package ${fqn.substringBeforeLast('.')}\nclass ${fqn.substringAfterLast('.')} {\n@Test\nfun a() {}\n}", m, "").single()
        val all = listOf(c(":feature:editor:presentation", vm), c(":feature:editor:data", "com.x.feature.editor.data.EditorRepositoryTest"), c(":app", "com.x.feature.splash.SplashViewModelTest"), c(":core:foundation:common", "com.x.common.StringsTest"))
        fun pick(vararg w: String) = selectTests(all, w.toList()).map { it.name }
        assertEquals(4, pick().size)
        assertEquals(listOf("EditorViewModelTest", "EditorRepositoryTest"), pick("editor"))
        assertEquals(listOf("EditorRepositoryTest"), pick("editor", "data"))
        assertEquals(listOf("SplashViewModelTest"), pick("app", "start"))
        assertEquals(listOf("StringsTest"), pick("Foundation"))
        assertEquals(listOf("EditorViewModelTest"), pick("EditorViewModel"))
        assertEquals(emptyList(), pick("camera"))
        // one class of two in a module needs --tests, a whole module doesn't
        val two = listOf(all[0], c(":feature:editor:presentation", "com.x.feature.editor.presentation.CropViewModelTest"))
        val task = mapOf(":feature:editor:presentation" to ":f:testDebugUnitTest")
        assertEquals(listOf(":f:testDebugUnitTest", "--tests", vm), testArguments(task, two.take(1), two).drop(2))
        assertEquals(listOf(":f:testDebugUnitTest"), testArguments(task, two, two).drop(2))
    }

    @Test
    fun `it reads what was expected and what came`() {
        assertEquals("Photo(id=7)" to "null", expectedActual("expected: Photo(id=7)\nbut was : null"))
        assertEquals("to be true" to "false", expectedActual("value of: x\nexpected to be true\nbut was: false"))
        assertEquals("1" to "2", expectedActual("expected:<1> but was:<2>"))
        assertNull(expectedActual("expected to be true"))
    }

    private fun report(body: String) = write("r/TEST-x.xml", "<?xml version=\"1.0\"?><testsuite name=\"$vm\">$body</testsuite>")
    private val classes = parseTests(source, ":feature:editor:presentation", "src/EditorViewModelTest.kt").associateBy { it.fqn }

    private val failure = """<testcase name="a failed load can be tried again" classname="$vm"><failure message="com.google.common.truth.ComparisonFailureWithFacts: expected: Photo&#10;but was : null" type="com.google.common.truth.ComparisonFailureWithFacts">x: expected
	at com.x.testing.ScreenRule.test(ScreenRule.kt:9)
	at com.x.feature.editor.presentation.EditorViewModelTest${'$'}a failed load can be tried again${'$'}1.invokeSuspend(EditorViewModelTest.kt:10)
	at java.base/java.lang.Thread.run(Thread.java:1)</failure></testcase>"""

    @Test
    fun `a report becomes passed, failed and to write`() {
        val r = readReport(report("""$failure<testcase name="it saves offline" classname="$vm"><skipped/></testcase><testcase name="oneLine[35]" classname="$vm"/>"""), ":feature:editor:presentation", classes)
        assertEquals(listOf(Outcome.FAILED, Outcome.TODO, Outcome.PASSED), r.map { it.outcome })
        val bad = r.first()
        assertEquals(Triple("Photo", "null", 10), Triple(bad.expected, bad.actual, bad.at))
        assertEquals(listOf("TC-164"), bad.cases)
        assertEquals(emptyList(), bad.frames, "the test's own line and the test helpers aren't the app's code")
        assertEquals("oneLine", r[2].name)
    }

    @Test
    fun `a crash names the app's line where it began`() {
        val r = readReport(report("""<testcase name="oneLine" classname="$vm"><failure message="java.lang.IllegalStateException: No binding for Repo" type="java.lang.IllegalStateException">java.lang.RuntimeException: outer
	at com.x.feature.editor.presentation.EditorViewModelTest.oneLine(EditorViewModelTest.kt:18)
Caused by: java.lang.IllegalStateException: No binding for Repo
	at com.x.domain.Container.make(Container.kt:44)
	at com.x.boot.Providers.all(Providers.kt:12)</failure></testcase>"""), ":app", classes).single()
        assertEquals(listOf("com.x.domain.Container Container.kt:44", "com.x.boot.Providers Providers.kt:12"), r.frames)
        assertEquals("No binding for Repo", r.error)
        assertNull(r.expected)
        // ten tests with one cause are one thing to fix; two wrong values are two
        val wrong = r.copy(expected = "1", actual = "2", type = "AssertionError")
        assertEquals(listOf(3, 1, 1), sameCause(listOf(r, r.copy(name = "b"), r.copy(name = "c"), wrong, wrong.copy(name = "d"))).map { it.size })
    }

    @Test
    fun `the compiler's lines, in Kotlin and Java`() {
        val out = "> Task :app:compileDebugKotlin FAILED\ne: file:///D:/my%20app/a+b/X.kt:12:5 Unresolved reference 'y'.\nw: file:///D:/x/Y.kt:1:1 unused\nsrc/J.java:3: error: ';' expected"
        assertEquals(listOf(12 to "Unresolved reference 'y'.", 3 to "';' expected"), compileErrors(out) { it.path }.map { it.line to it.message })
        assertTrue(compileErrors(out) { it.path }.first().file.replace('\\', '/').endsWith("D:/my app/a+b/X.kt"))
    }

    private fun result(cls: String, name: String, o: Outcome = Outcome.PASSED, module: String = ":feature:editor:presentation") = TestResult(module, "com.x.feature.editor.presentation.$cls", name, o)
    private fun text(run: TestRun, compact: Boolean = false, none: List<String> = emptyList()) = testLines(run, compact, none) { _, n -> "    line $n" }.joinToString("\n") { l -> l.joinToString("") { it.text } }

    @Test
    fun `every test by name, then what broke, last`() {
        val good = result("EditorViewModelTest", "it saves").copy(seconds = 0.024)
        val bad = good.copy(name = "it loads", outcome = Outcome.FAILED, expected = "7", actual = "8", cases = listOf("TC-1"), file = "E.kt", at = 9)
        val gallery = TestResult(":feature:gallery", "com.x.feature.gallery.GalleryViewModelTest", "it opens", Outcome.PASSED)
        val run = TestRun(results = listOf(gallery, good, bad))
        val shown = text(run, none = listOf("Camera"))
        listOf("FEATURES", " FAIL ", " PASS ", "Gallery", "viewmodel", "it saves", "0.02s", "it opens", " NONE ", "no test yet").forEach { assertTrue(it in shown, "$it\n$shown") }
        val end = shown.substringAfter(" FAILED ")
        assertFalse("it saves" in end, "the failures come after the names\n$shown")
        listOf("it loads", "TC-1", "expected   7", "but was    8", "at E.kt:9", "     7 | line 7", "  >  9 | line 9", "artisan prompt test:EditorViewModelTest").forEach { assertTrue(it in end, "$it\n$shown") }
        val short = text(run, compact = true)
        assertFalse("it saves" in short, short)
        assertTrue(" FAILED " in short, "a failure is never hidden\n$short")
        assertEquals("  Tests:  1 failed, 2 passed (3)\n  Time:   1m 5s", testSummary(run, 65).joinToString("\n") { l -> l.joinToString("") { it.text } })
        assertNull(testTrouble(TestRun(results = listOf(good, good.copy(outcome = Outcome.TODO)))), "a test to write isn't a failure")
        val broken = TestRun(errors = listOf(CompileError("a/X.kt", 3, "Unresolved reference")), stopped = listOf(":app"))
        assertTrue("a/X.kt:3" in text(broken) && "doesn't compile" in assertNotNull(testTrouble(broken)))
    }

    @Test
    fun `a run of one feature leaves the others as they were`() {
        val editor = parseTests(source, ":feature:editor:presentation", "").first()
        val other = parseTests("package com.x.feature.gallery\nclass GalleryViewModelTest {\n@Test\nfun a() {}\n}", ":feature:gallery", "").single()
        val kept = TestResult(other.module, other.fqn, "a", Outcome.FAILED)
        val gone = kept.copy(fqn = "com.x.GoneTest")
        val old = TestRun("1", listOf(kept, gone, TestResult(editor.module, editor.fqn, "x", Outcome.FAILED)), stopped = listOf(":feature:gallery"))
        val new = mergeRuns(old, TestRun("2", listOf(TestResult(editor.module, editor.fqn, "x", Outcome.PASSED))), listOf(editor), listOf(editor, other))
        assertEquals(listOf("a" to Outcome.FAILED, "x" to Outcome.PASSED), new.results.map { it.name to it.outcome })
        assertEquals(listOf(":feature:gallery"), new.stopped)
    }

    @Test
    fun `the prompt has the test, the values, the files and the rules`() {
        write("settings.gradle.kts", "include(\":app\")\ninclude(\":feature:editor:presentation\")")
        write("app/build.gradle.kts", "plugins { id(\"com.android.application\") }\nandroid { namespace = \"com.x\" }")
        val dir = "feature/editor/presentation"
        val file = "$dir/src/test/java/EditorViewModelTest.kt"
        write(file, source)
        write("$dir/src/main/java/EditorViewModel.kt", "class EditorViewModel")
        write("$dir/src/main/java/FakeEditorRepository.kt", "class FakeEditorRepository")
        val p = assertNotNull(Project.find(tmp))
        assertEquals(":app:testDebugUnitTest", testTask(p.modules.first()))
        assertEquals(":feature:editor:presentation:test", testTask(p.modules.last()), "a plain Kotlin module")
        val bad = result("EditorViewModelTest", "a failed load can be tried again", Outcome.FAILED).copy(file = file, line = 8, at = 10, expected = "7", actual = "token=abcdef123", type = "AssertionError")
        fun save(run: TestRun) = lastRunFile(p).apply { parentFile.mkdirs(); writeText(kotlinx.serialization.json.Json.encodeToString(TestRun.serializer(), run)) }
        save(TestRun("2026-12-30 10:00", listOf(bad)))
        val text = assertNotNull(testPrompt(p, "tests"))
        listOf("Fix 1 failed test", "Expected: 7", ">         assertThat(state.item)", "// TC-164", "- $dir/src/main/java/EditorViewModel.kt", "Fix the code, not the test", "artisan test EditorViewModelTest").forEach { assertTrue(it in text, "$it\n$text") }
        assertFalse("abcdef123" in text, "a token stays on this computer\n$text")
        assertFalse("it saves offline" in text, "only the failed test's own lines")
        assertEquals(text, testPrompt(p, "test:EditorViewModel"))
        // the dashboard: the code's tests with their last result, and the same prompt the terminal prints
        val (tests, run) = testInfos(p)
        assertEquals(mapOf("a failed load can be tried again" to "FAILED", "it saves offline" to "TODO", "one line" to "NOT_RUN", "two" to "NOT_RUN"), tests.associate { it.name to it.outcome })
        val red = tests.first { it.outcome == "FAILED" }
        assertEquals(listOf(8, 9, 10, 11), red.code.map { it.n })
        assertFalse("abcdef123" in tests.toString() + run)
        assertEquals(setOf("tests", "test:EditorViewModelTest"), run?.prompts?.keys)
        assertEquals(text, run?.prompts?.get("tests"))
        save(TestRun("t", listOf(bad.copy(outcome = Outcome.PASSED))))
        assertEquals(emptyMap(), testInfos(p).second?.prompts)
        assertNull(testPrompt(p, "tests"))
    }

    @Test
    fun `live, one card at a time, and a finished card stays`() {
        fun c(m: String, fqn: String, vararg names: String) = parseTests("package ${fqn.substringBeforeLast('.')}\nclass ${fqn.substringAfterLast('.')} {\n${names.joinToString("\n") { "@Test\nfun `$it`() {}" }}\n}", m, "").single()
        val flags = "com.x.domain.FlagsTest"
        val live = LiveTests(listOf(c(":e", vm, "it saves", "it loads"), c(":domain", flags, "it is off")))
        fun screen() = live.frame(0, 3, 20).joinToString("\n") { l -> l.joinToString("") { it.text } }
        fun send(vararg lines: String) = lines.flatMap { live.event(it.replace(' ' + "|" + ' ', "\t")) }.joinToString("\n") { l -> l.joinToString("") { it.text } }
        assertTrue("Building the code" in screen())
        assertEquals("", send("start | :e | $vm | it saves", "start | :domain | $flags | it is off", "end | :domain | $flags | it is off | SUCCESS | 5", "class | :domain | $flags"))
        assertTrue(" RUNS   Editor" in screen() && "it saves" in screen() && "1 of 3" in screen(), screen())
        assertFalse("it is off" in screen(), "another module's card waits\n" + screen())
        assertEquals("", send("end | :e | $vm | it saves | SUCCESS | 20", "start | :e | $vm | it loads[35]", "end | :e | $vm | it loads[35] | FAILURE | 10"))
        assertTrue("0.02s" in screen() && "1 failed" in screen(), screen())
        val done = send("class | :e | $vm")
        assertTrue(done.indexOf("FEATURES") < done.indexOf(" FAIL ") && done.indexOf("it loads") < done.indexOf("FOUNDATION") && done.indexOf("FOUNDATION") < done.indexOf("it is off"), done)
        assertEquals(2, live.shown.size)
        // the end prints what failed, not the cards again
        val bad = TestResult(":e", vm, "it loads", Outcome.FAILED, expected = "1", actual = "2")
        val end = testLines(TestRun(results = listOf(bad.copy(outcome = Outcome.PASSED, name = "it saves"), bad)), shown = live.shown).joinToString("\n") { l -> l.joinToString("") { it.text } }
        assertTrue(" FAILED " in end && "FEATURES" !in end && "it saves" !in end, end)
        assertEquals("", send("nonsense", "start | :gone | com.x.Gone | a"))
        assertEquals("abcd", clip(listOf(Bit("abc"), Bit("def")), 4).joinToString("") { it.text })
    }

    @Test
    fun `small helpers`() {
        assertEquals(listOf("to clock pads zero", "it keeps URLs", "a b"), listOf("toClockPadsZero", "it keeps URLs", "a_b").map(::sentence))
        assertEquals("password=<HIDDEN> Bearer <HIDDEN>", hideSecrets("password=hunter22 Bearer abcdefghijkl"))
        val lines = source.lines()
        assertEquals(5..10, functionAt(lines, 8))
        assertEquals(19..19, functionAt(lines, 20))
    }
}
