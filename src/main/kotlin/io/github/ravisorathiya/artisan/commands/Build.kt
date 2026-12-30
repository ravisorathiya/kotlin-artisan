package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Cancelled
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Os
import io.github.ravisorathiya.artisan.core.Proc
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Module
import io.github.ravisorathiya.artisan.project.Project
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.util.Properties
import java.util.zip.ZipFile

/*
 * make:apk / make:aab: a debug or release build, copied into the :ai workspace's release/ folder with a versioned
 * name. That folder also holds the signing key and its passwords (signing.properties), git-ignored, so everything
 * about a release is in one place. The app's build file reads the key from there (only when the file exists, so a
 * checkout without it still builds, unsigned). Then the path, the adb line, and an offer to install on the phone.
 */

fun registerBuild() {
    Registry.add("make:apk", "make:apk [--release|--debug] [--install] [--skip-tests]", "Debug or release APK into the :ai release/ folder (signing key there too), then install it", BUILD_TYPES) { makeBuild(it, aab = false) }
    Registry.add("make:aab", "make:aab [--release|--debug] [--install] [--skip-tests]", "Play Store bundle into the :ai release/ folder, + a universal APK to install", BUILD_TYPES) { makeBuild(it, aab = true) }
}

private val BUILD_TYPES = listOf("--release" to "Signed with your key from release/", "--debug" to "Debug build, no key needed")

internal const val SIGNING_FILE = "signing.properties"
internal const val SIGNING_MARK = "artisan:signing"

internal val RELEASE_GITIGNORE = """
    |# artisan make:apk / make:aab: the signing key, its passwords and the builds stay out of git.
    |# Back this folder up somewhere safe: without the key, Play takes no more updates.
    |*.jks
    |*.keystore
    |$SIGNING_FILE
    |$DEVELOPER_FILE
    |apk/
    |aab/
    |""".trimMargin()

/** The :ai workspace's release/ folder. */
internal fun releaseFolder(p: Project): File {
    val notes = p.notes ?: throw CliError("No :ai workspace here: the builds and the key go in its release/ folder. Run: artisan make:ai")
    return File(notes.dir, "release")
}

/** Where the developer name for the build names is kept (one line, `name=...`; git-ignored: it's per person). */
internal const val DEVELOPER_FILE = "developer.properties"

/** `<developer>_<app>_v_<versionName>_<DD_MM_YYYY>.<ext>` (a debug build ends in `_debug`), safe as a file name. */
internal fun buildFileName(developer: String, app: String, versionName: String?, release: Boolean, ext: String, date: java.time.LocalDate = java.time.LocalDate.now()): String {
    val clean = { s: String -> s.replace(Regex("""[^\w.\-]+"""), "_").trim('_') }
    val day = date.format(java.time.format.DateTimeFormatter.ofPattern("dd_MM_yyyy"))
    return listOfNotNull(clean(developer).ifEmpty { "Dev" }, clean(app).ifEmpty { "app" }, "v", versionName?.let(clean)?.ifEmpty { null } ?: "0", day, if (release) null else "debug")
        .joinToString("_") + ".$ext"
}

/** The values in signing.properties, or null when one is missing. */
internal class Signing(val storeFile: String, val storePassword: String, val keyAlias: String, val keyPassword: String)

internal fun readSigning(f: File): Signing? {
    if (!f.isFile) return null
    val props = Properties().apply { f.inputStream().use(::load) }
    fun get(k: String) = props.getProperty(k)?.trim()?.takeIf { it.isNotEmpty() }
    return Signing(get("storeFile") ?: return null, get("storePassword") ?: return null, get("keyAlias") ?: return null, get("keyPassword") ?: return null)
}

