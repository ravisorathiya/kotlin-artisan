package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.project.Project
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import java.io.File

/*
 * Guards: Laravel's middleware, for screens. A guard is asked on the tap, before a screen behind it opens, and answers
 * letThrough(), sendTo(Routes.X) or stop("why"). It lives in app/navigation/guards/ and stands in front of routes in
 * app/navigation/routes.kt:
 *
 *     Routes.EDITOR opens EditorActivity::class behind PremiumGuard
 *     behind(PremiumGuard) { Routes.EXPORT_HD opens ExportHdActivity::class }
 *
 *   - make:guard <name> [--on route,route]: the guard's file, and `behind XGuard` on those routes.
 *   - purge guard <name>: the file, and every `behind XGuard` (a block's routes step out of it).
 */

/** A guard's name: "premium", "Premium guard" and "PremiumGuard" are all Premium. */
internal fun guardName(input: String): FeatureName {
    val words = input.trim().replace(Regex("""(?<=[a-z0-9])(?=[A-Z])"""), " ").split(Regex("""[\s_\-.]+""")).filter { it.isNotEmpty() }
        .map { it.lowercase() }.toMutableList()
    if (words.size > 1 && words.last() == "guard") words.removeAt(words.size - 1)
    if (words.isEmpty() || words == listOf("guard")) throw CliError("Give the guard a name, like premium or signed in.")
    words.firstOrNull { !Regex("""[a-z0-9]+""").matches(it) }?.let { throw CliError("\"$input\": letters and digits only (got \"$it\").") }
    if (!words.first().first().isLetter()) throw CliError("\"$input\" must start with a letter.")
    val pascal = words.joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
    val snake = words.joinToString("_")
    return FeatureName(kebab = words.joinToString("-"), pkg = words.joinToString(""), pascal = pascal, snake = snake,
        camel = pascal.replaceFirstChar { it.lowercase() }, route = snake.uppercase(), title = words.joinToString(" ").replaceFirstChar { it.uppercase() })
}

/** A route as typed (`editor`, `export-hd`, `Routes.EXPORT_HD`) → its Routes name: EXPORT_HD. */
internal fun routeName(input: String): String =
    input.trim().removePrefix("Routes.").replace(Regex("""(?<=[a-z0-9])(?=[A-Z])"""), "_").replace(Regex("""[\s\-.]+"""), "_").uppercase()

/** The guard's file, from templates/app/Guard.kt.stub. */
internal fun guardFile(name: FeatureName, doc: String, ns: String): String =
    templateText("app/Guard.kt.stub")
        .replace("{{NAME}}", name.pascal)
        .replace("{{DOC}}", doc.trim().replaceFirstChar { it.uppercase() }.let { if (it.endsWith(".")) it else "$it." })
        .replace("{{APP}}", ns)

/** The routes file with `behind [guard]` at the end of [route]'s line. Null when it has no such line. */
internal fun addGuardTo(kt: String, route: String, guard: String): String? {
    val line = Regex("""(?m)^([ \t]*Routes\.$route[ \t]+opens[ \t]+\w+::class[^\r\n]*?)[ \t]*$""").find(kt) ?: return null
    if (Regex("""\bbehind\s+$guard\b""").containsMatchIn(line.value)) return kt
    return kt.replaceRange(line.range, line.groupValues[1] + " behind $guard")
}

/**
 * The routes file without [guard]: no `behind XGuard` after a route, no `.behind(XGuard)`, and a `behind(XGuard) { }`
 * block opened up, its routes stepping out one level (a block with other guards keeps them). Lined up again.
 */
internal fun removeGuard(kt: String, guard: String, importFqn: String? = null): String {
    val nl = if ("\r\n" in kt) "\r\n" else "\n"
    val lines = kt.split(nl).toMutableList()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val block = Regex("""^([ \t]*)behind\s*\(([^)]*)\)\s*\{\s*$""").find(line)
        val guards = block?.groupValues?.get(2)?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        when {
            block != null && guards != null && guard in guards -> {
                val indent = block.groupValues[1]
                val rest = guards - guard
                if (rest.isNotEmpty()) { lines[i] = "${indent}behind(${rest.joinToString(", ")}) {"; i++; continue }
                lines.removeAt(i)
                var j = i
                while (j < lines.size && !Regex("""^${Regex.escape(indent)}\}\s*$""").matches(lines[j])) {
                    lines[j] = lines[j].replaceFirst(Regex("""^(?:    |\t)"""), "")
                    j++
                }
                if (j < lines.size) lines.removeAt(j)
            }
            Regex("""^\s*\.behind\(\s*$guard\s*\)\s*$""").matches(line) -> lines.removeAt(i)
            else -> { lines[i] = line.replace(Regex("""[ \t]+behind[ \t]+$guard\b"""), ""); i++ }
        }
    }
    var out = lines.joinToString(nl)
    if (importFqn != null) out = removeLinesWith(out, Regex("""import[ \t]+${Regex.escape(importFqn)}(?![\w.])"""))
    return out
}

