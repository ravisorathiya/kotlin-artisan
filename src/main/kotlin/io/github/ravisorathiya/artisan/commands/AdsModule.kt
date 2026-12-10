package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import com.github.ajalt.mordant.rendering.TextStyle
import java.io.File

// ---------- make:ads v2: placements, layouts, the refresh of an existing module ----------

internal const val SHIMMER = "com.facebook.shimmer:shimmer"
internal const val MAVEN_SHIMMER = "https://repo1.maven.org/maven2/com/facebook/shimmer/shimmer/maven-metadata.xml"
internal const val SHIMMER_FALLBACK = "0.5.0"

/** The app's own placements file: written once, never refreshed. */
internal const val AD_PLACEMENTS = "AdPlacements.kt"

/** Hashes of the ads files older make:ads versions wrote (before the managed marker): such a file wasn't edited. */
private val OLD_ADS_TEMPLATES = setOf(
    "7982c742de04", "8a117b500ab2", // Ads.kt
    "4e87990c96da", // AppOpenAds.kt
    "6e02686fd77c", "72613e02a531", "49d8f212f741", // BannerAds.kt
    "15956a4851e7", // Interstitial.kt
    "0dfd10ca5842", // MoreApps.kt
    "1a85914db49b", "54b1dd408617", // MoreAppsViews.kt
    "7ed00688d4d2", "384f70b50937", // NativeAds.kt
    "ccaed2a4546d", "079b91e97fda", "9da6ac582c58", "38417779239a", "28209a666506", // README.md
    "7a6ac61e85f9", // SplashAd.kt
)

/** An ads resource as written into the module: the managed marker, then the template. */
/** [text] without its `<?xml ... ?>` line: Android doesn't need it, and the managed marker has to come first. */
internal fun xmlBody(text: String): String = text.replaceFirst(Regex("""^﻿?<\?xml[^>]*\?>[ \t]*(\r?\n)?"""), "")

/** An XML resource artisan owns: the marker comment on the first line (no `<?xml ?>` line, it may only come first). */
internal fun managedXml(text: String): String = xmlBody(text).let { "<!-- artisan:managed ${hash12(it)} -->\n$it" }

internal fun adsResource(path: String): String = coreStub("ads", CoreFile("res", path))

/** The sample AdPlacements.kt for an app whose package is [app] (its Firebase package [firebasePkg]). */
internal fun adPlacementsSource(app: String, firebasePkg: String): String =
    fillCore(coreStub("ads", AD_PLACEMENTS).replace("{{APP}}.firebase", firebasePkg), app, "$app.core.ads")

