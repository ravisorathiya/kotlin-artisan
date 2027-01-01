package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Notes
import java.io.File
import java.time.LocalDate

/*
 * The plan file is the only place a feature's status is written. Its header:
 *
 *   # make:billing
 *   Version: 0.25.0
 *   Workflow: v_0_17
 *   Summary: `:core:integration:billing`, Premium turns off ads
 *   Status: `[ ]`
 *
 * `plan:sync` writes the plan tables in workflow/<v>/overview.md and plan/MASTER_OVERVIEW.md from these headers,
 * between the PLANS_START / PLANS_END markers. Text outside the markers is never touched.
 *
 * A long plan/ can be sorted in folders: queue/ (planned), ideas/ (parked), delivered/ (published); what is being
 * built stays on top. With queue/ or delivered/ there, a plan's folder follows its stage (shelvePlans).
 */

internal const val PLANS_START = "<!-- artisan:plans: written by `artisan plan:sync` from the plan files; edit those, not this table -->"
internal const val PLANS_END = "<!-- /artisan:plans -->"
private val START_RE = Regex("""^<!-- artisan:plans\b.*-->\s*$""")
private val END_RE = Regex("""^<!-- /artisan:plans -->\s*$""")

/** The stages of a feature (README of the :ai workspace). */
internal enum class Stage(val key: String, val mark: String, val what: String) {
    PLANNED("planned", "[ ]", "decisions and steps written, not started"),
    BUILDING("building", "[~]", "code, tests, docs being written"),
    INSTALLED("installed", "[~] INSTALLED LOCALLY", "built and installed locally, the user is testing it"),
    PUBLISHED("published", "[x]", "committed, pushed, released"),
    BLOCKED("blocked", "[-]", "waiting on the user, or dropped"),
}

internal class PlanHeader(
    val name: String,
    val file: File,
    val title: String,
    val version: String?,
    val workflow: String?,
    /** What's inside the Status backticks, e.g. `[~] INSTALLED LOCALLY`; null when the plan has none. */
    val status: String?,
    val summary: String?,
) {
    /** ' ', '~', 'x', '-', or '?' when there's no status. */
    val mark: Char get() = status?.let { Regex("""\[([ xX~-])\]""").find(it)?.groupValues?.get(1)?.lowercase()?.first() } ?: '?'
}

private fun headerValue(lines: List<String>, key: String): String? =
    lines.firstNotNullOfOrNull { l -> Regex("""^\**$key\**:\**\s*(.*)$""", RegexOption.IGNORE_CASE).find(l.trim())?.groupValues?.get(1)?.trim() }
        ?.ifEmpty { null }

/** Reads a plan's header. Older plans (`Status: ... - Version/phase: v_x/phase_n`, a mark in the title) still parse. */
internal fun planHeader(name: String, file: File): PlanHeader {
    val lines = file.readLines().take(15)
    val heading = lines.firstOrNull { it.startsWith("# ") }?.removePrefix("# ")?.trim() ?: name
    val statusLine = headerValue(lines, "Status")
    val status = (statusLine ?: heading).let { Regex("`(\\[[ xX~-]\\][^`]*)`").find(it)?.groupValues?.get(1)?.trim() }
        ?: statusLine?.let { Regex("""\[[ xX~-]\]""").find(it)?.value }
    val version = headerValue(lines, "Version")
        ?: Regex("""\b\d+\.\d+\.\d+\b""").find(heading)?.value
        ?: if ("(internal" in heading) "(internal)" else null
    val workflow = headerValue(lines, "Workflow")?.removeSurrounding("`")
        ?: statusLine?.let { Regex("""Version/phase:\s*(v_[a-z0-9_]+)""").find(it)?.groupValues?.get(1) }
    val title = heading.replace(Regex("""\s*[—-]+\s*`\[[ xX~-]\][^`]*`.*$"""), "").trim()
    return PlanHeader(name, file, title, version, workflow, status, headerValue(lines, "Summary"))
}

private const val QUEUE = "queue"
private const val IDEAS = "ideas"
private const val DELIVERED = "delivered"

/** queue/, ideas/ or delivered/ in plan/. A bundle with that name (it has an overview.md) is a plan, not a shelf. */
private fun isShelf(f: File) = f.isDirectory && f.name in setOf(QUEUE, IDEAS, DELIVERED) && !File(f, "overview.md").isFile

