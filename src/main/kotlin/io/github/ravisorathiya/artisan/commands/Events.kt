package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/** House rule (event.md, the :ai README): event names under 30 characters. Firebase itself allows 40. */
internal const val EVENT_MAX = 29

private val SNAKE = Regex("""^[a-z][a-z0-9]*(_[a-z0-9]+)*$""")

/** Shorter words for event names (snake_case), used when a name is too long. */
private val ABBREVIATIONS = listOf(
    "activity" to "act", "fragment" to "frag", "dialog" to "dlg", "permission" to "perm", "notification" to "noti",
    "settings" to "setting", "button" to "btn", "details" to "det", "detail" to "det", "screen" to "scr",
    "language" to "lang", "background" to "bg", "message" to "msg", "interstitial" to "inter", "native" to "nat",
)

/** Same, for PascalCase houses (older apps: `SplashAct_OnCreate`). */
private val PASCAL_ABBREVIATIONS = listOf(
    "Activity" to "Act", "Settings" to "Stg", "Setting" to "Stg", "Details" to "Det", "Detail" to "Det",
    "Dialog" to "Dlg", "Screen" to "Scr", "Click" to "Clk", "Button" to "Btn", "Fragment" to "Frag",
)

fun registerEvents() {
    registerAnalytics()
    registerEventSheet()
    registerEventBox()
    registerAds()
    Registry.add("check:events", "check:events", "firebaseEvent calls in the code vs event.md, both ways, plus names that break the rules") { checkEvents(it) }
}

/** Headings of event.md that explain things instead of listing a screen's real events. */
internal fun isGuideHeading(h: String): Boolean =
    Regex("""^(example\b|how\b|row format|naming|notes?\b)""", RegexOption.IGNORE_CASE).containsMatchIn(h.trim())

/** Screens of event.md in file order, each with its (name, rest of the row) rows. */
internal fun parseEventDoc(text: String): LinkedHashMap<String, MutableList<Pair<String, String>>> {
    val out = LinkedHashMap<String, MutableList<Pair<String, String>>>()
    var screen: String? = null
    val row = Regex("""^\|\s*`([^`]+)`\s*\|(.*)\|\s*$""")
    for (line in text.lines()) {
        val heading = Regex("""^##\s+(.+?)\s*$""").find(line)?.groupValues?.get(1)
        if (heading != null) {
            // the guide parts of the file (How ..., Row format, Example: ...) aren't screens
            screen = heading.takeUnless { isGuideHeading(it) }
            screen?.let { out.getOrPut(it) { mutableListOf() } }
            continue
        }
        val m = row.find(line) ?: continue
        val s = screen ?: continue
        out.getValue(s) += m.groupValues[1] to m.groupValues[2].trim()
    }
    return out
}

/** `HomeContactGrant` / `home contact grant` / `Home-Contact` -> `home_contact_grant`. */
internal fun snakeEvent(raw: String): String =
    raw.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

/** A shorter name using the usual abbreviations, or null when that doesn't change anything. */
internal fun shortenEvent(name: String): String? {
    val s = if (SNAKE.matches(name)) {
        name.split('_').joinToString("_") { w -> ABBREVIATIONS.firstOrNull { it.first == w }?.second ?: w }
    } else {
        var t = name
        for ((long, short) in PASCAL_ABBREVIATIONS) t = t.replace(long, short)
        t
    }
    return s.takeIf { it != name }
}

/** The file's own style: snake_case unless most of its names are something else (older PascalCase apps). */
internal fun houseIsSnake(doc: String): Boolean {
    val names = parseEventDoc(doc).values.flatten().map { it.first }
    return names.isEmpty() || names.count { SNAKE.matches(it) } * 2 >= names.size
}

