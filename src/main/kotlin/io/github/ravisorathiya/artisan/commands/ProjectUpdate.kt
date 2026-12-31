package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.VERSION
import io.github.ravisorathiya.artisan.core.Cancelled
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
 * project:update: brings everything artisan generated in a project up to this artisan, in one go. (self:update updates
 * artisan itself.)
 *   - The project's version is `"artisan"` in artisan.json. Without it, it's estimated from what the project looks like.
 *   - What changed per version is in templates/upgrade/<x.y.z>.md: New, artisan does, By hand (`- [ ]` steps).
 *   - The agent skill `project-update` (templates/upgrade/skill.md) gets the notes for this project's own range.
 *   - The version moves on only when nothing is left: by itself, or with --done after the .new files and hand steps.
 */

internal const val UPDATE_SKILL = "project-update"
internal const val UPDATE_COMMAND = "project:update"

/** True when artisan generated a core module here. */
internal fun hasArtisanCode(p: Project): Boolean = ModuleKind.entries.any { it.pathIn(p) != null }

// ---------- the project's version ----------

/** The artisan version a project is on; [estimated] when artisan.json doesn't say. */
internal data class ProjectVersion(val version: String, val estimated: Boolean)

internal fun projectVersion(p: Project): ProjectVersion =
    p.config.artisan?.let { ProjectVersion(it, false) } ?: ProjectVersion(estimateVersion(p), true)

/** The version a project without a recorded one looks like, from the oldest sign in it. */
internal fun estimateVersion(p: Project): String {
    fun code(kind: ModuleKind, name: String): File? = kind.pathIn(p)?.let { path -> p.modules.first { it.name == path } }
        ?.let { m -> File(m.dir, "src/main").walkTopDown().onEnter { it.name != "build" }.firstOrNull { it.name == name } }
    val base = ModuleKind.BASE.pathIn(p) != null
    return when {
        ModuleKind.FIREBASE.pathIn(p) == ModuleKind.FIREBASE.legacyPath -> "0.22.0"
        base && code(ModuleKind.BASE, "ScreenConfig.kt")?.readText()?.contains(Regex("""\bval orientation\b""")) == false -> "0.24.1"
        base && code(ModuleKind.BASE, "Routes.kt") == null -> "0.24.3"
        code(ModuleKind.FIREBASE, "AppSwitches.kt") != null -> "0.25.10"
        ModuleKind.CONFIG.pathIn(p) == ModuleKind.CONFIG.legacyPath || base && ModuleKind.PIPELINE.pathIn(p) == null -> "0.26.0"
        else -> "0.27.1" // the last version that didn't write it down
    }
}

