package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project

/** Inserts [line] (without indentation) before the closing `</resources>`, matching the file's indent and line endings. */
internal fun addResourceLine(xml: String, line: String): String {
    val nl = if ("\r\n" in xml) "\r\n" else "\n"
    val end = xml.lastIndexOf("</resources>")
    if (end < 0) throw CliError("No </resources> in the file.")
    val indent = Regex("""(?m)^([ \t]+)<(string|plurals|string-array|color|dimen)\b""").find(xml)?.groupValues?.get(1) ?: "    "
    val before = xml.substring(0, end).trimEnd(' ', '\t')
    val sep = if (before.endsWith("\n")) "" else nl
    return before + sep + indent + line + nl + xml.substring(end)
}

/** The module for `--module :core` (or `core`), else the app module. */
internal fun moduleOption(p: Project, name: String?): Module {
    if (name == null) return p.appModule ?: throw CliError("No app module found; pass --module :name.")
    val want = if (name.startsWith(":")) name else ":$name"
    return p.modules.firstOrNull { it.name == want } ?: throw CliError("No module $want. Modules: ${p.modules.joinToString(", ") { it.name }}")
}

/** Every string / plurals / string-array name in a resources file's text. */
internal fun resourceNames(xml: String): Set<String> =
    Regex("""<(?:string|plurals|string-array)\s+[^>]*name\s*=\s*"([^"]+)"""").findAll(xml).map { it.groupValues[1] }.toSet()
