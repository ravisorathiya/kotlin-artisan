package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

fun registerAi() {
    Registry.add("make:ai", "make:ai [x.y] [stage] [--refresh-skills]", "Add the :ai agent-workspace module (README, workflow, events + sheet, skills, scripts, plans, assets); on an existing one, add what's missing") { makeAi(it) }
}

/** Files every workspace gets from templates/ai/ (also added to an existing workspace when missing). */
internal val AI_TEMPLATE_FILES = listOf(
    "skill/README.md", "skill/artisan.md", "skill/app_map.md", "skill/feature.md", "skill/firebase_module.md", "skill/ads.md", "skill/bootstrap.md", "skill/new_battery.md", "skill/wire_ad.md", "skill/theme.md", "skill/logging.md", "skill/permission.md", "skill/analytics_events.md", "skill/crash_hardening.md", "skill/workflow.md",
    "skill/r8_keep.md", "skill/remote_keys.md", "skill/dependency_update.md", "skill/upgrade.md", "skill/release_build.md", "skill/testing.md", "skill/network.md", "skill/database.md", "skill/navigation.md",
    "skill/screen_pipeline.md", "skill/flags.md", "skill/container.md", "skill/figma_screen.md", "skill/edge_cases.md",
    "scripts/README.md", "scripts/recolor.py", "scripts/figma_compare.py",
) + CASE_FILES

internal fun aiTemplate(path: String): String =
    object {}.javaClass.getResource("/templates/ai/$path")?.readText()?.replace("\r\n", "\n")
        ?: throw CliError("Template ai/$path missing from the artisan install.")

/*
 * Managed files: a Markdown file artisan writes starts with `<!-- artisan:managed <hash> -->`, the hash of what it
 * wrote. While the rest of the file still has that hash nobody edited it, so `make:ai --refresh-skills` may replace
 * it with a newer template. An edited file is never overwritten: the new template goes next to it as `<name>.new`.
 */
private val MANAGED = Regex("""^<!-- artisan:managed ([0-9a-f]{12}) -->\r?\n""")

internal fun shortHash(text: String): String =
    java.security.MessageDigest.getInstance("SHA-256").digest(text.replace("\r\n", "\n").toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }.take(12)

/** [text] with the managed marker (Markdown files only; other files are returned as they are). */
internal fun managed(path: String, text: String): String =
    if (path.endsWith(".md")) "<!-- artisan:managed ${shortHash(text)} -->\n$text" else text

/** The template file for [path] as artisan writes it. */
internal fun aiTemplateFile(path: String): String = managed(path, aiTemplate(path))

/** The file's content without the marker, and whether it's unchanged since artisan wrote it. */
internal fun managedState(text: String): Pair<String, Boolean> {
    val m = MANAGED.find(text) ?: return text to false
    val body = text.substring(m.range.last + 1)
    return body to (shortHash(body) == m.groupValues[1])
}

internal class RefreshResult(val updated: List<File>, val added: List<File>, val newCopies: List<File>, val same: List<File>)

/**
 * Brings the workspace's skills and scripts up to this artisan's templates. A missing file is added; one artisan
 * wrote and nobody changed is replaced; an edited one is kept, with the new template written next to it as `.new`.
 */
internal fun refreshAiTemplates(ws: File, paths: List<String> = AI_TEMPLATE_FILES): RefreshResult {
    val updated = mutableListOf<File>()
    val added = mutableListOf<File>()
    val newCopies = mutableListOf<File>()
    val same = mutableListOf<File>()
    for (path in paths) {
        val f = File(ws, path)
        val template = aiTemplate(path)
        if (!f.exists()) {
            f.parentFile.mkdirs()
            f.writeText(managed(path, template), Charsets.UTF_8)
            added += f
            continue
        }
        val (body, unedited) = managedState(f.readText())
        when {
            body.replace("\r\n", "\n") == template -> {
                // the same text: (re)mark it so later refreshes can update it
                if (!unedited) f.writeText(managed(path, template), Charsets.UTF_8)
                same += f
            }
            unedited || !path.endsWith(".md") && body.replace("\r\n", "\n") == template -> {
                f.writeText(managed(path, template), Charsets.UTF_8)
                updated += f
            }
            sameTemplate(f.readText(), managed(path, template)) -> same += f // edited, and nothing new to merge
            else -> {
                val copy = File(f.parentFile, f.name + ".new")
                copy.writeText(managed(path, template), Charsets.UTF_8)
                newCopies += copy
            }
        }
    }
    return RefreshResult(updated, added, newCopies, same)
}