/** What is in plan/ and in its shelves: files and bundle folders. */
internal fun Notes.planEntries(): List<File> =
    (plans.listFiles() ?: emptyArray()).flatMap { if (isShelf(it)) it.listFiles().orEmpty().toList() else listOf(it) }

/** plan/ is sorted in folders: it has a queue/ or a delivered/. */
internal fun Notes.hasShelves(): Boolean = listOf(QUEUE, DELIVERED).any { isShelf(File(plans, it)) }

/** Where a new plan goes: queue/ when plan/ is sorted in folders. */
internal fun Notes.newPlanDir(): File = if (hasShelves()) File(plans, QUEUE) else plans

/** The folder of a plan [h] by its stage. A planned one in ideas/ stays there, and a blocked one stays where it is. */
private fun Notes.shelfOf(h: PlanHeader): File = when (h.mark) {
    'x' -> File(plans, DELIVERED)
    '~' -> plans
    ' ' -> if (h.file.parentFile.name == IDEAS) h.file.parentFile else File(plans, QUEUE)
    else -> h.file.parentFile
}

private val MD_LINK = Regex("""\]\(([^)\s#:]+)(#[^)\s]*)?\)""")

/**
 * Moves every plan file to the folder of its stage, and fixes the links in the workspace's notes, both to and from it.
 * Nothing happens in a flat plan/. Bundles stay: their apply script knows its path. Returns (from, to).
 */
internal fun shelvePlans(notes: Notes): List<Pair<File, File>> {
    if (!notes.hasShelves()) return emptyList()
    val moves = notes.planHeaders().filter { it.file.name != "overview.md" }
        .map { it.file to File(notes.shelfOf(it), it.file.name) }
        .filter { (from, to) -> from != to && !to.exists() }
    if (moves.isEmpty()) return moves
    val target = moves.associate { (from, to) -> from.absoluteFile.normalize() to to.absoluteFile.normalize() }
    val texts = notes.dir.walkTopDown().filter { it.isFile && it.extension == "md" }.mapNotNull { md ->
        val old = md.absoluteFile.normalize()
        val new = target[old] ?: old
        val text = md.readText()
        val fixed = MD_LINK.replace(text) { m ->
            val to = File(old.parentFile, m.groupValues[1]).normalize()
            if (!to.exists() || (new == old && to !in target)) m.value
            else "](" + (target[to] ?: to).relativeTo(new.parentFile).invariantSeparatorsPath + (if (m.groupValues[1].endsWith("/")) "/" else "") + m.groupValues[2] + ")"
        }
        if (fixed == text) null else new to fixed
    }.toList()
    for ((from, to) in moves) {
        to.parentFile.mkdirs()
        if (!from.renameTo(to)) throw CliError("Can't move ${from.name} to ${to.parentFile.name}/: is it open in another program?")
    }
    texts.forEach { (f, text) -> f.writeText(text, Charsets.UTF_8) }
    return moves
}

/** Every plan: plan/<name>.md files and plan/<name>/overview.md bundles. Index files (MASTER) aren't plans. */
internal fun Notes.planFiles(): List<Pair<String, File>> = planEntries().mapNotNull { f ->
    when {
        f.isDirectory -> File(f, "overview.md").takeIf { it.isFile }?.let { f.name to it }
        f.extension == "md" && f.name != "MASTER_OVERVIEW.md" && f.name != "overview.md" -> f.nameWithoutExtension to f
        else -> null
    }
}.sortedBy { it.first }

/** Plans that have a status (next.md, direction.md and other notes don't). */
internal fun Notes.planHeaders(): List<PlanHeader> = planFiles().map { (n, f) -> planHeader(n, f) }.filter { it.status != null }

/** "(internal)" and no version first, then by version number, then by name. */
internal fun sortPlans(plans: List<PlanHeader>): List<PlanHeader> = plans.sortedWith(
    compareBy<PlanHeader>(
        { it.version?.let { v -> Regex("""^\d+(\.\d+)*""").find(v) } != null },
        { it.version?.let { v -> Regex("""^\d+(\.\d+)*""").find(v)?.value?.split('.')?.map { n -> n.toInt() } }?.let { n -> n.getOrElse(0) { 0 } * 1_000_000 + n.getOrElse(1) { 0 } * 1_000 + n.getOrElse(2) { 0 } } ?: 0 },
        { it.name },
    ),
)

