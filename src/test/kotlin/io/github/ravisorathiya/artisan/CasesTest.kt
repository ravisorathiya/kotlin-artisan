package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.APP_CASES
import io.github.ravisorathiya.artisan.commands.CASES_INDEX
import io.github.ravisorathiya.artisan.commands.CASE_KINDS
import io.github.ravisorathiya.artisan.commands.aiTemplate
import io.github.ravisorathiya.artisan.commands.caseAreasFor
import io.github.ravisorathiya.artisan.commands.caseFiles
import io.github.ravisorathiya.artisan.commands.ensureAppCases
import io.github.ravisorathiya.artisan.commands.findCases
import io.github.ravisorathiya.artisan.commands.kindPath
import io.github.ravisorathiya.artisan.commands.missingKinds
import io.github.ravisorathiya.artisan.commands.parseCases
import io.github.ravisorathiya.artisan.commands.scaffoldAi
import io.github.ravisorathiya.artisan.commands.upgradeAi
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CasesTest {
    private val tmp: File = Files.createTempDirectory("artisan-cases").toFile()
    private val library = caseFiles(null)
    private val cases = library.flatMap { it.cases }

    @AfterTest
    fun cleanup() { tmp.deleteRecursively() }

    @Test
    fun `the library has every case once, without a gap`() {
        assertEquals(cases.indices.map { "TC-%03d".format(it) }, cases.map { it.id }.sorted())
        assertTrue(cases.size >= 207, "${cases.size}")
        val broken = cases.filter { c -> c.priority !in setOf("P0", "P1", "P2") || c.title.isEmpty() || listOf("**Requirement:**", "**Steps", "**Expected:**", "**Evidence:**").any { it !in c.text } }
        assertTrue(broken.isEmpty(), "Not in the layout: ${broken.map { it.id }}")
    }

    @Test
    fun `the index names each file with its real count, and each case has one session`() {
        val index = aiTemplate(CASES_INDEX)
        assertTrue("**${cases.size} test cases** in ${library.size} areas" in index)
        for (f in library) {
            assertTrue(Regex("""\| ${f.cases.size} \| \[cases/${f.slug}\.md]""").containsMatchIn(index), "${f.slug}: ${f.cases.size}")
            assertTrue("\n${f.cases.size} test cases." in aiTemplate("test/cases/${f.slug}.md"), f.slug)
        }
        val tables = index.substringAfter("| Session |").substringBefore("An `APP-` case names").lines().filter { it.startsWith("|") }.map { it.trimEnd('|', ' ').substringAfterLast('|') }
        val planned = tables.flatMap { l -> Regex("""TC-(\d{3})(?: to TC-(\d{3}))?""").findAll(l).flatMap { m -> m.groupValues[1].toInt()..(m.groupValues[2].ifEmpty { m.groupValues[1] }).toInt() } }
        assertEquals(cases.indices.toList(), planned.sorted())
    }

    @Test
    fun `an area, words or a task find their cases`() {
        val search = findCases(library, "search")
        assertEquals("search", search.first().first.slug)
        assertTrue(search.any { it.second.id == "TC-031" }, "the search cases in home.md too")
        assertTrue(findCases(library, "theme change").any { it.second.id == "TC-014" })
        assertTrue(findCases(library, "zebra").isEmpty())
        fun areas(s: String) = caseAreasFor(s).map { it.slug }
        assertEquals(listOf("search"), areas("PhotoSearch"))
        assertTrue("bottom_sheets" in areas("a sort bottom sheet"))
        assertEquals(listOf("offline"), areas("download the frames"))
        assertTrue("remote_config_and_ads" in areas("add a banner"))
        assertTrue(areas("Editor").isEmpty() && areas("add a badge").isEmpty())
    }

    @Test
    fun `a new workspace has every case, and the app's own file is never written again`() {
        File(tmp, "settings.gradle.kts").writeText("include(\":app\")\n")
        File(tmp, "app").mkdirs()
        scaffoldAi(assertNotNull(Project.find(tmp)), "v_1_0_alpha", null)
        val p = assertNotNull(Project.find(tmp))
        val ws = File(tmp, Project.AI_WORKSPACE)
        assertEquals(cases.size, caseFiles(p).sumOf { it.cases.size })

        val own = File(ws, APP_CASES)
        own.appendText("\n### APP-001 — A photo without a date\n\n**Priority:** P0 | **Type:** Runtime\n")
        val text = own.readText()
        assertNull(ensureAppCases(ws))
        upgradeAi(p, ws)
        assertEquals(text, own.readText())
        assertEquals("APP-001", findCases(caseFiles(p), "photo date").single().second.id)
    }

    @Test
    fun `a kind of app has its own cases, in the same layout`() {
        for (k in CASE_KINDS) {
            val text = aiTemplate(kindPath(k.slug))
            val set = parseCases(k.slug, text).cases
            val prefix = set.first().id.substringBefore('-')
            assertEquals(set.indices.map { "$prefix-%03d".format(it + 1) }, set.map { it.id })
            assertTrue("\n${set.size} test cases." in text, k.slug)
            val broken = set.filter { c -> c.priority !in setOf("P0", "P1", "P2") || listOf("**Requirement:**", "**Steps:**", "**Expected:**", "**Evidence:**", "**Session:**").any { it !in c.text } }
            assertTrue(broken.isEmpty(), "Not in the layout: ${broken.map { it.id }}")
            val known = (cases + set).map { it.id }.toSet()
            val named = Regex("""\b(?:TC|$prefix)-\d{3}\b""").findAll(text).map { it.value }.toSet()
            assertTrue(known.containsAll(named), "${named - known}")
        }
        fun kind(s: String) = caseAreasFor(s).any { it.slug == "phone_call" }
        listOf("IncomingCall", "show the caller's name", "a dialer", "Call", "CallActivity add a button").forEach { assertTrue(kind(it), it) }
        listOf("make the api call twice", "call Ads.inter on Back", "dialog", "Editor", "Callback").forEach { assertTrue(!kind(it), it) }
    }

    @Test
    fun `only an app of that kind gets them, and its own set is listed`() {
        File(tmp, "settings.gradle.kts").writeText("include(\":app\")\n")
        val manifest = File(tmp, "app/src/main/AndroidManifest.xml").apply { parentFile.mkdirs(); writeText("<manifest><!-- android.permission.CALL_PHONE --></manifest>") }
        File(tmp, "app/build.gradle.kts").writeText("plugins { id(\"com.android.application\") }\n")
        scaffoldAi(assertNotNull(Project.find(tmp)), "v_1_0_alpha", null)
        val p = assertNotNull(Project.find(tmp))
        val calls = File(tmp, "${Project.AI_WORKSPACE}/${kindPath("phone_call")}")
        assertTrue(!calls.exists() && missingKinds(p).any { it.slug == "phone_call" })

        manifest.writeText("<manifest><uses-permission android:name=\"android.permission.CALL_PHONE\" /></manifest>")
        upgradeAi(p, File(tmp, Project.AI_WORKSPACE))
        assertTrue(calls.isFile && missingKinds(p).isEmpty())
        File(calls.parentFile, "photo_editor.md").writeText("# Photo editor apps\n\n### EDIT-001 — A very large photo\n\n**Priority:** P0\n")
        assertEquals("EDIT-001", findCases(caseFiles(p), "photo editor").single().second.id)
        assertEquals("CALL-009", findCases(caseFiles(p), "private unknown number").first().second.id)
    }

    @Test
    fun `a covered case names the one to read`() {
        assertEquals("TC-107", cases.first { it.id == "TC-024" }.coveredBy)
        assertEquals("TC-190 through TC-202", cases.first { it.id == "TC-058" }.coveredBy)
        assertNull(parseCases("x", "# X\n\n### APP-001 — Y\n").cases.single().coveredBy)
    }
}
