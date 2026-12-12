package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.PROVIDE_MARKER
import io.github.ravisorathiya.artisan.commands.ROUTE_MARKER
import io.github.ravisorathiya.artisan.commands.addActivity
import io.github.ravisorathiya.artisan.commands.addDataProvide
import io.github.ravisorathiya.artisan.commands.addGroupedInclude
import io.github.ravisorathiya.artisan.commands.addImport
import io.github.ravisorathiya.artisan.commands.addProvideLine
import io.github.ravisorathiya.artisan.commands.addRoute
import io.github.ravisorathiya.artisan.commands.addRouteLine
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
    fun `imports, provide lines and Data provide`() {
        assertEquals("package a\n\nimport b.C\n", addImport("package a\n", "b.C"))
        assertEquals("package a\n\nimport b.A\nimport b.C\n", addImport("package a\n\nimport b.A\n", "b.C"))
        assertEquals("package a\n\nimport b.C\n", addImport("package a\n\nimport b.C\n", "b.C"))

        val app = "package com.x\n\nimport com.x.bootstrap.Bootstrap\n\nclass App {\n    fun onCreate() {\n        Bootstrap\n            .setTheme(1, 0)\n    }\n}\n"
        val commented = addDataProvide(app.replace("        Bootstrap\n", "        // the one chain\n        Bootstrap\n"), "com.x")
        assertTrue("        $PROVIDE_MARKER\n\n        // the one chain\n        Bootstrap\n" in commented, commented)
        val withData = addDataProvide(app, "com.x")
        assertTrue("        Data.provide(this)\n        $PROVIDE_MARKER\n\n        Bootstrap\n" in withData && "import com.x.data.Data\n" in withData, withData)
        assertEquals(withData, addDataProvide(withData, "com.x"))
        val withEditor = assertNotNull(addProvideLine(withData, "com.x.feature.editor.data.EditorData"))
        assertTrue("        Data.provide(this)\n        EditorData.provide(this)\n        $PROVIDE_MARKER" in withEditor && "import com.x.feature.editor.data.EditorData" in withEditor, withEditor)
        assertNull(addProvideLine(app, "com.x.feature.editor.data.EditorData"))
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

        assertTrue("object Locator" in read("domain/src/main/java/com/demo/fx/domain/Locator.kt"))
        assertTrue("object Data" in read("data/src/main/java/com/demo/fx/data/Data.kt") && "project(\":domain\")" in read("data/build.gradle.kts"))
        val app = read("app/build.gradle.kts")
        assertTrue("implementation(project(\":feature:main\"))" in app && "implementation(project(\":data\"))" in app, app)
        val appKt = read("app/src/main/java/com/demo/fx/App.kt")
        assertTrue("Data.provide(this)" in appKt && PROVIDE_MARKER in appKt && "import com.demo.fx.data.Data" in appKt, appKt)
        assertTrue("route(Routes.MAIN, MainActivity::class.java)" in appKt && ROUTE_MARKER in appKt, appKt)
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
        val appKt = read("app/src/main/java/com/demo/fx/App.kt")
        assertTrue("route(Routes.PHOTO_EDITOR, PhotoEditorActivity::class.java)" in appKt && "import com.demo.fx.feature.photoeditor.PhotoEditorActivity" in appKt, appKt)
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
        assertTrue("screenViewModel { handle -> EditorViewModel(application, handle, Locator.get()) }" in activity && "import com.demo.fx.domain.Locator" in activity, activity)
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
        val appKt = read("app/src/main/java/com/demo/fx/App.kt")
        assertTrue("EditorData.provide(this)" in appKt && "import com.demo.fx.feature.editor.presentation.EditorActivity" in appKt, appKt)
        assertFalse(read("feature/editor/domain/build.gradle.kts").contains("viewBinding"))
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
        assertTrue("route(Routes.EDITOR, EditorActivity::class.java)" in read("app/src/main/java/com/demo/fx/App.kt"))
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
        val before = listOf("settings.gradle.kts", "app/build.gradle.kts", "app/src/main/java/com/demo/fx/App.kt", "core/platform/base/src/main/java/com/demo/fx/base/nav/Routes.kt").associateWith { read(it) }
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
        assertFalse("EDITOR" in read("app/src/main/java/com/demo/fx/App.kt"))
    }
}
