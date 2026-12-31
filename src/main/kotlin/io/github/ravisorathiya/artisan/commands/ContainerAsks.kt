package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.project.Project

/*
 * What the app asks the container for. ContainerWiringTest makes everything that is bound; it can't see a screen that asks for
 * something nobody binds, and that one crashes when the user opens it. This reads the calls: Container.get<X>(), by inject(),
 * and `EditorViewModel(handle, Container.get())`, where the constructor says the type.
 */

/** [by] asks the container for [type]. */
internal class ContainerAsk(val type: String, val by: String, val module: String, val file: String, val line: Int)

/** The class the container looks for: `Store<Photo>?` and `com.x.Store` are both Store. */
internal fun plainType(type: String): String = type.trim().removeSuffix("?").substringBefore('<').trim().substringAfterLast('.')

/** [text] cut at the commas that aren't inside brackets or strings. */
internal fun topLevelParts(text: String): List<String> {
    val out = mutableListOf<String>()
    var depth = 0
    var from = 0
    var string = false
    text.forEachIndexed { i, c ->
        when {
            c == '"' && text.getOrNull(i - 1) != '\\' -> string = !string
            string -> {}
            c in "([{<" -> depth++
            c in ")]}" || c == '>' && text.getOrNull(i - 1) != '-' -> depth--
            c == ',' && depth == 0 -> { out += text.substring(from, i); from = i + 1 }
        }
    }
    return (out + text.substring(from)).map { it.trim() }.filter { it.isNotEmpty() }
}

/** The text between the bracket at [open] and the one that closes it. */
private fun inside(code: String, open: Int): String? {
    var depth = 0
    for (i in open until code.length) when (code[i]) { '(' -> depth++; ')' -> if (--depth == 0) return code.substring(open + 1, i) }
    return null
}

/** (name, type) of each parameter of every class called [name] in [code] that has a constructor. */
private fun constructors(code: List<String>, name: String): List<List<Pair<String, String>>> = code.flatMap { text ->
    Regex("""\bclass\s+${Regex.escape(name)}\b\s*(?:<[^>]*>)?\s*(?:(?:@\w+\s+)?(?:internal|private|public)?\s*constructor\s*)?\(""").findAll(text).mapNotNull { m ->
        inside(text, m.range.last)?.let { params ->
            topLevelParts(params).mapNotNull { Regex("""(\w+)\s*:\s*([^=]+)""").find(it)?.let { p -> p.groupValues[1] to p.groupValues[2].trim() } }
        }
    }
}

/** The type of the argument at [at] of the call around it, from the called class's constructor. Null when it can't be told for sure. */
private fun argumentType(code: String, at: Int, all: List<String>): String? {
    var depth = 0
    var open = at - 1
    while (open >= 0) {
        when (code[open]) { ')', '}', ']' -> depth++; '{', '[' -> if (depth-- == 0) return null; '(' -> if (depth-- == 0) break }
        open--
    }
    if (open < 0) return null
    val called = Regex("""(\w+)\s*(?:<[^()]*>)?\s*$""").find(code.substring(maxOf(0, open - 200), open))?.groupValues?.get(1)?.takeIf { it.first().isUpperCase() } ?: return null
    val before = code.substring(open + 1, at)
    // the text before this argument ends in a comma, or this is the first one; anything else is `name = ` or an expression
    val parts = topLevelParts("$before#")
    val own = parts.last().removeSuffix("#").trim()
    val name = Regex("""^(\w+)\s*=$""").find(own)?.groupValues?.get(1)
    if (own.isNotEmpty() && name == null) return null
    return constructors(all, called).map { params -> if (name != null) params.firstOrNull { it.first == name }?.second else params.getOrNull(parts.size - 1)?.second }
        .distinct().singleOrNull()
}

/** Every ask in [files] (path, module, code without comments), one per class and type. A type that can't be told is left out. */
internal fun containerAsksIn(files: List<Triple<String, String, String>>): List<ContainerAsk> {
    val all = files.map { it.third }
    return files.flatMap { (path, module, code) ->
        if ("Container" !in code && "inject" !in code) return@flatMap emptyList()
        if (Regex("""\bobject\s+Container\b""").containsMatchIn(code)) return@flatMap emptyList() // the container itself
        val found = mutableListOf<Pair<Int, String>>()
        Regex("""\bContainer\s*\.\s*get\s*<([^()]+)>\s*\(\s*\)""").findAll(code).forEach { found += it.range.first to it.groupValues[1] }
        Regex("""\bContainer\s*\.\s*get\s*\(\s*([\w.]+)::class\s*\)""").findAll(code).forEach { found += it.range.first to it.groupValues[1] }
        Regex("""\bby\s+inject\s*<([^()]+)>\s*\(\s*\)""").findAll(code).forEach { found += it.range.first to it.groupValues[1] }
        Regex("""\bval\s+\w+\s*:\s*([\w.<>?, ]+?)\s*(?:by\s+inject|=\s*Container\s*\.\s*get)\s*\(\s*\)""").findAll(code).forEach { found += it.range.first to it.groupValues[1] }
        Regex("""\bContainer\s*\.\s*get\s*\(\s*\)""").findAll(code).forEach { m -> argumentType(code, m.range.first, all)?.let { found += m.range.first to it } }
        found.sortedBy { it.first }.map { (at, type) ->
            val by = Regex("""\b(?:class|object)\s+(\w+)""").findAll(code.substring(0, at)).lastOrNull()?.groupValues?.get(1) ?: path.substringAfterLast('/')
            ContainerAsk(plainType(type), by, module, path, lineAt(code, at))
        }
    }.filter { it.type.length > 1 }.distinctBy { it.type to it.by }
}

internal fun containerAsks(p: Project): List<ContainerAsk> = containerAsksIn(
    appCode(p).map { (f, code) -> Triple(p.rel(f), p.codeModules.filter { f.startsWith(it.dir) }.maxByOrNull { it.dir.path.length }?.name.orEmpty(), code) },
)

/** The asks nothing answers. [elsewhere]: types bound outside a ServiceProvider file. */
internal fun unbound(asks: List<ContainerAsk>, bindings: List<BindingInfo>, elsewhere: Set<String> = emptySet()): List<ContainerAsk> {
    val bound = bindings.map { plainType(it.type) }.toSet() + elsewhere
    return asks.filter { it.type !in bound }
}

/** What the app asks for and nobody binds, or null when it has no container. */
internal fun unboundAsks(p: Project): List<ContainerAsk>? {
    val bindings = bindingInfos(p) ?: return null
    val asks = containerAsks(p).ifEmpty { return emptyList() }
    return unbound(asks, bindings, appCode(p).flatMap { parseBindings(it.first.readText()) }.map { plainType(it.type) }.toSet())
}
