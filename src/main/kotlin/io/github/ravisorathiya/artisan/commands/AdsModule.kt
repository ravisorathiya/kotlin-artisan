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

private val NATIVE_SIZES = listOf("small", "medium", "big", "full")

/** The module's resources (src/main/res), from templates/ads/res: layouts, shimmers, colors, strings. */
internal val ADS_RES: List<String> = listOf("values/ads_colors.xml", "values/ads_strings.xml") +
    listOf("ads_card", "ads_button", "ads_badge", "ads_shimmer_block").map { "drawable/$it.xml" } +
    NATIVE_SIZES.flatMap { listOf("layout/ads_native_$it.xml", "layout/ads_native_${it}_shimmer.xml", "layout/ads_more_$it.xml") } +
    listOf("layout/ads_more_banner.xml", "layout/ads_banner_shimmer.xml", "layout/ads_wait_loader.xml")

/** The app's own placements file: written once, never refreshed. */
internal const val AD_PLACEMENTS = "AdPlacements.kt"

/** Hashes of the ads files older make:ads versions wrote (before the managed marker): such a file wasn't edited. */
private val OLD_ADS_TEMPLATES = setOf(
    "7982c742de04", "8a117b500ab2", // Ads.kt
    "c00ab36b48f9", // AdsCompose.kt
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
internal fun managedXml(text: String) = "<!-- artisan:managed ${hash12(text)} -->\n$text"

internal fun adsResource(path: String): String =
    object {}.javaClass.getResource("/templates/ads/res/$path")?.readText()?.replace("\r\n", "\n")
        ?: throw io.github.ravisorathiya.artisan.core.CliError("Template res/$path missing from the artisan install.")

/** One placement of the sample AdPlacements.kt: its line, and the AdsConstant keys it needs. */
private class SamplePlacement(val comment: String?, val code: String, val keys: List<String>)

private val SAMPLE_PLACEMENTS = listOf(
    SamplePlacement(
        "// 📏 a banner: the Banner More Apps pair by default",
        "val main = Placement.banner(\"main\", unit = { AdsConstant.mainBannerAd }, show = { AdsConstant.showMainBannerAd })",
        listOf("mainBannerAd", "showMainBannerAd"),
    ),
    SamplePlacement(
        "// 🌍 the language screen: natives with its own More Apps pair",
        "val lang = Placement.native(\n        \"lang\", NativeSize.SMALL, unit = { AdsConstant.languageSmallNativeAd }, show = { AdsConstant.showLanguageNativeAd },\n        moreApps = MoreAppsKeys.language,\n    )",
        listOf("languageSmallNativeAd", "showLanguageNativeAd"),
    ),
    SamplePlacement(
        null,
        "val langBig = Placement.native(\n        \"lang_big\", NativeSize.BIG, unit = { AdsConstant.langBigNativeBanner }, show = { AdsConstant.showBigNativeLanguage },\n        moreApps = MoreAppsKeys.language,\n    )",
        listOf("langBigNativeBanner", "showBigNativeLanguage"),
    ),
    SamplePlacement(
        "// 🚪 the exit dialog: a medium native with the Native More Apps pair",
        "val exit = Placement.native(\n        \"exit\", NativeSize.MEDIUM, unit = { AdsConstant.nativeExitDialogAds }, show = { AdsConstant.showAdsExitDialog },\n        moreApps = MoreAppsKeys.native,\n    )",
        listOf("nativeExitDialogAds", "showAdsExitDialog"),
    ),
)

/** The first AdPlacements.kt: the sample placements whose keys [adsConstant] has. */
internal fun adPlacementsSource(pkg: String, firebasePkg: String, adsConstant: String): String {
    val have = SAMPLE_PLACEMENTS.filter { s -> s.keys.all { Regex("""\b(var|val)\s+$it\b""").containsMatchIn(adsConstant) } }
    val body = if (have.isEmpty()) "    // val main = Placement.banner(\"main\", unit = { AdsConstant.mainBannerAd }, show = { AdsConstant.showMainBannerAd })\n"
    else have.joinToString("") { s -> (s.comment?.let { "\n    $it\n" } ?: "") + "    ${s.code}\n" }.removePrefix("\n")
    return """package $pkg

import $pkg.nativead.NativeSize
import $firebasePkg.remote.AdsConstant

/**
 * Every ad slot of the app, one line each. This file is yours: artisan wrote it once and never changes it.
 *
 * Add a placement: its keys in AdsConstant (a unit and a switch), a line here, then one call in the screen:
 *
 *     val home = Placement.banner("home", unit = { AdsConstant.homeBannerAd }, show = { AdsConstant.showHomeBannerAd })
 *     Ads.banner(this, AdPlacements.home, binding.flBanner)
 *
 * The name is short and snake_case (16 characters at most): every event starts with it (`home_banner_show`).
 * `artisan make:ads` adds the events of a new placement to event.md.
 */
object AdPlacements {
$body}
"""
}

/** The placements declared in an AdPlacements.kt: (name, BANNER / NATIVE). */
internal fun parsePlacements(text: String): List<Pair<String, String>> =
    Regex("""Placement\.(banner|native)\(\s*"([A-Za-z0-9_]+)"""")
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
    val compose = File(src, "compose/AdsCompose.kt").isFile
    fun tpl(name: String) = (object {}.javaClass.getResource("/templates/ads/$name.stub")?.readText()?.replace("\r\n", "\n") ?: "")
        .replace("{{PACKAGE}}", pkg).replace("{{R}}", ns).replace("{{FIREBASE}}", fm.pkg)
        .replace("{{MODULE}}", module.name).replace("{{FIREBASE_MODULE}}", fm.name)
    fun normalized(text: String) = text.replace("\r\n", "\n").replace(pkg, "{{PACKAGE}}").replace(fm.pkg, "{{FIREBASE}}")
        .replace(fm.name, "{{FIREBASE_MODULE}}").replace(module.name, "{{MODULE}}")
    val rows = mutableListOf<Row>()
    val notes = mutableListOf<String>()
    fun row(f: File, what: String, tone: TextStyle) = rows.add(Row(listOf(p.rel(f), what), colors = listOf(null, tone)))

    val code = adsSources(compose).map { File(src, it) to tpl(it.substringAfterLast('/')) } + (File(module.dir, "README.md") to tpl("README.md"))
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
        val t = adsResource(path)
        if (!f.exists()) { f.parentFile.mkdirs(); f.writeText(managedXml(t)); row(f, "added", Tone.OK); continue }
        val (body, unedited) = managedCodeState(f.readText())
        when {
            body.replace("\r\n", "\n") == t -> row(f, "already current", Tone.DIM)
            unedited -> { f.writeText(managedXml(t)); row(f, "updated (you hadn't changed it)", Tone.OK) }
            else -> row(f, "your version (restyled), kept", Tone.DIM)
        }
    }
    val placements = File(src, AD_PLACEMENTS)
    if (!placements.exists()) {
        placements.writeText(adPlacementsSource(pkg, fm.pkg, fm.adsConstant.readText()))
        row(placements, "created: your placements, one line each (never changed again)", Tone.OK)
    } else row(placements, "yours, left as is", Tone.DIM)

    addAdsKeys(fm.adsConstant.readText())?.let { fm.adsConstant.writeText(it); row(fm.adsConstant, "the ad keys it lacked, added at the end", Tone.WARN) }
    module.buildFile?.let { b -> addShimmer(p, b, latest)?.let { (file, text) -> file.writeText(text); row(file, "the shimmer library added", Tone.WARN) } }
    if (!compose) notes += "No Compose wrappers in this module (made for views): run artisan purge ads, then make:ads --ui both, to add them."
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

/** make:ads when the module is there: refresh it, then the event rows and the agents' skill. */
internal fun updateAdsModule(ctx: Ctx, p: Project, module: Module, pkg: String) {
    val fm = findFirebaseModule(p) ?: throw io.github.ravisorathiya.artisan.core.CliError("No Firebase module: the ads module reads its keys from it.")
    Ui.say("${module.name} is already here: bringing it up to this artisan (AdPlacements.kt and AdsConstant stay yours).", Tone.DIM)
    val r = refreshAdsModule(p, module, pkg, fm)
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
