package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError

/*
 * The core module templates (templates/<dir>/), copied from the reference app by ai/.../scripts/import_core.py.
 * Each folder lists its files in files.txt, one per line: `src|test|res|root <path>`:
 *   src   <path> under the module's package (src/main/java/<app>/<pkg suffix>/), stub <base name>.stub
 *   test  <path> under the test package, stub test/<base name>.stub
 *   res   <path> under src/main/res, stub res/<path>
 *   root  <path> under the module folder (README.md, consumer-rules.pro, ...), stub <base name>.stub
 * In the text {{APP}} is the app's package and {{R}} the module's namespace (its R and bindings).
 */

/** One file of a core module template. */
internal data class CoreFile(val kind: String, val path: String) {
    val name get() = path.substringAfterLast('/')

    /** The stub's path inside the template folder. */
    val stub get() = when (kind) {
        "res" -> "res/$path"
        "test" -> "test/$name.stub"
        else -> "$name.stub"
    }

    /** Where it goes in the module: [dir] is the module folder, [pkgPath] the package as a path (com/x/ads). */
    fun target(dir: String, pkgPath: String, testPkgPath: String = pkgPath) = when (kind) {
        "src" -> "$dir/src/main/java/$pkgPath/$path"
        "test" -> "$dir/src/test/java/$testPkgPath/$path"
        "res" -> "$dir/src/main/res/$path"
        else -> "$dir/$path"
    }
}

private fun resource(path: String): String? =
    object {}.javaClass.getResource("/templates/$path")?.readText()?.replace("\r\n", "\n")

/** The files of templates/[dir], in files.txt order. */
internal fun coreFiles(dir: String): List<CoreFile> =
    (resource("$dir/files.txt") ?: throw CliError("Templates for $dir missing from the artisan install."))
        .lines().filter { it.isNotBlank() }.map { CoreFile(it.substringBefore(' '), it.substringAfter(' ').trim()) }

/** The raw template of [f] in templates/[dir]. */
internal fun coreStub(dir: String, f: CoreFile): String =
    resource("$dir/${f.stub}") ?: throw CliError("Template $dir/${f.stub} missing from the artisan install.")

/** Any template file by its path under templates/. */
internal fun templateText(path: String): String = resource(path) ?: throw CliError("Template $path missing from the artisan install.")

/** The raw template named [name] (a src or root file's base name) in templates/[dir]. */
internal fun coreStub(dir: String, name: String): String =
    resource("$dir/$name.stub") ?: throw CliError("Template $dir/$name.stub missing from the artisan install.")

/** [text] for an app whose package is [app], in a module whose namespace is [r]. */
internal fun fillCore(text: String, app: String, r: String): String = text.replace("{{R}}", r).replace("{{APP}}", app)

/** The app's package, from a module package like com.x.ads (the part before the last segment). */
internal fun appOf(pkg: String): String = pkg.substringBeforeLast('.')
