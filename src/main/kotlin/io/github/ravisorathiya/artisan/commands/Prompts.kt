package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Cancelled
import io.github.ravisorathiya.artisan.core.Clipboard
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Fuzzy
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/*
 * artisan prompt: what to paste in an AI agent. A health issue with its lines and rules, or what a screen, a module or
 * the app is made of, with the skills for the job and the checks that prove it. The dashboard shows the same texts and
 * joins the issues itself (dashboard/prompt.js); HealthFixTest compares the two.
 */

/** In place of a value only the developer has. */
internal const val ASK = "<ASK>"
/** In place of a password or a token. */
private const val HIDDEN = "<HIDDEN>"

/** A rule at the end of a prompt. [needs]: only when the issues' text has this. [group]: only for more than one issue. */
@Serializable
internal class PromptRule(val text: String, val needs: String = "", val group: Boolean = false)

/** What every fix prompt shares. [head] has {issues} and {time} to fill in. */
@Serializable
internal class PromptParts(val head: String, val rules: List<PromptRule>)

internal fun appTitle(p: Project): String =
    (runCatching { appName(p) }.getOrNull() ?: p.root.name) + p.packageName?.let { " ($it)" }.orEmpty()

private const val READ_ON = "artisan read this from the code on {time}. If a line has moved, find it by its text."

internal fun promptParts(p: Project) = PromptParts(
    "Fix {issues} in the Android app ${appTitle(p)}. Work from the project's root folder.\n$READ_ON",
    listOf(
        PromptRule("Change only what these issues need. Keep the file's own style."),
        PromptRule("Where it says Option A and Option B, do one of them: the one the code supports. If the code doesn't tell, ask me.", "Option B:"),
        PromptRule("$ASK is a value only I have. Never invent it and never write $ASK in a file: leave that line as it is, do the rest, then ask me for the values.", ASK),
        PromptRule("$HIDDEN stands for a secret. Leave that value as it is.", HIDDEN),
        PromptRule("Ask me once if this is a release build before you change the switches \"not ready for a release\": a daily build needs the other values.", "isn't ready for a release", group = true),
        PromptRule("When done, run the checks above. Then tell me what changed and what is left."),
    ),
)

/** The issues as one prompt. */
internal fun fixPrompt(parts: PromptParts, issues: List<HealthIssue>, time: String = promptTime()): String {
    val body = issues.mapIndexed { i, h -> "## ${i + 1}. ${h.what}\n${h.prompt}" }.joinToString("\n\n")
    val head = parts.head.replaceFirst("{issues}", if (issues.size == 1) "1 issue" else "${issues.size} issues").replaceFirst("{time}", time)
    val rules = parts.rules.filter { it.needs in body && (!it.group || issues.size > 1) }
    return "$head\n\n$body\n\n## Rules\n" + rules.joinToString("\n") { "- ${it.text}" }
}