/** Adds the template files (skills, scripts) and the event sheet an existing workspace doesn't have. Never overwrites. */
internal fun upgradeAi(p: Project, ws: File): Pair<List<File>, List<File>> {
    val added = mutableListOf<File>()
    val kept = mutableListOf<File>()
    for (path in workspaceFiles(p, ws)) {
        val f = File(ws, path)
        if (f.exists()) { kept += f; continue }
        f.parentFile.mkdirs()
        f.writeText(aiTemplateFile(path), Charsets.UTF_8)
        added += f
    }
    if (ensureAppCases(ws)?.let { added += it } == null) kept += File(ws, APP_CASES)
    val doc = File(ws, "event/event.md")
    if (doc.isFile) {
        val sheet = eventSheetFile(doc)
        if (sheet.exists()) kept += sheet
        if (writeEventSheet(doc, doc.readText(), sheetAppName(p)) && sheet !in kept) added += sheet
    }
    return added to kept
}

private fun makeAi(ctx: Ctx) {
    val p = ctx.project
    val module = File(p.root, "ai")
    if (module.exists()) {
        // an existing workspace: add only what it's missing
        val ws = p.notes?.dir?.takeIf { File(it, "README.md").isFile && it.canonicalPath.startsWith(module.canonicalPath) }
            ?: File(p.root, Project.AI_WORKSPACE).takeIf { it.isDirectory }
            ?: throw CliError("${p.rel(module)}/ exists but has no ${Project.AI_WORKSPACE}/ workspace.")
        if (ctx.has("--refresh-skills")) {
            val r = refreshAiTemplates(ws, workspaceFiles(p, ws))
            ensureAppCases(ws)
            Ui.table("Refresh ${p.rel(ws)}", listOf("File", "State"),
                r.updated.map { Row(listOf(p.rel(it), "updated (you hadn't changed it)"), colors = listOf(null, Tone.OK)) } +
                    r.added.map { Row(listOf(p.rel(it), "added"), colors = listOf(null, Tone.OK)) } +
                    r.newCopies.map { Row(listOf(p.rel(it), "new version next to your edited file: merge, then delete the .new"), colors = listOf(null, Tone.WARN)) } +
                    r.same.map { Row(listOf(p.rel(it), "already current"), colors = listOf(Tone.DIM, Tone.DIM)) },
                empty = "Nothing to refresh")
            return
        }
        val (added, kept) = upgradeAi(p, ws)
        Ui.table("Workspace ${p.rel(ws)}", listOf("File", "State"),
            added.map { Row(listOf(p.rel(it), "added"), colors = listOf(null, Tone.OK)) } +
                kept.map { Row(listOf(p.rel(it), "already there, left as is"), colors = listOf(Tone.DIM, Tone.DIM)) },
            empty = "Nothing to add")
        if (added.any { it.parentFile.name == "skill" }) Ui.say("  Mention skill/ and scripts/ in the workspace README (see artisan's template) so agents find them.", Tone.DIM)
        if (p.modules.none { it.name == ":ai" }) Ui.say("  :ai isn't in ${p.settingsFile.name}; add include(\":ai\") to see it in Android Studio.", Tone.WARN)
        analyticsHint(p)
        return
    }
    if (p.modules.any { it.name == ":ai" }) throw CliError(":ai is already included in ${p.settingsFile.name}.")

    val version = askVersionFolder(p, ctx.args.joinToString(" "))

    val events = firebaseEvents(p)
    val files = scaffoldAi(p, version, events)

    Ui.table("Created", listOf("File"), files.map { Row(p.rel(it)) })
    Ui.say("  ${p.settingsFile.name}: added the :ai include", Tone.OK)
    if (events != null) Ui.say("  event.md: ${events.values.sumOf { it.size }} firebaseEvent name(s) from ${events.size} file(s), descriptions to fill in", Tone.DIM)
    else Ui.say("  event.md: no firebaseEvent calls found, an empty table is ready for the first one", Tone.DIM)
    Ui.say("  skill/: Firebase, ads, logging, permission flow, analytics events, crash hardening. scripts/: helper scripts", Tone.DIM)
    Ui.say("  test/: ${caseFiles(null).sumOf { it.cases.size }} edge cases every app needs, by area (artisan list:cases). Your kind of app may have its own: artisan make:cases", Tone.DIM)
    Ui.say("  event_sheet.xlsx: generated from event.md (check:events, event:sheet and the git hook rebuild it)", Tone.DIM)
    Ui.say("  plan/: artisan make:plan <name> for a plan file, artisan make:bundle <feature> --since <tag> for a re-apply bundle", Tone.DIM)
    val notes = Project.find(p.root)?.notes
    if (notes != null && p.rel(notes.dir) != Project.AI_WORKSPACE) {
        Ui.say("  artisan still uses ${p.rel(notes.dir)} for notes. To switch: \"notes\": {\"dir\": \"${Project.AI_WORKSPACE}\"} in artisan.json", Tone.WARN)
    }
    Ui.say("  No production module may depend on :ai. Sync Gradle in Android Studio.", Tone.WARN)
    analyticsHint(p)
    // Agents drive the phone through artisan (app:shot, app:logcat, ...), so make sure adb and JAVA_HOME are there.
    if (!toolsReady()) {
        Ui.head("Tools")
        setupTools()
    }
}

