package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.buildNumber
import io.github.ravisorathiya.artisan.commands.configFileFor
import io.github.ravisorathiya.artisan.commands.configSwitches
import io.github.ravisorathiya.artisan.commands.configTexts
import io.github.ravisorathiya.artisan.commands.databaseConfigFile
import io.github.ravisorathiya.artisan.commands.pluginVersion
import io.github.ravisorathiya.artisan.commands.releaseIssues
import io.github.ravisorathiya.artisan.commands.resolveConfig
import io.github.ravisorathiya.artisan.commands.routeInfos
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InspectTest {
    private val app = """
        package com.x.config

        object AppConfig {
            // 🎯 QA build: EVENT_BOX = true, LIVE_ADS = false
            const val EVENT_BOX = true
            const val LIVE_ADS = false
        }
    """.trimIndent()
    private val ads = """
        object AdsConfig {
            const val APP_ID_LIVE = ""
            const val APP_ID_TEST = "ca-app-pub-3940256099942544~3347511713"
            val APP_ID: String get() = if (AppConfig.LIVE_ADS) APP_ID_LIVE else APP_ID_TEST
        }
    """.trimIndent()
    private val logging = """
        object LoggingConfig {
            const val TIMBER = AppConfig.EVENT_BOX
            val VOLUME = if (AppConfig.EVENT_BOX) AppLoggingVolumeEnum.FULL else AppLoggingVolumeEnum.NONE
            const val TAG_EVENT = "GlobalFirebaseEventNameTag"
            enum class AppLoggingVolumeEnum { FULL, NONE }
        }
    """.trimIndent()

    @Test
    fun `config show reads values, follows references and flags what a release needs`() {
        val all = resolveConfig(listOf(app, ads, logging))
        assertEquals(setOf("AppConfig.EVENT_BOX", "AppConfig.LIVE_ADS", "AdsConfig.APP_ID_LIVE"), releaseIssues(all).keys)

        val a = configSwitches(app, all).associateBy { it.name }
        assertEquals("true", a.getValue("EVENT_BOX").value)
        assertEquals("release: set false", a.getValue("EVENT_BOX").note)
        assertEquals("release: set true", a.getValue("LIVE_ADS").note)

        val l = configSwitches(logging, all).associateBy { it.name }
        assertEquals(listOf("TIMBER", "VOLUME", "TAG_EVENT"), l.keys.toList(), "enums aren't switches")
        assertEquals("true", l.getValue("TIMBER").value)
        assertEquals("= AppConfig.EVENT_BOX", l.getValue("TIMBER").note)
        assertTrue(l.getValue("VOLUME").value.startsWith("if (AppConfig.EVENT_BOX)"), "an expression shows as written")
        assertEquals("\"GlobalFirebaseEventNameTag\"", l.getValue("TAG_EVENT").value)

        assertEquals("\"\"", configSwitches(ads, all).first { it.name == "APP_ID_LIVE" }.value)

        // ready for a release
        val release = resolveConfig(listOf(app.replace("EVENT_BOX = true", "EVENT_BOX = false").replace("LIVE_ADS = false", "LIVE_ADS = true"), ads.replace("APP_ID_LIVE = \"\"", "APP_ID_LIVE = \"ca-app-pub-1~2\"")))
        assertEquals(emptyMap(), releaseIssues(release))
    }

    @Test
    fun `config show takes a file by name, file or object`() {
        assertEquals("ads.kt", configFileFor("ads"))
        assertEquals("ads.kt", configFileFor("ads.kt"))
        assertEquals("ads.kt", configFileFor("AdsConfig"))
        assertEquals("logging.kt", configFileFor("Logging"))
        assertNull(configFileFor("nope"))
        assertEquals("database.kt", configFileFor("database"))
        assertEquals("database.kt", configFileFor("DatabaseConfig"))
    }

    @Test
    fun `config show reads the file make database writes`() {
        val dir = createTempDirectory("config").toFile()
        try {
            val text = databaseConfigFile("com.x.config", "photos.db")
            File(dir, "database.kt").writeText(text)
            val rows = configSwitches(text, resolveConfig(configTexts(dir)))
            assertEquals(listOf("NAME" to "\"photos.db\"", "DESTRUCTIVE_IN_DEBUG" to "true"), rows.map { it.name to it.value })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `route list joins Routes with App kt`() {
        val routes = "object Routes {\n    const val MAIN = \"main\"\n    const val EDITOR = \"editor\"\n    const val GALLERY = \"gallery\"\n    // artisan make:feature adds a route here\n}\n"
        val appKt = "import com.x.feature.main.MainActivity\nimport com.x.feature.editor.EditorActivity\n\nclass App {\n" +
            "    init {\n        route(Routes.MAIN, MainActivity::class.java)\n        route(Routes.EDITOR, EditorActivity::class.java)\n    }\n}\n"
        val modules = mapOf("com.x.feature.main.MainActivity" to ":feature:main", "com.x.feature.editor.EditorActivity" to ":feature:editor")
        val infos = routeInfos(routes, appKt) { modules[it] }
        assertEquals(listOf("MAIN", "EDITOR", "GALLERY"), infos.map { it.route })
        assertEquals("EditorActivity", infos[1].activity)
        assertEquals(":feature:editor", infos[1].module)
        assertEquals("editor", infos[1].value)
        assertNull(infos[2].activity, "a route with no route(...) line")
        assertEquals(3, routeInfos(routes, null).size)
    }

    @Test
    fun `route list reads routes kt, its needs, onlyWhen and guards`() {
        val routes = "object Routes {\n    const val MAIN = \"main\"\n    const val EDITOR = \"editor\"\n    const val FILTERS = \"filters\"\n" +
            "    const val EXPORT = \"export\"\n    const val BATCH = \"batch\"\n}\n"
        val map = """
            |import com.x.feature.editor.EditorActivity
            |val appRoutes = routes {
            |    Routes.MAIN opens MainActivity::class
            |    Routes.EDITOR opens EditorActivity::class needs "id" behind SignedInGuard
            |    Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS
            |        .needs("mode", "tab")
            |    // Routes.GHOST opens GhostActivity::class
            |    behind(PremiumGuard, SignedInGuard) {
            |        Routes.EXPORT opens ExportActivity::class onlyWhen { AppPrefs.onboarded }
            |    }
            |    Routes.STRAY opens StrayActivity::class
            |}
            """.trimMargin()
        val infos = routeInfos(routes, map) { if (it == "com.x.feature.editor.EditorActivity") ":feature:editor" else null }.associateBy { it.route }
        assertEquals(listOf("id"), infos.getValue("EDITOR").needs)
        assertEquals(listOf("SignedInGuard"), infos.getValue("EDITOR").guards)
        assertEquals(":feature:editor", infos.getValue("EDITOR").module)
        assertEquals(listOf("NEW_FILTERS"), infos.getValue("FILTERS").onlyWhen)
        assertEquals(listOf("mode", "tab"), infos.getValue("FILTERS").needs, "a line chained under its route")
        assertEquals(listOf("PremiumGuard", "SignedInGuard"), infos.getValue("EXPORT").guards, "the block's guards")
        assertEquals(listOf("AppPrefs.onboarded"), infos.getValue("EXPORT").onlyWhen)
        assertNull(infos.getValue("BATCH").activity, "a name with no route line")
        assertNull(infos.getValue("STRAY").value, "a route line whose name Routes.kt doesn't have")
        assertEquals(emptyList(), infos.getValue("MAIN").guards, "outside the block again")
        assertFalse("GHOST" in infos, "a commented-out line is not a route")
    }

    @Test
    fun `about reads the plugin versions and the SDKs`() {
        val toml = "[versions]\nagp = \"9.5.3\"\nkotlin = \"2.2.20\"\n\n[plugins]\nandroid-application = { id = \"com.android.application\", version.ref = \"agp\" }\n" +
            "kotlin-android = { id = \"org.jetbrains.kotlin.android\", version = \"2.2.21\" }\n"
        assertEquals("9.5.3", pluginVersion(toml, null, "com.android.application"))
        assertEquals("2.2.21", pluginVersion(toml, null, "org.jetbrains.kotlin.android"))
        assertNull(pluginVersion(toml, null, "com.google.gms.google-services"))
        assertEquals("8.7.0", pluginVersion(null, "plugins {\n    id 'com.android.application' version '8.7.0' apply false\n}\n", "com.android.application"))
        assertEquals("8.7.0", pluginVersion(null, "plugins {\n    id(\"com.android.application\") version \"8.7.0\" apply false\n}\n", "com.android.application"))

        val build = "android {\n    compileSdk = 36\n    defaultConfig {\n        minSdk 26\n        targetSdkVersion 35\n    }\n}\n"
        assertEquals("36", buildNumber(build, "compileSdk"))
        assertEquals("26", buildNumber(build, "minSdk"))
        assertEquals("35", buildNumber(build, "targetSdk"))
        assertNull(buildNumber("compileSdk = libs.versions.compileSdk.get().toInt()", "compileSdk"))
    }
}