/** Throws with a ready-to-use suggestion when [name] breaks the naming rules. */
internal fun checkEventName(name: String, snake: Boolean = true) {
    if (snake && !SNAKE.matches(name)) {
        // screen prefixes drop the class suffix: SplashActivity_onCreate -> splash_on_create
        val fix = snakeEvent(name).replace(Regex("_(activity|fragment)(?=_)"), "").let { s -> if (s.length > EVENT_MAX) shortenEvent(s) ?: s else s }
        throw CliError("Event names are snake_case: lowercase letters, digits and _ (got '$name'). Try: $fix")
    }
    if (!snake && !Regex("""^[A-Za-z][A-Za-z0-9_]*$""").matches(name)) {
        throw CliError("Event names use letters, digits and _ and start with a letter (got '$name').")
    }
    if (name.length > EVENT_MAX) {
        val hint = shortenEvent(name)?.let { " Try: $it (${it.length})" } ?: " Shorten the words (act, frag, dlg, perm, noti, btn) but keep the action."
        throw CliError("'$name' is ${name.length} characters; event names must be under 30.$hint")
    }
}

/** Header cells of an event table: `| Event name ... | Fired from ... | When ... |` (or the older `| Event name | Description |`). */
private val TABLE_HEADER = Regex("""^\|\s*Event name\s*\|.*\|\s*$""")

private fun cells(line: String) = line.trim().removePrefix("|").removeSuffix("|").split('|')

/** The new-style table header + separator with [nameWidth] for the name column. */
internal fun eventTable(nameWidth: Int): List<String> =
    listOf("| ${"Event name".padEnd(nameWidth)} | Fired from | When |", "|${"-".repeat(nameWidth + 2)}|------------|------|")

/**
 * Adds a row for [name] under `## screen`, creating the section (with [sourcePath] under its heading) when needed.
 * The row fits the section's own table: `Event name | Fired from | When`, or the older `Event name | Description`
 * (then [firedFrom] goes in brackets after [whenText]). Padded columns stay padded. An empty `## ScreenName`
 * placeholder (what make:ai writes before the first event) is reused.
 */
/** event.md with the row of event [from] renamed to [to] (its cell keeps its width when it can). Unchanged when [to] is there. */
internal fun renameEventRow(doc: String, from: String, to: String): String {
    if ("`$to`" in doc) return doc
    return Regex("""(?m)^(\|\s*)`${Regex.escape(from)}`( *)\|""").replace(doc) { m ->
        val pad = m.groupValues[2].length - (to.length - from.length)
        "${m.groupValues[1]}`$to`${" ".repeat(pad.coerceAtLeast(1))}|"
    }
}

internal fun addEventRow(doc: String, screen: String, name: String, firedFrom: String, whenText: String, sourcePath: String? = null): String {
    val nl = if ("\r\n" in doc) "\r\n" else "\n"
    val lines = doc.split(Regex("\r?\n")).toMutableList()
    val docWidth = lines.firstOrNull { TABLE_HEADER.matches(it) }?.let { cells(it)[0].length - 2 } ?: 31
    val parsed = parseEventDoc(doc)
    var heading = lines.indexOfFirst { it.trim() == "## $screen" }
    if (heading < 0 && parsed["ScreenName"]?.isEmpty() == true) {
        heading = lines.indexOfFirst { it.trim() == "## ScreenName" }
        lines[heading] = "## $screen"
        if (sourcePath != null) lines.addAll(heading + 1, listOf("", "`$sourcePath`"))
    }
    val w = maxOf(docWidth, name.length + 2)
    if (heading < 0) {
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
        lines += listOf("", "## $screen", "") + (sourcePath?.let { listOf("`$it`", "") } ?: emptyList()) + eventTable(w) +
            listOf("| ${"`$name`".padEnd(w)} | $firedFrom | $whenText |", "")
        return lines.joinToString(nl)
    }
    // the section's own table: its columns and widths, then after its last row
    var end = heading + 1
    var lastRow = -1
    var header: List<String>? = null
    while (end < lines.size && !lines[end].startsWith("## ")) {
        if (TABLE_HEADER.matches(lines[end])) header = cells(lines[end])
        if (lines[end].startsWith("|")) lastRow = end
        end++
    }
    if (header == null) {
        lines.addAll(heading + 1, listOf("") + eventTable(w) + "| ${"`$name`".padEnd(w)} | $firedFrom | $whenText |")
        return lines.joinToString(nl)
    }
    val values = if (header.size >= 3) listOf("`$name`", firedFrom, whenText)
    else listOf("`$name`", whenText + if (firedFrom.isNotEmpty()) " ($firedFrom)" else "")
    // a column whose header is padded ("| When      |") is padded in every row; the name column always is
    val row = values.mapIndexed { i, v ->
        val cell = header.getOrNull(i) ?: ""
        val width = cell.length - 2
        if (i == 0 || width > cell.trim().length) v.padEnd(width) else v
    }.joinToString(" | ", "| ", " |")
    lines.add(lastRow + 1, row)
    return lines.joinToString(nl)
}

