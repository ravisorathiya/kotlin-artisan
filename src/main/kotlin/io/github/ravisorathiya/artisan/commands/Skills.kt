package io.github.ravisorathiya.artisan.commands

import com.github.ajalt.mordant.rendering.TextStyle
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * install:skills: the :ai workspace's skills (templates/ai/skill/), copied into the project's own agent folders so
 * Claude Code, Codex and Cursor load them by themselves. Only the skills for what the project has (an ads skill when
 * the ads module is there). Project level only, never the user's global folders. Same managed-marker rule as
 * make:ai --refresh-skills: an unedited file is refreshed, an edited one gets the new text next to it as `.new`.
 */

/** One skill an agent can install: [template] is templates/ai/skill/<template>.md. */
internal class AgentSkill(val name: String, val template: String, val description: String, val applies: (Project) -> Boolean)

private fun hasApp(p: Project) = ModuleKind.BOOTSTRAP.existsIn(p) || ModuleKind.BASE.existsIn(p)
private fun hasFirebase(p: Project) = ModuleKind.FIREBASE.existsIn(p)
private fun hasAds(p: Project) = ModuleKind.ADS.existsIn(p)
private fun hasContainer(p: Project) = p.modules.any { it.name == ":domain" }
private fun hasConfig(p: Project) = ModuleKind.CONFIG.existsIn(p)
private fun hasDatabase(p: Project) = databaseModule(p) != null
private fun hasBase(p: Project) = ModuleKind.BASE.existsIn(p)
private fun hasWorkspace(p: Project) = File(p.root, Project.AI_WORKSPACE).isDirectory
private fun hasCases(p: Project) = File(p.root, "${Project.AI_WORKSPACE}/$CASES_INDEX").isFile

