package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File

/*
 * The building blocks that had no list: what the container binds, the ad placements, the Remote Config keys. They read
 * the code each time, like route:list and list:pipes: text in, a list of rows out, a table (or a dashboard section).
 */

/** [src] with its comments blanked out: strings are kept, and so is every line number and position. */
internal fun withoutComments(src: String): String {
    val out = StringBuilder(src.length)
    var i = 0
    fun blank(end: Int) {
        while (i < end) { out.append(if (src[i] == '\n' || src[i] == '\r') src[i] else ' '); i++ }
    }
    fun keep(end: Int) { out.append(src, i, end); i = end }
    while (i < src.length) {
        when {
            src.startsWith("//", i) -> blank(src.indexOf('\n', i).let { if (it < 0) src.length else it })
            src.startsWith("/*", i) -> blank(src.indexOf("*/", i + 2).let { if (it < 0) src.length else it + 2 })
            src.startsWith("\"\"\"", i) -> keep(src.indexOf("\"\"\"", i + 3).let { if (it < 0) src.length else it + 3 })
            src[i] == '"' -> {
                var j = i + 1
                while (j < src.length && src[j] != '"' && src[j] != '\n') j += if (src[j] == '\\') 2 else 1
                keep((j + 1).coerceAtMost(src.length))
            }
            src.startsWith("'\"'", i) -> keep(i + 3)
            else -> { out.append(src[i]); i++ }
        }
    }
    return out.toString()
}

internal fun lineAt(text: String, at: Int): Int = text.substring(0, at).count { it == '\n' } + 1

private fun oneLine(s: String) = s.replace(Regex("""\s+"""), " ").trim()

/** The Kotlin files of the app's modules (not :ai, not tests), comments blanked: file to code. */
internal fun appCode(p: Project): List<Pair<File, String>> = p.codeModules.filter { it.name != ":ai" }
    .flatMap { m -> sourceFiles(m, listOf(glob("*.kt"))) }
    .filterNot { Regex("""/src/(test|androidTest)/""").containsMatchIn(it.invariantSeparatorsPath) }
    .map { it to withoutComments(it.readText()) }

// ---------- list:bindings ----------

/** One binding of the container. */
@Serializable
internal data class BindingInfo(
    val type: String, val make: String, val once: Boolean, val provider: String, val module: String,
    /** Its provider is in Providers.kt, so the binding exists when the app runs. */
    val listed: Boolean, val file: String, val line: Int,
)

/** The bindings of one provider's code: (type, what makes it, once, line). */
internal fun parseBindings(kt: String): List<BindingInfo> {
    val code = withoutComments(kt)
    val provider = Regex("""\bclass\s+(\w+)""").find(code)?.groupValues?.get(1).orEmpty()
    return Regex("""\b(singleton|bind)\s*(?:<([^{}()]+)>\s*(?:\(\s*\))?|\(\s*([\w.]+)::class\s*\))\s*\{""").findAll(code).map { m ->
        var depth = 1
        var i = m.range.last + 1
        while (i < code.length && depth > 0) { when (code[i]) { '{' -> depth++; '}' -> depth-- }; i++ }
        val body = oneLine(code.substring(m.range.last + 1, (i - 1).coerceAtLeast(m.range.last + 1)))
        BindingInfo(oneLine(m.groupValues[2].ifEmpty { m.groupValues[3] }), body, m.groupValues[1] == "singleton", provider, "", true, "", lineAt(code, m.range.first))
    }.toList()
}

private val PROVIDER_FILE = listOf(Regex("""^\w*ServiceProvider\.kt$"""))

/** Every binding of the app's providers, or null when the app has no container. */
internal fun bindingInfos(p: Project): List<BindingInfo>? {
    val list = providersFile(p)?.let { withoutComments(it.readText()) } ?: return null
    return p.codeModules.flatMap { m ->
        sourceFiles(m, PROVIDER_FILE).filter { it.name != "ServiceProvider.kt" }.flatMap { f ->
            parseBindings(f.readText()).map {
                it.copy(module = m.name, file = p.rel(f), listed = Regex("""\b${it.provider}\s*\(""").containsMatchIn(list))
            }
        }
    }
}

// ---------- list:placements ----------

/** One line of AdPlacements.kt. */
@Serializable
internal data class PlacementInfo(
    val name: String, val events: String, val format: String, val size: String,
    val unit: String, val switch: String, val usedBy: List<String> = emptyList(), val file: String = "", val line: Int = 0,
)