/** Project-relative path of the class file for [screen] (SplashActivity -> app/src/main/java/.../SplashActivity.kt). */
internal fun screenSource(p: Project, screen: String): String? =
    p.codeModules.filter { it.name != ":ai" }.asSequence()
        .flatMap { m -> sourceFiles(m, listOf(Regex("""^${Regex.escape(screen)}\.(kt|java)$"""))).asSequence() }
        .firstOrNull()?.let { p.rel(it) }

private fun checkEvents(ctx: Ctx) {
    val p = ctx.project
    val f = eventFile(p)?.takeIf { it.isFile } ?: throw CliError("No event/event.md here (artisan make:ai creates one).")
    val problems = eventProblems(p, f)
    Ui.table(
        "event.md vs code", listOf("Problem", "Event", "Where"),
        problems.map { Row(listOf(it.kind, it.name, it.where), colors = listOf(if (it.kind.startsWith("not in")) Tone.WARN else Tone.BAD, null, Tone.DIM)) },
        empty = "event.md and the code agree",
    )
    syncEventSheet(p)?.let { Ui.say("  ${p.rel(it)} updated from event.md", Tone.DIM) }
    if (problems.isNotEmpty()) Ui.say("  Fix: add a row under the screen's ## heading in event.md; delete rows for removed events. Renaming a shipped event splits its history in Firebase.", Tone.DIM)
    if (problems.isNotEmpty()) sayFixPrompt("events")
}

internal class EventProblem(val kind: String, val name: String, val where: String)

/** Differences between the firebaseEvent calls in the code and event.md, both ways, plus names that break the rules. */
internal fun eventProblems(p: Project, doc: File): List<EventProblem> {
    val code = firebaseEvents(p).orEmpty()
    val text = doc.readText()
    val documented = parseEventDoc(text)
    val docNames = documented.flatMap { (screen, rows) -> rows.map { it.first to screen } }.toMap()
    val codeNames = code.flatMap { (cls, names) -> names.map { it to cls } }.toMap()
    val snake = houseIsSnake(text)
    val out = mutableListOf<EventProblem>()
    for ((name, cls) in codeNames) if (name !in docNames) out += EventProblem("not in event.md", name, cls)
    for ((name, screen) in docNames) if (name !in codeNames) out += EventProblem("not in the code", name, "event.md ## $screen")
    for (name in (codeNames.keys + docNames.keys).distinct()) {
        val where = codeNames[name] ?: "event.md"
        when {
            !Regex("""^[A-Za-z][A-Za-z0-9_]*$""").matches(name) -> out += EventProblem("invalid for Firebase", name, where)
            name.length > EVENT_MAX -> out += EventProblem("too long (${name.length})", name, where)
            snake && !SNAKE.matches(name) -> out += EventProblem("not snake_case", name, where)
        }
    }
    return out
}

// ---------- make:firebase (alias make:analytics): firebaseEvent, Firebase and the event box ----------

/** Where the app defines `fun Context.firebaseEvent(...)` (or Fragment.), project-relative, or null. */
internal fun firebaseEventDefinition(p: Project): String? =
    p.codeModules.filter { it.name != ":ai" }.asSequence()
        .flatMap { m -> sourceFiles(m, listOf(Regex(""".*\.kt$"""))).asSequence() }
        .firstOrNull { f -> Regex("""fun\s+(Context|Fragment|Activity)\.firebaseEvent\s*\(""").containsMatchIn(f.readText()) }
        ?.let { p.rel(it) }

internal class EventFn(val import: String?, val extension: Boolean)

