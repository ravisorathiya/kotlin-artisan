package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/** The Remote Config defaults to publish, from the project root: in the `:ai` workspace's assets (never in the app). */
internal const val REMOTE_CONFIG_JSON = "${Project.AI_WORKSPACE}/assets/remote_config.json"

/** The json, and the keys it couldn't read (left out). */
internal class RemoteConfigExport(val json: String, val skipped: List<String>)

/**
 * The `remote_config.json` of the `:ai` workspace: every `by remote...` property of [adsConstant] with its default, in
 * Firebase's template format (console: Remote Config › Publish from a file). Test / live pairs follow
 * AppConfig.LIVE_ADS (live when on and set, else the test value), as the app does. The same rules as
 * `ArtisanRemoteConfig` in debug_config.gradle, which rewrites the file on every build.
 */
internal fun remoteConfigJson(adsConstant: String, testAdIds: String, config: Map<String, String>, flags: List<FeatureFlag> = emptyList()): RemoteConfigExport {
    val live = config["AppConfig.LIVE_ADS"] == "true"
    val nextGen = config["AdsConfig.TEST_IDS"]?.substringAfterLast('.')?.let { it == "NEXT_GEN" } ?: true
    val testIds = Regex("""(?m)^\s*val\s+(\w+)\s*:\s*String\s+get\(\)\s*=\s*if\s*\(nextGen\)\s*"([^"]*)"\s*else\s*"([^"]*)"""")
        .findAll(testAdIds).associate { it.groupValues[1] to if (nextGen) it.groupValues[2] else it.groupValues[3] }

    fun value(expr: String?): String? {
        val e = expr?.trim() ?: return null
        return when {
            e.length >= 2 && e.startsWith('"') && e.endsWith('"') && '"' !in e.substring(1, e.length - 1).replace("\\\"", "") ->
                e.substring(1, e.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
            e == "true" || e == "false" -> e
            Regex("""-?[\d_]+(\.[\d_]+)?[LlFf]?""").matches(e) -> e.replace("_", "").trimEnd('L', 'l', 'F', 'f')
            e.startsWith("TestAdIds.") -> testIds[e.removePrefix("TestAdIds.")]
            else -> null
        }
    }

    val params = mutableListOf<Triple<String, String, String>>()
    val skipped = mutableListOf<String>()
    for (m in Regex("""\bva[rl]\s+(\w+)\s+by\s+(remote\w*)\s*\(""").findAll(adsConstant)) {
        val (key, fn) = m.destructured
        // a commented-out declaration isn't a key
        if ("//" in adsConstant.substring(adsConstant.lastIndexOf('\n', m.range.first) + 1, m.range.first)) continue
        val args = splitArgs(argsAt(adsConstant, m.range.last + 1) ?: run { skipped += key; continue })
        val named = args.mapNotNull { a -> Regex("""^(\w+)\s*=\s*([\s\S]*)$""").find(a)?.let { it.groupValues[1] to it.groupValues[2] } }.toMap()
        val raw = if ("test" in named || "live" in named) {
            val l = value(named["live"]).orEmpty()
            if (live && l.isNotEmpty()) l else value(named["test"])
        } else value(named["defaultValue"] ?: args.firstOrNull { !Regex("""^\w+\s*=""").containsMatchIn(it) })
        if (raw == null) { skipped += key; continue }
        val type = when (fn) {
            "remoteBoolean" -> "BOOLEAN"
            "remoteInt", "remoteLong", "remoteDouble" -> "NUMBER"
            else -> "STRING"
        }
        params += Triple(key, raw, type)
    }
    // the feature flags (config/features.kt), after AdsConstant's keys
    flags.forEach { params += Triple(it.key, it.default.toString(), "BOOLEAN") }
    val body = params.joinToString(",\n") { (k, v, t) ->
        "    ${jsonString(k)}: {\n      \"defaultValue\": { \"value\": ${jsonString(v)} },\n      \"valueType\": \"$t\"\n    }"
    }
    return RemoteConfigExport("{\n  \"parameters\": {\n$body\n  }\n}\n", skipped)
}

/** The text between the parenthesis opened just before [from] and its match (strings skipped), or null. */
internal fun argsAt(s: String, from: Int): String? {
    var depth = 1
    var i = from
    var inString = false
    while (i < s.length) {
        val c = s[i]
        if (inString) {
            if (c == '\\') i++ else if (c == '"') inString = false
        } else when (c) {
            '"' -> inString = true
            '(' -> depth++
            ')' -> if (--depth == 0) return s.substring(from, i)
        }
        i++
    }
    return null
}

/** Top-level arguments of [args] (commas inside strings, parentheses or brackets don't split); comments dropped. */
internal fun splitArgs(args: String): List<String> {
    val out = mutableListOf<String>()
    val cur = StringBuilder()
    var depth = 0
    var inString = false
    var i = 0
    while (i < args.length) {
        val c = args[i]
        if (inString) {
            cur.append(c)
            if (c == '\\' && i + 1 < args.length) cur.append(args[++i]) else if (c == '"') inString = false
        } else when {
            c == '/' && args.getOrNull(i + 1) == '/' -> while (i + 1 < args.length && args[i + 1] != '\n') i++
            c == '"' -> { inString = true; cur.append(c) }
            c in "([{" -> { depth++; cur.append(c) }
            c in ")]}" -> { depth--; cur.append(c) }
            c == ',' && depth == 0 -> { out += cur.toString().trim(); cur.clear() }
            else -> cur.append(c)
        }
        i++
    }
    cur.toString().trim().takeIf { it.isNotEmpty() }?.let { out += it }
    return out.filter { it.isNotEmpty() }
}

private fun jsonString(s: String): String = buildString {
    append('"')
    for (c in s) when (c) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
    }
    append('"')
}

/** Writes the first `remote_config.json` from [fm] when the `:ai` workspace is there and has none. The rel path, or null. */
internal fun writeRemoteConfigJson(p: Project, fm: FirebaseModule): String? {
    if (!File(p.root, Project.AI_WORKSPACE).isDirectory) return null
    val out = File(p.root, REMOTE_CONFIG_JSON)
    if (out.exists()) return null
    val config = projectConfig(p, fm).takeIf { it.isNotEmpty() } ?: return null
    val testIds = File(fm.adsConstant.parentFile, "TestAdIds.kt").takeIf { it.isFile }?.readText().orEmpty()
    out.parentFile.mkdirs()
    out.writeText(remoteConfigJson(fm.adsConstant.readText(), testIds, config, projectFlags(p)).json)
    return p.rel(out)
}