/** The placements declared in an AdPlacements.kt: (name, BANNER / NATIVE). */
internal fun parsePlacements(text: String): List<Pair<String, String>> =
    Regex("""Placement\.(banner|native)\(\s*(?:name\s*=\s*)?"([A-Za-z0-9_]+)"""")
        .findAll(text.replace(Regex("""/\*[\s\S]*?\*/"""), "").replace(Regex("""//[^\n]*"""), ""))
        .map { it.groupValues[2] to it.groupValues[1].uppercase() }.distinctBy { it.first }.toList()

/** The events of one placement: (name, fired from, when). */
internal fun placementEvents(name: String, format: String): List<Triple<String, String, String>> {
    val (kind, what) = if (format == "BANNER") "banner" to "banner" else "nat" to "native"
    val call = if (format == "BANNER") "`Ads.banner()`" else "`Ads.native()`"
    val size = if (format == "BANNER") "" else "; `size`"
    return listOf(
        Triple("${name}_${kind}_load", call, "The $name $what started loading$size"),
        Triple("${name}_${kind}_show", call, "The $name $what was shown$size"),
        Triple("${name}_${kind}_fail", call, "The $name $what could not load (More Apps or nothing instead)$size, `error`"),
        Triple("${name}_${kind}_click", "the ad", "User tapped the $name $what$size"),
        Triple("${name}_more_show", call, "A More Apps card was shown in the $name slot"),
        Triple("${name}_more_click", "the card", "User tapped the More Apps card in the $name slot"),
    )
}

/** Adds the event.md rows of every placement in [placementsFile] that has none. The number added, or null. */
internal fun documentPlacementEvents(p: Project, placementsFile: File): Int? {
    val doc = eventFile(p)?.takeIf { it.isFile } ?: return null
    if (!placementsFile.isFile) return null
    var text = doc.readText()
    val have = parseEventDoc(text).values.flatten().map { it.first }.toSet()
    var added = 0
    for ((name, format) in parsePlacements(placementsFile.readText())) {
        for ((event, from, whenText) in placementEvents(name, format).filter { it.first !in have }) {
            if (event.length > EVENT_MAX || !Regex("""^[a-z][a-z0-9_]*$""").matches(event)) continue
            text = addEventRow(text, "AdPlacements", event, from, whenText, p.rel(placementsFile))
            added++
        }
    }
    if (added == 0) return null
    doc.writeText(text)
    syncEventSheet(p)
    return added
}

/** Placement names too long or not snake_case for their events (EVENT_MAX), with why. */
internal fun badPlacementNames(text: String): List<String> = parsePlacements(text).mapNotNull { (name, format) ->
    val longest = placementEvents(name, format).maxBy { it.first.length }.first
    when {
        !Regex("""^[a-z][a-z0-9_]*$""").matches(name) -> "$name: snake_case only (lowercase, digits, _)"
        longest.length > EVENT_MAX -> "$name: $longest is ${longest.length} characters, events stop at $EVENT_MAX (16 for the name)"
        else -> null
    }
}

// ---------- re-running make:ads: refresh the module ----------

/** What a refresh did, per file. */
internal class AdsRefresh(
    val rows: List<Row>,
    val notes: List<String>,
    /** The module's AdPlacements.kt. */
    val placements: File,
)

/** The module's Kotlin source folder and its namespace (for R). */
private fun adsSourceDir(module: Module, pkg: String) = File(module.dir, "src/main/java/${pkg.replace('.', '/')}")

private fun moduleNamespace(module: Module, fallback: String): String =
    module.buildFile?.readText()?.let { Regex("""namespace\s*=?\s*["']([\w.]+)["']""").find(it)?.groupValues?.get(1) } ?: fallback

/**
 * Brings an existing ads module up to this artisan: every file artisan owns is replaced when nobody changed it, kept
 * with a `.new` next to it when someone did (resources are kept as they are: they're the app's restyle). AdPlacements.kt
 * is never touched (created when missing). AdsConstant gets the keys it lacks; the build gets the shimmer.
 */
internal fun refreshAdsModule(p: Project, module: Module, pkg: String, fm: FirebaseModule, latest: (String) -> String? = ::fetchLatestVersion): AdsRefresh {
    val src = adsSourceDir(module, pkg)
    val ns = moduleNamespace(module, pkg)
    val app = appOf(pkg)
    fun tpl(name: String) = fillCore(coreStub("ads", name).replace("{{APP}}.firebase", fm.pkg).replace(ModuleKind.FIREBASE.defaultPath, fm.name), app, ns)
    // older versions' hashes were taken over their own placeholders
    fun normalized(text: String) = text.replace("\r\n", "\n").replace(pkg, "{{PACKAGE}}").replace(fm.pkg, "{{FIREBASE}}")
        .replace(fm.name, "{{FIREBASE_MODULE}}").replace(module.name, "{{MODULE}}")
    val rows = mutableListOf<Row>()
    val notes = mutableListOf<String>()
    fun row(f: File, what: String, tone: TextStyle) = rows.add(Row(listOf(p.rel(f), what), colors = listOf(null, tone)))

    val code = adsSources().filter { it !in ModuleKind.ADS.owned }.map { File(src, it) to tpl(it.substringAfterLast('/')) } +
        (File(module.dir, "README.md") to tpl("README.md"))
    for ((f, t) in code) {
        val written = managedSource(f.name, t)
        if (!f.exists()) { f.parentFile.mkdirs(); f.writeText(written); row(f, "added", Tone.OK); continue }
        val raw = f.readText()
        val (body, unedited) = managedCodeState(raw)
        when {
            body.replace("\r\n", "\n") == t -> { if (!unedited) f.writeText(written); row(f, "already current", Tone.DIM) }
            unedited || hash12(normalized(raw)) in OLD_ADS_TEMPLATES -> { f.writeText(written); row(f, "updated (you hadn't changed it)", Tone.OK) }
            else -> { File(f.parentFile, f.name + ".new").writeText(t); row(File(f.parentFile, f.name + ".new"), "you changed ${f.name}: the new version is next to it, merge then delete the .new", Tone.WARN) }
        }
    }
    val res = File(module.dir, "src/main/res")
    for (path in ADS_RES) {
        val f = File(res, path)
        val t = xmlBody(adsResource(path))
        if (!f.exists()) { f.parentFile.mkdirs(); f.writeText(managedXml(t)); row(f, "added", Tone.OK); continue }
        val (body, unedited) = managedCodeState(f.readText())
        when {
            body.replace("\r\n", "\n") == t -> row(f, "already current", Tone.DIM)
            unedited -> { f.writeText(managedXml(t)); row(f, "updated (you hadn't changed it)", Tone.OK) }
            else -> row(f, "your version (restyled), kept", Tone.DIM)
        }
    }
    // 0.21's layout names: an unedited one goes (the new name replaces it), an edited one stays with a note
    for ((old, new) in RENAMED_ADS_LAYOUTS) {
        val f = File(res, "layout/$old.xml")
        if (f.isFile) {
            if (managedCodeState(f.readText()).second) { f.delete(); row(f, "removed: now layout/$new.xml", Tone.OK) }
            else notes += "${p.rel(f)}: you restyled it. The module reads layout/$new.xml now: move your changes there, then delete it."
        }
        p.appModule?.let { File(it.dir, "src/main/res/layout/$old.xml") }?.takeIf { it.isFile }?.let {
            notes += "${p.rel(it)} overrides an old name: rename it to $new.xml so it still wins."
        }
    }
    val placements = File(src, AD_PLACEMENTS)
    if (!placements.exists()) {
        placements.writeText(adPlacementsSource(app, fm.pkg))
        row(placements, "created: your placements, one line each (never changed again)", Tone.OK)
    } else row(placements, "yours, left as is", Tone.DIM)

    addAdsKeys(fm.adsConstant.readText())?.let { fm.adsConstant.writeText(it); row(fm.adsConstant, "the ad keys it lacked, added at the end", Tone.WARN) }
    module.buildFile?.let { b -> addShimmer(p, b, latest)?.let { (file, text) -> file.writeText(text); row(file, "the shimmer library added", Tone.WARN) } }
    // the helpers the newer code expects that are the app's (written once, never refreshed)
    for (owned in ModuleKind.ADS.owned - AD_PLACEMENTS) {
        val f = File(src, owned)
        if (!f.exists()) { f.parentFile.mkdirs(); f.writeText(tpl(owned.substringAfterLast('/'))); row(f, "added (yours from now on)", Tone.OK) }
    }
    module.buildFile?.let { b -> upgradeAdsBuild(p, b, latest)?.let { text -> b.writeText(text); row(b, "what the newer module needs: common, theme, UMP, material, activity, view binding", Tone.WARN) } }
    if (File(src, "compose/AdsCompose.kt").isFile) notes += "compose/AdsCompose.kt is from an older make:ads: the module is views only now. Delete it, or keep it as your own code."
    badPlacementNames(placements.readText()).forEach { notes += "AdPlacements.kt: $it" }
    return AdsRefresh(rows, notes, placements)
}

/** The shimmer dependency in the ads module's build file (the catalog when the module uses it). Null when it's there. */
internal fun addShimmer(p: Project, buildFile: File, latest: (String) -> String? = ::fetchLatestVersion): Pair<File, String>? {
    val build = buildFile.readText()
    if ("shimmer" in build) return null
    val version = latest(MAVEN_SHIMMER) ?: SHIMMER_FALLBACK
    val kts = buildFile.name.endsWith(".kts")
    val tomlFile = File(p.root, "gradle/libs.versions.toml")
    val catalog = tomlFile.isFile && Regex("""\blibs\.(?!plugins\.)[\w.]+""").containsMatchIn(build)
    val line = if (catalog) {
        var toml = tomlFile.readText()
        val key = libraryKey(toml, SHIMMER) ?: "facebook-shimmer".also {
            toml = addTomlEntry(toml, "libraries", "facebook-shimmer = { module = \"$SHIMMER\", version = \"$version\" }")
            tomlFile.writeText(toml)
        }
        "implementation(libs.${catalogAccessor(key)})"
    } else if (kts) "implementation(\"$SHIMMER:$version\")" else "implementation '$SHIMMER:$version'"
    // after the lifecycle line, like a new module has it; else first in dependencies
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val after = Regex("""(?m)^([ \t]*)\S*lifecycle[.-]process\S*[ \t]*$""").find(build)
        ?: return buildFile to addDependencyLine(build, line)
    val indent = after.groupValues[1]
    val at = after.range.last + 1
    return buildFile to build.substring(0, at).trimEnd('\r', '\n') + nl + nl + indent + "// the shimmer each slot shows while its ad loads" + nl + indent + line + nl + build.substring(at).trimStart('\r', '\n').let { if (it.startsWith("}")) it else nl + it }
}

/**
 * An older ads module's build file with what today's code needs: :core:common, UMP, material, activity-ktx (from the
 * catalog when the module uses it) and view binding. Null when it has them all.
 */
internal fun upgradeAdsBuild(p: Project, buildFile: File, latest: (String) -> String? = ::fetchLatestVersion): String? {
    var build = buildFile.readText()
    val start = build
    val kts = buildFile.name.endsWith(".kts")
    val tomlFile = File(p.root, "gradle/libs.versions.toml")
    val catalog = tomlFile.isFile && Regex("""\blibs\.(?!plugins\.)[\w.]+""").containsMatchIn(build)
    var toml = if (catalog) tomlFile.readText() else ""
    for (kind in listOf(ModuleKind.COMMON, ModuleKind.THEME)) {
        val path = kind.pathIn(p) ?: continue
        if (!Regex("""project\(\s*["']${Regex.escape(path)}["']\s*\)""").containsMatchIn(build)) {
            build = addDependencyLine(build, "implementation(project(${if (kts) "\"$path\"" else "'$path'"}))")
        }
    }
    for ((lib, key) in listOf(
        "com.google.android.ump:user-messaging-platform" to "ump",
        "com.google.android.material:material" to "material",
        "androidx.activity:activity-ktx" to "androidx-activity-ktx",
    )) {
        if (lib in build || (catalog && libraryKey(toml, lib)?.let { "libs.${catalogAccessor(it)}" in build } == true)) continue
        val version = latest(mavenMetadata(lib)) ?: CORE_FALLBACKS.getValue(lib)
        val line = if (catalog) {
            val k = libraryKey(toml, lib) ?: key.also { toml = addTomlEntry(toml, "libraries", "$key = { module = \"$lib\", version = \"$version\" }") }
            "implementation(libs.${catalogAccessor(k)})"
        } else if (kts) "implementation(\"$lib:$version\")" else "implementation '$lib:$version'"
        build = addDependencyLine(build, line)
    }
    if (!Regex("""viewBinding\s*(=\s*)?true""").containsMatchIn(build)) {
        val android = Regex("""(?m)^android\s*\{[ \t]*\r?\n""").find(build)
        if (android != null) {
            val nl = if ("\r\n" in build) "\r\n" else "\n"
            val at = android.range.last + 1
            build = build.substring(0, at) + "    buildFeatures {$nl        viewBinding ${if (kts) "= " else ""}true$nl    }$nl$nl" + build.substring(at)
        }
    }
    if (catalog && toml != tomlFile.readText()) tomlFile.writeText(toml)
    return build.takeIf { it != start }
}