/** The app's own firebaseEvent: `fun Context.firebaseEvent(` (make:firebase) or a top-level `fun firebaseEvent(`. */
internal fun findFirebaseEvent(p: Project): EventFn? {
    for (m in p.codeModules.filter { it.name != ":ai" }) for (f in sourceFiles(m, listOf(Regex(""".*\.kt$""")))) {
        val text = f.readText()
        val def = Regex("""(?m)^(\s*)fun\s+(?:(Context|Activity|Fragment)\.)?firebaseEvent\s*\(""").find(text) ?: continue
        val pkg = Regex("""(?m)^package\s+([\w.]+)""").find(text)?.groupValues?.get(1)
        // inside an object (AnalyticUtil { fun firebaseEvent }): import the member
        val owner = if (def.groupValues[1].isNotEmpty()) Regex("""(?m)^object\s+(\w+)""").findAll(text.substring(0, def.range.first)).lastOrNull()?.groupValues?.get(1) else null
        val path = listOfNotNull(pkg, owner).joinToString(".")
        return EventFn(if (path.isEmpty()) null else "$path.firebaseEvent", def.groupValues[2].isNotEmpty())
    }
    return null
}

/** The Event Box library (https://github.com/JpOriginDev/event-box), the floating list of events for testers. */
internal const val EVENT_BOX_GROUP = "com.github.JpOriginDev:event-box"
internal const val EVENT_BOX_VERSION = "1.6.0" // offline fallback: 1.6.0 adds shake to show / hide, nothing removed (a drop-in bump from 1.5)

/** The oldest Event Box the Analytics.kt template compiles against (setAvailability, setBubbleStyle; setShakeEnabled from 1.6.0). */
internal const val EVENT_BOX_MIN = "1.6.0"

/** Where the event box comes from: the Event Box dependency, or an older in-app EventLogBox class. Null when none. */
internal fun eventBoxDefinition(p: Project): String? {
    p.codeModules.filter { it.name != ":ai" }.firstNotNullOfOrNull { m ->
        m.buildFile?.readText()?.let { Regex(Regex.escape(EVENT_BOX_GROUP) + """:[\w.\-]+""").find(it)?.value }
    }?.let { return it }
    return p.codeModules.filter { it.name != ":ai" }.asSequence()
        .flatMap { m -> sourceFiles(m, listOf(Regex("""^EventLogBox\w*\.kt$"""))).asSequence() }
        .firstOrNull()?.let { p.rel(it) }
}

/** Adds `implementation("group:name:version")` to the build file's dependencies block, unless the library is there. */
internal fun addDependency(build: String, coordinate: String): String? {
    val lib = coordinate.substringBeforeLast(':')
    if (lib in build) return null
    return addDependencyLine(build, "implementation(\"$coordinate\")")
}

/** Adds [line] (e.g. `implementation(project(":core:firebase"))`) as the first line of the top-level dependencies block. */
internal fun addDependencyLine(build: String, line: String): String {
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val block = Regex("""(?m)^dependencies\s*\{[ \t]*\r?\n""").findAll(build).lastOrNull() ?: return build.trimEnd() + nl + nl + "dependencies {" + nl + "    " + line + nl + "}" + nl
    val indent = Regex("""(?m)^([ \t]+)\S""").find(build, block.range.last + 1)?.groupValues?.get(1) ?: "    "
    return build.substring(0, block.range.last + 1) + indent + line + nl + build.substring(block.range.last + 1)
}

/**
 * Adds the JitPack repository to `<anchor> { repositories { } }`: dependencyResolutionManagement in settings, or
 * allprojects in an older root build file. Null when it's there or can't be placed.
 */
