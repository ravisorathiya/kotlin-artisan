package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.KOTLIN_KEEP_RULE
import io.github.ravisorathiya.artisan.commands.RELEASE_GITIGNORE
import io.github.ravisorathiya.artisan.commands.SIGNING_MARK
import io.github.ravisorathiya.artisan.commands.Signing
import io.github.ravisorathiya.artisan.commands.addSigningConfig
import io.github.ravisorathiya.artisan.commands.buildFileName
import io.github.ravisorathiya.artisan.commands.hasOtherSigning
import io.github.ravisorathiya.artisan.commands.packageScopeRisk
import io.github.ravisorathiya.artisan.commands.readSigning
import io.github.ravisorathiya.artisan.commands.removeSigningConfig
import io.github.ravisorathiya.artisan.commands.signingText
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BuildTest {
    private val tmp: File = Files.createTempDirectory("artisan-build").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private val dir = "ai/src/main/java/ai/release"

    private val kts = """
        |plugins {
        |    alias(libs.plugins.android.application)
        |}
        |
        |android {
        |    namespace = "com.example.app"
        |    compileSdk = 36
        |
        |    buildTypes {
        |        release {
        |            isMinifyEnabled = false
        |        }
        |    }
        |}
        |""".trimMargin()

    @Test
    fun `kotlin DSL gets the properties read, the signing config and the line in release`() {
        val out = assertNotNull(addSigningConfig(kts, kts = true, folderRel = dir))
        assertTrue(out.startsWith("import java.util.Properties // $SIGNING_MARK\n"), out)
        assertTrue("val releaseSigning = Properties().apply {" in out && "java.util.Properties()" !in out, out)
        assertTrue(out.indexOf("val releaseSigning") < out.indexOf("android {"), out)
        assertTrue("rootProject.file(\"$dir/signing.properties\")" in out, out)
        assertTrue(out.indexOf("signingConfigs {") < out.indexOf("buildTypes {"), out)
        assertTrue("create(\"release\")" in out, out)
        assertTrue("            if (releaseSigning.isNotEmpty()) signingConfig = signingConfigs.getByName(\"release\") // $SIGNING_MARK\n            isMinifyEnabled = false" in out, out)
        assertNull(addSigningConfig(out, kts = true, folderRel = dir), "a second run changes nothing")
        assertEquals(kts, removeSigningConfig(out))
    }

    @Test
    fun `kotlin DSL with imports keeps them first and adds Properties after them`() {
        val src = "import java.io.FileInputStream\n\n$kts"
        val out = assertNotNull(addSigningConfig(src, kts = true, folderRel = dir))
        assertTrue(out.startsWith("import java.io.FileInputStream\nimport java.util.Properties // $SIGNING_MARK\n"), out)
        assertEquals(src, removeSigningConfig(out))
        val own = "import java.util.Properties\n$kts"
        val out2 = assertNotNull(addSigningConfig(own, kts = true, folderRel = dir))
        assertEquals(1, Regex("import java.util.Properties").findAll(out2).count(), out2)
        assertEquals(own, removeSigningConfig(out2))
    }

    @Test
    fun `groovy DSL, and a build file without buildTypes`() {
        val groovy = "android {\n    namespace 'com.example.app'\n}\n"
        val out = assertNotNull(addSigningConfig(groovy, kts = false, folderRel = dir))
        assertTrue("def releaseSigning = new Properties()" in out, out)
        assertTrue("storeFile rootProject.file('$dir/' + releaseSigning.getProperty('storeFile'))" in out, out)
        assertTrue("    buildTypes {\n        release {\n            if (!releaseSigning.isEmpty()) signingConfig signingConfigs.release" in out, out)
        assertTrue(out.indexOf("signingConfigs {") < out.indexOf("buildTypes {"), out)
    }

    @Test
    fun `a buildTypes without release gets one, CRLF stays CRLF`() {
        val src = "android {\r\n    buildTypes {\r\n        debug {\r\n        }\r\n    }\r\n}\r\n"
        val out = assertNotNull(addSigningConfig(src, kts = true, folderRel = dir))
        assertTrue("    buildTypes {\r\n        release {\r\n            if (releaseSigning" in out, out)
        assertFalse(Regex("(?<!\r)\n").containsMatchIn(out), "every line ends in CRLF")
    }

    @Test
    fun `an existing signing config is left alone`() {
        assertTrue(hasOtherSigning("android {\n    signingConfigs {\n        release { }\n    }\n}\n"))
        assertTrue(hasOtherSigning("android { buildTypes { release { signingConfig = signingConfigs.getByName(\"debug\") } } }"))
        assertFalse(hasOtherSigning(kts))
        assertFalse(hasOtherSigning(assertNotNull(addSigningConfig(kts, kts = true, folderRel = dir))))
        assertNull(addSigningConfig("plugins { }\n", kts = true, folderRel = dir), "no android { } block")
    }

    @Test
    fun `signing properties round trip, special characters included`() {
        val f = File(tmp, "signing.properties")
        f.writeText(signingText(Signing("upload.jks", "p@ss=w:rd\\1", "upload", "p@ss=w:rd\\1")))
        val s = assertNotNull(readSigning(f))
        assertEquals("upload.jks", s.storeFile)
        assertEquals("p@ss=w:rd\\1", s.storePassword)
        assertEquals("upload", s.keyAlias)
        assertTrue(f.readText().lines().first().startsWith("#"))
        f.writeText("storeFile=a.jks\nstorePassword=x\n")
        assertNull(readSigning(f), "a missing value means no signing")
        assertNull(readSigning(File(tmp, "none.properties")))
    }

    @Test
    fun `packageScope without the Kotlin keep rule is a risk`() {
        val scoped = "android {\n    buildTypes {\n        release {\n            optimization {\n                enable = true\n                packageScope = setOf(\"androidx.**\", \"kotlin.**\")\n            }\n        }\n    }\n}\n"
        assertTrue(packageScopeRisk(scoped, listOf("-assumenosideeffects class timber.log.Timber* { }")))
        assertFalse(packageScopeRisk(scoped, listOf("# x\n$KOTLIN_KEEP_RULE\n")))
        assertFalse(packageScopeRisk(kts, emptyList()), "no packageScope, no risk")
        assertFalse(packageScopeRisk("// packageScope = setOf(\"kotlin.**\")\n", emptyList()), "a commented-out line")
        val template = javaClass.getResource("/templates/analytics/consumer-rules.pro.stub")!!.readText()
        assertTrue(KOTLIN_KEEP_RULE in template, "the Firebase module's rules carry the fix")
    }

    @Test
    fun `the developer name is read from developer properties`() {
        val dir = java.nio.file.Files.createTempDirectory("artisan-dev").toFile()
        val f = File(dir, io.github.ravisorathiya.artisan.commands.DEVELOPER_FILE)
        assertEquals(null, io.github.ravisorathiya.artisan.commands.readDeveloper(f))
        f.writeText("# comment\nname= Ravi \n")
        assertEquals("Ravi", io.github.ravisorathiya.artisan.commands.readDeveloper(f))
        assertEquals("Ravi", io.github.ravisorathiya.artisan.commands.developerName(dir))
        dir.deleteRecursively()
    }

    @Test
    fun `output names and the gitignore`() {
        val day = java.time.LocalDate.of(2026, 12, 5)
        assertEquals("Ravi_MyApp_v_1.2.0_05_12_2026.apk", buildFileName("Ravi", "MyApp", "1.2.0", true, "apk", day))
        assertEquals("Dev_My_App_v_0_05_12_2026_debug.aab", buildFileName(" ", "My App", null, false, "aab", day))
        assertEquals("Ravi_S_App_v_2.0_05_12_2026.apk", buildFileName("Ravi S", "App", "2.0", true, "apk", day))
        listOf("*.jks", "*.keystore", "signing.properties", "developer.properties", "apk/", "aab/").forEach { assertTrue(it in RELEASE_GITIGNORE.lines(), it) }
    }
}
