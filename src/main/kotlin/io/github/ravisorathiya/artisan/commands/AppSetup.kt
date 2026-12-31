package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Os
import io.github.ravisorathiya.artisan.core.Proc
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * make:app sets up a fresh Android Studio project ("Empty Views Activity") as a whole app, like the reference app:
 *   - the 8 core modules by layer, in the order they use each other: foundation (common, prefs, theme), integration
 *     (firebase, ads, playstore), platform (base, bootstrap); each from templates/<module>, through planAnalyticsModule;
 *   - the theme in one colour (12 presets or #RRGGBB): the theme module's palette, read everywhere through ?attr/app*;
 *   - the app on :core:platform:bootstrap only, App.kt with the one Bootstrap chain, view binding, the debug_config script;
 *   - :config first (at the root, next to :app): every switch, one file per concern (app.kt, ads.kt, splash.kt, language.kt ...);
 *   - four connected screens: Splash -> Language (first run) -> Main <-> Settings (-> Language). No ad in Settings;
 *   - the :ai workspace (artisan make:ai), when the project has none.
 * The app's files are written once and are the app's from then on (no managed marker).
 */

/** The core modules, in the order they're written (each uses the ones before it). */
internal val CORE_ORDER = listOf(
    ModuleKind.CONFIG, ModuleKind.COMMON, ModuleKind.PREFS, ModuleKind.ANIM, ModuleKind.THEME, ModuleKind.NETWORK,
    ModuleKind.FIREBASE, ModuleKind.ADS, ModuleKind.PLAYSTORE,
    ModuleKind.BASE, ModuleKind.PIPELINE, ModuleKind.BOOTSTRAP, ModuleKind.TESTING,
)

/** The libraries the app's screens use directly (the core modules come through :core:platform:bootstrap). */
private val APP_LIBS = listOf(
    "androidx.core:core-ktx" to "androidx-core-ktx",
    "androidx.appcompat:appcompat" to "androidx-appcompat",
    "androidx.activity:activity-ktx" to "androidx-activity-ktx",
    "com.google.android.material:material" to "material",
    "androidx.lifecycle:lifecycle-viewmodel-ktx" to "androidx-lifecycle-viewmodel-ktx",
    "androidx.lifecycle:lifecycle-runtime-ktx" to "androidx-lifecycle-runtime-ktx",
    "androidx.core:core-splashscreen" to "androidx-core-splashscreen",
)

/** Writes the core module [kind] when the project lacks it (make:firebase / make:ads on an older project). The files it created. */
internal fun ensureCoreModule(p: Project, kind: ModuleKind, latest: (String) -> String? = ::fetchLatestVersion): List<String> {
    if (kind.existsIn(p)) return emptyList()
    // every module but config reads its switches from config: it goes first; the theme's crossfade and screen
    // transition come from the anim module: it goes first too
    val before = (if (kind != ModuleKind.CONFIG) ensureCoreModule(p, ModuleKind.CONFIG, latest) else emptyList()) +
        (if (kind == ModuleKind.THEME) ensureCoreModule(Project.find(p.root) ?: p, ModuleKind.ANIM, latest) else emptyList())
    val q = if (before.isEmpty()) p else Project.find(p.root) ?: p
    val plan = planAnalyticsModule(q, kind.defaultPath, latest, kind, wire = false)
    applyAnalyticsModule(q, plan)
    return before + plan.created.keys.toList()
}

/** Writes :core:foundation:common when the project lacks it (in either place). The files it created. */
internal fun ensureCommonModule(p: Project, latest: (String) -> String? = ::fetchLatestVersion): List<String> =
    ensureCoreModule(p, ModuleKind.COMMON, latest)

/**
 * Brings an existing core module's library code up to this artisan (an older :core:common lacks what today's theme
 * and ads code call): adds the files it lacks, updates the ones nobody changed, puts a `.new` next to an edited one.
 * Owned files, res and the build file are left alone. [tests]: the module's tests instead of its code (addCoreTests).
 * (path, what) for each file that changed.
 */
internal fun refreshCoreCode(p: Project, kind: ModuleKind, tests: Boolean = false): List<Pair<String, String>> {
    val path = kind.pathIn(p) ?: return emptyList()
    val module = p.modules.firstOrNull { it.name == path } ?: return emptyList()
    val appNs = p.appModule?.buildFile?.readText()?.let { Gradle.namespace(it) } ?: p.packageName ?: return emptyList()
    val r = module.buildFile?.readText()?.let { Gradle.namespace(it) } ?: coreNamespace(appNs, kind.pkgSuffix)
    val pkgPath = "$appNs.${kind.pkgSuffix}".replace('.', '/')
    val out = mutableListOf<Pair<String, String>>()
    for (f in coreFiles(kind.templates).filter { it.kind == if (tests) "test" else "src" }) {
        val t = fillCore(coreStub(kind.templates, f), appNs, r)
        val file = File(module.dir, "src/${if (tests) "test" else "main"}/java/$pkgPath/${f.path}")
        if (f.path in kind.owned) {
            ownedRefresh(file, t)?.let { (suffix, what) -> out += p.rel(file) + suffix to what }
            continue
        }
        val written = managedSource(file.name, t)
        if (!file.exists()) { file.parentFile.mkdirs(); file.writeText(written); out += p.rel(file) to "added"; continue }
        val (body, unedited) = managedCodeState(file.readText())
        when {
            body.replace("\r\n", "\n") == t -> {}
            unedited -> { file.writeText(written); out += p.rel(file) to "updated (you hadn't changed it)" }
            sameTemplate(file.readText(), written) -> {}
            else -> { File(file.parentFile, file.name + ".new").writeText(written); out += p.rel(file) + ".new" to "you changed ${file.name}: merge the new version, then delete the .new" }
        }
    }
    return out
}

/**
 * An app-owned file ([t] is its template): written when missing; a copy artisan still manages (from before the file
 * became the app's) is replaced when nobody changed it, else the new version goes next to it as `.new`. A file that's
 * already the app's is left alone. (suffix of the path written, what happened), or null.
 */
private fun ownedRefresh(file: File, t: String): Pair<String, String>? {
    if (!file.exists()) { file.parentFile.mkdirs(); file.writeText(t); return "" to "added" }
    val text = file.readText()
    if (KT_MANAGED.find(text) == null) return null
    if (managedCodeState(text).second) { file.writeText(t); return "" to "updated, and yours from now on" }
    File(file.parentFile, file.name + ".new").writeText(t)
    return ".new" to "you changed ${file.name}: merge the new version (yours from now on), then delete the .new"
}

/** Adds `api(project(":core:foundation:common"))` (or implementation) to [module]'s build file when it lacks it. Its path, or null. */
internal fun useCommon(p: Project, module: String, api: Boolean): String? = useCore(p, module, ModuleKind.COMMON, api)

/** Adds the core module [kind] to [module]'s build file when it lacks it (api or implementation). Its path, or null. */
internal fun useCore(p: Project, module: String, kind: ModuleKind, api: Boolean): String? {
    val common = kind.pathIn(p) ?: return null
    val f = p.modules.firstOrNull { it.name == module }?.buildFile ?: return null
    val text = f.readText()
    if (Regex("""project\(\s*["']${Regex.escape(common)}["']\s*\)""").containsMatchIn(text)) return null
    val q = if (f.name.endsWith(".kts")) "\"$common\"" else "'$common'"
    f.writeText(addDependencyLine(text, "${if (api) "api" else "implementation"}(project($q))"))
    return p.rel(f)
}

/**
 * Adds each library of [libs] (group:name to catalog key) the build file lacks, from the catalog when the build uses
 * it (adding the entry at the latest version), else as a coordinate. Returns the new build text and catalog text.
 */
internal fun addLibraries(
    build: String, toml: String?, kts: Boolean, libs: List<Pair<String, String>>, latest: (String) -> String?, config: String = "implementation",
): Pair<String, String?> {
    var b = build
    var t = toml
    val catalog = t != null && Regex("""\blibs\.(?!plugins\.)[\w.]+""").containsMatchIn(build)
    for ((lib, key) in libs) {
        if (lib in b) continue
        val existing = if (catalog) libraryKey(t!!, lib) else null
        if (existing != null && "libs.${catalogAccessor(existing)}" in b) continue
        val version by lazy { latest(mavenMetadata(lib)) ?: CORE_FALLBACKS.getValue(lib) }
        val line = if (catalog) {
            val k = existing ?: key.also { t = addTomlEntry(t!!, "libraries", "$key = { module = \"$lib\", version = \"$version\" }") }
            "$config(libs.${catalogAccessor(k)})"
        } else if (kts) "$config(\"$lib:$version\")" else "$config '$lib:$version'"
        b = addDependencyLine(b, line)
    }
    return b to t
}

/** The SDK levels make:app sets on the app; the core modules copy them from the app. */
internal const val APP_COMPILE_SDK = 37
internal const val APP_TARGET_SDK = 37
internal const val APP_MIN_SDK = 28

/**
 * [build] with compileSdk and targetSdk at [APP_COMPILE_SDK] / [APP_TARGET_SDK] and minSdk at [APP_MIN_SDK], whatever
 * the form (`compileSdk = 35`, AGP 9's `compileSdk { version = release(36) { ... } }`, Groovy `compileSdkVersion 34`).
 * A missing targetSdk goes under minSdk.
 */
internal fun setSdkLevels(build: String, kts: Boolean): String {
    var b = build
    val eq = if (kts) " = " else " "
    fun replace(keyword: String, value: String): Boolean {
        val m = Regex("""(?m)^([ \t]*)(?:$keyword)(?!\w)""").find(b) ?: return false
        val start = m.range.first
        val lineEnd = b.indexOf('\n', start).let { if (it < 0) b.length else it }
        var end = if (lineEnd > start && b[lineEnd - 1] == '\r') lineEnd - 1 else lineEnd
        if (b.substring(start, end).trimEnd().endsWith("{")) {
            var depth = 0
            for (i in start until b.length) {
                if (b[i] == '{') depth++
                if (b[i] == '}') { depth--; if (depth == 0) { end = i + 1; break } }
            }
        }
        b = b.substring(0, start) + m.groupValues[1] + value + b.substring(end)
        return true
    }
    replace("compileSdk(?:Version)?", "compileSdk$eq$APP_COMPILE_SDK")
    val hasMin = replace("minSdk(?:Version)?", "minSdk$eq$APP_MIN_SDK")
    if (!replace("targetSdk(?:Version)?", "targetSdk$eq$APP_TARGET_SDK") && hasMin) {
        val m = Regex("""(?m)^([ \t]*)minSdk(?!\w).*$""").find(b)!!
        val nl = if ("\r\n" in b) "\r\n" else "\n"
        b = b.substring(0, m.range.last + 1) + nl + m.groupValues[1] + "targetSdk$eq$APP_TARGET_SDK" + b.substring(m.range.last + 1)
    }
    return b
}

/** `buildFeatures { viewBinding = true }` at the top of `android { }`, unless the build has it. */
internal fun addViewBinding(build: String, kts: Boolean): String {
    if (Regex("""viewBinding\s*(=\s*)?true""").containsMatchIn(build)) return build
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val existing = Regex("""(?m)^([ \t]*)buildFeatures\s*\{[ \t]*\r?\n""").find(build)
    if (existing != null) {
        val indent = existing.groupValues[1] + "    "
        val at = existing.range.last + 1
        return build.substring(0, at) + "${indent}viewBinding ${if (kts) "= " else ""}true$nl" + build.substring(at)
    }
    val android = Regex("""(?m)^android\s*\{[ \t]*\r?\n""").find(build) ?: return build
    val at = android.range.last + 1
    return build.substring(0, at) + "    buildFeatures {$nl        viewBinding ${if (kts) "= " else ""}true$nl    }$nl$nl" + build.substring(at)
}

/** The app theme the manifest's `<application>` names (`Theme.MyApp`), or null. */
internal fun manifestTheme(manifest: String): String? = applicationAttr(manifest, "android:theme")?.removePrefix("@style/")?.takeIf { it.isNotBlank() }

/** The app's theme (:core:foundation:theme) and the launch splash on it (the app's res/values/themes.xml). */
internal const val APP_THEME = "AppTheme"
internal const val SPLASH_THEME = "AppTheme.Splash"

/** The screens' entries in `<application>`: launcher on the splash (the Splash Screen API theme), the other three. */
internal fun appActivities(nl: String = "\n", main: Boolean = true): String = listOf(
    "        <activity",
    "            android:name=\".feature.splash.SplashActivity\"",
    "            android:exported=\"true\"",
    "            android:screenOrientation=\"nosensor\"",
    "            android:theme=\"@style/$SPLASH_THEME\">",
    "            <intent-filter>",
    "                <action android:name=\"android.intent.action.MAIN\" />",
    "",
    "                <category android:name=\"android.intent.category.LAUNCHER\" />",
    "            </intent-filter>",
    "        </activity>",
    "        <activity",
    "            android:name=\".feature.language.LanguageActivity\"",
    "            android:screenOrientation=\"nosensor\" />",
    "        <activity",
    "            android:name=\".feature.main.MainActivity\"",
    "            android:screenOrientation=\"nosensor\" />",
    MAIN_ENTRY_END,
    "        <activity",
    "            android:name=\".feature.settings.SettingsActivity\"",
    "            android:screenOrientation=\"nosensor\" />",
    "",
    "        <!-- nosensor: every screen stays in the device's natural orientation; a screen that rotates sets ScreenConfig(orientation = Orientation.SENSOR) -->",
    "        <!-- the language is saved in AppPrefs and applied by BaseActivity (AppLanguage), not by AppCompat -->",
).let { lines ->
    // multi-module: Main is declared in :feature:main's own manifest
    if (main) lines.filter { it != MAIN_ENTRY_END } else {
        val end = lines.indexOf(MAIN_ENTRY_END)
        lines.subList(0, end - 3) + lines.subList(end + 1, lines.size)
    }
}.joinToString(nl) + nl

private const val MAIN_ENTRY_END = "<!-- main end -->"

/**
 * The app manifest for the new screens: `.App`, the app theme ([APP_THEME]), the locale config, Studio's MainActivity
 * entry out, the four screens in. Throws when the app already has its own Application class.
 */
internal fun wireAppManifest(manifest: String, main: Boolean = true): String {
    val nl = if ("\r\n" in manifest) "\r\n" else "\n"
    var m = manifest
    // the app comes in Arabic and Urdu: without this nothing mirrors (Android Studio's template has it)
    if (applicationAttr(m, "android:supportsRtl") == null) m = addApplicationAttr(m, "android:supportsRtl", "true") ?: m
    when (val name = manifestAppName(m)) {
        null -> m = addApplicationAttr(m, "android:name", ".App") ?: throw CliError("No <application> in the app manifest.")
        ".App" -> {}
        else -> throw CliError("The app already has an Application class ($name). make:app is for a fresh project; on this one use make:firebase and make:ads.")
    }
    m = if (applicationAttr(m, "android:theme") == null) addApplicationAttr(m, "android:theme", "@style/$APP_THEME") ?: m
    else m.replace(Regex("""(<application\b[^>]*?android:theme\s*=\s*")[^"]*(")"""), "$1@style/$APP_THEME$2")
    if (applicationAttr(m, "android:localeConfig") == null) m = addApplicationAttr(m, "android:localeConfig", "@xml/locales_config") ?: m
    // cleartext HTTP to the More Apps / remote servers only (res/xml/network_remote_config.xml); an existing one stays
    if (applicationAttr(m, "android:networkSecurityConfig") == null) m = addApplicationAttr(m, "android:networkSecurityConfig", "@xml/network_remote_config") ?: m
    // no backup: a reinstall must not bring back old prefs (language done, premium, ad counters) and a dirty state
    m = setApplicationAttr(m, "android:allowBackup", "false")
    m = setApplicationAttr(m, "android:fullBackupContent", "@xml/backup_rules")
    m = setApplicationAttr(m, "android:dataExtractionRules", "@xml/data_extraction_rules")
    // Android 13+: without this line the app can never ask to show pushes. When to ask is the app's choice: nothing here asks
    if ("android.permission.POST_NOTIFICATIONS" !in m) {
        val app = Regex("""(?m)^([ \t]*)<application\b""").find(m) ?: throw CliError("No <application> in the app manifest.")
        m = m.substring(0, app.range.first) + app.groupValues[1] + "<uses-permission android:name=\"android.permission.POST_NOTIFICATIONS\" />" + nl + nl + m.substring(app.range.first)
    }
    // Studio's launcher activity (the empty MainActivity): the splash is the launcher now
    m = m.replace(Regex("""[ \t]*<activity\s+[^>]*android:name\s*=\s*"\.MainActivity"[^>]*?(/>|>[\s\S]*?</activity>)[ \t]*\r?\n"""), "")
    if ("feature.splash.SplashActivity" !in m) {
        val close = m.lastIndexOf("</application>").takeIf { it >= 0 } ?: throw CliError("No </application> in the app manifest.")
        val lineStart = m.lastIndexOf('\n', close - 1) + 1
        m = m.substring(0, lineStart) + appActivities(nl, main) + m.substring(lineStart)
    }
    return m
}

/** `<application>` with [attr] = [value]: replaced when it is there, added when not. */
internal fun setApplicationAttr(manifest: String, attr: String, value: String): String =
    if (applicationAttr(manifest, attr) == null) addApplicationAttr(manifest, attr, value) ?: manifest
    else manifest.replace(Regex("""(<application\b[^>]*?${Regex.escape(attr)}\s*=\s*")[^"]*(")"""), "$1$value$2")

/** [existing] strings.xml with the `<string>` lines of [lines] it lacks (a new file when null). */
internal fun mergeStrings(existing: String?, lines: String): String {
    val nl = if (existing != null && "\r\n" in existing) "\r\n" else "\n"
    val base = existing ?: "<?xml version=\"1.0\" encoding=\"utf-8\"?>$nl<resources>$nl</resources>$nl"
    val have = Regex("""<string\s+name="([\w.]+)"""").findAll(base).map { it.groupValues[1] }.toSet()
    val add = lines.lines().filter { it.isNotBlank() }
        .filter { l -> Regex("""name="([\w.]+)"""").find(l)?.groupValues?.get(1)?.let { it !in have } ?: false }
    if (add.isEmpty()) return base
    val close = base.lastIndexOf("</resources>").takeIf { it >= 0 } ?: return base
    val lineStart = base.lastIndexOf('\n', close - 1) + 1
    val before = base.substring(0, lineStart).let { if (lineStart == 0 && close > 0) base.substring(0, close).trimEnd() + nl else it }
    return before + add.joinToString("") { it + nl } + base.substring(close)
}

/** True when [src] is Android Studio's own empty MainActivity (nothing added to it): safe to replace. */
internal fun isStudioMainActivity(src: String): Boolean {
    val body = src.replace(Regex("""(?m)^\s*(package|import)\s.*$"""), "").replace(Regex("""\s+"""), " ")
    return "class MainActivity" in body && Regex("""setContentView\(R\.layout\.activity_main\)""").containsMatchIn(body) &&
        Regex("""\bfun\s+(?!onCreate\b)\w+""").find(body) == null && body.length < 900
}

/**
 * True when [themes] is Studio's own res/values(-night)/themes.xml: Base.Theme.X / Theme.X on Material with nothing
 * set but comments. Safe to replace with the splash styles (the app theme lives in :core:foundation:theme).
 */
internal fun isStudioThemes(themes: String): Boolean {
    val body = themes.replace(Regex("""<!--[\s\S]*?-->"""), "")
    val styles = Regex("""<style\s+name="([^"]+)"""").findAll(body).map { it.groupValues[1] }.toList()
    return "<item" !in body && styles.isNotEmpty() && styles.size <= 2 && styles.all { it.startsWith("Theme.") || it.startsWith("Base.Theme.") }
}

/** True when [rules] is Studio's own backup_rules.xml / data_extraction_rules.xml: no rule outside its comments. */
internal fun isStudioBackupRules(rules: String): Boolean =
    !Regex("""<(include|exclude)\b""").containsMatchIn(rules.replace(Regex("""<!--[\s\S]*?-->"""), ""))

/** True when [layout] is Studio's own activity_main.xml (a "Hello World!" text, nothing else). */
internal fun isStudioMainLayout(layout: String): Boolean =
    "Hello World!" in layout && Regex("""<(TextView|androidx\.constraintlayout\.widget\.ConstraintLayout|LinearLayout|FrameLayout)\b""").findAll(layout).count() <= 2

internal class AppScreensPlan(
    val created: LinkedHashMap<String, String>,
    val changed: LinkedHashMap<String, String>,
    /** Files that go: Studio's MainActivity (the screens replace it). */
    val deleted: MutableList<String>,
    /** Files of the app that are not Studio's template but get replaced (asked first). */
    val replacing: MutableList<String>,
    /** Files the app already has, kept as they are. */
    val kept: MutableList<String>,
    val notes: MutableList<String>,
)

/** The app part of make:app (the core modules are already there): its files, manifest, build file and strings. */
internal fun planAppScreens(p: Project, latest: (String) -> String? = ::fetchLatestVersion, multi: Boolean = false): AppScreensPlan {
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val buildFile = app.buildFile ?: throw CliError("${app.name} has no build file.")
    val build0 = buildFile.readText()
    val namespace = Gradle.namespace(build0) ?: p.packageName ?: throw CliError("No namespace in ${p.rel(buildFile)}.")
    val manifestFile = File(app.dir, "src/main/AndroidManifest.xml").takeIf { it.isFile } ?: throw CliError("No AndroidManifest.xml in ${app.name}.")
    val manifest = manifestFile.readText()
    val created = linkedMapOf<String, String>()
    val changed = linkedMapOf<String, String>()
    val deleted = mutableListOf<String>()
    val replacing = mutableListOf<String>()
    val kept = mutableListOf<String>()
    val notes = mutableListOf<String>()
    val dir = p.rel(app.dir)
    val javaRoot = listOf("src/main/java", "src/main/kotlin").map { File(app.dir, it) }.firstOrNull { it.isDirectory }?.let { p.rel(it) } ?: "$dir/src/main/java"
    fun fill(text: String) = fillCore(text, namespace, namespace)

    for (f in coreFiles("app")) {
        // multi-module: Main and its res go to :feature:main, R and bindings from its namespace
        if (multi && f.path in MAIN_FILES) {
            val path = if (f.kind == "src") "feature/main/src/main/java/${namespace.replace('.', '/')}/${f.path}" else f.target("feature/main", "")
            created[path] = fillCore(coreStub("app", f), namespace, "$namespace.feature.main")
            // Studio's Hello World layout in the app: Main's is in :feature:main now
            if (f.path == "layout/activity_main.xml") File(p.root, f.target(dir, "")).takeIf { it.isFile }?.let { old ->
                deleted += p.rel(old)
                if (!isStudioMainLayout(old.readText())) replacing += p.rel(old)
            }
            continue
        }
        val pkgPath = namespace.replace('.', '/')
        val path = when (f.kind) {
            "src" -> "$javaRoot/$pkgPath/${f.path}"
            "test" -> "${javaRoot.replace("src/main/", "src/test/")}/$pkgPath/${f.path}"
            else -> f.target(dir, "")
        }
        val text = fill(coreStub("app", f))
        val target = File(p.root, path)
        when {
            !target.exists() -> created[path] = text
            target.readText().replace("\r\n", "\n") == text -> kept += path
            // Studio's own activity_main.xml (Hello World): the main screen's layout replaces it
            f.path == "layout/activity_main.xml" -> { if (!isStudioMainLayout(target.readText())) replacing += path; changed[path] = text }
            // Studio's Theme.X: the app theme is :core:foundation:theme's AppTheme now, this file keeps the splash style
            f.path == "values/themes.xml" || f.path == "values-night/themes.xml" -> { if (!isStudioThemes(target.readText())) replacing += path; changed[path] = text }
            // Studio's backup rules (only commented samples): ours exclude everything, so a reinstall starts clean
            f.path == "xml/backup_rules.xml" || f.path == "xml/data_extraction_rules.xml" -> { if (!isStudioBackupRules(target.readText())) replacing += path; changed[path] = text }
            // a language list the app already has (make:lang): its own, kept
            else -> kept += path
        }
    }
    // Studio's MainActivity: the screens replace it (feature/main/MainActivity)
    val oldMain = listOf("kt", "java").map { File(app.dir, "${javaRoot.removePrefix("$dir/")}/${namespace.replace('.', '/')}/MainActivity.$it") }.firstOrNull { it.isFile }
    if (oldMain != null) {
        deleted += p.rel(oldMain)
        if (!isStudioMainActivity(oldMain.readText())) replacing += p.rel(oldMain)
    }

    // strings: the screens' texts in English and the 11 languages of the language list, merged into strings.xml
    for (lang in listOf("values") + AppLanguageCodes.map { "values-$it" }) {
        val lines = templateText("app/strings/$lang.xml")
        val path = "$dir/src/main/res/$lang/strings.xml"
        val file = File(p.root, path)
        var merged = mergeStrings(file.takeIf { it.isFile }?.readText(), lines)
        // the app's name stays the same in every language (lint: MissingTranslation in the 11 new folders)
        if (lang == "values") merged = merged.replace("<string name=\"app_name\">", "<string name=\"app_name\" translatable=\"false\">")
        if (!file.isFile) created[path] = merged else if (merged != file.readText()) changed[path] = merged
        // multi-module: :feature:main's menu text, its own copy
        if (multi) {
            val main = lines.lines().filter { l -> MAIN_STRINGS.any { "name=\"$it\"" in l } }.joinToString("\n")
            created["feature/main/src/main/res/$lang/strings.xml"] = mergeStrings(null, main)
        }
    }

    // manifest and build file
    changed[p.rel(manifestFile)] = wireAppManifest(manifest, main = !multi)
    val kts = buildFile.name.endsWith(".kts")
    val tomlFile = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }
    var build = addViewBinding(build0, kts)
    val bootstrap = ModuleKind.BOOTSTRAP.pathIn(p) ?: ModuleKind.BOOTSTRAP.defaultPath
    val (b, toml) = addLibraries(build, tomlFile?.readText(), kts, APP_LIBS, latest)
    build = b
    if (!Regex("""project\(\s*["']${Regex.escape(bootstrap)}["']\s*\)""").containsMatchIn(build)) {
        build = addDependencyLine(build, "implementation(project(${if (kts) "\"$bootstrap\"" else "'$bootstrap'"}))")
    }
    // the screens' tests run on :core:platform:testing
    testingPath(p)?.let { testing ->
        if (!Regex("""project\(\s*["']${Regex.escape(testing)}["']\s*\)""").containsMatchIn(build)) {
            build = addTestLine(build, "testImplementation(project(${if (kts) "\"$testing\"" else "'$testing'"}))")
        }
        build = addTestOptions(build, kts, resources = multi)
    }
    if (build != build0) changed[p.rel(buildFile)] = build
    // the Kotlin the newest Firebase libraries need, declared at the root (Studio's template has AGP's own, older one)
    val rootBuildFile = listOf("build.gradle.kts", "build.gradle").map { File(p.root, it) }.firstOrNull { it.isFile }
    var catalog = toml
    rootBuildFile?.let { f ->
        val (root, t, note) = raiseKotlin(f.readText(), catalog, f.name.endsWith(".kts"))
        if (root != f.readText()) changed[p.rel(f)] = root
        catalog = t
        note?.let { notes += it }
    }
    if (tomlFile != null && catalog != null && catalog != tomlFile.readText()) changed[p.rel(tomlFile)] = catalog!!
    return AppScreensPlan(created, changed, deleted, replacing, kept, notes)
}