private fun link(from: File, to: File) = to.relativeTo(from.parentFile).invariantSeparatorsPath

private fun cell(text: String) = text.replace("|", "\\|")

/** The table of one workflow version's overview.md. */
internal fun overviewTable(overview: File, plans: List<PlanHeader>): List<String> = listOf(
    "| Version | What | Plan | Status |",
    "|---|---|---|---|",
) + sortPlans(plans).map { p ->
    val label = if (p.file.name == "overview.md") "${p.name}/" else p.file.name
    "| ${p.version ?: "-"} | ${cell(p.summary ?: p.title)} | [$label](${link(overview, p.file)}) | `${p.status}` |"
}

/** plan/MASTER_OVERVIEW.md: one table, or one per folder when plan/ is sorted in folders (the newest delivery first). */
internal fun masterTables(notes: Notes, master: File, plans: List<PlanHeader>): List<String> {
    if (!notes.hasShelves()) return masterTable(master, plans)
    fun shelf(p: PlanHeader): String {
        val dir = if (p.file.name == "overview.md") p.file.parentFile.parentFile else p.file.parentFile
        return if (isShelf(dir)) dir.name else ""
    }
    val groups = plans.groupBy(::shelf)
    return listOf("" to "On the table", QUEUE to "Queue", IDEAS to "Ideas", DELIVERED to "Delivered").flatMap { (dir, title) ->
        val mine = groups[dir] ?: return@flatMap emptyList()
        val table = masterTable(master, mine)
        listOf("", "### $title (${mine.size})", "") + if (dir == DELIVERED) table.take(2) + table.drop(2).reversed() else table
    } + ""
}

/** The rows of [plans], linked from [master]. */
internal fun masterTable(master: File, plans: List<PlanHeader>): List<String> = listOf(
    "| Plan | Version | Status |",
    "|---|---|---|",
) + sortPlans(plans).map { p ->
    val label = if (p.file.name == "overview.md") "${p.name}/" else p.file.name
    "| [$label](${link(master, p.file)}) | ${p.version ?: "-"} | `${p.status}` |"
}

/**
 * Puts [table] between the plan markers of [text], keeping its line endings. A file without markers gets a
 * `## Plans` section at the end. Returns the new text.
 */
internal fun replacePlansRegion(text: String, table: List<String>): String {
    val nl = if ("\r\n" in text) "\r\n" else "\n"
    val lines = text.split(nl).toMutableList()
    val start = lines.indexOfFirst { START_RE.matches(it) }
    val end = if (start < 0) -1 else (start + 1 until lines.size).firstOrNull { END_RE.matches(lines[it]) } ?: -1
    val block = listOf(PLANS_START) + table + PLANS_END
    if (start >= 0 && end > start) {
        repeat(end - start + 1) { lines.removeAt(start) }
        lines.addAll(start, block)
        return lines.joinToString(nl)
    }
    val body = text.trimEnd()
    return body + nl + nl + "## Plans" + nl + nl + block.joinToString(nl) + nl
}

internal fun hasPlansRegion(text: String) = text.lines().any { START_RE.matches(it) }

/**
 * Writes the plan tables from the plan headers. Each plan goes in its `Workflow:` folder's overview (the newest
 * folder when it names none). An overview that has no plans and no markers is left alone. Returns the files changed.
 */
internal fun syncPlans(notes: Notes): List<File> {
    val plans = notes.planHeaders()
    val folders = notes.versionFolders()
    val latest = folders.lastOrNull()?.name
    val changed = mutableListOf<File>()
    fun write(f: File, table: List<String>) {
        val old = f.readText()
        val new = replacePlansRegion(old, table)
        if (new != old) { f.writeText(new, Charsets.UTF_8); changed += f }
    }
    for (dir in folders) {
        val overview = File(dir, "overview.md").takeIf { it.isFile } ?: continue
        val mine = plans.filter { (it.workflow ?: latest) == dir.name }
        if (mine.isEmpty() && !hasPlansRegion(overview.readText())) continue
        write(overview, overviewTable(overview, mine))
    }
    File(notes.plans, "MASTER_OVERVIEW.md").takeIf { it.isFile }?.let { write(it, masterTables(notes, it, plans)) }
    return changed
}