internal fun signingText(s: Signing): String {
    val p = Properties().apply {
        setProperty("storeFile", s.storeFile); setProperty("storePassword", s.storePassword)
        setProperty("keyAlias", s.keyAlias); setProperty("keyPassword", s.keyPassword)
    }
    val out = java.io.StringWriter()
    p.store(out, "artisan make:apk / make:aab: the release key (storeFile is next to this file). Git-ignored. Back it up.")
    // Properties writes a date line and the keys in any order: keep it stable and readable
    val lines = out.toString().lines().filter { it.isNotBlank() && !it.startsWith("#") }.sortedBy { listOf("storeFile", "storePassword", "keyAlias", "keyPassword").indexOf(it.substringBefore('=')) }
    return "# artisan make:apk / make:aab: the release key (storeFile is next to this file). Git-ignored. Back it up.\n" + lines.joinToString("\n") + "\n"
}

// ---------- the app's build file ----------

/** The build file already signs release builds some other way (not artisan's block). */
internal fun hasOtherSigning(build: String): Boolean =
    SIGNING_MARK !in build && Regex("""\bsigningConfigs?\b""").containsMatchIn(build)

/**
 * [build] with artisan's signing: a Properties read of [folderRel]/signing.properties before `android {`, a
 * `release` signing config first inside it, and `signingConfig` in the release build type, each only when the file
 * is there. Null when it's already wired or the file has no `android {` block.
 */
internal fun addSigningConfig(build: String, kts: Boolean, folderRel: String): String? {
    if (SIGNING_MARK in build) return null
    val nl = if ("\r\n" in build) "\r\n" else "\n"
    val android = Regex("""(?m)^android\s*\{[ \t]*\r?\n""").find(build) ?: return null
    val ind = Regex("""(?m)^([ \t]+)\S""").find(build, android.range.last + 1)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() } ?: "    "
    val dir = folderRel.trimEnd('/')
    val head = if (kts) listOf(
        "// $SIGNING_MARK: the release key from $dir/ (artisan make:apk / make:aab), when it's there",
        "val releaseSigning = Properties().apply {",
        "${ind}rootProject.file(\"$dir/$SIGNING_FILE\").takeIf { it.isFile }?.inputStream()?.use { load(it) }",
        "}",
    ) else listOf(
        "// $SIGNING_MARK: the release key from $dir/ (artisan make:apk / make:aab), when it's there",
        "def releaseSigning = new Properties()",
        "def releaseSigningFile = rootProject.file('$dir/$SIGNING_FILE')",
        "if (releaseSigningFile.isFile()) releaseSigningFile.withInputStream { releaseSigning.load(it) }",
    )
    val i2 = ind + ind
    val i3 = i2 + ind
    val config = if (kts) listOf(
        "$ind// $SIGNING_MARK",
        "${ind}signingConfigs {",
        "${i2}create(\"release\") {",
        "${i3}if (releaseSigning.isNotEmpty()) {",
        "$i3${ind}storeFile = rootProject.file(\"$dir/\" + releaseSigning.getProperty(\"storeFile\"))",
        "$i3${ind}storePassword = releaseSigning.getProperty(\"storePassword\")",
        "$i3${ind}keyAlias = releaseSigning.getProperty(\"keyAlias\")",
        "$i3${ind}keyPassword = releaseSigning.getProperty(\"keyPassword\")",
        "$i3}",
        "$i2}",
        "$ind}",
        "",
    ) else listOf(
        "$ind// $SIGNING_MARK",
        "${ind}signingConfigs {",
        "${i2}release {",
        "${i3}if (!releaseSigning.isEmpty()) {",
        "$i3${ind}storeFile rootProject.file('$dir/' + releaseSigning.getProperty('storeFile'))",
        "$i3${ind}storePassword releaseSigning.getProperty('storePassword')",
        "$i3${ind}keyAlias releaseSigning.getProperty('keyAlias')",
        "$i3${ind}keyPassword releaseSigning.getProperty('keyPassword')",
        "$i3}",
        "$i2}",
        "$ind}",
        "",
    )
    val use = if (kts) "if (releaseSigning.isNotEmpty()) signingConfig = signingConfigs.getByName(\"release\") // $SIGNING_MARK"
    else "if (!releaseSigning.isEmpty()) signingConfig signingConfigs.release // $SIGNING_MARK"

    // 1. the release build type (below android {, so the android { match stays where it is):
    //    inside an existing one, else a new one in buildTypes, else a new buildTypes after the signing config
    var out = build
    var extra = emptyList<String>()
    val release = Regex("""(?m)^([ \t]*)(release|getByName\(\s*"release"\s*\))\s*\{[ \t]*\r?\n""").find(out, android.range.last)
    val types = Regex("""(?m)^([ \t]*)buildTypes\s*\{[ \t]*\r?\n""").find(out, android.range.last)
    when {
        release != null -> {
            val inner = Regex("""(?m)^([ \t]+)\S""").find(out, release.range.last + 1)?.groupValues?.get(1) ?: (release.groupValues[1] + ind)
            out = out.substring(0, release.range.last + 1) + inner + use + nl + out.substring(release.range.last + 1)
        }
        types != null -> {
            val t = types.groupValues[1] + ind
            out = out.substring(0, types.range.last + 1) + listOf("release {", "$ind$use", "}").joinToString(nl) { t + it } + nl + out.substring(types.range.last + 1)
        }
        else -> extra = listOf("${ind}buildTypes {", "${i2}release {", "$i3$use", "$i2}", "$ind}", "")
    }
    // 2. the Properties read above android { }, the signing config first inside it
    out = out.substring(0, android.range.first) + head.joinToString(nl) + nl + nl +
        out.substring(android.range.first, android.range.last + 1) + (config + extra).joinToString(nl) + nl + out.substring(android.range.last + 1)
    // 3. Kotlin DSL: `java.util.Properties` doesn't resolve there (`java` is the java { } extension), so an import,
    //    after the file's own imports or first in the file
    if (kts && !Regex("""(?m)^import\s+java\.util\.(Properties|\*)\s*$""").containsMatchIn(out)) {
        val line = "import java.util.Properties // $SIGNING_MARK$nl"
        val last = Regex("""(?m)^import\s+[^\r\n]*\r?\n""").findAll(out).lastOrNull()
        out = if (last != null) out.substring(0, last.range.last + 1) + line + out.substring(last.range.last + 1) else line + out
    }
    return out
}

