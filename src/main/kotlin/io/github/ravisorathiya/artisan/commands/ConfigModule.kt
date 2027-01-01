package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * :config (0.26.0): the app's switches, one file per concern, like Laravel's config/ folder.
 * app.kt (AppConfig), ads.kt (AdsConfig), splash.kt, language.kt, anim.kt, gdpr.kt, logging.kt, firebase.kt, events.kt.
 * Every file is the app's: written once, values never overwritten; a later artisan adds the switches a file lacks.
 * AppSwitches.kt (0.23 to 0.25, in the Firebase module) is split into them by splitAppSwitches, values kept.
 */

/** The config files (templates/config/<file>.stub) and the object each holds, in files.txt order. */
internal val CONFIG_FILES: List<Pair<String, String>> = listOf(
    "app.kt" to "AppConfig",
    "ads.kt" to "AdsConfig",
    "splash.kt" to "SplashConfig",
    "language.kt" to "LanguageConfig",
    "anim.kt" to "AnimConfig",
    "gdpr.kt" to "GdprConfig",
    "logging.kt" to "LoggingConfig",
    "firebase.kt" to "FirebaseConfig",
    "events.kt" to "EventsConfig",
    "features.kt" to "FeaturesConfig",
)

/** database.kt: in the same folder, but only an app with a database has it (make:database writes it, not make:app). */
internal const val DATABASE_CONFIG = "database.kt"

/** Every config file an app can have: what config:show and the dashboard read. */
internal val READABLE_CONFIG_FILES: List<Pair<String, String>> = CONFIG_FILES + (DATABASE_CONFIG to "DatabaseConfig")