internal val AGENT_SKILLS = listOf(
    AgentSkill("artisan", "artisan",
        "Use first, before writing files by hand, whenever the task is to make, create, add, scaffold, generate, set up, show, list, check, manage, build, release or remove something in this Android project (a screen, feature, module, database, network, ads, Firebase, language, guard, APK), or to run the app on a phone: there is probably an artisan command for it.") { true },
    AgentSkill("app-map", "app_map",
        "Read first in this app: its layers and modules, the start-up order, adding a screen, and where each kind of code goes.", ::hasApp),
    AgentSkill("feature", "feature",
        "Use for a new screen or feature (make:screen, make:feature), opening another module's screen through routes, a repository (the Container, a ServiceProvider), or a ViewModel's SavedStateHandle.", ::hasApp),
    AgentSkill("container", "container",
        "Use when code needs something another module makes (a repository, the database, the API): bind it in the module's ServiceProvider, listed in Providers.kt, and take it as a constructor parameter. No DI library.", ::hasContainer),
    AgentSkill("screen-pipeline", "screen_pipeline",
        "Use when a screen should behave differently at the Activity or window level (orientation, window flags, bars, insets, Back, picture-in-picture, privacy, brightness, idle timeout): a ScreenConfig setting and a pipe, added with artisan make:pipe. Never an if in BaseActivity.", ::hasBase),
    AgentSkill("navigation", "navigation",
        "Use when opening a screen from another module, adding a screen, or deciding who may open it: app/navigation/routes.kt (Routes.X opens XActivity::class), open(Routes.X, \"id\" to id), needs, onlyWhen a flag, and guards (artisan make:guard). Read routes.kt first.", ::hasBase),
    AgentSkill("flags", "flags",
        "Use when a feature should ship off, roll out to some users, or be switched off remotely: one line in config/features.kt (val X by flag(false)), read with .isOn; Remote Config and artisan app:flag turn it on.", ::hasConfig),
    AgentSkill("bootstrap", "bootstrap",
        "Use for anything the core modules already do: an event, a log, a remote flag, an ad, share / rate, an in-app update or review, a small helper, or the Bootstrap chain in App.kt.", ::hasApp),
    AgentSkill("new-battery", "new_battery",
        "Use when the app needs something no core module does yet (an SDK, payments, reminders, maps, chat): a new core module. Says where everything goes, from the layer and the config to the Bootstrap step and the tests; what it does is yours.", ::hasApp),
    AgentSkill("figma-screen", "figma_screen",
        "Use when a screen is built from a Figma design, made to match one, or checked against one: read every layer (Figma MCP or the REST API with FIGMA_ACCESS_TOKEN), map it onto the theme roles, text styles and ScreenConfig in the screen's own toolkit (XML views or Compose), run it on a phone, and compare the screenshot with the Figma export (scripts/figma_compare.py) until only rendering differences are left.", ::hasApp),
    AgentSkill("theme", "theme",
        "Use for a colour in a layout, drawable or code, light / dark mode, or a rebrand (?attr/app*, app_colors.xml).", ::hasApp),
    AgentSkill("firebase", "firebase_module",
        "Use for anything Firebase: a remote key, ad unit or ad switch (AdsConstant), events, Crashlytics, push, a new Firebase product, versions.", ::hasFirebase),
    AgentSkill("analytics-events", "analytics_events",
        "Use when you add, rename or remove a firebaseEvent call, or wire analytics into new code.", ::hasFirebase),
    AgentSkill("logging", "logging",
        "Use for any code you write or change: which log call, where to log, what never goes in a log, the logging switches (config/logging.kt).", ::hasFirebase),
    AgentSkill("ads", "ads",
        "Use for any ad: a banner or native placement, the More Apps fallback, the interstitial, app open, splash (the ads module).", ::hasAds),
    AgentSkill("wire-ad", "wire_ad",
        "Use to place an ad in a screen, step by step: the keys, the AdPlacements line, the layout slot, the call.", ::hasAds),
    AgentSkill("workflow", "workflow",
        "Use by yourself, without being asked, when work starts, changes stage or ends: a plan per feature, artisan plan:set, bug lists, release folders in the :ai workspace. You keep it, not the developer.", ::hasWorkspace),
    AgentSkill("edge-cases", "edge_cases",
        "Use before you build or change anything a user can touch (a screen, search, list, selection, dialog, bottom sheet, permission, ad, notification, offline behaviour), and when a bug is fixed: the workspace's library of edge cases by area (artisan list:cases), which ones to cover, and how.", ::hasCases),
    AgentSkill(UPDATE_SKILL, "project_update",
        "Use when this project moves to a newer artisan: after artisan self:update or artisan project:update, when .new files sit next to edited ones, or when asked to update, migrate or catch up with artisan. Holds what changed since the project's version and the steps left to do.", ::hasArtisanCode),
    AgentSkill("permission", "permission",
        "Use when a screen asks for runtime permissions: ask, first deny, second deny, back, Settings, with events.") { true },
    AgentSkill("crash-hardening", "crash_hardening",
        "Use when a Crashlytics or Play Console stack trace comes in, or a screen must be made crash-safe.") { true },
    AgentSkill("r8-keep", "r8_keep",
        "Use when you write a class read by reflection (a Gson / Moshi / Firestore model, an enum read by name) or a crash happens only in the release build: @Keep on the class, the mapping file.") { true },
    AgentSkill("network", "network",
        "Use when code fetches data from a server: a Retrofit API, @Keep response classes, a repository with safeCall, ApiResult errors on screen (the network module).", ::hasNetwork),
    AgentSkill("database", "database",
        "Use when the app keeps data on the phone: a new table (artisan make:database), a column and its Migration, a DAO query, a repository over a table, a test with an in-memory database (Room, one AppDatabase in the container).", ::hasDatabase),
    AgentSkill("remote-keys", "remote_keys",
        "Use when you add or read a Remote Config key in AdsConstant: .isOn for switches, clamped numbers, checked URLs and JSON, legacyKeys for renames, so a console value can't break the app.", ::hasFirebase),
    AgentSkill("dependency-update", "dependency_update",
        "Use to update libraries (Firebase BOM, AdMob, AndroidX, others) without breaking the build: one group at a time, compileSdk checks, build after each, roll back what fails.") { true },
    AgentSkill("upgrade", "upgrade",
        "Use to move AGP, Gradle, Kotlin, KSP or the JDK, or to raise compileSdk / targetSdk: the compatibility order and the behaviour changes per Android level.") { true },
    AgentSkill("release-build", "release_build",
        "Use for a release APK or AAB: versionCode, the release switches (config/app.kt), live ad ids, signing from the :ai release folder, artisan make:aab / make:apk, testing the build that ships.") { true },
    AgentSkill("testing", "testing",
        "Use to write unit tests for a screen's ViewModel: fake repositories, SavedStateHandle, the Main dispatcher rule, reading the event Channel.", ::hasApp),
)