/**
 * The Kotlin make:app sets, tested with AGP 9.5 and Firebase BOM 35.x: the newest Firebase libraries carry Kotlin 2.4
 * metadata, which the compiler AGP brings (2.2) can't read. Raise it when it's older, never lower it.
 */
internal const val KOTLIN_VERSION = "2.5.0"
private const val KOTLIN_PLUGIN = "org.jetbrains.kotlin.android"

/**
 * [rootBuild] and [toml] with the Kotlin Gradle plugin at [KOTLIN_VERSION] or newer: declared `apply false` at the
 * root when the project has none (AGP's built-in Kotlin then uses it), or its version raised where it's written.
 * (root build, catalog, a note when something changed).
 */
internal fun raiseKotlin(rootBuild: String, toml: String?, kts: Boolean): Triple<String, String?, String?> {
    val current = pluginVersion(toml, rootBuild, KOTLIN_PLUGIN)
    if (current != null && compareVersions(current, KOTLIN_VERSION) >= 0) return Triple(rootBuild, toml, null)
    val note = "Kotlin ${current?.let { "$it -> " } ?: ""}$KOTLIN_VERSION (the Firebase libraries need it)."
    if (current != null) {
        // raised where it's written: the catalog's version (or its version.ref), else the root build's
        val key = toml?.let { pluginKey(it, KOTLIN_PLUGIN) }
        if (toml != null && key != null) {
            val line = tomlEntries(toml, "plugins").getValue(key)
            val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line)?.groupValues?.get(1)
            val raised = if (ref != null) {
                toml.replace(Regex("""(?m)^(\s*${Regex.escape(ref)}\s*=\s*")[^"]+(")"""), "$1$KOTLIN_VERSION$2")
            } else {
                toml.replace(line, line.replace(Regex("""(\bversion\s*=\s*")[^"]+(")"""), "$1$KOTLIN_VERSION$2"))
            }
            return Triple(rootBuild, raised, note)
        }
        val raised = rootBuild.replace(
            Regex("""(id\s*\(?\s*["']${Regex.escape(KOTLIN_PLUGIN)}["']\s*\)?\s*version\s*["'])[^"']+(["'])"""),
            "$1$KOTLIN_VERSION$2",
        )
        return Triple(raised, toml, note)
    }
    if (toml != null && Regex("""alias\(libs\.plugins\.""").containsMatchIn(rootBuild)) {
        val versionKey = if (tomlEntries(toml, "versions").containsKey("kotlin")) "kotlinAndroid" else "kotlin"
        var t = addTomlEntry(toml, "versions", "$versionKey = \"$KOTLIN_VERSION\"")
        val pluginKey = if (tomlEntries(t, "plugins").containsKey("kotlin-android")) "jetbrains-kotlin-android" else "kotlin-android"
        t = addTomlEntry(t, "plugins", "$pluginKey = { id = \"$KOTLIN_PLUGIN\", version.ref = \"$versionKey\" }")
        return Triple(addToPluginsBlock(rootBuild, "alias(libs.plugins.${catalogAccessor(pluginKey)}) apply false"), t, note)
    }
    val line = if (kts) "id(\"$KOTLIN_PLUGIN\") version \"$KOTLIN_VERSION\" apply false" else "id '$KOTLIN_PLUGIN' version '$KOTLIN_VERSION' apply false"
    return Triple(addToPluginsBlock(rootBuild, line), toml, note)
}