/** [build] without artisan's signing lines (purge release). */
internal fun removeSigningConfig(build: String): String {
    if (SIGNING_MARK !in build) return build
    var s = build
    // the Properties read above android { } (comment + 4 lines, then a blank line)
    s = s.replace(Regex("""(?m)^// $SIGNING_MARK:[^\r\n]*\r?\n(?:[^\r\n]*\r?\n){3}(?:[ \t]*\r?\n)?"""), "")
    // the signingConfigs block: from its marker comment to the closing brace at the same indent, then a blank line
    s = s.replace(Regex("""(?m)^([ \t]*)// $SIGNING_MARK\r?\n\1signingConfigs \{\r?\n[\s\S]*?^\1\}[ \t]*\r?\n(?:[ \t]*\r?\n)?"""), "")
    // the line in the release build type
    s = s.replace(Regex("""(?m)^[ \t]*[^\r\n]*// $SIGNING_MARK[ \t]*\r?\n"""), "")
    return s
}

// ---------- R8 packageScope ----------

/** The keep rule that stops R8 moving Kotlin's classes out of their packages (the Firebase module's consumer-rules.pro). */
internal const val KOTLIN_KEEP_RULE = "-keep,allowshrinking,allowoptimization,allowobfuscation class kotlin.** { }"

/**
 * The app's release optimizes only some packages (`optimization { packageScope = ... }`, what a new AGP 9 Studio
 * project writes) and no rules file keeps Kotlin's packages: the release crashes on launch with
 * `IllegalAccessError: Class kotlin.text.k extended by ...`.
 */