/** The app's navigation/routes.kt, or a CliError that says why there is none. */
private fun routeMap(p: Project): File {
    val f = routesMapFile(p) ?: throw CliError("No app/navigation/routes.kt here: guards come with artisan make:app.")
    if (!isRouteMap(f.readText())) throw CliError("${p.rel(f)} has no routes { }: guards need navigation/routes.kt (artisan make:app 0.27+).")
    return f
}

/** make:guard's plan: the guard's file, and `behind XGuard` on each of [on]. */
internal fun planGuard(p: Project, name: FeatureName, doc: String, on: List<String>): GenPlan {
    val map = routeMap(p)
    val ns = appNamespace(p)
    val guard = "${name.pascal}Guard"
    val file = File(map.parentFile, "guards/$guard.kt")
    if (file.exists()) throw CliError("${p.rel(file)} is already here.")
    val plan = GenPlan(p)
    plan.put(p.rel(file), guardFile(name, doc, ns))
    if (on.isNotEmpty()) {
        var text = plan.text(p.rel(map))!!
        for (route in on.map(::routeName)) {
            text = addGuardTo(text, route, guard)
                ?: throw CliError("No `Routes.$route opens ...` line in ${p.rel(map)} (artisan route:list shows the routes).")
        }
        plan.put(p.rel(map), addImport(text, "$ns.navigation.guards.$guard"))
    }
    return plan
}

/** The guards in app/navigation/guards/, by class name. */
internal fun guardFiles(p: Project): List<File> {
    val map = routesMapFile(p)?.takeIf { it.name == "routes.kt" } ?: return emptyList()
    return File(map.parentFile, "guards").listFiles().orEmpty().filter { it.isFile && it.name.endsWith("Guard.kt") }.sortedBy { it.name }
}

/** What `purge guard <name>` removes: the guard's file, and the new text of navigation/routes.kt. */
internal fun planGuardPurge(p: Project, raw: String): FeaturePurge {
    val map = routeMap(p)
    val guard = "${guardName(raw).pascal}Guard"
    val file = File(map.parentFile, "guards/$guard.kt").takeIf { it.isFile } ?: throw CliError("No navigation/guards/$guard.kt here.")
    val text = map.readText()
    val out = removeGuard(text, guard, "${appNamespace(p)}.navigation.guards.$guard")
    return FeaturePurge(listOf(file), if (out != text) linkedMapOf(map to out) else linkedMapOf())
}

internal fun registerRouting() {
    Registry.add(
        "make:guard", "make:guard [name] [--on route,route] [--doc text]",
        "A guard asked before screens open (Laravel middleware): its file in navigation/guards/, and `behind XGuard` on the routes you name",
    ) { ctx ->
        val p = ctx.project
        val raw = ctx.args.joinToString(" ").takeIf { it.isNotBlank() }
            ?: if (Ui.canAsk) Ui.ask("Guard name (e.g. premium, signed in, onboarded)") else throw CliError("Give the guard a name: artisan make:guard premium")
        val name = guardName(raw)
        val doc = ctx.option("--doc") ?: if (Ui.canAsk) Ui.ask("Who may pass? (one line)", "screens for ${name.title.lowercase()} users only").trim() else "Screens for ${name.title.lowercase()} users only"
        val on = ctx.option("--on")?.split(',', ' ')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val plan = planGuard(p, name, doc, on)
        plan.apply()
        Ui.table(
            "artisan make:guard ${name.kebab}", listOf("File", "Action"),
            plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
                plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
        )
        val guard = "${name.pascal}Guard"
        Ui.say("$guard asks one question: fill in `allowed` in navigation/guards/$guard.kt, and where it sends everyone else.", Tone.OK)
        if (on.isEmpty()) Ui.say("Put it in front of screens in navigation/routes.kt: behind($guard) { ... }, or `behind $guard` after one route.", Tone.OK)
        else Ui.say("Behind it now: ${on.joinToString { "Routes.${routeName(it)}" }}.", Tone.OK)
        suggestPrompt("routes \"finish $guard: who may pass, and where the others go\"")
    }
}

/** `purge guard [name]`: asks the name from navigation/guards/ when not given. */
internal fun purgeGuard(ctx: Ctx) {
    val p = ctx.project
    val raw = ctx.args.drop(1).joinToString(" ").takeIf { it.isNotBlank() } ?: run {
        val guards = guardFiles(p)
        if (guards.isEmpty() || !Ui.canAsk) throw CliError("Which guard? artisan purge guard <name>")
        guards[Ui.pick("artisan purge guard: which one", guards.map { it.nameWithoutExtension to "" })].nameWithoutExtension
    }
    val plan = planGuardPurge(p, raw)
    Ui.table(
        "artisan purge guard", listOf("File", "Action"),
        plan.delete.map { Row(listOf(p.rel(it), "delete"), colors = listOf(null, Tone.BAD)) } +
            plan.change.keys.map { Row(listOf(p.rel(it), "edit"), colors = listOf(null, Tone.WARN)) },
    )
    if (ctx.has("--dry-run")) return
    if (!Ui.confirm("Remove it?")) return
    plan.delete.forEach { it.delete() }
    plan.change.forEach { (f, t) -> f.writeText(t) }
    Ui.say("Removed. The screens it stood in front of open for everyone now.", Tone.OK)
}