/** The language list's codes besides English (AppLanguage.kt), each with its strings. */
private val AppLanguageCodes = listOf("ar", "bn", "de", "es", "fr", "hi", "ja", "pt", "ru", "ur", "zh")

internal fun applyAppScreens(p: Project, plan: AppScreensPlan) {
    for ((path, text) in plan.created) File(p.root, path).apply { parentFile.mkdirs(); writeText(text) }
    for ((path, text) in plan.changed) File(p.root, path).writeText(text)
    for (path in plan.deleted) File(p.root, path).delete()
}

/** What make:app refuses: a project that already has any of the core modules, or no app module. */
internal fun checkFreshProject(p: Project) {
    p.appModule ?: throw CliError("No app module (com.android.application) found. Run make:app in a new Android Studio project.")
    findFirebaseModule(p)?.let { throw CliError("${it.name} is already here: make:app is for a fresh project. Here, artisan make:firebase and make:ads bring the modules up to date.") }
    for (k in CORE_ORDER) {
        if (k.existsIn(p)) throw CliError("${k.pathIn(p) ?: k.defaultPath} is already here: make:app is for a fresh project.")
    }
}

/**
 * The first half of make:app: the app's SDK levels (the modules copy them), then the 8 core modules in [CORE_ORDER],
 * each planned on the project as the one before left it, the theme's palette from [seed], and the settings includes
 * grouped by layer. Not wired anywhere: the app reaches them through bootstrap.
 */