internal fun addJitpack(settings: String, kts: Boolean, anchor: String = "dependencyResolutionManagement"): String? {
    if ("jitpack.io" in settings) return null
    val drm = Regex("""$anchor\s*\{""").find(settings) ?: return null
    val repos = Regex("""(?m)^([ \t]*)repositories\s*\{[ \t]*\r?\n""").find(settings, drm.range.last) ?: return null
    val nl = if ("\r\n" in settings) "\r\n" else "\n"
    val indent = repos.groupValues[1] + "    "
    val line = if (kts) "maven(\"https://jitpack.io\")" else "maven { url 'https://jitpack.io' }"
    // after the repositories' last entry: insert before the block's closing brace
    var depth = 1
    var i = repos.range.last + 1
    while (i < settings.length && depth > 0) {
        when (settings[i]) { '{' -> depth++; '}' -> depth-- }
        if (depth > 0) i++
    }
    if (depth != 0) return null
    val lineStart = settings.lastIndexOf('\n', i - 1) + 1
    return settings.substring(0, lineStart) + indent + line + nl + settings.substring(lineStart)
}

internal fun registerAnalytics() {
    Registry.add(
        "make:firebase", "make:firebase [--path :core:integration:firebase] [--build] [--no-verify]",
        "A :core:integration:firebase module for all of Firebase (events, Crashlytics, Messaging, Remote Config; one BOM, latest versions), Timber and the Event Box, wired into every Android module",
    ) { makeAnalytics(it); suggestPrompt("events") }
    Registry.alias("make:analytics", "make:firebase")
}

internal fun registerAds() {
    Registry.add(
        "make:ads", "make:ads [--path :core:integration:ads] [--no-verify]",
        "A :core:integration:ads module: banner, native, interstitial, app open, splash, exit sheet, GDPR, More Apps fallback, keys in AdsConstant; wired into every Android module",
    ) { makeAds(it); suggestPrompt("\"add a native ad to the main screen\"") }
}