/** AppSwitches name -> (config object, its name there). The nested enums move with their switches. */
internal val SWITCH_RENAMES: Map<String, Pair<String, String>> = linkedMapOf(
    "ENABLE_EVENT_BOX" to ("AppConfig" to "EVENT_BOX"),
    "ENABLE_LIVE_AD" to ("AppConfig" to "LIVE_ADS"),
    "ADMOB_APP_ID_LIVE" to ("AdsConfig" to "APP_ID_LIVE"),
    "ADMOB_APP_ID_TEST" to ("AdsConfig" to "APP_ID_TEST"),
    "ADMOB_APP_ID" to ("AdsConfig" to "APP_ID"),
    "TEST_AD_IDS" to ("AdsConfig" to "TEST_IDS"),
    "INTER_WAIT_LOADER" to ("AdsConfig" to "INTER_WAIT_LOADER"),
    "INTER_WAIT_MILLIS" to ("AdsConfig" to "INTER_WAIT_MILLIS"),
    "TestAdIdsEnum" to ("AdsConfig" to "TestAdIdsEnum"),
    "SPLASH_AD_WAIT_MILLIS" to ("SplashConfig" to "AD_WAIT_MILLIS"),
    "SPLASH_LOAD_DURING_FETCH" to ("SplashConfig" to "LOAD_DURING_FETCH"),
    "SPLASH_OFFLINE_MILLIS" to ("SplashConfig" to "OFFLINE_MILLIS"),
    "PRELOAD_LANGUAGE_AD" to ("LanguageConfig" to "PRELOAD_AD"),
    "LANG_RADAR_SHOW" to ("LanguageConfig" to "LOADER"),
    "LANG_RADAR_DURATION_MAX" to ("LanguageConfig" to "LOADER_MAX_MILLIS"),
    "ENABLE_ANIMATIONS" to ("AnimConfig" to "ENABLED"),
    "ANIM_LIST" to ("AnimConfig" to "LIST"),
    "ANIM_NAVIGATION" to ("AnimConfig" to "NAVIGATION"),
    "ANIM_GUIDE" to ("AnimConfig" to "GUIDE"),
    "ANIM_LOOPS" to ("AnimConfig" to "LOOPS"),
    "ANIM_SPEED" to ("AnimConfig" to "SPEED"),
    "GDPR_DEBUG_GEOGRAPHY" to ("GdprConfig" to "DEBUG_GEOGRAPHY"),
    "GDPR_RESET_ON_START" to ("GdprConfig" to "RESET_ON_START"),
    "ENABLE_TIMBER" to ("LoggingConfig" to "TIMBER"),
    "LOGGING_VOLUME" to ("LoggingConfig" to "VOLUME"),
    "LOW_FULL_UNTIL_SCREEN" to ("LoggingConfig" to "LOW_FULL_UNTIL_SCREEN"),
    "LOG_CALLER_LOCATION" to ("LoggingConfig" to "CALLER_LOCATION"),
    "PRINT_CONFIG_ON_START" to ("LoggingConfig" to "PRINT_CONFIG_ON_START"),
    "TAG_EVENT" to ("LoggingConfig" to "TAG_EVENT"),
    "TAG_DEBUG" to ("LoggingConfig" to "TAG_DEBUG"),
    "FAIL_RELEASE_ON_RAW_LOGS" to ("LoggingConfig" to "FAIL_RELEASE_ON_RAW_LOGS"),
    "AppLoggingVolumeEnum" to ("LoggingConfig" to "AppLoggingVolumeEnum"),
    "RECORD_CAUGHT_ERRORS" to ("FirebaseConfig" to "RECORD_CAUGHT_ERRORS"),
    "CRASHLYTICS_IN_DEBUG" to ("FirebaseConfig" to "CRASHLYTICS_IN_DEBUG"),
    "CRASH_RECORD_MAX_PER_TAG" to ("FirebaseConfig" to "CRASH_RECORD_MAX_PER_TAG"),
    "CRASHLYTICS_BREADCRUMBS" to ("FirebaseConfig" to "CRASHLYTICS_BREADCRUMBS"),
    "TRACK_SCREENS" to ("FirebaseConfig" to "TRACK_SCREENS"),
    "REMOTE_CONFIG_LIVE_UPDATES" to ("FirebaseConfig" to "REMOTE_LIVE_UPDATES"),
    "AWAIT_REMOTE_FETCH_MILLIS" to ("FirebaseConfig" to "AWAIT_REMOTE_FETCH_MILLIS"),
    "REMOTE_CONFIG_FETCH_INTERVAL_SECONDS" to ("FirebaseConfig" to "REMOTE_FETCH_INTERVAL_SECONDS"),
    "REMOTE_CONFIG_AUDIT_IN_RELEASE" to ("FirebaseConfig" to "REMOTE_AUDIT_IN_RELEASE"),
    "EVENT_BOX_SESSION_HOURS" to ("EventsConfig" to "BOX_SESSION_HOURS"),
    "EVENT_BOX_BYPASS" to ("EventsConfig" to "BOX_BYPASS"),
    "BYPASS_SUFFIXES" to ("EventsConfig" to "BYPASS_SUFFIXES"),
    "BYPASS_PREFIXES" to ("EventsConfig" to "BYPASS_PREFIXES"),
    "BYPASS_NAMES" to ("EventsConfig" to "BYPASS_NAMES"),
    "ALWAYS_SHOW" to ("EventsConfig" to "ALWAYS_SHOW"),
)

/** Switches whose value isn't carried over: derived in the template (APP_ID follows LIVE_ADS). */
private val DERIVED = setOf("ADMOB_APP_ID")

/** What a code reference to an old switch becomes (LANG_RADAR_SHOW was a Boolean, LOADER is an enum). */
private fun newReference(old: String): String? {
    if (old == "LANG_RADAR_SHOW") return "(LanguageConfig.LOADER != LanguageConfig.LangLoader.NONE)"
    return SWITCH_RENAMES[old]?.let { (obj, name) -> "$obj.$name" }
}

// ---------- reading: the config folder as name -> value, like debug_config.gradle ----------

/** The config package folder of [p] (`<config module>/src/main/java/<app>/config`), or null when it has none. */
internal fun configDir(p: Project): File? {
    val path = ModuleKind.CONFIG.pathIn(p) ?: return null
    val module = p.modules.firstOrNull { it.name == path } ?: return null
    val app = sourceFiles(module, listOf(Regex("""^app\.kt$"""))).firstOrNull { Regex("""\bobject\s+AppConfig\b""").containsMatchIn(it.readText()) }
    return app?.parentFile
}

