package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

// ---------- Wiring Analytics into the app's Application class ----------

/** The `<application ...>` opening tag, or null. */
internal fun applicationTag(manifest: String): MatchResult? = Regex("""<application\b[^>]*>""").find(manifest)

/** The manifest's `<application android:name>`, e.g. `.App`, or null. */
internal fun manifestAppName(manifest: String): String? =
    applicationTag(manifest)?.value?.let { Regex("""android:name\s*=\s*"([^"]+)"""").find(it)?.groupValues?.get(1) }

/** The app icon as an R reference (`@mipmap/ic_launcher` -> `R.mipmap.ic_launcher`), or null. */
internal fun manifestIconRef(manifest: String): String? =
    applicationTag(manifest)?.value?.let { Regex("""android:icon\s*=\s*"@(mipmap|drawable)/(\w+)"""").find(it) }
        ?.let { "R.${it.groupValues[1]}.${it.groupValues[2]}" }

/** Adds `android:name="[name]"` to `<application`, on its own line when the tag is written one attribute per line. */
internal fun addManifestAppName(manifest: String, name: String): String? = addApplicationAttr(manifest, "android:name", name)

/** The value of [attr] on `<application>`, or null. */
internal fun applicationAttr(manifest: String, attr: String): String? =
    applicationTag(manifest)?.value?.let { Regex("""${Regex.escape(attr)}\s*=\s*"([^"]*)"""").find(it)?.groupValues?.get(1) }

/** Adds `[attr]="[value]"` to `<application`, on its own line when the tag is written one attribute per line. */
internal fun addApplicationAttr(manifest: String, attr: String, value: String): String? {
    val tag = applicationTag(manifest) ?: return null
    val at = tag.range.first + "<application".length
    val multi = Regex("""^<application[ \t]*\r?\n([ \t]+)""").find(tag.value)
    val nl = if ("\r\n" in manifest) "\r\n" else "\n"
    val insert = if (multi != null) "$nl${multi.groupValues[1]}$attr=\"$value\"" else " $attr=\"$value\""
    return manifest.substring(0, at) + insert + manifest.substring(at)
}

/** The builder lines of the wired call, each with its default (the same values Analytics.kt falls back to). */
internal fun analyticsChain(icon: String?): List<String> = listOfNotNull(
    icon?.let { ".setIcon($it)" },
    ".setBubbleIconScaleType(ImageView.ScaleType.CENTER_CROP)",
    ".setBubbleBackgroundColor(Color.parseColor(\"#0D9379\"))",
    ".setBubbleBorderColor(Color.parseColor(\"#CCE6E1\"))",
    ".setBubbleBorderWidthDp(1.5f)",
    ".setBubbleCornerRadiusDp(-1f) // -1 = fully round",
)

/** `Analytics` + the chain + `.init(this)`, indented by [indent] (Java: `Analytics.INSTANCE`, and a `;`). */
internal fun analyticsCall(icon: String?, indent: String, java: Boolean, nl: String = "\n"): String {
    val head = if (java) "Analytics.INSTANCE" else "Analytics"
    return indent + head + (analyticsChain(icon) + ".init(this)${if (java) ";" else ""}").joinToString("") { "$nl$indent    $it" }
}

/** Where `Analytics(.INSTANCE)? .setX(...)... .init(` starts and its chain ends (the index of `.init`), or null. */
internal fun findAnalyticsInit(src: String): Pair<Int, Int>? {
    for (m in Regex("""\bAnalytics\b""").findAll(src)) {
        var i = m.range.last + 1
        while (true) {
            while (i < src.length && src[i].isWhitespace()) i++
            if (src.startsWith(".INSTANCE", i)) { i += ".INSTANCE".length; continue }
            if (src.startsWith("//", i)) { i = src.indexOf('\n', i).let { if (it < 0) src.length else it }; continue }
            if (Regex("""\.init\s*\(""").matchesAt(src, i)) return m.range.first to i
            val call = Regex("""\.set\w+\s*\(""").matchAt(src, i) ?: break
            var depth = 0
            var j = call.range.last
            while (j < src.length) {
                if (src[j] == '(') depth++ else if (src[j] == ')' && --depth == 0) break
                j++
            }
            i = j + 1
        }
    }
    return null
}

/** Adds the import lines [imports] the source doesn't have, after its last import (or its package line). */
internal fun addImports(src: String, imports: List<String>, java: Boolean): String {
    val end = if (java) ";" else ""
    val missing = imports.filter { imp -> !Regex("""(?m)^import\s+${Regex.escape(imp)}\s*;?\s*$""").containsMatchIn(src) }
    if (missing.isEmpty()) return src
    val nl = if ("\r\n" in src) "\r\n" else "\n"
    val lines = missing.joinToString("") { "import $it$end$nl" }
    val last = Regex("""(?m)^import\s+[^\r\n]+\r?\n""").findAll(src).lastOrNull()
    if (last != null) return src.substring(0, last.range.last + 1) + lines + src.substring(last.range.last + 1)
    val pkg = Regex("""(?m)^package\s+[^\r\n]+\r?\n""").find(src) ?: return lines + nl + src
    return src.substring(0, pkg.range.last + 1) + nl + lines + src.substring(pkg.range.last + 1)
}

/**
 * The Application source with Analytics wired into onCreate(): the builder with its defaults, then `.init(this)`.
 * An existing `Analytics.init(...)` without bubble settings gets the chain, keeping its arguments. Null when it's
 * already wired (a chain with setIcon / setBubble...) or the class can't be found in [src].
 */
internal fun wireAnalytics(src: String, cls: String, analyticsPkg: String, namespace: String, icon: String?, java: Boolean): String? {
    val nl = if ("\r\n" in src) "\r\n" else "\n"
    val filePkg = Regex("""(?m)^package\s+([\w.]+)""").find(src)?.groupValues?.get(1)
    val imports = listOfNotNull(
        "android.graphics.Color", "android.widget.ImageView",
        "$analyticsPkg.Analytics".takeIf { filePkg != analyticsPkg },
        "$namespace.R".takeIf { icon != null && filePkg != namespace && !Regex("""(?m)^import\s+[\w.]+\.R\s*;?\s*$""").containsMatchIn(src) },
    )
    findAnalyticsInit(src)?.let { (start, init) ->
        val chain = src.substring(start, init)
        if ("setIcon" in chain || "setBubble" in chain) return null
        val lineStart = src.lastIndexOf('\n', start) + 1
        val indent = src.substring(lineStart, start).takeWhile { it == ' ' || it == '\t' }
        val head = if (java) "Analytics.INSTANCE" else "Analytics"
        val rebuilt = head + analyticsChain(icon).joinToString("") { "$nl$indent    $it" } + "$nl$indent    "
        return addImports(src.substring(0, start) + rebuilt + src.substring(init), imports, java)
    }
    val onCreate = (if (java) Regex("""public\s+void\s+onCreate\s*\(\s*\)\s*\{""") else Regex("""override\s+fun\s+onCreate\s*\(\s*\)\s*(?::\s*Unit\s*)?\{""")).find(src)
    val out = if (onCreate != null) {
        val superCall = Regex("""super\.onCreate\(\)[ \t]*;?[^\r\n]*\r?\n""").find(src, onCreate.range.last)
        val lineStart = src.lastIndexOf('\n', onCreate.range.first) + 1
        val outer = src.substring(lineStart).takeWhile { it == ' ' || it == '\t' }
        if (superCall != null) {
            val sl = src.lastIndexOf('\n', superCall.range.first) + 1
            val indent = src.substring(sl).takeWhile { it == ' ' || it == '\t' }
            src.substring(0, superCall.range.last + 1) + analyticsCall(icon, indent, java, nl) + nl + src.substring(superCall.range.last + 1)
        } else {
            val after = src.indexOf('\n', onCreate.range.last).let { if (it < 0) src.length else it + 1 }
            src.substring(0, after) + analyticsCall(icon, "$outer    ", java, nl) + nl + src.substring(after)
        }
    } else {
        val decl = Regex("""class\s+${Regex.escape(cls)}\b[^{\r\n]*""").find(src) ?: return null
        val method = if (java) {
            "$nl    @Override$nl    public void onCreate() {$nl        super.onCreate();$nl${analyticsCall(icon, "        ", true, nl)}$nl    }$nl"
        } else {
            "$nl    override fun onCreate() {$nl        super.onCreate()$nl${analyticsCall(icon, "        ", false, nl)}$nl    }$nl"
        }
        var i = decl.range.last + 1
        while (i < src.length && (src[i] == ' ' || src[i] == '\t')) i++
        if (i < src.length && src[i] == '{') src.substring(0, i + 1) + method + src.substring(i + 1).removePrefix(nl)
        else src.substring(0, decl.range.last + 1).trimEnd() + " {" + method + "}" + src.substring(decl.range.last + 1)
    }
    return addImports(out, imports, java)
}

/** A new App.kt (the app had no Application class) that wires Analytics. */
internal fun newAppSource(pkg: String, cls: String, analyticsPkg: String, icon: String?): String =
    "package $pkg\n\n" + listOfNotNull("android.app.Application", "android.graphics.Color", "android.widget.ImageView", "$analyticsPkg.Analytics".takeIf { analyticsPkg != pkg })
        .joinToString("") { "import $it\n" } +
        "\nclass $cls : Application() {\n    override fun onCreate() {\n        super.onCreate()\n${analyticsCall(icon, "        ", false)}\n    }\n}\n"

internal class AppWiring(
    val created: Map<String, String> = emptyMap(),
    val changed: Map<String, String> = emptyMap(),
    /** What was wired (for the summary), or why nothing changed. */
    val done: String? = null,
    /** What the person still has to do by hand, when it couldn't be wired. */
    val todo: String? = null,
)

/**
 * Wires Analytics into the app's Application.onCreate(): the class the manifest names, or a new App.kt registered
 * in the manifest. [pending] holds files already changed in this run (project-relative path -> text).
 */
internal fun planAppWiring(p: Project, analyticsPkg: String, pending: Map<String, String> = emptyMap()): AppWiring {
    val manual = "In Application.onCreate():  Analytics.setIcon(R.mipmap.ic_launcher).init(this)   (import $analyticsPkg.Analytics)"
    val app = p.appModule ?: return AppWiring(todo = manual)
    val manifestFile = File(app.dir, "src/main/AndroidManifest.xml").takeIf { it.isFile } ?: return AppWiring(todo = manual)
    val manifestPath = p.rel(manifestFile)
    val manifest = pending[manifestPath] ?: manifestFile.readText()
    val ns = Gradle.namespace(app.buildFile?.readText() ?: "") ?: p.packageName ?: return AppWiring(todo = manual)
    val icon = manifestIconRef(manifest)
    val roots = listOf("src/main/java", "src/main/kotlin").map { File(app.dir, it) }
    val name = manifestAppName(manifest)
    if (name != null) {
        val fq = when {
            name.startsWith(".") -> ns + name
            '.' !in name -> "$ns.$name"
            else -> name
        }
        val cls = fq.substringAfterLast('.')
        val file = roots.flatMap { r -> listOf("kt", "java").map { File(r, fq.replace('.', '/') + ".$it") } }.firstOrNull { it.isFile }
            ?: sourceFiles(app, listOf(Regex("""^${Regex.escape(cls)}\.(kt|java)$"""))).firstOrNull()
            ?: return AppWiring(todo = "$name (the manifest's Application) not found. $manual")
        val path = p.rel(file)
        val src = pending[path] ?: file.readText()
        val java = file.name.endsWith(".java")
        // a make:app project: Bootstrap.init starts Analytics, a second init would run it twice
        if (Regex("""\bBootstrap\b[\s\S]*?\.(init|inject)\(""").containsMatchIn(src)) return AppWiring(done = "$path: Analytics starts in Bootstrap (left as is)")
        val wired = wireAnalytics(src, cls, analyticsPkg, ns, icon, java)
            ?: return if (findAnalyticsInit(src) != null) AppWiring(done = "$path: Analytics is already set up (left as is)")
            else AppWiring(todo = "Couldn't find class $cls in $path. $manual")
        return AppWiring(changed = mapOf(path to wired), done = "$path: Analytics builder + init(this) in onCreate()")
    }
    // no Application class: App.kt in the app's package, named in the manifest
    val root = roots.firstOrNull { it.isDirectory } ?: roots.first()
    val dir = File(root, ns.replace('.', '/'))
    val cls = listOf("App", "MainApp", "ArtisanApp").first { c -> !File(dir, "$c.kt").exists() && !File(dir, "$c.java").exists() }
    val newManifest = addManifestAppName(manifest, ".$cls") ?: return AppWiring(todo = "No <application> in $manifestPath. $manual")
    val path = p.rel(File(dir, "$cls.kt"))
    return AppWiring(
        created = mapOf(path to newAppSource(ns, cls, analyticsPkg, icon)),
        changed = mapOf(manifestPath to newManifest),
        done = "$path: new Application class with Analytics, android:name=\".$cls\" in $manifestPath",
    )
}

// ---------- make:firebase on a project that has the module: bring it up to this artisan ----------

/** Settings people edit: never replaced by an update. */
internal val FIREBASE_SETTINGS: Set<String> get() = ModuleKind.FIREBASE.owned

/** The parts of Analytics.kt the update patches in, from the template (one source of truth). */
internal class AnalyticsParts(
    /** The whole builder region, from `// region 🎨 Builder` to its `// endregion` and the blank line after it. */
    val builder: String,
    /** The event box statement, from `OGEventBoxLog.setBubbleStyle {` to `.install(app)`, whole lines. */
    val setup: String,
    /** The builder fields and methods added with Event Box 1.5.0 (clock, start state). */
    val newFields: String,
    val newMethods: String,
    /** `eventBoxAvailability()`, with its KDoc. */
    val availability: String,
)

/** Where the template's builder region starts, and the region after it (init). */
private const val BUILDER_REGION = "    // region 🎨 Builder"
private const val INIT_REGION = "    // region 🚀 Init"

/** Where a module's Analytics.kt ends its builder: an older one's divider, or today's init region. */
private fun builderEnd(s: String): Int? =
    s.indexOf("    // ---------- End of builder").takeIf { it >= 0 }
        ?: s.indexOf(INIT_REGION).takeIf { it >= 0 }?.let { s.lastIndexOf("    // endregion", it).takeIf { e -> e >= 0 } }

private fun between(t: String, from: String, to: String): String? {
    val a = t.indexOf(from).takeIf { it >= 0 } ?: return null
    val b = t.indexOf(to, a).takeIf { it >= 0 } ?: return null
    return t.substring(a, b)
}

internal fun analyticsTemplateParts(template: String): AnalyticsParts? {
    val builder = between(template, BUILDER_REGION, INIT_REGION) ?: return null
    val style = template.indexOf("OGEventBoxLog.setBubbleStyle {").takeIf { it >= 0 } ?: return null
    val s = template.lastIndexOf('\n', style) + 1
    val install = template.indexOf(".install(app)\n", s).takeIf { it >= 0 } ?: return null
    val setup = template.substring(s, install + ".install(app)\n".length)
    val fields = between(template, "    @Volatile\n    private var deltaTimeButton", "    @Volatile\n    private var holders") ?: return null
    val methods = between(template, "    /** The clock button", "    /** The objects with") ?: return null
    val availability = (between(template, "    /** AppConfig.EVENT_BOX turns", "    /** Ties events") ?: between(template, "    /** ENABLE_EVENT_BOX turns", "    /** Ties events"))
        ?.let { it.substring(0, it.indexOf("NEVER\n") + "NEVER\n".length) } ?: return null
    return AnalyticsParts(builder, setup, fields, methods, availability)
}

/** The event box statement of an Analytics.kt from before Event Box 1.5.0: `OGEventBoxLog.setDebugModeEnabled(...)` to `.install(app)`. */
private val OLD_EVENT_BOX_SETUP = Regex("""(?m)^[ \t]*OGEventBoxLog\.setDebugModeEnabled\((?:DebugConfig|AppSwitches)\.ENABLE_EVENT_BOX\)[\s\S]*?\.install\(app\)[^\n]*\n""")

/**
 * An Analytics.kt (made with the builder) moved to Event Box 1.5.0: the event box statement becomes the template's
 * (setBubbleStyle, setAvailability, clock and start state), ensureEventBox uses setAvailability, and the builder gets
 * setDeltaTime / setStartState. Everything else is kept. Null when it's already moved or its shape is too different.
 */
internal fun migrateEventBoxSetup(src: String, template: String): String? {
    val parts = analyticsTemplateParts(template) ?: return null
    val nl = if ("\r\n" in src) "\r\n" else "\n"
    var s = src.replace("\r\n", "\n")
    if ("fun setIcon(" !in s) return null
    val old = OLD_EVENT_BOX_SETUP.find(s) ?: return null
    s = s.replaceRange(old.range, parts.setup)
    s = s.replace("OGEventBoxLog.setDebugModeEnabled(true)", "OGEventBoxLog.setAvailability(OGEventBoxAvailability.DEBUG_AND_RELEASE)")
    if ("private var deltaTimeButton" !in s) {
        val at = s.indexOf("    @Volatile\n    private var holders").takeIf { it >= 0 } ?: builderEnd(s) ?: return null
        s = s.substring(0, at) + parts.newFields + s.substring(at)
    }
    if ("fun setDeltaTime(" !in s) {
        val at = s.indexOf("    /** The objects with").takeIf { it >= 0 } ?: builderEnd(s) ?: return null
        s = s.substring(0, at) + parts.newMethods + s.substring(at)
    }
    if ("fun eventBoxAvailability(" !in s) {
        // where the template has it (after ensureEventBox), else the last member of the object
        val at = s.indexOf("    /** Ties events").takeIf { it >= 0 }
        s = if (at != null) s.substring(0, at) + parts.availability + "\n" + s.substring(at) else {
            val close = s.trimEnd().lastIndexOf('}').takeIf { it > 0 } ?: return null
            s.substring(0, close).trimEnd('\n') + "\n\n" + parts.availability + s.substring(close)
        }
    }
    val imp = "import com.ogmediaapps.eventbox.model.OGEventBoxAvailability\n"
    val logImport = "import com.ogmediaapps.eventbox.OGEventBoxLog\n"
    s = if (imp !in s && logImport in s) s.replaceFirst(logImport, logImport + imp)
    else addImports(s, listOf("com.ogmediaapps.eventbox.model.OGEventBoxAvailability"), java = false)
    // the setup the template brings calls setShakeEnabled (Event Box 1.6.0), with the ShakeSensitivity enum in the fields
    if ("ShakeSensitivity" in s) s = addImports(s, listOf("com.ogmediaapps.eventbox.model.OGEventBoxShakeSensitivity"), java = false)
    return withConfigImports(s).replace("\n", nl)
}

/**
 * [src] (a Firebase module file) reading the config objects: its AppSwitches uses rewritten, and an import for each
 * config object it uses (the parts patched in from the template read AppConfig, EventsConfig ...).
 */
internal fun withConfigImports(src: String): String {
    val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(src)?.groupValues?.get(1) ?: return src
    val cfg = pkg.substringBefore(".firebase") + ".config"
    var s = rewriteSwitchRefs(src, cfg) ?: src
    val code = s.lines().filter { val t = it.trimStart(); !t.startsWith("//") && !t.startsWith("*") && !t.startsWith("/**") && !t.startsWith("import ") }.joinToString("\n")
    val used = CONFIG_FILES.map { it.second }.filter { Regex("""\b$it\.""").containsMatchIn(code) }
    if (used.isNotEmpty()) s = addImports(s, used.map { "$cfg.$it" }, java = false)
    return s
}

/**
 * An older Analytics.kt (made before the builder) with the builder added: setIcon, the bubble style, setRemoteHolders,
 * then moved to Event Box 1.5.0 ([migrateEventBoxSetup]). Keeps everything else as it is. Null when it already has
 * the builder or its shape is too different to patch.
 */
internal fun upgradeAnalyticsSource(old: String, template: String): String? {
    if ("fun setIcon(" in old) return null
    val builder = analyticsTemplateParts(template)?.builder ?: return null
    val nl = if ("\r\n" in old) "\r\n" else "\n"
    var s = old.replace("\r\n", "\n")
    val sig = Regex("""fun init\(app: Application, vararg remoteHolders: Any(?: = arrayOf\(AdsConstant\))?\)""")
    val initAt = sig.find(s)?.range?.first ?: return null
    if (OLD_EVENT_BOX_SETUP.find(s) == null) return null
    if ("RemoteConfig.start(*remoteHolders)" !in s) return null
    s = s.replace(sig, "fun init(app: Application, vararg remoteHolders: Any)")
        .replace("RemoteConfig.start(*remoteHolders)", "RemoteConfig.start(*(if (remoteHolders.isNotEmpty()) remoteHolders else holders))")
    // the builder goes before init's KDoc
    val kdoc = s.lastIndexOf("    /**", initAt).takeIf { it >= 0 && "*/" in s.substring(it, initAt) && s.substring(s.indexOf("*/", it) + 2, initAt).isBlank() }
    val at = kdoc ?: s.lastIndexOf('\n', initAt) + 1
    s = s.substring(0, at) + builder + s.substring(at)
    s = addImports(s, listOf("android.widget.ImageView"), java = false)
    return migrateEventBoxSetup(s, template)?.replace("\n", nl)
}

/** The Firebase module's Analytics.kt template for [fm] (package and module filled in). */
internal fun analyticsTemplateFor(fm: FirebaseModule): String =
    fillCore(coreStub("analytics", "Analytics.kt").replace("{{APP}}.firebase", fm.pkg).replace(ModuleKind.FIREBASE.defaultPath, fm.name), appOf(fm.pkg), "${appOf(fm.pkg)}.core.firebase")

/** Moves the module's Analytics.kt to Event Box 1.5.0 in place, when it's on the old calls. Its path, or null. */
internal fun migrateAnalyticsFile(p: Project, fm: FirebaseModule): String? {
    val f = File(fm.adsConstant.parentFile.parentFile, "Analytics.kt").takeIf { it.isFile } ?: return null
    val (body, _) = managedCodeState(f.readText())
    val tpl = analyticsTemplateFor(fm)
    val up = migrateEventBoxSetup(body, tpl) ?: return null
    f.writeText(if (up.replace("\r\n", "\n") == tpl) managedSource(f.name, tpl) else up)
    return p.rel(f)
}

internal class ModuleRefresh(
    val updated: List<String>, val added: List<String>, val patched: List<String>, val newCopies: List<String>, val same: List<String>,
    /** Edited, and nothing new for it (artisan's own text is the same, or an Analytics.kt patched earlier): left as is. */
    val kept: List<String> = emptyList(),
    /** An edited Analytics.kt moved to Event Box 1.5.0 in place (setAvailability, setBubbleStyle); the rest kept. */
    val migrated: List<String> = emptyList(),
)

/**
 * Brings an existing Firebase module's code and README up to this artisan's templates, like refreshAiTemplates: a
 * missing file is added, one artisan wrote and nobody changed is replaced, an edited one is kept with the new version
 * next to it (`.new`). Analytics.kt from before the builder is patched in place. [FIREBASE_SETTINGS] are never touched.
 */
internal fun refreshFirebaseModule(p: Project, fm: FirebaseModule): ModuleRefresh {
    val src = fm.adsConstant.parentFile.parentFile
    val module = p.modules.firstOrNull { it.name == fm.name }
    val moduleDir = module?.dir ?: src
    val app = appOf(fm.pkg)
    fun template(name: String) = fillCore(
        coreStub("analytics", name).replace("{{APP}}.firebase", fm.pkg).replace(ModuleKind.FIREBASE.defaultPath, fm.name), app, "$app.core.firebase",
    )
    val updated = mutableListOf<String>(); val added = mutableListOf<String>(); val patched = mutableListOf<String>()
    val newCopies = mutableListOf<String>(); val same = mutableListOf<String>(); val kept = mutableListOf<String>(); val migrated = mutableListOf<String>()
    val files = ANALYTICS_SOURCES.filter { it !in FIREBASE_SETTINGS }.map { File(src, it) to template(it.substringAfterLast('/')) } +
        (File(moduleDir, "README.md") to template("README.md")) +
        FIREBASE_MODULE_FILES.map { File(moduleDir, it) to template(it) }
    for ((f, tpl) in files) {
        val rel = p.rel(f)
        val written = managedSource(f.name, tpl)
        if (!f.exists()) { f.parentFile.mkdirs(); f.writeText(written); added += rel; continue }
        val (body, unedited) = managedCodeState(f.readText())
        val text = body.replace("\r\n", "\n")
        when {
            text == tpl -> { if (!unedited) f.writeText(written); same += rel }
            unedited -> { f.writeText(written); updated += rel }
            // has the builder: move it to Event Box 1.5.0 in place, else keep one patched earlier (no marker) rather than leave a .new every time
            f.name == "Analytics.kt" && "fun setIcon(" in body && migrateEventBoxSetup(body, tpl) != null -> {
                val up = migrateEventBoxSetup(body, tpl)!!
                if (up.replace("\r\n", "\n") == tpl) { f.writeText(written); updated += rel } else { f.writeText(up); migrated += rel }
            }
            f.name == "Analytics.kt" && "fun setIcon(" in body && KT_MANAGED.find(f.readText()) == null -> kept += rel
            f.name == "Analytics.kt" && upgradeAnalyticsSource(body, tpl) != null -> {
                val up = upgradeAnalyticsSource(body, tpl)!!
                f.writeText(if (up.replace("\r\n", "\n") == tpl) written else up)
                patched += rel
            }
            sameTemplate(f.readText(), written) -> kept += rel
            else -> { File(f.parentFile, f.name + ".new").writeText(written); newCopies += "$rel.new" }
        }
    }
    // today's TestAdIds reads AppSwitches.TEST_AD_IDS: an older AppSwitches (yours) gets the switch, nothing else changes
    File(src, APP_SWITCHES).takeIf { it.isFile }?.let { f ->
        addTestAdIdsSwitch(f.readText())?.let { f.writeText(it); patched += p.rel(f) }
    }
    // the wait loader is a local switch now (AppSwitches.INTER_WAIT_*), no longer a Remote Config key
    moveInterWaitSwitches(p, fm).forEach { if (it !in patched) patched += it }
    // remote_config.json: the first copy (debug_config.gradle rewrites it on every build)
    writeRemoteConfigJson(p, fm)?.let { added += it }
    return ModuleRefresh(updated, added, patched, newCopies, same, kept, migrated)
}

/** [switches] (AppSwitches.kt) with the TEST_AD_IDS switch and its enum, or null when it has them (or no place for them). */
internal fun addTestAdIdsSwitch(switches: String): String? {
    if ("TEST_AD_IDS" in switches) return null
    val nl = if ("\r\n" in switches) "\r\n" else "\n"
    val anchor = Regex("""(?m)^([ \t]*)val ADMOB_APP_ID\b.*$""").find(switches)
        ?: Regex("""(?m)^([ \t]*)const val ENABLE_LIVE_AD\b.*$""").find(switches) ?: return null
    val indent = anchor.groupValues[1]
    var s = switches.substring(0, anchor.range.last + 1) + nl +
        "$indent// 🧪 test units (ENABLE_LIVE_AD = false): NEXT_GEN = /21775744923/example/… (adaptive-banner, fixed-size-banner …) · ADMOB = ca-app-pub-3940256099942544/…$nl" +
        "${indent}val TEST_AD_IDS = TestAdIdsEnum.NEXT_GEN" + switches.substring(anchor.range.last + 1)
    val enumLine = "${indent}enum class TestAdIdsEnum { NEXT_GEN, ADMOB }"
    val logging = Regex("""(?m)^[ \t]*enum class AppLoggingVolumeEnum\b.*$""").find(s)
    s = if (logging != null) s.substring(0, logging.range.last + 1) + nl + enumLine + s.substring(logging.range.last + 1)
    else {
        val close = s.lastIndexOf('}').takeIf { it >= 0 } ?: return null
        s.substring(0, close).trimEnd() + nl + nl + enumLine + nl + s.substring(close)
    }
    return s
}

/** `var interWaitLoader by remoteBoolean(...)` / `var interWaitMillis by remoteLong(...)`, one line or several, with a trailing comment. */
private fun oldInterWait(key: String) = Regex("""(?m)^[ \t]*va[rl]\s+$key\s+by\s+remote\w*\((?:[^()]|\([^()]*\))*\)[^\r\n]*\r?\n""")

/**
 * The wait loader moved from Remote Config to AppSwitches (0.24.1). Returns the new AppSwitches (with INTER_WAIT_LOADER
 * and INTER_WAIT_MILLIS, set to the old AdsConstant values when it had them) and the new AdsConstant (without the two
 * keys); each null when it needs no change.
 */
internal fun moveInterWaitSwitches(switches: String, adsConstant: String): Pair<String?, String?> {
    val loaderDecl = oldInterWait("interWaitLoader").find(adsConstant)?.value
    val millisDecl = oldInterWait("interWaitMillis").find(adsConstant)?.value
    val loader = loaderDecl?.let { Regex("""remote\w*\(\s*(?:defaultValue\s*=\s*)?(true|false)""").find(it)?.groupValues?.get(1) } ?: "false"
    val millis = millisDecl?.let { Regex("""remote\w*\(\s*(?:defaultValue\s*=\s*)?([\d_]+)L?""").find(it)?.groupValues?.get(1) }?.let { "${it}L" } ?: "1000L"
    val newSwitches = if ("INTER_WAIT_LOADER" in switches) null else {
        val nl = if ("\r\n" in switches) "\r\n" else "\n"
        (Regex("""(?m)^([ \t]*)val TEST_AD_IDS\b.*$""").find(switches)
            ?: Regex("""(?m)^([ \t]*)val ADMOB_APP_ID\b.*$""").find(switches)
            ?: Regex("""(?m)^([ \t]*)const val ENABLE_LIVE_AD\b.*$""").find(switches))
        ?.let { anchor ->
            val indent = anchor.groupValues[1]
            switches.substring(0, anchor.range.last + 1) + nl +
                "$indent// ⏳ true = a short \"Loading ad\" screen before each interstitial · how long it shows (ms, 5000 at most)$nl" +
                "${indent}const val INTER_WAIT_LOADER = $loader$nl" +
                "${indent}const val INTER_WAIT_MILLIS = $millis" + switches.substring(anchor.range.last + 1)
        }
    }
    val newConstant = if (loaderDecl == null && millisDecl == null) null
        else adsConstant.replace(oldInterWait("interWaitLoader"), "").replace(oldInterWait("interWaitMillis"), "")
    return newSwitches to newConstant
}

/** [moveInterWaitSwitches] on the files of [fm]: the rel paths it changed. */
internal fun moveInterWaitSwitches(p: Project, fm: FirebaseModule): List<String> {
    val switches = File(fm.adsConstant.parentFile.parentFile, APP_SWITCHES).takeIf { it.isFile } ?: return emptyList()
    val (s, c) = moveInterWaitSwitches(switches.readText(), fm.adsConstant.readText())
    // the ads code reads AppSwitches.INTER_WAIT_*: AdsConstant only loses its keys once AppSwitches has them
    if (s == null && "INTER_WAIT_LOADER" !in switches.readText()) return emptyList()
    return listOfNotNull(
        s?.let { switches.writeText(it); p.rel(switches) },
        c?.let { fm.adsConstant.writeText(it); p.rel(fm.adsConstant) },
    )
}

/**
 * [build] (the Firebase module's build file) with firebase-perf next to firebase-config, in the same style (catalog
 * alias or coordinate), and the catalog with its entry. Null when it has it already, or has no firebase-config line.
 */
internal fun addPerfDependency(build: String, toml: String?): Pair<String, String?>? {
    if (Regex("""firebase[-.]perf\b""").containsMatchIn(build)) return null
    val line = Regex("""(?m)^[ \t]*\w+\s*\(?\s*(?:libs\.firebase\.config|["']com\.google\.firebase:firebase-config["'])\s*\)?[^\r\n]*$""").find(build) ?: return null
    var catalog = toml
    val perf = if ("libs.firebase.config" in line.value) {
        val key = catalog?.let { libraryKey(it, "com.google.firebase:firebase-perf") } ?: "firebase-perf".also {
            catalog = catalog?.let { t -> addTomlEntry(t, "libraries", "firebase-perf = { module = \"com.google.firebase:firebase-perf\" }") } ?: return null
        }
        line.value.replace("libs.firebase.config", "libs.${catalogAccessor(key)}")
    } else line.value.replace("firebase-config", "firebase-perf")
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    return build.substring(0, line.range.last + 1) + nl + perf + build.substring(line.range.last + 1) to catalog
}

/**
 * Performance Monitoring for a module made before it: the library in the Firebase module, the plugin in the app
 * (with google-services.json) and `apply false` in the root. The rel paths it changed, and notes.
 */
internal fun addPerfMonitoring(p: Project, fm: FirebaseModule, latest: (String) -> String? = ::fetchLatestVersion): Pair<List<String>, List<String>> {
    val changed = mutableListOf<String>(); val notes = mutableListOf<String>()
    val tomlFile = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }
    var toml = tomlFile?.readText()
    p.modules.firstOrNull { it.name == fm.name }?.buildFile?.let { b ->
        addPerfDependency(b.readText(), toml)?.let { (text, t) -> b.writeText(text); toml = t; changed += p.rel(b) }
    }
    val app = p.appModule
    val appBuild = app?.buildFile
    if (app != null && appBuild != null) {
        val rootFile = listOf("build.gradle.kts", "build.gradle").map { File(p.root, it) }.firstOrNull { it.isFile }
        val fp = addFirebasePlugins(appBuild.readText(), appBuild.name.endsWith(".kts"), app.name, hasGoogleServicesJson(app.dir), rootFile?.readText(), toml, latest, notes)
        if (fp.added.isNotEmpty()) {
            appBuild.writeText(fp.app); changed += p.rel(appBuild)
            if (rootFile != null && fp.root != null && fp.root != rootFile.readText()) { rootFile.writeText(fp.root); changed += p.rel(rootFile) }
        }
        toml = fp.toml
    }
    if (tomlFile != null && toml != null && toml != tomlFile.readText()) { tomlFile.writeText(toml!!); changed += p.rel(tomlFile) }
    return changed to notes
}

/** make:firebase when the module is already there: refresh its code, wire the Application, report ([brief]: only what changed). */
internal fun updateFirebaseModule(ctx: Ctx, p: Project, fm: FirebaseModule, brief: Boolean = false) {
    Ui.say("${fm.name} is already here: bringing it up to this artisan (your config values and AdsConstant stay as they are).", Tone.DIM)
    // today's code reads :config: an older AppSwitches (DebugConfig before 0.23) is split into it first, values kept
    val (configRows, configNotes) = upgradeToConfig(p)
    // today's code uses :core:foundation:common (camelToSnake): written first when it's missing, then the Firebase module uses it
    val common = ensureCommonModule(p)
    refreshCoreCode(Project.find(p.root) ?: p, ModuleKind.COMMON).forEach { (f, what) -> Ui.say("  $f: $what (the common module today's code uses)", Tone.OK) }
    val r = refreshFirebaseModule(p, fm)
    val commonDep = useCommon(Project.find(p.root) ?: p, fm.name, api = true)
    // Analytics.kt needs Event Box 1.6.0 or later (setShakeEnabled): move the library up (never down)
    val boxVersion = fetchLatestVersion(JITPACK_EVENT_BOX)?.takeIf { compareVersions(it, EVENT_BOX_MIN) >= 0 } ?: EVENT_BOX_VERSION
    val box = bumpEventBox(p, boxVersion, onlyUp = true)
    val wiring = planAppWiring(p, fm.pkg)
    for ((path, text) in wiring.created) File(p.root, path).apply { parentFile.mkdirs(); writeText(text) }
    for ((path, text) in wiring.changed) File(p.root, path).writeText(text)
    val dc = upgradeDebugConfig(p, fm)
    // Performance Monitoring (0.24.1): the library, and the plugin in the app when google-services.json is there
    val (perf, perfNotes) = addPerfMonitoring(p, fm)
    for ((path, text) in dc.changed) File(p.root, path).writeText(text)
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory }?.let { ws ->
        val a = refreshAiTemplates(ws, listOf("skill/firebase_module.md", "skill/analytics_events.md", "skill/logging.md", "skill/README.md"))
        (a.added + a.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in a.added) "added" else "updated"} (the Firebase skill for agents)", Tone.DIM) }
    }
    Ui.table(
        "make:firebase: update ${fm.name}", listOf("File", "What"),
        r.updated.map { Row(listOf(it, "updated (you hadn't changed it)"), colors = listOf(null, Tone.OK)) } +
            r.added.map { Row(listOf(it, "added"), colors = listOf(null, Tone.OK)) } +
            r.patched.map {
                val what = when {
                    it.endsWith("Analytics.kt") -> "builder added (setIcon, bubble style, setRemoteHolders), on Event Box 1.5.0; the rest kept"
                    it.endsWith(APP_SWITCHES) -> "new switches added (TEST_AD_IDS, INTER_WAIT_*); your values kept"
                    else -> "interWaitLoader / interWaitMillis moved to the switches; the rest kept"
                }
                Row(listOf(it, what), colors = listOf(null, Tone.OK))
            } +
            r.migrated.map { Row(listOf(it, "moved to Event Box 1.5.0 (setAvailability, setBubbleStyle); your changes kept"), colors = listOf(null, Tone.OK)) } +
            box.map { Row(listOf(it.cells[0], "Event Box ${it.cells[1]} -> ${it.cells[2]}"), colors = listOf(null, Tone.OK)) } +
            configRows.map { (path, what) -> Row(listOf(path, what), colors = listOf(null, Tone.OK)) } +
            common.map { Row(listOf(it, "created (:core:foundation:common, the stateless helpers)"), colors = listOf(null, Tone.OK)) } +
            listOfNotNull(commonDep).map { Row(listOf(it, "uses the common module"), colors = listOf(null, Tone.WARN)) } +
            wiring.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            wiring.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) } +
            dc.changed.keys.map { Row(listOf(it, dc.what[it] ?: "changed"), colors = listOf(null, Tone.WARN)) } +
            perf.map { Row(listOf(it, "Performance Monitoring added (firebase-perf)"), colors = listOf(null, Tone.WARN)) } +
            r.newCopies.map { Row(listOf(it, "you changed this file: the new version is next to it, merge then delete the .new"), colors = listOf(null, Tone.WARN)) } +
            (if (brief) emptyList() else r.kept).map { Row(listOf(it, "your version, left as is (nothing new from artisan)"), colors = listOf(Tone.DIM, Tone.DIM)) } +
            (if (brief) emptyList() else r.same).map { Row(listOf(it, "already current"), colors = listOf(Tone.DIM, Tone.DIM)) },
        empty = "Nothing to update",
    )
    wiring.done?.let { Ui.say("  $it", Tone.OK) }
    wiring.todo?.let { Ui.say("Still to do: $it", Tone.WARN) }
    dc.notes.forEach { Ui.say("  $it", Tone.WARN) }
    currentConfigNotes(p, configNotes).forEach { Ui.say("  $it", Tone.WARN) }
    perfNotes.forEach { Ui.say("  $it", Tone.WARN) }
    if (box.isNotEmpty()) Ui.say("  Sync Gradle. What's new: https://github.com/JpOriginDev/event-box/releases", Tone.DIM)
    Ui.say("  Bubble look: change the setBubble... lines before .init(this) in your Application. Clock and start state: .setDeltaTime(...) / .setStartState(...). See ${fm.name.trimStart(':').replace(':', '/')}/README.md", Tone.DIM)
}

// ---------- the managed marker for module code ----------

internal val KT_MANAGED = Regex("""^(?://|#) artisan:managed ([0-9a-f]{12})\r?\n""")

/** [text] with the managed marker: `<!-- ... -->` for Markdown, `// ...` for Kotlin and Gradle, `# ...` for R8 rules. */
internal fun managedSource(name: String, text: String): String = when {
    name.endsWith(".kt") || name.endsWith(".gradle") -> "// artisan:managed ${hash12(text)}\n$text"
    name.endsWith(".pro") -> "# artisan:managed ${hash12(text)}\n$text"
    else -> managed(name, text)
}

private val ANY_MARKER = Regex("""artisan:managed ([0-9a-f]{12})""")

/**
 * True when the edited file [existing] was edited from the same template [written] is made of: its marker still holds
 * the hash of the text artisan wrote. There is nothing new to merge then, so no `.new`. A `.new` carries its marker
 * too: who merges it moves the marker line over, and the file stays quiet until artisan's version changes again.
 */
internal fun sameTemplate(existing: String, written: String): Boolean {
    val old = ANY_MARKER.find(existing)?.groupValues?.get(1) ?: return false
    return old == ANY_MARKER.find(written)?.groupValues?.get(1)
}

/** Like managedState, for both marker styles. */
internal fun managedCodeState(text: String): Pair<String, Boolean> {
    val m = KT_MANAGED.find(text) ?: return managedState(text)
    val body = text.substring(m.range.last + 1)
    return body to (hash12(body) == m.groupValues[1])
}

internal fun hash12(text: String): String =
    java.security.MessageDigest.getInstance("SHA-256").digest(text.replace("\r\n", "\n").toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }.take(12)
