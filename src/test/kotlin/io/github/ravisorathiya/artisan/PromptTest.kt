package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.*
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.commands.CASE_FILES
import io.github.ravisorathiya.artisan.commands.aiTemplate
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** artisan prompt: what the words mean, which skills it names, and that skills, prompts and commands know each other. */
class PromptTest {
    private val tmp: File = createTempDirectory("artisan-prompt").toFile()

    @AfterTest
    fun cleanup() { tmp.deleteRecursively() }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }

    private fun app(): Project {
        write("settings.gradle.kts", listOf(":app", ":feature:gallery", ":feature:data", ":data").joinToString("\n") { "include(\"$it\")" })
        write("app/build.gradle.kts", "plugins { id(\"com.android.application\") }\nandroid { namespace = \"com.x\" }\ndependencies { implementation(project(\":feature:gallery\")); implementation(project(\":data\")); implementation(project(\":feature:data\")) }")
        for (m in listOf("feature/gallery", "feature/data", "data")) write("$m/build.gradle.kts", "plugins { id(\"com.android.library\") }\nandroid { namespace = \"com.x.${m.replace('/', '.')}\" }")
        write("app/src/main/AndroidManifest.xml", "<manifest><application><activity android:name=\"com.x.MainActivity\"/></application></manifest>")
        write("app/src/main/java/com/x/MainActivity.kt", "package com.x\nclass MainActivity : AppCompatActivity() { // FIXME later\n}")
        write("feature/gallery/src/main/AndroidManifest.xml", "<manifest><application><activity android:name=\"com.x.gallery.PhotoGalleryActivity\"/></application></manifest>")
        write("feature/gallery/src/main/java/com/x/gallery/PhotoGalleryActivity.kt", "package com.x.gallery\nclass PhotoGalleryActivity : AppCompatActivity()")
        return assertNotNull(Project.find(tmp))
    }

    private fun ask(p: Project, vararg words: String): Asked =
        healthInput(p).let { i -> asked(words.toList(), i, healthIssues(i)) { throw CliError("two: " + it.joinToString { f -> f.name }) } }

    private fun text(p: Project, vararg words: String): String? =
        healthInput(p).let { i -> promptFor(p, i, healthIssues(i), ask(p, *words), "now") }

    @Test
    fun `the first word finds an issue, an area, a screen or a module`() {
        val p = app()
        fun part(vararg w: String) = assertIs<About.Part>(ask(p, *w).about).name
        assertEquals("comments-fixme", assertIs<About.Issue>(ask(p, "comments-fixme").about).id)
        assertEquals("Code", assertIs<About.Area>(ask(p, "code").about).name)
        assertIs<About.Everything>(ask(p, "all").about)
        for (w in listOf("PhotoGalleryActivity", "photogallery", "photo-gallery", "photo_gallery", "PhotoGallery")) assertEquals("PhotoGalleryActivity", part(w))
        assertEquals("MainActivity", part("main"))
        assertEquals(":feature:gallery", part("gallery"), "the module, when no screen has that name")
        assertEquals(":data", part(":data"), "a full name is never two things")
        assertTrue("two: :feature:data, :data" == assertFailsWith<CliError> { ask(p, "data") }.message)
    }

    @Test
    fun `the rest is the task, quoted or not, and a sentence needs no name`() {
        val p = app()
        assertEquals("add a save button", ask(p, "main", "add a save button").task)
        assertEquals("add a save button", ask(p, "main", "add", "a", "save", "button").task)
        for (a in listOf(ask(p, "add a dark mode switch"), ask(p, "add", "a", "dark", "mode", "switch"))) {
            assertNull(a.about)
            assertEquals("add a dark mode switch", a.task)
        }
    }

    @Test
    fun `a mistyped name says which ones are close`() {
        val p = app()
        for (words in listOf(arrayOf("galery"), arrayOf("galery", "add a save button"))) {
            val e = assertFailsWith<CliError> { ask(p, *words) }.message!!
            assertTrue("called 'galery'" in e && "Did you mean: :feature:gallery" in e, e)
        }
        assertTrue("relase".let { assertFailsWith<CliError> { ask(p, it) }.message!! }.contains("Did you mean: release"))
        assertFalse("Did you mean" in assertFailsWith<CliError> { ask(p, "zzzzzz") }.message!!)
    }

    @Test
    fun `each kind of prompt`() {
        val p = app()
        assertTrue(text(p, "code")!!.startsWith("Fix 1 issue in the Android app "))
        assertNull(text(p, "ads"), "nothing wrong with the ads")
        assertTrue(text(p, "code", "sort the imports")!!.let { "## Its screens" in it && "- Run artisan check:health code." in it && it.endsWith("\nTask: sort the imports") })
        assertTrue(text(p, "comments-fixme", "keep the names")!!.endsWith("\n\nAlso: keep the names"))
        val main = text(p, "main", "add a save button")!!
        assertTrue(main.startsWith("You will work on the screen MainActivity in the Android app ") && "code on now." in main && main.endsWith("\nTask: add a save button"), main)
        assertTrue("artisan prompt <id>" in main && "- comments-fixme: " in main)
        val app = text(p, "add a dark mode switch")!!
        assertTrue(app.startsWith("You will work on the Android app ") && "- PhotoGalleryActivity: feature/gallery/" in app, app)
        assertTrue(listOf(main, app).none { "{time}" in it })
    }

    @Test
    fun `the skills an agent has installed, for the words of the task`() {
        val p = app()
        assertFalse("## Skills" in text(p, "main", "add a button")!!, "no skill in this project yet")
        installSkills(p, AGENT_SKILLS, listOf(SkillAgent.CODEX))
        val t = text(p, "main", "keep the favourites in the database")!!
        assertTrue("## Skills for this job\n- artisan-database: .agents/skills/artisan-database/SKILL.md\n- artisan-feature: " in t, t)
        assertTrue("- The app doesn't have this part yet: run artisan make:database first." in t, t)
        assertEquals(3, Regex("""(?m)^- artisan-[a-z-]+: \.agents""").findAll(t).count(), t)
        val path = Regex("""\.agents/\S+""").findAll(t).map { it.value }
        assertTrue(path.all { File(tmp, it).isFile })
        // nothing fits: the map of the app
        assertTrue("- artisan-app-map: " in text(p, "say hello")!!)
    }

    @Test
    fun `a prompt names the edge cases of the job, when the workspace has them`() {
        val p = app()
        assertTrue("Edge cases" !in text(p, "gallery", "add a search field").orEmpty())
        write("${Project.AI_WORKSPACE}/README.md", "# ws")
        for (f in CASE_FILES) write("${Project.AI_WORKSPACE}/$f", aiTemplate(f))
        val with = Project.find(tmp)!!
        val t = text(with, "gallery", "add a search field").orEmpty()
        assertTrue("## Edge cases to cover" in t && "ai/src/main/java/ai/test/cases/search.md" in t, t)
        assertTrue("artisan list:cases <words>" in text(with, "gallery", "make it blue").orEmpty())
    }

    @Test
    fun `words of real tasks find their skill`() {
        mapOf(
            "add a native ad at the bottom" to "wire-ad", "load the photos from our API" to "network", "keep favourites on the phone" to "database",
            "use our brand colour for the toolbar" to "theme", "ask for the camera" to "permission", "log an event when a photo is saved" to "analytics-events",
            "ship the new editor behind a flag" to "flags", "only premium users may open export" to "navigation", "lock the player to landscape" to "screen-pipeline",
            "build it from this Figma frame" to "figma-screen", "add a battery: reminders" to "new-battery", "sell a subscription" to "new-battery", "fix this crash" to "crash-hardening", "finish the artisan update" to "project-update",
        ).forEach { (task, skill) -> assertEquals(skill, skillsNamed(task).firstOrNull(), task) }
        // everyday words that are not about a skill
        for (task in listOf("add a save button", "address the feedback on the empty state", "show my photos in a grid")) assertEquals(emptyList(), skillsNamed(task), task)
    }

    // ---------- the pieces know each other ----------

    @Test
    fun `prompts name skills that exist`() {
        val names = AGENT_SKILLS.map { it.name }.toSet()
        assertEquals(emptySet(), SKILL_WORDS.keys + AREA_SKILLS.values - names)
        // every skill can be reached: by its words, by an area, or because a prompt always names it
        assertEquals(setOf("artisan", "app-map", "bootstrap", "firebase", "workflow"), names - SKILL_WORDS.keys - AREA_SKILLS.values.toSet())
    }

    @Test
    fun `every skill ends with what it is connected to, and all of it is real`() {
        val commands = DocsTables.commands().map { it.name }.toSet()
        for (s in AGENT_SKILLS.filter { it.name != "project-update" }) { // built from the notes of each version
            val text = templateText("ai/skill/${s.template}.md").replace("\r\n", "\n")
            Regex("""`artisan ([a-z]+(?::[a-z-]+)?)""").findAll(text).map { it.groupValues[1] }.filter { it !in commands && it !in GROUPS }.toList().let { assertEquals(emptyList(), it, s.name) }
            if (s.name == "artisan") continue // the way in: it explains the loop
            val end = text.substringAfter("\n## Connected\n", "")
            assertTrue(end.isNotEmpty() && "\n## " !in end, "${s.name}: Connected is its last section")
            for (row in listOf("Start from", "Commands", "Prove it", "Next to it")) assertTrue("\n| $row | " in end, "${s.name}: $row")
            for (link in Regex("""\]\((\w+)\.md\)""").findAll(end)) assertTrue(AGENT_SKILLS.any { it.template == link.groupValues[1] }, "${s.name}: ${link.value}")
        }
    }

    private companion object {
        /** `artisan app` picks from a group. */
        val GROUPS = setOf("app", "make", "check", "list", "open", "purge")
    }
}