/**
 * The words in a task that ask for a skill (starts of words, `|` between them): `artisan prompt gallery "keep
 * favourites"` names the database skill. A skill without a line is found by its area or its screen only.
 */
internal val SKILL_WORDS = mapOf(
    "new-battery" to "batter(y|ies)\\b|new (core )?module|sdk\\b|billing|in-app purchase|payment|subscription|reminders?\\b|support chat|google maps",
    "wire-ad" to "ads?\\b|advert|banner|native ad|interstitial",
    "database" to "database|room\\b|tables?\\b|dao|offline|favou?rit|history|remember|keep ",
    "network" to "api\\b|server|backend|retrofit|download|fetch|from the internet|request",
    "theme" to "colou?r|dark mode|light mode|theme|rebrand",
    "permission" to "permission|camera|microphone|location|contacts",
    "analytics-events" to "analytics|events?\\b|track",
    "remote-keys" to "remote config|remote key",
    "flags" to "flag|roll ?out|switch(ed)? off|behind a switch",
    "navigation" to "navigat|route|guard|paywall|premium|sign(ed)?[ -]in|log(ged)?[ -]in|opens? the",
    "screen-pipeline" to "orientation|landscape|rotat|full ?screen|picture-in-picture|pip\\b|screenshot|keep the screen on|brightness|status bar",
    "figma-screen" to "figma",
    "container" to "container|inject|provider|repositor",
    "testing" to "tests?\\b",
    "edge-cases" to "edge cases?|test cases?|corner cases?|qa\\b",
    "crash-hardening" to "crash|exception|stack ?trace|anr\\b",
    "r8-keep" to "r8\\b|proguard|minif|obfuscat",
    "release-build" to "release|aab\\b|apk\\b|publish|play store|signing",
    "dependency-update" to "librar|dependenc",
    "upgrade" to "upgrade|agp\\b|gradle|targetsdk|compilesdk|kotlin version",
    "logging" to "logs?\\b|logging",
    "project-update" to "artisan update|update artisan|newer artisan|\\.new\\b",
)

/** Where one agent keeps project skills. */
internal enum class SkillAgent(val id: String, val label: String) {
    CLAUDE("claude", "Claude Code"),
    CODEX("codex", "Codex and other AGENTS.md agents"),
    CURSOR("cursor", "Cursor");

    /** The file [s] goes to, under the project root. */
    fun file(root: File, s: AgentSkill): File = when (this) {
        CLAUDE -> File(root, ".claude/skills/artisan-${s.name}/SKILL.md")
        CODEX -> File(root, ".agents/skills/artisan-${s.name}/SKILL.md")
        CURSOR -> File(root, ".cursor/rules/artisan-${s.name}.mdc")
    }

    /** A link from one installed skill to another one ([name] = the skill's name). */
    fun link(name: String): String = if (this == CURSOR) "artisan-$name.mdc" else "../artisan-$name/SKILL.md"

    fun frontmatter(s: AgentSkill): String = when (this) {
        CURSOR -> "---\ndescription: ${yamlString(s.description)}\nalwaysApply: false\n---\n"
        else -> "---\nname: artisan-${s.name}\ndescription: ${yamlString(s.description)}\n---\n"
    }
}