/** AdPlacements.kt: its placements, and the names that stand for others (`language` picks langBig or langMedium). */
internal fun parsePlacementLines(kt: String): Pair<List<PlacementInfo>, Map<String, List<String>>> {
    val code = withoutComments(kt)
    val starts = Regex("""(?m)^[ \t]*(?:(?:private|internal|public)\s+)?(?:val|fun)\s+(\w+)""").findAll(code).toList()
    val placements = mutableListOf<PlacementInfo>()
    val others = linkedMapOf<String, String>()
    starts.forEachIndexed { i, m ->
        val name = m.groupValues[1]
        val text = code.substring(m.range.first, starts.getOrNull(i + 1)?.range?.first ?: code.length)
        val call = Regex("""\bPlacement\.(banner|native)\s*\(""").find(text)
        if (call == null) { others[name] = text.substringAfter(name); return@forEachIndexed }
        val args = splitArgs(argsAt(text, call.range.last + 1).orEmpty())
        fun arg(key: String) = args.firstNotNullOfOrNull { a -> Regex("""^$key\s*=\s*([\s\S]*)$""").find(a)?.groupValues?.get(1) }
        // unit = { AdsConstant.mainNativeAd } -> mainNativeAd
        fun key(v: String?) = v?.let { oneLine(it.trim().removePrefix("{").removeSuffix("}")).removePrefix("AdsConstant.") }.orEmpty()
        placements += PlacementInfo(
            name = name,
            events = (arg("name") ?: args.firstOrNull { it.startsWith("\"") }).orEmpty().trim('"'),
            format = call.groupValues[1],
            size = arg("size")?.let { oneLine(it).replace(Regex("""\b(?:[A-Z]\w*\.)+(\w+)"""), "$1") }.orEmpty(),
            unit = key(arg("unit")), switch = key(arg("show")),
            line = lineAt(code, m.range.first + m.value.indexOfFirst { !it.isWhitespace() }),
        )
    }
    val names = placements.map { it.name }
    return placements to others.mapValues { (_, t) -> names.filter { Regex("""\b$it\b""").containsMatchIn(t) } }.filterValues { it.isNotEmpty() }
}

/** The names after `AdPlacements.` in [code]. */
internal fun placementUses(code: String): Set<String> =
    Regex("""\bAdPlacements\s*\.\s*(\w+)""").findAll(code).map { it.groupValues[1] }.toSet()

/** Every placement with the files that show it, or null without the ads module. */
internal fun placementInfos(p: Project, code: List<Pair<File, String>> = appCode(p)): List<PlacementInfo>? {
    val f = code.firstOrNull { it.first.name == "AdPlacements.kt" }?.first ?: return null
    val (placements, others) = parsePlacementLines(f.readText())
    val uses = code.filter { it.first != f }.map { (file, text) -> file.nameWithoutExtension to placementUses(text) }.filter { it.second.isNotEmpty() }
    return placements.map { pl ->
        val names = setOf(pl.name) + others.filterValues { pl.name in it }.keys
        pl.copy(usedBy = uses.filter { (_, u) -> u.any { it in names } }.map { it.first }.distinct().sorted(), file = p.rel(f))
    }
}

// ---------- list:keys ----------

/** One Remote Config key of AdsConstant.kt. [live] is null when the key has no test / live pair. */
@Serializable
internal data class KeyInfo(
    val key: String, val type: String, val default: String, val test: String? = null, val live: String? = null,
    val file: String = "", val line: Int = 0,
) {
    /** A test / live pair whose live value nobody filled in: a release shows no ad (or the test value) there. */
    val needsLive: Boolean get() = live?.isEmpty() == true
}

/** Every `var x by remote...(...)` of AdsConstant.kt. */
internal fun parseKeys(adsConstant: String): List<KeyInfo> {
    val code = withoutComments(adsConstant)
    return Regex("""\bva[rl]\s+(\w+)\s+by\s+remote(\w*)\s*\(""").findAll(code).map { m ->
        val args = splitArgs(argsAt(code, m.range.last + 1).orEmpty())
        fun named(k: String) = args.firstNotNullOfOrNull { a -> Regex("""^$k\s*=\s*([\s\S]*)$""").find(a)?.groupValues?.get(1)?.let { oneLine(it).removeSurrounding("\"") } }
        val pair = named("test") != null || named("live") != null
        KeyInfo(
            key = m.groupValues[1],
            type = when (m.groupValues[2]) { "AdUnit" -> "ad unit"; "Boolean" -> "on / off"; "Int", "Long", "Double" -> "number"; else -> "text" },
            default = if (pair) "" else named("defaultValue") ?: args.firstOrNull { !Regex("""^\w+\s*=""").containsMatchIn(it) }?.let { oneLine(it).removeSurrounding("\"") }.orEmpty(),
            test = named("test"), live = if (pair) named("live").orEmpty() else null,
            line = lineAt(code, m.range.first),
        )
    }.toList()
}