internal fun packageScopeRisk(appBuild: String, rules: List<String>): Boolean =
    Regex("""(?m)^[^/\r\n]*\bpackageScope\b""").containsMatchIn(appBuild) && rules.none { KOTLIN_KEEP_RULE in it }

private fun warnPackageScope(p: Project, module: Module) {
    val build = module.buildFile ?: return
    val rules = p.modules.flatMap { m -> listOf("consumer-rules.pro", "proguard-rules.pro").map { File(m.dir, it) } }
        .filter { it.isFile }.map { it.readText() }
    if (!packageScopeRisk(build.readText(), rules)) return
    val fix = if (ModuleKind.FIREBASE.existsIn(p)) "run artisan make:firebase (it adds the keep rule to the module's consumer-rules.pro)"
    else "add to ${p.rel(File(module.dir, "proguard-rules.pro"))}:  $KOTLIN_KEEP_RULE  (and the same for kotlinx.**)"
    Ui.say("  ${p.rel(build)} optimizes only some packages (packageScope): this release can crash on launch with IllegalAccessError. Fix: $fix", Tone.WARN)
}

// ---------- the command ----------

private fun makeBuild(ctx: Ctx, aab: Boolean) {
    val p = ctx.project
    val module = p.appModule ?: throw CliError("No app module found.")
    val release = when {
        ctx.has("--release") -> true
        ctx.has("--debug") -> false
        else -> Ui.pick(if (aab) "make:aab" else "make:apk", listOf("release" to "Signed with your key, for Play or testers", "debug" to "Debug build, no key needed")) == 0
    }
    val folder = releaseFolder(p)
    // before a key or the build file is touched
    if (release && !ctx.has("--skip-tests")) testsBeforeRelease(p)
    prepareReleaseFolder(p, folder)
    val developer = developerName(folder)
    val signing = if (release) ensureSigning(folder) else null
    if (release) wireSigning(p, module, folder)
    if (release) {
        ensureReleaseRules(p, module).forEach { Ui.say("  $it", Tone.OK) }
        warnPackageScope(p, module)
    }

    val type = if (release) "Release" else "Debug"
    val taskName = module.name + ":" + (if (aab) "bundle" else "assemble") + type
    Ui.say("Building $taskName (versionName ${p.versionName ?: "?"}, versionCode ${p.versionCode ?: "?"})...", Tone.DIM)
    gradle(p, taskName)

    val built = findBuildOutput(module, aab, type.lowercase())
        ?: throw CliError("The build finished, but no .${if (aab) "aab" else "apk"} turned up in ${p.rel(File(module.dir, "build/outputs"))}.")
    val outDir = File(folder, if (aab) "aab" else "apk").apply { mkdirs() }
    val name = buildFileName(developer, p.root.name, p.versionName, release, if (aab) "aab" else "apk")
    val target = File(outDir, name)
    built.copyTo(target, overwrite = true)

    val universal = if (aab) universalApk(target, signing?.let { it to folder }) else null
    val files = listOfNotNull(target, universal)
    Ui.table("make:${if (aab) "aab" else "apk"}: ${type.lowercase()}", listOf("File", "Size"),
        files.map { Row(p.rel(it), "%.1f MB".format(it.length() / 1048576.0)) }, right = setOf(1))
    files.forEach { Ui.sayFile(it.extension.uppercase(), it) }
    val installable = if (aab) universal else target
    if (installable != null) {
        Ui.say("  Install by hand:  adb install -r \"${installable.absoluteFile.normalize().path}\"", Tone.INFO)
        offerInstall(ctx, p, installable)
    } else if (aab) {
        Ui.say("  No universal APK (bundletool unavailable): upload the .aab, or run make:apk --release to try it on a phone.", Tone.DIM)
    }
}