/** make:ai asks only for the version folder: without firebaseEvent in the app, one line says how to add it. */
private fun analyticsHint(p: Project) {
    if (findFirebaseEvent(p) == null) Ui.say("  No firebaseEvent yet: artisan make:firebase adds it.", Tone.DIM)
}

/** The workspace's version folder: [given] (e.g. "1.2 alpha"), else asked with the app's version as the suggestion. */
internal fun askVersionFolder(p: Project, given: String = ""): String {
    val suggest = (p.versionName?.let { Regex("""^(\d+)\.(\d+)""").find(it)?.value } ?: "1.0") + " alpha"
    val ver = given.ifEmpty { if (Ui.canAsk) Ui.ask("Version folder", suggest) else suggest }
    return versionFolderName(ver) ?: throw CliError("Version must look like 1.2 or 1.2 alpha (got '$ver').")
}

/** Writes the :ai module and its include. Returns the files created (settings file not included). */
internal fun scaffoldAi(p: Project, version: String, events: Map<String, List<String>>?): List<File> {
    val created = mutableListOf<File>()
    fun write(path: String, text: String) = File(p.root, path).also { it.parentFile.mkdirs(); it.writeText(text, Charsets.UTF_8); created += it }

    val kts = p.settingsFile.name.endsWith(".kts")
    write(if (kts) "ai/build.gradle.kts" else "ai/build.gradle", aiBuildFile(kts, hasKotlinJvmAlias(p.root)))
    write("ai/.gitignore", "/build\n")

    val ws = Project.AI_WORKSPACE
    write("$ws/README.md", aiReadme(p, version))
    write("$ws/assets/.gitkeep", "")
    // the Remote Config defaults to publish, when the Firebase module is already here (its build rewrites it)
    findFirebaseModule(p)?.let { fm -> writeRemoteConfigJson(p, fm)?.let { created += File(p.root, it) } }
    write("$ws/event/event.md", eventDoc(p, events.orEmpty()))
    write("$ws/plan/MASTER_OVERVIEW.md", planIndexDoc(p))
    write("$ws/workflow/$version/overview.md", aiOverview(p, version))
    write("$ws/workflow/$version/phase_1.md", phaseSkeleton(version, 1))
    for (path in workspaceFiles(p, File(p.root, ws))) write("$ws/$path", aiTemplateFile(path))
    ensureAppCases(File(p.root, ws))?.let { created += it }
    val doc = File(p.root, "$ws/event/event.md")
    writeEventSheet(doc, doc.readText(), sheetAppName(p))
    created += eventSheetFile(doc)

    p.settingsFile.writeText(addInclude(p.settingsFile.readText(), kts))
    return created
}