/** make:ads: the ads module, on top of the Firebase module (offered first when it's missing). */
internal fun makeAds(ctx: Ctx) {
    val p = ctx.project
    if (findFirebaseModule(p) == null) {
        Ui.say("The ads read their keys from the Firebase module's AdsConstant and log through it: it comes first.", Tone.WARN)
        if (!Ui.offer("Create the Firebase module now (artisan make:firebase)?")) throw CliError("Run artisan make:firebase first, then make:ads.")
        makeAnalytics(ctx)
    }
    val p2 = Project.find(p.root) ?: p
    // already made by artisan: bring it up to this version instead (AdPlacements.kt and AdsConstant stay the app's)
    // today's ads code reads the config folder: an older AppSwitches (DebugConfig before 0.23) is split into it first
    sayConfigUpgrade(p2)
    adsModule(p2)?.let { (m, pkg) -> updateAdsModule(ctx, p2, m, pkg); return }
    // the ads use :core:foundation:common (isOnline, once) and :core:foundation:theme (setColors { }): written first when missing
    val common = ensureCommonModule(p2) + ensureCoreModule(Project.find(p2.root) ?: p2, ModuleKind.THEME) +
        ensureCoreModule(Project.find(p2.root) ?: p2, ModuleKind.NETWORK)
    val p3 = Project.find(p2.root) ?: p2
    Ui.say("Fetching the latest versions (ads SDK, lifecycle, UMP, shimmer)...", Tone.DIM)
    val plan = planAnalyticsModule(p3, ctx.option("--path") ?: ModuleKind.ADS.defaultPath, kind = ModuleKind.ADS)
    applyAnalyticsModule(p3, plan)
    p2.notes?.dir?.takeIf { File(it, "skill").isDirectory || File(it, "event").isDirectory }?.let { ws ->
        val r = refreshAiTemplates(ws, listOf("skill/ads.md", "skill/network.md", "skill/README.md"))
        (r.added + r.updated).forEach { Ui.say("  ${p2.rel(it)}: ${if (it in r.added) "added" else "updated"} (skills for agents)", Tone.DIM) }
        r.newCopies.forEach { Ui.say("  ${p2.rel(it)}: the skill list has a new row for ads.md; merge it into your skill/README.md", Tone.WARN) }
    }
    documentModuleEvents(p2, plan)?.let { Ui.say("  event.md: the ads module's own events ($it added, the sheet too)", Tone.DIM) }
    plan.created.keys.firstOrNull { it.endsWith("/$AD_PLACEMENTS") }?.let { File(p2.root, it) }?.let { f ->
        documentPlacementEvents(p2, f)?.let { Ui.say("  event.md: the events of the placements in AdPlacements.kt ($it added)", Tone.DIM) }
    }
    documentScreenEvents(p2)?.let { Ui.say("  event.md: the screens' interstitial and app-open events ($it added)", Tone.DIM) }

    Ui.table(
        "make:ads: ${plan.module}", listOf("File", "What"),
        common.map { Row(listOf(it, "created (a core module the ads use)"), colors = listOf(null, Tone.OK)) } +
            plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    Ui.say("Code in ${plan.pkg}: Ads.kt (every call), AdPlacements.kt (your placements), banner/ nativead/ inter/ appopen/ exit/ gdpr/ moreapps/; layouts in res/layout (ads_*)", Tone.OK)
    if (plan.wired.isNotEmpty()) Ui.say("  implementation(project(\"${plan.module}\")) added to ${plan.wired.joinToString(", ")}", Tone.OK)
    plan.skipped.forEach { (m, why) -> Ui.say("  $m: skipped, $why", Tone.DIM) }
    plan.notes.forEach { Ui.say("  $it", Tone.WARN) }
    Ui.say("Still to do (once):", Tone.WARN)
    Ui.say("  1. In Application.onCreate(), after Analytics.init(this):  Ads.setAppId(AdsConstant.APP_ID).setColors(AdColors(...)).setTexts(AdTexts(...)).init(this)   (see the README; artisan make:app does all of it through :core:platform:bootstrap)")
    Ui.say("  2. Splash: Ads.splash(this) { goNext() }.  Each slot: a line in AdPlacements.kt, then Ads.banner(this, AdPlacements.main, binding.flBanner) / Ads.native(...) / Ads.inter(this, \"from\") { }")
    Ui.say("  3. Before a release: your app id in config/ads.kt (APP_ID_LIVE) and each live = \"\" in AdsConstant, then EVENT_BOX = false and LIVE_ADS = true in config/app.kt.")
    Ui.say("  How to use it all: ${plan.module.trimStart(':').replace(':', '/')}/README.md", Tone.DIM)

    if (!ctx.has("--no-verify") && p2.gradlew.isFile) {
        Ui.head("Verify")
        verifyAgainstApp(p2, plan) { lib -> fetchBody(googleMavenMetadata(lib))?.let { stableVersions(it) } ?: emptyList() }
    }
}

internal fun makeAnalytics(ctx: Ctx) {
    var p = ctx.project
    // already made by artisan: update it to this version instead (new code, the builder, the Application wiring)
    findFirebaseModule(p)?.let { updateFirebaseModule(ctx, p, it); return }
    firebaseEventDefinition(p)?.let { throw CliError("firebaseEvent is already defined in $it. event.md documents how it's wired (artisan make:ai).") }
    if (findFirebaseEvent(p) != null) throw CliError("The app already has its own firebaseEvent. Keep it; event.md documents how it's wired.")
    // the Firebase code reads :config (the switches) and uses :core:foundation:common (camelToSnake): they come first
    val common = ensureCoreModule(p, ModuleKind.CONFIG) + ensureCommonModule(Project.find(p.root) ?: p)
    p = Project.find(p.root) ?: p
    Ui.say("Fetching the latest versions (Firebase BOM, Timber, coroutines, Event Box, plugins)...", Tone.DIM)
    val plan = planAnalyticsModule(p, ctx.option("--path") ?: ModuleKind.FIREBASE.defaultPath)
    // the Application: Analytics builder (icon, bubble style) + init(this) in onCreate(), or a new App.kt
    val wiring = planAppWiring(p, plan.pkg, plan.changed)
    plan.created.putAll(wiring.created)
    plan.changed.putAll(wiring.changed)
    applyAnalyticsModule(p, plan)
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory || File(it, "event").isDirectory }?.let { ws ->
        val r = refreshAiTemplates(ws, listOf("skill/firebase_module.md", "skill/logging.md", "skill/README.md"))
        (r.added + r.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in r.added) "added" else "updated"} (the Firebase skill for agents)", Tone.DIM) }
        r.newCopies.forEach { Ui.say("  ${p.rel(it)}: the skill list has a new row for firebase_module.md; merge it into your skill/README.md", Tone.WARN) }
    }
    documentModuleEvents(p, plan)?.let { Ui.say("  event.md: the module's own Remote Config events (${it} added, the sheet too)", Tone.DIM) }

    Ui.table(
        "make:firebase: ${plan.module}", listOf("File", "What"),
        common.map { Row(listOf(it, "created (${if ("/config/" in it) ":config" else ":core:foundation:common"})"), colors = listOf(null, Tone.OK)) } +
            plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    Ui.say("Code in ${plan.pkg}: events/ remote/ crash/ messaging/ log/. Use it with:", Tone.OK)
    Ui.say("  import ${plan.pkg}.events.firebaseEvent      import ${plan.pkg}.remote.AdsConstant      import ${plan.pkg}.Analytics", Tone.DIM)
    if (plan.wired.isNotEmpty()) Ui.say("  implementation(project(\"${plan.module}\")) added to ${plan.wired.joinToString(", ")}", Tone.OK)
    plan.skipped.forEach { (m, why) -> Ui.say("  $m: skipped, $why", Tone.DIM) }
    plan.notes.forEach { Ui.say("  $it", Tone.WARN) }

    wiring.done?.let { Ui.say("  $it", Tone.OK) }
    Ui.say("Still to do (once):", Tone.WARN)
    wiring.todo?.let { Ui.say("  - $it") }
    Ui.say("  - Sync Gradle in Android Studio.")
    Ui.say("  Bubble look: the setBubble... lines before .init(this) in your Application (defaults shown). Clock and start state: .setDeltaTime(...) / .setStartState(...).", Tone.DIM)
    Ui.say("  Release: EVENT_BOX = false and LIVE_ADS = true in config/app.kt (QA: true and false). Release builds warn when it isn't ready.", Tone.DIM)
    Ui.say("  Logging: logDebug(\"...\") / logError(\"...\", e) / logging(\"Tag\", e) / logFlow(\"Name\"). How much: LoggingConfig.VOLUME (config/logging.kt).", Tone.DIM)
    val moduleDir = File(p.root, plan.created.keys.first().substringBeforeLast('/'))
    countRawLogs(p, moduleDir).takeIf { it > 0 }?.let {
        Ui.say("  $it line(s) of app code log around ${plan.module} (android.util.Log, printStackTrace, println): release builds fail until they use logDebug / logging(tag, e). ./gradlew checkLogging lists them; LoggingConfig.FAIL_RELEASE_ON_RAW_LOGS = false only warns.", Tone.WARN)
    }
    Ui.say("  What the box shows: config/events.kt (lifecycle hidden by default; add suffixes, prefixes, names, or always-show names).", Tone.DIM)
    Ui.say("  How to use it all (events, Crash, RemoteConfig, Messaging, logging): ${plan.module.trimStart(':').replace(':', '/')}/README.md", Tone.DIM)
    Ui.say("  Then each event: firebaseEvent(\"<name>\") in the code + its row in event.md; artisan check:events compares them.", Tone.DIM)

    if (!ctx.has("--no-verify") && p.gradlew.isFile) {
        Ui.head("Verify")
        verifyAnalyticsModule(p, plan) { fetchBody(MAVEN_FIREBASE_BOM)?.let { stableVersions(it) } ?: emptyList() }
    } else if (!p.gradlew.isFile) {
        Ui.say("  No ${p.gradlew.name}: not verified. Sync Gradle and build once.", Tone.WARN)
    }

    if (ctx.has("--build")) {
        Ui.head("Build")
        if (!p.gradlew.isFile) throw CliError("No ${p.gradlew.name} in ${p.root}.")
        val task = "${plan.module}:assembleDebug"
        val cmd = if (io.github.ravisorathiya.artisan.core.Os.isWindows) listOf("cmd", "/c", p.gradlew.absolutePath, task) else listOf(p.gradlew.absolutePath, task)
        val code = io.github.ravisorathiya.artisan.core.Proc.stream(cmd, p.root)
        if (code != 0) throw CliError("gradlew $task failed (exit $code).")
        Ui.say("$task: OK", Tone.OK)
    }
}
