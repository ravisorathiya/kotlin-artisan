package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * The edge cases of the :ai workspace: test/test_cases.md (the index and the rules of a run) and test/cases/<area>.md.
 * artisan owns the TC- cases (templates/ai/test/): they fit any app. cases/apps/<kind>.md has the ones of one kind of app
 * (CASE_KINDS), only in an app of that kind: make:cases adds it. cases/app.md has the app's own, APP-001 and up, and is never overwritten.
 */

/** One file of cases. [words]: what in a task or a screen's name asks for it (starts of words). */
internal class CaseArea(val slug: String, val words: String)

internal val CASE_AREAS = listOf(
    CaseArea("language", "languages?\\b|locale|translat|rtl\\b|arabic|urdu"),
    CaseArea("permissions", "permission|camera|microphone|location|contacts"),
    CaseArea("home", "home\\b|main\\b|drawer|share|sharing|copy\\b|clipboard"),
    CaseArea("settings", "settings?\\b|rate us|privacy policy|dark mode|theme"),
    CaseArea("remote_config_and_ads", "remote (config|key)|ads?\\b|banner|native ad|interstitial"),
    CaseArea("click_feedback", "ripple|long.?press|tooltip|buttons?\\b"),
    CaseArea("app_open_ads", "app.?open|video|audio|player|playback|recorder"),
    CaseArea("offline", "offline|internet|network|server|api\\b|download|upload|fetch|sync"),
    CaseArea("notification", "notif|reminder"),
    CaseArea("splash", "splash|start.?up"),
    CaseArea("exit_dialog", "exit|dialog"),
    CaseArea("bottom_sheets", "bottom.?sheet|sheets?\\b|sort\\b"),
    CaseArea("feedback", "feedback|contact us|support form"),
    CaseArea("search", "search"),
    CaseArea("multi_selection", "multi.?select|select|bulk"),
)

/**
 * The cases of one kind of app, in cases/apps/. [words]: what in a task asks for it. [signs]: what in the manifest shows that the
 * app is one, so a refresh adds the set by itself.
 */
internal class CaseKind(val slug: String, val about: String, words: String, val signs: Regex) { val area = CaseArea(slug, words) }

internal val CASE_KINDS = listOf(
    CaseKind(
        "phone_call", "Makes, receives, names, blocks or records phone calls",
        "(phone|incoming|outgoing|missed|voice|active) calls?\\b|call (screen|log|history|activity|record|block|button|notification)|after.?call|in.?call\\b|callers?\\b|dial(er|ler|.?pad)?\\b|^calls?$",
        Regex("""permission\.(CALL_PHONE|ANSWER_PHONE_CALLS|READ_CALL_LOG|MANAGE_OWN_CALLS|BIND_INCALL_SERVICE|BIND_SCREENING_SERVICE)\b"""),
    ),
)

internal fun kindPath(slug: String) = "test/cases/apps/$slug.md"

/** The kinds [p]'s manifests show it is. */
internal fun kindsOf(p: Project): List<CaseKind> {
    val manifests = p.codeModules.map { File(it.dir, "src/main/AndroidManifest.xml") }.filter { it.isFile }.map { it.readText().replace(Regex("(?s)<!--.*?-->"), "") }
    return CASE_KINDS.filter { k -> manifests.any { k.signs.containsMatchIn(it) } }
}

/** What a refresh keeps current in [ws]: every workspace's files, the kinds it has, and the ones the app turns out to be. */
internal fun workspaceFiles(p: Project, ws: File): List<String> =
    AI_TEMPLATE_FILES + CASE_KINDS.filter { k -> File(ws, kindPath(k.slug)).isFile || k in kindsOf(p) }.map { kindPath(it.slug) }

internal const val CASES_INDEX = "test/test_cases.md"
internal const val APP_CASES = "test/cases/app.md"

/** The files of the library a workspace gets (AI_TEMPLATE_FILES). */
internal val CASE_FILES = listOf(CASES_INDEX) + CASE_AREAS.map { "test/cases/${it.slug}.md" }

