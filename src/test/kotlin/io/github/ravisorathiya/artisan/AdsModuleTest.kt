package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.DIRECTED_ADS_LAYOUTS
import io.github.ravisorathiya.artisan.commands.fixMoreApps
import io.github.ravisorathiya.artisan.commands.followDirection
import io.github.ravisorathiya.artisan.commands.ADS_EVENTS
import io.github.ravisorathiya.artisan.commands.ADS_KEYS
import io.github.ravisorathiya.artisan.commands.ModuleKind
import io.github.ravisorathiya.artisan.commands.aarMetadataProblem
import io.github.ravisorathiya.artisan.commands.addAdsKeys
import io.github.ravisorathiya.artisan.commands.ADS_RES
import io.github.ravisorathiya.artisan.commands.managedXml
import io.github.ravisorathiya.artisan.commands.adPlacementsSource
import io.github.ravisorathiya.artisan.commands.adsSources
import io.github.ravisorathiya.artisan.commands.badPlacementNames
import io.github.ravisorathiya.artisan.commands.documentPlacementEvents
import io.github.ravisorathiya.artisan.commands.ensureCommonModule
import io.github.ravisorathiya.artisan.commands.ensureCoreModule
import io.github.ravisorathiya.artisan.commands.upgradeAdsBuild
import io.github.ravisorathiya.artisan.commands.parsePlacements
import io.github.ravisorathiya.artisan.commands.placementEvents
import io.github.ravisorathiya.artisan.commands.refreshAdsModule
import io.github.ravisorathiya.artisan.commands.applyAnalyticsModule
import io.github.ravisorathiya.artisan.commands.bumpCatalogVersion
import io.github.ravisorathiya.artisan.commands.checkEventName
import io.github.ravisorathiya.artisan.commands.documentModuleEvents
import io.github.ravisorathiya.artisan.commands.findFirebaseModule
import io.github.ravisorathiya.artisan.commands.minorStepDowns
import io.github.ravisorathiya.artisan.commands.parseEventDoc
import io.github.ravisorathiya.artisan.commands.screenAdEvents
import io.github.ravisorathiya.artisan.commands.parseAdScreens
import io.github.ravisorathiya.artisan.commands.dropEventRows
import io.github.ravisorathiya.artisan.commands.isOldAdEvent
import io.github.ravisorathiya.artisan.commands.planAnalyticsModule
import io.github.ravisorathiya.artisan.commands.setLibVersion
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdsModuleTest {
    private val tmp: File = Files.createTempDirectory("artisan-ads").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun read(path: String) = File(tmp, path).readText()
    private fun created(plan: io.github.ravisorathiya.artisan.commands.AnalyticsModulePlan) = plan.created.keys.filter { it.endsWith(".kt") }.map { read(it) }

    private val latest: (String) -> String? = { url ->
        when {
            "jitpack" in url -> "1.4.0"
            "firebase-bom" in url -> "35.1.0"
            "ads-mobile-sdk" in url -> "1.6.0"
            "lifecycle-process" in url -> "2.11.0"
            "compose-bom" in url -> "2025.01.00"
            "timber" in url -> "5.0.1"
            "coroutines" in url -> "1.11.0"
            else -> null
        }
    }

    /** A catalog project with a Compose app, a feature library and a JVM module; the Firebase module made first. */
    private fun project(compose: Boolean = true): Project {
        write("settings.gradle.kts", "dependencyResolutionManagement {\n    repositories {\n        google()\n    }\n}\ninclude(\":app\")\ninclude(\":feature\")\ninclude(\":domain\")\n")
        write("build.gradle.kts", "plugins {\n    alias(libs.plugins.android.application) apply false\n    alias(libs.plugins.kotlin.android) apply false\n}\n")
        write(
            "gradle/libs.versions.toml",
            "[versions]\nagp = \"9.3.3\"\nkotlin = \"2.4.10\"\nlifecycle = \"2.9.0\"\n\n[libraries]\n" +
                "androidx-lifecycle-viewmodel = { module = \"androidx.lifecycle:lifecycle-viewmodel\", version.ref = \"lifecycle\" }\n" +
                "androidx-lifecycle-process = { module = \"androidx.lifecycle:lifecycle-process\", version.ref = \"lifecycle\" }\n" +
                "androidx-compose-bom = { module = \"androidx.compose:compose-bom\", version = \"2024.12.01\" }\n\n[plugins]\n" +
                "android-application = { id = \"com.android.application\", version.ref = \"agp\" }\nandroid-library = { id = \"com.android.library\", version.ref = \"agp\" }\n" +
                "kotlin-android = { id = \"org.jetbrains.kotlin.android\", version.ref = \"kotlin\" }\nkotlin-compose = { id = \"org.jetbrains.kotlin.plugin.compose\", version.ref = \"kotlin\" }\n" +
                "jetbrains-kotlin-jvm = { id = \"org.jetbrains.kotlin.jvm\", version.ref = \"kotlin\" }\n",
        )
        write(
            "app/build.gradle.kts",
            "plugins {\n    alias(libs.plugins.android.application)\n    alias(libs.plugins.kotlin.android)\n" + (if (compose) "    alias(libs.plugins.kotlin.compose)\n" else "") +
                "}\nandroid {\n    namespace = \"com.demo.fx\"\n    compileSdk = 36\n    defaultConfig {\n        minSdk = 26\n    }\n" +
                (if (compose) "    buildFeatures {\n        compose = true\n    }\n" else "") + "}\ndependencies {\n    implementation(libs.androidx.lifecycle.viewmodel)\n" +
                (if (compose) "    implementation(platform(libs.androidx.compose.bom))\n" else "") + "}\n",
        )
        write("feature/build.gradle.kts", "plugins {\n    alias(libs.plugins.android.library)\n}\nandroid { namespace = \"com.demo.fx.feature\" }\n\ndependencies {\n    implementation(libs.androidx.lifecycle.viewmodel)\n}\n")
        write("domain/build.gradle.kts", "plugins {\n    alias(libs.plugins.jetbrains.kotlin.jvm)\n}\n")
        ensureCommonModule(assertNotNull(Project.find(tmp)), latest)
        ensureCoreModule(assertNotNull(Project.find(tmp)), ModuleKind.THEME, latest)
        ensureCoreModule(assertNotNull(Project.find(tmp)), ModuleKind.NETWORK, latest)
        val p = assertNotNull(Project.find(tmp))
        applyAnalyticsModule(p, planAnalyticsModule(p, latest = latest))
        return assertNotNull(Project.find(tmp))
    }

    @Test
    fun `OkHttp steps down to the newest version the app's compileSdk builds`() {
        val min = mapOf("5.5.1" to 37, "5.5.0" to 37, "5.4.0" to 36, "5.3.2" to 1)
        val versions = listOf("5.3.2", "5.4.0", "5.5.0", "5.5.1")
        assertEquals("5.4.0", io.github.ravisorathiya.artisan.commands.newestFitting(versions, "5.5.1", 36) { min[it] })
        assertEquals("5.5.1", io.github.ravisorathiya.artisan.commands.newestFitting(versions, "5.5.1", 37) { min[it] })
        assertEquals("5.3.2", io.github.ravisorathiya.artisan.commands.newestFitting(versions, "5.5.1", 35) { min[it] })
        assertEquals(null, io.github.ravisorathiya.artisan.commands.newestFitting(versions, "5.5.1", 30) { 40 })
    }

    @Test
    fun `the network module has Retrofit, OkHttp, its R8 rules, and More Apps fetches through it`() {
        val p = project()
        val net = read("core/foundation/network/build.gradle.kts")
        listOf("api(libs.retrofit)", "api(libs.retrofit.converter.gson)", "api(libs.okhttp)", "implementation(libs.okhttp.logging.interceptor)",
            "implementation(project(\":core:foundation:common\"))", "consumerProguardFiles(\"consumer-rules.pro\")").forEach { assertTrue(it in net, "$it\n$net") }
        val toml = read("gradle/libs.versions.toml")
        assertTrue("retrofit = { module = \"com.squareup.retrofit2:retrofit\", version = \"3.0.0\" }" in toml, toml)
        val rules = read("core/foundation/network/consumer-rules.pro")
        assertTrue("@retrofit2.http.* <methods>" in rules && "kotlin.coroutines.Continuation" in rules && "SerializedName" in rules && "-dontwarn okhttp3.**" in rules)
        val src = "core/foundation/network/src/main/java/com/demo/fx/network"
        assertTrue("import com.demo.fx.common.net.isOnline" in read("$src/Network.kt"))
        assertTrue("throw e" in read("$src/SafeCall.kt") && "sealed interface ApiResult" in read("$src/ApiResult.kt"))
        assertTrue("android.permission.INTERNET" in read("core/foundation/network/src/main/AndroidManifest.xml"))

        val plan = planAnalyticsModule(p, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS)
        applyAnalyticsModule(p, plan)
        val ads = read("core/integration/ads/build.gradle.kts")
        assertTrue("implementation(project(\":core:foundation:network\"))" in ads, ads)
        val more = read("core/integration/ads/src/main/java/com/demo/fx/ads/moreapps/MoreApps.kt")
        assertTrue("import com.demo.fx.network.safeCall" in more && "interface MoreAppsApi" in more && "@Keep\ndata class MoreAppDto" in more, more)
        assertFalse("HttpURLConnection" in more || "org.json" in more)
        assertTrue("Network.init(app)" in read("core/integration/ads/src/main/java/com/demo/fx/ads/Ads.kt"))

        // an ads module from before 0.25.7 gets the network line on update
        val old = File(tmp, "core/integration/ads/build.gradle.kts")
        old.writeText(ads.replace("    implementation(project(\":core:foundation:network\"))\n", ""))
        val upgraded = assertNotNull(upgradeAdsBuild(assertNotNull(Project.find(tmp)), old, latest))
        assertTrue("implementation(project(\":core:foundation:network\"))" in upgraded, upgraded)
    }

    @Test
    fun `the ads module sits on the Firebase and common modules and is wired everywhere but there`() {
        val p = project()
        val fb = assertNotNull(findFirebaseModule(p))
        assertEquals(":core:firebase", fb.name)
        assertEquals("com.demo.fx.firebase", fb.pkg)

        val plan = planAnalyticsModule(p, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS)
        applyAnalyticsModule(p, plan)
        val build = read("core/integration/ads/build.gradle.kts")
        assertTrue("    api(project(\":core:firebase\"))\n" in build && "    api(libs.ads.mobile.sdk)\n" in build && "    implementation(libs.androidx.lifecycle.process)\n" in build, build)
        assertTrue("    implementation(project(\":core:foundation:common\"))\n" in build && "    implementation(project(\":core:foundation:theme\"))\n" in build &&"implementation(libs.ump)" in build && "        viewBinding = true\n" in build, build)
        assertTrue("compose" !in build, "views only: no Compose wrappers")
        assertTrue("event-box" !in build && "firebase-bom" !in build, "Firebase things stay in the Firebase module")

        // wired into the app and the feature, never back into the Firebase module (a cycle)
        assertEquals(listOf(":app", ":feature"), plan.wired)
        assertTrue("core:ads" !in read("core/firebase/build.gradle.kts"))

        // versions: the latest SDK; lifecycle-process shares "lifecycle" with the viewmodel, so it gets its own version
        val toml = read("gradle/libs.versions.toml")
        assertTrue("ads-mobile-sdk = { module = \"com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk\", version = \"1.6.0\" }" in toml, toml)
        assertTrue("androidx-lifecycle-process = { module = \"androidx.lifecycle:lifecycle-process\", version = \"2.11.0\" }" in toml, toml)
        assertTrue("lifecycle = \"2.9.0\"" in toml, "the shared ref (the viewmodel's) didn't move")
        assertEquals("2.11.0", plan.pinned["androidx.lifecycle:lifecycle-process"])
        assertEquals("gradle/libs.versions.toml", plan.pinFile)

        // the code: <app>.ads, its folders, imports from the Firebase module
        val base = "core/integration/ads/src/main/java/com/demo/fx/ads"
        for (f in adsSources().filter { it !in ModuleKind.ADS.owned }) {
            val pkg = "com.demo.fx.ads" + f.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else ".$it" }
            assertTrue(read("$base/$f").startsWith("// artisan:managed ") && "\npackage $pkg\n" in read("$base/$f"), f)
            assertTrue("{{" !in read("$base/$f"), f)
        }
        assertTrue(created(plan).any { "import com.demo.fx.firebase.remote.AdsConstant" in it }, "the ads read the Firebase module's AdsConstant")
        assertTrue("{{" !in read("core/integration/ads/README.md") && "ravi" !in read("core/integration/ads/README.md"))

        // once only
        assertFailsWith<CliError> { planAnalyticsModule(assertNotNull(Project.find(tmp)), ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS) }
    }

    @Test
    fun `the ads module needs the common module`() {
        project(compose = false)
        File(tmp, "core/foundation/common").deleteRecursively()
        write("settings.gradle.kts", read("settings.gradle.kts").replace("include(\":core:foundation:common\")\n", ""))
        val e = assertFailsWith<CliError> { planAnalyticsModule(assertNotNull(Project.find(tmp)), ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS) }
        assertTrue(":core:foundation:common" in e.message.orEmpty(), e.message)
    }

    @Test
    fun `the ads module needs the Firebase module first`() {
        write("settings.gradle.kts", "include(\":app\")\n")
        write("app/build.gradle.kts", "plugins {\n    id(\"com.android.application\")\n}\nandroid {\n    namespace = \"com.x\"\n}\n")
        val p = assertNotNull(Project.find(tmp))
        assertNull(findFirebaseModule(p))
        val e = assertFailsWith<CliError> { planAnalyticsModule(p, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS) }
        assertTrue("make:firebase" in e.message.orEmpty())
    }

    @Test
    fun `an older AdsConstant gets the keys the ads read, once`() {
        val old = "package x.firebase.remote\n\nobject AdsConstant {\n    const val APP_ID = \"x\"\n    var splashAppOpenAd by remoteAdUnit(\"a\")\n}\n"
        val updated = assertNotNull(addAdsKeys(old))
        assertTrue("var splashAppOpenAd by remoteAdUnit(\"a\")" in updated, "kept as it was")
        assertEquals(1, Regex("var splashAppOpenAd ").findAll(updated).count())
        for ((key, line) in ADS_KEYS) assertTrue(line in updated || Regex("""\b(var|val) $key\b""").containsMatchIn(updated), key)
        assertEquals(1, Regex("""\bval APP_ID\b""").findAll(updated).count(), "the app's own APP_ID kept, no second one")
        assertTrue(updated.trimEnd().endsWith("}") && "// region ➕ Added by make:ads" in updated && "    // endregion\n}" in updated.replace("\r\n", "\n"))
        assertNull(addAdsKeys(updated), "nothing missing the second time")
    }

    @Test
    fun `the module's own events are valid, match the code, and go in event md`() {
        val stubs = File("src/main/resources/templates/ads").listFiles()!!.filter { it.name.endsWith(".kt.stub") }.joinToString("\n") { it.readText() }
        val fired = Regex("""(?:firebaseEvent|\bevent)\(\s*"([a-z][a-z0-9_]*)"""").findAll(stubs).map { it.groupValues[1] }.toSet()
        val documented = ADS_EVENTS.flatMap { it.third }.map { it.first }.toSet()
        assertEquals(fired, documented, "every fixed event the module fires is documented, and only those")
        documented.forEach { checkEventName(it) }

        val p = project(compose = false)
        write("ai/src/main/java/ai/README.md", "x")
        write("ai/src/main/java/ai/event/event.md", "# Events\n")
        val q = assertNotNull(Project.find(tmp))
        val plan = planAnalyticsModule(q, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS)
        applyAnalyticsModule(q, plan)
        assertEquals(documented.size, documentModuleEvents(q, plan))
        val doc = parseEventDoc(read("ai/src/main/java/ai/event/event.md"))
        assertTrue(listOf("Ads", "SplashAd", "MoreApps", "ExitAdDialog", "GDPR").all { it in doc }, doc.keys.toString())
        assertTrue("Interstitial" !in doc && "AppOpenAds" !in doc, "inter / appopen events carry the screen: screenAdEvents")
        assertTrue(p.root.isDirectory)
    }

    @Test
    fun `v2 the module has its layouts, the shimmer, and AdPlacements from the keys AdsConstant has`() {
        val p = project(compose = false)
        applyAnalyticsModule(p, planAnalyticsModule(p, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS))
        for (r in ADS_RES) assertTrue(read("core/integration/ads/src/main/res/$r").startsWith("<!-- artisan:managed "), r)
        assertTrue("implementation(libs.facebook.shimmer)" in read("core/integration/ads/build.gradle.kts"))
        assertTrue("facebook-shimmer = { module = \"com.facebook.shimmer:shimmer\"" in read("gradle/libs.versions.toml"))
        val base = "core/integration/ads/src/main/java/com/demo/fx/ads"
        assertTrue("import com.demo.fx.core.ads.R" in read("$base/exit/ExitAdDialog.kt"), "R comes from the module's namespace")
        val placements = read("$base/AdPlacements.kt")
        assertTrue(placements.startsWith("package com.demo.fx.ads\n"), "the app's file: no managed marker")
        assertEquals(listOf("main" to "NATIVE", "lang" to "NATIVE", "lang_big" to "NATIVE", "exit" to "NATIVE"), parsePlacements(placements))
        assertTrue("moreApps = MoreAppsKeys.native" in placements && "settings" !in placements, "the exit sheet's pair; no settings slot")
        assertTrue("{{" !in adPlacementsSource("x", "x.firebase") && "package x.ads" in adPlacementsSource("x", "x.firebase"))
    }

    @Test
    fun `placement events are named from the placement, and long names are caught`() {
        assertEquals(
            listOf("home_banner_load", "home_banner_success", "home_banner_fail", "home_banner_show", "home_banner_click", "home_more_show", "home_more_click"),
            placementEvents("home", "BANNER").map { it.first },
        )
        assertEquals("exit_native_show", placementEvents("exit", "NATIVE")[3].first)
        assertTrue("lang_native_preload" in placementEvents("lang", "NATIVE").map { it.first })
        placementEvents("fourteen_chars", "NATIVE").forEach { checkEventName(it.first) }

        // interstitial / app-open: the screen in front, every name under 30 for a 13-character screen
        assertEquals(
            listOf("language_inter_load", "language_inter_success", "language_inter_fail", "language_inter_show", "language_inter_dismiss",
                "language_inter_click", "language_inter_skip", "language_appopen_load", "language_appopen_success", "language_appopen_fail",
                "language_appopen_show", "language_appopen_dismiss", "language_appopen_click"),
            screenAdEvents("language").map { it.first },
        )
        assertTrue("splash_appopen_timeout" in screenAdEvents("splash").map { it.first })
        screenAdEvents("thirteen_char").forEach { checkEventName(it.first) }

        // the screen name: BaseActivity's default (snake_case, no "Activity"), a screenName override, cut to 13
        assertEquals(listOf("LanguageActivity" to "language"), parseAdScreens("class LanguageActivity : BaseActivity() {\n}"))
        assertEquals(listOf("PhotoEditorActivity" to "editor"), parseAdScreens("class PhotoEditorActivity : BaseActivity() {\n override val screenConfig get() = super.screenConfig.copy(screenName = \"editor\")\n}"))
        assertEquals("very_long_scr", parseAdScreens("class VeryLongScreenNameActivity : BaseActivity()").single().second)
        assertEquals(emptyList(), parseAdScreens("abstract class BaseActivity : AppCompatActivity(), AdScreen {"))

        // old names leave event.md, the new ones and the app's own stay
        val old = "| `inter_show` | a | b |\n| `lang_nat_ok` | a | b |\n| `splash_ad_load` | a | b |\n| `lang_native_show` | a | b |\n| `main_on_create` | a | b |\n"
        assertEquals("| `lang_native_show` | a | b |\n| `main_on_create` | a | b |\n", dropEventRows(old, ::isOldAdEvent))
        val bad = badPlacementNames("val a = Placement.banner(\"seventeen_chars_x\", unit = { u })\nval b = Placement.native(\"Home\", NativeSize.BIG, unit = { u })")
        assertEquals(2, bad.size, bad.toString())
    }

    /** A layout as artisan wrote it before it followed the language. */
    private fun hardLtr(name: String, xml: String): String {
        val direction = "[ \\t]*android:layoutDirection=\"@integer/ads_direction\"\\n"
        if (name.startsWith("more_apps")) return xml.replace("@integer/ads_direction", "ltr")
        var x = xml.replace(Regex(direction), "").replace(Regex("\\n[ \\t]*tools:ignore=\"RtlHardcoded\""), "").replace(Regex("\\n[ \\t]*android:paddingRight=\"20dp\""), "")
        x = x.replace(Regex("android:paddingLeft=\"8dp\"\\n[ \\t]*android:paddingRight=\"28dp\"\\n[ \\t]*android:paddingVertical=\"8dp\""), "android:padding=\"8dp\"")
        x = x.replace(Regex("android:paddingLeft=\"10dp\"\\n[ \\t]*android:paddingRight=\"30dp\""), "android:paddingHorizontal=\"10dp\"")
        // the margin the button had, after its other one
        return if (name != "native_small") x else x.substringBefore("@+id/ads_cta") + "@+id/ads_cta" +
            x.substringAfter("@+id/ads_cta").replaceFirst(Regex("(\\n[ \\t]*android:layout_)marginStart=\"\\d+dp\""), "$0$1marginEnd=\"20dp\"")
    }

    private fun layout(folder: String, name: String) = assertNotNull(javaClass.getResource("/templates/$folder/res/layout/$name.xml"), "$folder/$name").readText().replace("\r\n", "\n")

    @Test
    fun `every ad layout follows the language, and the corner of the i stays free`() {
        for (folder in listOf("ads", "app")) for (name in DIRECTED_ADS_LAYOUTS) {
            val x = layout(folder, name)
            assertEquals(1, x.split("@integer/ads_direction").size - 1, "$folder/$name")
            assertEquals(!name.startsWith("more_apps"), "layoutDirection=\"ltr\"" in x, "$folder/$name: only a native's root is ltr")
            if (name.startsWith("native")) {
                fun space(s: String) = Regex("android:paddingRight=\"(\\d+)dp\"").findAll(s).map { it.groupValues[1] }.toList()
                assertEquals(1, space(x).size, "$folder/$name")
                assertEquals(space(x), space(layout(folder, "shimmer_$name")), "$folder/$name and its shimmer")
            }
            val old = hardLtr(name, x)
            assertTrue("ads_direction" !in old && "paddingRight" !in old, "$folder/$name")
            assertEquals(x, followDirection(name, old), "$folder/$name from an older app")
            assertEquals(x, followDirection(name, x), "$folder/$name twice")
            assertEquals(x.replace("\n", "\r\n"), followDirection(name, old.replace("\n", "\r\n")), "$folder/$name keeps its line endings")
        }
        assertNull(followDirection("native_small", "<X android:layoutDirection=\"ltr\"><RelativeLayout /></X>"))
    }

    @Test
    fun `an app's ad layout has the root and the views the module's binding needs`() {
        fun root(x: String) = Regex("<([A-Za-z][\\w.]*)").find(Regex("(?s)<!--.*?-->|<\\?.*?\\?>").replace(x, ""))!!.groupValues[1]
        for (name in DIRECTED_ADS_LAYOUTS) assertEquals(root(layout("ads", name)), root(layout("app", name)), name)
        for (name in DIRECTED_ADS_LAYOUTS) for (id in Regex("@\\+id/\\w+").findAll(layout("ads", name)).map { it.value }) assertTrue(id in layout("app", name), "$name needs $id")
        val medium = layout("app", "more_apps_medium")
        val noImage = medium.replace(Regex(" *<!-- the module's MoreApps.*?-->\\n *<ImageView.*?/>\\n\\n", RegexOption.DOT_MATCHES_ALL), "")
        assertTrue("ads_more_image" !in noImage)
        assertEquals(medium, fixMoreApps("more_apps_medium", noImage))
        for (size in listOf("small", "medium", "big", "full")) {
            val x = layout("app", "more_apps_$size")
            val old = x.replaceFirst("<LinearLayout", "<FrameLayout").replaceFirst("    android:orientation=\"vertical\"\n    tools:viewBindingIgnore", "    tools:viewBindingIgnore").trimEnd().removeSuffix("</LinearLayout>") + "</FrameLayout>\n"
            assertEquals(x.trimEnd(), fixMoreApps("more_apps_$size", old).trimEnd(), size)
            assertEquals(x, fixMoreApps("more_apps_$size", x), "$size twice")
        }
    }

    @Test
    fun `make ads brings the app's ad layouts to the language, and leaves a restyled one`() {
        project(compose = false)
        val q = assertNotNull(Project.find(tmp))
        applyAnalyticsModule(q, planAnalyticsModule(q, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS))
        val dir = "app/src/main/res/layout"
        write("$dir/native_big.xml", hardLtr("native_big", layout("app", "native_big")))
        val mine = "<X android:layoutDirection=\"ltr\"><RelativeLayout /></X>"
        write("$dir/native_small.xml", mine)
        fun refresh() = assertNotNull(Project.find(tmp)).let { refreshAdsModule(it, Module(":core:integration:ads", File(tmp, "core/integration/ads")), "com.demo.fx.ads", assertNotNull(findFirebaseModule(it)), latest) }
        write("app/src/main/AndroidManifest.xml", "<manifest><application android:name=\".App\" /></manifest>")
        val r = refresh()
        assertEquals(layout("app", "native_big"), read("$dir/native_big.xml"))
        assertEquals(mine, read("$dir/native_small.xml"))
        assertTrue(r.notes.any { "native_small.xml" in it && "native_big" !in it }, r.notes.toString())
        assertTrue("<integer name=\"ads_direction\">1" in read("core/integration/ads/src/main/res/values-ldrtl/ads_direction.xml"))
        assertTrue(r.notes.any { "supportsRtl" in it }, "an app that can't mirror is told")
        write("app/src/main/AndroidManifest.xml", "<manifest><application android:supportsRtl=\"true\" /></manifest>")
        assertTrue(refresh().notes.none { "supportsRtl" in it })
        assertTrue(refresh().rows.none { "right-to-left" in it.cells[1] }, "nothing the second time")
    }

    @Test
    fun `re-running make ads refreshes what artisan owns and keeps the app's files`() {
        project(compose = false)
        write("ai/src/main/java/ai/README.md", "x")
        write("ai/src/main/java/ai/event/event.md", "# Events\n")
        val q = assertNotNull(Project.find(tmp))
        applyAnalyticsModule(q, planAnalyticsModule(q, ModuleKind.ADS.defaultPath, latest, ModuleKind.ADS))
        val base = "core/integration/ads/src/main/java/com/demo/fx/ads"
        // the app adds a placement, edits Interstitial.kt, restyles a layout, and a file goes missing
        val placements = read("$base/AdPlacements.kt").replace("object AdPlacements {\n", "object AdPlacements {\n    val home = Placement.banner(\"home\", unit = { AdsConstant.mainNativeAd })\n")
        write("$base/AdPlacements.kt", placements)
        write("$base/inter/Interstitial.kt", read("$base/inter/Interstitial.kt").replace("Preloaded by", "Our change. Preloaded by").replaceFirst(Regex("managed [0-9a-f]{12}"), "managed 000000000000"))
        write("core/integration/ads/src/main/res/layout/native_small.xml", read("core/integration/ads/src/main/res/layout/native_small.xml") + "<!-- restyled -->")
        // a 0.21 module: the old layout names, one restyled
        write("core/integration/ads/src/main/res/layout/ads_native_medium.xml", managedXml("<LinearLayout />"))
        write("core/integration/ads/src/main/res/layout/ads_native_big.xml", "<LinearLayout android:padding=\"4dp\" />")
        File(tmp, "$base/Placement.kt").delete()
        // a 0.21 module: no shimmer yet
        write("core/integration/ads/build.gradle.kts", read("core/integration/ads/build.gradle.kts").replace("\n    // the shimmer each slot shows while its ad loads\n    implementation(libs.facebook.shimmer)\n", ""))
        assertTrue("shimmer" !in read("core/integration/ads/build.gradle.kts"))
        val bannerBefore = read("$base/banner/BannerAds.kt")

        val q2 = assertNotNull(Project.find(tmp))
        val r = refreshAdsModule(q2, Module(":core:integration:ads", File(tmp, "core/integration/ads")), "com.demo.fx.ads", assertNotNull(findFirebaseModule(q2)), latest)
        assertEquals(placements, read("$base/AdPlacements.kt"), "AdPlacements.kt is never touched")
        assertTrue(File(tmp, "$base/Placement.kt").isFile, "a missing file comes back")
        assertTrue("Our change" in read("$base/inter/Interstitial.kt") && File(tmp, "$base/inter/Interstitial.kt.new").isFile, "an edited file is kept, the new one next to it")
        assertTrue("<!-- restyled -->" in read("core/integration/ads/src/main/res/layout/native_small.xml"), "a restyled layout is kept")
        assertTrue(!File(tmp, "core/integration/ads/src/main/res/layout/native_small.xml.new").exists(), "never a .new in res")
        assertTrue(!File(tmp, "core/integration/ads/src/main/res/layout/ads_native_medium.xml").exists(), "an unedited 0.21 layout goes")
        assertTrue(File(tmp, "core/integration/ads/src/main/res/layout/ads_native_big.xml").isFile && r.notes.any { "native_big.xml" in it }, "a restyled 0.21 layout stays, with a note")
        assertEquals(bannerBefore, read("$base/banner/BannerAds.kt"), "an unchanged file stays")
        assertTrue(r.rows.any { "already current" in it.cells[1] })
        val build = read("core/integration/ads/build.gradle.kts")
        assertTrue("    implementation(libs.androidx.lifecycle.process)\n\n    // the shimmer each slot shows while its ad loads\n    implementation(libs.facebook.shimmer)\n" in build, build)

        // every placement's events go into event.md, once (5 placements x 6 events)
        assertEquals(39, documentPlacementEvents(q2, r.placements))
        assertNull(documentPlacementEvents(q2, r.placements))
        assertTrue("home_banner_show" in read("ai/src/main/java/ai/event/event.md"))
    }

    @Test
    fun `a dependency too new for the app's compileSdk steps down a minor line, shared refs untouched`() {
        val out = "1.  Dependency 'androidx.lifecycle:lifecycle-runtime-compose-android:2.11.0' requires libraries and applications that\n" +
            "           depend on it to compile against version 37 or later of the\n           Android APIs."
        assertEquals("androidx.lifecycle" to 37, aarMetadataProblem(out))
        assertNull(aarMetadataProblem("BUILD FAILED: something else"))
        assertEquals(listOf("2.10.0", "2.9.4", "2.8.7"), minorStepDowns("2.11.0", listOf("2.11.0", "2.10.0", "2.10.0", "2.9.4", "2.9.0", "2.8.7")))

        val toml = "[versions]\nlifecycle = \"2.11.0\"\n\n[libraries]\nvm = { module = \"androidx.lifecycle:lifecycle-viewmodel\", version.ref = \"lifecycle\" }\n" +
            "proc = { module = \"androidx.lifecycle:lifecycle-process\", version.ref = \"lifecycle\" }\n"
        val down = setLibVersion(toml, true, "androidx.lifecycle:lifecycle-process", "2.11.0", "2.10.0")
        assertTrue("lifecycle = \"2.11.0\"" in down && "proc = { module = \"androidx.lifecycle:lifecycle-process\", version = \"2.10.0\" }" in down, down)
        val up = bumpCatalogVersion(toml.replace("2.11.0", "2.9.0"), "androidx.lifecycle:lifecycle-process", "2.11.0")
        assertEquals("2.9.0", up.second)
        assertTrue("lifecycle = \"2.9.0\"" in up.first && "version = \"2.11.0\"" in up.first, up.first)
        assertEquals("implementation('androidx.lifecycle:lifecycle-process:2.10.0')", setLibVersion("implementation('androidx.lifecycle:lifecycle-process:2.11.0')", false, "androidx.lifecycle:lifecycle-process", "2.11.0", "2.10.0"))
    }
}