/** The app's Remote Config keys, or null without the Firebase module. */
internal fun keyInfos(p: Project): List<KeyInfo>? {
    val f = findFirebaseModule(p)?.adsConstant ?: return null
    return parseKeys(f.readText()).map { it.copy(file = p.rel(f)) }
}

// ---------- the commands ----------

internal fun registerBlocks() {
    Registry.add("list:bindings", "list:bindings", "What the container binds: each type, what makes it, once or each time, its provider") { ctx ->
        val rows = bindingInfos(ctx.project) ?: throw CliError("No Providers.kt here: the container comes with artisan make:app --multi or make:feature --layers.")
        val asks = containerAsks(ctx.project).groupBy { it.type }
        Ui.table(
            "Container bindings", listOf("Type", "Made by", "When", "Provider", "Module", "Asked for by"),
            rows.map { b ->
                Row(
                    listOf(b.type, short(b.make, 60), if (b.once) "once" else "each time", b.provider + if (b.listed) "" else " (not in Providers.kt)", b.module, asks[plainType(b.type)].orEmpty().joinToString(", ") { it.by }.ifEmpty { "-" }),
                    colors = listOf(Tone.OK, null, Tone.DIM, if (b.listed) null else Tone.WARN, Tone.DIM, null),
                )
            },
            empty = "Nothing bound yet: artisan make:feature <name> --layers binds a repository.",
        )
        unboundAsks(ctx.project).orEmpty().forEach { Ui.say("${it.by} asks for ${it.type}, and nothing is bound for it (${it.file}:${it.line}): it crashes when it opens. The fix: artisan prompt container", Tone.BAD) }
        val lost = rows.filter { !it.listed }.map { it.provider }.distinct()
        if (lost.isEmpty()) Ui.say("${rows.size} binding${if (rows.size == 1) "" else "s"}. Ask for one with Container.get(), or by inject() in an Activity.", Tone.DIM)
        else Ui.say("${lost.joinToString()} is not in Providers.kt: nothing it binds exists at run time. Add its line there.", Tone.WARN)
    }

    Registry.add("list:placements", "list:placements", "Every ad placement: format, size, its ad unit and switch keys, and where it shows") { ctx ->
        val rows = placementInfos(ctx.project) ?: throw CliError("No AdPlacements.kt here: it comes with artisan make:ads.")
        Ui.table(
            "Ad placements", listOf("Placement", "Format", "Size", "Ad unit key", "Switch key", "Used by"),
            rows.map { r ->
                Row(
                    listOf(r.name, r.format, r.size.ifEmpty { "-" }, r.unit, r.switch, r.usedBy.joinToString(", ").ifEmpty { "nothing" }),
                    colors = listOf(Tone.OK, null, null, Tone.DIM, Tone.DIM, if (r.usedBy.isEmpty()) Tone.WARN else null),
                )
            },
            empty = "No placements yet: one line each in AdPlacements.kt.",
        )
        val unused = rows.count { it.usedBy.isEmpty() }
        Ui.say("${rows.size} placements${if (unused > 0) ", $unused shown nowhere" else ""}. Show one with Ads.native(this, AdPlacements.${rows.firstOrNull()?.name ?: "main"}, view).", if (unused > 0) Tone.WARN else Tone.DIM)
    }

    Registry.add("list:keys", "list:keys", "Every Remote Config key: type, default, its test and live value; the empty live ones flagged") { ctx ->
        val rows = keyInfos(ctx.project) ?: throw CliError("No AdsConstant.kt here: it comes with artisan make:firebase.")
        Ui.table(
            "Remote Config keys", listOf("Key", "Type", "Default", "Test", "Live"),
            rows.map { k ->
                Row(
                    listOf(k.key, k.type, short(k.default, 40), short(k.test.orEmpty(), 40), if (k.needsLive) "empty" else short(k.live.orEmpty(), 40)),
                    colors = listOf(Tone.OK, Tone.DIM, null, Tone.DIM, if (k.needsLive) Tone.WARN else null),
                )
            },
            empty = "No keys in AdsConstant.kt.",
        )
        val empty = rows.count { it.needsLive }
        Ui.say("${rows.size} keys${if (empty > 0) ", $empty with an empty live value (fill it in before a release, or set it in the console)" else ""}.", if (empty > 0) Tone.WARN else Tone.DIM)
    }
}