internal fun writeCoreModules(
    root: File, latest: (String) -> String? = ::fetchLatestVersion, seed: ThemeSeed = THEME_PRESETS.first(),
): List<AnalyticsModulePlan> {
    Project.find(root)?.appModule?.buildFile?.let { f ->
        val text = f.readText()
        val leveled = setSdkLevels(text, f.name.endsWith(".kts"))
        if (leveled != text) f.writeText(leveled)
    }
    Project.find(root)?.let { raiseLibraries(it, latest) }
    val plans = CORE_ORDER.map { kind ->
        val p = Project.find(root) ?: throw CliError("No Android project in $root.")
        planAnalyticsModule(p, kind.defaultPath, latest, kind, wire = false).also { plan ->
            if (kind == ModuleKind.THEME) plan.created.keys.firstOrNull { it.endsWith("/values/app_colors.xml") }?.let { plan.created[it] = appColorsXml(seed) }
            applyAnalyticsModule(p, plan)
        }
    }
    Project.find(root)?.settingsFile?.let { f ->
        val text = f.readText()
        val grouped = groupCoreIncludes(text, f.name.endsWith(".kts"))
        if (grouped != text) f.writeText(grouped)
    }
    return plans
}

/**
 * The libraries Studio's template brought (core-ktx, appcompat, material...) raised to the latest, in the catalog and the
 * app's build file, so the modules start on today's versions. Never lowered; offline nothing changes.
 */