/** release/ with its .gitignore and README (written once; yours to edit after). */
private fun prepareReleaseFolder(p: Project, folder: File) {
    folder.mkdirs()
    val ignore = File(folder, ".gitignore")
    if (!ignore.exists()) { ignore.writeText(RELEASE_GITIGNORE); Ui.say("  ${p.rel(ignore)}: added (keeps the key and builds out of git)", Tone.OK) }
    else if (DEVELOPER_FILE !in ignore.readText()) ignore.appendText((if (ignore.readText().endsWith("\n")) "" else "\n") + "$DEVELOPER_FILE\n")
    val readme = File(folder, "README.md")
    if (!readme.exists()) readme.writeText(
        """
        |# release
        |
        |Everything about a build of this app, in one place. Written by `artisan make:apk` / `artisan make:aab`.
        |
        || What | Where |
        ||---|---|
        || The signing key | `*.jks` (git-ignored) |
        || Its passwords and alias | `$SIGNING_FILE` (git-ignored); the app's build file reads it |
        || Your name for the build names | `$DEVELOPER_FILE` (git-ignored) |
        || APKs | `apk/<developer>_<App>_v_<versionName>_<DD_MM_YYYY>.apk` (debug: `_debug`) |
        || Bundles for Play | `aab/...aab`, with a `_universal.apk` next to it to install |
        |
        |```sh
        |artisan make:apk --release     # or --debug
        |artisan make:aab --release
        |adb install -r "<the .apk's full path>"
        |```
        |
        |**Back up the `.jks` and `$SIGNING_FILE` outside git** (a password manager, a private drive). Without the key
        |Play takes no more updates of the app.
        |""".trimMargin()
    )
}

/** The developer name from release/developer.properties; asked once (and saved) when it isn't there. */
internal fun developerName(folder: File): String {
    val file = File(folder, DEVELOPER_FILE)
    readDeveloper(file)?.let { return it }
    if (!Ui.canAsk) return "Dev"
    val name = Ui.ask("Your name, for the build files", "Dev", hint = "Ravi makes Ravi_App_v_1.0_12_12_2026.apk").trim().ifEmpty { "Dev" }
    file.writeText("# artisan make:apk / make:aab: the first part of each build's file name. Change it here.\nname=$name\n")
    return name
}

internal fun readDeveloper(file: File): String? = file.takeIf { it.isFile }?.readLines()
    ?.firstOrNull { it.trimStart().startsWith("name=") }?.substringAfter('=')?.trim()?.ifEmpty { null }

/** signing.properties and its key: kept when they're there, else made now (a new key or a copy of yours). */
private fun ensureSigning(folder: File): Signing {
    val props = File(folder, SIGNING_FILE)
    readSigning(props)?.let { s ->
        if (File(folder, s.storeFile).isFile) return s
        throw CliError("${props.path} names ${s.storeFile}, which isn't in ${folder.path}. Put the key there, or delete $SIGNING_FILE to set it up again.")
    }
    if (!Ui.canAsk) throw CliError("No release key in ${folder.path}: run make:apk --release at a terminal once to create or add one.")
    val choice = Ui.pick("No release key yet", listOf(
        "new" to "Create a new key (keytool) for this app",
        "existing" to "Use a key you already have (.jks / .keystore): copied in here",
    ))
    val s = if (choice == 0) createKey(folder) else copyKey(folder)
    props.writeText(signingText(s))
    Ui.say("  ${props.path}: written (git-ignored)", Tone.OK)
    Ui.say("  Back up ${File(folder, s.storeFile).path} and $SIGNING_FILE now: without them Play takes no more updates.", Tone.WARN)
    return s
}

private fun keytool(): String {
    val bin = File(System.getProperty("java.home"), "bin/" + if (Os.isWindows) "keytool.exe" else "keytool")
    return if (bin.isFile) bin.path else Proc.which("keytool")?.path ?: throw CliError("keytool not found: it comes with the JDK. Check JAVA_HOME.")
}