private fun yamlString(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

/** The skill's text for [agent]: links between skills point at the installed copies, not the workspace files. */
internal fun skillBody(s: AgentSkill, agent: SkillAgent, p: Project): String {
    var text = if (s.name == UPDATE_SKILL) updateSkillText(p) else aiSkillTemplate(s.template)
    for (other in AGENT_SKILLS) text = text.replace("](${other.template}.md)", "](${agent.link(other.name)})")
    return text
}

private fun aiSkillTemplate(name: String): String =
    object {}.javaClass.getResource("/templates/ai/skill/$name.md")?.readText()?.replace("\r\n", "\n")
        ?: throw CliError("Template ai/skill/$name.md missing from the artisan install.")

private val SKILL_MARKER = Regex("""(?m)^<!-- artisan:managed ([0-9a-f]{12}) -->\r?\n""")

/** Frontmatter, then the managed marker (the hash of everything else), then the body. */
internal fun renderSkill(front: String, body: String): String = "$front<!-- artisan:managed ${shortHash(front + body)} -->\n$body"

/** The text without the marker, and whether it's unchanged since artisan wrote it. */
internal fun skillState(text: String): Pair<String, Boolean> {
    val m = SKILL_MARKER.find(text) ?: return text.replace("\r\n", "\n") to false
    val rest = (text.substring(0, m.range.first) + text.substring(m.range.last + 1)).replace("\r\n", "\n")
    return rest to (shortHash(rest) == m.groupValues[1])
}

internal enum class SkillFileState(val text: String, val tone: TextStyle?) {
    ADDED("added", Tone.OK), UPDATED("updated (you hadn't changed it)", Tone.OK),
    NEW_COPY("new version next to your edited file: merge, then delete the .new", Tone.WARN), SAME("already current", Tone.DIM),
}

/** Writes [f] as [front] + [body], unless someone edited it: then the new text goes to `<name>.new`. */
internal fun writeSkillFile(f: File, front: String, body: String): Pair<File, SkillFileState> {
    val rendered = renderSkill(front, body)
    if (!f.exists()) {
        f.parentFile.mkdirs()
        f.writeText(rendered, Charsets.UTF_8)
        return f to SkillFileState.ADDED
    }
    val (rest, unedited) = skillState(f.readText())
    return when {
        rest == front + body -> {
            if (!unedited) f.writeText(rendered, Charsets.UTF_8)
            f to SkillFileState.SAME
        }
        unedited -> { f.writeText(rendered, Charsets.UTF_8); f to SkillFileState.UPDATED }
        sameTemplate(f.readText(), rendered) -> f to SkillFileState.SAME
        else -> {
            val copy = File(f.parentFile, f.name + ".new")
            copy.writeText(rendered, Charsets.UTF_8)
            copy to SkillFileState.NEW_COPY
        }
    }
}

internal const val AGENTS_BLOCK_START = "<!-- artisan:skills -->"
internal const val AGENTS_BLOCK_END = "<!-- /artisan:skills -->"

/**
 * What every agent reads at the start of a session: what artisan is, and what the agent does by itself. AGENTS.md also
 * [list]s the skills; Claude Code finds its own, so CLAUDE.md goes without. The rules follow [skills]: no workspace, no
 * workflow rules.
 */
internal fun agentsBlock(skills: List<AgentSkill>, list: Boolean = true): String = buildString {
    fun has(name: String) = skills.any { it.name == name }
    append(AGENTS_BLOCK_START).append('\n')
    append("## This is an artisan project\n\n")
    append("When the developer says **artisan**, they mean **kotlin-artisan**: the `artisan` command on this computer that generated this\n")
    append("Android app's setup, checks it and drives the phone. It is a command-line tool, not a library in the app, and not Laravel's `php artisan`.\n\n")
    append("**artisan first.** To make, scaffold, show, check, manage or remove something, look for a command before you write\n")
    append("it by hand: `artisan find <words>` or `artisan list`. No command for it? Write it the way the skills say.\n\n")
    append("- What the app is made of: `artisan about`, `artisan list:screens`, `artisan config:show`.\n")
    append("- Before you work on a screen: `artisan prompt <screen>` prints its files, the skills and the checks.\n")
    append("- A question about artisan itself: `artisan list`, and the `artisan-artisan` skill. Don't guess a command.\n")
    if (has("edge-cases")) {
        append("\n**Edge cases, on every feature.** Before you build or change something a user can touch, run `artisan list:cases <area>` and read\n")
        append("that file in `${Project.AI_WORKSPACE}/test/cases/`. Cover the ones that apply. A bug no case covers goes in `cases/app.md`.\n")
        append("Those fit any app. A kind of app has its own on top, in `cases/apps/`: ${CASE_KINDS.joinToString { "`artisan make:cases ${it.slug}`" }}. Add them when this app is one.\n")
    }
    if (has("workflow")) {
        append("\n**You keep the workflow, not the developer.** The workspace is `${Project.AI_WORKSPACE}/`. Without being asked:\n\n")
        append("- A new feature or a bigger change: `artisan make:plan <name>`, fill it in from what the developer said, `artisan plan:set <name> building`.\n")
        append("- While you work: tick its steps, and write what changed and why.\n")
        append("- It builds and is ready to try: `artisan plan:set <name> installed`, and say what to try.\n")
        append("- Bugs and feedback: the newest `workflow/<version>/phase_N.md`, ticked when fixed.\n")
        append("- `published` only when the developer says it is released. A typo or a one-line fix needs no plan.\n")
    }
    if (list) {
        append("\n### Skills\n\nBefore a task, read the skill that matches it:\n\n")
        for (s in skills) append("- `.agents/skills/artisan-${s.name}/SKILL.md`: ${s.description}\n")
    }
    append("\nRefresh this part and the skills with `artisan install:skills`.\n")
    append(AGENTS_BLOCK_END)
}

/** The files that carry the block, and the agent each is for. */
internal val AGENT_FILES = listOf(SkillAgent.CLAUDE to "CLAUDE.md", SkillAgent.CODEX to "AGENTS.md")

/** `@AGENTS.md` on a line of its own: Claude Code reads that file too. */
private val IMPORTS_AGENTS = Regex("""(?m)^\s*(?:[-*]\s+)?@(?:\./)?AGENTS\.md\s*$""")

/** [text] ([file]: AGENTS.md or CLAUDE.md, maybe empty) with the artisan block replaced, or added at the end. Null [block] removes it. */
internal fun withAgentsBlock(text: String, block: String?, file: String = "AGENTS.md"): String {
    val nl = if ("\r\n" in text) "\r\n" else "\n"
    val start = text.indexOf(AGENTS_BLOCK_START)
    val end = text.indexOf(AGENTS_BLOCK_END)
    val b = block?.replace("\n", nl)
    if (start >= 0 && end > start) {
        val before = text.substring(0, start)
        val after = text.substring(end + AGENTS_BLOCK_END.length)
        if (b != null) return before + b + after
        val head = before.trimEnd()
        val tail = after.trimStart('\r', '\n').trimEnd()
        return listOf(head, tail).filter { it.isNotEmpty() }.joinToString(nl + nl).let { if (it.isEmpty()) "" else it + nl }
    }
    if (b == null) return text
    if (text.isBlank()) return "# $file$nl$nl$b$nl"
    return text.trimEnd() + nl + nl + b + nl
}

/** The skills [p] gets: those for what it has, or every one with [all]. */
internal fun skillsFor(p: Project, all: Boolean = false): List<AgentSkill> = AGENT_SKILLS.filter { all || it.applies(p) }

/** Writes [skills] for [agents]; returns each file and what happened to it. */
internal fun installSkills(p: Project, skills: List<AgentSkill>, agents: Collection<SkillAgent>): List<Pair<File, SkillFileState>> {
    val out = mutableListOf<Pair<File, SkillFileState>>()
    for (agent in agents) for (s in skills) out += writeSkillFile(agent.file(p.root, s), agent.frontmatter(s), skillBody(s, agent, p))
    for ((agent, name) in AGENT_FILES) if (agent in agents) {
        val f = File(p.root, name)
        val old = if (f.isFile) f.readText() else ""
        // a CLAUDE.md that reads AGENTS.md has the block already
        if (agent == SkillAgent.CLAUDE && AGENTS_BLOCK_START !in old && IMPORTS_AGENTS.containsMatchIn(old) &&
            (SkillAgent.CODEX in agents || File(p.root, "AGENTS.md").let { it.isFile && AGENTS_BLOCK_START in it.readText() })) continue
        val new = withAgentsBlock(old, agentsBlock(skills, list = agent == SkillAgent.CODEX), name)
        if (new != old) {
            f.writeText(new, Charsets.UTF_8)
            out += f to if (old.isEmpty()) SkillFileState.ADDED else SkillFileState.UPDATED
        } else out += f to SkillFileState.SAME
    }
    return out
}

/** Skill files artisan installed in [root] (any agent), for the refresh after a generator and for purge. */
internal fun installedSkillFiles(root: File): List<File> =
    listOf(File(root, ".claude/skills"), File(root, ".agents/skills")).flatMap { dir ->
        dir.listFiles()?.filter { it.isDirectory && it.name.startsWith("artisan-") }.orEmpty()
    } + File(root, ".cursor/rules").listFiles()?.filter { it.isFile && it.name.startsWith("artisan-") && (it.name.endsWith(".mdc") || it.name.endsWith(".mdc.new")) }.orEmpty()

/** The agents [root] already has artisan skills for. */
internal fun installedAgents(root: File): Set<SkillAgent> = buildSet {
    if (File(root, ".claude/skills").listFiles()?.any { it.name.startsWith("artisan-") } == true) add(SkillAgent.CLAUDE)
    if (File(root, ".agents/skills").listFiles()?.any { it.name.startsWith("artisan-") } == true) add(SkillAgent.CODEX)
    if (File(root, ".cursor/rules").listFiles()?.any { it.name.startsWith("artisan-") } == true) add(SkillAgent.CURSOR)
}

/** Commands after which installed skills are brought up to date (a new module brings its skills). */
internal val SKILL_REFRESH_AFTER = setOf("make:app", "make:ads", "make:firebase", "make:network", "make:database", "make:ai")

/** Called after a generator: refreshes the installed skills, or points at install:skills once. Never fails the command. */
internal fun afterGeneratorSkills(command: String, cwd: File) {
    if (command !in SKILL_REFRESH_AFTER) return
    val p = Project.find(cwd) ?: return
    val agents = installedAgents(p.root)
    if (agents.isEmpty()) {
        Ui.say("  Agent skills for this setup: artisan install:skills", Tone.DIM)
        return
    }
    val changed = installSkills(p, skillsFor(p), agents).filter { it.second != SkillFileState.SAME }
    if (changed.isNotEmpty()) Ui.say("  Agent skills: ${changed.size} file(s) added or refreshed (artisan install:skills)", Tone.DIM)
    changed.filter { it.second == SkillFileState.NEW_COPY }.forEach { Ui.say("  ${p.rel(it.first)}: merge your edits, then delete the .new", Tone.WARN) }
}

fun registerSkills() {
    Registry.add(
        "install:skills", "install:skills [--agent claude|codex|cursor] [--all]",
        "Install the project's agent skills (Claude Code, Codex / AGENTS.md, Cursor) for the modules it has, and tell them this is an artisan project (CLAUDE.md, AGENTS.md)",
    ) { installSkillsCommand(it) }
}

private fun installSkillsCommand(ctx: Ctx) {
    val p = ctx.project
    val agents = ctx.option("--agent")?.let { v ->
        v.split(',').map { id ->
            SkillAgent.entries.firstOrNull { it.id == id.trim().lowercase() }
                ?: throw CliError("No agent '$id'. Use one of: ${SkillAgent.entries.joinToString(", ") { it.id }}.")
        }
    } ?: SkillAgent.entries
    val skills = skillsFor(p, ctx.has("--all"))
    val result = installSkills(p, skills, agents)
    Ui.table("Agent skills", listOf("File", "State"),
        result.map { (f, s) -> Row(listOf(p.rel(f), s.text), colors = listOf(if (s == SkillFileState.SAME) Tone.DIM else null, s.tone)) },
        empty = "Nothing to install")
    Ui.say("  ${skills.size} skill(s) for ${agents.joinToString(", ") { it.label }}: ${skills.joinToString(", ") { it.name }}", Tone.DIM)
    val skipped = AGENT_SKILLS - skills.toSet()
    if (skipped.isNotEmpty()) Ui.say("  Not installed (the project doesn't have that module yet): ${skipped.joinToString(", ") { it.name }}. They come with the generator, or use --all.", Tone.DIM)
    Ui.say("  Re-run after artisan updates; files you edited are kept, the new text goes next to them as .new.", Tone.DIM)
}
