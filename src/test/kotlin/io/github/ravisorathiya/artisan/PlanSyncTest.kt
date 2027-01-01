package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.PLANS_END
import io.github.ravisorathiya.artisan.commands.PLANS_START
import io.github.ravisorathiya.artisan.commands.Stage
import io.github.ravisorathiya.artisan.commands.planDoc
import io.github.ravisorathiya.artisan.commands.planHeader
import io.github.ravisorathiya.artisan.commands.planHeaders
import io.github.ravisorathiya.artisan.commands.replacePlansRegion
import io.github.ravisorathiya.artisan.commands.setPlanStatus
import io.github.ravisorathiya.artisan.commands.shelvePlans
import io.github.ravisorathiya.artisan.commands.sortPlans
import io.github.ravisorathiya.artisan.commands.syncPlans
import io.github.ravisorathiya.artisan.project.Notes
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlanSyncTest {
    private val tmp: File = Files.createTempDirectory("artisan-plans").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }

    @Test
    fun `reads the new header`() {
        val f = write("plan/billing.md", "# make:billing\n\nVersion: 0.25.0\nWorkflow: v_0_17\nStatus: `[~] INSTALLED LOCALLY` (2026-12-12). Waiting.\nSummary: Premium turns off ads\n\n## Decisions\n")
        val h = planHeader("billing", f)
        assertEquals("make:billing", h.title)
        assertEquals("0.25.0", h.version)
        assertEquals("v_0_17", h.workflow)
        assertEquals("[~] INSTALLED LOCALLY", h.status)
        assertEquals('~', h.mark)
        assertEquals("Premium turns off ads", h.summary)
    }

    @Test
    fun `reads the older formats`() {
        val a = planHeader("deps", write("plan/deps.md", "# deps:outdated / deps:update — `[ ]` 0.29.0\n\n- step\n"))
        assertEquals("deps:outdated / deps:update", a.title)
        assertEquals("[ ]", a.status)
        assertEquals("0.29.0", a.version)
        val b = planHeader("old", write("plan/old.md", "# Old\n\nStatus: `[ ]` - Version/phase: v_1_2/phase_1\n"))
        assertEquals("v_1_2", b.workflow)
        assertNull(b.version)
        val note = planHeader("next", write("plan/next.md", "# Next: what to do\n\nRead this.\n"))
        assertNull(note.status)
    }

    @Test
    fun `a new plan has a header that parses`() {
        val h = planHeader("dark_mode", write("plan/dark_mode.md", planDoc("dark_mode", "v_1_4", "1.4.0")))
        assertEquals("Dark Mode", h.title)
        assertEquals("1.4.0", h.version)
        assertEquals("v_1_4", h.workflow)
        assertEquals("[ ]", h.status)
        assertNull(h.summary)
    }

    @Test
    fun `plan set rewrites only the status`() {
        val text = "# X\r\n\r\nVersion: 1.0.0\r\nStatus: `[~] INSTALLED LOCALLY` (2026-12-01). Waiting for the test.\r\n\r\n- [ ] Status: not this one\r\n"
        val out = setPlanStatus(text, Stage.PUBLISHED, "2026-12-12")
        assertEquals("# X\r\n\r\nVersion: 1.0.0\r\nStatus: `[x]` (2026-12-12). Waiting for the test.\r\n\r\n- [ ] Status: not this one\r\n", out)
        assertEquals("# Y\n\nStatus: `[~]` (2026-12-12)\n", setPlanStatus("# Y\n\nStatus: `[ ]`\n", Stage.BUILDING, "2026-12-12"))
        assertEquals("# Y\n\nStatus: `[-]` (2026-12-12) - Version/phase: v_1",
            setPlanStatus("# Y\n\nStatus: `[ ]` - Version/phase: v_1", Stage.BLOCKED, "2026-12-12"))
    }

    @Test
    fun `plan set adds a status line to an old plan`() {
        val out = setPlanStatus("# deps — `[ ]` 0.29.0\n\n- step\n", Stage.BUILDING, "2026-12-12")
        assertEquals("# deps\n\nStatus: `[~]` (2026-12-12)\n\n- step\n", out)
    }

    @Test
    fun `region replace keeps the rest and the line endings`() {
        val text = "# V\r\n\r\nintro\r\n\r\n$PLANS_START\r\n| old |\r\n$PLANS_END\r\n\r\noutro\r\n"
        val out = replacePlansRegion(text, listOf("| new |"))
        assertEquals("# V\r\n\r\nintro\r\n\r\n$PLANS_START\r\n| new |\r\n$PLANS_END\r\n\r\noutro\r\n", out)
    }

    @Test
    fun `no markers appends a plans section`() {
        val out = replacePlansRegion("# V\n\ntext\n\n", listOf("| t |"))
        assertEquals("# V\n\ntext\n\n## Plans\n\n$PLANS_START\n| t |\n$PLANS_END\n", out)
    }

    @Test
    fun `sync writes the overview and master from the headers`() {
        write("plan/MASTER_OVERVIEW.md", "# Plans\n\nkeep me\n\n$PLANS_START\n$PLANS_END\n")
        write("plan/next.md", "# Next\n\nnotes only\n")
        write("plan/b.md", "# B\n\nVersion: 0.10.0\nStatus: `[ ]`\nSummary: second | piped\n")
        write("plan/a.md", "# A\n\nVersion: 0.9.1\nStatus: `[x]`\n")
        write("plan/c.md", "# C\n\nVersion: (internal)\nWorkflow: v_0_1\nStatus: `[x]`\nSummary: old one\n")
        write("workflow/v_0_1/overview.md", "# v0.1\n")
        write("workflow/v_0_2/overview.md", "# v0.2\n\nhand written\n")
        val notes = Notes(tmp)
        val changed = syncPlans(notes).map { it.name to it.parentFile.name }
        assertEquals(setOf("overview.md" to "v_0_1", "overview.md" to "v_0_2", "MASTER_OVERVIEW.md" to "plan"), changed.toSet())
        val v2 = File(tmp, "workflow/v_0_2/overview.md").readText()
        assertTrue(v2.startsWith("# v0.2\n\nhand written\n\n## Plans\n"))
        assertTrue("| 0.9.1 | A | [a.md](../../plan/a.md) | `[x]` |\n| 0.10.0 | second \\| piped | [b.md](../../plan/b.md) | `[ ]` |" in v2, v2)
        assertTrue("c.md" !in v2)
        assertTrue("| (internal) | old one | [c.md](../../plan/c.md) | `[x]` |" in File(tmp, "workflow/v_0_1/overview.md").readText())
        val master = File(tmp, "plan/MASTER_OVERVIEW.md").readText()
        assertTrue(master.startsWith("# Plans\n\nkeep me\n"))
        assertTrue("[next.md]" !in master)
        assertEquals(listOf("c", "a", "b"), sortPlans(notes.planHeaders()).map { it.name })
        assertTrue(syncPlans(notes).isEmpty(), "a second sync changes nothing")
        assertTrue(shelvePlans(notes).isEmpty(), "a flat plan/ stays flat")
    }

    @Test
    fun `with folders a plan moves to the one of its stage and its links follow`() {
        write("plan/MASTER_OVERVIEW.md", "# Plans\n\n$PLANS_START\n$PLANS_END\n")
        write("plan/next.md", "# Next\n\n[a](a.md) then [b](b.md#steps), [skill](../skill/x.md), [gone](gone.md)\n")
        write("plan/a.md", "# A\r\n\r\nVersion: 0.1.0\r\nStatus: `[x]`\r\n\r\n[b](b.md) [next](next.md) [skill](../skill/x.md) [web](https://a.b/c.md)\r\n")
        write("plan/b.md", "# B\n\nVersion: 0.2.0\nStatus: `[ ]`\n")
        write("plan/c.md", "# C\n\nVersion: 0.3.0\nStatus: `[~]`\n")
        write("plan/ideas/d.md", "# D\n\nStatus: `[ ]`\n")
        write("plan/bundle/overview.md", "# Bundle\n\nStatus: `[x]`\n")
        write("skill/x.md", "# X\n\n[a](../plan/a.md)\n")
        File(tmp, "plan/delivered").mkdirs()
        val notes = Notes(tmp)
        assertEquals(setOf("a.md" to "delivered", "b.md" to "queue"), shelvePlans(notes).map { (_, to) -> to.name to to.parentFile.name }.toSet())
        assertFalse(File(tmp, "plan/a.md").exists())
        assertEquals("# Next\n\n[a](delivered/a.md) then [b](queue/b.md#steps), [skill](../skill/x.md), [gone](gone.md)\n", File(tmp, "plan/next.md").readText())
        assertTrue("\r\n[b](../queue/b.md) [next](../next.md) [skill](../../skill/x.md) [web](https://a.b/c.md)\r\n" in File(tmp, "plan/delivered/a.md").readText())
        assertTrue("[a](../plan/delivered/a.md)" in File(tmp, "skill/x.md").readText())
        assertEquals(setOf("a", "b", "bundle", "c", "d", "next"), notes.planHeaders().map { it.name }.toSet() + "next")
        syncPlans(notes)
        val master = File(tmp, "plan/MASTER_OVERVIEW.md").readText()
        assertTrue("### Queue (1)\n\n| Plan | Version | Status |\n|---|---|---|\n| [b.md](queue/b.md) | 0.2.0 | `[ ]` |\n\n### Ideas (1)" in master, master)
        assertTrue("### On the table (2)" in master && "[bundle/](bundle/overview.md)" in master && "[a.md](delivered/a.md)" in master, master)
        assertTrue(shelvePlans(notes).isEmpty() && syncPlans(notes).isEmpty(), "a second run changes nothing")
        // an idea that gets built goes on the table
        File(tmp, "plan/ideas/d.md").let { it.writeText(setPlanStatus(it.readText(), Stage.BUILDING, "2026-12-31")) }
        shelvePlans(notes)
        assertTrue(File(tmp, "plan/d.md").isFile)
    }
}