/** Adds the :ai include after the last include statement (or at the end), keeping the file's line endings. */
internal fun addInclude(settings: String, kts: Boolean, module: String = ":ai"): String {
    val nl = if ("\r\n" in settings) "\r\n" else "\n"
    val line = if (kts) """include("$module")""" else "include '$module'"
    val lines = settings.split(nl).toMutableList()
    var last = lines.indexOfLast { Regex("""^\s*include\b""").containsMatchIn(it) }
    if (last < 0) {
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
        return (lines + line).joinToString(nl) + nl
    }
    // include(":a",
    //         ":b")   -> insert after the line that closes the statement
    var depth = 0
    while (true) {
        depth += lines[last].count { it == '(' } - lines[last].count { it == ')' }
        if ((depth <= 0 && !lines[last].trimEnd().endsWith(",")) || last + 1 >= lines.size) break
        last++
    }
    lines.add(last + 1, line)
    return lines.joinToString(nl)
}

/** True when the version catalog has the Kotlin JVM plugin and the root build file declares it (as Android Studio sets up). */
private fun hasKotlinJvmAlias(root: File): Boolean {
    val toml = File(root, "gradle/libs.versions.toml").takeIf { it.isFile }?.readText() ?: return false
    val rootBuild = listOf("build.gradle.kts", "build.gradle").map { File(root, it) }.firstOrNull { it.isFile }?.readText() ?: return false
    return Regex("""(?m)^\s*jetbrains[-_.]kotlin[-_.]jvm\s*=""").containsMatchIn(toml) && "libs.plugins.jetbrains.kotlin.jvm" in rootBuild
}

internal fun aiBuildFile(kts: Boolean, kotlinJvm: Boolean): String {
    val plugin = if (kts) """    id("java-library")""" else "    id 'java-library'"
    val alias = if (kotlinJvm) "\n    alias(libs.plugins.jetbrains.kotlin.jvm)" else ""
    val kotlin = if (kotlinJvm) "kotlin {\n    compilerOptions {\n        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17\n    }\n}\n" else ""
    return "// Agent workspace only (see src/main/java/ai/README.md). No production module may depend on :ai.\n" +
        "plugins {\n$plugin$alias\n}\n" +
        "java {\n    sourceCompatibility = JavaVersion.VERSION_17\n    targetCompatibility = JavaVersion.VERSION_17\n}\n" + kotlin
}