internal class EdgeCase(val id: String, val title: String, val priority: String, val coveredBy: String?, val text: String)

/** The cases of one file, under its `# ` title. */
internal class CaseFile(val slug: String, val title: String, val cases: List<EdgeCase>, val file: File?)

private val CASE_HEAD = Regex("""(?m)^### ([A-Z]{2,}-\d{3,})\s*[—:-]*\s*(.*)$""")

internal fun parseCases(slug: String, text: String, file: File? = null): CaseFile {
    val t = text.replace("\r\n", "\n")
    val heads = CASE_HEAD.findAll(t).toList()
    val cases = heads.mapIndexed { i, m ->
        val body = t.substring(m.range.first, heads.getOrNull(i + 1)?.range?.first ?: t.length).trim()
        EdgeCase(
            m.groupValues[1], m.groupValues[2].trim(),
            Regex("""\*\*Priority:\*\*\s*(P\d)""").find(body)?.groupValues?.get(1) ?: "-",
            Regex("""(?m)^>\s*\*\*Covered by:\*\*\s*([A-Z]{2,}-\d{3,}(?: through [A-Z]{2,}-\d{3,})?)""").find(body)?.groupValues?.get(1),
            body,
        )
    }
    return CaseFile(slug, Regex("""(?m)^# (.+)$""").find(t)?.groupValues?.get(1)?.trim() ?: slug, cases, file)
}

/** The project's folder of cases, or null when its workspace has none. */
internal fun casesDir(p: Project): File? = p.notes?.dir?.let { File(it, "test/cases") }?.takeIf { it.isDirectory }

/** Every file of cases: the project's own copies, or artisan's library when it has none. */
internal fun caseFiles(p: Project?): List<CaseFile> {
    val order = CASE_AREAS.map { it.slug }
    val dir = p?.let(::casesDir)
    fun md(d: File?) = d?.listFiles { f -> f.isFile && f.extension == "md" }.orEmpty()
    val files = md(dir).sortedBy { f -> order.indexOf(f.nameWithoutExtension).let { if (it < 0) order.size else it } } + md(dir?.let { File(it, "apps") }).sortedBy { it.name }
    return if (files.isNotEmpty()) files.map { parseCases(it.nameWithoutExtension, it.readText(), it) }
    else CASE_AREAS.map { parseCases(it.slug, aiTemplate("test/cases/${it.slug}.md")) }
}

/** Who the cases of a file are for. */
private fun CaseFile.audience(): String = when { file?.parentFile?.name == "apps" || CASE_KINDS.any { it.slug == slug } -> "this kind of app"; slug == "app" -> "this app"; else -> "every app" }

private fun libraryKind(k: CaseKind) = parseCases(k.slug, aiTemplate(kindPath(k.slug)))

/** The kinds artisan has and [p] doesn't. */
internal fun missingKinds(p: Project?): List<CaseKind> = CASE_KINDS.filter { k -> p?.let(::casesDir)?.let { File(it, "apps/${k.slug}.md").isFile } != true }

/** The kind [text] is about, when the project doesn't have its cases yet. */
internal fun kindToAdd(p: Project, text: String): CaseKind? = caseAreasFor(text).firstNotNullOfOrNull { a -> missingKinds(p).firstOrNull { it.slug == a.slug } }

/** The areas [text] (a task, a screen's name) is about, the clearest first. */
internal fun caseAreasFor(text: String): List<CaseArea> {
    val plain = text.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2").replace(Regex("[_-]"), " ")
    return (CASE_KINDS.map { it.area } + CASE_AREAS).map { it to Regex("""\b(?:${it.words})""", RegexOption.IGNORE_CASE).findAll(plain).count() }
        .filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
}

/** The project's case files for [text], [most] at most. */
internal fun caseFilesFor(p: Project, text: String, most: Int = 3): List<CaseFile> {
    if (casesDir(p) == null) return emptyList()
    val all = caseFiles(p).associateBy { it.slug }
    return caseAreasFor(text).mapNotNull { all[it.slug] }.filter { it.cases.isNotEmpty() }.take(most)
}

