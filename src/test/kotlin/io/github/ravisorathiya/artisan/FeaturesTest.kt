package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.CONTAINER_BOOT
import io.github.ravisorathiya.artisan.commands.PROVIDER_MARKER
import io.github.ravisorathiya.artisan.commands.PROVIDE_MARKER
import io.github.ravisorathiya.artisan.commands.ROUTE_MARKER
import io.github.ravisorathiya.artisan.commands.addActivity
import io.github.ravisorathiya.artisan.commands.addContainerBoot
import io.github.ravisorathiya.artisan.commands.addGroupedInclude
import io.github.ravisorathiya.artisan.commands.addImport
import io.github.ravisorathiya.artisan.commands.addProviderLine
import io.github.ravisorathiya.artisan.commands.addRoute
import io.github.ravisorathiya.artisan.commands.addRouteLine
import io.github.ravisorathiya.artisan.commands.removeRouteLine
import io.github.ravisorathiya.artisan.commands.addGuardTo
import io.github.ravisorathiya.artisan.commands.guardName
import io.github.ravisorathiya.artisan.commands.planGuard
import io.github.ravisorathiya.artisan.commands.planGuardPurge
import io.github.ravisorathiya.artisan.commands.removeGuard
import io.github.ravisorathiya.artisan.commands.routeName
import io.github.ravisorathiya.artisan.commands.applyAppScreens
import io.github.ravisorathiya.artisan.commands.featureName
import io.github.ravisorathiya.artisan.commands.isMultiModule
import io.github.ravisorathiya.artisan.commands.planAppScreens
import io.github.ravisorathiya.artisan.commands.planFeature
import io.github.ravisorathiya.artisan.commands.planFeaturePurge
import io.github.ravisorathiya.artisan.commands.planMultiModules
import io.github.ravisorathiya.artisan.commands.planScreen
import io.github.ravisorathiya.artisan.commands.screenModules
import io.github.ravisorathiya.artisan.commands.writeCoreModules
import io.github.ravisorathiya.artisan.commands.ModuleKind
import io.github.ravisorathiya.artisan.commands.PipeKind
import io.github.ravisorathiya.artisan.commands.PipeSpec
import io.github.ravisorathiya.artisan.commands.managedSource
import io.github.ravisorathiya.artisan.commands.pipeInfos
import io.github.ravisorathiya.artisan.commands.pipeMoments
import io.github.ravisorathiya.artisan.commands.ensurePipelineModule
import io.github.ravisorathiya.artisan.commands.planPipe
import io.github.ravisorathiya.artisan.commands.planPipePurge
import io.github.ravisorathiya.artisan.commands.refreshCoreCode
import io.github.ravisorathiya.artisan.commands.screenOverrides
import io.github.ravisorathiya.artisan.commands.ColumnType
import io.github.ravisorathiya.artisan.commands.DbTable
import io.github.ravisorathiya.artisan.commands.applyPurge
import io.github.ravisorathiya.artisan.commands.databaseVersion
import io.github.ravisorathiya.artisan.commands.existingTables
import io.github.ravisorathiya.artisan.commands.parseColumns
import io.github.ravisorathiya.artisan.commands.parseTables
import io.github.ravisorathiya.artisan.commands.planDatabase
import io.github.ravisorathiya.artisan.commands.planPurgeRun
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeaturesTest {
    private val tmp: File = Files.createTempDirectory("artisan-feature").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun read(path: String) = File(tmp, path).readText()
    private fun exists(path: String) = File(tmp, path).exists()

    private val latest: (String) -> String? = { url ->
        when {
            "jitpack" in url -> "1.6.0"
            "firebase-bom" in url -> "35.2.0"
            "ads-mobile-sdk" in url -> "1.7.0"
            else -> null
        }
    }

    /** A Studio "Empty Views Activity" project (catalog, Kotlin DSL), as make:app gets it. */
    private fun studio() {
        write("settings.gradle.kts", "pluginManagement {\n    repositories {\n        google()\n    }\n}\ndependencyResolutionManagement {\n    repositories {\n        google()\n        mavenCentral()\n    }\n}\n\nrootProject.name = \"Fx\"\ninclude(\":app\")\n")
        write("build.gradle.kts", "plugins {\n    alias(libs.plugins.android.application) apply false\n}\n")
        write(
            "gradle/libs.versions.toml",
            "[versions]\nagp = \"9.0.0\"\ncoreKtx = \"1.17.0\"\nappcompat = \"1.7.1\"\nmaterial = \"1.13.0\"\n\n[libraries]\n" +
                "androidx-core-ktx = { group = \"androidx.core\", name = \"core-ktx\", version.ref = \"coreKtx\" }\n" +
                "androidx-appcompat = { group = \"androidx.appcompat\", name = \"appcompat\", version.ref = \"appcompat\" }\n" +
                "material = { group = \"com.google.android.material\", name = \"material\", version.ref = \"material\" }\n\n[plugins]\n" +
                "android-application = { id = \"com.android.application\", version.ref = \"agp\" }\nandroid-library = { id = \"com.android.library\", version.ref = \"agp\" }\n",
        )
        write(
            "app/build.gradle.kts",
            "plugins {\n    alias(libs.plugins.android.application)\n}\n\nandroid {\n    namespace = \"com.demo.fx\"\n    compileSdk = 36\n\n" +
                "    defaultConfig {\n        applicationId = \"com.demo.fx\"\n        minSdk = 26\n        targetSdk = 36\n    }\n}\n\n" +
                "dependencies {\n    implementation(libs.androidx.core.ktx)\n    implementation(libs.androidx.appcompat)\n    implementation(libs.material)\n}\n",
        )
        write(
            "app/src/main/AndroidManifest.xml",
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n\n    <application\n" +
                "        android:label=\"@string/app_name\"\n        android:theme=\"@style/Theme.Fx\">\n" +
                "        <activity\n            android:name=\".MainActivity\"\n            android:exported=\"true\">\n            <intent-filter>\n" +
                "                <action android:name=\"android.intent.action.MAIN\" />\n\n                <category android:name=\"android.intent.category.LAUNCHER\" />\n" +
                "            </intent-filter>\n        </activity>\n    </application>\n\n</manifest>\n",
        )
        write(
            "app/src/main/java/com/demo/fx/MainActivity.kt",
            "package com.demo.fx\n\nimport android.os.Bundle\nimport androidx.appcompat.app.AppCompatActivity\n\nclass MainActivity : AppCompatActivity() {\n" +
                "    override fun onCreate(savedInstanceState: Bundle?) {\n        super.onCreate(savedInstanceState)\n        setContentView(R.layout.activity_main)\n    }\n}\n",
        )
        write(
            "app/src/main/res/layout/activity_main.xml",
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<androidx.constraintlayout.widget.ConstraintLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n" +
                "    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\">\n\n    <TextView\n        android:layout_width=\"wrap_content\"\n" +
                "        android:layout_height=\"wrap_content\"\n        android:text=\"Hello World!\" />\n\n</androidx.constraintlayout.widget.ConstraintLayout>\n",
        )
        write("app/src/main/res/values/strings.xml", "<resources>\n    <string name=\"app_name\">Fx</string>\n</resources>\n")
    }

    /** make:app on the Studio project: one app module, or [multi]-module. */
    private fun makeApp(multi: Boolean): Project {
        studio()
        writeCoreModules(tmp, latest)
        val q = assertNotNull(Project.find(tmp))
        applyAppScreens(q, planAppScreens(q, latest, multi = multi))
        if (multi) planMultiModules(assertNotNull(Project.find(tmp)), latest).apply()
        return assertNotNull(Project.find(tmp))
    }

    // ---------- names ----------

    @Test
    fun `a name in any form gives every form`() {
        for (input in listOf("photo editor", "PhotoEditor", "photoEditor", "photo-editor", "photo_editor", "  Photo  Editor ", "PhotoEditorActivity", "photo editor screen")) {
            val n = featureName(input)
            assertEquals("photo-editor", n.kebab, input)
            assertEquals("photoeditor", n.pkg, input)
            assertEquals("PhotoEditor", n.pascal, input)
            assertEquals("photo_editor", n.snake, input)
            assertEquals("photoEditor", n.camel, input)
            assertEquals("PHOTO_EDITOR", n.route, input)
            assertEquals("Photo editor", n.title, input)
        }
        assertEquals("Editor", featureName("editor").pascal)
        assertEquals("Pdf2", featureName("pdf2").pascal)
        assertEquals("QrScan", featureName("QRScan").pascal)
        assertEquals("Activity", featureName("activity").pascal, "a single word is kept")
    }

    @Test
    fun `bad names are refused`() {
        for (bad in listOf("", "   ", "2editor", "class", "photo+editor", "a very long feature name here")) {
            assertFailsWith<CliError>(bad) { featureName(bad) }
        }
    }

    // ---------- text edits ----------

    @Test
    fun `a route goes in once, before the marker, keeping CRLF`() {
        val routes = "object Routes {\r\n    const val MAIN = \"main\"\r\n    $ROUTE_MARKER\r\n}\r\n"
        val n = featureName("photo editor")
        val once = assertNotNull(addRoute(routes, n))
        assertTrue("    const val PHOTO_EDITOR = \"photo_editor\"\r\n    $ROUTE_MARKER" in once, once)
        assertEquals(once, addRoute(once, n), "a second run changes nothing")
        assertNull(addRoute("object Routes {\n}\n", n), "no marker: the caller notes it")

        val app = "package com.x\n\nimport com.x.bootstrap.Bootstrap\n\nclass App {\n    fun f() {\n        Bootstrap.setRoutes {\n            route(Routes.MAIN, MainActivity::class.java)\n            $ROUTE_MARKER\n        }\n    }\n}\n"
        val withLine = assertNotNull(addRouteLine(app, "PHOTO_EDITOR", "com.x.feature.photoeditor.PhotoEditorActivity", "com.x.base.nav.Routes"))
        assertTrue("            route(Routes.PHOTO_EDITOR, PhotoEditorActivity::class.java)\n            $ROUTE_MARKER" in withLine, withLine)
        assertTrue("import com.x.feature.photoeditor.PhotoEditorActivity\n" in withLine && "import com.x.base.nav.Routes\n" in withLine, withLine)
        assertEquals(withLine, addRouteLine(withLine, "PHOTO_EDITOR", "com.x.feature.photoeditor.PhotoEditorActivity", "com.x.base.nav.Routes"))
    }

    @Test
    fun `routes kt reads like sentences, lined up, with needs, and purge takes a line out whole`() {
        val map = "package com.x.navigation\n\nimport com.x.base.nav.Routes\nimport com.x.base.nav.routes\n\nval appRoutes = routes {\n\n" +
            "    Routes.MAIN opens MainActivity::class\n    Routes.SETTINGS opens SettingsActivity::class\n\n    $ROUTE_MARKER\n}\n"
        assertEquals(emptyList(), reformattedLines(map))
        val withEditor = assertNotNull(addRouteLine(map, "PHOTO_EDITOR", "com.x.feature.editor.PhotoEditorActivity", "com.x.base.nav.Routes", listOf("id")))
        assertTrue(
            "    Routes.MAIN opens MainActivity::class\n" +
                "    Routes.SETTINGS opens SettingsActivity::class\n" in withEditor, withEditor,
        )
        assertTrue("    Routes.PHOTO_EDITOR opens PhotoEditorActivity::class needs \"id\"\n    $ROUTE_MARKER" in withEditor, withEditor)
        assertTrue("import com.x.feature.editor.PhotoEditorActivity\n" in withEditor, withEditor)
        assertEquals(withEditor, addRouteLine(withEditor, "PHOTO_EDITOR", "com.x.feature.editor.PhotoEditorActivity", "com.x.base.nav.Routes"), "once")
        val two = assertNotNull(addRouteLine(map, "GALLERY", "com.x.GalleryActivity", "com.x.base.nav.Routes", listOf("album", "sort")))
        assertTrue("Routes.GALLERY opens GalleryActivity::class needs(\"album\", \"sort\")" in two, two)

        // purge: the line, and a line chained under it, then lined up again
        val chained = withEditor.replace("needs \"id\"\n", "needs \"id\"\n        .onlyWhen { true }\n")
        val purged = removeRouteLine(chained, "PHOTO_EDITOR")
        assertEquals(map, purged.replace("import com.x.feature.editor.PhotoEditorActivity\n", ""))
        // an older App.kt: the route(...) line goes
        val old = "    route(Routes.MAIN, MainActivity::class.java)\n    route(Routes.EDITOR, EditorActivity::class.java)\n"
        assertEquals("    route(Routes.MAIN, MainActivity::class.java)\n", removeRouteLine(old, "EDITOR"))
    }

    @Test
    fun `a guard goes behind routes, and purge guard opens them up again`() {
        assertEquals("Premium", guardName("premium guard").pascal)
        assertEquals("SignedIn", guardName("SignedInGuard").pascal)
        assertEquals("EXPORT_HD", routeName("export-hd"))
        assertEquals("EXPORT_HD", routeName("Routes.EXPORT_HD"))

        val map = "val appRoutes = routes {\n    Routes.MAIN opens MainActivity::class\n    Routes.EDITOR opens EditorActivity::class\n}\n"
        val guarded = assertNotNull(addGuardTo(map, "EDITOR", "PremiumGuard"))
        assertTrue("    Routes.EDITOR opens EditorActivity::class behind PremiumGuard\n" in guarded, guarded)
        assertEquals(guarded, addGuardTo(guarded, "EDITOR", "PremiumGuard"), "once")
        assertNull(addGuardTo(map, "NOPE", "PremiumGuard"))
        assertEquals(map, removeGuard(guarded, "PremiumGuard"))

        // a block of its own opens up, its routes step out one level; a shared block keeps the other guard
        val block = "val appRoutes = routes {\n    Routes.MAIN opens MainActivity::class\n\n    behind(PremiumGuard) {\n" +
            "        Routes.EXPORT opens ExportActivity::class\n    }\n}\n"
        assertEquals(
            "val appRoutes = routes {\n    Routes.MAIN opens MainActivity::class\n\n    Routes.EXPORT opens ExportActivity::class\n}\n",
            removeGuard(block, "PremiumGuard"),
        )
        assertTrue("    behind(SignedInGuard) {\n" in removeGuard(block.replace("behind(PremiumGuard)", "behind(PremiumGuard, SignedInGuard)"), "PremiumGuard"))

        // make:guard on a real app: the file, and behind on the routes named; purge guard puts it all back
        makeApp(multi = true)
        planFeature(assertNotNull(Project.find(tmp)), featureName("editor"), layers = false, context = false, latest = latest, needs = listOf("id")).apply()
        val routesKt = "app/src/main/java/com/demo/fx/navigation/routes.kt"
        val before = read(routesKt)
        assertTrue("    Routes.EDITOR opens EditorActivity::class needs \"id\"\n" in before, before)
        planGuard(assertNotNull(Project.find(tmp)), guardName("premium"), "paid screens", listOf("editor", "settings")).apply()
        val guard = read("app/src/main/java/com/demo/fx/navigation/guards/PremiumGuard.kt")
        assertTrue("object PremiumGuard : Guard {" in guard && "if (allowed) letThrough() else sendTo(Routes.MAIN)" in guard && "Paid screens." in guard, guard)
        assertFalse("{{" in guard, guard)
        val after = read(routesKt)
        assertTrue("needs \"id\" behind PremiumGuard" in after && "SettingsActivity::class behind PremiumGuard" in after, after)
        assertTrue("import com.demo.fx.navigation.guards.PremiumGuard" in after, after)
        assertFailsWith<CliError> { planGuard(assertNotNull(Project.find(tmp)), guardName("premium"), "again", emptyList()) }
        assertFailsWith<CliError> { planGuard(assertNotNull(Project.find(tmp)), guardName("other"), "x", listOf("nope")) }
        val purge = planGuardPurge(assertNotNull(Project.find(tmp)), "premium")
        purge.delete.forEach { it.delete() }
        purge.change.forEach { (f, t) -> f.writeText(t) }
        assertEquals(before, read(routesKt))
        assertFalse(exists("app/src/main/java/com/demo/fx/navigation/guards/PremiumGuard.kt"))
    }

    @Test
    fun `imports, the container boot and provider lines`() {
        assertEquals("package a\n\nimport b.C\n", addImport("package a\n", "b.C"))
        assertEquals("package a\n\nimport b.A\nimport b.C\n", addImport("package a\n\nimport b.A\n", "b.C"))
        assertEquals("package a\n\nimport b.C\n", addImport("package a\n\nimport b.C\n", "b.C"))

        val app = "package com.x\n\nimport com.x.bootstrap.Bootstrap\n\nclass App {\n    fun onCreate() {\n        Bootstrap\n            .setTheme(1, 0)\n    }\n}\n"
        val commented = assertNotNull(addContainerBoot(app.replace("        Bootstrap\n", "        // the one chain\n        Bootstrap\n"), "com.x"))
        assertTrue("        $CONTAINER_BOOT\n\n        // the one chain\n        Bootstrap\n" in commented, commented)
        val booted = assertNotNull(addContainerBoot(app, "com.x"))
        assertTrue("        $CONTAINER_BOOT\n\n        Bootstrap\n" in booted && "import com.x.domain.Container\n" in booted, booted)
        assertEquals(booted, addContainerBoot(booted, "com.x"), "a second run changes nothing")
        assertNull(addContainerBoot("class App\n", "com.x"), "no Bootstrap chain: the caller notes it")
        // an app from 0.25 – 0.26: the boot line goes after its Data.provide lines, which keep working
        val old = app.replace("        Bootstrap\n", "        Data.provide(this)\n        $PROVIDE_MARKER\n\n        Bootstrap\n")
        val oldBooted = assertNotNull(addContainerBoot(old, "com.x"))
        assertTrue("        Data.provide(this)\n        $CONTAINER_BOOT\n        $PROVIDE_MARKER\n" in oldBooted, oldBooted)

        val providers = "package com.x\n\nimport com.x.data.DataServiceProvider\n\nobject Providers {\n    fun all(app: Context) = listOf(\n            DataServiceProvider(app),\n            $PROVIDER_MARKER\n    )\n}\n"
        val withEditor = assertNotNull(addProviderLine(providers, "com.x.feature.editor.data.EditorServiceProvider"))
        assertTrue("            DataServiceProvider(app),\n            EditorServiceProvider(app),\n            $PROVIDER_MARKER" in withEditor, withEditor)
        assertTrue("import com.x.feature.editor.data.EditorServiceProvider\n" in withEditor, withEditor)
        assertEquals(withEditor, addProviderLine(withEditor, "com.x.feature.editor.data.EditorServiceProvider"))
        assertNull(addProviderLine("object Providers\n", "com.x.feature.editor.data.EditorServiceProvider"))
    }

    @Test
    fun `grouped includes, Kotlin DSL and Groovy`() {
        val kts = "rootProject.name = \"Fx\"\ninclude(\":app\")\n"
        val one = addGroupedInclude(kts, true, ":feature:main", "feature", "features")
        assertTrue(one.endsWith("include(\":app\")\n\n// feature: features\ninclude(\":feature:main\")\n"), one)
        val two = addGroupedInclude(addGroupedInclude(one, true, ":feature:editor", "feature", "features"), true, ":domain", "data", "logic")
        assertTrue("// feature: features\ninclude(\":feature:main\")\ninclude(\":feature:editor\")\n\n// data: logic\ninclude(\":domain\")\n" in two, two)
        assertEquals(two, addGroupedInclude(two, true, ":feature:editor", "feature", "features"))
        val groovy = addGroupedInclude("include ':app'\n", false, ":feature:main", "feature", "features")
        assertTrue("include ':feature:main'" in groovy, groovy)
    }

    @Test
    fun `an activity goes in any manifest`() {
        val lib = addActivity(null, "com.x.feature.editor.EditorActivity")
        assertTrue("<application>" in lib && "android:name=\"com.x.feature.editor.EditorActivity\"" in lib && "xmlns:android" in lib, lib)
        assertEquals(lib, addActivity(lib, "com.x.feature.editor.EditorActivity"))
        val bare = addActivity("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest />\n", "com.x.A")
        assertTrue("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">" in bare && "</manifest>" in bare && "com.x.A" in bare, bare)
        val app = addActivity("<manifest>\n    <application>\n        <activity android:name=\".B\" />\n    </application>\n</manifest>\n", "com.x.A")
        assertTrue(app.indexOf("com.x.A") < app.indexOf("</application>") && app.indexOf(".B") < app.indexOf("com.x.A"), app)
    }

    // ---------- make:app ----------

    @Test
    fun `make app with multi-module puts Main in its own module, with domain and data`() {
        val p = makeApp(multi = true)
        assertTrue(isMultiModule(p))
        val main = "feature/main/src/main/java/com/demo/fx/feature/main/MainActivity.kt"
        val mainKt = read(main)
        assertTrue("import com.demo.fx.feature.main.R\n" in mainKt && "import com.demo.fx.feature.main.databinding.ActivityMainBinding" in mainKt, mainKt)
        assertTrue("open(Routes.SETTINGS)" in mainKt && "SettingsActivity" !in mainKt, "Main reaches Settings by route")
        assertTrue(exists("feature/main/src/main/res/layout/activity_main.xml") && exists("feature/main/src/main/res/menu/main_toolbar.xml") && exists("feature/main/src/main/res/drawable/ic_settings.xml"))
        assertTrue("name=\"settings_title\"" in read("feature/main/src/main/res/values-hi/strings.xml"))
        assertFalse(exists("app/src/main/java/com/demo/fx/feature/main"), "nothing of Main in :app")
        assertFalse(exists("app/src/main/res/layout/activity_main.xml"), "Studio's Hello World layout is gone")
        assertFalse(exists("app/src/main/java/com/demo/fx/MainActivity.kt"))

        val mainBuild = read("feature/main/build.gradle.kts")
        assertTrue("namespace = \"com.demo.fx.feature.main\"" in mainBuild && "viewBinding = true" in mainBuild && "alias(libs.plugins.android.library)" in mainBuild, mainBuild)
        assertTrue("project(\":core:platform:bootstrap\")" in mainBuild && "project(\":domain\")" in mainBuild && "compileSdk = 36" in mainBuild, mainBuild)
        assertTrue("com.demo.fx.feature.main.MainActivity" in read("feature/main/src/main/AndroidManifest.xml"))
        val appManifest = read("app/src/main/AndroidManifest.xml")
        assertFalse("MainActivity" in appManifest, appManifest)
        assertEquals(3, Regex("""android:screenOrientation="nosensor"""").findAll(appManifest).count(), appManifest)

        assertTrue("object Container" in read("domain/src/main/java/com/demo/fx/domain/Container.kt"))
        assertFalse(exists("domain/src/main/java/com/demo/fx/domain/Locator.kt"))
        assertTrue("class DataServiceProvider" in read("data/src/main/java/com/demo/fx/data/DataServiceProvider.kt") && "project(\":domain\")" in read("data/build.gradle.kts"))
        val providers = read("app/src/main/java/com/demo/fx/boot/Providers.kt")
        assertTrue("package com.demo.fx.boot" in providers && "DataServiceProvider(app),\n            $PROVIDER_MARKER" in providers && "import com.demo.fx.data.DataServiceProvider" in providers, providers)
        val app = read("app/build.gradle.kts")
        assertTrue("implementation(project(\":feature:main\"))" in app && "implementation(project(\":data\"))" in app, app)
        assertTrue("implementation(project(\":domain\"))" in app, "App.kt boots the Container: :app needs :domain itself")
        // App.kt stays one line; the container boots in boot/AppBoot.kt, the routes are in navigation/routes.kt
        assertFalse("Container" in read("app/src/main/java/com/demo/fx/App.kt"))
        val boot = read("app/src/main/java/com/demo/fx/boot/AppBoot.kt")
        assertTrue("Container.boot(Providers.all(app))" in boot && "import com.demo.fx.domain.Container" in boot && "Data.provide" !in boot, boot)
        assertTrue(boot.indexOf("Container.boot") < boot.indexOf(".setTheme("), boot)
        val routes = read("app/src/main/java/com/demo/fx/navigation/routes.kt")
        assertTrue("Routes.MAIN opens MainActivity::class" in routes && ROUTE_MARKER in routes, routes)
        val settings = read("settings.gradle.kts")
        assertTrue("// feature:" in settings && "include(\":feature:main\")" in settings && "// data:" in settings && "include(\":domain\")" in settings, settings)
        tmp.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "kts", "xml") }.forEach { assertFalse("{{" in it.readText(), it.path) }
    }

    @Test
    fun `make app with one module is today's app, with routes`() {
        val p = makeApp(multi = false)
        assertFalse(isMultiModule(p))
        val mainKt = read("app/src/main/java/com/demo/fx/feature/main/MainActivity.kt")
        assertTrue("import com.demo.fx.R\n" in mainKt && "import com.demo.fx.databinding.ActivityMainBinding" in mainKt, mainKt)
        assertFalse(exists("feature") || exists("domain") || exists("data"))
        assertTrue("Routes" in read("core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt"))
        assertFalse(read("core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt").startsWith("// artisan:managed"), "Routes.kt is the app's")
        val base = read("core/platform/base/build.gradle.kts")
        assertTrue("lifecycle.viewmodel.savedstate" in base && "activity.ktx" in base, base)
        assertTrue(exists("core/platform/base/src/main/java/com/demo/fx/base/vm/ScreenViewModels.kt") && exists("core/platform/base/src/main/java/com/demo/fx/base/BaseAndroidViewModel.kt"))
    }

    // ---------- make:feature / make:screen ----------

    @Test
    fun `make feature in a multi-module app is a wired module`() {
        val p = makeApp(multi = true)
        val n = featureName("photo editor")
        planFeature(p, n, layers = false, context = false, latest = latest).apply()
        val dir = "feature/photo-editor"
        val code = "$dir/src/main/java/com/demo/fx/feature/photoeditor"
        for (c in listOf("Activity", "ViewModel", "State", "Action", "Event")) assertTrue(exists("$code/PhotoEditor$c.kt"), c)
        val activity = read("$code/PhotoEditorActivity.kt")
        assertTrue("import com.demo.fx.feature.photoeditor.databinding.ActivityPhotoEditorBinding" in activity, activity)
        assertTrue("screenViewModel { handle -> PhotoEditorViewModel(handle) }" in activity && "binding.photoEditorToolbar" in activity, activity)
        val vm = read("$code/PhotoEditorViewModel.kt")
        assertTrue("private val handle: SavedStateHandle," in vm && "BaseViewModel<PhotoEditorState, PhotoEditorAction, PhotoEditorEvent>" in vm, vm)
        assertTrue("photo_editor_toolbar" in read("$dir/src/main/res/layout/activity_photo_editor.xml"))
        assertTrue("name=\"photo_editor_title\">Photo editor<" in read("$dir/src/main/res/values/strings.xml"))
        assertTrue(exists("$dir/src/main/res/values-hi/strings.xml"), "every language the app has")
        val build = read("$dir/build.gradle.kts")
        assertTrue("namespace = \"com.demo.fx.feature.photoeditor\"" in build && "viewBinding = true" in build && "project(\":domain\")" in build, build)
        assertTrue("com.demo.fx.feature.photoeditor.PhotoEditorActivity" in read("$dir/src/main/AndroidManifest.xml"))
        assertTrue("include(\":feature:photo-editor\")" in read("settings.gradle.kts"))
        assertTrue("implementation(project(\":feature:photo-editor\"))" in read("app/build.gradle.kts"))
        assertTrue("const val PHOTO_EDITOR = \"photo_editor\"" in read("core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt"))
        val appKt = read("app/src/main/java/com/demo/fx/navigation/routes.kt")
        assertTrue("Routes.PHOTO_EDITOR opens PhotoEditorActivity::class" in appKt && "Routes.MAIN opens MainActivity::class" in appKt && "import com.demo.fx.feature.photoeditor.PhotoEditorActivity" in appKt, appKt)
        // a second one with the same name is refused
        assertFailsWith<CliError> { planFeature(assertNotNull(Project.find(tmp)), n, false, false, latest) }
        assertFailsWith<CliError> { planFeature(assertNotNull(Project.find(tmp)), featureName("settings"), false, false, latest) }
    }

    @Test
    fun `make feature with layers and a Context`() {
        val p = makeApp(multi = true)
        planFeature(p, featureName("editor"), layers = true, context = true, latest = latest).apply()
        // presentation, domain and data side by side; feature/editor is only a folder
        val code = "feature/editor/presentation/src/main/java/com/demo/fx/feature/editor/presentation"
        assertFalse(exists("feature/editor/build.gradle.kts") || exists("feature/editor/src"))
        val activity = read("$code/EditorActivity.kt")
        assertTrue("package com.demo.fx.feature.editor.presentation" in activity, activity)
        assertTrue("import com.demo.fx.feature.editor.presentation.databinding.ActivityEditorBinding" in activity, activity)
        assertTrue("screenViewModel { handle -> EditorViewModel(application, handle, Container.get()) }" in activity && "import com.demo.fx.domain.Container" in activity, activity)
        val vm = read("$code/EditorViewModel.kt")
        assertTrue("BaseAndroidViewModel<EditorState, EditorAction, EditorEvent>(app, EditorState())" in vm && "private val repository: EditorRepository," in vm, vm)
        assertTrue("import com.demo.fx.feature.editor.domain.EditorRepository" in vm, vm)
        assertTrue("interface EditorRepository" in read("feature/editor/domain/src/main/java/com/demo/fx/feature/editor/domain/EditorRepository.kt"))
        assertTrue("class EditorRepositoryImpl" in read("feature/editor/data/src/main/java/com/demo/fx/feature/editor/data/EditorRepositoryImpl.kt"))
        val ui = read("feature/editor/presentation/build.gradle.kts")
        assertTrue("project(\":feature:editor:domain\")" in ui && "namespace = \"com.demo.fx.feature.editor.presentation\"" in ui, ui)
        assertTrue("com.demo.fx.feature.editor.presentation.EditorActivity" in read("feature/editor/presentation/src/main/AndroidManifest.xml"))
        assertTrue(exists("feature/editor/presentation/src/main/res/layout/activity_editor.xml"))
        val settings = read("settings.gradle.kts")
        assertTrue(listOf("presentation", "domain", "data").all { "include(\":feature:editor:$it\")" in settings }, settings)
        assertFalse("include(\":feature:editor\")" in settings, settings)
        val appBuild = read("app/build.gradle.kts")
        assertTrue("implementation(project(\":feature:editor:presentation\"))" in appBuild && "implementation(project(\":feature:editor:data\"))" in appBuild, appBuild)
        assertTrue("Container.boot(Providers.all(app))" in read("app/src/main/java/com/demo/fx/boot/AppBoot.kt"))
        val appKt = read("app/src/main/java/com/demo/fx/navigation/routes.kt")
        assertTrue("import com.demo.fx.feature.editor.presentation.EditorActivity" in appKt, appKt)
        val providers = read("app/src/main/java/com/demo/fx/boot/Providers.kt")
        assertTrue("DataServiceProvider(app),\n            EditorServiceProvider(app),\n" in providers && "import com.demo.fx.feature.editor.data.EditorServiceProvider" in providers, providers)
        assertTrue("singleton<EditorRepository> { EditorRepositoryImpl(app) }" in read("feature/editor/data/src/main/java/com/demo/fx/feature/editor/data/EditorServiceProvider.kt"))
        assertFalse(read("feature/editor/domain/build.gradle.kts").contains("viewBinding"))
    }

    @Test
    fun `an app from before the container keeps its Locator and gets the container with its first provider`() {
        makeApp(multi = true)
        val ns = "com/demo/fx"
        // as make:app 0.25 – 0.26 left it: Locator.kt, Data.provide(this) in App.kt, no Providers.kt
        File(tmp, "domain/src/main/java/$ns/domain/Container.kt").delete()
        File(tmp, "app/src/main/java/$ns/boot").deleteRecursively()
        File(tmp, "app/src/main/java/$ns/navigation").deleteRecursively()
        File(tmp, "domain/src/main/java/$ns/domain/Locator.kt").writeText("package com.demo.fx.domain\n\nobject Locator\n")
        File(tmp, "app/src/main/java/$ns/App.kt").writeText(
            "package com.demo.fx\n\nimport android.app.Application\nimport com.demo.fx.bootstrap.Bootstrap\n\nclass App : Application() {\n    override fun onCreate() {\n" +
                "        super.onCreate()\n        Data.provide(this)\n        $PROVIDE_MARKER\n\n        Bootstrap\n            .setRoutes {\n" +
                "                route(Routes.MAIN, MainActivity::class.java)\n                $ROUTE_MARKER\n            }\n            .init(this)\n    }\n}\n",
        )

        planFeature(assertNotNull(Project.find(tmp)), featureName("editor"), layers = true, context = false, latest = latest).apply()
        assertTrue("object Locator" in read("domain/src/main/java/$ns/domain/Locator.kt"), "the old Locator stays")
        assertTrue("object Container" in read("domain/src/main/java/$ns/domain/Container.kt"))
        val providers = read("app/src/main/java/$ns/Providers.kt")
        assertTrue("EditorServiceProvider(app)," in providers && "DataServiceProvider" !in providers, providers)
        val app = read("app/src/main/java/$ns/App.kt")
        assertTrue("        Data.provide(this)\n        $CONTAINER_BOOT\n        $PROVIDE_MARKER" in app, app)
        // its routes stay in App.kt
        assertTrue("route(Routes.EDITOR, EditorActivity::class.java)" in app, app)
        assertTrue("implementation(project(\":domain\"))" in read("app/build.gradle.kts"))
    }

    @Test
    fun `make feature in a single-module app is a package in the app`() {
        val p = makeApp(multi = false)
        assertFailsWith<CliError> { planFeature(p, featureName("editor"), layers = true, context = false, latest = latest) }
        planFeature(p, featureName("editor"), layers = false, context = false, latest = latest).apply()
        val code = "app/src/main/java/com/demo/fx/feature/editor"
        assertTrue("import com.demo.fx.databinding.ActivityEditorBinding" in read("$code/EditorActivity.kt"))
        assertTrue(exists("app/src/main/res/layout/activity_editor.xml"))
        assertTrue("com.demo.fx.feature.editor.EditorActivity" in read("app/src/main/AndroidManifest.xml"))
        assertTrue("Routes.EDITOR opens EditorActivity::class" in read("app/src/main/java/com/demo/fx/navigation/routes.kt"))
        assertFalse(exists("feature"))
    }

    @Test
    fun `make screen in a module you pick`() {
        val p = makeApp(multi = true)
        planFeature(p, featureName("editor"), layers = true, context = false, latest = latest).apply()
        val q = assertNotNull(Project.find(tmp))
        assertEquals(listOf(":app", ":feature:editor:presentation", ":feature:main"), screenModules(q), "no domain / data modules")
        planScreen(q, featureName("preview"), ":feature:editor:presentation", context = false, route = false).apply()
        val code = "feature/editor/presentation/src/main/java/com/demo/fx/feature/editor/presentation/preview"
        val activity = read("$code/PreviewActivity.kt")
        assertTrue("package com.demo.fx.feature.editor.presentation.preview" in activity && "import com.demo.fx.feature.editor.presentation.databinding.ActivityPreviewBinding" in activity, activity)
        assertTrue("start<PreviewActivity>()" in activity, "opened from its module")
        assertTrue("com.demo.fx.feature.editor.presentation.preview.PreviewActivity" in read("feature/editor/presentation/src/main/AndroidManifest.xml"))
        assertFalse("PREVIEW" in read("core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt"), "no route unless asked")

        planScreen(assertNotNull(Project.find(tmp)), featureName("gallery"), ":app", context = true, route = true).apply()
        val gallery = read("app/src/main/java/com/demo/fx/feature/gallery/GalleryViewModel.kt")
        assertTrue("BaseAndroidViewModel" in gallery && "app: Application," in gallery, gallery)
        assertTrue("const val GALLERY" in read("core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt"))
        assertFailsWith<CliError> { planScreen(assertNotNull(Project.find(tmp)), featureName("gallery"), ":app", false, false) }
    }

    @Test
    fun `make screen adds viewBinding to a module without it`() {
        makeApp(multi = true)
        write("feature/plain/build.gradle.kts", "plugins {\n    alias(libs.plugins.android.library)\n}\n\nandroid {\n    namespace = \"com.demo.fx.feature.plain\"\n}\n\ndependencies {\n}\n")
        File(tmp, "settings.gradle.kts").appendText("include(\":feature:plain\")\n")
        val q = assertNotNull(Project.find(tmp))
        planScreen(q, featureName("viewer"), ":feature:plain", context = false, route = false).apply()
        assertTrue("viewBinding = true" in read("feature/plain/build.gradle.kts"))
        assertTrue("com.demo.fx.feature.plain.viewer.ViewerActivity" in read("feature/plain/src/main/AndroidManifest.xml"))
    }

    @Test
    fun `purge feature takes out what make feature wrote`() {
        makeApp(multi = true)
        val before = listOf("settings.gradle.kts", "app/build.gradle.kts", "app/src/main/java/com/demo/fx/navigation/routes.kt", "core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt", "app/src/main/java/com/demo/fx/boot/Providers.kt").associateWith { read(it) }
        planFeature(assertNotNull(Project.find(tmp)), featureName("editor"), layers = true, context = false, latest = latest).apply()
        val purge = planFeaturePurge(assertNotNull(Project.find(tmp)), featureName("editor"))
        assertEquals(listOf(File(tmp, "feature/editor").absoluteFile.normalize()), purge.delete.map { it.absoluteFile.normalize() })
        purge.delete.forEach { it.deleteRecursively() }
        purge.change.forEach { (f, t) -> f.writeText(t) }
        for ((path, text) in before) assertEquals(text, read(path), path)
        assertFailsWith<CliError> { planFeaturePurge(assertNotNull(Project.find(tmp)), featureName("main")) }

        // single-module: the package, its layout, strings and manifest entry
        cleanup(); tmp.mkdirs()
        makeApp(multi = false)
        val manifest = read("app/src/main/AndroidManifest.xml")
        val strings = read("app/src/main/res/values/strings.xml")
        planFeature(assertNotNull(Project.find(tmp)), featureName("editor"), layers = false, context = false, latest = latest).apply()
        val single = planFeaturePurge(assertNotNull(Project.find(tmp)), featureName("editor"))
        single.delete.forEach { it.deleteRecursively() }
        single.change.forEach { (f, t) -> f.writeText(t) }
        assertEquals(manifest, read("app/src/main/AndroidManifest.xml"))
        assertEquals(strings, read("app/src/main/res/values/strings.xml"))
        assertFalse(exists("app/src/main/res/layout/activity_editor.xml") || exists("app/src/main/java/com/demo/fx/feature/editor"))
        assertFalse(Regex("""(?m)^\s*Routes\.EDITOR\b""").containsMatchIn(read("app/src/main/java/com/demo/fx/navigation/routes.kt")))
    }

    // ---------- the Screen Pipeline ----------

    private val base = "core/platform/base/src/main/java/com/demo/fx/base"
    private val pipes = "core/platform/pipeline/src/main/java/com/demo/fx/pipeline"

    @Test
    fun `make pipe writes the pipe, its setting and its line, for every kind`() {
        makeApp(multi = false)
        val before = listOf("$base/ScreenConfig.kt", "$pipes/pipeline.kt").associateWith { read(it) }
        val specs = listOf(
            PipeSpec(featureName("pip"), "picture-in-picture when the user leaves", PipeKind.ON_OFF, listOf("onLeave")),
            PipeSpec(featureName("back press"), "what Back does", PipeKind.ONE_OF, listOf("onCreate"), listOf("DEFAULT", "CONFIRM_EXIT", "BLOCK")),
            PipeSpec(featureName("privacy"), "privacy for sensitive screens", PipeKind.SEVERAL, listOf("onCreate"), listOf("NO_SCREENSHOTS", "HIDE_OVERLAYS")),
            PipeSpec(featureName("idle lock millis"), "lock after inactivity", PipeKind.VALUE, listOf("onResume", "onTouch"), type = "Long"),
            PipeSpec(featureName("full screen video"), "landscape, immersive and kept on", PipeKind.NONE, listOf("onCreate")),
        )
        specs.forEach { planPipe(assertNotNull(Project.find(tmp)), it).apply() }

        val config = read("$base/ScreenConfig.kt")
        // no comment per setting: the names say it; Studio's own format, so Ctrl+Alt+L changes nothing
        assertTrue("    val pip: Boolean = false,\n" in config, config)
        assertTrue("    val backPress: BackPress = BackPress.DEFAULT,\n" in config && "enum class BackPress { DEFAULT, CONFIRM_EXIT, BLOCK }" in config, config)
        assertTrue("    val privacy: Set<Privacy> = emptySet(),\n" in config && "enum class Privacy { NO_SCREENSHOTS, HIDE_OVERLAYS }" in config, config)
        assertTrue("    val idleLockMillis: Long? = null,\n" in config, config)
        assertEquals(emptyList(), reformattedLines(config))
        assertFalse("/**" in config.substringAfter("data class ScreenConfig("), config)
        assertFalse("fullScreenVideo" in config, "a none pipe has no setting")
        // the timetable reads like routes.kt: one sentence per pipe
        val pipeline = read("$pipes/pipeline.kt")
        assertTrue(
            "    ThemeLockPipe runs beforeCreate\n" in pipeline &&
                "    // after InsetsPipe: edge-to-edge sets its own cutout mode\n    CutoutPipe runs onContent\n" in pipeline &&
                "    SystemBarsPipe runs onResume\n" +
                "    PipPipe runs onLeave\n" +
                "    BackPressPipe runs onCreate\n" +
                "    PrivacyPipe runs onCreate\n" +
                "    IdleLockMillisPipe runs onResume and onTouch\n" +
                "    // artisan make:pipe adds a pipe here" in pipeline, pipeline,
        )
        assertEquals(emptyList(), reformattedLines(pipeline))
        assertTrue("import com.demo.fx.pipeline.pipes.PipPipe\n" in pipeline && "FullScreenVideoPipe" !in pipeMoments(pipeline), "a none pipe is a screen's own: no line")

        // each pipe reads aloud: handle says what, a line per case; a private verb holds the how
        val pip = read("$pipes/pipes/PipPipe.kt")
        assertTrue(
            "object PipPipe : ScreenPipe {\n\n" +
                "    override fun handle(screen: BaseActivity, config: ScreenConfig) {\n" +
                "        if (config.pip) pip(screen)\n    }\n}\n" in pip, pip,
        )
        assertTrue(pip.startsWith("package com.demo.fx.pipeline.pipes\n") && "import com.demo.fx.base.screen.ScreenPipe\n" in pip, pip)
        assertTrue("private fun pip(screen: BaseActivity) {\n}" in pip, pip)
        val back = read("$pipes/pipes/BackPressPipe.kt")
        assertTrue(
            "        when (config.backPress) {\n" +
                "            BackPress.DEFAULT -> Unit // the default: nothing changes\n" +
                "            BackPress.CONFIRM_EXIT -> confirmExit(screen)\n" +
                "            BackPress.BLOCK -> blockScreen(screen)\n" in back, back,
        )
        assertTrue("private fun confirmExit(screen: BaseActivity)" in back && "private fun blockScreen(screen: BaseActivity)" in back, "BLOCK is an Activity-ish name: blockScreen, not block")
        assertTrue("import com.demo.fx.base.BackPress\n" in back, back)
        val idle = read("$pipes/pipes/IdleLockMillisPipe.kt")
        assertEquals(1, Regex("""override fun handle""").findAll(idle).count(), idle)
        assertTrue("config.idleLockMillis?.let { idleLockMillis(screen, it) } // null: off" in idle && "private fun idleLockMillis(screen: BaseActivity, idleLockMillis: Long)" in idle, idle)
        val privacy = read("$pipes/pipes/PrivacyPipe.kt")
        assertTrue("if (Privacy.NO_SCREENSHOTS in config.privacy) noScreenshots(screen)\n        if (Privacy.HIDE_OVERLAYS in config.privacy) hideOverlays(screen)" in privacy, privacy)
        assertTrue("copy(pipes = pipeline { FullScreenVideoPipe runs onCreate })" in read("$pipes/pipes/FullScreenVideoPipe.kt"))
        tmp.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { assertFalse("{{" in it.readText(), it.path) }

        for (n in listOf("PipPipe", "BackPressPipe", "PrivacyPipe", "IdleLockMillisPipe", "FullScreenVideoPipe")) {
            assertEquals(emptyList(), reformattedLines(read("$pipes/pipes/$n.kt")), n)
        }

        // a second one with the same name is refused
        assertFailsWith<CliError> { planPipe(assertNotNull(Project.find(tmp)), specs[0]) }

        // list:pipes: the order, when each runs, the setting, the screens that set it
        write("app/src/main/java/com/demo/fx/feature/player/PlayerActivity.kt", "class PlayerActivity : BaseActivity() {\n    override val screenConfig get() = super.screenConfig.copy(\n        pip = true, keepScreenOn = true,\n        pipes = pipeline { FullScreenVideoPipe runs onCreate },\n    )\n}\n")
        val infos = pipeInfos(assertNotNull(Project.find(tmp))).associateBy { it.name }
        assertEquals("onLeave", infos.getValue("PipPipe").runs)
        assertEquals("ThemeLockPipe", infos.keys.first())
        assertEquals(listOf("PlayerActivity"), infos.getValue("PipPipe").usedBy)
        assertEquals(listOf("PlayerActivity"), infos.getValue("KeepScreenOnPipe").usedBy)
        assertEquals(listOf("PlayerActivity"), infos.getValue("FullScreenVideoPipe").usedBy)
        assertFalse(infos.getValue("FullScreenVideoPipe").inPipeline)
        assertEquals("onResume and onTouch", infos.getValue("IdleLockMillisPipe").runs)

        // purge takes each out, back to make:app's files
        for (name in listOf("pip", "back press", "privacy", "idle lock millis", "full screen video")) {
            val purge = planPipePurge(assertNotNull(Project.find(tmp)), name)
            purge.delete.forEach { it.delete() }
            purge.change.forEach { (f, t) -> f.writeText(t) }
        }
        for ((path, text) in before) assertEquals(text, read(path), path)
        assertFalse(exists("$pipes/pipes/PipPipe.kt"))
    }

    @Test
    fun `screen overrides read every setting and pipe a screen sets`() {
        assertEquals(setOf("orientation", "keepScreenOn", "pipes", "FullScreenVideoPipe"), screenOverrides("override val screenConfig get() = super.screenConfig.copy(orientation = Orientation.SENSOR, keepScreenOn = true, pipes = pipeline { FullScreenVideoPipe runs onCreate })"))
        assertEquals(emptySet(), screenOverrides("class X : BaseActivity()"))
    }

    @Test
    fun `an app from before the pipeline gets it with its first refresh`() {
        makeApp(multi = false)
        // as make:app 0.26 left it: ScreenConfig managed by artisan, no screen/ folder, no pipeline module
        val config = File(tmp, "$base/ScreenConfig.kt")
        val old = config.readText().replace(Regex("""(?s)\n    val pipes:.*?// artisan make:pipe adds a setting here\n"""), "\n").replace("import com.demo.fx.base.screen.Pipeline\nimport com.demo.fx.base.screen.noPipes\n", "")
        config.writeText(managedSource("ScreenConfig.kt", old))
        File(tmp, "$base/screen").deleteRecursively()
        File(tmp, "core/platform/pipeline").deleteRecursively()
        write("settings.gradle.kts", read("settings.gradle.kts").replace("include(\":core:platform:pipeline\")", ""))
        val bootstrapBuild = "core/platform/bootstrap/build.gradle.kts"
        write(bootstrapBuild, read(bootstrapBuild).replace("    api(project(\":core:platform:pipeline\"))\n", ""))

        ensurePipelineModule(assertNotNull(Project.find(tmp)), latest)
        assertTrue(exists("$base/screen/ScreenPipeline.kt") && exists("$pipes/pipeline.kt") && exists("$pipes/pipes/OrientationPipe.kt"))
        assertTrue("include(\":core:platform:pipeline\")" in read("settings.gradle.kts"))
        assertTrue("api(project(\":core:platform:pipeline\"))" in read(bootstrapBuild), read(bootstrapBuild))
        val now = config.readText()
        assertTrue("// artisan make:pipe adds a setting here" in now && !now.startsWith("// artisan:managed"), now)
        // a second refresh leaves the app's files alone, even after make:pipe edits them
        planPipe(assertNotNull(Project.find(tmp)), PipeSpec(featureName("pip"), "picture-in-picture", PipeKind.ON_OFF, listOf("onLeave"))).apply()
        val edited = config.readText() to read("$pipes/pipeline.kt")
        assertEquals(emptyList(), ensurePipelineModule(assertNotNull(Project.find(tmp)), latest))
        assertEquals(edited, config.readText() to read("$pipes/pipeline.kt"))
        assertEquals(1, Regex("""platform:pipeline""").findAll(read(bootstrapBuild)).count())
        assertFalse(exists("$base/ScreenConfig.kt.new") || exists("$pipes/pipeline.kt.new"))
    }

    // ---------- make:database ----------

    @Test
    fun `database answers parse into tables and columns`() {
        assertEquals(listOf("Photo", "PhotoAlbum", "Address", "Category", "Box", "Status", "News", "Tag"), parseTables("photos, photo albums, address, categories, boxes, status, news, tag").map { it.pascal })
        val cols = parseColumns("title, size bytes:long, favourite:bool, takenAt:date, note:string?, id, createdAt")
        assertEquals(listOf("title", "sizeBytes", "favourite", "takenAt", "note"), cols.map { it.name })
        assertEquals(listOf(ColumnType.STRING, ColumnType.LONG, ColumnType.BOOL, ColumnType.DATE, ColumnType.STRING), cols.map { it.type })
        assertEquals("val note: String? = null,", cols.last().kotlinDecl)
        assertEquals("val sizeBytes: Long = 0L,", cols[1].kotlinDecl)
        assertFailsWith<CliError> { parseColumns("size:bigint") }
        assertFailsWith<CliError> { parseColumns("class") }
        assertFailsWith<CliError> { parseTables("class") }
        // the SQL Room writes in schemas/<n>.json for the same entity, so the migration matches it
        val t = DbTable(parseTables("tag")[0], parseColumns("label, color:int, note:string?"))
        assertEquals("CREATE TABLE IF NOT EXISTS `tag` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `color` INTEGER NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL)", t.createSql)
    }

    @Test
    fun `make database writes one database for the app, adds tables with a migration, purge takes it all`() {
        makeApp(multi = true)
        val db = "core/foundation/database/src/main/java/com/demo/fx/database"
        val provider = "data/src/main/java/com/demo/fx/data/DatabaseServiceProvider.kt"
        val tables = listOf(DbTable(parseTables("photo")[0], parseColumns("title, sizeBytes:long")), DbTable(parseTables("album")[0], parseColumns("name")))
        planDatabase(assertNotNull(Project.find(tmp)), "fx.db", tables, latest).apply()

        assertTrue(exists("$db/photo/Photo.kt") && exists("$db/photo/PhotoDao.kt") && exists("$db/album/AlbumDao.kt") && exists("$db/migrations/Migrations.kt"))
        val appDb = read("$db/AppDatabase.kt")
        assertEquals(listOf("Photo", "Album"), existingTables(appDb))
        assertEquals(1, databaseVersion(appDb))
        assertTrue("abstract fun photoDao(): PhotoDao" in appDb && "@Volatile" !in appDb)
        assertTrue("val sizeBytes: Long = 0L," in read("$db/photo/Photo.kt"))
        // one instance: a container singleton, every DAO bound from it
        val prov = read(provider)
        assertTrue("singleton<AppDatabase> { AppDatabase.create(app) }" in prov && "bind<AlbumDao> { get<AppDatabase>().albumDao() }" in prov)
        assertTrue("DatabaseServiceProvider(app)," in read("app/src/main/java/com/demo/fx/boot/Providers.kt"))
        assertTrue("const val NAME = \"fx.db\"" in read("config/src/main/java/com/demo/fx/config/database.kt"))
        assertTrue("include(\":core:foundation:database\")" in read("settings.gradle.kts"))
        assertTrue("implementation(project(\":core:foundation:database\"))" in read("data/build.gradle.kts"))
        val build = read("core/foundation/database/build.gradle.kts")
        assertTrue("alias(libs.plugins.ksp)" in build && "alias(libs.plugins.room)" in build && "ksp(libs.androidx.room.compiler)" in build && "schemaDirectory(" in build)
        assertTrue("alias(libs.plugins.room) apply false" in read("build.gradle.kts"))
        assertTrue("room = { id = \"androidx.room\"" in read("gradle/libs.versions.toml"))

        // again: only the new table, the version + 1 and its migration; a table that's there is left alone
        val tag = DbTable(parseTables("tag")[0], parseColumns("label"))
        val again = planDatabase(assertNotNull(Project.find(tmp)), null, listOf(tables[0], tag), latest)
        assertTrue(again.notes.any { "Photo is already a table" in it })
        assertFalse(again.changed.keys.any { it.endsWith("Photo.kt") })
        again.apply()
        val v2 = read("$db/AppDatabase.kt")
        assertEquals(listOf("Photo", "Album", "Tag"), existingTables(v2))
        assertEquals(2, databaseVersion(v2))
        val mig = read("$db/migrations/Migrations.kt")
        assertTrue("// 1 → 2: tag" in mig && "migration(\n            1, 2," in mig && tag.createSql in mig)
        assertTrue("bind<TagDao> { get<AppDatabase>().tagDao() }" in read(provider))
        assertTrue(planDatabase(assertNotNull(Project.find(tmp)), null, listOf(tag), latest).created.isEmpty())

        // purge database: back to no database
        val run = planPurgeRun(assertNotNull(Project.find(tmp)), listOf("database"))
        assertEquals(emptyList(), run.plans.flatMap { it.blockers })
        applyPurge(run)
        assertFalse(exists("core/foundation/database") || exists(provider) || exists("config/src/main/java/com/demo/fx/config/database.kt"))
        assertFalse("DatabaseServiceProvider" in read("app/src/main/java/com/demo/fx/boot/Providers.kt"))
        assertFalse(":core:foundation:database" in read("settings.gradle.kts") || ":core:foundation:database" in read("data/build.gradle.kts"))
        assertFalse("libs.plugins.room" in read("build.gradle.kts") || "androidx.room" in read("gradle/libs.versions.toml"))
    }

    @Test
    fun `make database needs the multi-module app`() {
        makeApp(multi = false)
        assertFailsWith<CliError> { planDatabase(assertNotNull(Project.find(tmp)), "fx.db", listOf(DbTable(parseTables("photo")[0], emptyList())), latest) }
    }
}

/**
 * The code lines of [kt] that Android Studio's Ctrl+Alt+L would change: two spaces or more between tokens (column
 * alignment). Comments and strings don't count. Generated code is written in Studio's default format.
 */
internal fun reformattedLines(kt: String): List<String> = kt.lines().filter { line ->
    val t = line.trim()
    if (t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")) return@filter false
    val code = t.replace(Regex(""""(?:[^"\\]|\\.)*""""), "\"\"").substringBefore("//").trimEnd()
    Regex("""\S {2,}\S""").containsMatchIn(code)
}