/** Event names per source file (class name) from `firebaseEvent("Name"`, or null when the app doesn't use firebaseEvent. */
internal fun firebaseEvents(p: Project): Map<String, List<String>>? {
    // firebaseEvent("x") in the app; event("x") / Ads.event("x") inside the generated modules (the name may sit on the next line)
    val call = Regex("""(?:firebaseEvent|\bevent)\(\s*"([^"$]+)"""")
    val found = p.codeModules.filter { it.name != ":ai" }.flatMap { m -> sourceFiles(m, listOf(glob("*.kt"), glob("*.java"))) }
        .mapNotNull { f ->
            val text = f.readText()
            if ("firebaseEvent(" !in text && "event(" !in text) return@mapNotNull null
            // skip commented-out calls
            val active = text.lines().filterNot { Regex("""^\s*(//|\*)""").containsMatchIn(it) }.joinToString("\n")
            f.nameWithoutExtension to call.findAll(active).map { it.groupValues[1] }.distinct().toList()
        }
    // the ads module's placements: their events get their names at run time, from AdPlacements.kt
    val placements = p.codeModules.flatMap { m -> sourceFiles(m, listOf(Regex("""^AdPlacements\.kt$"""))) }
        .map { f -> f.nameWithoutExtension to parsePlacements(f.readText()).flatMap { (n, k) -> placementEvents(n, k).map { it.first } } }
    // the screens' interstitial / app-open events: `<screen>_inter_show`, named at run time from BaseActivity
    val screens = projectAdScreens(p).map { (cls, screen, _) -> cls to screenAdEvents(screen).map { it.first } }
    val all = found + placements + screens
    if (all.isEmpty()) return null
    return all.filter { it.second.isNotEmpty() }.groupBy({ it.first }, { it.second }).mapValues { (_, v) -> v.flatten().distinct() }.toSortedMap()
}

private fun crashlyticsUrl(p: Project): String? {
    val id = p.firebaseProjectId ?: return null
    val pkg = p.packageName ?: return null
    return "https://console.firebase.google.com/project/$id/crashlytics/app/android:$pkg/issues?state=open&time=7d&types=crash"
}

internal fun eventDoc(p: Project, events: Map<String, List<String>>): String {
    val sb = StringBuilder("# Firebase Analytics events\n\n")
    crashlyticsUrl(p)?.let { sb.append("**Crashlytics:** [open crashes]($it)\n\n") }
    val definedIn = firebaseEventDefinition(p)
    val box = eventBoxDefinition(p)
    sb.append(
        """
        |Every active `firebaseEvent(...)` call in the app, grouped by the screen (class) that fires it. Commented-out calls are
        |not listed. Update this file **in the same change** as the code (see ../README.md, "Analytics event sync").
        |
        |## How firebaseEvent is wired
        |
        |- ${definedIn?.let { "Defined in `$it`" } ?: "Not in the app yet: `artisan make:firebase` adds it"} as `firebaseEvent(name, bundle)`, callable from
        |  any module that depends on the analytics module (Activity, Fragment, ViewModel, background thread). Each call logs to Firebase Analytics, prints `I/GlobalFirebaseEventNameTag <name>`
        |  in debug builds, and shows the name in the event box when that's on.
        |- **Event box** (${box?.let { "`$it`" } ?: "the [Event Box](https://github.com/JpOriginDev/event-box) library, from `artisan make:firebase`"}): a floating
        |  bubble that lists events as they fire (with their parameters, and a warning when one breaks a Firebase limit), on every
        |  screen. For testing, set `EVENT_BOX = true` in `config/app.kt`; `Analytics.init(this)` in
        |  `Application.onCreate()` sets it up. **Set it back to `false` before a release.**
        |- **Bypass** (`config/events.kt`) controls what the box shows. Hidden events still go to Firebase and
        |  logcat. `BOX_BYPASS = false` shows everything. Otherwise `BYPASS_SUFFIXES` (lifecycle by default:
        |  `_on_create`, `_on_resume`, ...), `BYPASS_PREFIXES` and `BYPASS_NAMES` hide events, and `ALWAYS_SHOW` wins over them.
        |  The rules are snake_case like the names. The module's README.md has the rest (Crashlytics, Remote Config, Messaging).
        |- Without the box: `artisan app:logcat GlobalFirebaseEventNameTag` (or `adb logcat -s GlobalFirebaseEventNameTag`).
        |- In code: `firebaseEvent("splash_on_create")`; with values: `firebaseEvent("home_contact_click", bundleOf("source" to "list"))`.
        |- Not analytics: `logging(...)` lines (debug logs, ad-load plumbing, errors) are not listed here.
        |
        |## How to name an event
        |
        || Rule | Example |
        ||---|---|
        || snake_case: lowercase letters, digits and `_`, starting with a letter | `splash_on_create`, not `SplashActivity_onCreate` |
        || Under 30 characters (Firebase allows 40; short names stay readable in the console) | `setting_theme_dialog_show` (25) |
        || Shape: screen, then the thing, then the action | `home_contact_perm_grant` |
        || One prefix per screen, used by all of its events | `splash_*`, `home_*`, `permi_*`, `setting_*` |
        || Lifecycle | `_on_create`, `_on_resume`, `_on_pause`, `_on_destroy`, `_on_backpress` |
        || Taps | `_click`, `_long_click`, `_swipe`, `_toggle_on` / `_toggle_off` |
        || Dialogs | `_dialog_show`, `_dialog_dismiss`, `_dialog_ok_click`, `_dialog_cancel_click` |
        || Permissions | `_ask`, `_grant`, `_deny_1st`, `_deny_2nd` (don't ask again), `_back`, `_settings_open` |
        || Ads | `<screen>_<inter / nat / banner / open / reward>_<loading / loaded / failed / show / click>` |
        || Too long: shorten the words, never the action | `activity` `act`, `fragment` `frag`, `dialog` `dlg`, `permission` `perm`, `notification` `noti`, `button` `btn` |
        || Never rename a shipped event just for style | A new name is a new event in Firebase: the old history doesn't carry over |
        |
        |Add one: call `firebaseEvent("<name>")` in the code and add its row under the screen's heading here, in the same change.
        |Compare the code and this file: `artisan check:events` checks these rules (the git hook does it on every commit).
        |
        |## Row format
        |
        |Each screen: `## ClassName`, the file path, then one row per event:
        |
        |- **Event name**: in backticks.
        |- **Fired from**: the method, view or callback that calls it (`onCreate()`, `btn_save` click, `phoneLauncher` result).
        |- **When**: when it fires in user terms; every `Bundle` key and its values; say when personal data (numbers, names,
        |  message text) is **not** logged.
        |
        |Sections whose title starts with `Example` are samples: artisan and the checks skip them. Keep them as a guide or
        |delete them once real screens are here.
        |
        |## Example: SplashActivity (lifecycle)
        |
        |`app/src/main/java/com/example/app/SplashActivity.kt`
        |
        || Event name            | Fired from              | When                                                        |
        ||-----------------------|-------------------------|-------------------------------------------------------------|
        || `splash_on_create`    | `onCreate()`            | Splash screen created (cold start)                          |
        || `splash_on_resume`    | `onResume()`            | Splash shown again, e.g. after the update dialog            |
        || `splash_on_backpress` | `OnBackPressedCallback` | User presses back on the splash; the app closes             |
        || `splash_to_home`      | `startTimer()` callback | Timer done, opening HomeActivity (permissions already given) |
        |
        |## Example: PermissionActivity (a permission flow)
        |
        |`app/src/main/java/com/example/app/PermissionActivity.kt`
        |
        || Event name                 | Fired from                      | When                                                                     |
        ||----------------------------|---------------------------------|--------------------------------------------------------------------------|
        || `permi_on_create`          | `onCreate()`                    | Permission screen created                                                |
        || `permi_phone_ask`          | `ask()`                         | About to request `READ_PHONE_STATE` + `CALL_PHONE`                       |
        || `permi_phone_grant`        | `phoneLauncher` result          | User allowed the phone permissions                                       |
        || `permi_phone_deny_1st`     | `phoneLauncher` result          | First denial; the rationale can still be shown, so the app asks again    |
        || `permi_phone_deny_2nd`     | `phoneLauncher` result          | Denied again / "don't ask again": the app stops asking                   |
        || `permi_phone_settings_open`| rationale dialog, Settings tap  | User sent to the app's system settings to allow it by hand               |
        || `permi_noti_ask`           | `ask()`                         | About to request `POST_NOTIFICATIONS` (Android 13+)                      |
        || `permi_noti_grant`         | `notifiLauncher` result         | User allowed notifications                                               |
        || `permi_noti_deny_1st`      | `notifiLauncher` result         | First denial of notifications                                            |
        || `permi_back_dialog_show`   | `onBackPressed` before finishing| "Permissions needed" dialog shown                                        |
        || `permi_back_dialog_ok_click` | dialog OK button              | User goes back to the permission flow                                    |
        |
        |## Example: SettingsFragment (dialogs and ads)
        |
        |`app/src/main/java/com/example/app/settings/SettingsFragment.kt`
        |
        || Event name                  | Fired from                       | When                                                                   |
        ||-----------------------------|----------------------------------|------------------------------------------------------------------------|
        || `setting_theme_dialog_show` | `showThemeDialog()`              | Theme picker opened                                                    |
        || `setting_theme_select`      | theme list item click            | Theme chosen; `bundleOf("theme" to "dark" / "light" / "system")`        |
        || `setting_rate_click`        | `btn_rate` click                 | User taps "Rate us"                                                    |
        || `setting_nat_loading`       | before `loadAd(...)`             | Native ad requested                                                    |
        || `setting_nat_loaded`        | `onAdLoaded()`                   | Native ad ready                                                        |
        || `setting_nat_failed`        | `onAdFailedToLoad()`             | Native ad failed; `bundleOf("code" to <error code>)`                   |
        |""".trimMargin(),
    )
    // the app's real events, one section per class (make:ai pre-fills the names)
    for ((screen, names) in events) {
        val w = maxOf(26, (names.maxOfOrNull { it.length } ?: 0) + 2)
        sb.append("\n## $screen\n\n")
        screenSource(p, screen)?.let { sb.append("`$it`\n\n") }
        eventTable(w).forEach { sb.append(it).append('\n') }
        names.forEach { sb.append("| ${"`$it`".padEnd(w)} |  |  |\n") }
    }
    return sb.toString()
}

internal fun aiOverview(p: Project, version: String): String {
    val title = version.removePrefix("v_").split('_').let { g -> "v${g[0]}.${g[1]}" + g.drop(2).joinToString("") { " $it" } }
    val crash = crashlyticsUrl(p)?.let { ">\n> Crash reference: [Firebase Crashlytics, open crashes]($it)\n" } ?: ""
    return """
        |# $title — Overview
        |
        |> A summary of the $title work. Full notes per bug list / feedback round are in the `phase_N.md` files.
        |$crash
        |---
        |
        |## At a glance
        |
        || Phase | File | Summary | Status |
        ||---|---|---|---|
        || 1 | [phase_1.md](phase_1.md) | _(fill when phase starts)_ | `[~]` |
        |
        |## Plans
        |
        |$PLANS_START
        || Version | What | Plan | Status |
        ||---|---|---|---|
        |$PLANS_END
        |""".trimMargin()
}

internal fun aiReadme(p: Project, version: String): String {
    val app = p.appModule?.name ?: ":app"
    val others = p.modules.map { it.name }.filter { it != app && it != ":ai" }
    val graph = (if (others.isEmpty()) app else "$app ── ${others.joinToString(" / ")}").let { prod ->
        val w = maxOf(prod.length, ":ai  ── agent workspace only".length) + 6
        prod.padEnd(w) + "(production graph)\n" + ":ai  ── agent workspace only".padEnd(w) + "(isolated)"
    }
    val tree = buildList {
        add("ai/src/main/java/ai/")
        add("├── README.md                 (this file)")
        add("├── assets/                   (img.png, img_1.png, ... reference screenshots)")
        add("├── event/")
        add("│   ├── event.md              (every active firebaseEvent, one table per screen)")
        add("│   └── event_sheet.xlsx      (generated from event.md: never edit)")
        add("├── plan/")
        add("│   ├── MASTER_OVERVIEW.md    (feature index + apply order: start here)")
        add("│   └── <feature>/            (overview.md, reference/*.txt, apply_bundle.ps1)")
        add("├── scripts/                  (README.md rules, recolor.py, figma_compare.py, ... helper scripts)")
        add("├── skill/                    (logging.md, permission.md, analytics_events.md, crash_hardening.md)")
        add("├── test/")
        add("│   ├── test_cases.md         (the index of the edge cases, the rules of a test run)")
        add("│   └── cases/                (one file per area; app.md: this app's own)")
        add("└── workflow/")
        add("    └── ${"$version/".padEnd(22)}(overview.md, phase_1.md)")
    }.joinToString("\n")
    val template = object {}.javaClass.getResource("/templates/ai/README.md")?.readText()?.replace("\r\n", "\n")
        ?: throw CliError("README template missing from the artisan install.")
    return template
        .replace("{{PROD_LIST}}", (listOf(app) + others).joinToString(", ") { "`$it`" })
        .replace("{{GRAPH}}", graph)
        .replace("{{TREE}}", tree)
        .replace("{{VERSION_DIR}}", version)
}

/** plan/MASTER_OVERVIEW.md: the entry point for re-applying every shipped feature bundle to a new project copy. */
internal fun planIndexDoc(p: Project): String = """
    |# MASTER — Re-apply every shipped feature to a new project copy
    |
    |**Start here.** This is the single entry point for porting the features built in `${p.root.name}` into a new
    |zip/copy of the same project. When a new copy arrives, copy the whole `plan/` folder into its `ai/src/main/java/ai/`
    |and say: **"apply the plan MASTER_OVERVIEW"**.
    |
    |Each feature is a bundle: `plan/<feature>/overview.md` (self-contained re-apply guide), `reference/` (final source
    |of every new or modified file, with a `.txt` suffix so it never compiles) and, optionally, `apply_bundle.ps1`.
    |Create one from git with `artisan make:bundle <feature> --since <tag>`; it adds a row to the index below.
    |(Plain plan files, `plan/<name>.md`, come from `artisan make:plan <name>`.)
    |
    |## Instructions for the agent (read first)
    |
    |1. Do not re-design or rewrite any feature, and do not ask the developer to re-explain it. Each one is fully
    |   specified in its own `overview.md` plus `reference/` snapshots. This file says **which bundles, in which order,
    |   and which snapshot wins** where bundles touch the same file.
    |2. For each bundle with **Apply? = Yes**, in the order of section 2:
    |   - Run its script as a dry run first: `powershell -ExecutionPolicy Bypass -File apply_bundle.ps1`.
    |     `ADD` = new file missing, `identical` = already applied, `DIFFERS` = needs a merge or a replace,
    |     `TARGET MISSING` = moved or renamed in the new copy, so find it.
    |   - Then `-Apply` (new files only). Use `-Apply -IncludeModified` only when the target's copy of a modified file
    |     has no changes of its own; otherwise **merge by hand** following the bundle's `overview.md`. Never drop the
    |     new copy's own changes.
    |   - No script: follow the bundle's `overview.md` checklist.
    |3. Analytics: merge the bundle's event rows into `ai/src/main/java/ai/event/event.md`. Copy rows only; never
    |   replace the file.
    |4. Build (`gradlew assembleDebug`) and fix compile errors.
    |5. Report what was added, replaced and merged, and what could not be applied. Then hand the developer each
    |   bundle's device checklist.
    |
    |---
    |
    |## 1. Feature index
    |
    || # | Feature | Folder | Script | State | Apply? |
    ||---|---|---|---|---|---|
    |
    |## 2. Apply order and why
    |
    |_(list the bundles in dependency order; for a file several bundles touch, the later bundle's snapshot wins)_
    |
    |## 3. Every plan and its status
    |
    |$PLANS_START
    || Plan | Version | Status |
    ||---|---|---|
    |$PLANS_END
    |""".trimMargin()
