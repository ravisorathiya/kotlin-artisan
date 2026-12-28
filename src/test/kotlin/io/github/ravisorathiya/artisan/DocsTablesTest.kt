package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.PAGE_FILES
import io.github.ravisorathiya.artisan.core.Command
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class DocsTablesTest {
    private val dir: File = Files.createTempDirectory("docs-tables").toFile()
    private val sidebar = """
        |const SIDEBAR = [
        |  { text: 'The basics', section: 'basics', items: [
        |    { text: 'Theme', path: '/basics/theme', file: 'basics/theme.md' },
        |  ] },
        |  { text: 'Recipes', section: 'recipes', items: [
        |    { text: 'QA', path: '/recipes/qa', file: 'recipes/qa.md' },
        |  ] },
        |];
        |const FALLBACK_VERSION = 'v0.0.1';
        |""".trimMargin()

    private fun put(path: String, text: String) = File(dir, path).apply { parentFile.mkdirs() }.writeText(text)
    private fun command(name: String, usage: String = name, about: String = "x") = Command(name, usage, about) {}

    @AfterTest
    fun clean() {
        dir.deleteRecursively()
    }

    @Test
    fun `pipes and angle brackets are safe in a table`() {
        val table = DocsTables.indexTable(listOf(command("make:x", "make:x [a|b]", "Shot -> plans/<name>.md, `a <b> | c`")))
        assertContains(table, "| `make:x [a\\|b]` | Shot → plans/&lt;name&gt;.md, `a <b> \\| c` |")
    }

    @Test
    fun `a missing row is written back and the text around the table is kept`() {
        val sections = listOf("general", "phone", "generators", "checks", "open")
        put(DocsTables.INDEX, sections.joinToString("\n") { "## $it\n\n<!-- commands:$it -->\nold\n<!-- /commands -->\n\nafter $it" })
        put("README.md", "before\n<!-- commands:all -->\n<!-- /commands -->\nafter")
        put("docs/content/recipes/update.md", "<!-- commands:upgrade -->\n<!-- /commands -->\n")
        put("docs/app.js", sidebar)
        put("build.gradle.kts", "version = \"9.8.7\"\n")
        PAGE_FILES.forEach { put("src/main/resources/templates/dashboard/$it", "/* $it */\n") }
        put("docs/demo/dashboard/app.js", "/* old */\n")
        val commands = listOf(command("list"), command("make:app"), command("app:dark"))

        val first = DocsTables.generated(dir, commands)
        assertContains(first.getValue(DocsTables.INDEX), "### Build the app\n\n| Command | What it does |\n|---|---|\n| `make:app` | x |")
        assertContains(first.getValue(DocsTables.INDEX), "after general")
        assertContains(first.getValue("README.md"), "| **Build the app** | `make:app` |")
        assertContains(first.getValue("docs/app.js"), "'v9.8.7'")
        assertEquals("/* app.js */\n", first.getValue("docs/demo/dashboard/app.js"), "the demo is the template's page")

        first.forEach { (path, text) -> put(path, text) }
        assertEquals(first, DocsTables.generated(dir, commands), "a second run changes nothing")

        put(DocsTables.INDEX, first.getValue(DocsTables.INDEX).replace("| `make:app` | x |\n", ""))
        assertNotEquals(DocsTables.read(dir, DocsTables.INDEX), DocsTables.generated(dir, commands)[DocsTables.INDEX])
    }

    @Test
    fun `a command without a place is an error, not a lost command`() {
        assertFailsWith<IllegalArgumentException> { DocsTables.generated(dir, listOf(command("brew:tea"))) }
    }

    @Test
    fun `newPage makes one page and one sidebar line, last in its section`() {
        put("docs/app.js", sidebar)
        put("ai/src/main/java/ai/skill/docs_templates/module.md", "# {{title}}\n")
        DocsTables.newPage(dir, "basics/camera", "The user's camera", "module")

        assertEquals("# The user's camera\n", DocsTables.read(dir, "docs/content/basics/camera.md"))
        val line = "    { text: 'The user\\'s camera', path: '/basics/camera', file: 'basics/camera.md' },\n"
        assertContains(DocsTables.read(dir, "docs/app.js"), "file: 'basics/theme.md' },\n$line  ] },")

        assertFailsWith<IllegalArgumentException> { DocsTables.newPage(dir, "basics/camera", "Again", "module") }
        assertFailsWith<IllegalArgumentException> { DocsTables.newPage(dir, "nope/camera", "No section", "module") }
        assertFalse(File(dir, "docs/content/nope").exists())
    }
}