/** [text] (artisan.json, or null without one) with `"artisan": "[version]"`; the rest of the file stays as it is. */
internal fun withArtisanVersion(text: String?, version: String): String {
    val entry = "\"artisan\": \"$version\""
    if (text.isNullOrBlank()) return "{\n  $entry\n}\n"
    Regex(""""artisan"\s*:\s*"[^"]*"""").find(text)?.let { return text.replaceRange(it.range, entry) }
    val open = text.indexOf('{')
    val rest = text.substring(open + 1)
    if (rest.trimStart().startsWith("}")) return text.substring(0, open + 1) + "\n  $entry\n" + rest.trimStart()
    val space = rest.takeWhile { it.isWhitespace() } // what comes before the first key: the file's own style
    return text.substring(0, open + 1) + space + entry + "," + space.ifEmpty { " " } + rest.substring(space.length)
}

internal fun recordVersion(root: File, version: String) {
    val f = File(root, Project.CONFIG_FILE)
    val old = if (f.isFile) f.readText() else null
    val new = withArtisanVersion(old, version)
    if (new != old) f.writeText(new)
}

/**
 * Called after every command, with the version from [before] it (null = no artisan code then). The first setup writes
 * this artisan's version down. A generator on an older project writes the estimate down: its refresh takes the signs
 * [estimateVersion] reads.
 */
internal fun rememberVersion(command: String, cwd: File, before: ProjectVersion?, version: String = VERSION) {
    if (version == "dev" || !command.startsWith("make")) return
    val p = Project.find(cwd)?.takeIf { hasArtisanCode(it) } ?: return
    if (before == null) recordVersion(p.root, version)
    else if (p.config.artisan == null) recordVersion(p.root, before.version)
}

/** This artisan's version (a build run from Gradle has none: the newest notes stand in). */
internal val thisVersion: String get() = if (VERSION == "dev") upgradeVersions().last() else VERSION

/** "0.26.0" and whether that's behind this artisan, for about / version / doctor. Null without artisan code. */
internal fun artisanVersionText(p: Project, to: String = thisVersion): Pair<String, Boolean>? {
    if (!hasArtisanCode(p)) return null
    val v = projectVersion(p)
    val name = v.version + if (v.estimated) " (estimated)" else ""
    val c = compareVersions(v.version, to)
    return when {
        c < 0 -> "$name, this artisan is $to: run artisan $UPDATE_COMMAND" to true
        c > 0 -> "$name, newer than this artisan ($to): run artisan self:update" to true
        else -> name to false
    }
}

/** One line after a generator or install:skills when the project is behind this artisan. */
internal fun sayWhenBehind(command: String, cwd: File) {
    if (!command.startsWith("make") && command != "install:skills") return
    val (text, behind) = Project.find(cwd)?.let { artisanVersionText(it) } ?: return
    if (behind) Ui.say("  This project's artisan code is on $text", Tone.WARN)
}

// ---------- the notes ----------

/** The versions with notes, oldest first (templates/upgrade/versions.txt). */
internal fun upgradeVersions(): List<String> = templateText("upgrade/versions.txt").lines().map { it.trim() }.filter { it.isNotEmpty() }

internal fun upgradeNote(version: String): String = templateText("upgrade/$version.md").trim()

/** The versions a project on [from] goes through to get to [to]. */
internal fun upgradeRange(from: String, to: String): List<String> =
    upgradeVersions().filter { compareVersions(it, from) > 0 && compareVersions(it, to) <= 0 }

/** The `- [ ]` steps in the notes of [versions]. */
internal fun handSteps(versions: List<String>): Int =
    versions.sumOf { v -> upgradeNote(v).lines().count { it.startsWith("- [ ] ") } }

/** The project-update skill for [p]: the steps, then the notes for its range. */
internal fun updateSkillText(p: Project, to: String = thisVersion): String {
    val v = projectVersion(p)
    val range = if (hasArtisanCode(p)) upgradeRange(v.version, to) else emptyList()
    val behind = hasArtisanCode(p) && compareVersions(v.version, to) < 0
    val state = if (!behind) "**This project is up to date with artisan $to.** Nothing to do now. After the next `artisan self:update`, run\n`artisan $UPDATE_COMMAND`: this file then gets the notes for that move."
    else "**This project is on artisan ${v.version}${if (v.estimated) " (estimated from its files)" else ""} and moves to $to.** What changed in between is at the end of this file."
    val notes = when {
        !behind -> "None: the project is up to date."
        range.isEmpty() -> "Nothing in this range asks for work by hand."
        else -> range.joinToString("\n\n") { "#" + upgradeNote(it) } // a level under "What changed"
    }
    return templateText("upgrade/skill.md").replace("{{STATE}}", state).replace("{{NOTES}}", notes)
}

// ---------- the command ----------

/** The `.new` files waiting for a merge: each sits next to the file it belongs to. */
internal fun pendingNewFiles(root: File): List<File> =
    root.walkTopDown().onEnter { it == root || it.name != "build" && (!it.name.startsWith(".") || it.name in AGENT_DIRS) }
        .filter { it.isFile && it.name.endsWith(".new") && File(it.path.removeSuffix(".new")).isFile }.sorted().toList()

private val AGENT_DIRS = setOf(".claude", ".agents", ".cursor")

/** The core modules project:update refreshes itself; Firebase, ads, base and the pipeline have their own updates. */
private val PLAIN_KINDS = listOf(
    ModuleKind.COMMON, ModuleKind.PREFS, ModuleKind.ANIM, ModuleKind.THEME, ModuleKind.NETWORK, ModuleKind.PLAYSTORE,
    ModuleKind.PIPELINE, ModuleKind.BOOTSTRAP,
)

internal fun registerProjectUpdate() {
    Registry.add(
        UPDATE_COMMAND, "$UPDATE_COMMAND [--dry-run] [--done] [--from x.y.z] [--no-verify]",
        "Bring this project's artisan modules, workspace and agent skills up to this artisan, and list what's left to do",
    ) { projectUpdate(it) }
}

private fun projectUpdate(ctx: Ctx) {
    val p = ctx.project
    if (!hasArtisanCode(p)) throw CliError("Nothing from artisan to update here: no core module. Start with artisan make:app (or make:firebase).")
    val to = thisVersion
    val given = ctx.option("--from")
    if (ctx.has("--from") && (given == null || !Regex("""\d+\.\d+(\.\d+)?""").matches(given))) throw CliError("--from takes a version, like 0.25.10.")
    val from = given?.let { ProjectVersion(it, false) } ?: projectVersion(p)
    if (compareVersions(from.version, to) > 0) throw CliError("This project is on artisan ${from.version}, newer than this one ($to). Run: artisan self:update")
    if (ctx.has("--done")) return finishUpdate(p, to)
    if (from.version == to && !from.estimated) {
        Ui.say("Up to date: this project is on artisan $to.", Tone.OK)
        return
    }
    val range = upgradeRange(from.version, to)
    val kinds = ModuleKind.entries.filter { it.pathIn(p) != null }
    Ui.say("This project: artisan ${from.version}${if (from.estimated) " (estimated from its files; --from x.y.z if you know better)" else ""} -> $to", Tone.INFO)
    Ui.say("  Modules to refresh: ${kinds.joinToString(" ") { it.pkgSuffix }}", Tone.DIM)
    Ui.say("  Files you never edited are replaced. Edited ones stay, with the new version next to them as .new. Your config values stay.", Tone.DIM)
    if (ctx.has("--dry-run")) {
        for (v in range) { Ui.say(); Ui.say(upgradeNote(v)) }
        Ui.say()
        Ui.say("Dry run: nothing was changed.", Tone.OK)
        return
    }
    val git = Proc.run("git", "status", "--short", dir = p.root)
    if (!git.ok) Ui.say("  No git here: make a copy first, there's no other way back.", Tone.WARN)
    else if (git.lines.isNotEmpty()) Ui.say("  ${git.lines.size} uncommitted change(s). Commit first, so the update is a diff of its own.", Tone.WARN)
    if (!Ui.canAsk && !Ui.assumeYes) throw CliError("Add -y to update without a question: artisan $UPDATE_COMMAND -y")
    if (!Ui.confirm("Update this project to artisan $to?")) throw Cancelled

    // written down first: the refresh takes the signs an estimate is made from
    recordVersion(p.root, from.version)
    refreshProject(ctx, p.root)
    val built = if (ctx.has("--no-verify")) null else buildDebug(Project.find(p.root) ?: p)

    val fresh = Project.find(p.root) ?: p
    val news = pendingNewFiles(p.root)
    val steps = handSteps(range)
    Ui.head("Update to $to")
    if (built == false) Ui.say("The build failed (see above). The version stays ${from.version} until it passes: some of the steps below may be the fix.", Tone.BAD)
    if (news.isEmpty() && steps == 0 && built == true) return finishUpdate(fresh, to)
    news.forEach { Ui.say("  merge   ${p.rel(it)}", Tone.WARN) }
    if (steps > 0) {
        Ui.say("  $steps step(s) to check by hand, from ${range.filter { handSteps(listOf(it)) > 0 }.joinToString(", ")}:", Tone.WARN)
        for (v in range) upgradeNote(v).lines().filter { it.startsWith("- [ ] ") }.forEach { Ui.say("  $v  ${it.removePrefix("- [ ] ")}") }
    }
    if (built == null) Ui.say("  Not built (--no-verify): build it once.", Tone.WARN)
    val hasSkill = installedAgents(p.root).isNotEmpty()
    Ui.say(
        if (hasSkill) "Your agent can finish it. Ask: \"finish the artisan update\" (skill artisan-$UPDATE_SKILL has every step)."
        else "Your agent can finish it: artisan install:skills, then ask \"finish the artisan update\". All the notes: artisan $UPDATE_COMMAND --dry-run",
        Tone.OK,
    )
    Ui.say("When it's all done: artisan $UPDATE_COMMAND --done", Tone.OK)
    if (built == false) throw CliError("The project doesn't build yet.")
}

/** Every refresh the project's modules, workspace and agents have, in the order they build on each other. */
private fun refreshProject(ctx: Ctx, root: File) {
    fun now() = Project.find(root) ?: throw CliError("No Android project in $root.")
    val fm = findFirebaseModule(now())
    if (fm != null) {
        Ui.head("Firebase and config")
        updateFirebaseModule(ctx, now(), fm, brief = true)
    } else if (ModuleKind.CONFIG.pathIn(now()) != null) sayConfigUpgrade(now())
    val ads = adsModule(now())
    if (fm != null && ads != null) {
        Ui.head("Ads")
        updateAdsModule(ctx, now(), ads.first, ads.second, brief = true)
    }
    Ui.head("Core modules")
    val rows = mutableListOf<Pair<String, String>>()
    ensurePipelineModule(now()).forEach { rows += it.substringBefore(": ") to it.substringAfter(": ", "") }
    for (kind in PLAIN_KINDS) if (kind.pathIn(now()) != null) rows += refreshCoreCode(now(), kind)
    wireCoreUses(now()).forEach { (file, module) -> rows += file to "uses $module" }
    rows += addCoreTests(root)
    Ui.table("$UPDATE_COMMAND: the other core modules", listOf("File", "What"),
        rows.map { (f, what) -> Row(listOf(f, what), colors = listOf(null, if (f.endsWith(".new")) Tone.WARN else Tone.OK)) }, empty = "Already current")

    val p = now()
    p.notes?.dir?.takeIf { p.rel(it) == Project.AI_WORKSPACE }?.let { ws ->
        val r = refreshAiTemplates(ws, workspaceFiles(p, ws))
        ensureAppCases(ws)
        Ui.say("  Workspace: ${r.updated.size} updated, ${r.added.size} added, ${r.newCopies.size} to merge (skills, scripts and edge cases in ${p.rel(ws)})", Tone.DIM)
    }
    refreshInstalledSkills(p)
}

private val PROJECT_DEPENDENCY = Regex("""(?m)^\s*(api|implementation)\b.*?project\(\s*(?:path:\s*)?["']([^"']+)["']""")

/**
 * Refreshed code may use a core module the older build file doesn't name (anim reads config since 0.26.0). Adds the
 * dependency to each core module whose code imports another one it can't see. (build file, module) for each.
 */
internal fun wireCoreUses(p: Project): List<Pair<String, String>> {
    val app = p.appModule?.buildFile?.readText()?.let { Gradle.namespace(it) } ?: return emptyList()
    val paths = ModuleKind.entries.mapNotNull { k -> k.pathIn(p)?.let { k to it } }
    val builds = p.modules.associate { m -> m.name to (m.buildFile?.readText()?.let { t -> PROJECT_DEPENDENCY.findAll(t).map { it.groupValues[1] to it.groupValues[2] }.toList() }.orEmpty()) }
        .toMutableMap()

    /** What [from] reaches: its own dependencies, then what those give on as `api` (or everything, for the cycle check). */
    fun reach(from: String, all: Boolean): Set<String> {
        val seen = mutableSetOf<String>()
        fun walk(name: String, first: Boolean) {
            for ((how, to) in builds[name].orEmpty()) if ((first || all || how == "api") && seen.add(to)) walk(to, false)
        }
        walk(from, true)
        return seen
    }

    val out = mutableListOf<Pair<String, String>>()
    for ((_, path) in paths) {
        val module = p.modules.first { it.name == path }
        val code = File(module.dir, "src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.map { it.readText() }.toList()
        for ((kind, other) in paths) {
            val import = Regex("""(?m)^import\s+${Regex.escape("$app.${kind.pkgSuffix}")}\.""")
            if (other == path || code.none { import.containsMatchIn(it) } || other in reach(path, all = false) || path in reach(other, all = true)) continue
            useCore(p, path, kind, api = false)?.let {
                out += it to other
                builds[path] = builds[path].orEmpty() + ("implementation" to other)
            }
        }
    }
    return out
}

/** The agents' copies, for the agents this project already has. */
private fun refreshInstalledSkills(p: Project) {
    val agents = installedAgents(p.root)
    if (agents.isEmpty()) return
    val changed = installSkills(p, skillsFor(p), agents).count { it.second != SkillFileState.SAME }
    Ui.say("  Agent skills: $changed file(s) added or refreshed", Tone.DIM)
}

/** True when the debug app builds, false when it doesn't, null when there's no Gradle wrapper to try it with. */
private fun buildDebug(p: Project): Boolean? {
    if (!p.gradlew.isFile) return null
    val task = "${p.appModule?.name ?: ":app"}:assembleDebug"
    Ui.head("Build")
    Ui.say("gradlew $task ...", Tone.DIM)
    val cmd = if (Os.isWindows) listOf("cmd", "/c", p.gradlew.absolutePath, task, "-q") else listOf(p.gradlew.absolutePath, task, "-q")
    return (Proc.stream(cmd, p.root) == 0).also { if (it) Ui.say("$task: OK", Tone.OK) }
}

/** The last step: no `.new` left, then the version moves on and the skill says "up to date". */
internal fun finishUpdate(p: Project, to: String) {
    val news = pendingNewFiles(p.root)
    if (news.isNotEmpty()) throw CliError("Still to merge, then delete the .new:\n" + news.joinToString("\n") { "  ${p.rel(it)}" })
    recordVersion(p.root, to)
    Project.find(p.root)?.let { refreshInstalledSkills(it) }
    Ui.say("This project is on artisan $to (artisan.json). Commit it.", Tone.OK)
}
