package io.github.ravisorathiya.artisan

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Keeps README.md, docs/, CHANGELOG.md, the version and the :ai skill templates in step with the code.
 * When it fails, the message says which file to update. The checklist is in CLAUDE.md.
 */
class DocsSyncTest {
    /** Commands that don't need their own docs (internal or covered by another command's docs). */
    private val undocumented = setOf<String>()

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "build.gradle.kts").isFile && File(it, "README.md").isFile }
    private fun read(path: String) = File(root, path).readText().replace("\r\n", "\n")

    private fun commands(): List<String> = DocsTables.commands().map { it.name }.filter { it !in undocumented }

    @Test
    fun `the generated parts of the docs are up to date`() {
        val stale = DocsTables.generated(root).filter { (path, text) -> read(path) != text }.keys
        assertTrue(stale.isEmpty(), "Run ./gradlew docs: $stale differ from the Registry or the version")
    }

    /** The index page is generated, so it doesn't count: a command needs words of its own on its group's page. */
    @Test
    fun `every command is described on a docs commands page`() {
        val pages = File(root, "docs/content/commands").listFiles { f -> f.extension == "md" && f.name != "index.md" }!!.joinToString("\n") { it.readText() }
        val missing = commands().filter { !Regex("""(?<![\w:-])${Regex.escape(it)}(?![\w-])""").containsMatchIn(pages) }
        assertTrue(missing.isEmpty(), "Describe in docs/content/commands/<group>.md: $missing")
    }

    @Test
    fun `docs sidebar and pages match`() {
        val app = read("docs/app.js")
        val listed = Regex("""file:\s*'([^']+\.md)'""").findAll(app).map { it.groupValues[1] }.toSet()
        val content = File(root, "docs/content")
        val onDisk = content.walkTopDown().filter { it.isFile && it.extension == "md" }.map { it.relativeTo(content).invariantSeparatorsPath }.toSet()
        assertTrue((listed - onDisk).isEmpty(), "docs/app.js SIDEBAR points to missing pages: ${listed - onDisk}")
        assertTrue((onDisk - listed).isEmpty(), "Add to SIDEBAR in docs/app.js: ${onDisk - listed}")
    }

    @Test
    fun `changelog top entry is the build version`() {
        val version = Regex("""(?m)^version\s*=\s*"([^"]+)"""").find(read("build.gradle.kts"))?.groupValues?.get(1) ?: fail("no version in build.gradle.kts")
        val top = Regex("""(?m)^## (\d+\.\d+\.\d+)""").find(read("CHANGELOG.md"))?.groupValues?.get(1) ?: fail("no ## x.y.z in CHANGELOG.md")
        assertEquals(version, top, "build.gradle.kts version and the top CHANGELOG.md entry differ")
    }

    @Test
    fun `every skill template is listed in both READMEs`() {
        val dir = File(root, "src/main/resources/templates/ai/skill")
        val skills = dir.listFiles { f -> f.extension == "md" && f.name != "README.md" }!!.map { it.name }
        val skillReadme = File(dir, "README.md").readText()
        val aiReadme = read("src/main/resources/templates/ai/README.md")
        val missing = skills.filter { it !in skillReadme }.map { "skill/README.md: $it" } +
            skills.filter { it !in aiReadme }.map { "ai/README.md: $it" }
        assertTrue(missing.isEmpty(), "List the skill in: $missing")
    }

    /** project:update and its skill tell what a version asks of an existing project. Work without a version: upgrade/next.md. */
    @Test
    fun `every version since 0_24_0 has upgrade notes`() {
        val dir = "src/main/resources/templates/upgrade"
        val released = Regex("""(?m)^## (\d+\.\d+\.\d+)""").findAll(read("CHANGELOG.md")).map { it.groupValues[1] }.toList()
        val expected = released.take(released.indexOf("0.24.0") + 1).reversed()
        val listed = read("$dir/versions.txt").lines().filter { it.isNotBlank() }
        assertEquals(expected, listed, "One line per CHANGELOG version in $dir/versions.txt, oldest first")
        val missing = listed.filter { !File(root, "$dir/$it.md").isFile }
        assertTrue(missing.isEmpty(), "Write $dir/<version>.md (New, artisan does, By hand): $missing")
    }
}
