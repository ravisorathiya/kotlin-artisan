package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * An Android library module in the app's own style: the library plugin next to the app's (catalog alias or id, the
 * root's `apply false` line), android { } copied from the app (compileSdk, minSdk, compileOptions, the Kotlin JVM
 * target), dependencies from the catalog when the app uses one. The core modules (planAnalyticsModule) and the
 * feature / domain / data modules (make:app --multi, make:feature) are all written through it.
 */

/** How [p]'s app writes its build: everything a new library module copies. Catalog and root edits collect in [toml] / [rootBuild]. */
internal class ModuleStyle(
    val p: Project,
    /** The app's namespace (its package). */
    val namespace: String,
    val kts: Boolean,
    val appBuild: String,
    val tomlFile: File?,
    var toml: String?,
    val rootBuildFile: File?,
    var rootBuild: String?,
    val libLine: String,
    val kotlinLine: String?,
    val compileSdk: String,
    val minSdk: String,
    val compileOptions: String?,
    val kotlinOptions: String?,
    val kotlinBlock: String?,
    val imports: List<String>,
    /** True when the app's dependencies come from the catalog (libs.x). */
    val catalogDeps: Boolean,
    val notes: MutableList<String>,
    private val latest: (String) -> String?,
) {
    fun q(s: String) = if (kts) "\"$s\"" else "'$s'"

    /** The app's own version of `group:name`: a coordinate in its build file, or its catalog entry. */
    fun appVersion(lib: String): String? {
        Regex(Regex.escape(lib) + """:([\w.\-]+)""").find(appBuild)?.groupValues?.get(1)?.let { return it }
        return toml?.let { catalogVersion(it, lib) }
    }

    /** The latest stable from [url], else the app's version, else [fallback] (with a note). */
    fun resolve(lib: String, url: String, fallback: String): String =
        latest(url) ?: appVersion(lib)?.also { notes += "Offline: $lib kept at the app's $it." }
            ?: fallback.also { notes += "Offline: $lib pinned to $it; run again online for the latest." }

    /** One dependency line, from the catalog (adding the entry when missing) or as a coordinate. version null = from a BOM. */
    fun coordinate(config: String, lib: String, key: String, version: String?, platform: Boolean = false): String {
        val ref = if (catalogDeps) {
            val k = libraryKey(toml!!, lib) ?: key.also {
                toml = addTomlEntry(toml!!, "libraries", "$key = { module = \"$lib\"${version?.let { v -> ", version = \"$v\"" } ?: ""} }")
            }
            "libs.${catalogAccessor(k)}"
        } else q(if (version != null) "$lib:$version" else lib)
        return "$config(${if (platform) "platform($ref)" else ref})"
    }

    /** An AndroidX / Google library the app may already have: its catalog entry as it is, else added at the latest. */
    fun lib(config: String, lib: String, key: String): String =
        coordinate(config, lib, key, appVersion(lib) ?: resolve(lib, mavenMetadata(lib), CORE_FALLBACKS.getValue(lib)))

    fun project(config: String, path: String) = "$config(project(${q(path)}))"

    /** The module's build file: [header] comment lines, plugins, android { } with [ns], [deps] (blank = an empty line). */
    fun buildFile(
        header: String, module: String, ns: String, deps: List<String>,
        viewBinding: Boolean = false, consumerRules: Boolean = false,
        /** Kotlin code other modules' tests share: src/testFixtures (AGP 9, [kotlinFixtures]). */
        fixtures: Boolean = false,
    ): String {
        val tests = module == ModuleKind.TESTING.defaultPath || deps.any { it.startsWith("testImplementation") }
        fun block(s: String?) = s?.prependIndent("    ")
        return buildString {
            if (kotlinBlock != null && imports.isNotEmpty()) append(imports.joinToString("\n")).append("\n\n")
            append(header)
            if (module != ModuleKind.TESTING.defaultPath) append("// Use it: implementation(project(${q(module)}))\n")
            append("plugins {\n    $libLine\n").append(kotlinLine?.let { "    $it\n" } ?: "").append("}\n\n")
            append("android {\n")
            append("    namespace ${if (kts) "= " else ""}${q(ns)}\n")
            append(block(compileSdk)).append("\n\n")
            append("    defaultConfig {\n").append(minSdk.prependIndent("        ")).append("\n")
            // R8 strips logDebug / Timber calls from the app's release build (consumer-rules.pro)
            if (consumerRules) append("        consumerProguardFiles(${q("consumer-rules.pro")})\n")
            append("    }\n")
            compileOptions?.let { append("\n").append(block(it)).append("\n") }
            kotlinOptions?.let { append("\n").append(block(it)).append("\n") }
            if (viewBinding) append("\n    buildFeatures {\n        viewBinding ${if (kts) "= " else ""}true\n    }\n")
            if (fixtures) append("\n    testFixtures {\n        enable ${if (kts) "= " else ""}true\n    }\n")
            if (tests) append("\n").append(block(testOptions(kts))).append("\n")
            append("}\n")
            kotlinBlock?.let { append("\n").append(it).append("\n") }
            append("\ndependencies {\n").append(deps.joinToString("") { if (it.isEmpty()) "\n" else "    $it\n" }).append("}\n")
        }
    }

    /** The catalog and root build edits made so far, into [changed]. */
    fun putShared(changed: MutableMap<String, String>) {
        if (rootBuildFile != null && rootBuild != null && rootBuild != rootBuildFile.readText()) changed[p.rel(rootBuildFile)] = rootBuild!!
        if (tomlFile != null && toml != null && toml != tomlFile.readText()) changed[p.rel(tomlFile)] = toml!!
    }
}

