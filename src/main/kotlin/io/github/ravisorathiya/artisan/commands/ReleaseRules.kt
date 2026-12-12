package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import kotlin.random.Random

/*
 * The app's R8 rules for release builds: app/proguard-rules.pro (from templates/app/proguard-rules.pro.stub), an
 * obfuscation dictionary in the :ai workspace's release/ folder (committed: every PC and CI builds the same), and
 * `proguardFiles(...)` in the release build type. Written by make:app, and by make:apk / make:aab --release for an app
 * that has none. The rules file is the app's: never overwritten (a newer one goes next to it as .new, once).
 */

internal const val RULES_MARK = "artisan:release-rules"
internal const val DICTIONARY_FILE = "obfuscation-dictionary.txt"

/**
 * [size] names in the O / 0 / o style (6 to 12 characters), each starting with a letter so it's a valid class name,
 * in an order seeded by [seed] (the app package): each app gets its own, and the same app always the same.
 */
internal fun obfuscationDictionary(seed: String, size: Int = 4500): String {
    val rnd = Random(seed.hashCode())
    val names = LinkedHashSet<String>()
    while (names.size < size) {
        val length = 6 + rnd.nextInt(7)
        names += buildString {
            append(if (rnd.nextBoolean()) 'O' else 'o')
            repeat(length - 1) { append("O0o"[rnd.nextInt(3)]) }
        }
    }
    return names.toList().shuffled(rnd).joinToString("\n", postfix = "\n")
}

/** The rules for [app], with the dictionary at [dictionaryPath] (relative to the rules file's folder). */
internal fun releaseRulesText(app: String, dictionaryPath: String): String {
    val stub = object {}.javaClass.getResource("/templates/app/proguard-rules.pro.stub")?.readText()?.replace("\r\n", "\n")
        ?: throw io.github.ravisorathiya.artisan.core.CliError("Template app/proguard-rules.pro missing from the artisan install.")
    return stub.replace("{{APP}}", app).replace("{{DICTIONARY}}", dictionaryPath)
}

/** Studio's own proguard-rules.pro: only comments and blank lines. */
internal fun isStudioRules(text: String): Boolean = text.lines().all { it.isBlank() || it.trimStart().startsWith("#") }

/** [build] with `proguardFiles(...)` first in the release build type. Null when it has proguardFiles or no release block. */
internal fun addProguardFiles(build: String, kts: Boolean): String? {
    if (Regex("""\bproguardFiles\b""").containsMatchIn(build)) return null
    val release = Regex("""(?m)^([ \t]*)(release|getByName\(\s*"release"\s*\))\s*\{[ \t]*\r?\n""").find(build) ?: return null
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val inner = Regex("""(?m)^([ \t]+)\S""").find(build, release.range.last + 1)?.groupValues?.get(1)?.takeIf { it.length > release.groupValues[1].length }
        ?: (release.groupValues[1] + "    ")
    val line = if (kts) "proguardFiles(getDefaultProguardFile(\"proguard-android-optimize.txt\"), \"proguard-rules.pro\") // $RULES_MARK"
    else "proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro' // $RULES_MARK"
    return build.substring(0, release.range.last + 1) + inner + line + nl + build.substring(release.range.last + 1)
}

/** [build] without the proguardFiles line artisan added (purge release). */
internal fun removeProguardFiles(build: String): String = build.replace(Regex("""(?m)^[ \t]*proguardFiles[^\r\n]*// $RULES_MARK[ \t]*\r?\n"""), "")

/** R8 doesn't run for this release build type (minify off and no AGP 9 optimization block). */
internal fun r8Off(build: String): Boolean =
    !Regex("""\b(isMinifyEnabled\s*=\s*true|minifyEnabled\s*(=\s*)?true)\b""").containsMatchIn(build) &&
        !Regex("""optimization\s*\{[^}]*\benable\s*=\s*true""").containsMatchIn(build)

/**
 * The rules, the dictionary and the wiring for [module], each only when missing. What it did, one line each (paths
 * relative to the project), for the caller to print.
 */
internal fun ensureReleaseRules(p: Project, module: Module): List<String> {
    val out = mutableListOf<String>()
    val app = p.packageName ?: return out
    val dictDir = p.notes?.let { File(it.dir, "release") } ?: module.dir
    val dict = File(dictDir, DICTIONARY_FILE)
    if (!dict.isFile) { dictDir.mkdirs(); dict.writeText(obfuscationDictionary(app)); out += "${p.rel(dict)}: added (obfuscation names, committed)" }
    val dictPath = dict.relativeTo(module.dir).invariantSeparatorsPath
    val rules = File(module.dir, "proguard-rules.pro")
    val text = releaseRulesText(app, dictPath)
    when {
        !rules.isFile || isStudioRules(rules.readText()) -> { rules.writeText(text); out += "${p.rel(rules)}: artisan's release rules (yours from now on)" }
        rules.readText().replace("\r\n", "\n") == text -> {}
        "-obfuscationdictionary" !in rules.readText() && !File(module.dir, "proguard-rules.pro.new").exists() -> {
            File(module.dir, "proguard-rules.pro.new").writeText(text)
            out += "${p.rel(rules)} has your own rules: artisan's are next to it in proguard-rules.pro.new, merge what you want"
        }
    }
    module.buildFile?.let { b ->
        val build = b.readText()
        addProguardFiles(build, b.name.endsWith(".kts"))?.let { b.writeText(it); out += "${p.rel(b)}: release builds read proguard-rules.pro" }
        if (r8Off(b.readText())) out += "${p.rel(b)}: R8 is off for release (isMinifyEnabled = false): the rules apply once it's on"
    }
    return out
}