private fun createKey(folder: File): Signing {
    val alias = Ui.ask("Key alias", "upload", hint = "The key's name inside its file").ifEmpty { "upload" }
    var password: String
    while (true) {
        password = Ui.askSecret("Password", hint = "6 characters or more, for the key and its file. It stays hidden while you type")
        if (password.length < 6) { Ui.say("At least 6 characters.", Tone.WARN); continue }
        if (Ui.askSecret("Same password again") == password) break
        Ui.say("They don't match. Again.", Tone.WARN)
    }
    val name = Ui.ask("Your name or company", "Android Developer", hint = "Written on the certificate")
    val file = "${alias.replace(Regex("""[^\w.\-]+"""), "_")}.jks"
    val r = Proc.run(keytool(), "-genkeypair", "-keystore", File(folder, file).path, "-storetype", "PKCS12",
        "-alias", alias, "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
        "-storepass", password, "-keypass", password, "-dname", "CN=${name.replace(",", " ")}")
    if (!r.ok) throw CliError("keytool failed: ${r.out.lines().lastOrNull() ?: "exit ${r.code}"}")
    Ui.say("  ${File(folder, file).path}: new key, alias $alias, valid for 27 years", Tone.OK)
    // PKCS12 keeps one password for the store and the key
    return Signing(file, password, alias, password)
}

private fun copyKey(folder: File): Signing {
    val src = File(Ui.ask("Path of the .jks / .keystore").trim().trim('"', '\'')).takeIf { it.isFile } ?: throw CliError("No such file.")
    val storePassword = Ui.askSecret("Its password")
    val list = Proc.run(keytool(), "-list", "-keystore", src.path, "-storepass", storePassword)
    if (!list.ok) throw CliError("keytool can't open it with that password: ${list.out.lines().lastOrNull() ?: ""}")
    val aliases = list.out.lines().filter { it.contains(", PrivateKeyEntry") || it.contains(",PrivateKeyEntry") }.map { it.substringBefore(',').trim() }
    val alias = Ui.ask("Key alias", aliases.singleOrNull() ?: "").ifEmpty { throw Cancelled }
    val keyPassword = Ui.askSecret("The key's password", hint = "Enter = the same").ifEmpty { storePassword }
    val target = File(folder, src.name)
    if (src.canonicalPath != target.canonicalPath) src.copyTo(target, overwrite = false)
    Ui.say("  ${target.path}: copied (your original stays where it was)", Tone.OK)
    return Signing(target.name, storePassword, alias, keyPassword)
}

/** artisan's signing block in the app's build file, once. Leaves a build file that signs another way alone. */
private fun wireSigning(p: Project, module: Module, folder: File) {
    val buildFile = module.buildFile ?: throw CliError("No build file in ${p.rel(module.dir)}.")
    val text = buildFile.readText()
    if (SIGNING_MARK in text) return
    if (hasOtherSigning(text)) {
        Ui.say("  ${p.rel(buildFile)} already has a signingConfig: kept, so the build signs with that one, not ${p.rel(folder)}/.", Tone.WARN)
        return
    }
    val new = addSigningConfig(text, buildFile.name.endsWith(".kts"), p.rel(folder))
        ?: throw CliError("Couldn't find the android { } block in ${p.rel(buildFile)}.")
    buildFile.writeText(new)
    Ui.say("  ${p.rel(buildFile)}: release builds sign with the key in ${p.rel(folder)}/ (when it's there)", Tone.OK)
}

/**
 * The newest .apk / .aab of [type] in the build outputs (flavors too). No time check: when nothing changed Gradle
 * keeps the earlier file, which is current once the build succeeded.
 */
private fun findBuildOutput(module: Module, aab: Boolean, type: String): File? {
    val dir = File(module.dir, if (aab) "build/outputs/bundle" else "build/outputs/apk")
    val ext = if (aab) "aab" else "apk"
    return dir.walkTopDown().filter { it.isFile && it.extension == ext && it.parentFile.name.lowercase().endsWith(type) }
        .maxByOrNull { it.lastModified() }
}

// ---------- bundletool ----------

/** A universal APK made from [aab] with bundletool (signed with the release key when given). Null when it can't. */
private fun universalApk(aab: File, key: Pair<Signing, File>?): File? {
    val jar = bundletool() ?: return null
    val apks = File(aab.parentFile, aab.nameWithoutExtension + ".apks")
    val out = File(aab.parentFile, aab.nameWithoutExtension + "_universal.apk")
    val java = File(System.getProperty("java.home"), "bin/" + if (Os.isWindows) "java.exe" else "java").path
    val args = mutableListOf(java, "-jar", jar.path, "build-apks", "--bundle=${aab.path}", "--output=${apks.path}", "--mode=universal", "--overwrite")
    key?.let { (s, folder) ->
        args += listOf("--ks=${File(folder, s.storeFile).path}", "--ks-pass=pass:${s.storePassword}", "--ks-key-alias=${s.keyAlias}", "--key-pass=pass:${s.keyPassword}")
    }
    val r = Proc.run(*args.toTypedArray())
    if (!r.ok) { Ui.say("  bundletool failed: ${r.out.lines().lastOrNull() ?: "exit ${r.code}"}", Tone.WARN); return null }
    ZipFile(apks).use { zip ->
        val entry = zip.getEntry("universal.apk") ?: return null
        zip.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
    }
    apks.delete()
    return out
}

/** bundletool's jar in artisan's own folder, downloaded the first time. */
private fun bundletool(): File? {
    val dir = File(stateDir, "bundletool")
    dir.listFiles { f -> f.name.startsWith("bundletool-all-") && f.extension == "jar" }?.maxByOrNull { it.name }?.let { return it }
    val tag = fetchBody("https://api.github.com/repos/google/bundletool/releases/latest")
        ?.let { Regex(""""tag_name"\s*:\s*"([^"]+)"""").find(it)?.groupValues?.get(1) } ?: BUNDLETOOL_FALLBACK
    val jar = File(dir, "bundletool-all-$tag.jar")
    Ui.say("  Downloading bundletool $tag (once, to make an installable APK from the bundle)...", Tone.DIM)
    return runCatching {
        dir.mkdirs()
        val c = (URI("https://github.com/google/bundletool/releases/download/$tag/bundletool-all-$tag.jar").toURL().openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 60_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "kotlin-artisan")
        }
        val part = File(dir, jar.name + ".part")
        c.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
        part.renameTo(jar)
        jar.takeIf { it.isFile }
    }.getOrElse { Ui.say("  Couldn't download bundletool (${it.message}).", Tone.WARN); null }
}

private const val BUNDLETOOL_FALLBACK = "1.18.1"

// ---------- install ----------

private fun offerInstall(ctx: Ctx, p: Project, apk: File) {
    if (Proc.which("adb") == null) return
    val device = adb("devices").lines.drop(1).firstOrNull { it.endsWith("\tdevice") }?.substringBefore('\t') ?: return
    if (!ctx.has("--install") && !Ui.offer("Install on $device?")) return
    var r = adb("install", "-r", apk.path)
    if (!r.ok && "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in r.out) {
        val pkg = p.packageName
        Ui.say("The phone has this app signed with another key (a debug build, say).", Tone.WARN)
        if (pkg == null || !Ui.confirm("Uninstall $pkg from $device first? Its data on the phone goes.")) throw Cancelled
        adb("uninstall", pkg)
        r = adb("install", apk.path)
    }
    if (!r.ok) throw CliError("adb install failed: ${r.out.lines().lastOrNull() ?: "exit ${r.code}"}")
    p.packageName?.let { launch(it) }
    Ui.say("Installed on $device${p.packageName?.let { " and launched $it" } ?: ""}.", Tone.OK)
}
