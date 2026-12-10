package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.FirebaseModule
import io.github.ravisorathiya.artisan.commands.ModuleKind
import io.github.ravisorathiya.artisan.commands.managedCodeState
import io.github.ravisorathiya.artisan.commands.managedSource
import io.github.ravisorathiya.artisan.commands.renameDebugConfig
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A project from 0.22 and older: flat :core:firebase with DebugConfig.kt. */
class RenameSwitchesTest {
    private val tmp: File = Files.createTempDirectory("artisan-switches").toFile()

    @AfterTest
    fun cleanup() { tmp.deleteRecursively() }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }

    @Test
    fun `an old project's DebugConfig becomes AppSwitches everywhere, once`() {
        write("settings.gradle.kts", "include(\":app\")\ninclude(\":core:firebase\")\ninclude(\":ai\")\n")
        write("app/build.gradle.kts", "plugins {\n    id(\"com.android.application\")\n}\n")
        write("core/firebase/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        write("ai/build.gradle.kts", "plugins {\n    id(\"com.android.library\")\n}\n")
        val src = "core/firebase/src/main/java/com/demo/fx/firebase"
        write("$src/DebugConfig.kt", "// 🐞 DEBUG CONFIG · every switch\nobject DebugConfig {\n    const val ENABLE_EVENT_BOX = true\n}\n")
        write("$src/remote/AdsConstant.kt", "package com.demo.fx.firebase.remote\n")
        write("app/src/main/java/com/demo/fx/App.kt", "import com.demo.fx.firebase.DebugConfig\nval on = DebugConfig.ENABLE_EVENT_BOX\nval keep = MyDebugConfigX\n")
        write("core/firebase/src/main/java/com/demo/fx/firebase/log/Log.kt", managedSource("Log.kt", "package com.demo.fx.firebase.log\nval on = DebugConfig.ENABLE_EVENT_BOX\n"))
        write("ai/src/main/java/ai/notes.kt", "// DebugConfig stays in the notes\n")

        val p = assertNotNull(Project.find(tmp))
        assertEquals(":core:firebase", ModuleKind.FIREBASE.pathIn(p), "the flat 0.22 path is still found")
        val fm = FirebaseModule(":core:firebase", "com.demo.fx.firebase", File(tmp, "$src/remote/AdsConstant.kt"))
        val changed = renameDebugConfig(p, fm)

        assertEquals(setOf("$src/AppSwitches.kt", "app/src/main/java/com/demo/fx/App.kt", "$src/log/Log.kt"), changed.toSet())
        val log = File(tmp, "$src/log/Log.kt").readText()
        assertTrue("AppSwitches.ENABLE_EVENT_BOX" in log && managedCodeState(log).second, "artisan's file is restamped: still unedited")
        assertFalse(File(tmp, "$src/DebugConfig.kt").exists())
        val switches = File(tmp, "$src/AppSwitches.kt").readText()
        assertTrue("object AppSwitches" in switches && "🐞 APP SWITCHES" in switches, switches)
        val app = File(tmp, "app/src/main/java/com/demo/fx/App.kt").readText()
        assertTrue("firebase.AppSwitches" in app && "AppSwitches.ENABLE_EVENT_BOX" in app && "MyDebugConfigX" in app, app)
        assertTrue("DebugConfig" in File(tmp, "ai/src/main/java/ai/notes.kt").readText(), ":ai is left alone")
        assertEquals(emptyList(), renameDebugConfig(assertNotNull(Project.find(tmp)), fm), "a second run changes nothing")
    }
}