/** Every one-line `const val` / `val` of the config files in [dir], as `Object.NAME` -> raw value text. */
private fun rawConfig(texts: Collection<String>): Map<String, String> {
    val out = linkedMapOf<String, String>()
    for (text in texts) {
        val obj = Regex("""\bobject\s+(\w+)""").find(text)?.groupValues?.get(1) ?: continue
        for (m in Regex("""(?m)^\s*(?:const\s+)?val\s+(\w+)\s*(?::\s*[\w.]+\s*)?=\s*("[^"]*"|[^\s/]+)""").findAll(text)) {
            out["$obj.${m.groupValues[1]}"] = m.groupValues[2]
        }
    }
    return out
}

/**
 * The config files' values, resolved like debug_config.gradle: `Object.NAME` -> value, a reference to another
 * switch (`AppConfig.EVENT_BOX`, or a bare name in the same object) and `!NAME` followed, quotes dropped.
 */
internal fun resolveConfig(texts: Collection<String>): Map<String, String> {
    val raw = rawConfig(texts)
    fun resolve(owner: String, v: String, depth: Int): String? = when {
        depth > 8 -> null
        v.startsWith("!") -> when (resolve(owner, v.drop(1).trim(), depth + 1)) { "true" -> "false"; "false" -> "true"; else -> null }
        v.length >= 2 && v.startsWith("\"") && v.endsWith("\"") -> v.substring(1, v.length - 1)
        Regex("""[A-Z]\w*\.[A-Z_][A-Z0-9_]*""").matches(v) && raw.containsKey(v) -> resolve(v.substringBefore('.'), raw.getValue(v), depth + 1)
        Regex("""[A-Z_][A-Z0-9_]*""").matches(v) && raw.containsKey("$owner.$v") -> resolve(owner, raw.getValue("$owner.$v"), depth + 1)
        else -> v
    }
    return raw.mapValues { (k, v) -> resolve(k.substringBefore('.'), v, 0) ?: v }
}

/** An old AppSwitches.kt as config values (`AppConfig.LIVE_ADS` -> "false"), for a project not split yet. */
internal fun appSwitchesAsConfig(switches: String): Map<String, String> {
    val out = linkedMapOf<String, String>()
    for ((old, target) in SWITCH_RENAMES) {
        val v = resolveDebugConfig(switches, old) ?: continue
        val key = "${target.first}.${target.second}"
        out[key] = if (old == "LANG_RADAR_SHOW") (if (v == "false") "LangLoader.NONE" else "LangLoader.RADAR") else v
    }
    return out
}

/** The app's switches, wherever they are: the config folder, else an AppSwitches.kt (or DebugConfig.kt) next to [fm]'s code. */
internal fun projectConfig(p: Project, fm: FirebaseModule?): Map<String, String> {
    configDir(p)?.let { dir -> return resolveConfig(configTexts(dir)) }
    val src = fm?.adsConstant?.parentFile?.parentFile ?: return emptyMap()
    val old = File(src, APP_SWITCHES).takeIf { it.isFile } ?: File(src, "DebugConfig.kt").takeIf { it.isFile } ?: return emptyMap()
    return appSwitchesAsConfig(old.readText().replace(Regex("""\bDebugConfig\b"""), "AppSwitches"))
}

/** The text of each config file in [dir] that exists. */
internal fun configTexts(dir: File): List<String> = READABLE_CONFIG_FILES.mapNotNull { (f, _) -> File(dir, f).takeIf { it.isFile }?.readText() }

/** The AdMob app id a build with [config] uses (debug_config.gradle's admobAppId). */
internal fun admobAppIdOf(config: Map<String, String>): String {
    val live = config["AdsConfig.APP_ID_LIVE"].orEmpty()
    if (config["AppConfig.LIVE_ADS"] == "true" && live.isNotEmpty()) return live
    return config["AdsConfig.APP_ID_TEST"] ?: ADMOB_TEST_APP_ID
}

// ---------- the templates ----------

/** The config file [name] (app.kt, ...) for the app package [app]. */
internal fun configTemplate(name: String, app: String): String = fillCore(coreStub("config", name), app, coreNamespace(app, ModuleKind.CONFIG.defaultPath))

// ---------- statements: a small reader for the one-object files (AppSwitches, the config files) ----------

