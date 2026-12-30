package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.BindingInfo
import io.github.ravisorathiya.artisan.commands.DASHBOARD_SOURCES
import io.github.ravisorathiya.artisan.commands.EventProblem
import io.github.ravisorathiya.artisan.commands.HealthInput
import io.github.ravisorathiya.artisan.commands.KeyInfo
import io.github.ravisorathiya.artisan.commands.Level
import io.github.ravisorathiya.artisan.commands.PAGE_FILES
import io.github.ravisorathiya.artisan.commands.PlacementInfo
import io.github.ravisorathiya.artisan.commands.RouteInfo
import io.github.ravisorathiya.artisan.commands.ScreenCode
import io.github.ravisorathiya.artisan.commands.bindingInfos
import io.github.ravisorathiya.artisan.commands.dashboardData
import io.github.ravisorathiya.artisan.commands.dashboardDir
import io.github.ravisorathiya.artisan.commands.healthIssues
import io.github.ravisorathiya.artisan.commands.manifestActivities
import io.github.ravisorathiya.artisan.commands.moduleCycles
import io.github.ravisorathiya.artisan.commands.moduleDependencies
import io.github.ravisorathiya.artisan.commands.moduleInfos
import io.github.ravisorathiya.artisan.commands.moduleLayer
import io.github.ravisorathiya.artisan.commands.parseBindings
import io.github.ravisorathiya.artisan.commands.parseKeys
import io.github.ravisorathiya.artisan.commands.parsePlacementLines
import io.github.ravisorathiya.artisan.commands.placementInfos
import io.github.ravisorathiya.artisan.commands.projectFingerprint
import io.github.ravisorathiya.artisan.commands.screenInfos
import io.github.ravisorathiya.artisan.commands.templateText
import io.github.ravisorathiya.artisan.commands.withoutComments
import io.github.ravisorathiya.artisan.commands.writeDashboard
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DashboardTest {
    private val tmp: File = Files.createTempDirectory("artisan-dashboard").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun project() = assertNotNull(Project.find(tmp))

    @Test
    fun `comments go, strings and line numbers stay`() {
        val code = withoutComments("val a = \"http://x\" // note\n/* one\ntwo */ val b = \"/* no */\"\nval c = \"\"\"// raw\"\"\"")
        assertEquals("val a = \"http://x\"", code.lines()[0].trim())
        assertEquals("val b = \"/* no */\"", code.lines()[2].trim())
        assertTrue("// raw" in code)
        assertEquals(4, code.lines().size)
    }

    @Test
    fun `bindings, once and each time`() {
        val b = parseBindings(
            """
            class EditorServiceProvider(private val app: Context) : ServiceProvider {
                override fun register() {
                    // singleton<Old> { OldImpl() }
                    singleton<EditorRepository> { EditorRepositoryImpl(app, get()) }
                    bind<Map<String, Clock>> {
                        if (fast) { mapOf() } else SlowClock()
                    }
                    singleton(Api::class) { api() }
                }
            }
            """.trimIndent(),
        )
        assertEquals(listOf("EditorRepository", "Map<String, Clock>", "Api"), b.map { it.type })
        assertEquals(listOf(true, false, true), b.map { it.once })
        assertEquals("EditorRepositoryImpl(app, get())", b[0].make)
        assertEquals("if (fast) { mapOf() } else SlowClock()", b[1].make)
        assertEquals(4, b[0].line)
        assertEquals("EditorServiceProvider", b[0].provider)
    }

    private val placements = """
        object AdPlacements {
            // val home = Placement.banner(name = "home")
            val main = Placement.native(
                name = "main",
                size = NativeSize.SMALL,
                unit = { AdsConstant.mainNativeAd },
                show = { AdsConstant.showMainNativeAd },
            )
            val langBig = Placement.native("lang_big", size = NativeSize.BIG, unit = { AdsConstant.langBig }, show = { AdsConstant.showLang })
            val language: Placement
                get() = if (AdsConstant.big == "yes") langBig else main
            fun demo(size: BannerSize) = Placement.banner(name = "demo", size = size, unit = { AdsConstant.demo }, show = { AdsConstant.showDemo })
        }
    """.trimIndent()

    @Test
    fun `placements over several lines, and the names that pick one`() {
        val (list, others) = parsePlacementLines(placements)
        assertEquals(listOf("main", "langBig", "demo"), list.map { it.name })
        assertEquals(PlacementInfo("main", "main", "native", "SMALL", "mainNativeAd", "showMainNativeAd", line = 3), list[0])
        assertEquals("lang_big", list[1].events)
        assertEquals("banner", list[2].format)
        assertEquals(mapOf("language" to listOf("main", "langBig")), others)
    }

    @Test
    fun `remote keys, the empty live ones flagged`() {
        val k = parseKeys(
            """
            object AdsConstant {
                var mainNativeAd by remoteAdUnit(
                    test = TestAdIds.native,
                    live = ""
                )
                var exitAd by remoteAdUnit(test = TestAdIds.native, live = "ca-app-pub-1/2")
                // var old by remoteString("x")
                var showMain by remoteString("yes")
                var gap by remoteInt(defaultValue = 2, invalidFallback = 3)
            }
            """.trimIndent(),
        ).associateBy { it.key }
        assertEquals(setOf("mainNativeAd", "exitAd", "showMain", "gap"), k.keys)
        assertTrue(k.getValue("mainNativeAd").needsLive)
        assertFalse(k.getValue("exitAd").needsLive)
        assertNull(k.getValue("showMain").live)
        assertEquals("yes", k.getValue("showMain").default)
        assertEquals("2" to "number", k.getValue("gap").let { it.default to it.type })
    }

    @Test
    fun `dependencies in Kotlin, Groovy and typed accessors, tests left out`() {
        val all = listOf(":app", ":domain", ":core:my-lib", ":core:ui", ":data", ":fakes")
        val build = """
            dependencies {
                implementation(project(":domain"))
                api project(':core:ui')
                implementation project(path: ':data')
                implementation(projects.core.myLib)
                testImplementation(project(":fakes"))
                // implementation(project(":app"))
            }
        """.trimIndent()
        assertEquals(setOf(":domain", ":core:ui", ":data", ":core:my-lib"), moduleDependencies(build, all).toSet())
        assertEquals("core/foundation", moduleLayer(":core:foundation:theme"))
        assertEquals("app", moduleLayer(":app"))
    }

    @Test
    fun `a circle is found once, what only leads to it isn't in it`() {
        assertEquals(listOf(listOf(":a", ":b")), moduleCycles(mapOf(":app" to listOf(":a"), ":a" to listOf(":b"), ":b" to listOf(":a", ":c"), ":c" to emptyList())))
        assertTrue(moduleCycles(mapOf(":a" to listOf(":b"), ":b" to emptyList())).isEmpty())
    }

    @Test
    fun `a screen says what it's made of`() {
        val c = ScreenCode(
            "import com.x.OtherActivity\nclass MainActivity : BaseActivity() {\n  private val viewModel: MainViewModel by viewModels()\n" +
                "  val b = ActivityMainBinding.inflate(layoutInflater)\n  fun go() { open(Routes.EDITOR); start<AboutActivity>(); startActivity(PreviewActivity.intent(this)) }\n" +
                "  fun ad() { Ads.native(this, AdPlacements.main, v); Ads.inter(this, \"main_open\") { } }\n}",
        )
        assertEquals("activity_main", c.layout)
        assertEquals("MainViewModel", c.viewModel)
        assertEquals(listOf("EDITOR"), c.routes)
        assertEquals(listOf("AboutActivity", "PreviewActivity"), c.intents)
        assertEquals(setOf("main"), c.placements)
        assertEquals(listOf("inter: main_open"), c.inters)
        assertEquals("Compose", ScreenCode("setContent {\n Text(\"x\") }").layout)
    }

    @Test
    fun `activities from a manifest`() {
        val a = manifestActivities(
            "<manifest><application><!-- <activity android:name=\".Old\" /> --><activity android:name=\".Main\" android:exported=\"true\"><intent-filter>" +
                "<category android:name=\"android.intent.category.LAUNCHER\" /></intent-filter></activity><activity\n android:name=\"com.y.Two\" /></application></manifest>",
            "com.x",
        )
        assertEquals(listOf("com.x.Main" to true, "com.y.Two" to false), a.map { it.fqn to it.launcher })
    }

    @Test
    fun `health puts what's broken first`() {
        val issues = healthIssues(
            HealthInput(
                config = mapOf("AppConfig.LIVE_ADS" to "false"),
                keys = listOf(KeyInfo("mainAd", "ad unit", "", live = ""), KeyInfo("moreApps", "text", "", live = "")),
                bindings = listOf(BindingInfo("Repo", "RepoImpl()", true, "LostServiceProvider", ":data", false, "Lost.kt", 3)),
                placements = listOf(PlacementInfo("home", "home", "banner", "", "", "")),
                routes = listOf(RouteInfo("GONE", "gone", null, null)),
                events = listOf(EventProblem("too long (41)", "x", "A"), EventProblem("not in event.md", "y", "B"), EventProblem("not in event.md", "z", "B")),
                giants = listOf("app/Big.kt" to 1500),
            ),
        )
        assertEquals(issues.sortedBy { it.level }, issues)
        assertEquals(listOf("Release", "Ads", "Container", "Routes", "Events"), issues.filter { it.level == Level.FIX }.map { it.area })
        assertTrue(issues.any { it.what.startsWith("1 ad unit with no live id: mainAd") })
        assertTrue(issues.any { it.level == Level.LOOK && it.what.startsWith("2 events not in event.md") })
        assertTrue(healthIssues(HealthInput()).isEmpty())
    }

    private fun app() {
        write("settings.gradle.kts", "include(\":app\", \":ai\", \":feature:a\", \":feature:b\", \":lost\", \":ads\")\n")
        write("app/build.gradle.kts", "plugins { id(\"com.android.application\") }\nandroid { namespace = \"com.x\" }\ndependencies { implementation(project(\":feature:a\")) }\n")
        write("feature/a/build.gradle.kts", "dependencies { implementation(project(\":feature:b\")) }\n")
        write("feature/b/build.gradle.kts", "")
        write("lost/build.gradle.kts", "")
        write("ads/build.gradle.kts", "")
        write("ai/src/main/java/ai/README.md", "")
        write("ads/src/main/java/com/x/ads/AdPlacements.kt", placements)
        write("app/src/main/AndroidManifest.xml", "<manifest><application><activity android:name=\".MainActivity\" /><activity android:name=\"com.lib.TheirActivity\" /></application></manifest>")
        write(
            "app/src/main/java/com/x/MainActivity.kt",
            "package com.x\nclass MainActivity {\n  // TODO say </script> \"quoted\" ${'$'}{x}\n  fun a() { Ads.native(this, AdPlacements.language, v) }\n}\n",
        )
        write("app/src/main/java/com/x/boot/Providers.kt", "object Providers { fun all() = listOf(\n // LostServiceProvider(app),\n) }")
        write("app/src/main/java/com/x/data/LostServiceProvider.kt", "class LostServiceProvider : ServiceProvider { override fun register() { bind<A> { B() } } }")
    }

    @Test
    fun `the readers on a project`() {
        app()
        val p = project()
        assertEquals(listOf("MainActivity"), screenInfos(p).map { it.name }, "a library's Activity isn't ours")
        assertNull(screenInfos(p).single().route)
        val used = assertNotNull(placementInfos(p)).associate { it.name to it.usedBy }
        assertEquals(mapOf("main" to listOf("MainActivity"), "langBig" to listOf("MainActivity"), "demo" to emptyList()), used, "language stands for both")
        assertFalse(assertNotNull(bindingInfos(p)).single().listed)
        val problems = moduleInfos(p).associate { it.name to it.problems }
        assertEquals(listOf("nothing uses it"), problems[":lost"])
        File(tmp, "app/build.gradle.kts").appendText("\ndependencies { testImplementation(project(\":lost\")) }\n")
        assertEquals(emptyList(), moduleInfos(project()).first { it.name == ":lost" }.problems, "the tests use it")
        assertEquals(listOf("a feature that uses another feature: :feature:b"), problems[":feature:a"])
        assertEquals(emptyList(), problems[":app"])
        assertEquals(emptyList(), problems[":ai"])
    }

    @Test
    fun `writes a page the browser can read back`() {
        app()
        val p = project()
        val dir = dashboardDir(p)
        val before = projectFingerprint(p.root, dir)
        val stamp = writeDashboard(dir, dashboardData(p))
        assertEquals("*\n", File(dir, ".gitignore").readText())
        assertTrue(stamp in File(dir, "stamp.js").readText())
        val js = File(dir, "data.js").readText()
        assertFalse("</script>" in js)
        val data = Json.parseToJsonElement(js.removePrefix("window.ARTISAN = ").trim().removeSuffix(";")).jsonObject.getValue("data").jsonObject
        val todo = data.getValue("todos").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
        assertEquals("TODO say </script> \"quoted\" ${'$'}{x}", todo)
        assertEquals("{}", data.getValue("failed").toString())
        assertEquals(before, projectFingerprint(p.root, dir), "its own files don't wake --watch")
        assertEquals(stamp, writeDashboard(dir, dashboardData(p)), "the same code, the same stamp")

        write("app/src/main/java/com/x/New.kt", "class New")
        assertNotEquals(before, projectFingerprint(p.root, dir))
        assertEquals((PAGE_FILES + listOf("data.js", "stamp.js", ".gitignore")).sorted(), dir.list()!!.sorted())
    }

    @Test
    fun `the page names real commands and loads its own files`() {
        registerBuiltIns()
        DASHBOARD_SOURCES.values.forEach { assertNotNull(Registry.find(it.substringBefore(' ')), "artisan $it doesn't exist") }
        val page = templateText("dashboard/index.html")
        (PAGE_FILES - "index.html" + "data.js").forEach { assertTrue("\"$it\"" in page, "index.html doesn't load $it") }
        // text from the app goes through Vue's escaping, always
        PAGE_FILES.forEach { assertFalse(Regex("v-html|innerHTML").containsMatchIn(templateText("dashboard/$it")), it) }
    }

    @Test
    fun `a project with none of the parts`() {
        write("settings.gradle.kts", "include(\":app\")\n")
        write("app/build.gradle.kts", "")
        val d = dashboardData(project())
        assertTrue(d.failed.isEmpty(), d.failed.toString())
        assertNull(d.routes); assertNull(d.bindings); assertNull(d.placements); assertNull(d.keys)
        assertTrue(d.screens.isEmpty() && d.events.isEmpty())
    }
}
