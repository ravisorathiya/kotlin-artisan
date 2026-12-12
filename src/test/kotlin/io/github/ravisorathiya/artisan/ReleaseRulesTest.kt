package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.RULES_MARK
import io.github.ravisorathiya.artisan.commands.addProguardFiles
import io.github.ravisorathiya.artisan.commands.ensureReleaseRules
import io.github.ravisorathiya.artisan.commands.isStudioRules
import io.github.ravisorathiya.artisan.commands.obfuscationDictionary
import io.github.ravisorathiya.artisan.commands.r8Off
import io.github.ravisorathiya.artisan.commands.releaseRulesText
import io.github.ravisorathiya.artisan.commands.removeProguardFiles
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleaseRulesTest {
    private val tmp: File = Files.createTempDirectory("artisan-rules").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private val kts = "android {\n    buildTypes {\n        release {\n            optimization {\n                enable = true\n            }\n        }\n    }\n}\n"

    @Test
    fun `the dictionary is valid class names, unique, the same for one app and different for another`() {
        val a = obfuscationDictionary("com.ravi.boyo").lines().filter { it.isNotEmpty() }
        assertEquals(4500, a.size)
        assertEquals(a.size, a.toSet().size)
        assertTrue(a.all { Regex("[Oo][O0o]{5,11}").matches(it) }, a.take(5).toString())
        assertEquals(a, obfuscationDictionary("com.ravi.boyo").lines().filter { it.isNotEmpty() })
        assertTrue(a != obfuscationDictionary("com.other.app").lines().filter { it.isNotEmpty() })
    }

    @Test
    fun `the rules have the app package, a relative dictionary path and nothing from another app`() {
        val text = releaseRulesText("com.ravi.boyo", "../ai/src/main/java/ai/release/obfuscation-dictionary.txt")
        assertTrue("-repackageclasses \"com.ravi.boyo\"" in text)
        assertEquals(3, Regex("dictionary \\.\\./ai/src/main/java/ai/release/obfuscation-dictionary.txt").findAll(text).count())
        assertFalse("{{" in text || ":\\" in text || "C:/" in text || "callerid" in text || "mreunionlabs" in text, text)
        assertFalse("-ignorewarnings" in text)
    }

    @Test
    fun `proguardFiles goes first in release, once, and comes out again`() {
        val out = assertNotNull(addProguardFiles(kts, kts = true))
        assertTrue("        release {\n            proguardFiles(getDefaultProguardFile(\"proguard-android-optimize.txt\"), \"proguard-rules.pro\") // $RULES_MARK\n            optimization {" in out, out)
        assertNull(addProguardFiles(out, kts = true))
        assertEquals(kts, removeProguardFiles(out))
        val groovy = assertNotNull(addProguardFiles("android {\n  buildTypes {\n    release {\n      minifyEnabled true\n    }\n  }\n}\n", kts = false))
        assertTrue("      proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro' // $RULES_MARK\n      minifyEnabled true" in groovy, groovy)
        assertNull(addProguardFiles("android {\n    buildTypes {\n        release {\n            proguardFiles(\"x.pro\")\n        }\n    }\n}\n", kts = true))
    }

    @Test
    fun `R8 on or off`() {
        assertFalse(r8Off(kts))
        assertFalse(r8Off("release {\n isMinifyEnabled = true\n}"))
        assertTrue(r8Off("release {\n isMinifyEnabled = false\n}"))
        assertTrue(isStudioRules("# Add project specific ProGuard rules here.\n#-keepattributes SourceFile\n\n"))
        assertFalse(isStudioRules("# mine\n-keep class a.B\n"))
    }

    @Test
    fun `ensureReleaseRules writes the files once and leaves your own rules alone`() {
        File(tmp, "settings.gradle.kts").writeText("include(\":app\")\n")
        File(tmp, "ai/src/main/java/ai").mkdirs()
        val app = File(tmp, "app").apply { mkdirs() }
        File(app, "build.gradle.kts").writeText("plugins { id(\"com.android.application\") }\nandroid {\n    namespace = \"com.demo.app\"\n" + kts.removePrefix("android {\n"))
        File(app, "proguard-rules.pro").writeText("# Studio's comments only\n")
        val p = assertNotNull(Project.find(tmp))
        val first = ensureReleaseRules(p, p.appModule!!)
        assertEquals(3, first.size, first.toString())
        val rules = File(app, "proguard-rules.pro").readText()
        assertTrue("-obfuscationdictionary ../ai/src/main/java/ai/release/obfuscation-dictionary.txt" in rules, rules)
        assertTrue(File(tmp, "ai/src/main/java/ai/release/obfuscation-dictionary.txt").isFile)
        assertTrue(ensureReleaseRules(assertNotNull(Project.find(tmp)), p.appModule!!).isEmpty(), "a second run changes nothing")

        File(app, "proguard-rules.pro").writeText("-keep class com.demo.Model\n")
        val third = ensureReleaseRules(assertNotNull(Project.find(tmp)), p.appModule!!)
        assertEquals("-keep class com.demo.Model\n", File(app, "proguard-rules.pro").readText())
        assertTrue(File(app, "proguard-rules.pro.new").isFile && third.single().contains(".new"), third.toString())
    }
}
