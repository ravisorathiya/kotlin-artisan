package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.AGENT_SKILLS
import io.github.ravisorathiya.artisan.commands.ProjectVersion
import io.github.ravisorathiya.artisan.commands.SkillAgent
import io.github.ravisorathiya.artisan.commands.artisanVersionText
import io.github.ravisorathiya.artisan.commands.estimateVersion
import io.github.ravisorathiya.artisan.commands.finishUpdate
import io.github.ravisorathiya.artisan.commands.handSteps
import io.github.ravisorathiya.artisan.commands.installSkills
import io.github.ravisorathiya.artisan.commands.managedSource
import io.github.ravisorathiya.artisan.commands.pendingNewFiles
import io.github.ravisorathiya.artisan.commands.projectVersion
import io.github.ravisorathiya.artisan.commands.recordVersion
import io.github.ravisorathiya.artisan.commands.rememberVersion
import io.github.ravisorathiya.artisan.commands.sameTemplate
import io.github.ravisorathiya.artisan.commands.skillsFor
import io.github.ravisorathiya.artisan.commands.thisVersion
import io.github.ravisorathiya.artisan.commands.updateSkillText
import io.github.ravisorathiya.artisan.commands.upgradeNote
import io.github.ravisorathiya.artisan.commands.upgradeRange
import io.github.ravisorathiya.artisan.commands.upgradeVersions
import io.github.ravisorathiya.artisan.commands.wireCoreUses
import io.github.ravisorathiya.artisan.commands.withArtisanVersion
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

class ProjectUpdateTest {
    private val tmp: File = Files.createTempDirectory("artisan-project-update").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun read(path: String) = File(tmp, path).readText()

    private fun project(vararg modules: String): Project {
        write("settings.gradle.kts", modules.joinToString("") { "include(\"$it\")\n" })
        for (m in modules) File(tmp, m.trimStart(':').replace(':', '/')).mkdirs()
        return assertNotNull(Project.find(tmp))
    }

    @Test
    fun `the version goes into artisan json, and the rest of the file stays`() {
        assertEquals("{\n  \"artisan\": \"0.28.0\"\n}\n", withArtisanVersion(null, "0.28.0"))
        assertEquals("{\n  \"artisan\": \"0.28.0\"\n}\n", withArtisanVersion("{}\n", "0.28.0"))
        assertEquals("{\n    \"artisan\": \"0.28.0\",\n    \"package\": \"a.b\"\n}\n", withArtisanVersion("{\n    \"package\": \"a.b\"\n}\n", "0.28.0"))
        assertEquals("{\r\n  \"artisan\": \"0.28.0\",\r\n  \"package\": \"a.b\"\r\n}\r\n", withArtisanVersion("{\r\n  \"package\": \"a.b\"\r\n}\r\n", "0.28.0"))
        assertEquals("{ \"artisan\": \"0.28.0\", \"package\": \"a.b\" }", withArtisanVersion("{ \"package\": \"a.b\" }", "0.28.0"))
        assertEquals("{ \"package\": \"a.b\", \"artisan\" : \"0.28.0\" }".replace(" :", ":"), withArtisanVersion("{ \"package\": \"a.b\", \"artisan\" : \"0.27.1\" }", "0.28.0"))

        project(":app")
        write("artisan.json", "{\"package\":\"a.b\"}")
        recordVersion(tmp, "0.28.0")
        val c = Project.loadConfig(tmp)
        assertEquals("a.b" to "0.28.0", c.`package` to c.artisan)
    }

    @Test
    fun `without a recorded version the oldest sign says where the project is from`() {
        val base = "core/platform/base/src/main/java/com/demo/base"
        assertEquals("0.22.0", estimateVersion(project(":app", ":core:firebase")))

        val old = project(":app", ":core:integration:firebase", ":core:platform:base")
        write("$base/ScreenConfig.kt", "/** the device's natural orientation */\ndata class ScreenConfig(val allowRotation: Boolean = false)\n")
        assertEquals("0.24.1", estimateVersion(old))
        write("$base/ScreenConfig.kt", "data class ScreenConfig(val orientation: Orientation = Orientation.NOSENSOR)\n")
        assertEquals("0.24.3", estimateVersion(old))
        write("$base/nav/Routes.kt", "object Routes\n")
        write("core/integration/firebase/src/main/java/com/demo/firebase/AppSwitches.kt", "object AppSwitches\n")
        assertEquals("0.25.10", estimateVersion(old))
        File(tmp, "core/integration/firebase/src/main/java/com/demo/firebase/AppSwitches.kt").delete()
        assertEquals("0.26.0", estimateVersion(old), "no pipeline module yet")
        assertEquals("0.27.1", estimateVersion(project(":app", ":config", ":core:platform:base", ":core:platform:pipeline")))
        assertEquals("0.26.0", estimateVersion(project(":app", ":core:foundation:config", ":core:platform:base", ":core:platform:pipeline")))
    }

