package io.github.ravisorathiya.artisan

import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every link between docs pages arrives: the page exists, and so does the heading after the second `#`. */
class DocsLinksTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "docs/app.js").isFile }
    private val app = DocsTables.read(root, "docs/app.js")

    /** Page path (`/basics/theme`) to its file; pages read from the repo (`remote:`) have none. */
    private val pages: Map<String, String?> = Regex("""path: '([^']+)', (file|remote): '([^']+)'""").findAll(app.substringBefore("const PAGES"))
        .associate { m -> m.groupValues[1] to m.groupValues[3].takeIf { m.groupValues[2] == "file" } }

    private fun text(file: String) = DocsTables.read(root, "docs/content/$file")
    private fun prose(text: String) = text.replace(Regex("""(?ms)^\s*```.*?^\s*```\s*$"""), "")

    /** The ids app.js gives a page's headings (its `slug`, and `-1`, `-2` for repeats). */
    private fun headings(file: String): Set<String> {
        val seen = mutableMapOf<String, Int>()
        return Regex("""(?m)^#{1,6} (.+)$""").findAll(prose(text(file))).map { m ->
            val id = m.groupValues[1].replace(Regex("""\[([^\]]*)]\([^)]*\)"""), "$1").lowercase()
                .replace(Regex("""[`'"]"""), "").replace(Regex("""[^\p{L}\p{N}]+"""), "-").trim('-').ifEmpty { "section" }
            val n = seen.merge(id, 0) { old, _ -> old + 1 }!!
            if (n == 0) id else "$id-$n"
        }.toSet()
    }

    private fun broken(target: String): Boolean {
        val path = target.substringBefore('#')
        val anchor = target.substringAfter('#', "")
        if (path !in pages) return true
        return anchor.isNotEmpty() && pages[path]?.let { anchor !in headings(it) } == true
    }

    @Test
    fun `every link in a page arrives`() {
        val bad = pages.values.filterNotNull().flatMap { file ->
            val text = prose(text(file))
            Regex("""(?:]\(|href=")#(/[^)"]*)""").findAll(text).map { it.groupValues[1] }.filter(::broken).map { "$file -> #$it" } +
                Regex("""]\(#([^/)][^)]*)\)""").findAll(text).map { it.groupValues[1] }.filter { it !in headings(file) }.map { "$file -> #$it" }
        }
        assertTrue(bad.isEmpty(), "Broken links in docs/content: $bad")
    }

    @Test
    fun `every automatic link and every moved heading arrives`() {
        val maps = listOf("TERMS", "MOVED").associateWith { app.substringAfter("const $it = {").substringBefore("\n};") }
        val targets = maps.mapValues { (_, body) -> Regex("""': '(/[^']+)'""").findAll(body).map { it.groupValues[1] }.toList() }
        assertTrue(targets.values.all { it.isNotEmpty() }, "TERMS or MOVED not found in docs/app.js")
        val bad = targets.flatMap { (map, list) -> list.filter(::broken).map { "$map -> $it" } }
        assertTrue(bad.isEmpty(), "Broken targets in docs/app.js: $bad")
    }

    /** Search engines read docs/<page>/index.html, which site/pages.js writes from the Markdown. */
    @Test
    fun `every page has its own address, and it is up to date`() {
        val seo = app.substringAfter("const SEO = {").substringBefore("\n};")
        val bad = pages.flatMap { (path, file) ->
            val html = File(root, "docs$path/index.html").takeIf { it.isFile }?.readText().orEmpty()
            listOfNotNull(
                "$path has no line in SEO (docs/app.js)".takeIf { "'$path': [" !in seo },
                "docs$path/index.html is missing or old".takeIf { html.isEmpty() || file != null && "$file ${hash(text(file))} -->" !in html },
            )
        }
        assertTrue(bad.isEmpty(), "Run: cd site && npm ci && npm run pages. $bad")
    }

    private fun hash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }.take(12)

    @Test
    fun `every live demo is a real command, and every live block has its demos`() {
        val demos = Regex("""(?m)^  '([^']+)': \{ out:""").findAll(DocsTables.read(root, "docs/live.js")).map { it.groupValues[1] }.toSet()
        assertTrue(demos.isNotEmpty(), "DEMOS not found in docs/live.js")
        val names = DocsTables.commands().map { it.name }.toSet()
        val unknown = demos.filter { it.substringBefore(' ') !in names }
        assertTrue(unknown.isEmpty(), "docs/live.js plays commands artisan doesn't have: $unknown")
        val missing = pages.values.filterNotNull().flatMap { file ->
            Regex("""(?ms)^```live\n(.*?)\n```""").findAll(text(file)).flatMap { it.groupValues[1].lines() }.filter { it !in demos }.map { "$file: $it" }
        }
        assertTrue(missing.isEmpty(), "Add these to DEMOS in docs/live.js: $missing")
    }

    @Test
    fun `the home page's banner runs only real commands`() {
        val names = DocsTables.commands().map { it.name }.toSet()
        val run = Regex("""cmd: 'artisan ([a-z:-]+)""").findAll(DocsTables.read(root, "docs/home.js")).map { it.groupValues[1] }.toSet()
        assertTrue(run.size >= 4, "FRIENDS not found in docs/home.js")
        assertTrue((run - names).isEmpty(), "docs/home.js runs commands artisan doesn't have: ${run - names}")
    }

    /** See It Run (docs/run.js) has no Markdown: its commands play a demo, and "Read more" arrives. */
    @Test
    fun `everything on See It Run plays and leads somewhere`() {
        val demos = Regex("""(?m)^  '([^']+)': \{ out:""").findAll(DocsTables.read(root, "docs/live.js")).map { it.groupValues[1] }.toSet()
        val rows = Regex("""\{ cmd: '([^']+)', say: '(?:[^'\\]|\\.)+', page: '([^']+)' }""").findAll(DocsTables.read(root, "docs/run.js"))
            .map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertTrue(rows.size > 25, "RUN_GROUPS not found in docs/run.js")
        assertEquals(emptyList(), rows.map { it.first }.filter { it !in demos }, "Add these to DEMOS in docs/live.js")
        assertEquals(emptyList(), rows.map { it.second }.filter(::broken), "Broken pages in docs/run.js")
        val page = File(root, "docs/run/index.html").takeIf { it.isFile }?.readText().orEmpty().replace("&quot;", "\"")
        assertEquals(emptyList(), rows.map { it.first }.filter { "artisan $it</code>" !in page }, "Run: cd site && npm run pages")
    }

    /** `artisan make:x` in a page's text: a command that doesn't exist sends a reader to an error. */
    @Test
    fun `the building blocks page names only real commands`() {
        val names = DocsTables.commands().map { it.name }.toSet()
        val named = Regex("""artisan ([a-z]+(?::[a-z-]+)?)\b""").findAll(text("architecture/building-blocks.md"))
            .map { it.groupValues[1] }.filter { ':' in it || it in setOf("find", "about") }.toSet()
        assertTrue(named.size > 5, "no commands found on the page")
        assertTrue((named - names).isEmpty(), "Not artisan commands: ${named - names}")
    }

    /** A heading in `code` on the Troubleshooting page is a message: it must still be in artisan's source or its templates. */
    @Test
    fun `every message on the troubleshooting page still exists, and so does every command`() {
        val page = text("recipes/troubleshooting.md")
        val messages = Regex("""(?m)^### `([^`]+)`$""").findAll(page).map { it.groupValues[1] }.toList()
        assertTrue(messages.size >= 12, "Only ${messages.size} messages found")
        val source = File(root, "src/main").walk().filter { it.isFile && it.extension in setOf("kt", "stub") }.map { it.readText() }.toList()
        assertEquals(emptyList(), messages.filter { m -> source.none { m in it } }, "No longer in src/main: change the heading to today's message")
        val names = DocsTables.commands().map { it.name }.toSet()
        val named = Regex("""(?ms)^```sh\n(.*?)^```|`(artisan [^`\n]+)`""").findAll(page).flatMap { it.value.trim('`').lines() }
            .mapNotNull { Regex("""^(?:\S+=\S+ )?artisan ([a-z:-]+)""").find(it)?.groupValues?.get(1) }.toSet()
        assertTrue(named.size > 8, "no commands found on the page")
        assertEquals(emptySet(), named - names, "Not artisan commands")
    }

    /** The same section in the same shape on every page that has one: the reader learns where to look. */
    @Test
    fun `every What it affects table has the same columns and real commands`() {
        val names = DocsTables.commands().map { it.name }.toSet()
        val sections = pages.values.filterNotNull().filter { it.startsWith("integrations/") || it.startsWith("basics/") || it.startsWith("architecture/") }
            .associateWith { text(it) }.filterValues { "\n## What it affects\n" in it }
            .mapValues { (_, t) -> t.substringAfter("\n## What it affects\n").substringBefore("\n## ") }
        val must = listOf("integrations/ads.md", "integrations/firebase.md", "integrations/remote-config.md", "basics/screens.md", "basics/database.md", "basics/languages.md", "basics/theme.md")
        assertEquals(emptyList(), must - sections.keys, "These lost their What it affects section")
        for ((page, section) in sections) {
            val table = section.lines().filter { it.startsWith("|") }
            assertEquals("| You change | It also changes | Look at it with |", table.firstOrNull(), page)
            assertEquals(emptyList(), table.filter { it.count { c -> c == '|' } != 4 }, "$page: three columns")
            val named = Regex("""`artisan ([a-z:-]+)""").findAll(section).map { it.groupValues[1] }.toSet()
            assertEquals(emptySet(), named - names, "$page: not artisan commands")
        }
    }

    /** "Keep a Project Up to Date": the sidebar's names and groups, and the title of each page. */
    @Test
    fun `every title is in title case`() {
        val small = setOf("a", "an", "the", "and", "or", "to", "of", "in", "on", "for", "with", "over", "by", "at", "from", "as", "but")
        fun wrong(title: String) = title.split(" ").withIndex().any { (i, w) -> w.first().isLowerCase() && (i == 0 || w !in small) }
        val js = File("docs/app.js").readText().substringAfter("const SIDEBAR").substringBefore("const PAGES")
        val names = Regex("""text: '([^']+)'""").findAll(js).map { it.groupValues[1] }.toList()
        val titles = File("docs/content").walk().filter { it.extension == "md" }
            .map { it.readLines().first { l -> l.startsWith("# ") }.removePrefix("# ") }.toList()
        assertTrue(names.size > 40 && titles.size > 40, "SIDEBAR or the pages moved")
        assertEquals(emptyList(), (names + titles).filter(::wrong), "Title Case, please")
    }

    /** `::: agent` is a reminder, not a second explanation: one per page, never on a concept page, one line that runs. */
    @Test
    fun `every agent box is one real command, once on a page`() {
        val names = DocsTables.commands().map { it.name }.toSet()
        val block = Regex("""(?ms)^::: agent[^\r\n]*\r?\n(.*?)^:::""")
        val boxes = File("docs/content").walk().filter { it.extension == "md" }
            .associate { it.invariantSeparatorsPath.substringAfter("content/") to block.findAll(it.readText()).map { m -> m.groupValues[1] }.toList() }.filterValues { it.isNotEmpty() }
        assertTrue(boxes.size >= 10, "Only ${boxes.keys}")
        assertEquals(emptySet(), boxes.filter { (page, list) -> list.size > 1 || page.startsWith("architecture/") }.keys)
        for ((page, list) in boxes) {
            val lines = list.single().lines().map { it.trim() }.filter { it.startsWith("artisan ") }
            assertEquals(1, lines.size, page)
            assertTrue(lines.single().split(' ')[1] in names, "$page: ${lines.single()}")
        }
    }

    /** `::: picture` teaches an idea with something from daily life: short, and without code. */
    @Test
    fun `every picture is short and has no code in it`() {
        val block = Regex("""(?ms)^::: picture[^\r\n]*\r?\n(.*?)^:::""")
        val pictures = File("docs/content").walk().filter { it.extension == "md" }
            .flatMap { f -> block.findAll(f.readText()).map { f.name to it.groupValues[1].trim() } }.toList()
        assertTrue(pictures.size >= 18, "Only ${pictures.size} pictures found")
        assertEquals(emptyList(), pictures.filter { (_, text) -> '`' in text || text.split(Regex("\\s+")).size > 50 })
    }
}
