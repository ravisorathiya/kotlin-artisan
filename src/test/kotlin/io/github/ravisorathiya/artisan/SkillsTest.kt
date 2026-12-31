package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.AGENTS_BLOCK_START
import io.github.ravisorathiya.artisan.commands.AGENT_SKILLS
import io.github.ravisorathiya.artisan.commands.SkillAgent
import io.github.ravisorathiya.artisan.commands.SkillFileState
import io.github.ravisorathiya.artisan.commands.agentsBlock
import io.github.ravisorathiya.artisan.commands.installSkills
import io.github.ravisorathiya.artisan.commands.installedSkillFiles
import io.github.ravisorathiya.artisan.commands.planPurgeRun
import io.github.ravisorathiya.artisan.commands.shouldAskBefore
import io.github.ravisorathiya.artisan.commands.skillState
import io.github.ravisorathiya.artisan.commands.skillsFor
import io.github.ravisorathiya.artisan.commands.withAgentsBlock
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkillsTest {
    private val tmp: File = Files.createTempDirectory("artisan-skills").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun project(vararg modules: String): Project {
        File(tmp, "settings.gradle.kts").writeText(modules.joinToString("") { "include(\"$it\")\n" })
        for (m in modules) File(tmp, m.trimStart(':').replace(':', '/')).mkdirs()
        return assertNotNull(Project.find(tmp))
    }

    private fun names(p: Project) = skillsFor(p).map { it.name }.toSet()

    @Test
    fun `only the skills for the modules the project has`() {
        val plain = names(project(":app"))
        assertEquals(setOf("artisan", "permission", "crash-hardening", "r8-keep", "dependency-update", "upgrade", "release-build"), plain)

        val app = names(project(":app", ":core:platform:base", ":core:platform:bootstrap"))
        assertTrue(setOf("app-map", "feature", "bootstrap", "theme", "testing").all { it in app }, app.toString())
        assertFalse("ads" in app)

        val ads = names(project(":app", ":core:integration:firebase", ":core:integration:ads"))
        assertTrue(setOf("firebase", "analytics-events", "logging", "ads", "wire-ad", "remote-keys").all { it in ads }, ads.toString())

        assertEquals(AGENT_SKILLS.size, skillsFor(project(":app"), all = true).size)
    }

    @Test
    fun `artisan first - every agent is told to look for a command before writing by hand`() {
        val p = project(":app")
        installSkills(p, skillsFor(p), SkillAgent.entries)

        val agents = File(tmp, "AGENTS.md").readText()
        assertTrue(agents.indexOf("**artisan first.**") in 0 until agents.indexOf("artisan-artisan/SKILL.md"), agents)
        for (agent in SkillAgent.entries) {
            val text = agent.file(tmp, AGENT_SKILLS.first { it.name == "artisan" }).readText()
            assertTrue("Use first, before writing files by hand" in text.substringBefore("artisan:managed"), "$agent")
            for (c in listOf("app", "screen", "feature", "guard", "pipe", "firebase", "ads", "database", "network", "lang")) {
                assertTrue("make:$c" in text, "$agent: the artisan skill doesn't list make:$c")
            }
        }
    }

    @Test
    fun `writes each agent's format, links between installed skills, and a second run changes nothing`() {
        val p = project(":app", ":core:integration:firebase", ":core:integration:ads")
        val first = installSkills(p, skillsFor(p), SkillAgent.entries)
        assertTrue(first.all { it.second == SkillFileState.ADDED }, first.toString())

        val claude = File(tmp, ".claude/skills/artisan-wire-ad/SKILL.md").readText()
        assertTrue(claude.startsWith("---\nname: artisan-wire-ad\ndescription: \""), claude.take(80))
        assertTrue("](../artisan-ads/SKILL.md)" in claude && "](ads.md)" !in claude)
        assertTrue(skillState(claude).second)
        assertTrue(File(tmp, ".agents/skills/artisan-ads/SKILL.md").isFile)

        val cursor = File(tmp, ".cursor/rules/artisan-wire-ad.mdc").readText()
        assertTrue(cursor.startsWith("---\ndescription: \"") && "alwaysApply: false\n---\n" in cursor)
        assertTrue("](artisan-ads.mdc)" in cursor)

        val agents = File(tmp, "AGENTS.md").readText()
        assertTrue(AGENTS_BLOCK_START in agents && "`.agents/skills/artisan-ads/SKILL.md`" in agents)

        val second = installSkills(p, skillsFor(p), SkillAgent.entries)
        assertTrue(second.all { it.second == SkillFileState.SAME }, second.filter { it.second != SkillFileState.SAME }.toString())
    }

    @Test
    fun `an edited skill is kept and the new text goes next to it, an unedited old one is replaced`() {
        val p = project(":app")
        installSkills(p, skillsFor(p), listOf(SkillAgent.CLAUDE))
        val edited = File(tmp, ".claude/skills/artisan-permission/SKILL.md")
        // edited from an older template (a current one has nothing new to merge)
        edited.writeText(io.github.ravisorathiya.artisan.commands.renderSkill("---\nname: artisan-permission\n---\n", "# old\n") + "\n## Our own rule\n")
        val old = File(tmp, ".claude/skills/artisan-artisan/SKILL.md")
        old.writeText(io.github.ravisorathiya.artisan.commands.renderSkill("---\nname: artisan-artisan\ndescription: \"old\"\n---\n", "# old\n"))

        val r = installSkills(p, skillsFor(p), listOf(SkillAgent.CLAUDE)).toMap()
        assertEquals(SkillFileState.NEW_COPY, r[File(edited.parentFile, "SKILL.md.new")])
        assertTrue(edited.readText().endsWith("## Our own rule\n"))
        assertEquals(SkillFileState.UPDATED, r[old])
        assertTrue("# Skill: Use artisan in this project" in old.readText())
    }

    @Test
    fun `the AGENTS md block is replaced in place and removed cleanly`() {
        val block = agentsBlock(AGENT_SKILLS.take(2))
        val mine = "# Our agents\n\nUse tabs.\n"
        val withBlock = withAgentsBlock(mine, block)
        assertTrue(withBlock.startsWith(mine.trimEnd()) && withBlock.endsWith("<!-- /artisan:skills -->\n"))
        val updated = withAgentsBlock(withBlock + "\nAfter.\n", agentsBlock(AGENT_SKILLS.take(3)))
        assertTrue(updated.endsWith("\nAfter.\n") && "artisan-${AGENT_SKILLS[2].name}" in updated)
        assertEquals(withBlock, withAgentsBlock(withBlock, block))
        assertEquals(mine, withAgentsBlock(withBlock, null))
    }

    @Test
    fun `CLAUDE md and AGENTS md say this is an artisan project, and your own text stays`() {
        val mine = "# Our app\n\nUse tabs.\n"
        val claude = File(tmp, "CLAUDE.md").apply { writeText(mine) }
        val p = project(":app")
        installSkills(p, skillsFor(p), SkillAgent.entries)
        for (f in listOf(claude, File(tmp, "AGENTS.md"))) assertTrue("not Laravel's `php artisan`" in f.readText(), f.name)
        assertTrue(claude.readText().startsWith(mine.trimEnd()))
        assertFalse("SKILL.md`:" in claude.readText(), "Claude Code finds its skills by itself")
        assertFalse("keep the workflow" in claude.readText(), "no workspace, no workflow rules")

        val all = agentsBlock(AGENT_SKILLS)
        assertTrue("You keep the workflow, not the developer" in all && "artisan list:cases <area>" in all)

        val purge = planPurgeRun(p, listOf("skills"))
        assertEquals(mine, purge.texts[claude])
        assertTrue(File(tmp, "AGENTS.md") in purge.plans.single().delete)
    }

    @Test
    fun `a CLAUDE md that reads AGENTS md is left alone`() {
        val claude = File(tmp, "CLAUDE.md").apply { writeText("@AGENTS.md\n") }
        val p = project(":app")
        installSkills(p, skillsFor(p), SkillAgent.entries)
        assertEquals("@AGENTS.md\n", claude.readText())
        assertTrue(AGENTS_BLOCK_START in File(tmp, "AGENTS.md").readText())
    }

    @Test
    fun `purge skills deletes the installed skills and only artisan's part of AGENTS md`() {
        val p = project(":app")
        File(tmp, "AGENTS.md").writeText("# Our agents\n\nUse tabs.\n")
        installSkills(p, skillsFor(p), SkillAgent.entries)
        val run = planPurgeRun(p, listOf("skills"))
        val plan = run.plans.single()
        assertEquals(installedSkillFiles(tmp).toSet() + File(tmp, "CLAUDE.md"), plan.delete.toSet())
        assertEquals("# Our agents\n\nUse tabs.\n", run.texts[File(tmp, "AGENTS.md")])
    }

    @Test
    fun `the update offer comes before a generator only, for a newer version not turned down`() {
        assertTrue(shouldAskBefore("make:app", "0.26.0", "0.25.0", null, canAsk = true))
        assertTrue(shouldAskBefore("install:skills", "0.26.0", "0.25.0", "0.25.5", canAsk = true))
        assertFalse(shouldAskBefore("make:app", "0.26.0", "0.25.0", "0.26.0", canAsk = true), "said no to this version")
        assertFalse(shouldAskBefore("make:app", "0.26.0", "0.25.0", null, canAsk = false), "-y, scripts, agents")
        assertFalse(shouldAskBefore("app:install", "0.26.0", "0.25.0", null, canAsk = true), "not a generator")
        assertFalse(shouldAskBefore("make:app", "0.25.0", "0.25.0", null, canAsk = true))
        assertTrue(shouldAskBefore("make:app", "0.10.0", "0.9.1", null, canAsk = true))
        assertFalse(shouldAskBefore("make:app", null, "0.25.0", null, canAsk = true))
        assertFalse(shouldAskBefore("make:app", "0.26.0", "dev", null, canAsk = true))
    }
}
