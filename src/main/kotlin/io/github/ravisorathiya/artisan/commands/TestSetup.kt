package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * The tests that come with generated code: which libraries a module's tests need, the android { testOptions } they run
 * with, and how a project from before 0.30 gets them. JUnit 4 runs them, Truth checks, coroutines-test and Turbine for
 * ViewModels and Flows (in :core:platform:testing), Robolectric where a real Context is needed. Fakes are plain classes.
 * The tests themselves are `test` lines in templates/<module>/files.txt.
 */

internal const val TRUTH = "com.google.truth:truth"
internal const val TURBINE = "app.cash.turbine:turbine"
internal const val COROUTINES_TEST = "org.jetbrains.kotlinx:kotlinx-coroutines-test"
internal const val ROBOLECTRIC = "org.robolectric:robolectric"
/** The test libraries artisan adds to the catalog; purge takes out the ones nothing uses. (junit was there before.) */
internal val TEST_ONLY_LIBS = listOf(TRUTH, TURBINE, COROUTINES_TEST, ROBOLECTRIC)

private const val COROUTINES_ANDROID = "org.jetbrains.kotlinx:kotlinx-coroutines-android"

/** `testImplementation(<junit>)`, [lib] or any other: one dependency line in the app's style. */
internal fun ModuleStyle.testLib(lib: String, config: String = "testImplementation"): String = when (lib) {
    "junit" -> lib(config, "junit:junit", "junit")
    TRUTH -> lib(config, TRUTH, "truth")
    TURBINE -> lib(config, TURBINE, "turbine")
    ROBOLECTRIC -> lib(config, ROBOLECTRIC, "robolectric")
    // the same version as the coroutines the code uses
    COROUTINES_TEST -> coordinate(
        config, COROUTINES_TEST, "kotlinx-coroutines-test",
        appVersion(COROUTINES_TEST) ?: appVersion(COROUTINES_ANDROID) ?: resolve(COROUTINES_ANDROID, MAVEN_COROUTINES, COROUTINES_FALLBACK),
    )
    else -> error("No test library $lib")
}

/** What each core module's own tests need. ViewModels and events are tested through :core:platform:testing instead. */
internal fun testLibsOf(kind: ModuleKind): List<String> = when (kind) {
    ModuleKind.CONFIG, ModuleKind.FIREBASE -> listOf("junit", TRUTH)
    ModuleKind.COMMON, ModuleKind.ANIM -> listOf("junit")
    ModuleKind.NETWORK, ModuleKind.ADS -> listOf("junit", TRUTH, COROUTINES_TEST)
    else -> emptyList()
}

/** The comment and the lines of [libs] for a dependencies block, after an empty line. Nothing for no libraries. */
internal fun ModuleStyle.testBlock(libs: List<String>): List<String> =
    if (libs.isEmpty()) emptyList() else listOf("", "// its tests (src/test): they run on this computer, no phone needed") + libs.map { testLib(it) }

/**
 * `testOptions { unitTests { ... } }` for `android { }`: an Android call the test didn't replace answers with a default
 * (0, null, false) instead of an exception; [resources] lets Robolectric read the app's own.
 */
internal fun testOptions(kts: Boolean, resources: Boolean = false): String {
    val default = if (kts) "isReturnDefaultValues = true" else "returnDefaultValues true"
    val res = if (kts) "isIncludeAndroidResources = true" else "includeAndroidResources true"
    return "testOptions {\n    unitTests {\n        $default\n${if (resources) "        $res\n" else ""}    }\n}"
}

/** [build] with [testOptions] at the end of `android { }`; unchanged when it has a testOptions block (the app's own). */
internal fun addTestOptions(build: String, kts: Boolean, resources: Boolean = false): String {
    if (Regex("""\btestOptions\b""").containsMatchIn(build)) return build
    val android = Regex("""(?m)^android\s*\{""").find(build) ?: return build
    var depth = 0
    for (i in android.range.first until build.length) {
        if (build[i] == '{') depth++
        if (build[i] == '}' && --depth == 0) {
            val nl = if ("\r\n" in build) "\r\n" else "\n"
            val head = build.substring(0, i).trimEnd()
            return head + nl + nl + testOptions(kts, resources).prependIndent("    ").replace("\n", nl) + nl + build.substring(i)
        }
    }
    return build
}

/** [line] at the end of the `dependencies { }` block: the test lines stay together, after what the app itself uses. */
internal fun addTestLine(build: String, line: String): String {
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val block = Regex("""(?m)^dependencies\s*\{[ \t]*\r?\n""").findAll(build).lastOrNull() ?: return addDependencyLine(build, line)
    val close = Regex("""(?m)^\}""").find(build, block.range.last)?.range?.first ?: return addDependencyLine(build, line)
    val body = build.substring(block.range.last + 1, close)
    val gap = if (body.isBlank() || Regex("""^\s*(\w*[tT]est\w*mplementation)\b""").containsMatchIn(body.trimEnd().lines().last())) "" else nl
    return build.substring(0, close).trimEnd() + nl + gap + "    " + line + nl + build.substring(close)
}

/** The testing module's path in [p], or null: a project from before it (its new screens then come without tests). */
internal fun testingPath(p: Project): String? = ModuleKind.TESTING.pathIn(p)

/** `testImplementation(project(":core:platform:testing"))` for a screen's module, with what it brings. */
internal fun ModuleStyle.screenTestDeps(testing: String): List<String> =
    listOf("", "// its tests: ScreenRule, JUnit, Truth, Turbine, coroutines-test", project("testImplementation", testing))

