package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.*
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the dashboard says to change: the right line, and the issue is gone after doing exactly that. */
class HealthFixTest {
    private val tmp = createTempDirectory("health-fix").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text.trimIndent() + "\n") }
    private fun read(path: String) = File(tmp, path).readText()
    private fun project() = assertNotNull(Project.find(tmp))
    private fun health() = project().let { p -> healthInput(p).let { withGuides(p, it, healthIssues(it)) } }.associateBy { it.id }
    private fun Map<String, HealthIssue>.guide(id: String) = assertNotNull(assertNotNull(this[id], "$id isn't in $keys").guide, "$id has no guide")
    private fun FixStep.lines(kind: Kind) = code.filter { it.kind == kind }.map { it.text.trim() }

    /** Does what the steps show, the way a person would: takes the old lines out, puts the new ones in. */
    private fun follow(steps: List<FixStep>) = steps.filter { it.file.isNotEmpty() }.groupBy { it.file }.forEach { (path, list) ->
        val f = File(tmp, path)
        val lines = f.readLines()
        val gone = mutableSetOf<Int>()
        val new = mutableMapOf<Int, MutableList<String>>()
        for (s in list) {
            var at = 0
            for (c in s.code) {
                if (c.kind != Kind.IN) c.n?.let { at = it }
                if (c.kind == Kind.OUT) { gone += c.n!!; assertEquals(lines[c.n!! - 1], c.text, "the old line is the file's own") }
                if (c.kind == Kind.IN) new.getOrPut(at) { mutableListOf() } += c.text
            }
        }
        f.writeText((new[0].orEmpty() + lines.flatMapIndexed { i, l -> (if (i + 1 in gone) emptyList() else listOf(l)) + new[i + 1].orEmpty() }).joinToString("\n") + "\n")
    }

    private fun app() {
        write("settings.gradle.kts", """
            include(":app", ":ai", ":lost")
            include(":config")
            include(":core:platform:base")
            include(":core:integration:firebase", ":ads")
            include(":feature:a")
            include(":feature:b")
            include(":data")
            include(":x", ":y")
        """)
        write("app/build.gradle.kts", """
            plugins { id("com.android.application") }
            android { namespace = "com.x" }
            dependencies {
                implementation(project(":feature:a"))
                implementation(project(":ads"))
                implementation(project(":config"))
                implementation(project(":core:platform:base"))
                implementation(project(":core:integration:firebase"))
                implementation(project(":x"))
            }
        """)
        write("feature/a/build.gradle.kts", "dependencies {\n    // project(\":feature:b\") was here\n    implementation(project(\":feature:b\"))\n}")
        write("x/build.gradle.kts", "dependencies { implementation(project(\":y\")) }")
        write("y/build.gradle.kts", "dependencies {\n    api(project(\":x\"))\n}")
        listOf("feature/b", "lost", "ads", "data", "config", "core/platform/base", "core/integration/firebase").forEach { write("$it/build.gradle.kts", "dependencies {\n}") }
        write("ai/src/main/java/ai/README.md", "")
        write("config/src/main/java/com/x/config/app.kt", """
            package com.x.config
            object AppConfig {
                // password = "hunter22"
                const val EVENT_BOX = true   // the box
                const val LIVE_ADS = !EVENT_BOX
            }
        """)
        write("config/src/main/java/com/x/config/ads.kt", "package com.x.config\nobject AdsConfig {\n    const val APP_ID_LIVE = \"\"\n}")
        write("core/integration/firebase/src/main/java/com/x/firebase/remote/RemoteValue.kt", "package com.x.firebase.remote")
        write("core/integration/firebase/src/main/java/com/x/firebase/remote/AdsConstant.kt", """
            package com.x.firebase.remote
            object AdsConstant {
                var homeAd by remoteAdUnit(
                    test = TestAdIds.native,
                    live = ""
                )
                var okAd by remoteAdUnit(test = TestAdIds.native, live = "ca-app-pub-1/2")
                var mainAd by remoteAdUnit(test = TestAdIds.native, live = "")
            }
        """)
        write("ads/src/main/java/com/x/ads/AdPlacements.kt", """
            object AdPlacements {
                val home = Placement.native(
                    name = "home",
                    size = NativeSize.SMALL,
                    unit = { AdsConstant.homeAd },
                    show = { AdsConstant.showHome },
                )   // Home
                val main = Placement.banner(name = "main", unit = { AdsConstant.mainAd }, show = { AdsConstant.showMain })
            }
        """)
        write("app/src/main/AndroidManifest.xml", """<manifest><application><activity android:name=".MainActivity" /><activity android:name=".ui.PhotoEditorActivity" /></application></manifest>""")
        write("app/src/main/java/com/x/MainActivity.kt", """
            package com.x
            class MainActivity {
                // FIXME later
                fun a() {
                    Ads.banner(this, AdPlacements.main, v)
                    firebaseEvent("main_open")
                    // firebaseEvent("main_this_is_far_too_long_for_us")
                    firebaseEvent("main_this_is_far_too_long_for_us")
                }
            }
        """)
        write("app/src/main/java/com/x/ui/PhotoEditorActivity.kt", "package com.x.ui\nclass PhotoEditorActivity { fun a() = firebaseEvent(\"photo_open\") }")
        write("app/src/main/java/com/x/navigation/routes.kt", "package com.x.navigation\nimport com.x.MainActivity\nval appRoutes = routes {\n    Routes.MAIN opens MainActivity::class\n    Routes.LOST opens MainActivity::class\n}")
        write("core/platform/base/src/main/java/com/x/base/nav/Routes.kt", "package com.x.base.nav\nobject Routes {\n    const val MAIN = \"main\"\n    const val PHOTO_EDITOR = \"photo_editor\"\n    const val GONE = \"gone\"\n}")
        write("app/src/main/java/com/x/boot/Providers.kt", "package com.x.boot\nimport com.x.MineServiceProvider\nobject Providers {\n    fun all(app: Context) = listOf(\n        MineServiceProvider(app),\n        // artisan adds a provider here\n    )\n}")
        write("app/src/main/java/com/x/MineServiceProvider.kt", "package com.x\nclass MineServiceProvider(private val app: Context) : ServiceProvider { override fun register() { bind<C> { D() } } }")
        write("data/src/main/java/com/x/data/DataServiceProvider.kt", "package com.x.data\nclass DataServiceProvider(private val app: Context) : ServiceProvider { override fun register() { bind<A> { B() } } }")
        write("ai/src/main/java/ai/event/event.md", """
            # Events

            ## MainActivity

            | Event name | Fired from | When |
            |---|---|---|
            | `main_open` | `a()` | opened |
            | `main_this_is_far_too_long_for_us` | `a()` | long |
            | `main_old` | `b()` | gone |

            ## Notes
        """)
        write("app/src/main/res/values/strings.xml", "<resources>\n    <string name=\"save\">Save</string>\n    <string name=\"hi\">Hi</string>\n    <plurals name=\"n\">\n        <item quantity=\"other\">%d</item>\n    </plurals>\n</resources>")
        write("app/src/main/res/values-hi/strings.xml", "<resources>\n    <string name=\"hi\">Hi</string> $TRANSLATE_MARKER\n</resources>")
        write("app/src/main/java/com/x/Big.kt", "class Big {\n    fun small() = 1\n    fun long() {\n" + "        a()\n".repeat(1000) + "    }\n}")
    }

    @Test
    fun `every issue says what to change`() {
        app()
        val all = health()
        assertEquals(emptyList(), all.values.filter { it.guide == null || it.guide!!.steps.isEmpty() || it.guide!!.why.isEmpty() }.map { it.id })
        assertEquals(
            setOf("release-EVENT_BOX", "release-APP_ID_LIVE", "ads-live-ids", "container-DataServiceProvider", "route-PHOTO_EDITOR", "route-GONE", "route-name-LOST", "circle-:x-:y",
                "events-too-long", "events-not-in-event.md", "events-not-in-the-code", "placement-home", "module-:lost-unused", "module-:data-unused", "module-:feature:a-:feature:b", "language-hi", "languages-english", "comments-fixme"),
            all.keys.filterNot { it.startsWith("file-") || it == "release-LIVE_ADS" || it == "routes-none" }.toSet(),
        )
        assertTrue("file-app/src/main/java/com/x/Big.kt" in all)
    }

    @Test
    fun `the exact line, old and new`() {
        app()
        val all = health()
        val box = all.guide("release-EVENT_BOX").steps.single()
        assertEquals("config/src/main/java/com/x/config/app.kt" to 4, box.file to box.line)
        assertEquals(listOf("const val EVENT_BOX = true   // the box"), box.lines(Kind.OUT))
        assertEquals(listOf("const val EVENT_BOX = false   // the box"), box.lines(Kind.IN))
        assertFalse(box.code.any { "hunter22" in it.text }, "a password near the line stays out")

        val ids = all.guide("ads-live-ids").steps.first()
        assertEquals(listOf(5, 8), ids.code.filter { it.kind == Kind.OUT }.map { it.n })
        assertEquals("live = \"ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX\"", ids.lines(Kind.IN).first())
        assertTrue(ids.code.any { it.kind == Kind.SAME && "homeAd" in it.text }, "it says which ad unit")

        // its screen exists, so the route's line is known; GONE's screen is the developer's to say
        assertTrue("Routes.PHOTO_EDITOR opens PhotoEditorActivity::class" in all.guide("route-PHOTO_EDITOR").steps.first().lines(Kind.IN))
        assertTrue("import com.x.ui.PhotoEditorActivity" in all.guide("route-PHOTO_EDITOR").steps.first().lines(Kind.IN))
        assertEquals("YourActivity", all.guide("route-GONE").steps.first().code.single { it.kind == Kind.IN }.fill)

        assertEquals(listOf(3), all.guide("module-:feature:a-:feature:b").steps.last().code.filter { it.kind == Kind.OUT }.map { it.n }, "not the comment above it")
        assertEquals((2..7).toList(), all.guide("placement-home").steps.last().code.filter { it.kind == Kind.OUT }.map { it.n })
        assertEquals(listOf(8), all.guide("events-too-long").steps[1].code.filter { it.kind == Kind.OUT }.map { it.n }, "not the commented-out call")
        // the ad events' rows are complete: artisan knows them. The app's own ones are the developer's to describe
        val rows = all.guide("events-not-in-event.md").steps.flatMap { it.code }.filter { it.kind == Kind.IN && it.text.startsWith("| `") }
        assertTrue(rows.any { "`home_native_load`" in it.text && it.fill.isEmpty() && it.text.count { c -> c == '|' } == 4 }, "$rows")
        assertTrue(rows.any { "`photo_open`" in it.text && it.fill.isNotEmpty() })
        assertTrue(all.guide("routes-none").steps.none { it.lines(Kind.IN).any { l -> "const val PHOTO_EDITOR" in l } }, "the name is there already")
        assertEquals("1002 lines", all.guide("file-app/src/main/java/com/x/Big.kt").steps.first().code.single { it.kind == Kind.MARK }.note)
    }

    @Test
    fun `doing what it shows fixes it`() {
        // the first way, and every "or" way that has code
        val byHand = setOf("circle-:x-:y", "comments-fixme", "routes-none", "release-LIVE_ADS")
        app()
        val ids = health().keys.filterNot { it in byHand || it.startsWith("file-") }
        assertTrue(ids.size >= 16, "$ids")
        for (id in ids) for (or in listOf(false, true)) {
            tmp.listFiles()!!.forEach { it.deleteRecursively() }
            app()
            val steps = health().guide(id).steps.filter { it.or == or && it.code.isNotEmpty() && it.file.isNotEmpty() }
            if (steps.isEmpty()) { assertTrue(or || id in setOf("placement-home", "language-hi"), "$id shows nothing to change"); continue }
            follow(steps)
            assertNull(health()[id], "$id is still there after ${steps.map { it.title }}")
        }
    }

    @Test
    fun `an older app keeps its own names`() {
        write("settings.gradle.kts", "include(\":app\", \":fb\")")
        write("app/build.gradle.kts", "plugins { id(\"com.android.application\") }")
        write("fb/build.gradle.kts", "")
        write("fb/src/main/java/com/x/firebase/remote/RemoteValue.kt", "package com.x.firebase.remote")
        write("fb/src/main/java/com/x/firebase/remote/AdsConstant.kt", "package com.x.firebase.remote\nobject AdsConstant {\n}")
        write("fb/src/main/java/com/x/firebase/AppSwitches.kt", "package com.x.firebase\nobject AppSwitches {\n    const val ENABLE_EVENT_BOX = true\n    const val ENABLE_LIVE_AD = false\n}")
        val all = health()
        assertEquals("ENABLE_EVENT_BOX isn't ready for a release", all.getValue("release-EVENT_BOX").what)
        assertEquals(listOf("const val ENABLE_LIVE_AD = true"), all.guide("release-LIVE_ADS").steps.single().lines(Kind.IN))
        follow(all.guide("release-LIVE_ADS").steps + all.guide("release-EVENT_BOX").steps)
        assertTrue(health().keys.none { it.startsWith("release-") })
    }

    @Test
    fun `no line found, no change shown`() {
        app()
        // LIVE_ADS = !EVENT_BOX follows the other switch: nothing to replace here
        val live = switchName(project(), "AppConfig.LIVE_ADS")
        assertEquals("AppConfig.LIVE_ADS", live)
        val g = guideFor(project(), HealthInput(), Fault.Switch("AppConfig.LIVE_ADS")).steps.single()
        assertEquals(setOf(Kind.SAME, Kind.MARK), g.code.map { it.kind }.toSet())
        write("app/src/main/java/com/x/boot/Providers.kt", "object Providers { fun all() = emptyList<ServiceProvider>() }")
        assertTrue(health().guide("container-DataServiceProvider").steps.last().code.isEmpty())
    }

    @Test
    fun `a long list is cut, and says so`() {
        app()
        write("app/src/main/java/com/x/Many.kt", "class Many {\n" + (1..100).joinToString("\n") { "    fun e$it() = firebaseEvent(\"many_e$it\")" } + "\n}")
        val steps = health().guide("events-not-in-event.md").steps
        assertTrue(steps.sumOf { it.code.count { c -> c.kind == Kind.IN && "`" in c.text } } == FIX_LINES)
        assertTrue(Regex("""^and \d+ more events""").containsMatchIn(steps.last().more), steps.last().more)
    }
}