/** One declaration inside the object: its name, kind (const val / val / var / enum ...), text and value text. */
internal class Decl(val name: String, val keyword: String, val text: String, val rhs: String?, val range: IntRange)

private val DECL_START = Regex("""^[ \t]*(?:@\w+(?:\([^)]*\))?\s+)*(?:(?:private|internal|public)\s+)?(const\s+val|val|var|enum\s+class|data\s+class|class|fun|object)\s+(\w+)""")

/** Index just past the statement that starts at [from]: the end of the line where brackets are closed again. */
private fun statementEnd(s: String, from: Int): Int {
    var depth = 0
    var i = from
    var inString = false
    while (i < s.length) {
        val c = s[i]
        when {
            inString -> { if (c == '\\') i++ else if (c == '"') inString = false }
            c == '"' -> inString = true
            c == '/' && i + 1 < s.length && s[i + 1] == '/' -> { while (i < s.length && s[i] != '\n') i++; continue }
            c in "([{" -> depth++
            c in ")]}" -> depth--
            c == '\n' && depth <= 0 -> {
                // a line ending in = (or a getter on the next line) goes on
                val before = s.substring(from, i).trimEnd()
                if (!before.endsWith("=")) return i
            }
        }
        i++
    }
    return s.length
}

/** The declarations directly inside the first `object` of [text]. */
internal fun declarations(text: String): List<Decl> {
    val open = Regex("""\bobject\s+\w+\s*\{""").find(text) ?: return emptyList()
    val out = mutableListOf<Decl>()
    var i = open.range.last + 1
    var depth = 0
    var inString = false
    var lineStart = true
    while (i < text.length) {
        val c = text[i]
        if (lineStart && depth == 0 && !inString) {
            val lineEnd = text.indexOf('\n', i).let { if (it < 0) text.length else it }
            val m = DECL_START.find(text.substring(i, lineEnd))
            if (m != null) {
                val end = statementEnd(text, i)
                val stmt = text.substring(i, end)
                val keyword = m.groupValues[1].replace(Regex("""\s+"""), " ")
                val rhs = if (keyword == "const val" || keyword == "val" || keyword == "var") rhsOf(stmt) else null
                out += Decl(m.groupValues[2], keyword, stmt, rhs, i until end)
                i = end
                continue
            }
        }
        lineStart = false
        when {
            inString -> { if (c == '\\') i++ else if (c == '"') inString = false }
            c == '"' -> inString = true
            c == '/' && i + 1 < text.length && text[i + 1] == '/' -> { while (i < text.length && text[i] != '\n') i++; continue }
            c in "([{" -> depth++
            c in ")]}" -> { depth--; if (depth < 0) return out }
            c == '\n' -> lineStart = true
        }
        i++
    }
    return out
}

/** The value of a `val NAME = value` / `val NAME: T get() = value` statement, trailing line comment dropped. */
private fun rhsOf(stmt: String): String? {
    var depth = 0
    var inString = false
    var i = 0
    var eq = -1
    while (i < stmt.length) {
        val c = stmt[i]
        when {
            inString -> { if (c == '\\') i++ else if (c == '"') inString = false }
            c == '"' -> inString = true
            c in "([{" -> depth++
            c in ")]}" -> depth--
            c == '=' && depth == 0 && eq < 0 && stmt.getOrNull(i + 1) != '=' && stmt.getOrNull(i - 1) !in setOf('!', '<', '>', '=') -> eq = i
        }
        i++
    }
    if (eq < 0) return null
    return stripComment(stmt.substring(eq + 1)).trim()
}

/** [s] without a trailing `// ...` on its last line (not inside a string). */
private fun stripComment(s: String): String {
    val lastNl = s.lastIndexOf('\n')
    val head = s.substring(0, lastNl + 1)
    val last = s.substring(lastNl + 1)
    var inString = false
    var i = 0
    while (i < last.length) {
        val c = last[i]
        if (inString) { if (c == '\\') i++ else if (c == '"') inString = false }
        else if (c == '"') inString = true
        else if (c == '/' && last.getOrNull(i + 1) == '/') return (head + last.substring(0, i)).trimEnd()
        i++
    }
    return s.trimEnd()
}

