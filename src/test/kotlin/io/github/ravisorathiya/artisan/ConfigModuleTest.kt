package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.CONFIG_FILES
import io.github.ravisorathiya.artisan.commands.FirebaseModule
import io.github.ravisorathiya.artisan.commands.ModuleKind
import io.github.ravisorathiya.artisan.commands.configDir
import io.github.ravisorathiya.artisan.commands.SWITCH_RENAMES
import io.github.ravisorathiya.artisan.commands.addMissingSwitches
import io.github.ravisorathiya.artisan.commands.appSwitchesAsConfig
import io.github.ravisorathiya.artisan.commands.declarations
import io.github.ravisorathiya.artisan.commands.managedCodeState
import io.github.ravisorathiya.artisan.commands.managedSource
import io.github.ravisorathiya.artisan.commands.planSwitchSplit
import io.github.ravisorathiya.artisan.commands.resolveConfig
import io.github.ravisorathiya.artisan.commands.rewriteSwitchRefs
import io.github.ravisorathiya.artisan.commands.splitSwitchesText
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** :config (at the root; 0.26.0 had :core:foundation:config): the files, the split of an older AppSwitches.kt, new switches on a re-run. */
class ConfigModuleTest {
    private val tmp: File = Files.createTempDirectory("artisan-config").toFile()

    @AfterTest
    fun cleanup() { tmp.deleteRecursively() }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun config(name: String) = assertNotNull(javaClass.getResource("/templates/config/$name.stub"), name).readText().replace("\r\n", "\n")

    /** An AppSwitches.kt as 0.25.10 wrote it, with some values changed and one switch of the developer's own. */
    private val oldSwitches = """
        |package com.demo.fx.firebase
        |
        |// ╔═══╗
        |// ║ 🐞 APP SWITCHES ║
        |// ╚═══╝
        |object AppSwitches {
        |
        |    // region 🚦 Main
        |    const val ENABLE_EVENT_BOX = false
        |    const val ENABLE_LIVE_AD = true
        |    // endregion
        |
        |    const val ADMOB_APP_ID_LIVE = "ca-app-pub-1~2"    // 🔑 mine
        |    const val ADMOB_APP_ID_TEST = "ca-app-pub-3940256099942544~3347511713"
        |    val ADMOB_APP_ID: String get() = if (ENABLE_LIVE_AD) ADMOB_APP_ID_LIVE else ADMOB_APP_ID_TEST
        |    val TEST_AD_IDS = TestAdIdsEnum.ADMOB
        |    const val INTER_WAIT_LOADER = true
        |    const val INTER_WAIT_MILLIS = 1500L
        |    const val SPLASH_AD_WAIT_MILLIS = 4500L
        |    const val SPLASH_LOAD_DURING_FETCH = true
        |    const val SPLASH_OFFLINE_MILLIS = 1000L
        |    const val PRELOAD_LANGUAGE_AD = false
        |    const val LANG_RADAR_SHOW = false
        |    const val LANG_RADAR_DURATION_MAX = 2000
        |    const val ENABLE_ANIMATIONS = true
        |    const val ANIM_SPEED = 2.0f
        |    const val GDPR_DEBUG_GEOGRAPHY = "NOT_EEA"
        |    const val ENABLE_TIMBER = ENABLE_EVENT_BOX
        |    val LOGGING_VOLUME = if (ENABLE_EVENT_BOX) AppLoggingVolumeEnum.FULL else AppLoggingVolumeEnum.LOW
        |    const val TAG_EVENT = "MyEvents"
        |    const val EVENT_BOX_BYPASS = false
        |    val BYPASS_SUFFIXES = listOf(
        |        "_on_create",
        |        "_on_tick",
        |    )
        |    const val MY_FLAG = !ENABLE_EVENT_BOX    // the developer's own
        |
        |    @Suppress("unused")
        |    enum class AppLoggingVolumeEnum { FULL, MEDIUM, LOW, NONE }
        |    enum class TestAdIdsEnum { NEXT_GEN, ADMOB }
        |}
        |""".trimMargin()

