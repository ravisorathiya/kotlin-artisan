package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Cancelled
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import java.io.File

private val BUMPS = listOf(
    "patch" to "1.7 -> 1.7.1 (and versionCode +1)",
    "minor" to "1.7 -> 1.8 (and versionCode +1)",
    "major" to "1.7 -> 2.0 (and versionCode +1)",
    "code" to "versionCode +1 only",
)

fun registerMake() {
    Registry.add("bump", "bump [patch|minor|major|code]", "Raise versionName / versionCode in the app build file and start the workflow folder", BUMPS) { bump(it) }
}

// ---------- bump ----------

/** 1.7 + minor -> 1.8, 1.7 + patch -> 1.7.1, 1.7.3 + major -> 2.0.0. Extra suffixes (-beta) are kept. */
internal fun bumpVersionName(name: String, kind: String): String {
    val m = Regex("""^(\d+(?:\.\d+)*)(.*)$""").find(name) ?: throw CliError("versionName '$name' doesn't start with numbers.")
    val nums = m.groupValues[1].split('.').map { it.toInt() }.toMutableList()
    while (nums.size < 2) nums += 0
    when (kind) {
        "major" -> { nums[0]++; for (i in 1 until nums.size) nums[i] = 0 }
        "minor" -> { nums[1]++; for (i in 2 until nums.size) nums[i] = 0 }
        "patch" -> { if (nums.size < 3) nums += 0; nums[2]++ }
        "code" -> {}
        else -> throw CliError("Use patch, minor, major or code (got '$kind').")
    }
    return nums.joinToString(".") + m.groupValues[2]
}

/** The build file text with versionCode / versionName replaced in place (Kotlin or Groovy DSL, quotes kept). */
internal fun bumpBuildFile(build: String, code: Int, name: String?): String {
    fun Regex.first(s: String, with: (MatchResult) -> String) = find(s)?.let { s.replaceRange(it.range, with(it)) } ?: s
    var s = Regex("""(\bversionCode\s*=?\s*)\d+""").first(build) { it.groupValues[1] + code }
    if (name != null) s = Regex("""(\bversionName\s*=?\s*["'])[^"']+(["'])""").first(s) { it.groupValues[1] + name + it.groupValues[2] }
    return s
}

private fun bump(ctx: Ctx) {
    val p = ctx.project
    val file = p.appModule?.buildFile ?: throw CliError("No app module build file.")
    val build = file.readText()
    val oldCode = Gradle.versionCode(build)?.toInt() ?: throw CliError("No numeric versionCode in ${p.rel(file)} (computed? edit it by hand).")
    val oldName = Gradle.versionName(build) ?: throw CliError("No plain versionName in ${p.rel(file)} (computed? edit it by hand).")
    val kind = ctx.arg(0) ?: BUMPS[Ui.pick("Bump", BUMPS)].first
    val newName = bumpVersionName(oldName, kind)
    val newCode = oldCode + 1
    Ui.table(
        "Bump (${p.rel(file)})", listOf("", "Now", "New"),
        listOf(Row(listOf("versionName", oldName, newName), colors = listOf(null, Tone.DIM, Tone.OK)), Row(listOf("versionCode", "$oldCode", "$newCode"), colors = listOf(null, Tone.DIM, Tone.OK))),
    )
    val notes = p.notes
    val folder = if (kind == "code" || notes == null) null else versionFolderName(Regex("""^(\d+)\.(\d+)""").find(newName)!!.value + (notes.latestStage()?.let { " $it" } ?: ""))
    val newFolder = folder?.takeIf { !File(notes!!.workflow, it).exists() }
    if (newFolder != null) Ui.say("  and workflow/$newFolder (overview.md + phase_1.md, open items carried over)", Tone.DIM)
    if (!Ui.confirm("Write this?")) throw Cancelled
    file.writeText(bumpBuildFile(build, newCode, newName.takeIf { it != oldName }))
    Ui.say("$oldName ($oldCode) -> $newName ($newCode)", Tone.OK)
    if (newFolder != null) {
        val (dir, carried) = createVersionFolder(notes!!, newFolder)
        Ui.say("Created ${p.rel(dir)} with $carried carried-over item(s).", Tone.OK)
    }
    Ui.say("  Next: git commit -am \"Version $newName ($newCode)\" && git tag v$newName", Tone.DIM)
}