/** [p]'s build style, read from its app module. Adds the library plugin to the catalog / root build (in memory) when missing. */
internal fun moduleStyle(p: Project, latest: (String) -> String? = ::fetchLatestVersion, notes: MutableList<String> = mutableListOf()): ModuleStyle {
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val appBuildFile = app.buildFile ?: throw CliError("${app.name} has no build file.")
    val appBuild = appBuildFile.readText().replace("\r\n", "\n")
    val namespace = Gradle.namespace(appBuild) ?: p.packageName ?: throw CliError("No namespace in ${app.name}.")
    val kts = appBuildFile.name.endsWith(".kts")
    val tomlFile = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }
    var toml = tomlFile?.readText()
    val rootBuildFile = listOf("build.gradle.kts", "build.gradle").map { File(p.root, it) }.firstOrNull { it.isFile }
    var rootBuild = rootBuildFile?.readText()
    fun q(s: String) = if (kts) "\"$s\"" else "'$s'"

    // plugins, in the app's own style
    val appPlugins = pluginLines(appBuild)
    val appLine = appPlugins.firstOrNull { pluginIdOf(it, toml) == "com.android.application" }
        ?: throw CliError("Can't find the com.android.application plugin in ${p.rel(appBuildFile)}.")
    val libLine: String
    val aliasMatch = Regex("""libs\.plugins\.([\w.]+)""").find(appLine)
    if (aliasMatch != null && toml != null) {
        val appAcc = aliasMatch.groupValues[1]
        val key = pluginKey(toml, "com.android.library") ?: run {
            val appEntry = tomlEntries(toml!!, "plugins").entries.first { catalogAccessor(it.key) == appAcc }
            val newKey = if (tomlEntries(toml!!, "plugins").containsKey("android-library")) "android-library-module" else "android-library"
            toml = addTomlEntry(toml!!, "plugins", "$newKey = ${appEntry.value.replace("com.android.application", "com.android.library")}")
            newKey
        }
        val libAcc = catalogAccessor(key)
        libLine = "alias(libs.plugins.$libAcc)"
        // the root declares every plugin with `apply false`
        if (rootBuild != null && "libs.plugins.$libAcc" !in rootBuild!!) {
            val rootLine = Regex("""(?m)^([ \t]*)alias\(libs\.plugins\.${Regex.escape(appAcc)}\)(.*)$""").find(rootBuild!!)
            if (rootLine != null) {
                val nl = if ("\r\n" in rootBuild!!) "\r\n" else "\n"
                val end = rootLine.range.last + 1
                rootBuild = rootBuild!!.substring(0, end) + nl + rootLine.groupValues[1] + "alias(libs.plugins.$libAcc)" + rootLine.groupValues[2].trimEnd('\r') + rootBuild!!.substring(end)
            }
        }
    } else {
        libLine = appLine.replace("com.android.application", "com.android.library").let { if (it.startsWith("apply")) "id ${q("com.android.library")}" else it }
        // `id 'com.android.application' version 'x' apply false` in the root -> the same for the library
        if (rootBuild != null && "com.android.library" !in rootBuild!!) {
            val rootLine = Regex("""(?m)^([ \t]*)(id\s*\(?\s*["']com\.android\.application["'].*)$""").find(rootBuild!!)
            if (rootLine != null && "version" in rootLine.groupValues[2]) {
                val nl = if ("\r\n" in rootBuild!!) "\r\n" else "\n"
                val end = rootLine.range.last + 1
                rootBuild = rootBuild!!.substring(0, end) + nl + rootLine.groupValues[1] + rootLine.groupValues[2].trimEnd('\r').replace("com.android.application", "com.android.library") + rootBuild!!.substring(end)
            }
        }
    }
    val kotlinLine = appPlugins.firstOrNull { pluginIdOf(it, toml) in KOTLIN_ANDROID }

    // android { } copied from the app
    val compileSdk = buildStatement(appBuild, "compileSdk(?:Version)?") ?: (if (kts) "compileSdk = $APP_COMPILE_SDK" else "compileSdk $APP_COMPILE_SDK").also { notes += "No compileSdk in the app; used $APP_COMPILE_SDK." }
    val minSdk = buildStatement(appBuild, "minSdk(?:Version)?") ?: (if (kts) "minSdk = $APP_MIN_SDK" else "minSdk $APP_MIN_SDK").also { notes += "No minSdk in the app; used $APP_MIN_SDK." }
    val compileOptions = buildStatement(appBuild, "compileOptions\\s*\\{")
    val kotlinOptions = buildStatement(appBuild, "kotlinOptions\\s*\\{")
    // the Kotlin JVM target: `kotlin { ... }` or `configure<KotlinAndroidProjectExtension> { ... }` (must match compileOptions)
    val kotlinBlock = buildStatement(appBuild, "kotlin\\s*\\{|configure<\\w*Kotlin\\w*>\\s*\\{", topLevel = true)
    val imports = if (kotlinBlock != null) Regex("""(?m)^import\s+.+$""").findAll(appBuild).map { it.value }.toList() else emptyList()
    val depsBlock = buildStatement(appBuild, "dependencies\\s*\\{", topLevel = true) ?: ""
    val catalogDeps = toml != null && Regex("""\blibs\.(?!plugins\.)[\w.]+""").containsMatchIn(depsBlock)
    return ModuleStyle(
        p, namespace, kts, appBuild, tomlFile, toml, rootBuildFile, rootBuild, libLine, kotlinLine, compileSdk, minSdk,
        compileOptions, kotlinOptions, kotlinBlock, imports, catalogDeps, notes, latest,
    )
}