/** [rhs] (an AppSwitches value) with the old names in it as they are in [owner]'s file (same object: bare). */
private fun translateValue(rhs: String, owner: String, unknown: Set<String>): String {
    var out = Regex("""\bAppSwitches\.(\w+)""").replace(rhs) { m -> qualified(m.groupValues[1], unknown) ?: m.value }
    out = Regex("""(?<![\w.])([A-Z][A-Za-z0-9_]*)\b""").replace(out) { m -> qualified(m.groupValues[1], unknown) ?: m.value }
    return out.replace("$owner.", "")
}

private fun qualified(old: String, unknown: Set<String>): String? = when {
    old in unknown -> "AppConfig.$old"
    old == "LANG_RADAR_SHOW" -> newReference(old)
    else -> SWITCH_RENAMES[old]?.let { (o, n) -> "$o.$n" }
}

/** [text] with the value of declaration [name] set to [rhs] (the keyword kept, or `const` dropped when [plain]). Null when it has no such declaration. */
private fun setValue(text: String, name: String, rhs: String, plain: Boolean): String? {
    val d = declarations(text).firstOrNull { it.name == name && it.rhs != null } ?: return null
    val stmt = d.text
    val eq = stmt.indexOf('=', stmt.indexOf(name))
    val get = Regex("""get\(\)\s*=""").find(stmt)
    val at = get?.range?.last ?: eq
    var head = stmt.substring(0, at + 1)
    if (plain) head = head.replaceFirst(Regex("""\bconst\s+val\b"""), "val")
    return text.replaceRange(d.range, "$head $rhs")
}

// ---------- the split: AppSwitches.kt -> the config files ----------

internal class SwitchSplit(
    /** project-relative path -> new text, for every config file and every code file whose references changed. */
    val changed: Map<String, String>,
    /** AppSwitches.kt (deleted). */
    val removed: String,
    /** Switches it didn't know, moved to app.kt as they were. */
    val moved: List<String>,
    /** Files that still name AppSwitches after the rewrite (a member import, a reflection call): fix them by hand. */
    val leftovers: List<String>,
)

/**
 * Splits [switches] (an AppSwitches.kt) into the config files: each one from its template, with the project's value
 * for every switch it had (LANG_RADAR_SHOW = false becomes LOADER = LangLoader.NONE). A switch it doesn't know is
 * moved to app.kt as it was. Returns file name -> text, and the unknown names.
 */
internal fun splitSwitchesText(switches: String, app: String): Pair<Map<String, String>, List<String>> {
    val decls = declarations(switches)
    val unknown = decls.filter { it.name !in SWITCH_RENAMES }.map { it.name }.toSet()
    val files = CONFIG_FILES.associate { (f, _) -> f to configTemplate(f, app) }.toMutableMap()
    val objFile = CONFIG_FILES.associate { (f, o) -> o to f }
    for (d in decls) {
        val target = SWITCH_RENAMES[d.name] ?: continue
        if (d.rhs == null || d.name in DERIVED) continue
        val file = objFile.getValue(target.first)
        val value = if (d.name == "LANG_RADAR_SHOW") when (resolveDebugConfig(switches, d.name)) {
            "false" -> "LangLoader.NONE"
            "true" -> "LangLoader.RADAR"
            else -> "if (${translateValue(d.rhs, target.first, unknown)}) LangLoader.RADAR else LangLoader.NONE"
        } else translateValue(d.rhs, target.first, unknown)
        val plain = d.keyword != "const val"
        setValue(files.getValue(file), target.second, value, plain)?.let { files[file] = it }
    }
    if (unknown.isNotEmpty()) {
        val nl = "\n"
        val body = decls.filter { it.name in unknown }.joinToString("") { d ->
            val t = d.text.trimEnd().lines().joinToString(nl) { it.trimStart().let { l -> "    $l" } }
            val translated = Regex("""(?<![\w.])([A-Z][A-Za-z0-9_]*)\b""").replace(t) { m ->
                val n = m.groupValues[1]
                if (n == d.name || n in unknown) m.value else qualified(n, emptySet()) ?: m.value
            }.replace("AppConfig.", "")
            "$translated$nl"
        }
        val block = nl + regionHeader("📦 From AppSwitches", 5, "📦 moved from AppSwitches · yours, as they were", nl) + body + "    // endregion$nl"
        val appText = files.getValue("app.kt")
        val close = appText.trimEnd().lastIndexOf('}')
        files["app.kt"] = appText.substring(0, close).trimEnd() + nl + block + "}" + appText.substring(close + 1)
    }
    return files to unknown.toList()
}

