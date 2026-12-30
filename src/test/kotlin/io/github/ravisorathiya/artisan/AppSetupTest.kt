package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.APP_EVENTS
import io.github.ravisorathiya.artisan.commands.KOTLIN_VERSION
import io.github.ravisorathiya.artisan.commands.pipeMoments
import io.github.ravisorathiya.artisan.commands.raiseKotlin
import io.github.ravisorathiya.artisan.commands.CORE_ORDER
import io.github.ravisorathiya.artisan.commands.THEME_PRESETS
import io.github.ravisorathiya.artisan.commands.appColorsXml
import io.github.ravisorathiya.artisan.commands.brandColors
import io.github.ravisorathiya.artisan.commands.contrast
import io.github.ravisorathiya.artisan.commands.groupCoreIncludes
import io.github.ravisorathiya.artisan.commands.isStudioThemes
import io.github.ravisorathiya.artisan.commands.isStudioBackupRules
import io.github.ravisorathiya.artisan.commands.addTestAdIdsSwitch
import io.github.ravisorathiya.artisan.commands.renameEventRow
import io.github.ravisorathiya.artisan.commands.setApplicationAttr
import io.github.ravisorathiya.artisan.commands.luminance
import io.github.ravisorathiya.artisan.commands.onColor
import io.github.ravisorathiya.artisan.commands.themeSeed
import io.github.ravisorathiya.artisan.commands.PLAYSTORE_EVENTS
import io.github.ravisorathiya.artisan.commands.applyAppScreens
import io.github.ravisorathiya.artisan.commands.checkEventName
import io.github.ravisorathiya.artisan.commands.checkFreshProject
import io.github.ravisorathiya.artisan.commands.firebaseEvents
import io.github.ravisorathiya.artisan.commands.isStudioMainActivity
import io.github.ravisorathiya.artisan.commands.mergeStrings
import io.github.ravisorathiya.artisan.commands.pinnedVersion
import io.github.ravisorathiya.artisan.commands.planAppScreens
import io.github.ravisorathiya.artisan.commands.setSdkLevels
import io.github.ravisorathiya.artisan.commands.wireAppManifest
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
import kotlin.test.assertTrue

private const val STUDIO_THEMES = "<resources xmlns:tools=\"http://schemas.android.com/tools\">\n    <!-- Base application theme. -->\n" +
    "    <style name=\"Base.Theme.Fx\" parent=\"Theme.Material3.DayNight.NoActionBar\">\n        <!-- Customize your {{MODE}} theme here. -->\n" +
    "        <!-- <item name=\"colorPrimary\">@color/my_light_primary</item> -->\n    </style>\n\n    <style name=\"Theme.Fx\" parent=\"Base.Theme.Fx\" />\n</resources>\n"

class AppSetupTest {
    private val tmp: File = Files.createTempDirectory("artisan-app").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun read(path: String) = File(tmp, path).readText()

    private val latest: (String) -> String? = { url ->
        when {
            "jitpack" in url -> "1.6.0"
            "firebase-bom" in url -> "35.2.0"
            "ads-mobile-sdk" in url -> "1.7.0"
            else -> null
        }
    }

    private val studioMain = "package com.demo.fx\n\nimport android.os.Bundle\nimport androidx.activity.enableEdgeToEdge\nimport androidx.appcompat.app.AppCompatActivity\n\n" +
        "class MainActivity : AppCompatActivity() {\n    override fun onCreate(savedInstanceState: Bundle?) {\n        super.onCreate(savedInstanceState)\n" +
        "        enableEdgeToEdge()\n        setContentView(R.layout.activity_main)\n    }\n}\n"