    @Test
    fun `the first setup records this version, a generator on an older project records the estimate, others nothing`() {
        project(":app", ":config")
        rememberVersion("status", tmp, null, "0.28.0")
        rememberVersion("make:app", tmp, null, "dev")
        assertFalse(File(tmp, "artisan.json").exists())
        rememberVersion("make:ads", tmp, ProjectVersion("0.25.10", true), "0.28.0")
        assertEquals("0.25.10", Project.loadConfig(tmp).artisan)
        rememberVersion("make:ads", tmp, ProjectVersion("0.25.10", false), "0.28.0")
        assertEquals("0.25.10", Project.loadConfig(tmp).artisan, "a generator never moves it")
        rememberVersion("make:app", tmp, null, "0.28.0")
        assertEquals("0.28.0", Project.loadConfig(tmp).artisan)

        project(":app")
        File(tmp, "artisan.json").delete()
        rememberVersion("make:plan", tmp, null, "0.28.0")
        assertFalse(File(tmp, "artisan.json").exists(), "no artisan code, no version")
        assertNull(artisanVersionText(project(":app")))
    }

    @Test
    fun `the notes cover the versions after the project's, up to the new one`() {
        assertEquals(listOf("0.26.0", "0.27.0"), upgradeRange("0.25.10", "0.27.0"))
        assertEquals(upgradeVersions(), upgradeRange("0.22.0", "9.0"))
        assertEquals(emptyList(), upgradeRange("0.27.1", "0.27.1"))
        for (v in upgradeVersions()) {
            val note = upgradeNote(v)
            assertTrue(note.startsWith("## $v: "), v)
            assertTrue("**By hand:** nothing" in note != ("**By hand:**\n- [ ] " in note), "$v: By hand is nothing, or steps")
        }
        assertTrue(handSteps(listOf("0.24.2")) == 3 && handSteps(listOf("0.27.1")) == 0)
    }

    @Test
    fun `the skill holds the notes for this project's range, and says up to date after --done`() {
        project(":app", ":config", ":core:integration:firebase")
        recordVersion(tmp, "0.25.10")
        val p = assertNotNull(Project.find(tmp))
        val text = updateSkillText(p, "0.27.0")
        assertTrue("**This project is on artisan 0.25.10 and moves to 0.27.0.**" in text, text)
        assertTrue("## 0.26.0: " in text && "## 0.27.0: " in text && "## 0.27.1: " !in text && "## 0.25.10: " !in text)
        assertTrue("{{" !in text)

        val update = AGENT_SKILLS.first { it.name == "project-update" }
        installSkills(p, skillsFor(p), listOf(SkillAgent.CLAUDE))
        val installed = SkillAgent.CLAUDE.file(tmp, update)
        assertTrue("## 0.26.0: " in installed.readText())

        val edited = write("core/x/A.kt", "mine")
        write("core/x/A.kt.new", "theirs")
        write("app/build/B.kt", "x"); write("app/build/B.kt.new", "x")
        write("notes.new", "not next to a file")
        assertEquals(listOf(File(tmp, "core/x/A.kt.new")), pendingNewFiles(tmp))
        assertFailsWith<CliError> { finishUpdate(p, thisVersion) }.let { assertTrue("core/x/A.kt.new" in it.message!!) }
        assertEquals("0.25.10", Project.loadConfig(tmp).artisan)

        File(tmp, "core/x/A.kt.new").delete()
        finishUpdate(p, thisVersion)
        assertEquals("mine", edited.readText())
        assertEquals(ProjectVersion(thisVersion, false), projectVersion(assertNotNull(Project.find(tmp))))
        assertTrue("up to date with artisan $thisVersion" in installed.readText() && "## 0.26.0: " !in installed.readText())
        assertEquals(thisVersion to false, artisanVersionText(assertNotNull(Project.find(tmp))))
    }

    @Test
    fun `a core module whose code uses another one gets the dependency, unless it sees it already`() {
        val p = project(":app", ":config", ":core:foundation:common", ":core:foundation:anim", ":core:foundation:theme")
        write("app/build.gradle.kts", "plugins { id(\"com.android.application\") }\nandroid {\n    namespace = \"com.demo\"\n}\n")
        for (m in listOf("config", "core/foundation/common")) write("$m/build.gradle.kts", "dependencies {\n}\n")
        write("core/foundation/anim/build.gradle.kts", "dependencies {\n    api(project(\":core:foundation:common\"))\n}\n")
        write("core/foundation/theme/build.gradle.kts", "dependencies {\n    implementation(project(\":core:foundation:anim\"))\n}\n")
        write("core/foundation/anim/src/main/java/com/demo/anim/Anim.kt", "package com.demo.anim\n\nimport com.demo.config.AnimConfig\n")
        write("core/foundation/theme/src/main/java/com/demo/theme/T.kt", "package com.demo.theme\n\nimport com.demo.common.once\nimport com.demo.anim.Anim\n")
        write("core/foundation/common/src/main/java/com/demo/common/C.kt", "package com.demo.common\n\nimport com.demo.theme.X\n")

        assertEquals(listOf("core/foundation/anim/build.gradle.kts" to ":config"), wireCoreUses(p), "theme sees common through anim's api; common -> theme would be a cycle")
        assertTrue("implementation(project(\":config\"))" in read("core/foundation/anim/build.gradle.kts"))
        assertEquals(emptyList(), wireCoreUses(p), "once")
    }

    @Test
    fun `an edited file gets a new copy only when artisan's own version changed`() {
        val written = managedSource("A.kt", "class A\n")
        val edited = written + "// mine\n"
        assertTrue(sameTemplate(edited, written))
        assertFalse(sameTemplate(edited, managedSource("A.kt", "class A(val b: Int)\n")))
        assertFalse(sameTemplate("class A\n// mine\n", written), "no marker: artisan can't know")
    }
}
