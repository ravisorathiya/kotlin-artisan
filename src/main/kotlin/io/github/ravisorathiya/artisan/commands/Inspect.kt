package io.github.ravisorathiya.artisan.commands

import com.github.ajalt.mordant.rendering.TextStyle
import io.github.ravisorathiya.artisan.VERSION
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File

/*
 * Read-only views of an app, like Laravel's `config:show`, `about` and `route:list`. They read the code each time,
 * so what they print can't go stale:
 *   - config:show [file]: every switch in the config folder, with its value, the ones not ready for a release flagged;
 *   - about: the app, its build, what artisan set up, and whether a release is ready;
 *   - route:list: Routes.kt joined with navigation/routes.kt: route, screen, module, needs, onlyWhen, guards.
 */

// ---------- config:show ----------

/** One switch of a config file. */
@Serializable
internal data class ConfigSwitch(val name: String, val value: String, val raw: String, val note: String)

/** What a Play Store release needs, as `Object.NAME` -> (the value it needs, what to do). The checkReleaseSwitches rules. */
internal fun releaseIssues(config: Map<String, String>): Map<String, String> {
    val out = linkedMapOf<String, String>()
    if (config["AppConfig.EVENT_BOX"] == "true") out["AppConfig.EVENT_BOX"] = "release: set false"
    if (config["AppConfig.LIVE_ADS"] == "false") out["AppConfig.LIVE_ADS"] = "release: set true"
    if (config.containsKey("AdsConfig.APP_ID_LIVE") && config["AdsConfig.APP_ID_LIVE"].isNullOrBlank()) out["AdsConfig.APP_ID_LIVE"] = "release: your AdMob app id"
    if (config["AdsConfig.ADS_ENABLED"] == "false") out["AdsConfig.ADS_ENABLED"] = "release: ads are off (set true)"
    if (config["FirebaseConfig.REMOTE_AUDIT_IN_RELEASE"] == "true") out["FirebaseConfig.REMOTE_AUDIT_IN_RELEASE"] = "release: set false"
    return out
}

/** The switches of one config file [text], values resolved against every file ([all]: `Object.NAME` -> value). */
internal fun configSwitches(text: String, all: Map<String, String>): List<ConfigSwitch> {
    val obj = Regex("""\bobject\s+(\w+)""").find(text)?.groupValues?.get(1) ?: return emptyList()
    val issues = releaseIssues(all)
    // features.kt: one row per flag (val X by flag(false)), its Remote Config key as the note
    if (obj == "FeaturesConfig") return featureFlags(text).map { f -> ConfigSwitch(f.name, if (f.default) "on" else "off", "flag(${f.default})", "flag, Remote Config key ${f.key}") }
    return declarations(text).filter { it.keyword == "const val" || it.keyword == "val" }.mapNotNull { d ->
        val raw = d.rhs?.replace(Regex("""\s+"""), " ")?.trim() ?: return@mapNotNull null
        val key = "$obj.${d.name}"
        // a literal or a reference to another switch resolves; an expression (if ..., listOf(...)) shows as written
        val simple = raw.startsWith("\"") || Regex("""!?[\w.]+""").matches(raw)
        val resolved = all[key]?.takeIf { simple }
        val value = when {
            resolved == null -> raw.let { if (it.length > 48) it.take(45) + "..." else it }
            raw.startsWith("\"") -> "\"$resolved\""
            else -> resolved
        }
        // a value that follows another switch says which: TIMBER = AppConfig.EVENT_BOX
        val follows = raw.takeIf { resolved != null && it != resolved && !it.startsWith("\"") && Regex("""!?[A-Z][\w.]*""").matches(it) }
        val note = issues[key] ?: follows?.let { "= $it" } ?: ""
        ConfigSwitch(d.name, value, raw, note)
    }
}

/** The config file [arg] names: `ads`, `ads.kt` or `AdsConfig`. */
internal fun configFileFor(arg: String): String? {
    val a = arg.lowercase().removeSuffix(".kt")
    return READABLE_CONFIG_FILES.firstOrNull { (f, obj) -> f.removeSuffix(".kt") == a || obj.lowercase() == a || obj.lowercase().removeSuffix("config") == a }?.first
}