/**
 * [src] (Kotlin or Java) with every `AppSwitches.X` pointing at its config object, the AppSwitches imports replaced
 * by the config ones ([configPkg]). [unknown]: switches moved to AppConfig with their name. Null when it names none.
 */
internal fun rewriteSwitchRefs(src: String, configPkg: String, unknown: Set<String> = emptySet(), java: Boolean = false): String? {
    if (!Regex("""\bAppSwitches\b""").containsMatchIn(src)) return null
    val used = linkedSetOf<String>()
    var out = Regex("""(?m)^import\s+[\w.]+\.AppSwitches\.(\w+)\s*;?[ \t]*\r?\n""").replace(src) { m ->
        val target = if (m.groupValues[1] in unknown) "AppConfig" to m.groupValues[1] else SWITCH_RENAMES[m.groupValues[1]]
        if (target == null) m.value else {
            used += target.first
            m.value.replace(Regex("""[\w.]+\.AppSwitches\.\w+"""), "$configPkg.${target.first}.${target.second}")
        }
    }
    out = Regex("""(?m)^import\s+[\w.]+\.AppSwitches\s*;?[ \t]*\r?\n""").replace(out, "")
    out = Regex("""\bAppSwitches\.(\w+)""").replace(out) { m ->
        val old = m.groupValues[1]
        val ref = if (old in unknown) "AppConfig.$old" else newReference(old)
        if (ref == null) m.value else {
            used += Regex("""[A-Z]\w*Config""").findAll(ref).map { it.value }
            ref
        }
    }
    val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(out)?.groupValues?.get(1)
    // an import only for what the code uses: a mention in a comment needs none (and its module may not see config)
    val code = codeOnly(out)
    val imports = used.filter { Regex("""\b$it\b""").containsMatchIn(code) }
    if (pkg != configPkg && imports.isNotEmpty()) out = addImports(out, imports.map { "$configPkg.$it" }, java)
    return out
}

/** [src] without its comments, package and imports: the lines that are code. */
internal fun codeOnly(src: String): String = src.lines().map { it.substringBefore("//") }.filter { l ->
    val t = l.trimStart()
    !t.startsWith("*") && !t.startsWith("/*") && !t.startsWith("import ") && !t.startsWith("package ")
}.joinToString("\n")

/**
 * The split on disk: [configSrc] is the config package folder (the module exists already). Writes nothing; the
 * caller applies [SwitchSplit.changed] and deletes [SwitchSplit.removed]. Null when [fm] has no AppSwitches.kt.
 */
internal fun planSwitchSplit(p: Project, fm: FirebaseModule, configSrc: File, app: String): SwitchSplit? {
    val old = File(fm.adsConstant.parentFile.parentFile, APP_SWITCHES).takeIf { it.isFile } ?: return null
    val (files, unknown) = splitSwitchesText(old.readText(), app)
    val changed = linkedMapOf<String, String>()
    for ((name, text) in files) changed[p.rel(File(configSrc, name))] = text
    val configPkg = "$app.config"
    val leftovers = mutableListOf<String>()
    for (m in p.codeModules.filter { it.name != ":ai" }) {
        m.dir.walkTopDown().onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") && it.canonicalFile != old.canonicalFile }
            .forEach { f ->
                val text = f.readText()
                val (body, unedited) = managedCodeState(text)
                val stamped = unedited && body != text
                val up = rewriteSwitchRefs(if (stamped) body else text, configPkg, unknown.toSet(), java = f.extension == "java") ?: return@forEach
                // artisan's own file, unedited: restamp it, so the rewrite doesn't count as your change
                changed[p.rel(f)] = if (stamped) managedSource(f.name, up) else up
                if (Regex("""\bAppSwitches\b""").containsMatchIn(codeOnly(up))) leftovers += p.rel(f)
            }
    }
    return SwitchSplit(changed, p.rel(old), unknown, leftovers)
}