/** make:ads when the module is there: refresh it, then the event rows and the agents' skill. */
internal fun updateAdsModule(ctx: Ctx, p: Project, module: Module, pkg: String) {
    val fm = findFirebaseModule(p) ?: throw io.github.ravisorathiya.artisan.core.CliError("No Firebase module: the ads module reads its keys from it.")
    Ui.say("${module.name} is already here: bringing it up to this artisan (AdPlacements.kt and AdsConstant stay yours).", Tone.DIM)
    // today's Ads.kt reads the app's theme (setColors { }): the theme module comes first when it's missing
    val theme = ensureCommonModule(p) + ensureCoreModule(Project.find(p.root) ?: p, ModuleKind.THEME)
    theme.forEach { Ui.say("  $it: created (a core module today's ads code uses)", Tone.OK) }
    refreshCoreCode(Project.find(p.root) ?: p, ModuleKind.COMMON).forEach { (f, what) -> Ui.say("  $f: $what (the common module today's code uses)", Tone.OK) }
    val r = refreshAdsModule(Project.find(p.root) ?: p, module, pkg, fm)
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory }?.let { ws ->
        val a = refreshAiTemplates(ws, listOf("skill/ads.md", "skill/README.md"))
        (a.added + a.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in a.added) "added" else "updated"} (the ads skill for agents)", Tone.DIM) }
    }
    val fixed = documentAdsModuleEvents(p, adsSourceDir(module, pkg))
    val placed = documentPlacementEvents(p, r.placements)
    Ui.table("make:ads: update ${module.name}", listOf("File", "What"), r.rows, empty = "Nothing to update")
    if (fixed != null || placed != null) Ui.say("  event.md: ${(fixed ?: 0) + (placed ?: 0)} rows added (the module's own events and your placements'), the sheet too", Tone.DIM)
    r.notes.forEach { Ui.say("  $it", Tone.WARN) }
    Ui.say("  Sync Gradle. The calls: Ads.banner / Ads.native / Ads.inter / Ads.interThenFinish / Ads.splash, with the placements in ${p.rel(r.placements)}.", Tone.DIM)
    Ui.say("  The old calls (BannerAds.show, NativeAds.show, Interstitial.show, SplashAd.show) still work, marked deprecated: Android Studio offers the replacement.", Tone.DIM)
}

/** The module's own events (ADS_EVENTS) for a module already on disk. The number added, or null. */
internal fun documentAdsModuleEvents(p: Project, src: File): Int? {
    val doc = eventFile(p)?.takeIf { it.isFile } ?: return null
    var text = doc.readText()
    val have = parseEventDoc(text).values.flatten().map { it.first }.toSet()
    var added = 0
    for ((section, file, events) in ADS_EVENTS) {
        val source = src.walkTopDown().firstOrNull { it.isFile && it.path.replace('\\', '/').endsWith(file) }?.let { p.rel(it) }
        for ((name, from, whenText) in events.filter { it.first !in have }) {
            text = addEventRow(text, section, name, from, whenText, source)
            added++
        }
    }
    if (added == 0) return null
    doc.writeText(text)
    syncEventSheet(p)
    return added
}