internal fun promptTime(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

/** [issues] with the prompt of each one. Call it after withGuides. */
internal fun withPrompts(p: Project, issues: List<HealthIssue>): List<HealthIssue> = issues.map { it.copy(prompt = issuePrompt(it, skillFor(p, it.area))) }

// ---------- one issue ----------

/** The skill that has the rules for an area (names from AGENT_SKILLS). */
internal val AREA_SKILLS = mapOf(
    "Release" to "release-build", "Ads" to "ads", "Events" to "analytics-events", "Routes" to "navigation",
    "Container" to "container", "Modules" to "feature",
)

/** Where the project keeps a skill: an agent's own folder, else the :ai workspace. Null: it has no copy. */
internal fun skillPath(p: Project, name: String): String? {
    val s = AGENT_SKILLS.first { it.name == name }
    val places = SkillAgent.entries.map { it.file(p.root, s) } + listOfNotNull(p.notes?.dir?.let { File(it, "skill/${s.template}.md") })
    return places.firstOrNull { it.isFile }?.let { p.rel(it) }
}
private fun skillFor(p: Project, area: String): String? = AREA_SKILLS[area]?.let { skillPath(p, it) }

/** The generator behind a skill whose module the app doesn't have yet. */
private val MADE_BY = mapOf("database" to "make:database", "network" to "make:network", "ads" to "make:ads", "wire-ad" to "make:ads", "analytics-events" to "make:firebase", "remote-keys" to "make:firebase")

/** What [task] says it needs, the clearest first (SKILL_WORDS). */
internal fun skillsNamed(task: String): List<String> =
    SKILL_WORDS.mapValues { (_, words) -> Regex("""\b(?:$words)""", RegexOption.IGNORE_CASE).findAll(task).count() }
        .filterValues { it > 0 }.entries.sortedByDescending { it.value }.map { it.key }

/** The part of a prompt that says how: the skills for the task's words, then [usual], three at most. */
private fun howTo(p: Project, usual: List<String>, task: String, screen: String = ""): List<String> {
    val named = skillsNamed(task)
    val paths = (named + usual).distinct().mapNotNull { n -> skillPath(p, n)?.let { n to it } }.take(3)
        .ifEmpty { listOfNotNull(skillPath(p, "app-map")?.let { "app-map" to it }) }
    val missing = named.filter { n -> n in MADE_BY && !AGENT_SKILLS.first { it.name == n }.applies(p) }.mapNotNull { MADE_BY[it] }.distinct()
    return (if (paths.isEmpty()) emptyList() else listOf("", "## Skills for this job") + paths.map { (n, path) -> "- ${if ("artisan-$n" in path) "artisan-$n" else n}: $path" }) +
        casesToCover(p, "$screen $task") +
        listOf("", "## Rules") + missing.map { "- The app doesn't have this part yet: run artisan $it first." } +
        "- Read these files before you change them, and keep their style." +
        "- Need a new screen, module or setup? Look for a command before you write it by hand: artisan find <words>"
}

/** The files of edge cases for this job. Nothing in a project without them. */
private fun casesToCover(p: Project, text: String): List<String> {
    if (casesDir(p) == null) return emptyList()
    val files = caseFilesFor(p, text)
    return listOf("", "## Edge cases to cover") +
        files.map { "- ${it.title}: ${it.cases.size} cases in ${p.rel(it.file!!)}" } +
        listOfNotNull(kindToAdd(p, text)?.let { "- This kind of app has its own cases, not here yet: run artisan make:cases ${it.slug} first, then read them." }) +
        if (files.isEmpty()) "- Find the ones for this job, before you write the code: artisan list:cases <words>"
        else "- Read them before you write the code, cover the ones that apply, and name their ids when you are done. More: artisan list:cases <words>"
}

private fun whenDone(i: HealthInput, extra: String? = null): List<String> = listOfNotNull(
    extra?.let { "- Run artisan $it." },
    "- A new text goes in every language: artisan check:strings".takeIf { _ -> i.strings.any { it.per.isNotEmpty() } },
    "- A new event gets its row in event.md: artisan check:events".takeIf { i.events != null },
    "- Tell me what changed and what is left.",
).let { listOf("", "## When done") + it }

/** What the lines alone don't tell an agent: who knows the missing value, and what to be careful with. */
private fun advice(fault: Fault?): String = when (fault) {
    is Fault.NoActivity -> "YourActivity is a placeholder: find the screen this route was meant for."
    is Fault.Circle -> "Move code, don't change what it does."
    is Fault.Unused -> "Ask me before you delete a module."
    is Fault.Events -> when (fault.kind) {
        "not in event.md" -> "\"where in the code\" and \"when it fires\" are placeholders: read the code around each event and write a few plain words."
        "not in the code" -> "Search the code for each name first: a call can build its name while the app runs."
        else -> "screen_thing_action is a placeholder. Suggest the new names and wait for my yes before you rename: a released event loses its history in Firebase."
    }
    is Fault.Hidden -> "Ask me which screen should show it, or if it can go."
    is Fault.Missing -> "Write real translations, not the English text. Keep placeholders like %1\$s, \\n and the tags as they are. With many texts, Option A is quicker: run it, then translate the lines it marked and take the marks away."
    Fault.Waiting -> "\"..., in xx\" is a placeholder: write the real translation. Keep placeholders like %1\$s, \\n and the tags as they are."
    is Fault.Giant -> "Tell me how you would split it before you move code. What the app does must stay the same."
    is Fault.Comments -> "Do the ones the code makes clear. Leave the others and list them for me."
    is Fault.NoRoute -> "Add a route only to a screen that another module has to open. When there is none, change nothing and say so."
    else -> ""
}

/** Only the developer has these: ids from AdMob. */
private fun onlyDeveloperKnows(fault: Fault?) = fault is Fault.LiveIds || fault is Fault.Switch

/** The command that lists what didn't fit. */
private fun wholeList(fault: Fault?): String? = when (fault) {
    is Fault.LiveIds -> "list:keys"
    is Fault.Events -> "check:events"
    is Fault.Missing -> "check:strings ${fault.lang}"
    Fault.Waiting -> "check:strings -v"
    is Fault.Comments -> "list:todo -v"
    else -> null
}

internal fun issuePrompt(i: HealthIssue, skill: String?): String {
    val out = mutableListOf<String>()
    val guide = i.guide
    if (guide == null) {
        out += "Where: ${i.where}"
        out += "Fix: ${i.fix}"
    } else {
        out += "Why: ${guide.why}"
        // the steps that go together; "or" starts another way
        val ways = mutableListOf<MutableList<FixStep>>()
        guide.steps.forEach { s -> if (s.or || ways.isEmpty()) ways += mutableListOf<FixStep>(); ways.last() += s }
        ways.forEachIndexed { w, steps ->
            if (ways.size > 1) out += "\nOption ${'A' + w}:"
            steps.forEachIndexed { n, s -> out += stepText(s, if (steps.size > 1) "${n + 1}. " else "", i.fault) }
        }
    }
    // artisan can write some event rows and routes in full: then no placeholder is left to explain
    val filled = guide != null && guide.steps.flatMap { it.code }.none { it.fill.isNotEmpty() }
    val pointless = filled && (i.fault is Fault.NoActivity || (i.fault as? Fault.Events)?.kind == "not in event.md")
    advice(i.fault).takeIf { it.isNotEmpty() && !pointless }?.let { out += "Note: $it" }
    skill?.let { out += "The rules for this part of the app, if something is unclear: $it" }
    out += "Check: artisan ${guide?.check ?: "check:health"}"
    return out.joinToString("\n").replace("•••", HIDDEN)
}

private fun stepText(s: FixStep, number: String, fault: Fault?): String {
    val out = mutableListOf(number + s.title + if (s.file.isEmpty()) "" else ": ${s.file}" + if (s.line > 0) ":${s.line}" else "")
    if (s.command.isNotEmpty()) out += "Run: artisan ${s.command}"
    if (s.note.isNotEmpty()) out += s.note
    if (s.code.isNotEmpty()) out += codeText(s.code, onlyDeveloperKnows(fault))
    // "and 3 more texts. Do these, run the check...": the rest of the sentence is about the page
    if (s.more.isNotEmpty()) out += s.more.substringBefore(". ").replaceFirstChar { it.uppercase() } + wholeList(fault)?.let { ". The whole list: artisan $it" }.orEmpty()
    return out.joinToString("\n")
}

/** The lines as a diff, or with a > at the ones to look at when nothing is replaced. */
private fun codeText(code: List<CodeLine>, ask: Boolean): String {
    val diff = code.any { it.kind == Kind.OUT || it.kind == Kind.IN }
    val lines = code.map { l ->
        when (l.kind) {
            Kind.SAME -> " ${l.text}"
            Kind.OUT -> "-${l.text}"
            Kind.IN -> "+" + if (ask && l.fill.isNotEmpty()) l.text.replace(l.fill, ASK) else l.text
            Kind.MARK -> (if (diff) "!" else ">") + "${l.text}   // line ${l.n}" + if (l.note.isEmpty()) "" else ", ${l.note}"
            Kind.GAP -> if (diff) "@@" else " ..."
        }
    }
    // longer than any fence in the code itself
    val longest = lines.flatMap { Regex("`{3,}").findAll(it).map { m -> m.value.length } }.maxOrNull() ?: 2
    val fence = "`".repeat(longest + 1)
    return "$fence${if (diff) "diff" else ""}\n${lines.joinToString("\n")}\n$fence"
}

// ---------- which issues ----------

private val AREAS = listOf("Release", "Ads", "Container", "Routes", "Modules", "Events", "Languages", "Code")

/** The issues [name] means: an area, one issue by its id, or all of them when it's empty. */
internal fun issuesNamed(issues: List<HealthIssue>, name: String): List<HealthIssue> {
    if (name.isEmpty()) return issues
    issues.firstOrNull { it.id.equals(name, ignoreCase = true) }?.let { return listOf(it) }
    if (AREAS.any { it.equals(name, ignoreCase = true) }) return issues.filter { it.area.equals(name, ignoreCase = true) }
    throw CliError("No area or issue called '$name'. If it was an issue, it may be fixed.\nAreas: ${AREAS.joinToString(", ") { it.lowercase() }}\nIssues now: ${issues.joinToString(", ") { it.id }.ifEmpty { "none" }}")
}

/** The ones worth an agent's time: "good to know" goes along only when it was asked for by [name] and nothing else is there. */
internal fun issuesToFix(issues: List<HealthIssue>, name: String): List<HealthIssue> =
    issuesNamed(issues, name).let { all -> all.filter { it.level != Level.NOTE }.ifEmpty { if (name.isEmpty()) emptyList() else all } }

// ---------- a screen, a module ----------

private fun workOn(p: Project, what: String) =
    "You will work on ${what}the Android app ${appTitle(p)}. Work from the project's root folder.\nartisan read this from the code on {time}.\n"

/** What to know before working on each screen and module, by its name. Each ends with "Task: " and [task]. */
internal fun contexts(p: Project, i: HealthInput, issues: List<HealthIssue>, task: String = ""): Map<String, String> {
    val files = p.modules.associate { m -> m.name to sourceFiles(m, listOf(glob("*.kt"), glob("*.java"), glob("*.xml"))) }
    /** The file of a class or a layout: in the screen's own module, else anywhere. */
    fun find(module: String, vararg names: String): String? =
        (files[module].orEmpty().firstOrNull { it.name in names } ?: files.values.flatten().firstOrNull { it.name in names })?.let { p.rel(it) }
    fun head(what: String) = workOn(p, "$what in ")
    fun line(label: String, words: List<String>) = if (words.isEmpty()) null else "- $label: ${words.joinToString(", ")}"
    fun path(label: String, name: String?, file: String?) = name?.let { "- $label: $it" + file?.let { f -> " in $f" }.orEmpty() }
    fun open(list: List<HealthIssue>) = if (list.isEmpty()) emptyList() else listOf("", "Open issues here (the fix: artisan prompt <id>):") + list.map { "- ${it.id}: ${it.what}" }
    fun ending(skills: List<String>, screen: String = "") = howTo(p, skills, task, screen) + whenDone(i) + listOf("", "Task: $task")
    val uses = i.modules.associate { it.name to it.uses }

    val screens = i.screens.associate { s ->
        val route = i.routes?.firstOrNull { it.activity == s.name }
        val mine = issues.filter { h -> h.level != Level.NOTE && (h.where == s.name || h.where.substringBefore(".kt:") + ".kt" == s.file || Regex("""\b${Regex.escape(s.name)}\b""").containsMatchIn(h.what)) }
        s.name to (listOfNotNull(
            head("the screen ${s.name}"), "## ${s.name}",
            "- Activity: ${s.file} (${s.lines} lines)",
            path("ViewModel", s.viewModel, s.viewModel?.let { find(s.module, "$it.kt", "$it.java") }),
            if (s.layout == "Compose") "- Layout: Jetpack Compose" else path("Layout", s.layout, s.layout?.let { find(s.module, "$it.xml") }),
            "- Module: ${s.module}" + uses[s.module].orEmpty().let { if (it.isEmpty()) "" else ", uses ${it.joinToString(", ")}" },
            route?.let { r -> "- Opens with: open(Routes.${r.route})" },
            route?.let { line("Needs", it.needs) }, route?.let { line("Opens only when", it.onlyWhen) }, route?.let { line("Behind the guard", it.guards) },
            if (s.launcher) "- It starts the app" else null,
            line("Opened from", i.screens.filter { s.name in it.opens }.map { it.name }), line("Opens", s.opens),
            line("Ads", s.ads), line("Events", s.events), line("Sets these screen pipes", s.pipes),
        ) + open(mine) + ending(listOfNotNull("feature", "ads".takeIf { s.ads.isNotEmpty() }, "theme"), s.name)).joinToString("\n")
    }
    val modules = i.modules.associate { m ->
        val dir = p.modules.firstOrNull { it.name == m.name }
        val mine = issues.filter { it.level != Level.NOTE && it.id.startsWith("module-${m.name}-") }
        m.name to (listOfNotNull(
            head("the module ${m.name}"), "## ${m.name}",
            dir?.let { "- Folder: ${p.rel(it.dir)} (${m.files} Kotlin files, ${m.lines} lines)" },
            dir?.buildFile?.let { "- Build file: ${p.rel(it)}" },
            dir?.let { File(it.dir, "README.md") }?.takeIf { it.isFile }?.let { "- How to use it: ${p.rel(it)}" },
            line("Uses", m.uses), line("Used by", m.usedBy),
            line("Its screens", i.screens.filter { it.module == m.name }.map { it.name }),
            i.bindings?.filter { it.module == m.name }?.let { b -> line("Gives the container", b.map { it.type }) },
        ) + open(mine) + ending(listOf("feature", "container"))).joinToString("\n")
    }
    return modules + screens
}

/** For a task that isn't about one screen: the app's screens and modules, and the skills. [area]: the part it is about. */
internal fun appContext(p: Project, i: HealthInput, task: String, area: String? = null): String {
    val screens = i.screens.map { "- ${it.name}: ${it.file}" }
    val modules = i.modules.map { it.name }
    val all = listOf(workOn(p, ""), "## The app") +
        (if (modules.isEmpty()) emptyList() else listOf("- Modules: ${modules.joinToString(", ")}")) +
        (if (screens.isEmpty()) emptyList() else listOf("", "## Its screens") + screens.take(APP_SCREENS)) +
        (if (screens.size > APP_SCREENS) listOf("- And ${screens.size - APP_SCREENS} more: artisan list:screens") else emptyList()) +
        (if (screens.isEmpty()) emptyList() else listOf("", "One screen in full: artisan prompt <screen>")) +
        howTo(p, listOfNotNull(area?.let { AREA_SKILLS[it] }), task) + whenDone(i, area?.let { "check:health ${it.lowercase()}" }) + "" + "Task: $task"
    return all.joinToString("\n")
}

/** The most screens [appContext] names. */
private const val APP_SCREENS = 25

// ---------- artisan prompt ----------

/** What the first word of `artisan prompt` can mean. */
internal sealed interface About {
    object Everything : About
    class Issue(val id: String) : About
    class Area(val name: String) : About
    /** A screen or a module, by its key in [contexts]. */
    class Part(val name: String) : About
}

private fun plainName(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
private fun shortScreen(name: String) = name.removeSuffix("Activity").removeSuffix("Fragment").ifEmpty { name }

/** Every meaning of [word], from the first of these that has one: an issue, an area, a screen, a module. */
internal fun meanings(word: String, i: HealthInput, issues: List<HealthIssue>): List<About> {
    if (word.equals("all", ignoreCase = true)) return listOf(About.Everything)
    issues.firstOrNull { it.id.equals(word, ignoreCase = true) }?.let { return listOf(About.Issue(it.id)) }
    AREAS.firstOrNull { it.equals(word, ignoreCase = true) }?.let { return listOf(About.Area(it)) }
    fun named(names: List<String>, short: (String) -> String): List<About> =
        (names.filter { it.equals(word, ignoreCase = true) }.ifEmpty { names.filter { plainName(it) == plainName(word) || plainName(short(it)) == plainName(word) } })
            .distinct().map { About.Part(it) }
    if (plainName(word).isEmpty()) return emptyList()
    return named(i.screens.map { it.name }, ::shortScreen).ifEmpty { named(i.modules.map { it.name }) { it.substringAfterLast(':') } }
}

/** The names a mistyped [word] could stand for, the closest first. */
internal fun closeTo(word: String, i: HealthInput, issues: List<HealthIssue>): List<String> {
    val names = AREAS.map { it.lowercase() } + i.screens.map { it.name } + i.modules.map { it.name } + issues.map { it.id }
    val w = word.lowercase()
    fun off(name: String) = listOf(name, shortScreen(name), name.substringAfterLast(':')).minOf { Fuzzy.distance(w, it.lowercase()) }
    return names.distinct().filter { off(it) <= (if (w.length <= 4) 1 else 2) || (w.length >= 3 && w in it.lowercase()) }.sortedBy(::off).take(5)
}

/** The words after `artisan prompt`: what it is about (null: the whole app) and the task. */
internal class Asked(val about: About?, val task: String)

internal fun asked(args: List<String>, i: HealthInput, issues: List<HealthIssue>, choose: (List<About.Part>) -> About.Part): Asked {
    val whole = args.joinToString(" ").trim()
    fun one(found: List<About>): About? = if (found.size > 1) choose(found.filterIsInstance<About.Part>()) else found.firstOrNull()
    // an id can have a space in it (a file's path)
    one(meanings(whole, i, issues))?.let { return Asked(it, "") }
    val first = args.first()
    one(meanings(first, i, issues))?.let { return Asked(it, args.drop(1).joinToString(" ").trim()) }
    // one word, or a name before a quoted task: a name that isn't there. Anything else is a sentence.
    if (' ' !in whole || (' ' !in first && args.size == 2 && ' ' in args[1])) {
        val near = closeTo(first, i, issues)
        throw CliError("Nothing here is called '$first'." +
            (if (near.isEmpty()) "" else "\nDid you mean: ${near.joinToString(", ")}") +
            "\nGive it a screen, a module, an area (${AREAS.joinToString(", ") { it.lowercase() }}), an issue's id, or the task in quotes. All to fix: artisan prompt all")
    }
    return Asked(null, whole)
}

/** The prompt for [a], or null when there is nothing to fix. */
internal fun promptFor(p: Project, input: HealthInput, issues: List<HealthIssue>, a: Asked, time: String = promptTime()): String? {
    fun fix(name: String) = issuesToFix(issues, name).takeIf { it.isNotEmpty() }?.let { list ->
        fixPrompt(promptParts(p), withPrompts(p, withGuides(p, input, list)), time) + if (a.task.isEmpty()) "" else "\n\nAlso: ${a.task}"
    }
    return when (val about = a.about) {
        null -> appContext(p, input, a.task).replaceFirst("{time}", time)
        About.Everything -> fix("")
        is About.Issue -> fix(about.id)
        is About.Area -> if (a.task.isEmpty()) fix(about.name) else appContext(p, input, a.task, about.name).replaceFirst("{time}", time)
        is About.Part -> contexts(p, input, issues, a.task).getValue(about.name).replaceFirst("{time}", time)
    }
}

/** `artisan prompt` without a word, for a person: what is it for? */
private fun askWhat(input: HealthInput, issues: List<HealthIssue>): Asked {
    fun n(list: List<HealthIssue>) = "${list.size} issue${if (list.size == 1) "" else "s"}"
    val hard = issues.filter { it.level != Level.NOTE }
    val items = mutableListOf<Triple<String, String, () -> Asked>>()
    if (hard.isNotEmpty()) items += Triple("Fix everything", n(hard)) { Asked(About.Everything, "") }
    AREAS.forEach { area -> hard.filter { it.area == area }.takeIf { it.isNotEmpty() }?.let { l -> items += Triple("Fix: ${area.lowercase()}", n(l)) { Asked(About.Area(area), "") } } }
    val screens = input.screens.map { it.name }.distinct()
    if (screens.isNotEmpty()) items += Triple("A screen", screens.take(3).joinToString(", ") { shortScreen(it) } + if (screens.size > 3) " and ${screens.size - 3} more" else "") {
        Asked(About.Part(screens[Ui.pick("Which screen?", input.screens.distinctBy { it.name }.map { it.name to it.module })]), "")
    }
    items += Triple("Something else", "you describe it") {
        Asked(null, Ui.ask("What should your agent do?", hint = "One sentence is enough").ifEmpty { throw Cancelled })
    }
    return items[Ui.pick("What is it for?", items.map { it.first to it.second })].third()
}

/** Lines of a prompt a terminal shows; all of it is on the clipboard. */
private const val SHOWN = 40

/** A person gets it on the clipboard and sees it; a pipe or an agent gets the text and nothing else. */
private fun handOver(text: String) {
    if (!Ui.interactive || Ui.plain) {
        // UTF-8, whatever this computer's own encoding is
        System.out.flush()
        java.io.FileOutputStream(java.io.FileDescriptor.out).write((text + "\n").toByteArray())
        return
    }
    val copied = Clipboard.copy(text)
    val lines = text.lines()
    val show = if (copied && lines.size > SHOWN + 5) SHOWN else lines.size
    Ui.say()
    var code = false
    lines.take(show).forEach { l ->
        val fence = l.startsWith("```")
        if (fence) code = !code
        Ui.say(l, when {
            fence -> Tone.DIM
            code -> when (l.firstOrNull()) { '-' -> Tone.BAD; '+' -> Tone.OK; '>', '!' -> Tone.WARN; else -> null }
            l.startsWith("## ") -> Tone.STRONG
            l.startsWith("Task:") || l.startsWith("Note:") -> Tone.WARN
            else -> null
        })
    }
    if (show < lines.size) Ui.say("... and ${lines.size - show} more lines, all copied.", Tone.DIM)
    Ui.say()
    if (copied) Ui.say("Copied, ${lines.size} lines. Paste it in your agent.", Tone.OK)
    else Ui.say("Couldn't reach the clipboard: select the text above, or send it to a file: artisan prompt ... > prompt.md", Tone.WARN)
}

internal fun registerPrompt() {
    Registry.add(
        "prompt", "prompt [screen|module|area|issue|tests|all] [\"task\"]",
        "A prompt for your AI agent, copied: the files, the skills and the checks for a task, or the exact fix of an issue",
        choices = listOf("all" to "everything check:health wants fixed", "tests" to "what failed in the last artisan test, and the code to fix") + AREAS.map { it.lowercase() to "what is wrong with the ${it.lowercase()}, and the fix" },
    ) { promptCommand(it) }
}

private fun promptCommand(ctx: Ctx) {
    val p = ctx.project
    // the last artisan test: `tests`, or `test:EditorViewModelTest`
    ctx.arg(0)?.takeIf { it.equals("tests", ignoreCase = true) || it.startsWith("test:", ignoreCase = true) }?.let { what ->
        val text = testPrompt(p, what, ctx.args.drop(1).joinToString(" "))
        if (text == null) System.err.println("Nothing failed in the last run. Run them again: artisan test") else handOver(text)
        return
    }
    val failed = linkedMapOf<String, String>()
    val input = healthInput(p) { part, e -> failed[part] = e.message ?: e.javaClass.simpleName }
    val issues = healthIssues(input)
    var a = when {
        ctx.args.isNotEmpty() -> asked(ctx.args, input, issues) { found ->
            if (!Ui.canAsk) throw CliError("'${ctx.args.first()}' is more than one: ${found.joinToString(", ") { it.name }}. Use the full name.")
            found[Ui.pick("Which one?", found.map { f -> f.name to if (f.name.startsWith(":")) "a module" else "a screen" })]
        }
        Ui.canAsk -> askWhat(input, issues)
        else -> Asked(About.Everything, "")
    }
    if (a.about is About.Part && a.task.isEmpty() && Ui.canAsk) a = Asked(a.about, Ui.ask("What should your agent do?", hint = "Enter = I'll write it in the agent"))
    val text = promptFor(p, input, issues, a)
    // on stderr: only the prompt goes in a pipe
    failed.forEach { (part, why) -> System.err.println("Couldn't read the $part: $why") }
    if (text == null) {
        val area = (a.about as? About.Area)?.name?.lowercase()
        System.err.println("Nothing to fix${area?.let { " in $it" }.orEmpty()}. For something new: artisan prompt ${area?.let { "$it " }.orEmpty()}\"what you want\"")
        return
    }
    handOver(text)
    if (Ui.interactive && !Ui.plain && AGENT_SKILLS.none { skillPath(p, it.name) != null }) Ui.say("  Give your agent this app's rules too, once: artisan install:skills", Tone.DIM)
}

// ---------- the next step, after a generator and a check ----------

private var next: String? = null

/** A generator is done: `artisan prompt [words]` is how an agent goes on. Main prints it last. */
internal fun suggestPrompt(words: String) { next = words }

/** For a person only: an agent that ran the generator is already on it. */
internal fun saySuggestedPrompt() {
    next?.takeIf { Ui.interactive && !Ui.plain }?.let { Ui.say("Your agent can take it from here:  artisan prompt $it", Tone.INFO) }
}

/** A check found something: the command that gives an agent the fix. */
internal fun sayFixPrompt(area: String) = Ui.say("  Hand it to your agent: artisan prompt $area", Tone.DIM)