/**
 * The code modules (not :ai, not config itself) whose code imports [configPkg] and whose build file names neither the
 * config module nor [firebase] nor bootstrap (both give config to their users as `api`).
 */
internal fun configUsers(p: Project, configPkg: String, firebase: String): List<String> {
    val config = ModuleKind.CONFIG.pathIn(p) ?: ModuleKind.CONFIG.defaultPath
    val imports = Regex("""(?m)^import\s+${Regex.escape(configPkg)}\.""")
    return p.codeModules.filter { m -> m.name != ":ai" && m.name != config && m.name != firebase }.filter { m ->
        val build = m.buildFile?.readText() ?: return@filter false
        val bootstrap = ModuleKind.BOOTSTRAP.pathIn(p) ?: ModuleKind.BOOTSTRAP.defaultPath
        if (listOf(config, firebase, bootstrap).any { Regex("""project\(\s*["']${Regex.escape(it)}["']\s*\)""").containsMatchIn(build) }) return@filter false
        m.dir.walkTopDown().onEnter { it.name != "build" && !it.name.startsWith(".") }
            .any { it.isFile && (it.extension == "kt" || it.extension == "java") && imports.containsMatchIn(it.readText()) }
    }.map { it.name }
}

// ---------- re-running: a config file gets the switches it lacks ----------

/**
 * [current] (a config file of the app) with each declaration of [template] it lacks, in one region before the closing
 * brace, defaults as the template has them. The person's values stay. Null when nothing is missing.
 */
internal fun addMissingSwitches(current: String, template: String): String? {
    val have = declarations(current).map { it.name }.toSet()
    val missing = declarations(template).filter { it.name !in have }
    if (missing.isEmpty()) return null
    val nl = if ("\r\n" in current) "\r\n" else "\n"
    val close = current.trimEnd().lastIndexOf('}')
    if (close < 0) return null
    val body = missing.joinToString("") { d -> leadingComment(template, d.range.first).replace("\n", nl) + d.text.trimEnd().replace("\n", nl) + nl }
    val block = nl + regionHeader("➕ Added by artisan", 5, "🧩 switches this artisan reads · defaults, change them freely", nl) + body + "    // endregion$nl"
    return current.substring(0, close).trimEnd() + nl + block + "}" + current.substring(close + 1)
}

/** The `//` lines right above [at] in [text] that say what the switch does (not region or box lines), each ending in a newline. */
private fun leadingComment(text: String, at: Int): String {
    val lines = text.substring(0, at).trimEnd(' ', '\t').removeSuffix("\n").removeSuffix("\r").split('\n')
    val out = ArrayDeque<String>()
    for (l in lines.asReversed()) {
        val t = l.trim()
        if (!t.startsWith("//") || t.startsWith("// region") || t.startsWith("// endregion") || t.drop(2).trimStart().firstOrNull() in setOf('┌', '│', '└')) break
        out.addFirst(l.trimEnd('\r'))
    }
    return out.joinToString("") { "$it\n" }
}

/** Every config file of [p] brought up to the templates: a missing file written, missing switches added. (path, what). */
internal fun refreshConfigFiles(p: Project): List<Pair<String, String>> {
    val dir = configDir(p) ?: return emptyList()
    val app = p.appModule?.buildFile?.readText()?.let { Gradle.namespace(it) } ?: p.packageName ?: return emptyList()
    val out = mutableListOf<Pair<String, String>>()
    for ((name, _) in CONFIG_FILES) {
        val f = File(dir, name)
        val tpl = configTemplate(name, app)
        if (!f.isFile) { f.writeText(tpl); out += p.rel(f) to "added"; continue }
        addMissingSwitches(f.readText(), tpl)?.let { f.writeText(it); out += p.rel(f) to "new switches added; your values kept" }
    }
    return out
}

/**
 * make:firebase / make:ads on a project from artisan 0.25 or older: writes :config when it's
 * missing, splits AppSwitches.kt into it (values kept, every reference rewritten, AppSwitches.kt deleted), wires the
 * Firebase module to it, and adds the switches an existing config file lacks. (path, what) for each change, and
 * notes for the person.
 */