/** Writes test/cases/app.md once. It is the app's own, so without the managed marker. Null: it was there. */
internal fun ensureAppCases(ws: File): File? =
    File(ws, APP_CASES).takeIf { !it.exists() }?.apply { parentFile.mkdirs(); writeText(aiTemplate(APP_CASES), Charsets.UTF_8) }

/** The last line of make:feature and make:screen: the cases that fit a screen of this [name]. */
internal fun sayCasesFor(p: Project, name: String) {
    val now = Project.find(p.root) ?: p
    if (casesDir(now) == null) return
    val fit = caseFilesFor(now, name)
    kindToAdd(now, name)?.let { Ui.say("It looks like a ${it.slug.replace('_', ' ')} app: artisan make:cases ${it.slug} adds ${libraryKind(it).cases.size} edge cases for that kind", Tone.OK) }
    if (fit.isEmpty()) Ui.say("Edge cases to think of while you build it: artisan list:cases", Tone.OK)
    else fit.forEach { Ui.say("Edge cases for it: ${it.cases.size} in ${now.rel(it.file!!)} (artisan list:cases ${it.slug})", Tone.OK) }
}

private fun plainWords(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

/**
 * The cases [query] asks for, with their file: an area by its name (its own cases first, then the ones elsewhere that
 * name it), else the cases with all the words in their title or requirement, else the areas the words are about.
 */
internal fun findCases(files: List<CaseFile>, query: String): List<Pair<CaseFile, EdgeCase>> {
    val q = plainWords(query).ifEmpty { return emptyList() }
    val all = files.flatMap { f -> f.cases.map { f to it } }
    fun has(text: String) = plainWords(text).let { t -> q.split(' ').all { w -> Regex("""\b${Regex.escape(w)}""").containsMatchIn(t) } }
    val area = files.firstOrNull { plainWords(it.slug) == q || plainWords(it.title) == q }
    if (area != null) return area.cases.map { area to it } + all.filter { (f, c) -> f !== area && has(c.title) }
    return all.filter { (_, c) -> has(c.title + " " + Regex("""\*\*Requirement:\*\*(.*)""").find(c.text)?.groupValues?.get(1).orEmpty()) }
        .ifEmpty { caseAreasFor(query).flatMap { a -> all.filter { it.first.slug == a.slug } } }
}

private fun listCases(ctx: Ctx) {
    val p = ctx.projectOrNull
    val own = caseFiles(p)
    val missing = missingKinds(p)
    val asked = ctx.args.joinToString(" ").trim()
    // a kind this app doesn't have is there to read, by its name or an id
    val extra = missing.filter { plainWords(it.slug) == plainWords(asked) || Regex("""[A-Za-z]{2,}-\d+""").matches(asked) }.map(::libraryKind)
    val files = own + extra
    val query = ctx.args.joinToString(" ").trim()
    fun where(f: CaseFile) = f.file?.let { p!!.rel(it) } ?: "-"
    fun tone(priority: String) = when (priority) { "P0" -> Tone.BAD; "P1" -> Tone.WARN; else -> Tone.DIM }
    val total = files.sumOf { it.cases.size }
    if (query.isEmpty()) {
        Ui.table("Edge cases ($total)", listOf("Area", "Cases", "P0", "For", "About", "File"),
            files.map { f -> Row(listOf(f.slug, "${f.cases.size}", "${f.cases.count { it.priority == "P0" }}", f.audience(), f.title, where(f)), colors = listOf(Tone.OK, null, null, if (f.audience() == "every app") Tone.DIM else Tone.INFO, null, Tone.DIM)) }, right = setOf(1, 2))
        missing.forEach { Ui.say("  Not in this list: ${it.slug}, ${libraryKind(it).cases.size} more for an app that is one (${it.about.replaceFirstChar(Char::lowercase)}). Add them: artisan make:cases ${it.slug}", Tone.DIM) }
        Ui.say("  One area: artisan list:cases search. By words: artisan list:cases \"theme change\". One in full: artisan list:cases TC-107", Tone.DIM)
    } else if (Regex("""(?i)[a-z]{2,}-\d+""").matches(query)) {
        val case = files.flatMap { it.cases }.firstOrNull { it.id.equals(query, ignoreCase = true) } ?: throw CliError("No case ${query.uppercase()}. artisan list:cases shows the areas.")
        Ui.say(case.text)
    } else {
        val found = findCases(files, query)
        if (found.isEmpty()) throw CliError("No edge case about '$query'. The areas: ${files.joinToString(", ") { it.slug }}")
        Ui.table("Edge cases: $query (${found.size} of $total)", listOf("Case", "Priority", "What", "Area"),
            found.map { (f, c) -> Row(listOf(c.id, c.priority, c.title + c.coveredBy?.let { " (read $it)" }.orEmpty(), f.slug), colors = listOf(null, tone(c.priority), null, Tone.DIM)) })
        found.map { it.first }.distinct().filter { it.file != null }.forEach { Ui.say("  ${where(it)}", Tone.DIM) }
    }
    if (p != null && casesDir(p) == null) Ui.say("  From artisan's library: this project has no copy yet. artisan make:ai adds it.", Tone.DIM)
}

private fun makeCases(ctx: Ctx) {
    val p = ctx.project
    val ws = p.notes?.dir?.takeIf { File(it, "test").isDirectory } ?: throw CliError("No edge cases here yet: artisan make:ai adds the workspace with the common ones.")
    val missing = missingKinds(p)
    val given = plainWords(ctx.args.joinToString(" "))
    val kinds = CASE_KINDS.joinToString(", ") { it.slug }
    val kind = if (given.isEmpty()) {
        if (missing.isEmpty()) return Ui.say("This app has every set artisan knows: $kinds", Tone.OK)
        if (!Ui.canAsk) throw CliError("Which kind of app? $kinds")
        missing[Ui.pick("What kind of app is it?", missing.map { it.slug to it.about })]
    } else CASE_KINDS.firstOrNull { plainWords(it.slug) == given || plainWords(it.slug).replace(" ", "") == given.removeSuffix("s").replace(" ", "") || plainWords(it.slug) == given.removeSuffix("s") }
        ?: throw CliError("artisan has no set for '${ctx.args.joinToString(" ")}'. It has: $kinds.\nYour own set: ${p.rel(File(ws, "test/cases/apps"))}/<kind>.md in the same layout, with its own ids (EDIT-001). artisan lists it and never changes it.")
    val f = File(ws, kindPath(kind.slug))
    if (f.isFile) return Ui.say("${p.rel(f)} is already there. artisan make:ai --refresh-skills brings it up to date.", Tone.OK)
    f.parentFile.mkdirs()
    f.writeText(aiTemplateFile(kindPath(kind.slug)), Charsets.UTF_8)
    val set = libraryKind(kind)
    Ui.table("Created", listOf("File"), listOf(Row(p.rel(f))))
    Ui.say("${set.cases.size} edge cases for this kind of app, on top of the ${caseFiles(null).sumOf { it.cases.size }} common ones. Its top says which common cases change.", Tone.OK)
    Ui.say("  Read them: artisan list:cases ${kind.slug}. artisan prompt names them when a task is about it.", Tone.DIM)
}

internal fun registerCases() {
    Registry.add(
        "make:cases", "make:cases [kind]", "Add the edge cases of one kind of app (phone_call), on top of the common ones every app has",
        choices = CASE_KINDS.map { it.slug to it.about },
    ) { makeCases(it) }
    Registry.add(
        "list:cases", "list:cases [area|words|id]",
        "The edge cases to get right, the common ones and the ones of your kind of app: by area, by words, or one in full by its id",
        choicesFrom = { p -> caseFiles(p).filter { it.cases.isNotEmpty() }.map { it.slug to "${it.cases.size} cases" } },
    ) { listCases(it) }
}