    /** Android Studio's "Empty Views Activity" project, as it comes (AGP 9, catalog, compileSdk block). */
    private fun studioProject(): Project {
        write("settings.gradle.kts", "pluginManagement {\n    repositories {\n        google()\n        mavenCentral()\n    }\n}\ndependencyResolutionManagement {\n    repositories {\n        google()\n        mavenCentral()\n    }\n}\n\nrootProject.name = \"Fx\"\ninclude(\":app\")\n")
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
            "plugins {\n    alias(libs.plugins.android.application)\n}\n\nandroid {\n    namespace = \"com.demo.fx\"\n    compileSdk {\n        version = release(35)\n    }\n\n" +
                "    defaultConfig {\n        applicationId = \"com.demo.fx\"\n        minSdk = 24\n        targetSdk = 35\n        versionCode = 1\n        versionName = \"1.0\"\n    }\n}\n\n" +
                "dependencies {\n    implementation(libs.androidx.core.ktx)\n    implementation(libs.androidx.appcompat)\n    implementation(libs.material)\n}\n",
        )
        write(
            "app/src/main/AndroidManifest.xml",
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n\n    <application\n" +
                "        android:icon=\"@mipmap/ic_launcher\"\n        android:label=\"@string/app_name\"\n        android:theme=\"@style/Theme.Fx\">\n" +
                "        <activity\n            android:name=\".MainActivity\"\n            android:exported=\"true\">\n            <intent-filter>\n" +
                "                <action android:name=\"android.intent.action.MAIN\" />\n\n                <category android:name=\"android.intent.category.LAUNCHER\" />\n" +
                "            </intent-filter>\n        </activity>\n    </application>\n\n</manifest>\n",
        )
        write("app/src/main/java/com/demo/fx/MainActivity.kt", studioMain)
        write(
            "app/src/main/res/layout/activity_main.xml",
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<androidx.constraintlayout.widget.ConstraintLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n" +
                "    android:id=\"@+id/main\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\">\n\n    <TextView\n" +
                "        android:layout_width=\"wrap_content\"\n        android:layout_height=\"wrap_content\"\n        android:text=\"Hello World!\" />\n\n</androidx.constraintlayout.widget.ConstraintLayout>\n",
        )
        write("app/src/main/res/values/strings.xml", "<resources>\n    <string name=\"app_name\">Fx</string>\n</resources>\n")
        write("app/src/main/res/values/themes.xml", STUDIO_THEMES.replace("{{MODE}}", "light"))
        write("app/src/main/res/values-night/themes.xml", STUDIO_THEMES.replace("{{MODE}}", "dark").replace("\n    <style name=\"Theme.Fx\" parent=\"Base.Theme.Fx\" />", ""))
        return assertNotNull(Project.find(tmp))
    }

    private fun makeApp(): Project {
        val p = studioProject()
        checkFreshProject(p)
        writeCoreModules(tmp, latest)
        val q = assertNotNull(Project.find(tmp))
        applyAppScreens(q, planAppScreens(q, latest))
        return assertNotNull(Project.find(tmp))
    }

    /** The 8 core modules by layer, as folders under core/. */
    private val layered = listOf(
        "foundation/common", "foundation/prefs", "foundation/theme",
        "integration/firebase", "integration/ads", "integration/playstore",
        "platform/base", "platform/bootstrap",
    )

    @Test
    fun `a fresh Studio project becomes the whole app`() {
        val p = makeApp()
        // the 8 core modules by layer, included in one grouped block, in their folders
        val settings = read("settings.gradle.kts")
        for (m in layered) {
            val path = ":core:" + m.replace('/', ':')
            assertTrue("include(\"$path\")" in settings, m)
            assertTrue(File(tmp, "core/$m/build.gradle.kts").isFile, m)
            assertTrue(p.modules.any { it.name == path }, m)
        }
        assertTrue("// foundation: what everything stands on" in settings && ":core:foundation:network" in settings && settings.indexOf(":core:foundation:common") < settings.indexOf(":core:platform:bootstrap"), settings)
        // the app reaches them through bootstrap only
        val app = read("app/build.gradle.kts")
        assertTrue("implementation(project(\":core:platform:bootstrap\"))" in app, app)
        assertEquals(1, Regex("""implementation\(project\(":core:""").findAll(app).count(), app)
        // its screens come with their tests, on the testing module (tests only)
        assertTrue("\n\n    testImplementation(project(\":core:platform:testing\"))\n}" in app && "isReturnDefaultValues = true" in app, app)
        for (t in listOf("splash/Splash", "language/Language", "settings/Settings")) assertTrue(File(tmp, "app/src/test/java/com/demo/fx/feature/${t}ViewModelTest.kt").isFile, t)
        assertFalse("testing" in read("core/platform/bootstrap/build.gradle.kts"), "never in the app")
        assertTrue("viewBinding = true" in app && "apply(from = " in app && "core/integration/firebase/debug_config.gradle" in app && "core-splashscreen" in read("gradle/libs.versions.toml"), app)
        assertEquals(1, Regex("""implementation\(libs\.androidx\.appcompat\)""").findAll(app).count(), "the app's own appcompat line, not a second one")
        val bootstrap = read("core/platform/bootstrap/build.gradle.kts")
        for (m in layered - "platform/bootstrap") assertTrue("api(project(\":core:${m.replace('/', ':')}\"))" in bootstrap, m)
        // the layers: ads read the theme, base the prefs and ads, playstore the prefs
        assertTrue("project(\":core:foundation:theme\")" in read("core/integration/ads/build.gradle.kts"))
        assertTrue("project(\":core:foundation:prefs\")" in read("core/integration/playstore/build.gradle.kts"))
        assertTrue("namespace = \"com.demo.fx.core.theme\"" in read("core/foundation/theme/build.gradle.kts"))
        assertTrue("core:integration:firebase" in read("core/integration/firebase/debug_config.gradle"))

        // SDK levels: 37 / 37 / 28 on the app and every module
        assertTrue("    compileSdk = 37\n" in app && "        minSdk = 28\n" in app && "        targetSdk = 37\n" in app && "release(35)" !in app, app)
        for (m in layered) {
            val b = read("core/$m/build.gradle.kts")
            assertTrue("compileSdk = 37" in b && "minSdk = 28" in b, "$m:\n$b")
        }

        // the theme: the palette from the colour (Red = the reference app's), the scheme, AppTheme
        val colors = read("core/foundation/theme/src/main/res/values/app_colors.xml")
        assertTrue("<color name=\"primary\">#FFD32F2F</color>" in colors && "<color name=\"light_ad_card\">" in colors, colors)
        assertTrue("@color/primary" in read("core/foundation/theme/src/main/res/values-night/themes.xml"), "the same primary in dark")
        assertFalse(colors.startsWith("<!-- artisan:managed"), "the palette is the app's")
        assertTrue("name=\"appPrimary\"" in read("core/foundation/theme/src/main/res/values/attrs.xml"))
        assertTrue("name=\"AppTheme.Splash\"" in read("app/src/main/res/values/themes.xml") && "dark_background" in read("app/src/main/res/values-night/themes.xml"))
        // every app layout and drawable on the ?attr/app* scheme
        File(tmp, "app/src/main/res").walkTopDown().filter { it.isFile && it.extension == "xml" && "flag" !in it.name }.forEach {
            val x = it.readText()
            assertFalse(Regex("""\?attr/color[A-Z]|\?android:attr/colorBackground|#FF000000""").containsMatchIn(x), it.path)
        }

        // the manifest: App, AppTheme, locales, the splash is the launcher, Studio's entry gone
        val manifest = read("app/src/main/AndroidManifest.xml")
        assertTrue("android:name=\".App\"" in manifest && "android:localeConfig=\"@xml/locales_config\"" in manifest)
        assertTrue("android:theme=\"@style/AppTheme\"" in manifest && "Theme.Fx" !in manifest, manifest)
        assertTrue("android:theme=\"@style/AppTheme.Splash\"" in manifest && ".feature.splash.SplashActivity" in manifest)
        assertTrue(listOf(".feature.language.LanguageActivity", ".feature.main.MainActivity", ".feature.settings.SettingsActivity").all { it in manifest })
        assertEquals(4, Regex("""android:screenOrientation="nosensor"""").findAll(manifest).count(), manifest)
        assertTrue("android:networkSecurityConfig=\"@xml/network_remote_config\"" in manifest, manifest)
        assertTrue("android:allowBackup=\"false\"" in manifest && "android:dataExtractionRules=\"@xml/data_extraction_rules\"" in manifest && "android:fullBackupContent=\"@xml/backup_rules\"" in manifest, manifest)
        assertFalse("AppLocalesMetadataHolderService" in manifest, "the language is AppPrefs', not AppCompat's")
        assertFalse("android:name=\".MainActivity\"" in manifest, manifest)
        assertEquals(1, Regex("android.intent.category.LAUNCHER").findAll(manifest).count())
        assertTrue("com.google.android.gms.ads.APPLICATION_ID" in manifest && "\${admobAppId}" in manifest, manifest)

        // the screens, in the app's package; Studio's MainActivity replaced
        val src = "app/src/main/java/com/demo/fx"
        assertFalse(File(tmp, "$src/MainActivity.kt").exists())
        for (f in listOf("App.kt", "feature/splash/SplashActivity.kt", "feature/language/LanguageActivity.kt", "feature/language/AppLanguage.kt", "feature/main/MainActivity.kt", "feature/settings/SettingsActivity.kt", "feature/settings/ThemeSheet.kt")) {
            assertTrue(read("$src/$f").startsWith("package com.demo.fx"), f)
        }
        assertFalse(File(tmp, "$src/core").exists(), "base, prefs and the language code live in the core modules")
        // App.kt is one line; the start is in boot/, one file per concern, each one AppBoot.kt names
        val appKt = read("$src/App.kt")
        assertTrue("Bootstrap.inject(this)" in appKt && "import com.demo.fx.boot.inject" in appKt && "setTheme" !in appKt && "route(" !in appKt, appKt)
        val boot = read("$src/boot/AppBoot.kt")
        assertTrue("fun Bootstrap.inject(app: Application)" in boot && ".setTheme(ThemeR.style.AppTheme" in boot && "import com.demo.fx.core.theme.R as ThemeR" in boot, boot)
        val steps = Regex("""\b(\w+Boot)\.(?!kt\b)\w""").findAll(boot).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("AnalyticsBoot", "AdsBoot", "PlayStoreBoot", "UpdateBoot"), steps)
        // the screens: navigation/routes.kt, written as sentences and lined up (like routes/web.php)
        assertFalse(File(tmp, "$src/boot/RoutesBoot.kt").exists())
        assertTrue(".setRoutes(appRoutes)" in boot && "import com.demo.fx.navigation.appRoutes" in boot, boot)
        val routes = read("$src/navigation/routes.kt")
        assertTrue("val appRoutes = routes {" in routes && "    Routes.MAIN opens MainActivity::class\n    Routes.SETTINGS opens SettingsActivity::class\n" in routes, routes)
        assertEquals(emptyList(), reformattedLines(routes), "Ctrl+Alt+L changes nothing")
        steps.forEach { assertTrue(read("$src/boot/$it.kt").startsWith("package com.demo.fx.boot"), it) }
        assertTrue("attachBaseContext" in read("core/platform/base/src/main/java/com/demo/fx/base/BaseActivity.kt"))
        // the Screen Pipeline: BaseActivity applies no setting itself; the timetable lists each pipe, and each has its file
        val baseActivity = read("core/platform/base/src/main/java/com/demo/fx/base/BaseActivity.kt")
        assertFalse("when (config." in baseActivity || "if (config." in baseActivity || "if (!config." in baseActivity, baseActivity)
        assertTrue("flow(Moment.CREATE)" in baseActivity && "flow(Moment.CONTENT)" in baseActivity, baseActivity)
        // the pipes and their timetable live in :core:platform:pipeline; base keeps the engine only
        val pipes = "core/platform/pipeline/src/main/java/com/demo/fx/pipeline"
        val pipeline = read("$pipes/pipeline.kt")
        assertTrue("val appPipeline = pipeline {" in pipeline, pipeline)
        assertFalse(File(tmp, "core/platform/base/src/main/java/com/demo/fx/base/screen/pipes").exists())
        assertFalse(File(tmp, "core/platform/base/src/main/java/com/demo/fx/base/screen/Window.kt").exists())
        assertTrue("ScreenPipeline.install(appPipeline)" in read("$pipes/PipelineInitializer.kt"))
        assertTrue("com.demo.fx.pipeline.PipelineInitializer" in read("core/platform/pipeline/src/main/AndroidManifest.xml"))
        assertTrue("api(project(\":core:platform:pipeline\"))" in read("core/platform/bootstrap/build.gradle.kts"))
        assertTrue("include(\":core:platform:pipeline\")" in read("settings.gradle.kts"))
        assertFalse(pipeline.startsWith("// artisan:managed"), "the timetable is the app's, like routes.kt")
        assertEquals(emptyList(), reformattedLines(pipeline), "Ctrl+Alt+L changes nothing")
        assertEquals(emptyList(), reformattedLines(read("core/platform/base/src/main/java/com/demo/fx/base/ScreenConfig.kt")))
        val listed = pipeMoments(pipeline).keys.toList()
        assertEquals(11, listed.size, pipeline)
        listed.forEach { name ->
            val pipe = read("$pipes/pipes/$name.kt")
            assertTrue("object $name : ScreenPipe {" in pipe && "    override fun handle(screen: BaseActivity, config: ScreenConfig) {" in pipe, pipe)
            assertEquals(emptyList(), reformattedLines(pipe), name)
        }
        assertTrue("// artisan make:pipe adds a setting here" in read("core/platform/base/src/main/java/com/demo/fx/base/ScreenConfig.kt"))
        assertTrue("installSplashScreen()" in read("$src/feature/splash/SplashActivity.kt"))
        assertTrue("main_native" in read("app/src/main/res/layout/activity_main.xml") && "Hello World!" !in read("app/src/main/res/layout/activity_main.xml"))
        val mainUi = read("$src/feature/main/MainActivity.kt")
        assertTrue("Ads.native(this, AdPlacements.main, binding.mainNative" in mainUi && "Ads.loadAppOpen()" in mainUi, mainUi)
        val splashUi = read("$src/feature/splash/SplashActivity.kt")
        assertTrue("viewModel.start(Ads.splashMillis)" in splashUi && "repeatOnLifecycle" in splashUi, splashUi)
        assertTrue("LinearProgressIndicator" in read("app/src/main/res/layout/activity_splash.xml"))
        for (x in listOf("network_remote_config", "backup_rules", "data_extraction_rules")) assertTrue(File(tmp, "app/src/main/res/xml/$x.xml").isFile, x)

        // Settings: language + theme; share, rate, privacy; the version at the bottom. No ad.
        val settingsUi = read("$src/feature/settings/SettingsActivity.kt") + read("app/src/main/res/layout/activity_settings.xml")
        assertTrue("ThemeSheet.show" in settingsUi && "AppTheme.switchTo" in settingsUi && "MaterialAlertDialogBuilder" !in settingsUi)
        assertTrue("theme_ok" in read("app/src/main/res/layout/sheet_theme.xml"))
        assertFalse(Regex("""\bAds\.|AdPlacements|_native|NativeAdView|ads_""").containsMatchIn(settingsUi), "no ad in Settings")
        for (row in listOf("settings_row_language", "settings_row_theme", "settings_row_share", "settings_row_rate", "settings_row_privacy", "settings_version")) assertTrue(row in settingsUi, row)
        assertTrue(listOf("feedback", "premium").none { "settings_row_$it" in settingsUi })
        assertTrue("settings_row_privacy_options" in settingsUi && "isPrivacyOptionsRequired" in settingsUi, "GDPR options only where they apply")

        // strings merged: the app's own kept, the screens' added, in 12 languages
        val strings = read("app/src/main/res/values/strings.xml")
        assertTrue("<string name=\"app_name\" translatable=\"false\">Fx</string>" in strings && "name=\"settings_title\"" in strings && "name=\"ads_no_app_found\"" in strings, strings)
        assertTrue(File(tmp, "app/src/main/res/values-hi/strings.xml").isFile && "name=\"theme_ok\"" in read("app/src/main/res/values-hi/strings.xml"))

        // nothing of the demo app, no placeholder left
        tmp.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "kts", "xml", "gradle", "md", "pro") }.forEach {
            val t = it.readText()
            assertFalse("ravi.myapplication" in t || "ravi/myapplication" in t || "ArtisanPlay" in t, it.path)
            assertFalse("{{" in t, it.path)
            // an <?xml ?> line after the managed marker breaks the resource merger
            if (it.extension == "xml") assertTrue(t.indexOf("<?xml").let { i -> i <= 0 }, it.path)
        }
    }

    @Test
    fun `make app refuses a project that has the core modules, and a second run`() {
        makeApp()
        assertFailsWith<CliError> { checkFreshProject(assertNotNull(Project.find(tmp))) }
    }

    @Test
    fun `the app's own files are kept`() {
        val p = studioProject()
        write("app/src/main/java/com/demo/fx/MainActivity.kt", studioMain.replace("    }\n}\n", "    }\n\n    fun mine() = 1\n}\n"))
        assertFalse(isStudioMainActivity(read("app/src/main/java/com/demo/fx/MainActivity.kt")))
        assertTrue(isStudioMainActivity(studioMain))
        writeCoreModules(tmp, latest)
        val plan = planAppScreens(assertNotNull(Project.find(tmp)), latest)
        assertEquals(listOf("app/src/main/java/com/demo/fx/MainActivity.kt"), plan.replacing, "asked before it goes")
        assertTrue(p.root.isDirectory)
    }

    @Test
    fun `sdk levels in every form`() {
        val agp9 = "android {\n    compileSdk {\n        version = release(36) {\n            minorApiLevel = 1\n        }\n    }\n    defaultConfig {\n        minSdk = 24\n    }\n}\n"
        assertEquals("android {\n    compileSdk = 37\n    defaultConfig {\n        minSdk = 28\n        targetSdk = 37\n    }\n}\n", setSdkLevels(agp9, kts = true))
        val groovy = "android {\r\n    compileSdkVersion 34\r\n    defaultConfig {\r\n        minSdkVersion 21\r\n        targetSdkVersion 34\r\n    }\r\n}\r\n"
        assertEquals("android {\r\n    compileSdk 37\r\n    defaultConfig {\r\n        minSdk 28\r\n        targetSdk 37\r\n    }\r\n}\r\n", setSdkLevels(groovy, kts = false))
    }

    @Test
    fun `the pinned version of a library, wherever it is`() {
        val toml = """
            [versions]
            material = "1.13.0"

            [libraries]
            material = { group = "com.google.android.material", name = "material", version.ref = "material" }
            ump = { module = "com.google.android.ump:user-messaging-platform", version = "4.0.0" }
        """.trimIndent()
        assertEquals("1.13.0", pinnedVersion(toml, "com.google.android.material:material"))
        assertEquals("4.0.0", pinnedVersion(toml, "com.google.android.ump:user-messaging-platform"))
        assertEquals("2.1.0", pinnedVersion("""implementation("com.google.android.play:app-update:2.1.0")""", "com.google.android.play:app-update"))
        assertEquals(null, pinnedVersion(toml, "androidx.core:core-ktx"))
    }

    @Test
    fun `the screens' and the Play Store's events are documented, and only those`() {
        val fire = Regex("""(?:firebaseEvent|\bevent)\(\s*"([a-z][a-z0-9_]*)"""")
        for ((dir, sections) in listOf("app" to APP_EVENTS, "playstore" to PLAYSTORE_EVENTS)) {
            val stubs = File("src/main/resources/templates/$dir").listFiles()!!.filter { it.name.endsWith(".kt.stub") }.joinToString("\n") { it.readText() }
            val fired = fire.findAll(stubs).map { it.groupValues[1] }.toSet()
            val documented = sections.flatMap { s -> s.third.map { it.first } }
            assertEquals(fired, documented.toSet(), dir)
            assertEquals(documented.size, documented.toSet().size, "$dir: no duplicates")
            documented.forEach { checkEventName(it) }
        }
    }

    @Test
    fun `check events sees the modules' calls and the placements`() {
        makeApp()
        val code = assertNotNull(firebaseEvents(assertNotNull(Project.find(tmp))))
        val all = code.values.flatten().toSet()
        // Ads.event( on one line, the name on the next (SplashAd.kt)
        assertTrue("splash_offline" in all && "exit_dlg_show" in all && "gdpr_load" in all, code.toString())
        // built at run time from AdPlacements.kt
        assertTrue("main_native_show" in all && "main_native_success" in all && "exit_native_click" in all, code.toString())
        // built at run time from the screens (BaseActivity): <screen>_inter_* / <screen>_appopen_*
        assertTrue("language_inter_show" in all && "main_appopen_load" in all && "splash_appopen_dismiss" in all, code.toString())
        assertTrue("splash_to_lang" in all && "update_available" in all && "settings_rate_click" in all)
    }

    @Test
    fun `manifest and strings edits`() {
        val m = "<manifest>\n    <application android:name=\".Mine\" android:theme=\"@style/T\">\n    </application>\n</manifest>\n"
        assertFailsWith<CliError> { wireAppManifest(m) }
        assertEquals(
            "<resources>\n    <string name=\"a\">A</string>\n    <string name=\"b\">B</string>\n</resources>\n",
            mergeStrings("<resources>\n    <string name=\"a\">A</string>\n</resources>\n", "    <string name=\"a\">X</string>\n    <string name=\"b\">B</string>\n"),
        )
    }

    @Test
    fun `Studio's theme files are replaced, the app's own are asked about`() {
        assertTrue(isStudioThemes(STUDIO_THEMES))
        assertFalse(isStudioThemes(STUDIO_THEMES.replace("<!-- <item name=\"colorPrimary\">@color/my_light_primary</item> -->", "<item name=\"colorPrimary\">@color/mine</item>")))
        studioProject()
        write("app/src/main/res/values/themes.xml", STUDIO_THEMES.replace("<!-- <item", "<item").replace("</item> -->", "</item>"))
        writeCoreModules(tmp, latest)
        val plan = planAppScreens(assertNotNull(Project.find(tmp)), latest)
        assertEquals(listOf("app/src/main/res/values/themes.xml"), plan.replacing)
        assertTrue("app/src/main/res/values-night/themes.xml" in plan.changed.keys)
    }

    @Test
    fun `one colour gives the whole palette, the brand the same in light and dark`() {
        // Red is the reference app's app_colors.xml, value for value
        val ref = File("D:/add_ons/projects/me/ArtisanPlay/core/foundation/theme/src/main/res/values/app_colors.xml")
        val red = appColorsXml(THEME_PRESETS.first())
        if (ref.isFile) {
            val values = { x: String -> Regex("""name="(\w+)">(#\w+)""").findAll(x).map { it.groupValues[1] to it.groupValues[2] }.toList() }
            assertEquals(values(ref.readText()), values(red))
        }
        for (seed in THEME_PRESETS) {
            val c = brandColors(seed)
            assertEquals(8, c.size, seed.name)
            assertTrue(c.values.all { Regex("#FF[0-9A-F]{6}").matches(it) }, "${seed.name}: $c")
            assertEquals("#FF%06X".format(seed.primary), c["primary"], "${seed.name}: the brand colour as picked, both modes")
            // readable: text on the button, and the colour itself on both backgrounds
            assertTrue(contrast(seed.primary, c.getValue("on_primary").takeLast(6).toInt(16)) >= 3.0, seed.name)
            assertTrue(contrast(seed.primary, 0xFAFAFA) >= 2.5 && contrast(seed.primary, 0x09090B) >= 2.5, seed.name)
            // the containers: light tint in light mode, deep tone in dark mode
            assertTrue(luminance(c.getValue("light_primary_container").takeLast(6).toInt(16)) > luminance(c.getValue("dark_primary_container").takeLast(6).toInt(16)), seed.name)
        }
        assertEquals(0xFFFFFF, onColor(0x1976D2))
        assertEquals(0x000000, onColor(0xFFEB3B))
        assertEquals(0x00897B, themeSeed("teal").primary)
        assertEquals(0x6750A4, themeSeed("#6750a4").primary)
        assertEquals(0x6750A4, themeSeed("6750A4").primary)
        assertFailsWith<CliError> { themeSeed("#abc") }
        assertFailsWith<CliError> { themeSeed("mauve") }
        val xml = appColorsXml(themeSeed("Teal"))
        assertTrue("<color name=\"primary\">#FF00897B</color>" in xml && "<color name=\"dark_background\">#FF09090B</color>" in xml && "Teal #00897B" in xml, xml)
        assertFalse("light_primary\"" in xml || "dark_primary\"" in xml || "light_accent" in xml, "one brand value, no per-mode copy")
        assertEquals(4 + 12 + 12 + 2, Regex("<color ").findAll(xml).count(), "4 brand, 12 light, 12 dark, 2 over pictures")
    }

    @Test
    fun `make app raises Kotlin for the Firebase libraries, never lowers it`() {
        // Studio's template: AGP's built-in Kotlin, no Kotlin line at all
        val studioToml = "[versions]\nagp = \"9.5.3\"\n\n[libraries]\n\n[plugins]\nandroid-application = { id = \"com.android.application\", version.ref = \"agp\" }\n"
        val studioRoot = "plugins {\n    alias(libs.plugins.android.application) apply false\n}\n"
        val (root, toml, note) = raiseKotlin(studioRoot, studioToml, kts = true)
        assertTrue("    alias(libs.plugins.kotlin.android) apply false\n" in root, root)
        assertTrue("kotlin = \"$KOTLIN_VERSION\"" in toml!! && "kotlin-android = { id = \"org.jetbrains.kotlin.android\", version.ref = \"kotlin\" }" in toml, toml)
        assertTrue(note != null && KOTLIN_VERSION in note)
        assertEquals(Triple(root, toml, null), raiseKotlin(root, toml, kts = true), "a second run changes nothing")

        // an older template: kotlin 2.0.21 by version.ref, raised in [versions] (compose's plugin shares it)
        val old = studioToml.replace("agp = \"9.5.3\"\n", "agp = \"8.7.0\"\nkotlin = \"2.0.21\"\n") +
            "kotlin-android = { id = \"org.jetbrains.kotlin.android\", version.ref = \"kotlin\" }\n"
        val raised = raiseKotlin(studioRoot, old, kts = true)
        assertTrue("kotlin = \"$KOTLIN_VERSION\"" in raised.second!! && "2.0.21" !in raised.second!!, raised.second)
        assertEquals(studioRoot, raised.first)

        // newer than ours: left alone
        val newer = old.replace("2.0.21", "2.5.0")
        assertEquals(Triple(studioRoot, newer, null), raiseKotlin(studioRoot, newer, kts = true))

        // Groovy, no catalog: one plugins line, or its version raised
        val groovy = "plugins {\n    id 'com.android.application' version '9.5.3' apply false\n}\n"
        val g = raiseKotlin(groovy, null, kts = false).first
        assertTrue("    id 'org.jetbrains.kotlin.android' version '$KOTLIN_VERSION' apply false\n" in g, g)
        assertTrue("version '$KOTLIN_VERSION'" in raiseKotlin(g.replace(KOTLIN_VERSION, "2.1.0"), null, kts = false).first)
    }

    @Test
    fun `the core includes are grouped by layer`() {
        val s = "rootProject.name = \"Fx\"\ninclude(\":app\")\n" + CORE_ORDER.reversed().joinToString("") { "include(\"${it.defaultPath}\")\n" } + "include(\":ai\")\n"
        val g = groupCoreIncludes(s, kts = true)
        // :config sits at the root, right after :app; then the core modules by layer
        assertTrue(g.startsWith("rootProject.name = \"Fx\"\ninclude(\":app\")\n\n// the switches:"), g)
        assertTrue(g.indexOf("include(\":config\")") < g.indexOf("// core, by layer."), g)
        assertTrue(g.indexOf(":core:foundation:common") < g.indexOf(":core:integration:firebase") && g.indexOf(":core:integration:playstore") < g.indexOf(":core:platform:base"), g)
        assertTrue(g.trimEnd().endsWith("include(\":ai\")"), g)
        assertEquals(1, Regex("""include\(":core:platform:bootstrap"\)""").findAll(g).count())
        assertEquals(g, groupCoreIncludes(g, kts = true), "a second run changes nothing")
        assertEquals("include ':app'\n", groupCoreIncludes("include ':app'\n", kts = false), "no core modules: unchanged")
    }

    @Test
    fun `backup is off, Studio's backup rules are replaced, and ads_init becomes admob_init`() {
        val m = "<manifest>\n    <application\n        android:allowBackup=\"true\"\n        android:label=\"Fx\">\n    </application>\n</manifest>\n"
        val off = setApplicationAttr(m, "android:allowBackup", "false")
        assertTrue("android:allowBackup=\"false\"" in off && "\"true\"" !in off, off)
        val rules = setApplicationAttr(off, "android:dataExtractionRules", "@xml/data_extraction_rules")
        assertTrue("        android:dataExtractionRules=\"@xml/data_extraction_rules\"" in rules, rules)

        assertTrue(isStudioBackupRules("<full-backup-content>\n    <!--\n   <include domain=\"sharedpref\" path=\".\"/>\n-->\n</full-backup-content>"))
        assertFalse(isStudioBackupRules("<full-backup-content>\n    <exclude domain=\"sharedpref\" path=\".\"/>\n</full-backup-content>"))

        val doc = "| `ads_init`      | `Ads.init()` | The ads SDK started |\n"
        assertEquals("| `admob_init`    | `Ads.init()` | The ads SDK started |\n", renameEventRow(doc, "ads_init", "admob_init"))
        assertEquals(doc + "| `admob_init` | x | y |\n", renameEventRow(doc + "| `admob_init` | x | y |\n", "ads_init", "admob_init"))
    }

    @Test
    fun `an older AppSwitches gets the TEST_AD_IDS switch and its enum, once`() {
        val old = "object AppSwitches {\n    const val ENABLE_LIVE_AD = false\n    val ADMOB_APP_ID: String get() = \"x\"\n\n    enum class AppLoggingVolumeEnum { FULL, MEDIUM, LOW, NONE }\n}\n"
        val up = assertNotNull(addTestAdIdsSwitch(old))
        assertTrue("    val ADMOB_APP_ID: String get() = \"x\"\n    // 🧪" in up && "    val TEST_AD_IDS = TestAdIdsEnum.NEXT_GEN\n" in up, up)
        assertTrue("{ FULL, MEDIUM, LOW, NONE }\n    enum class TestAdIdsEnum { NEXT_GEN, ADMOB }\n" in up, up)
        assertEquals(null, addTestAdIdsSwitch(up))
    }
}