internal fun upgradeToConfig(p: Project, latest: (String) -> String? = ::fetchLatestVersion): Pair<List<Pair<String, String>>, List<String>> {
    val out = mutableListOf<Pair<String, String>>()
    val notes = mutableListOf<String>()
    ensureCoreModule(p, ModuleKind.CONFIG, latest).forEach { out += it to "created (:config, the switches)" }
    var q = Project.find(p.root) ?: p
    val fm = findFirebaseModule(q)
    val dir = configDir(q) ?: throw CliError("${ModuleKind.CONFIG.defaultPath} has no app.kt (object AppConfig): restore it or delete the module and run again.")
    val app = q.appModule?.buildFile?.readText()?.let { Gradle.namespace(it) } ?: q.packageName ?: throw CliError("No app namespace found.")
    if (fm != null) {
        // first the old AppSwitches fixes, so the split carries every value
        renameDebugConfig(q, fm)
        File(fm.adsConstant.parentFile.parentFile, APP_SWITCHES).takeIf { it.isFile }?.let { f ->
            val manifest = q.appModule?.let { File(it.dir, "src/main/AndroidManifest.xml") }?.takeIf { it.isFile }?.readText()
            addDebugConfigKeys(f.readText(), liveAppIdOrEmpty(manifest?.let { manifestAdmobAppId(it) }))?.let { f.writeText(it) }
            addTestAdIdsSwitch(f.readText())?.let { f.writeText(it) }
        }
        moveInterWaitSwitches(q, fm)
        planSwitchSplit(q, fm, dir, app)?.let { split ->
            for ((path, text) in split.changed) File(q.root, path).apply { parentFile.mkdirs(); writeText(text) }
            File(q.root, split.removed).delete()
            split.changed.keys.forEach { out += it to if (it.startsWith(q.rel(dir))) "values from AppSwitches" else "AppSwitches -> config" }
            out += split.removed to "deleted (split into ${q.rel(dir)})"
            if (split.moved.isNotEmpty()) notes += "Moved to app.kt as they were (artisan doesn't know them): ${split.moved.joinToString(", ")}."
            if (split.leftovers.isNotEmpty()) notes += LEFTOVER_NOTE + split.leftovers.joinToString(", ") + "."
        }
        useCore(q, fm.name, ModuleKind.CONFIG, api = true)?.let { out += it to "uses the config module" }
        q = Project.find(q.root) ?: q
        // a module whose code now reads config but sees it through nothing (no config, no Firebase dependency)
        for (path in configUsers(q, "$app.config", fm.name)) useCore(q, path, ModuleKind.CONFIG, api = false)?.let { out += it to "uses the config module" }
        q = Project.find(q.root) ?: q
    }
    out += refreshConfigFiles(q)
    // the config module's own code (Flags.kt) that today's Firebase code reads
    out += refreshCoreCode(Project.find(q.root) ?: q, ModuleKind.CONFIG)
    return out.distinctBy { it.first } to notes
}

private const val LEFTOVER_NOTE = "Still name AppSwitches (fix by hand): "

/**
 * [notes] of [upgradeToConfig] as they stand now: a file the leftover note names may since have been replaced by its
 * template (an unedited Firebase module file), so only the files that still use AppSwitches in code stay in it.
 */
internal fun currentConfigNotes(p: Project, notes: List<String>): List<String> = notes.mapNotNull { n ->
    if (!n.startsWith(LEFTOVER_NOTE)) return@mapNotNull n
    val left = n.removePrefix(LEFTOVER_NOTE).removeSuffix(".").split(", ").filter { path ->
        File(p.root, path).let { it.isFile && Regex("""\bAppSwitches\b""").containsMatchIn(codeOnly(it.readText())) }
    }
    if (left.isEmpty()) null else LEFTOVER_NOTE + left.joinToString(", ") + "."
}

/** [upgradeToConfig], told to the person: a line per change, then the notes. */
internal fun sayConfigUpgrade(p: Project) {
    val (rows, notes) = upgradeToConfig(p)
    rows.forEach { (path, what) -> Ui.say("  $path: $what", Tone.OK) }
    currentConfigNotes(p, notes).forEach { Ui.say("  $it", Tone.WARN) }
}
