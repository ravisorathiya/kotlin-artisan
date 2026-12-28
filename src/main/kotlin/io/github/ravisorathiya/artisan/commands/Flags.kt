package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import kotlinx.serialization.Serializable
import java.io.File

/*
 * Feature flags, like Laravel Pennant. The app side is in :config: `val NEW_EDITOR by flag(false)` in
 * config/features.kt, read with `FeaturesConfig.NEW_EDITOR.isOn`; a test's fake, the phone's override (debug builds),
 * Remote Config, then the default decide (Flags.kt). Here:
 *   - featureFlags(): the flags of features.kt, for config:show, remote_config.json and app:flag;
 *   - app:flag [name] [on|off|reset]: the override on the phone, through run-as (debug builds only, no receiver).
 */

/** One flag of config/features.kt. */
@Serializable
internal data class FeatureFlag(val name: String, val key: String, val default: Boolean)

private val FLAG_LINE = Regex("""(?m)^[ \t]*val\s+(\w+)\s+by\s+flag\(\s*(?:default\s*=\s*)?(true|false)\s*(?:,\s*key\s*=\s*"([^"]+)"\s*)?\)""")

/** The flags of a features.kt [text] (commented-out lines aren't flags). */
internal fun featureFlags(text: String): List<FeatureFlag> =
    FLAG_LINE.findAll(text).map { m ->
        FeatureFlag(m.groupValues[1], m.groupValues[3].ifEmpty { m.groupValues[1].lowercase() }, m.groupValues[2] == "true")
    }.toList()

/** The flags of [p]'s config/features.kt, or empty. */
internal fun projectFlags(p: Project): List<FeatureFlag> =
    configDir(p)?.let { File(it, "features.kt") }?.takeIf { it.isFile }?.readText()?.let(::featureFlags).orEmpty()

/** The phone's overrides file, as SharedPreferences writes it. */
internal fun flagsXml(values: Map<String, Boolean>): String = buildString {
    append("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n")
    values.toSortedMap().forEach { (k, v) -> append("    <boolean name=\"").append(k).append("\" value=\"").append(v).append("\" />\n") }
    append("</map>\n")
}

/** The overrides in a SharedPreferences [xml]. */
internal fun parseFlagsXml(xml: String): Map<String, Boolean> =
    Regex("""<boolean\s+name="([^"]+)"\s+value="(true|false)"\s*/>""").findAll(xml).associate { it.groupValues[1] to (it.groupValues[2] == "true") }

private const val PHONE_FILE = "shared_prefs/artisan_flags.xml"

/** The overrides on the phone (empty when there are none). Throws when the installed app isn't a debug build. */
private fun readPhoneFlags(pkg: String): Map<String, Boolean> {
    val r = adb("shell", "run-as $pkg cat $PHONE_FILE")
    if ("not debuggable" in r.out || "Unknown package" in r.out || "is unknown" in r.out) {
        throw CliError("app:flag needs the debug build of $pkg on the phone (run-as works on debug builds only): artisan app:install")
    }
    return if (r.ok) parseFlagsXml(r.out) else emptyMap()
}

private fun writePhoneFlags(pkg: String, values: Map<String, Boolean>) {
    val tmp = File.createTempFile("artisan_flags", ".xml").apply { writeText(flagsXml(values)); deleteOnExit() }
    val push = adb("push", tmp.absolutePath, "/data/local/tmp/artisan_flags.xml")
    tmp.delete()
    if (!push.ok) throw CliError("adb push failed: ${push.out.lines().lastOrNull()}")
    val r = adb("shell", "chmod 644 /data/local/tmp/artisan_flags.xml && run-as $pkg sh -c 'mkdir -p shared_prefs && cp /data/local/tmp/artisan_flags.xml $PHONE_FILE' ; rm -f /data/local/tmp/artisan_flags.xml")
    if (!r.ok || r.out.isNotBlank()) throw CliError("Couldn't write the flags on the phone: ${r.out.ifBlank { "run-as failed" }}\n  app:flag needs the debug build: artisan app:install")
}

private fun appFlag(ctx: Ctx) {
    val p = ctx.project
    val pkg = p.requirePackage()
    val flags = projectFlags(p)
    if (configDir(p) == null) throw CliError("No config folder here: flags live in config/features.kt (artisan make:app).")
    requireAdb()
    val phone = readPhoneFlags(pkg)
    val raw = ctx.arg(0)
    if (raw == null) {
        Ui.table(
            "Flags (config/features.kt)", listOf("Flag", "Key", "Default", "Phone"),
            flags.map { f ->
                val o = phone[f.key]
                Row(listOf(f.name, f.key, if (f.default) "on" else "off", o?.let { if (it) "on" else "off" } ?: "-"), colors = listOf(Tone.OK, Tone.DIM, null, if (o != null) Tone.WARN else Tone.DIM))
            },
            empty = "No flags yet: add one line to config/features.kt, e.g. val NEW_EDITOR by flag(false)",
        )
        if (flags.isNotEmpty()) Ui.say("Phone = the override in this debug build (Remote Config and the default come after it). artisan app:flag <name> on|off|reset", Tone.DIM)
        return
    }
    val flag = flags.firstOrNull { it.key.equals(raw, true) || it.name.equals(raw, true) || it.name.equals(raw.replace('-', '_'), true) }
        ?: throw CliError("No flag \"$raw\" in config/features.kt.${if (flags.isNotEmpty()) " One of: ${flags.joinToString { it.key }}." else ""}")
    val value = when (ctx.arg(1)?.lowercase()) {
        "on", "true", "yes", "1" -> true
        "off", "false", "no", "0" -> false
        "reset" -> null
        null -> {
            val choices = listOf("on" to "the feature on, on this phone", "off" to "the feature off, on this phone", "reset" to "back to Remote Config / the default")
            when (Ui.pick("${flag.name} on the phone", choices)) { 0 -> true; 1 -> false; else -> null }
        }
        else -> throw CliError("on, off or reset (got \"${ctx.arg(1)}\").")
    }
    val next = phone.toMutableMap().apply { if (value == null) remove(flag.key) else put(flag.key, value) }
    writePhoneFlags(pkg, next)
    // the app reads the overrides once, at start-up
    adbShell("am", "force-stop", pkg)
    launch(pkg)
    Ui.say(
        if (value == null) "${flag.name}: the phone's override removed (Remote Config, else ${if (flag.default) "on" else "off"}). The app restarted."
        else "${flag.name} = ${if (value) "on" else "off"} on this phone (debug builds only). The app restarted.",
        Tone.OK,
    )
}

internal fun registerFlags() {
    Registry.add(
        "app:flag", "app:flag [name] [on|off|reset]",
        "Turn a feature flag (config/features.kt) on or off on the phone, debug builds only; no name lists them",
        listOf("reset" to "Remove the phone's override"),
        choicesFrom = { p -> projectFlags(p).map { it.key to "${it.name} (default ${if (it.default) "on" else "off"})" } },
    ) { appFlag(it) }
}