    @Test
    fun `config is found at the root and where 0_26_0 put it`() {
        write("settings.gradle.kts", "include(\":app\")\ninclude(\":core:foundation:config\")\n")
        write("app/build.gradle.kts", "plugins {\n    id(\"com.android.application\")\n}\nandroid { namespace = \"com.demo.fx\" }\n")
        write("core/foundation/config/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        write("core/foundation/config/src/main/java/com/demo/fx/config/app.kt", "package com.demo.fx.config\n\nobject AppConfig {\n}\n")
        val old = assertNotNull(Project.find(tmp))
        assertEquals(":core:foundation:config", ModuleKind.CONFIG.pathIn(old))
        assertEquals(File(tmp, "core/foundation/config/src/main/java/com/demo/fx/config"), configDir(old))

        File(tmp, "core").deleteRecursively()
        write("settings.gradle.kts", "include(\":app\")\ninclude(\":config\")\n")
        write("config/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        write("config/src/main/java/com/demo/fx/config/app.kt", "package com.demo.fx.config\n\nobject AppConfig {\n}\n")
        val now = assertNotNull(Project.find(tmp))
        assertEquals(":config", ModuleKind.CONFIG.pathIn(now))
        assertEquals(File(tmp, "config/src/main/java/com/demo/fx/config"), configDir(now))
    }

    @Test
    fun `the split keeps every value in the file of its concern`() {
        val (files, unknown) = splitSwitchesText(oldSwitches, "com.demo.fx")
        assertEquals(CONFIG_FILES.map { it.first }.toSet(), files.keys)
        assertEquals(listOf("MY_FLAG"), unknown)
        val c = resolveConfig(files.values)
        assertEquals("false", c["AppConfig.EVENT_BOX"])
        assertEquals("true", c["AppConfig.LIVE_ADS"])
        assertEquals("ca-app-pub-1~2", c["AdsConfig.APP_ID_LIVE"])
        assertEquals("TestAdIdsEnum.ADMOB", c["AdsConfig.TEST_IDS"])
        assertEquals("true", c["AdsConfig.INTER_WAIT_LOADER"])
        assertEquals("4500L", c["SplashConfig.AD_WAIT_MILLIS"])
        assertEquals("0L", c["SplashConfig.MIN_MILLIS"], "a new switch: its default")
        assertEquals("false", c["LanguageConfig.PRELOAD_AD"])
        assertEquals("LangLoader.NONE", c["LanguageConfig.LOADER"], "LANG_RADAR_SHOW = false")
        assertEquals("2000", c["LanguageConfig.LOADER_MAX_MILLIS"])
        assertEquals("true", c["LanguageConfig.SHOW_FIRST_LAUNCH"])
        assertEquals("2.0f", c["AnimConfig.SPEED"])
        assertEquals("NOT_EEA", c["GdprConfig.DEBUG_GEOGRAPHY"])
        assertEquals("false", c["LoggingConfig.TIMBER"], "follows AppConfig.EVENT_BOX, across files")
        assertEquals("MyEvents", c["LoggingConfig.TAG_EVENT"])
        assertEquals("false", c["EventsConfig.BOX_BYPASS"])
        assertEquals("true", c["AppConfig.MY_FLAG"], "the developer's own switch, in app.kt")

        val logging = files.getValue("logging.kt")
        assertTrue("const val TIMBER = AppConfig.EVENT_BOX" in logging, logging)
        assertTrue("val VOLUME = if (AppConfig.EVENT_BOX) AppLoggingVolumeEnum.FULL else AppLoggingVolumeEnum.LOW" in logging, logging)
        val events = files.getValue("events.kt")
        assertTrue("\"_on_tick\"" in events && events.indexOf("val BYPASS_SUFFIXES") == events.lastIndexOf("val BYPASS_SUFFIXES"), events)
        val app = files.getValue("app.kt")
        assertTrue("const val MY_FLAG = !EVENT_BOX" in app && "// region 📦 From AppSwitches" in app, app)
        assertTrue("APP_ID: String get() = if (AppConfig.LIVE_ADS)" in files.getValue("ads.kt"), "the derived id stays the template's")
        assertTrue(files.values.all { "{{" !in it && "package com.demo.fx.config" in it })
        // still one-object files the reader can walk
        // (features.kt starts with no flags: the app adds them)
        files.filterKeys { it != "features.kt" }.forEach { (name, text) -> assertTrue(declarations(text).isNotEmpty(), name) }
    }

    @Test
    fun `an old AppSwitches reads as config values`() {
        val c = appSwitchesAsConfig(oldSwitches)
        assertEquals("true", c["AppConfig.LIVE_ADS"])
        assertEquals("ca-app-pub-1~2", c["AdsConfig.APP_ID_LIVE"])
        assertEquals("LangLoader.NONE", c["LanguageConfig.LOADER"])
    }

    @Test
    fun `references point at the config objects, with their imports`() {
        val src = """
            |package com.demo.fx.feature.language
            |
            |import android.os.Bundle
            |import com.demo.fx.firebase.AppSwitches
            |import com.demo.fx.firebase.AppSwitches.AppLoggingVolumeEnum
            |
            |class X {
            |    val a = AppSwitches.PRELOAD_LANGUAGE_AD && AppSwitches.LANG_RADAR_SHOW
            |    val b = AppSwitches.SPLASH_AD_WAIT_MILLIS + AppSwitches.MY_FLAG.hashCode()
            |    val c = AppLoggingVolumeEnum.FULL
            |}
            |""".trimMargin()
        val out = assertNotNull(rewriteSwitchRefs(src, "com.demo.fx.config", setOf("MY_FLAG")))
        assertTrue("AppSwitches" !in out, out)
        assertTrue("LanguageConfig.PRELOAD_AD && (LanguageConfig.LOADER != LanguageConfig.LangLoader.NONE)" in out, out)
        assertTrue("SplashConfig.AD_WAIT_MILLIS + AppConfig.MY_FLAG" in out, out)
        for (imp in listOf("LanguageConfig", "SplashConfig", "AppConfig", "LoggingConfig.AppLoggingVolumeEnum")) {
            assertEquals(1, Regex("""(?m)^import com\.demo\.fx\.config\.${Regex.escape(imp)}$""").findAll(out).count(), "$imp in\n$out")
        }
        assertNull(rewriteSwitchRefs(out, "com.demo.fx.config"), "nothing left to rewrite")
        // a mention in a comment is renamed, but needs no import (anim can't see config in a 0.25 app)
        val doc = assertNotNull(rewriteSwitchRefs("package com.demo.fx.anim\n\nimport android.content.Context\n\n/** Speed (`AppSwitches.ANIM_SPEED`). */\nfun x() = 1 // AppSwitches.ENABLE_ANIMATIONS\n", "com.demo.fx.config"))
        assertTrue("AnimConfig.SPEED" in doc && "AnimConfig.ENABLED" in doc && "import com.demo.fx.config" !in doc, doc)
        // the config package itself needs no import
        val same = assertNotNull(rewriteSwitchRefs("package com.demo.fx.config\n\nval x = AppSwitches.ENABLE_LIVE_AD\n", "com.demo.fx.config"))
        assertTrue("import" !in same && "AppConfig.LIVE_ADS" in same, same)
    }

    @Test
    fun `an older project's AppSwitches is split and every use rewritten, once`() {
        write("settings.gradle.kts", "include(\":app\")\ninclude(\":core:integration:firebase\")\ninclude(\":ai\")\n")
        write("app/build.gradle.kts", "plugins {\n    id(\"com.android.application\")\n}\nandroid { namespace = \"com.demo.fx\" }\n")
        write("ai/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        val fb = "core/integration/firebase/src/main/java/com/demo/fx/firebase"
        write("core/integration/firebase/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        write("$fb/AppSwitches.kt", oldSwitches)
        write("$fb/remote/AdsConstant.kt", "package com.demo.fx.firebase.remote\n\nimport com.demo.fx.firebase.AppSwitches\n\nobject AdsConstant {\n    val APP_ID: String get() = AppSwitches.ADMOB_APP_ID\n}\n")
        write("$fb/log/Log.kt", managedSource("Log.kt", "package com.demo.fx.firebase.log\n\nval on = AppSwitches.ENABLE_TIMBER\n"))
        write("app/src/main/java/com/demo/fx/App.kt", "package com.demo.fx\n\nimport com.demo.fx.firebase.AppSwitches\n\nval x = AppSwitches.MY_FLAG\n")
        write("ai/src/main/java/ai/notes.kt", "// AppSwitches stays in the notes\n")
        val configSrc = File(tmp, "config/src/main/java/com/demo/fx/config")

        val p = assertNotNull(Project.find(tmp))
        val fm = FirebaseModule(":core:integration:firebase", "com.demo.fx.firebase", File(tmp, "$fb/remote/AdsConstant.kt"))
        val split = assertNotNull(planSwitchSplit(p, fm, configSrc, "com.demo.fx"))
        assertEquals("$fb/AppSwitches.kt", split.removed)
        assertEquals(listOf("MY_FLAG"), split.moved)
        assertEquals(emptyList(), split.leftovers)
        assertTrue(CONFIG_FILES.all { (f, _) -> "config/src/main/java/com/demo/fx/config/$f" in split.changed })
        val constant = split.changed.getValue("$fb/remote/AdsConstant.kt")
        assertTrue("AdsConfig.APP_ID" in constant && "import com.demo.fx.config.AdsConfig" in constant, constant)
        val log = split.changed.getValue("$fb/log/Log.kt")
        assertTrue("LoggingConfig.TIMBER" in log && managedCodeState(log).second, "artisan's file is restamped: still unedited")
        assertTrue("AppConfig.MY_FLAG" in split.changed.getValue("app/src/main/java/com/demo/fx/App.kt"))
        assertTrue(split.changed.keys.none { it.startsWith("ai/") }, ":ai is left alone")

        for ((path, text) in split.changed) write(path, text)
        File(tmp, split.removed).delete()
        assertNull(planSwitchSplit(assertNotNull(Project.find(tmp)), fm, configSrc, "com.demo.fx"), "a second run: no AppSwitches, nothing to split")
    }

    @Test
    fun `a re-run adds the switches a config file lacks, values kept`() {
        val tpl = config("splash.kt")
        val old = tpl.replace("    const val MIN_MILLIS = 0L\n", "").replace("const val AD_WAIT_MILLIS = 3000L", "const val AD_WAIT_MILLIS = 5000L")
        val up = assertNotNull(addMissingSwitches(old, tpl))
        assertTrue("const val AD_WAIT_MILLIS = 5000L" in up, "the person's value stays")
        assertTrue("const val MIN_MILLIS = 0L" in up && "// region ➕ Added by artisan" in up, up)
        assertTrue(up.trimEnd().endsWith("}"))
        assertNull(addMissingSwitches(up, tpl), "a second run changes nothing")
        assertNull(addMissingSwitches(tpl, tpl))
    }

    @Test
    fun `every config reference in the templates exists in the config files`() {
        val names = CONFIG_FILES.flatMap { (f, obj) -> declarations(config(f)).map { "$obj.${it.name}" } }.toSet()
        val refs = File("src/main/resources/templates").walkTopDown().filter { it.isFile && it.path.replace('\\', '/').substringAfter("templates/").substringBefore('/') != "config" }
            .flatMap { f -> Regex("""\b((?:App|Ads|Splash|Language|Anim|Gdpr|Logging|Firebase|Events)Config\.[A-Za-z_]+)""").findAll(f.readText()).map { it.groupValues[1] to f.name } }
            .toList()
        val missing = refs.filter { it.first !in names }.distinct()
        assertEquals(emptyList(), missing, "references with no switch behind them")
        // no template names AppSwitches any more, but the config README's migration note
        val left = File("src/main/resources/templates").walkTopDown().filter { it.isFile && it.name != "README.md.stub" || it.path.replace('\\', '/').contains("/analytics/") }
            .filter { it.isFile && "AppSwitches" in it.readText() }.filter { it.parentFile.name != "upgrade" }.map { it.path }.toList()
        assertEquals(emptyList(), left)
        // every rename target is a switch of its file
        val targets = SWITCH_RENAMES.values.map { "${it.first}.${it.second}" }
        assertEquals(emptyList(), targets.filter { it !in names })
    }
}