internal fun raiseLibraries(p: Project, latest: (String) -> String?) {
    val files = listOfNotNull(File(p.root, "gradle/libs.versions.toml"), p.appModule?.buildFile).filter { it.isFile }
    for (lib in CORE_FALLBACKS.keys) for (f in files) {
        val text = f.readText()
        val current = pinnedVersion(text, lib) ?: continue
        val version = latest(mavenMetadata(lib)) ?: continue
        if (compareVersions(version, current) <= 0) continue
        f.writeText(if (f.name.endsWith(".toml")) bumpCatalogVersion(text, lib, version).first else text.replace("$lib:$current", "$lib:$version"))
    }
}

/**
 * [settings] with every `include(":core:...")` of the core modules gathered in one block by layer, each layer under a
 * comment line, where the first of them was. Other includes stay where they are.
 */
internal fun groupCoreIncludes(settings: String, kts: Boolean): String {
    val nl = if ("\r\n" in settings) "\r\n" else "\n"
    val paths = CORE_ORDER.map { it.defaultPath }
    val line = Regex("""(?m)^[ \t]*include\s*\(?\s*["'](:core:[\w:]+|:config)["']\s*\)?[ \t]*\r?\n""")
    val found = line.findAll(settings).filter { it.groupValues[1] in paths }.toList()
    if (found.size < paths.size) return settings
    var out = settings
    found.reversed().forEach { out = out.removeRange(it.range) }
    fun inc(path: String) = if (kts) "include(\"$path\")" else "include '$path'"
    val block = listOf(
        "",
        "// the switches: every setting of the app, one file per concern (config/app.kt, ads.kt...). Every module reads it",
        inc(ModuleKind.CONFIG.defaultPath),
        "",
        "// core, by layer. A module depends only on its own group or the ones below it: platform → integration → foundation.",
        "",
        "// foundation: what everything stands on (pure helpers, saved state, the theme, the animations, HTTP)",
        inc(ModuleKind.COMMON.defaultPath), inc(ModuleKind.PREFS.defaultPath), inc(ModuleKind.THEME.defaultPath), inc(ModuleKind.ANIM.defaultPath),
        inc(ModuleKind.NETWORK.defaultPath),
        "",
        "// integration: one third-party SDK each, wrapped",
        inc(ModuleKind.FIREBASE.defaultPath), inc(ModuleKind.ADS.defaultPath), inc(ModuleKind.PLAYSTORE.defaultPath),
        "",
        "// platform: what the app and feature modules plug into (screen bases, screen behaviours, the one-chain setup)",
        inc(ModuleKind.BASE.defaultPath), inc(ModuleKind.PIPELINE.defaultPath), inc(ModuleKind.BOOTSTRAP.defaultPath),
        "// only for tests: ScreenRule",
        inc(ModuleKind.TESTING.defaultPath),
    ).joinToString(nl) + nl
    if (block.trimStart('\r', '\n') in settings) return settings // grouped already
    val at = found.first().range.first
    return out.substring(0, at).trimEnd('\r', '\n') + nl + block + out.substring(at).trimStart('\r', '\n').let { if (it.isEmpty()) "" else nl + it }
}