// ---------- route:list ----------

/**
 * One route: the Routes constant, its value (null: a route line whose name Routes.kt doesn't have), the Activity it
 * opens, the module that Activity is in, and what it takes to open it.
 */
@Serializable
internal data class RouteInfo(
    val route: String,
    val value: String?,
    val activity: String?,
    val module: String?,
    val needs: List<String> = emptyList(),
    val onlyWhen: List<String> = emptyList(),
    val guards: List<String> = emptyList(),
)

/** What one route line says about its screen. */
private class RouteRule(val activity: String) {
    val needs = mutableListOf<String>()
    val onlyWhen = mutableListOf<String>()
    val guards = mutableListOf<String>()

    /** Reads `needs "id"`, `.needs("a", "b")`, `onlyWhen FeaturesConfig.X`, `onlyWhen { ... }`, `behind XGuard`. */
    fun read(words: String) {
        Regex("""needs\s*\(?((?:\s*"[^"]*"\s*,?)+)\)?""").findAll(words).forEach { m ->
            needs += Regex(""""([^"]*)"""").findAll(m.groupValues[1]).map { it.groupValues[1] }
        }
        Regex("""onlyWhen\s*(\{[^}]*\}|\(?\s*[\w.]+)""").findAll(words).forEach { m ->
            val w = m.groupValues[1].trim().removePrefix("(").trim()
            onlyWhen += if (w.startsWith("{")) w.removePrefix("{").removeSuffix("}").trim().ifEmpty { "a check" } else w.substringAfterLast('.')
        }
        Regex("""behind\s*\(?\s*(\w+)\s*\)?(?!\s*\{)""").findAll(words).forEach { guards += it.groupValues[1] }
    }
}

/**
 * The route lines of the app's map, by name. navigation/routes.kt: `Routes.X opens XActivity::class needs "id"`,
 * with the guards of the `behind(...) { }` blocks around it; an older App.kt: `route(Routes.X, XActivity::class.java)`.
 */
private fun routeRules(kt: String): Map<String, RouteRule> {
    val rules = linkedMapOf<String, RouteRule>()
    val blocks = ArrayDeque<List<String>>()
    var last: RouteRule? = null
    for (raw in kt.lines()) {
        val line = raw.substringBefore("//").trim()
        if (line.isEmpty()) continue
        val block = Regex("""^behind\s*\(([^)]*)\)\s*\{""").find(line)
        val opens = Regex("""^Routes\.(\w+)\s+opens\s+(\w+)::class(.*)$""").find(line)
        val old = Regex("""route\(\s*Routes\.(\w+)\s*,\s*(\w+)::class""").find(line)
        when {
            block != null -> { blocks.addLast(block.groupValues[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }); last = null }
            line == "}" -> { if (blocks.isNotEmpty()) blocks.removeLast(); last = null }
            opens != null -> RouteRule(opens.groupValues[2]).also { r ->
                blocks.forEach { r.guards += it }
                r.read(opens.groupValues[3])
                rules[opens.groupValues[1]] = r
                last = r
            }
            old != null -> rules[old.groupValues[1]] = RouteRule(old.groupValues[2]).also { last = null }
            Regex("""^(\.|needs\b|onlyWhen\b|behind\s+\w)""").containsMatchIn(line) -> last?.read(line)
            else -> last = null
        }
    }
    return rules
}

/** Routes.kt's `const val X = "x"` joined with the routes file's line for each, its rules and its import. */
internal fun routeInfos(routesKt: String, mapKt: String?, moduleOf: (String) -> String? = { null }): List<RouteInfo> {
    val imports = Regex("""(?m)^import\s+([\w.]+)""").findAll(mapKt.orEmpty()).map { it.groupValues[1] }.associateBy { it.substringAfterLast('.') }
    val rules = routeRules(mapKt.orEmpty())
    val names = Regex("""const\s+val\s+(\w+)\s*=\s*"([^"]*)"""").findAll(routesKt).associate { it.groupValues[1] to it.groupValues[2] }
    fun info(route: String, value: String?): RouteInfo {
        val r = rules[route]
        return RouteInfo(route, value, r?.activity, r?.activity?.let { moduleOf(imports[it] ?: it) }, r?.needs.orEmpty(), r?.onlyWhen.orEmpty(), r?.guards.orEmpty())
    }
    return names.map { (route, value) -> info(route, value) } + (rules.keys - names.keys).map { info(it, null) }
}

/** The module whose sources hold the class [fqn] (or a bare class name), or null. */
internal fun moduleOfClass(p: Project, fqn: String): String? {
    val path = fqn.replace('.', '/')
    for (m in p.modules) {
        for (root in listOf("src/main/java", "src/main/kotlin")) {
            if ('.' in fqn && File(m.dir, "$root/$path.kt").isFile) return m.name
        }
    }
    if ('.' in fqn) return null
    return p.modules.firstOrNull { m -> File(m.dir, "src/main").walkTopDown().onEnter { it.name != "build" }.any { it.name == "$fqn.kt" } }?.name
}

// ---------- about ----------

/** A plugin's version: the catalog's `[plugins]` entry for [id] (version or version.ref), else `id("x") version "y"` in the root build. */
internal fun pluginVersion(toml: String?, rootBuild: String?, id: String): String? {
    if (toml != null) {
        val line = tomlEntries(toml, "plugins").values.firstOrNull { Regex("""\bid\s*=\s*"${Regex.escape(id)}"""").containsMatchIn(it) }
        if (line != null) {
            Regex("""\bversion\s*=\s*"([^"]+)"""").find(line)?.let { return it.groupValues[1] }
            Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line)?.groupValues?.get(1)?.let { ref -> tomlEntries(toml, "versions")[ref]?.trim('"')?.let { return it } }
        }
    }
    return rootBuild?.let { Regex("""id\s*\(?\s*["']${Regex.escape(id)}["']\s*\)?\s*version\s*["']([^"']+)["']""").find(it)?.groupValues?.get(1) }
}

/** A number setting of a build file: compileSdk 36, minSdk = 26. Null when it isn't a plain number (a catalog value). */
internal fun buildNumber(build: String, key: String): String? =
    Regex("""\b$key(?:Version)?\s*=?\s*(\d+)\b""").find(build)?.groupValues?.get(1)

/** The app's name: app_name in its strings.xml. */
internal fun appName(p: Project): String? = p.appModule?.let { File(it.dir, "src/main/res/values/strings.xml") }?.takeIf { it.isFile }
    ?.readText()?.let { Regex("""<string\s+name="app_name"[^>]*>([^<]*)</string>""").find(it)?.groupValues?.get(1) }

/** The app's features: its :feature:* UI modules, else the packages under feature/ in a one-module app. */
private fun featureNames(p: Project): List<String> {
    val modules = screenModules(p).filter { it.startsWith(":feature:") }.map { it.removePrefix(":feature:") }
    if (modules.isNotEmpty()) return modules
    val app = p.appModule ?: return emptyList()
    val ns = runCatching { appNamespace(p) }.getOrNull() ?: return emptyList()
    return listOf("src/main/java", "src/main/kotlin").map { File(app.dir, "$it/${ns.replace('.', '/')}/feature") }
        .firstOrNull { it.isDirectory }?.listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted().orEmpty()
}

/** The providers in Providers.kt (make:app), or null without it. */
private fun providerCount(p: Project): Int? {
    val f = providersFile(p) ?: return null
    return Regex("""(?m)^\s*\w+ServiceProvider\(""").findAll(f.readText()).count()
}

internal fun registerInspect() {
    Registry.add("config:show", "config:show [file]", "Every switch in config/*.kt with its value; the ones not ready for a release flagged") { ctx ->
        val p = ctx.project
        val dir = configDir(p) ?: throw CliError("No config folder here (:config): it comes with artisan make:app, or artisan make:firebase on an older app.")
        val all = resolveConfig(configTexts(dir))
        val files = ctx.arg(0)?.let { a -> listOf(configFileFor(a) ?: throw CliError("No config file \"$a\". One of: ${READABLE_CONFIG_FILES.joinToString { it.first.removeSuffix(".kt") }}.")) }
            ?: READABLE_CONFIG_FILES.map { it.first }.filter { it != DATABASE_CONFIG || File(dir, it).isFile }
        if (files == listOf(DATABASE_CONFIG) && !File(dir, DATABASE_CONFIG).isFile) throw CliError("No config/$DATABASE_CONFIG here: it comes with artisan make:database.")
        var switches = 0
        val issues = releaseIssues(all)
        for (name in files) {
            val f = File(dir, name).takeIf { it.isFile } ?: continue
            val text = f.readText()
            val obj = Regex("""\bobject\s+(\w+)""").find(text)?.groupValues?.get(1) ?: continue
            val rows = configSwitches(text, all)
            switches += rows.size
            if (obj == "FeaturesConfig" && rows.isEmpty()) { Ui.say("config/$name  $obj: no flags yet (val NEW_EDITOR by flag(false))", Tone.DIM); continue }
            Ui.table(
                "config/$name  $obj", listOf("Switch", "Value", "Note"),
                rows.map { s ->
                    val bad = s.note.startsWith("release:")
                    Row(listOf(s.name, s.value, s.note), colors = listOf(if (bad) Tone.WARN else null, Tone.INFO, if (bad) Tone.WARN else Tone.DIM))
                },
            )
        }
        val shown = issues.keys.count { k -> files.any { f -> READABLE_CONFIG_FILES.first { it.first == f }.second == k.substringBefore('.') } }
        Ui.say("${files.size} files, $switches switches, ${if (shown == 0) "ready for a release" else "$shown not ready for a release"}.", if (shown == 0) Tone.OK else Tone.WARN)
    }

    Registry.add("about", "about", "The app at a glance: name, version, build tools, SDKs, what artisan set up, and whether a release is ready") { ctx ->
        val p = ctx.project
        val appBuild = p.appModule?.buildFile?.readText().orEmpty()
        val toml = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }?.readText()
        val rootBuild = listOf("build.gradle.kts", "build.gradle").map { File(p.root, it) }.firstOrNull { it.isFile }?.readText()
        val agp = pluginVersion(toml, rootBuild, "com.android.application")
        val kotlin = pluginVersion(toml, rootBuild, "org.jetbrains.kotlin.android") ?: pluginVersion(toml, rootBuild, "org.jetbrains.kotlin.jvm")
        val kts = p.appModule?.buildFile?.name?.endsWith(".kts") == true
        fun section(title: String, rows: List<Pair<String, String?>>, tones: Map<String, TextStyle> = emptyMap()) =
            Ui.table(title, listOf("What", "Value"), rows.map { (k, v) -> Row(listOf(k, v ?: "-"), colors = listOf(Tone.DIM, tones[k])) }, empty = "-")

        section("Application", listOf(
            "Name" to appName(p),
            "Package" to p.packageName,
            "Version" to listOfNotNull(p.versionName, p.versionCode?.let { "($it)" }).joinToString(" ").ifEmpty { null },
        ))
        section("Build", listOf(
            "AGP" to agp,
            "Kotlin" to (kotlin ?: if (agp != null && compareVersions(agp, "9.0") >= 0) "built into AGP" else null),
            "SDK" to listOfNotNull(buildNumber(appBuild, "compileSdk")?.let { "compile $it" }, buildNumber(appBuild, "targetSdk")?.let { "target $it" }, buildNumber(appBuild, "minSdk")?.let { "min $it" }).joinToString(", ").ifEmpty { null },
            "Build files" to (if (kts) "Kotlin DSL" else "Groovy") + (if (toml != null) ", version catalog" else ""),
            "Modules" to "${p.modules.size}",
        ))
        val installed = ModuleKind.entries.filter { it.existsIn(p) }.map { it.pkgSuffix }
        val features = featureNames(p)
        val pipes = runCatching { pipeInfos(p) }.getOrDefault(emptyList())
        val routes = routesFile(p)?.readText()?.let { Regex("""const\s+val\s+\w+\s*=""").findAll(it).count() }
        section("artisan", listOf(
            "Version" to VERSION,
            "Project is on" to artisanVersionText(p)?.first,
            "Core modules" to installed.joinToString(" ").ifEmpty { null },
            "Features" to features.joinToString(" ").ifEmpty { null },
            "Routes" to routes?.toString(),
            "Providers" to providerCount(p)?.toString(),
            "Screen pipes" to pipes.size.takeIf { it > 0 }?.toString(),
            "Feature flags" to projectFlags(p).takeIf { it.isNotEmpty() }?.let { fs -> "${fs.size}: " + fs.joinToString(" ") { it.key } },
            "Workspace" to p.notes?.let { p.rel(it.dir) },
        ))
        val dir = configDir(p)
        val issues = dir?.let { releaseIssues(resolveConfig(configTexts(it))) }
        val signing = p.notes?.let { File(File(it.dir, "release"), SIGNING_FILE) }
        val ready = mutableMapOf<String, TextStyle>()
        val switchText = when {
            issues == null -> null
            issues.isEmpty() -> "ready".also { ready["Switches"] = Tone.OK }
            else -> "${issues.size} not ready: ${issues.keys.joinToString { it.substringAfter('.') }} (artisan config:show)".also { ready["Switches"] = Tone.WARN }
        }
        val signingText = when {
            signing == null -> null
            signing.isFile -> p.rel(signing).also { ready["Signing"] = Tone.OK }
            else -> "no key yet (artisan make:aab makes one)".also { ready["Signing"] = Tone.WARN }
        }
        section("Release", listOf("Switches" to switchText, "Signing" to signingText), ready)
    }

    Registry.add("route:list", "route:list", "Every route: its name, the screen it opens, its module, and what it takes to open it (needs, onlyWhen, guards)") { ctx ->
        val p = ctx.project
        val routes = routesFile(p) ?: throw CliError("No Routes.kt here (:core:platform:base, artisan make:app 0.25 or later).")
        val map = routesMapFile(p)
        val infos = routeInfos(routes.readText(), map?.readText()) { moduleOfClass(p, it) }
        val ruled = infos.any { it.needs.isNotEmpty() || it.onlyWhen.isNotEmpty() || it.guards.isNotEmpty() }
        fun words(list: List<String>) = list.joinToString(", ").ifEmpty { "-" }
        Ui.table(
            "Routes", listOf("Route", "Value", "Screen", "Module") + if (ruled) listOf("Needs", "Only when", "Behind") else emptyList(),
            infos.map { r ->
                val cells = listOf(r.route, r.value ?: "not in Routes.kt", r.activity ?: "no route line", r.module ?: "-") +
                    if (ruled) listOf(words(r.needs.map { "\"$it\"" }), words(r.onlyWhen), words(r.guards)) else emptyList()
                val colors = listOf(Tone.OK, if (r.value == null) Tone.WARN else Tone.DIM, if (r.activity == null) Tone.WARN else null, null) +
                    if (ruled) listOf(null, null, null) else emptyList()
                Row(cells, colors = colors)
            },
            empty = "No routes yet: artisan make:feature adds one.",
        )
        val file = map?.let { p.rel(it) } ?: "navigation/routes.kt"
        val unmapped = infos.count { it.activity == null }
        val unnamed = infos.count { it.value == null }
        val example = infos.firstOrNull { it.activity != null && it.value != null }
        val problems = listOfNotNull(
            "$unmapped with no route line in $file (open() logs and stays put)".takeIf { unmapped > 0 },
            "$unnamed not in Routes.kt (no module can name it)".takeIf { unnamed > 0 },
        )
        Ui.say(
            "${infos.size} routes${problems.joinToString("") { ", $it" }}. Open one with ${openExample(example?.route ?: "X", example?.needs.orEmpty())}.",
            if (problems.isNotEmpty()) Tone.WARN else Tone.DIM,
        )
    }
}
