package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.ModuleKind
import io.github.ravisorathiya.artisan.commands.addCoreTests
import io.github.ravisorathiya.artisan.commands.addTestLine
import io.github.ravisorathiya.artisan.commands.addTestOptions
import io.github.ravisorathiya.artisan.commands.applyAppScreens
import io.github.ravisorathiya.artisan.commands.coreFiles
import io.github.ravisorathiya.artisan.commands.featureName
import io.github.ravisorathiya.artisan.commands.planAppScreens
import io.github.ravisorathiya.artisan.commands.planFeature
import io.github.ravisorathiya.artisan.commands.planFeaturePurge
import io.github.ravisorathiya.artisan.commands.planMultiModules
import io.github.ravisorathiya.artisan.commands.planScreen
import io.github.ravisorathiya.artisan.commands.testLibsOf
import io.github.ravisorathiya.artisan.commands.writeCoreModules
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The tests that come with generated code: written next to what they test, with the build they need. */
class TestSetupTest {
    private val tmp: File = Files.createTempDirectory("artisan-tests").toFile()

    @AfterTest
    fun cleanup() {
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(tmp, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun read(path: String) = File(tmp, path).readText()
    private fun exists(path: String) = File(tmp, path).exists()
    private fun project() = assertNotNull(Project.find(tmp))
    private val offline: (String) -> String? = { null }

    private fun makeApp(multi: Boolean, groovy: Boolean = false, agp8: Boolean = false): Project {
        val ext = if (groovy) "" else ".kts"
        val kotlin = if (agp8) (if (groovy) "    id 'org.jetbrains.kotlin.android'\n" else "    id(\"org.jetbrains.kotlin.android\")\n") else ""
        write("settings.gradle$ext", if (groovy) "rootProject.name = 'Fx'\ninclude ':app'\n" else "rootProject.name = \"Fx\"\ninclude(\":app\")\n")
        write("build.gradle$ext", if (groovy) "plugins {\n    id 'com.android.application' version '9.5.1' apply false\n}\n" else "plugins {\n    id(\"com.android.application\") version \"9.5.1\" apply false\n}\n")
        write(
            "app/build.gradle$ext",
            if (groovy) "plugins {\n    id 'com.android.application'\n$kotlin}\n\nandroid {\n    namespace 'com.demo.fx'\n    compileSdk 36\n\n    defaultConfig {\n        minSdk 26\n    }\n}\n\ndependencies {\n    implementation 'androidx.core:core-ktx:1.17.0'\n}\n"
            else "plugins {\n    id(\"com.android.application\")\n$kotlin}\n\nandroid {\n    namespace = \"com.demo.fx\"\n    compileSdk = 36\n\n    defaultConfig {\n        minSdk = 26\n    }\n}\n\ndependencies {\n    implementation(\"androidx.core:core-ktx:1.17.0\")\n}\n",
        )
        write("app/src/main/AndroidManifest.xml", "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n\n    <application android:label=\"Fx\">\n    </application>\n\n</manifest>\n")
        writeCoreModules(tmp, offline)
        applyAppScreens(project(), planAppScreens(project(), offline, multi = multi))
        if (multi) planMultiModules(project(), offline).apply()
        return project()
    }

    private val tests get() = tmp.walkTopDown().filter { it.isFile && it.name.endsWith("Test.kt") }.map { it.nameWithoutExtension }.toSortedSet()

    @Test
    fun `testOptions goes at the end of android, once, in both styles`() {
        val kts = "android {\n    compileSdk = 36\n    defaultConfig {\n        minSdk = 26\n    }\n}\n\ndependencies {\n}\n"
        val out = addTestOptions(kts, kts = true, resources = true)
        assertTrue("    }\n\n    testOptions {\n        unitTests {\n            isReturnDefaultValues = true\n            isIncludeAndroidResources = true\n        }\n    }\n}\n\ndependencies" in out, out)
        assertEquals(out, addTestOptions(out, kts = true))
        val groovy = addTestOptions(kts.replace(" =", "").replace("\n", "\r\n"), kts = false)
        assertTrue("            returnDefaultValues true\r\n        }\r\n    }\r\n}\r\n" in groovy, groovy)
    }

    @Test
    fun `test lines stay together at the end of dependencies`() {
        var b = "dependencies {\n    implementation(\"a:b:1\")\n}\n"
        b = addTestLine(b, "testImplementation(\"x:y:1\")")
        b = addTestLine(b, "testImplementation(\"x:z:1\")")
        assertEquals("dependencies {\n    implementation(\"a:b:1\")\n\n    testImplementation(\"x:y:1\")\n    testImplementation(\"x:z:1\")\n}\n", b)
    }

    @Test
    fun `every core module with tests has the libraries for them, and only those`() {
        for (kind in ModuleKind.entries.filter { it != ModuleKind.TESTING }) {
            assertEquals(coreFiles(kind.templates).any { it.kind == "test" }, testLibsOf(kind).isNotEmpty(), kind.name)
        }
    }

    @Test
    fun `make app with many modules brings the container's tests`() {
        makeApp(multi = true)
        assertTrue(tests.containsAll(listOf("ContainerTest", "ContainerWiringTest", "SplashViewModelTest", "SafeCallTest", "FlagsTest", "BaseViewModelTest", "RemoteValueTest", "InterPacingTest")), "$tests")
        val app = read("app/build.gradle.kts")
        assertTrue("isIncludeAndroidResources = true" in app && "org.robolectric:robolectric" in app, app)
        assertEquals(1, Regex("testOptions").findAll(app).count(), app)
        assertTrue("com.google.truth" in read("domain/build.gradle.kts") && "isReturnDefaultValues" in read("domain/build.gradle.kts"))
        // Robolectric is for the wiring only: one module app has no container
        tmp.walkTopDown().filter { it.name.endsWith("Test.kt") }.forEach { assertFalse("{{" in it.readText(), it.path) }
    }

    @Test
    fun `make feature with layers comes with a fake every module can use`() {
        val plan = planFeature(makeApp(multi = true), featureName("photo editor"), layers = true, context = false, latest = offline)
        plan.apply()
        val base = "feature/photo-editor"
        val pkg = "com/demo/fx/feature/photoeditor"
        assertTrue(exists("$base/domain/src/testFixtures/java/$pkg/domain/FakePhotoEditorRepository.kt"))
        assertTrue(exists("$base/data/src/test/java/$pkg/data/PhotoEditorRepositoryTest.kt"))
        val test = read("$base/presentation/src/test/java/$pkg/presentation/PhotoEditorViewModelTest.kt")
        assertTrue("import com.demo.fx.feature.photoeditor.domain.FakePhotoEditorRepository" in test && "PhotoEditorViewModel(handle, repo)" in test && "{{" !in test, test)
        assertTrue("testFixtures {\n        enable = true" in read("$base/domain/build.gradle.kts"))
        assertTrue("testImplementation(testFixtures(project(\":feature:photo-editor:domain\")))" in read("$base/presentation/build.gradle.kts"))
        val vm = read("$base/presentation/src/main/java/$pkg/presentation/PhotoEditorViewModel.kt")
        assertTrue("throw e // the screen closed" in vm && "error = e" in vm, vm)
        assertTrue("val error: Throwable? = null" in read("$base/presentation/src/main/java/$pkg/presentation/PhotoEditorState.kt"))
    }

    @Test
    fun `with an older Android plugin the fake sits next to the test`() {
        planFeature(makeApp(multi = true, agp8 = true), featureName("editor"), layers = true, context = false, latest = offline).apply()
        assertTrue(exists("feature/editor/presentation/src/test/java/com/demo/fx/feature/editor/presentation/FakeEditorRepository.kt"))
        assertFalse("testFixtures" in read("feature/editor/domain/build.gradle.kts") + read("feature/editor/presentation/build.gradle.kts"))
    }

    @Test
    fun `a screen brings its test, and purge feature takes it out, in Groovy too`() {
        val p = makeApp(multi = false, groovy = true)
        planScreen(p, featureName("preview"), ":app", context = true, route = false).apply()
        val test = "app/src/test/java/com/demo/fx/feature/preview/PreviewViewModelTest.kt"
        assertTrue("PreviewViewModel(app, handle)" in read(test), read(test))
        val build = read("app/build.gradle")
        assertTrue("testImplementation(project(':core:platform:testing'))" in build && "returnDefaultValues true" in build, build)
        assertEquals(1, Regex("platform:testing").findAll(build).count(), build)
        assertTrue(planFeaturePurge(project(), featureName("preview")).delete.any { it.path.replace('\\', '/').endsWith("src/test/java/com/demo/fx/feature/preview") })
        assertFalse(exists("app/src/test/java/com/demo/fx/boot/ContainerWiringTest.kt"), "no container in a one-module app")
    }

    @Test
    fun `a project from before the tests gets them, once, and an edited test stays`() {
        makeApp(multi = true)
        // take the tests out again: what artisan 0.29 left
        File(tmp, "core/platform/testing").deleteRecursively()
        tmp.walkTopDown().filter { it.isDirectory && it.name == "test" && it.parentFile.name == "src" }.toList().forEach { it.deleteRecursively() }
        write("settings.gradle.kts", read("settings.gradle.kts").replace("include(\":core:platform:testing\")\n", ""))
        for (f in tmp.walkTopDown().filter { it.name == "build.gradle.kts" }.toList()) {
            f.writeText(f.readText().lines().filter { "testImplementation" !in it }.joinToString("\n").replace(Regex("""\n\n    testOptions \{[\s\S]*?\n    \}(?=\n)"""), ""))
        }
        assertEquals(sortedSetOf(), tests)

        val changed = addCoreTests(tmp, offline)
        assertTrue(tests.containsAll(listOf("ContainerTest", "ContainerWiringTest", "SafeCallTest", "FlagsTest", "BaseViewModelTest", "OnceTest")), "$tests")
        assertTrue("isReturnDefaultValues" in read("config/build.gradle.kts") && "com.google.truth" in read("config/build.gradle.kts"), read("config/build.gradle.kts"))
        assertTrue(changed.any { it.first == "config/build.gradle.kts" }, "$changed")
        assertEquals(emptyList(), addCoreTests(tmp, offline), "a second run changes nothing")

        val flags = "config/src/test/java/com/demo/fx/config/FlagsTest.kt"
        write(flags, read(flags) + "// mine\n")
        addCoreTests(tmp, offline)
        assertTrue(read(flags).endsWith("// mine\n"))
    }
}