/** The version [lib] is pinned at in [text] (catalog `module = "g:n", version = "x"` / `version.ref`, or `g:n:x`). */
internal fun pinnedVersion(text: String, lib: String): String? {
    Regex("""["']${Regex.escape(lib)}:([^"'@]+)["']""").find(text)?.let { return it.groupValues[1] }
    val key = libraryKey(text, lib) ?: return null
    val line = tomlEntries(text, "libraries")[key] ?: return null
    Regex("""\bversion\s*=\s*"([^"]+)"""").find(line)?.let { return it.groupValues[1] }
    val ref = Regex("""\bversion\.ref\s*=\s*"([^"]+)"""").find(line)?.groupValues?.get(1) ?: return null
    return Regex("""(?m)^\s*${Regex.escape(ref)}\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
}

/**
 * Runs the app's AAR metadata check (every dependency against compileSdk). When a library needs a newer compileSdk,
 * steps it down (same major first) to the newest version that fits, in the catalog or the build file that pins it.
 * True when everything fits.
 */
private fun fitCompileSdk(p: Project, plans: List<AnalyticsModulePlan>): Boolean {
    val app = p.appModule ?: return true
    val libs = (plans.flatMap { it.pinned.keys } + APP_LIBS.map { it.first } + CORE_FALLBACKS.keys).distinct()
    val files = (listOf(File(p.root, "gradle/libs.versions.toml")) + p.modules.mapNotNull { it.buildFile }).filter { it.isFile }
    val tried = mutableMapOf<String, MutableList<String>>()
    repeat(10) {
        Ui.say("  gradlew ${app.name}:checkDebugAarMetadata (compileSdk $APP_COMPILE_SDK)...", Tone.DIM)
        val args = listOf(p.gradlew.absolutePath, "${app.name}:checkDebugAarMetadata", "-q")
        val r = Proc.run(*(if (Os.isWindows) listOf("cmd", "/c") + args else args).toTypedArray(), dir = p.root)
        if (r.ok) { Ui.say("  Every library fits compileSdk $APP_COMPILE_SDK: OK", Tone.OK); return true }
        val problem = aarMetadataProblem(r.out)
        val lib = problem?.let { (group, _) -> libs.firstOrNull { it.substringBefore(':') == group } }
        val file = lib?.let { l -> files.firstOrNull { pinnedVersion(it.readText(), l) != null } }
        if (problem == null || lib == null || file == null) {
            Ui.say(r.out.lines().filter { it.isNotBlank() && !it.startsWith("w:") }.takeLast(15).joinToString("\n"), Tone.BAD)
            return false
        }
        val from = pinnedVersion(file.readText(), lib)!!
        val versions = fetchBody(mavenMetadata(lib))?.let { stableVersions(it) } ?: emptyList()
        val next = minorStepDowns(from, versions).firstOrNull { it !in tried.getOrPut(lib) { mutableListOf() } && compareVersions(it, from) < 0 }
            ?: versions.filter { compareVersions(it, from) < 0 && it !in tried.getValue(lib) }.maxWithOrNull(Comparator(::compareVersions))
        if (next == null) {
            Ui.say("  $lib needs compileSdk ${problem.second}; no older version found.", Tone.BAD)
            return false
        }
        tried.getValue(lib) += next
        file.writeText(setLibVersion(file.readText(), file.name.endsWith(".toml"), lib, from, next))
        Ui.say("  $lib $from needs compileSdk ${problem.second}: using $next (${p.rel(file)})", Tone.WARN)
    }
    return false
}

internal fun registerAppSetup() {
    Registry.add(
        "make:app", "make:app [--color <name|#RRGGBB>] [--multi|--single] [--no-verify] [--no-test]",
        "A whole app on a fresh project: :config and 12 core modules by layer, a theme from one colour, Splash, Language, Main and Settings screens and the :ai workspace, wired",
    ) { makeApp(it); suggestPrompt("main \"what the first screen should show\"") }
}

/** One app module (today's make:app) or many: --multi / --single, else asked (Enter = one), else (no terminal) one. */
private fun pickModuleMode(ctx: Ctx): Boolean {
    if (ctx.has("--multi")) return true
    if (ctx.has("--single")) return false
    return askYesNo("Multi-module? (:app as the launcher, Main in :feature:main, shared :domain and :data)")
}

/** The primary colour: --color, else asked (12 presets or a hex), else (no terminal) the first preset. */
private fun pickThemeSeed(ctx: Ctx): ThemeSeed {
    ctx.option("--color")?.let { return themeSeed(it) }
    if (!Ui.canAsk) return THEME_PRESETS.first()
    val items = THEME_PRESETS.map { it.name to "${hexOf(it.primary)}, accent ${hexOf(it.accent)}" } + ("Custom" to "your own #RRGGBB")
    val i = Ui.pick("Primary colour (the theme in light and dark)", items)
    if (i < THEME_PRESETS.size) return THEME_PRESETS[i]
    return themeSeed(Ui.ask("Hex colour", "#D32F2F"))
}

private fun makeApp(ctx: Ctx) {
    val root = ctx.project.root
    checkFreshProject(ctx.project)
    // the app side is checked before anything is written (Application class)
    run {
        val p = ctx.project
        val manifest = p.appModule?.let { File(it.dir, "src/main/AndroidManifest.xml") }?.takeIf { it.isFile }?.readText()
            ?: throw CliError("No AndroidManifest.xml in the app module.")
        manifestAppName(manifest)?.takeIf { it != ".App" }?.let { throw CliError("The app already has an Application class ($it). make:app is for a fresh project; on this one use make:firebase and make:ads.") }
    }
    val seed = pickThemeSeed(ctx)
    val multi = pickModuleMode(ctx)
    // the :ai workspace's version folder, asked now so the rest runs without a question
    val aiVersion = if (File(root, "ai").exists() || ctx.project.modules.any { it.name == ":ai" }) null else askVersionFolder(ctx.project)
    Ui.say("Theme: ${seed.name} ${hexOf(seed.primary)} (accent ${hexOf(seed.accent)}), light and dark.", Tone.DIM)
    Ui.say("SDK levels: compileSdk $APP_COMPILE_SDK, targetSdk $APP_TARGET_SDK, minSdk $APP_MIN_SDK (the app and every core module).", Tone.DIM)
    Ui.say("Fetching the latest versions (Firebase, ads SDK, Play, AndroidX)...", Tone.DIM)
    val plans = writeCoreModules(root, seed = seed)
    val rows = plans.map { Row(listOf(it.module, "${it.created.size} files", it.pkg), colors = listOf(Tone.OK, null, Tone.DIM)) }
    val notes = plans.flatMap { it.notes }.toMutableList()
    var p = Project.find(root) ?: throw CliError("No Android project in $root.")
    val screens = planAppScreens(p, multi = multi)
    if (screens.replacing.isNotEmpty()) {
        Ui.say("These app files aren't Android Studio's empty template, and the screens replace them:", Tone.WARN)
        screens.replacing.forEach { Ui.say("  $it") }
        if (!Ui.confirm("Replace them?")) {
            // keep them: the rest is written, the old files stay for the person to merge
            screens.deleted.removeAll(screens.replacing)
            screens.replacing.forEach { screens.changed.remove(it) }
            notes += "Kept ${screens.replacing.joinToString(", ")}: merge them by hand (feature/main/, the AppTheme.Splash style)."
        }
    }
    applyAppScreens(p, screens)
    notes += screens.notes
    // multi-module: :feature:main's build, :domain, :data, the settings groups, the app's dependencies
    val modules = if (multi) planMultiModules(Project.find(root) ?: p).also { it.apply(); notes += it.notes; p = Project.find(root) ?: p } else null

    // the :ai workspace (artisan make:ai), when the project has none
    val aiFiles = aiVersion?.let { v ->
        val fresh = Project.find(root) ?: p
        scaffoldAi(fresh, v, firebaseEvents(fresh)).also { p = Project.find(root) ?: fresh }
    }
    // the app's R8 rules + the obfuscation dictionary (in the workspace's release/ folder when there is one)
    val releaseRules = (Project.find(root) ?: p).let { fresh -> fresh.appModule?.let { ensureReleaseRules(fresh, it) } }.orEmpty()
    // the workspace's skills for the core modules, and the modules' own events in event.md
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory || File(it, "event").isDirectory }?.let { ws ->
        val r = refreshAiTemplates(ws, listOf("skill/app_map.md", "skill/feature.md", "skill/bootstrap.md", "skill/wire_ad.md", "skill/ads.md", "skill/firebase_module.md", "skill/logging.md", "skill/theme.md", "skill/network.md", "skill/README.md"))
        (r.added + r.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in r.added) "added" else "updated"} (skills for agents)", Tone.DIM) }
        for (plan in plans.filter { it.pkg.endsWith(".firebase") || it.pkg.endsWith(".ads") }) documentModuleEvents(p, plan)
        plans.firstOrNull { it.pkg.endsWith(".ads") }?.created?.keys?.firstOrNull { it.endsWith("/$AD_PLACEMENTS") }?.let { documentPlacementEvents(p, File(p.root, it)) }
        documentScreenEvents(Project.find(p.root) ?: p)
        // the Play Store module's events and the screens'
        plans.firstOrNull { it.module == ModuleKind.PLAYSTORE.defaultPath }?.let { documentEvents(p, PLAYSTORE_EVENTS, it.created.keys) }
        documentEvents(p, APP_EVENTS, screens.created.keys)
    }
    // every agent knows from its first session that this is an artisan project, also when the build below fails.
    // The version goes first: the project-update skill is written for it.
    rememberVersion("make:app", root, null)
    val agentFiles = (Project.find(root) ?: p).let { fresh -> installSkills(fresh, skillsFor(fresh), SkillAgent.entries) }

    Ui.table("make:app: the core modules", listOf("Module", "Files", "Package"), rows)
    Ui.table(
        "make:app: the app", listOf("File", "What"),
        screens.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            screens.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) } +
            screens.deleted.map { Row(listOf(it, "removed (feature/main/MainActivity replaces it)"), colors = listOf(null, Tone.WARN)) } +
            screens.kept.map { Row(listOf(it, "yours, kept"), colors = listOf(Tone.DIM, Tone.DIM)) },
    )
    releaseRules.forEach { Ui.say("  $it", if ("R8 is off" in it) Tone.WARN else Tone.DIM) }
    if (aiFiles != null) Ui.say("Workspace: ai/ (${aiFiles.size} files, version folder $aiVersion), the :ai include. Agents start at ai/src/main/java/ai/README.md.", Tone.OK)
    (Project.find(root) ?: p).takeIf { casesDir(it) != null }?.let { fresh ->
        Ui.say("Edge cases: ${caseFiles(fresh).sumOf { it.cases.size }} in ${fresh.rel(casesDir(fresh)!!)}/, one file per area. Your agent reads the ones it needs: artisan list:cases", Tone.OK)
        if (missingKinds(fresh).isNotEmpty()) Ui.say("  They fit any app. Your kind of app may have its own (${missingKinds(fresh).joinToString(", ") { it.slug }}): artisan make:cases", Tone.DIM)
    }
    Ui.say("Agents: CLAUDE.md, AGENTS.md and ${agentFiles.count { it.first.name.startsWith("SKILL.md") || it.first.path.contains(".mdc") }} skill files (Claude Code, Codex, Cursor). They know this is an artisan project, and keep the plans themselves.", Tone.OK)
    if (modules != null) Ui.table(
        "make:app: the modules", listOf("File", "What"),
        modules.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            modules.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    Ui.say("Screens: Splash -> Language (first launch) -> Main <-> Settings (-> Language). No ad in Settings.", Tone.OK)
    if (multi) {
        Ui.say("Modules: :app is the launcher (Splash, Language, Settings), Main is :feature:main, shared logic in :domain and :data.", Tone.OK)
        Ui.say("Screens of other modules open by route: open(Routes.SETTINGS). A new feature: artisan make:feature <name>.", Tone.OK)
    }
    Ui.say("App.kt is one line, Bootstrap.inject(this): the start is in app/.../boot/, one file per concern (AppBoot.kt runs them). A new route, provider or SDK goes there.", Tone.OK)
    Ui.say("Theme: ${seed.name} ${hexOf(seed.primary)}. Layouts use ?attr/app* (appPrimary, appCard, appTextPrimary...); rebrand in core/foundation/theme/src/main/res/values/app_colors.xml.", Tone.OK)
    notes.distinct().forEach { Ui.say("  $it", Tone.WARN) }
    Ui.say("Still to do (once):", Tone.WARN)
    if (p.firebaseProjectId == null && notes.none { "google-services.json" in it }) Ui.say("  - google-services.json in ${p.appModule?.let { p.rel(it.dir) } ?: "app"}/ from the Firebase console, then run make:firebase once (it adds the Firebase plugins).")
    Ui.say("  - Before a release: AdsConfig.APP_ID_LIVE (config/ads.kt), each live = \"\" in AdsConstant, PRIVACY_POLICY and FEEDBACK_EMAIL (AdsConstant).")
    Ui.say("  - Sync Gradle in Android Studio.")
    Ui.say("  How it fits together: core/platform/bootstrap/README.md. A new ad slot: a line in AdPlacements.kt, one call in the screen.", Tone.DIM)

    if (!ctx.has("--no-verify") && p.gradlew.isFile) {
        Ui.head("Verify")
        // the newest Firebase may be built with a newer Kotlin than the project's: the BOM steps down until it builds
        plans.firstOrNull { it.module == ModuleKind.FIREBASE.defaultPath }?.let { fb ->
            verifyAnalyticsModule(p, fb) { fetchBody(MAVEN_FIREBASE_BOM)?.let { stableVersions(it) } ?: emptyList() }
                ?: throw CliError("${fb.module} didn't compile (see above).")
        }
        // every library must fit compileSdk 37: one that needs more steps down to the newest version that fits
        if (!fitCompileSdk(p, plans)) throw CliError("A library needs a newer compileSdk than $APP_COMPILE_SDK (see above).")
        val task = "${p.appModule?.name ?: ":app"}:assembleDebug"
        val cmd = if (Os.isWindows) listOf("cmd", "/c", p.gradlew.absolutePath, task, "-q") else listOf(p.gradlew.absolutePath, task, "-q")
        val code = Proc.stream(cmd, p.root)
        if (code != 0) throw CliError("gradlew $task failed (exit $code). Fix it, or rerun the build in Android Studio.")
        Ui.say("$task: OK", Tone.OK)
        if (!ctx.has("--no-test")) testNewApp(Project.find(root) ?: p)
    } else if (!p.gradlew.isFile) Ui.say("  No ${p.gradlew.name}: not verified. Sync Gradle and build once.", Tone.WARN)
}