/**
 * True when Kotlin code in a module's test fixtures compiles with no extra switch: AGP 9's built-in Kotlin. An older
 * build applies the Kotlin plugin itself, so a fake goes with the tests that use it.
 */
internal val ModuleStyle.kotlinFixtures: Boolean get() = kotlinLine == null

// ---------- a project from before the tests ----------

/** The hash of Container.kt as artisan 0.27 to 0.29 wrote it, with {{APP}} in place of the package. */
private const val CONTAINER_BEFORE_VERIFY = "c5e7bb9f17b7"

/**
 * Brings the tests of the core modules to a project from before them: :core:platform:testing, the test files, and the
 * libraries and testOptions they need in each build file. (path, what) for each file that changed.
 */
internal fun addCoreTests(root: File, latest: (String) -> String? = ::fetchLatestVersion): List<Pair<String, String>> {
    fun now() = Project.find(root)!!
    val out = mutableListOf<Pair<String, String>>()
    if (ModuleKind.BASE.pathIn(now()) != null && testingPath(now()) == null) {
        out += ensureCoreModule(now(), ModuleKind.TESTING, latest).map { it to "added" }
    }
    for (kind in ModuleKind.entries) {
        val p = now()
        val module = kind.pathIn(p)?.let { path -> p.modules.firstOrNull { it.name == path } } ?: continue
        if (coreFiles(kind.templates).none { it.kind == "test" }) continue
        out += refreshCoreCode(p, kind, tests = true)
        if (kind == ModuleKind.TESTING) continue
        val build = module.buildFile ?: continue
        val text = build.readText()
        val style = moduleStyle(p, latest)
        var t = testLibsOf(kind).filter { !hasTestLib(text, style, it) }.fold(text) { b, lib -> addTestLine(b, style.testLib(lib)) }
        t = addTestOptions(t, build.name.endsWith(".kts"))
        if (t == text) continue
        build.writeText(t)
        val shared = mutableMapOf<String, String>()
        style.putShared(shared)
        shared.forEach { (path, new) -> File(root, path).writeText(new) }
        out += p.rel(build) to "can run tests"
    }
    return out + addContainerTests(now(), latest)
}

/** True when [build] has [lib] for its tests already, as a coordinate or through the catalog. */
private fun hasTestLib(build: String, style: ModuleStyle, lib: String): Boolean {
    val name = if (lib == "junit") "junit:junit" else lib
    val key = style.toml?.let { libraryKey(it, name) }
    return Regex("""(?m)^\s*testImplementation\b.*(${Regex.escape(name)}\b${key?.let { """|libs\.${Regex.escape(catalogAccessor(it))}\s*\)""" }.orEmpty()})""").containsMatchIn(build)
}

/** The container's tests for a multi-module app: Container.verify(), ContainerTest and ContainerWiringTest. */
private fun addContainerTests(p: Project, latest: (String) -> String?): List<Pair<String, String>> {
    val ns = appNamespace(p)
    val container = p.modules.firstOrNull { it.name == ":domain" }?.let { File(it.dir, "src/main/java/${ns.replace('.', '/')}/domain/Container.kt") }
        ?.takeIf { it.isFile } ?: return emptyList()
    val out = mutableListOf<Pair<String, String>>()
    if ("fun verify()" !in container.readText()) {
        val asTemplate = container.readText().replace("\r\n", "\n").replace("package $ns.domain", "package {{APP}}.domain")
        // yours since you changed it: the step in the upgrade notes adds verify() by hand
        if (hash12(asTemplate) != CONTAINER_BEFORE_VERIFY) return emptyList()
        container.writeText(fillCore(templateText("domain/Container.kt.stub"), ns, "$ns.domain"))
        out += p.rel(container) to "Container.verify() added"
    }
    val plan = GenPlan(p)
    plan.containerTests(moduleStyle(p, latest), ns)
    plan.apply()
    return out + plan.created.keys.map { it to "added" } + plan.changed.keys.map { it to "can run tests" }
}

/** ContainerTest in :domain, ContainerWiringTest in :app (only with Providers.kt in boot/), and what both need to run. */
internal fun GenPlan.containerTests(style: ModuleStyle, ns: String) {
    val app = p.appModule ?: return
    val pkg = ns.replace('.', '/')
    fun module(dir: String, libs: List<String>, resources: Boolean) {
        val path = "$dir/${if (File(p.root, "$dir/build.gradle.kts").isFile || "$dir/build.gradle.kts" in created) "build.gradle.kts" else "build.gradle"}"
        var build = text(path) ?: return
        val kts = path.endsWith(".kts")
        for (lib in libs) if (!hasTestLib(build, style, lib)) build = addTestLine(build, style.testLib(lib))
        put(path, addTestOptions(build, kts, resources))
    }
    val test = "domain/src/test/java/$pkg/domain/ContainerTest.kt"
    if (text(test) == null) put(test, fillCore(templateText("domain/test/ContainerTest.kt.stub"), ns, "$ns.domain"))
    module("domain", listOf("junit", TRUTH), resources = false)
    val providers = text("${p.rel(app.dir)}/src/main/java/$pkg/boot/Providers.kt") ?: providersFile(p)?.takeIf { it.parentFile.name == "boot" }?.readText()
    if (providers != null) {
        val wiring = "${p.rel(app.dir)}/src/test/java/$pkg/boot/ContainerWiringTest.kt"
        if (text(wiring) == null) put(wiring, fillCore(templateText("app/test/ContainerWiringTest.kt.stub"), ns, ns))
        module(p.rel(app.dir), listOf("junit", ROBOLECTRIC), resources = true)
    }
    style.putShared(changed)
}