/** Sets the `Status:` line of a plan to [stage] with [date], keeping the text after it. Adds the line if missing. */
internal fun setPlanStatus(text: String, stage: Stage, date: String): String {
    val nl = if ("\r\n" in text) "\r\n" else "\n"
    val lines = text.split(nl).toMutableList()
    val new = "Status: `${stage.mark}` ($date)"
    val i = lines.take(15).indexOfFirst { Regex("""^\**Status\**:""", RegexOption.IGNORE_CASE).containsMatchIn(it.trim()) }
    if (i >= 0) {
        val rest = lines[i].trim()
            .replace(Regex("""^\**Status\**:\**\s*"""), "")
            .replace(Regex("""^`[^`]*`"""), "")
            .replace(Regex("""^\s*\(\d{4}-\d{2}-\d{2}\)\.?"""), "")
            .replace(Regex("""^\s*\[[ xX~-]\]\s*"""), "")
            .trim()
        lines[i] = when {
            rest.isEmpty() -> new
            rest.first() in "-·—" -> "$new $rest"
            else -> "$new. $rest"
        }
        return lines.joinToString(nl)
    }
    val h = lines.indexOfFirst { it.startsWith("# ") }
    // an old title with the mark in it: `# deps — `[ ]` 0.29.0` → `# deps`
    if (h >= 0) lines[h] = lines[h].replace(Regex("""\s*[—-]+\s*`\[[ xX~-]\][^`]*`.*$"""), "")
    lines.add(h + 1, "")
    lines.add(h + 2, new)
    return lines.joinToString(nl)
}

/** A plan by name, ignoring - and _ and case. */
private fun findPlan(notes: Notes, raw: String): Pair<String, File> {
    val key = raw.lowercase().replace(Regex("[-_\\s]"), "").removeSuffix(".md")
    val all = notes.planFiles()
    return all.firstOrNull { it.first.lowercase().replace(Regex("[-_]"), "") == key }
        ?: all.filter { key in it.first.lowercase().replace(Regex("[-_]"), "") }.singleOrNull()
        ?: throw CliError("No plan '$raw' in ${notes.plans.name}/. artisan list:plans shows them.")
}

internal fun planSetCmd(ctx: Ctx) {
    val notes = ctx.notes
    val p = ctx.project
    val (name, file) = ctx.arg(0)?.let { findPlan(notes, it) } ?: run {
        val plans = sortPlans(notes.planHeaders()).reversed()
        if (plans.isEmpty()) throw CliError("No plans yet. Run: artisan make:plan <name>")
        plans[Ui.pick("Which plan", plans.map { it.name to "${it.version ?: "-"}  `${it.status}`" })].let { it.name to it.file }
    }
    val stage = ctx.arg(1)?.let { s -> Stage.entries.firstOrNull { it.key == s.lowercase() || it.name.equals(s, true) } ?: throw CliError("Stage must be one of: ${Stage.entries.joinToString { it.key }} (got '$s').") }
        ?: Stage.entries[Ui.pick("Stage of $name", Stage.entries.map { it.key to "`${it.mark}` ${it.what}" })]
    val old = file.readText()
    val new = setPlanStatus(old, stage, LocalDate.now().toString())
    if (new != old) file.writeText(new, Charsets.UTF_8)
    Ui.say("${p.rel(file)}: `${stage.mark}`", Tone.OK)
    planSyncCmd(ctx)
}

internal fun planSyncCmd(ctx: Ctx) {
    shelvePlans(ctx.notes).forEach { (from, to) -> Ui.say("Moved ${from.name} to ${ctx.project.rel(to.parentFile)}/", Tone.OK) }
    reportSync(ctx, syncPlans(ctx.notes))
}

private fun reportSync(ctx: Ctx, changed: List<File>) {
    if (changed.isEmpty()) Ui.say("Plan tables already up to date.", Tone.DIM)
    else changed.forEach { Ui.say("Updated ${ctx.project.rel(it)}", Tone.OK) }
}
