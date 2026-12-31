package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Gradle
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * make:feature and make:screen: a whole MVI screen (Activity, ViewModel, State, Action, Event, its layout with
 * ViewBinding, the manifest entry, its title, its events), from templates/feature.
 *   - make:feature <name>: in a multi-module app, its own module :feature:<name> wired into :app with a route
 *     (Routes.kt + App.kt), optionally with :feature:<name>:domain / :data (--layers); in a single-module app, a
 *     package feature/<name> in :app.
 *   - make:screen <name>: one screen in a module picked from :app and the :feature:* modules.
 * Every ViewModel gets its SavedStateHandle and its dependencies through `screenViewModel { handle -> ... }`.
 * Multi-module make:app (:feature:main, :domain, :data) is planned here too: planMultiModules.
 */

/** A feature or screen name in every form the code needs. "photo editor" → photo-editor, photoeditor, PhotoEditor... */
internal data class FeatureName(
    /** The module folder and Gradle name: photo-editor. */
    val kebab: String,
    /** The package segment: photoeditor. */
    val pkg: String,
    /** Classes: PhotoEditor. */
    val pascal: String,
    /** Layout, ids, strings, events: photo_editor. */
    val snake: String,
    /** Binding fields: photoEditor (photo_editor_toolbar → photoEditorToolbar). */
    val camel: String,
    /** The route constant: PHOTO_EDITOR. */
    val route: String,
    /** Text: Photo editor. */
    val title: String,
)

private val KEYWORDS = setOf(
    "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null",
    "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when",
    "while", "abstract", "boolean", "byte", "case", "catch", "char", "const", "default", "double", "enum", "extends",
    "final", "finally", "float", "goto", "implements", "import", "instanceof", "int", "long", "native", "new", "private",
    "protected", "public", "short", "static", "switch", "synchronized", "throws", "transient", "void", "volatile",
)

/** Names artisan's own screens and packages already use. */
private val TAKEN = setOf("main", "splash", "language", "settings", "update", "base", "core", "domain", "data", "app")

/** Firebase allows 40 characters an event; `<name>_on_destroy` and `<name>_back_click` must fit. */
internal const val MAX_NAME = 20

/** [input] in every form, or a [CliError] saying what's wrong with it. A trailing Activity / Screen / Feature is dropped. */
internal fun featureName(input: String): FeatureName {
    val words = input.trim()
        .replace(Regex("""(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])"""), " ")
        .split(Regex("""[\s_\-.]+""")).filter { it.isNotEmpty() }.map { it.lowercase() }.toMutableList()
    while (words.size > 1 && words.last() in setOf("activity", "screen", "feature", "fragment", "module")) words.removeAt(words.size - 1)
    if (words.isEmpty()) throw CliError("Give it a name, like editor or photo editor.")
    words.firstOrNull { !Regex("""[a-z0-9]+""").matches(it) }?.let { throw CliError("\"$input\": letters and digits only (got \"$it\").") }
    if (!words.first().first().isLetter()) throw CliError("\"$input\" must start with a letter.")
    val pkg = words.joinToString("")
    val snake = words.joinToString("_")
    if (pkg in KEYWORDS || words.first() in KEYWORDS) throw CliError("\"$input\" is a Kotlin or Java keyword: pick another name.")
    if (snake.length > MAX_NAME) throw CliError("\"$snake\" is longer than $MAX_NAME characters (its events must fit Firebase's 40): pick a shorter name.")
    val pascal = words.joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
    return FeatureName(
        kebab = words.joinToString("-"), pkg = pkg, pascal = pascal, snake = snake,
        camel = pascal.replaceFirstChar { it.lowercase() }, route = snake.uppercase(),
        title = words.joinToString(" ").replaceFirstChar { it.uppercase() },
    )
}

// ---------- the project ----------

/** True when [p] is a multi-module app (make:app --multi): it has :feature:* modules. */
internal fun isMultiModule(p: Project): Boolean = p.modules.any { it.name.startsWith(":feature:") }

/** The modules a screen can go in: the app, then every :feature:* UI module (not their domain / data). */
internal fun screenModules(p: Project): List<String> =
    listOfNotNull(p.appModule?.name) + p.modules.map { it.name }
        .filter { it.startsWith(":feature:") && !it.endsWith(":domain") && !it.endsWith(":data") }.sorted()

/** The app's namespace (its package). */
internal fun appNamespace(p: Project): String =
    p.appModule?.buildFile?.readText()?.let { Gradle.namespace(it) } ?: p.packageName ?: throw CliError("No namespace in the app module.")

/** A module's java root (src/main/java or src/main/kotlin), as a path from the project root. */
private fun javaRoot(p: Project, dir: File): String =
    listOf("src/main/java", "src/main/kotlin").map { File(dir, it) }.firstOrNull { it.isDirectory }?.let { p.rel(it) } ?: "${p.rel(dir)}/src/main/java"

/** The app's App.kt (make:app), or null. */
internal fun appKtFile(p: Project): File? = appSource(p, "App.kt")

/** A file in the app's package folder (`boot/AppBoot.kt`, `Providers.kt`), or null. */
internal fun appSource(p: Project, path: String): File? {
    val app = p.appModule ?: return null
    val ns = runCatching { appNamespace(p) }.getOrNull()?.replace('.', '/') ?: return null
    return listOf("src/main/java", "src/main/kotlin").map { File(app.dir, "$it/$ns/$path") }.firstOrNull { it.isFile }
}

/**
 * Where the app starts: boot/AppBoot.kt (make:app 0.27+: App.kt is one line, `Bootstrap.inject(this)`), else
 * App.kt (older apps). The container boots here.
 */
internal fun startFile(p: Project): File? = appSource(p, "boot/AppBoot.kt") ?: appKtFile(p)

/**
 * The app's map of screens, where the route lines go: navigation/routes.kt (`Routes.X opens XActivity::class`), else
 * boot/RoutesBoot.kt or an older App.kt's `setRoutes { route(...) }`.
 */
internal fun routesMapFile(p: Project): File? =
    appSource(p, "navigation/routes.kt") ?: appSource(p, "boot/RoutesBoot.kt") ?: appKtFile(p)

/** The app's Providers.kt: in boot/ next to AppBoot.kt, or in the app package (older apps). */
internal fun providersFile(p: Project): File? = appSource(p, "boot/Providers.kt") ?: appSource(p, "Providers.kt")

/** :core:platform:base's Routes.kt, or null (a project from before 0.25). */
internal fun routesFile(p: Project): File? {
    val base = ModuleKind.BASE.pathIn(p)?.let { path -> p.modules.firstOrNull { it.name == path } } ?: return null
    return File(base.dir, "src/main/java/${appNamespace(p).replace('.', '/')}/base/nav/Routes.kt").takeIf { it.isFile }
}

/** The `values-xx` folders of the app that have a strings.xml: a new screen's texts go in each. */
internal fun appLanguageFolders(p: Project): List<String> {
    val res = p.appModule?.let { File(it.dir, "src/main/res") } ?: return emptyList()
    return res.listFiles().orEmpty().filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").isFile }
        .map { it.name }.sorted()
}

// ---------- text edits ----------

/** Where make:feature adds a line in Routes.kt and in App.kt's `setRoutes { }`. */
internal const val ROUTE_MARKER = "// artisan make:feature adds a route here"

/** Where make:feature --layers added a `provide(this)` line in App.kt, before the container (0.25 – 0.26 apps). */
internal const val PROVIDE_MARKER = "// artisan make:feature adds a provide here"

/** Where artisan adds a module's `XServiceProvider(app),` in Providers.kt. */
internal const val PROVIDER_MARKER = "// artisan adds a provider here"

/** The line in App.kt that boots every provider. */
internal const val CONTAINER_BOOT = "Container.boot(Providers.all(this))"

/** [text] with [line] (indented like the marker) right before the line holding [marker]. Null when the marker is missing. */
internal fun insertBeforeMarker(text: String, marker: String, line: String): String? {
    val m = Regex("""(?m)^([ \t]*)${Regex.escape(marker)}""").find(text) ?: return null
    val nl = if ("\r\n" in text) "\r\n" else "\n"
    return text.substring(0, m.range.first) + m.groupValues[1] + line + nl + text.substring(m.range.first)
}

/** Routes.kt with `const val PHOTO_EDITOR = "photo_editor"`; unchanged when it has it. Null when it has no marker. */
internal fun addRoute(routes: String, name: FeatureName): String? {
    if (Regex("""\bconst\s+val\s+${name.route}\b""").containsMatchIn(routes)) return routes
    return insertBeforeMarker(routes, ROUTE_MARKER, "const val ${name.route} = \"${name.snake}\"")
}

/** [kt] with `import [fqn]` after its last import (or after the package line); unchanged when it has it. */
internal fun addImport(kt: String, fqn: String): String {
    if (Regex("""(?m)^import\s+${Regex.escape(fqn)}\s*$""").containsMatchIn(kt)) return kt
    val nl = if ("\r\n" in kt) "\r\n" else "\n"
    val last = Regex("""(?m)^import\s+.+$""").findAll(kt).lastOrNull() ?: Regex("""(?m)^package\s+.+$""").find(kt)
        ?: return "import $fqn$nl$kt"
    val end = last.range.last + 1
    val sep = if (last.value.startsWith("package")) nl + nl else nl
    return kt.substring(0, end) + sep + "import $fqn" + kt.substring(end)
}

/** A routes file in today's words: `routes { Routes.X opens XActivity::class }` (navigation/routes.kt). */
internal fun isRouteMap(kt: String): Boolean = Regex("""\broutes\s*\{""").containsMatchIn(kt)

/**
 * The routes file with a line for [route] → [activityFqn] and its imports; unchanged when the route has a line.
 * Today's file gets `Routes.X opens XActivity::class [needs "id"]`; an older App.kt gets
 * `route(Routes.X, XActivity::class.java)`. Null when it has no marker.
 */
internal fun addRouteLine(kt: String, route: String, activityFqn: String, routesFqn: String, needs: List<String> = emptyList()): String? {
    val cls = activityFqn.substringAfterLast('.')
    val map = isRouteMap(kt)
    if (Regex("""(?m)^[ \t]*(route\(\s*Routes\.$route\s*,|Routes\.$route\s+opens\b)""").containsMatchIn(kt)) return kt
    val line = if (!map) "route(Routes.$route, $cls::class.java)"
    else "Routes.$route opens $cls::class" + when (needs.size) {
        0 -> ""
        1 -> " needs \"${needs[0]}\""
        else -> " needs(${needs.joinToString { "\"$it\"" }})"
    }
    val withLine = insertBeforeMarker(kt, ROUTE_MARKER, line) ?: return null
    val imported = addImport(addImport(withLine, routesFqn), activityFqn)
    return imported
}

/**
 * [kt] without the route line of [route] (either form), with any lines chained under it (`.needs(...)`,
 * `needs "id"` on its own line).
 */
internal fun removeRouteLine(kt: String, route: String): String {
    val nl = if ("\r\n" in kt) "\r\n" else "\n"
    val lines = kt.split(nl).toMutableList()
    val head = Regex("""^\s*(route\(\s*Routes\.$route\s*,|Routes\.$route\s+opens\b)""")
    val chained = Regex("""^\s*(\.|needs\b|onlyWhen\b|behind\s+\w)""")
    var i = 0
    while (i < lines.size) {
        if (head.containsMatchIn(lines[i])) {
            lines.removeAt(i)
            while (i < lines.size && chained.containsMatchIn(lines[i])) lines.removeAt(i)
        } else i++
    }
    val out = lines.joinToString(nl)
    return out
}

/** Providers.kt with `XServiceProvider(app),` before the provider marker and its import. Null when it has no marker. */
internal fun addProviderLine(providersKt: String, providerFqn: String): String? {
    val cls = providerFqn.substringAfterLast('.')
    if (Regex("""\b$cls\(""").containsMatchIn(providersKt)) return providersKt
    val withLine = insertBeforeMarker(providersKt, PROVIDER_MARKER, "$cls(app),") ?: return null
    return addImport(withLine, providerFqn)
}

/**
 * [settings] with an include of [path] in the group that starts with the comment `// [group]:`, after its last
 * include. A new group (the comment, then the include) goes at the end. Unchanged when it's included.
 */
internal fun addGroupedInclude(settings: String, kts: Boolean, path: String, group: String, comment: String): String {
    if (Regex("""["']${Regex.escape(path)}["']""").containsMatchIn(settings)) return settings
    val nl = if ("\r\n" in settings) "\r\n" else "\n"
    val line = if (kts) "include(\"$path\")" else "include '$path'"
    val lines = settings.split(nl).toMutableList()
    val head = lines.indexOfFirst { it.trimStart().startsWith("// $group:") }
    if (head < 0) {
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
        return (lines + "" + "// $group: $comment" + line).joinToString(nl) + nl
    }
    var at = head
    while (at + 1 < lines.size && Regex("""^\s*include\b""").containsMatchIn(lines[at + 1])) at++
    lines.add(at + 1, line)
    return lines.joinToString(nl)
}

/** The settings group comments of a multi-module app. */
internal const val FEATURE_GROUP = "one module per feature, each on :domain and :core:platform:bootstrap, never on another feature (open(Routes.X))"
internal const val DATA_GROUP = "the app's business logic, shared by the features: :domain (models, repository interfaces), :data (their implementations)"

/** [manifest] with an `<activity>` for [fqn] in `<application>` (added when missing). Unchanged when it has it. */
internal fun addActivity(manifest: String?, fqn: String): String {
    val nl = if (manifest != null && "\r\n" in manifest) "\r\n" else "\n"
    val entry = listOf("        <activity", "            android:name=\"$fqn\"", "            android:screenOrientation=\"nosensor\" />").joinToString(nl)
    val m = manifest?.takeIf { it.isNotBlank() }
        ?: "<?xml version=\"1.0\" encoding=\"utf-8\"?>$nl<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" />$nl"
    if ("\"$fqn\"" in m) return m
    val close = m.lastIndexOf("</application>")
    if (close >= 0) {
        val lineStart = m.lastIndexOf('\n', close - 1) + 1
        return m.substring(0, lineStart) + entry + nl + m.substring(lineStart)
    }
    val app = "$nl    <application>$nl$entry$nl    </application>$nl$nl"
    Regex("""<manifest\b[^>]*?/>""").find(m)?.let { self ->
        val open = self.value.removeSuffix("/>").trimEnd()
        val withNs = if ("xmlns:android" in open) open else "$open xmlns:android=\"http://schemas.android.com/apk/res/android\""
        return m.substring(0, self.range.first) + "$withNs>$nl$app</manifest>" + m.substring(self.range.last + 1)
    }
    val end = m.lastIndexOf("</manifest>").takeIf { it >= 0 } ?: throw CliError("Can't read the manifest.")
    return m.substring(0, end).trimEnd() + nl + app + m.substring(end)
}

// ---------- the screen ----------

/** One screen to write: where its code and res go, and how its ViewModel is made. */
internal data class ScreenSpec(
    val name: FeatureName,
    /** The app's package. */
    val app: String,
    /** The screen's package. */
    val pkg: String,
    /** The module's namespace: its R and bindings. */
    val r: String,
    /** The folder its classes go in (from the project root). */
    val codeDir: String,
    /** The module's res folder (from the project root). */
    val resDir: String,
    /** A BaseAndroidViewModel (it gets the Application). */
    val context: Boolean,
    /** It uses its feature's repository (make:feature --layers). */
    val repository: Boolean,
    /** Opened by a route (from any module), else directly (start<X>()). */
    val routed: Boolean,
    /** What wrote it, for the comments: make:feature photo-editor. */
    val command: String,
    /** The feature's package, where its domain / data packages are (the screen's own with --layers' presentation). */
    val featurePkg: String = pkg,
    /** Its ViewModelTest comes with it (the project has :core:platform:testing). */
    val tests: Boolean = false,
)

/** The screen's five classes, its layout and its ViewModel's test: (path from the project root, text). */
internal fun screenFiles(s: ScreenSpec): LinkedHashMap<String, String> {
    val n = s.name
    val repoType = "${s.featurePkg}.domain.${n.pascal}Repository"
    val values = mapOf(
        "{{IMPORTS}}" to (if (s.repository) "import ${s.app}.domain.Container\n" else ""),
        "{{NEW_VM}}" to buildList {
            if (s.context) add("application")
            add("handle")
            if (s.repository) add("Container.get()")
        }.joinToString(", ", "${n.pascal}ViewModel(", ")"),
        "{{OPEN_DOC}}" to if (s.routed) " * Open it from any module: `open(Routes.${n.route})`.\n" else " * Open it from its module: `start<${n.pascal}Activity>()`.\n",
        "{{VM_IMPORTS}}" to (if (s.repository) "import $repoType\nimport kotlinx.coroutines.CancellationException\n" else ""),
        "{{VM_PARAMS}}" to (if (s.repository) "\n    private val repository: ${n.pascal}Repository," else ""),
        "{{STATE_ERROR}}" to (if (s.repository) "\n    /** Why the last load failed; null when it didn't. */\n    val error: Throwable? = null," else ""),
        "{{TEST_ARGS}}" to listOfNotNull(if (s.context) "app" else null, "handle", if (s.repository) "repo" else null).joinToString(", "),
        "{{LOAD}}" to (if (s.repository) listOf(
            "        _state.update { it.copy(loading = true, error = null) }",
            "        try {",
            "            val item = repository.load()",
            "            _state.update { it.copy(loading = false, message = item.title) }",
            "        } catch (e: CancellationException) {",
            "            throw e // the screen closed: not a failure",
            "        } catch (e: Exception) {",
            "            _state.update { it.copy(loading = false, error = e) }",
            "            _event.trySend(${n.pascal}Event.Toast(\"Couldn't load\"))",
            "        }",
        ) else listOf(
            "        _state.update { it.copy(loading = true) }",
            "        // load what the screen shows here: a repository is a constructor parameter (Container.get() in the Activity)",
            "        _state.update { it.copy(loading = false, message = \"${n.title}\") }",
        )).joinToString("\n"),
        "{{PKG}}" to s.pkg, "{{Name}}" to n.pascal, "{{name}}" to n.snake, "{{id}}" to n.camel, "{{Title}}" to n.title,
        "{{COMMAND}}" to s.command,
    )
    fun fill(t: String): String = fillCore(values.entries.fold(t) { acc, (k, v) -> acc.replace(k, v) }, s.app, s.r)
    val out = linkedMapOf<String, String>()
    out["${s.codeDir}/${n.pascal}Activity.kt"] = fill(templateText("feature/Activity.kt.stub"))
    out["${s.codeDir}/${n.pascal}ViewModel.kt"] = fill(templateText(if (s.context) "feature/AndroidViewModel.kt.stub" else "feature/ViewModel.kt.stub"))
    out["${s.codeDir}/${n.pascal}State.kt"] = fill(templateText("feature/State.kt.stub"))
    out["${s.codeDir}/${n.pascal}Action.kt"] = fill(templateText("feature/Action.kt.stub"))
    out["${s.codeDir}/${n.pascal}Event.kt"] = fill(templateText("feature/Event.kt.stub"))
    out["${s.resDir}/layout/activity_${n.snake}.xml"] = fill(templateText("feature/activity.xml"))
    // the layered test names the feature's package, its presentation, domain and fake
    if (s.tests) out["${testDir(s.codeDir)}/${n.pascal}ViewModelTest.kt"] =
        if (s.repository) fill(templateText("feature/layers/test/ViewModelTest.kt.stub").replace("{{PKG}}", s.featurePkg)) else fill(templateText("feature/test/ViewModelTest.kt.stub"))
    return out
}

/** Where the tests of [codeDir] go: src/main/java/... to src/test/java/... */
internal fun testDir(codeDir: String): String = codeDir.replace("src/main/", "src/test/")

/** [module] gets :core:platform:testing for its tests, and testOptions. */
private fun GenPlan.testsIn(module: String) {
    val testing = testingPath(p) ?: return
    val f = p.modules.firstOrNull { it.name == module }?.buildFile ?: return
    val kts = f.name.endsWith(".kts")
    var build = text(p.rel(f))!!
    if (!Regex("""project\(\s*["']${Regex.escape(testing)}["']\s*\)""").containsMatchIn(build)) {
        build = addTestLine(build, "testImplementation(project(${if (kts) "\"$testing\"" else "'$testing'"}))")
    }
    put(p.rel(f), addTestOptions(build, kts))
}

/** The screen's two strings (title, back), for strings.xml. */
internal fun screenStrings(n: FeatureName): String =
    "    <string name=\"${n.snake}_title\">${n.title}</string>\n    <string name=\"${n.snake}_back\">Back</string>\n"

/** The screen's events, for event.md: (section, file suffix, events). */
internal fun screenEvents(n: FeatureName) = listOf(
    Triple(n.title, "/${n.pascal}Activity.kt", listOf(
        Triple("${n.snake}_on_create", "onCreate", "${n.title} opened"),
        Triple("${n.snake}_on_resume", "onResume", "${n.title} came to the front"),
        Triple("${n.snake}_on_pause", "onPause", "${n.title} went to the back"),
        Triple("${n.snake}_on_destroy", "onDestroy", "${n.title} closed"),
        Triple("${n.snake}_back_click", "toolbar", "User tapped back on ${n.title}"),
    )),
)

/** What a generator will write, worked out first: nothing is half-written when a step can't be planned. */
internal class GenPlan(val p: Project) {
    val created = linkedMapOf<String, String>()
    val changed = linkedMapOf<String, String>()
    val deleted = mutableListOf<String>()
    val notes = mutableListOf<String>()

    /** [path]'s text as this plan leaves it so far (null when it doesn't exist). */
    fun text(path: String): String? = created[path] ?: changed[path] ?: File(p.root, path).takeIf { it.isFile }?.readText()

    /** Sets [path] to [text]: created when it's new, changed when it's there. */
    fun put(path: String, text: String) {
        if (path in created || !File(p.root, path).isFile) created[path] = text
        else if (text != File(p.root, path).readText()) changed[path] = text
    }

    fun apply() {
        for ((path, text) in created) File(p.root, path).apply { parentFile.mkdirs(); writeText(text) }
        for ((path, text) in changed) File(p.root, path).writeText(text)
        for (path in deleted) File(p.root, path).delete()
    }
}

/** The screen's strings in [resDir]/values and in each of [languages] (English: translate them there). */
private fun GenPlan.putStrings(resDir: String, languages: List<String>, n: FeatureName) {
    for (folder in listOf("values") + languages) {
        val path = "$resDir/$folder/strings.xml"
        put(path, mergeStrings(text(path), screenStrings(n)))
    }
}

/** navigation/routes.kt (or an older app's App.kt) with a route line for [route] → [activityFqn] (a note when it can't). */
private fun GenPlan.routeInApp(route: String, activityFqn: String, needs: List<String> = emptyList()) {
    val p = p
    val appKt = routesMapFile(p)
    val routes = routesFile(p)
    if (appKt == null || routes == null) {
        notes += "No Routes.kt / App.kt from make:app 0.25+: open the screen with start<${activityFqn.substringAfterLast('.')}>() from its module."
        return
    }
    val name = route
    val routesText = text(p.rel(routes))!!
    val newRoutes = if (Regex("""\bconst\s+val\s+$name\b""").containsMatchIn(routesText)) routesText
    else insertBeforeMarker(routesText, ROUTE_MARKER, "const val $name = \"${name.lowercase()}\"")
    if (newRoutes == null) notes += "No \"$ROUTE_MARKER\" line in ${p.rel(routes)}: add const val $name = \"${name.lowercase()}\" by hand."
    else put(p.rel(routes), newRoutes)
    val appText = text(p.rel(appKt))!!
    val newApp = addRouteLine(appText, name, activityFqn, "${appNamespace(p)}.base.nav.Routes", needs)
    val cls = activityFqn.substringAfterLast('.')
    if (newApp == null) notes += "No \"$ROUTE_MARKER\" line in ${p.rel(appKt)}: add " +
        (if (isRouteMap(appText)) "Routes.$name opens $cls::class to routes { }." else "route(Routes.$name, $cls::class.java) to Bootstrap.setRoutes { }.")
    else put(p.rel(appKt), newApp)
    if (needs.isNotEmpty() && newApp != null && !isRouteMap(appText)) notes += "--needs is for navigation/routes.kt (make:app 0.27+): ${p.rel(appKt)} has no routes { }."
}

/** [module] depends on [path] (implementation), in its build file's style. */
internal fun GenPlan.depend(module: String, path: String) {
    val f = p.modules.firstOrNull { it.name == module }?.buildFile ?: return
    val build = text(p.rel(f))!!
    if (Regex("""project\(\s*["']${Regex.escape(path)}["']\s*\)""").containsMatchIn(build)) return
    val q = if (f.name.endsWith(".kts")) "\"$path\"" else "'$path'"
    put(p.rel(f), addDependencyLine(build, "implementation(project($q))"))
}

/** The settings include of [path] in [group]. */
internal fun GenPlan.include(path: String, group: String, comment: String) {
    val f = p.settingsFile
    put(p.rel(f), addGroupedInclude(text(p.rel(f))!!, f.name.endsWith(".kts"), path, group, comment))
}

/** A library module's build file, manifest (when given) and .gitignore. Its folder from the project root. */
private fun GenPlan.libraryModule(
    style: ModuleStyle, path: String, ns: String, header: String, deps: List<String>, viewBinding: Boolean, manifest: String? = null, fixtures: Boolean = false,
): String {
    val dir = path.trimStart(':').replace(':', '/')
    if (File(p.root, dir).exists() && File(p.root, dir).listFiles().orEmpty().any { it.name.startsWith("build.gradle") }) throw CliError("$dir/ already exists.")
    put("$dir/${if (style.kts) "build.gradle.kts" else "build.gradle"}", style.buildFile(header, path, ns, deps, viewBinding, fixtures = fixtures))
    put("$dir/.gitignore", "/build\n")
    put("$dir/src/main/AndroidManifest.xml", manifest ?: "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest />\n")
    return dir
}

/** The libraries a feature module's screens use besides what bootstrap re-exports. */
private fun featureLibs(style: ModuleStyle): List<String> = listOf(
    style.lib("implementation", "androidx.core:core-ktx", "androidx-core-ktx"),
    "// MaterialToolbar, the Material widgets",
    style.lib("implementation", "com.google.android.material:material", "material"),
    "// flowWithLifecycle / repeatOnLifecycle",
    style.lib("implementation", "androidx.lifecycle:lifecycle-runtime-ktx", "androidx-lifecycle-runtime-ktx"),
)

private fun coroutines(style: ModuleStyle, config: String = "implementation"): String = style.coordinate(
    config, "org.jetbrains.kotlinx:kotlinx-coroutines-android", "kotlinx-coroutines-android",
    style.appVersion("org.jetbrains.kotlinx:kotlinx-coroutines-android") ?: style.resolve("org.jetbrains.kotlinx:kotlinx-coroutines-android", MAVEN_COROUTINES, COROUTINES_FALLBACK),
)

/** The bootstrap module's path (every screen extends BaseActivity through it). */
private fun bootstrapPath(p: Project): String = ModuleKind.BOOTSTRAP.pathIn(p)
    ?: throw CliError("No :core:platform:bootstrap here: make:feature and make:screen build on make:app's core modules.")

// ---------- make:feature ----------

/** make:feature's plan for [n]: its own module in a multi-module app, a package in :app otherwise. */
internal fun planFeature(
    p: Project, n: FeatureName, layers: Boolean, context: Boolean, latest: (String) -> String? = ::fetchLatestVersion,
    needs: List<String> = emptyList(),
): GenPlan {
    val plan = GenPlan(p)
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val ns = appNamespace(p)
    if (n.pkg in TAKEN) throw CliError("\"${n.snake}\" is taken by the app's own screens or modules: pick another name.")
    val multi = isMultiModule(p)
    val languages = appLanguageFolders(p)
    val command = "make:feature ${n.kebab}"
    val pkg = "$ns.feature.${n.pkg}"
    val fqn = "$pkg.${n.pascal}Activity"
    if (!multi) {
        if (layers) throw CliError("--layers needs a multi-module app (feature modules): run make:app and answer yes to multi-module, or drop --layers.")
        bootstrapPath(p)
        val code = "${javaRoot(p, app.dir)}/${pkg.replace('.', '/')}"
        if (File(p.root, code).exists()) throw CliError("$code/ already exists: the feature is there.")
        val res = "${p.rel(app.dir)}/src/main/res"
        val routed = routesFile(p) != null
        screenFiles(ScreenSpec(n, ns, pkg, ns, code, res, context, false, routed, command, tests = testingPath(p) != null)).forEach { (k, v) -> plan.put(k, v) }
        plan.testsIn(app.name)
        plan.putStrings(res, languages, n)
        val manifest = "${p.rel(app.dir)}/src/main/AndroidManifest.xml"
        plan.put(manifest, addActivity(plan.text(manifest), fqn))
        val build = app.buildFile!!
        plan.put(p.rel(build), addViewBinding(plan.text(p.rel(build))!!, build.name.endsWith(".kts")))
        if (routed) plan.routeInApp(n.route, fqn, needs)
        return plan
    }

    val path = ":feature:${n.kebab}"
    if (p.modules.any { it.name == path || it.name.startsWith("$path:") }) throw CliError("$path is already here.")
    // --layers: presentation, domain and data side by side in feature/<name>/ (a plain folder); else one module
    val ui = if (layers) "$path:presentation" else path
    val uiPkg = if (layers) "$pkg.presentation" else pkg
    val uiFqn = "$uiPkg.${n.pascal}Activity"
    val style = moduleStyle(p, latest, plan.notes)
    val bootstrap = bootstrapPath(p)
    val domain = p.modules.firstOrNull { it.name == ":domain" }?.name
    val ownDomain = "$path:domain"
    val ownData = "$path:data"
    val testing = testingPath(p)
    // the fake repository: shared from the domain module's test fixtures, or next to the ViewModel's test (AGP 8)
    val fixtures = layers && testing != null && style.kotlinFixtures
    val deps = buildList {
        add("// BaseActivity, screenViewModel { }, routes, every core module (re-exported)")
        add(style.project("implementation", bootstrap))
        if (domain != null) { add("// the shared models and repositories, and the Container"); add(style.project("implementation", domain)) }
        if (layers) { add("// this feature's own models and repository"); add(style.project("implementation", ownDomain)) }
        add("")
        addAll(featureLibs(style))
        if (testing != null) {
            addAll(style.screenTestDeps(testing))
            if (fixtures) { add("// Fake${n.pascal}Repository"); add("testImplementation(testFixtures(project(${style.q(ownDomain)})))") }
        }
    }
    val dir = plan.libraryModule(
        style, ui, uiPkg,
        "// The ${n.title} feature${if (layers) "'s presentation" else ""}: its screens, on :domain and the core modules, never on another feature (artisan $command).\n" +
            "// Its screens open from any module with open(Routes.${n.route}).\n",
        deps, viewBinding = true,
        manifest = addActivity(null, uiFqn),
    )
    val code = "$dir/src/main/java/${uiPkg.replace('.', '/')}"
    screenFiles(ScreenSpec(n, ns, uiPkg, uiPkg, code, "$dir/src/main/res", context, layers, true, command, featurePkg = pkg, tests = testing != null)).forEach { (k, v) -> plan.put(k, v) }
    plan.putStrings("$dir/src/main/res", languages, n)
    plan.include(ui, "feature", FEATURE_GROUP)
    plan.depend(app.name, ui)
    plan.routeInApp(n.route, uiFqn, needs)

    if (layers) {
        fun fillLayer(t: String) = fillCore(t.replace("{{PKG}}", pkg).replace("{{Name}}", n.pascal).replace("{{Title}}", n.title), ns, pkg)
        val dDir = plan.libraryModule(
            style, ownDomain, "$pkg.domain",
            "// ${n.title}'s own models and repository interfaces: plain Kotlin, no Android types (artisan $command --layers).\n",
            (if (domain != null) listOf("// the Container and the shared models", style.project("api", domain)) else emptyList()) +
                (if (fixtures) listOf("", "// Fake${n.pascal}Repository (src/testFixtures): the tests of every module that uses this one share it", coroutines(style, "testFixturesImplementation")) else emptyList()),
            viewBinding = false, fixtures = fixtures,
        )
        val dCode = "$dDir/src/main/java/${"$pkg.domain".replace('.', '/')}"
        plan.put("$dCode/${n.pascal}Item.kt", fillLayer(templateText("feature/layers/Item.kt.stub")))
        plan.put("$dCode/${n.pascal}Repository.kt", fillLayer(templateText("feature/layers/Repository.kt.stub")))
        if (testing != null) {
            val fakeDir = if (fixtures) "$dDir/src/testFixtures/java/${"$pkg.domain".replace('.', '/')}" else testDir(code)
            plan.put("$fakeDir/Fake${n.pascal}Repository.kt", fillLayer(templateText("feature/layers/FakeRepository.kt.stub")))
        }
        val aDir = plan.libraryModule(
            style, ownData, "$pkg.data",
            "// ${n.title}'s repository implementations, bound in ${n.pascal}ServiceProvider (artisan $command --layers).\n",
            listOfNotNull(
                style.project("implementation", ownDomain),
                domain?.let { style.project("implementation", it) },
                "",
                coroutines(style),
            ) + (if (testing != null) style.testBlock(listOf("junit", TRUTH, COROUTINES_TEST)) else emptyList()), viewBinding = false,
        )
        val aCode = "$aDir/src/main/java/${"$pkg.data".replace('.', '/')}"
        plan.put("$aCode/${n.pascal}RepositoryImpl.kt", fillLayer(templateText("feature/layers/RepositoryImpl.kt.stub")))
        if (testing != null) plan.put("${testDir(aCode)}/${n.pascal}RepositoryTest.kt", fillLayer(templateText("feature/layers/test/RepositoryTest.kt.stub")))
        plan.put("$aCode/${n.pascal}ServiceProvider.kt", fillLayer(templateText("feature/layers/ServiceProvider.kt.stub")))
        plan.include(ownDomain, "feature", FEATURE_GROUP)
        plan.include(ownData, "feature", FEATURE_GROUP)
        plan.depend(app.name, ownData)
        if (domain == null) plan.notes += "No :domain module: the Container is missing. Run make:app with multi-module, or add :domain."
        else plan.provider(ns, "$pkg.data.${n.pascal}ServiceProvider")
    }
    style.putShared(plan.changed)
    return plan
}

// ---------- make:screen ----------

/** make:screen's plan for [n] in [module] (:app or a :feature:* module). */
internal fun planScreen(p: Project, n: FeatureName, module: String, context: Boolean, route: Boolean, needs: List<String> = emptyList()): GenPlan {
    val plan = GenPlan(p)
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val m = p.modules.firstOrNull { it.name == module } ?: throw CliError("No module $module in ${p.settingsFile.name}.")
    bootstrapPath(p)
    val ns = appNamespace(p)
    val isApp = m.name == app.name
    val build = m.buildFile ?: throw CliError("$module has no build file.")
    val moduleNs = if (isApp) ns else Gradle.namespace(build.readText()) ?: throw CliError("No namespace in ${p.rel(build)}.")
    if (isApp && n.pkg in TAKEN) throw CliError("\"${n.snake}\" is taken by the app's own screens: pick another name.")
    val pkg = if (isApp) "$ns.feature.${n.pkg}" else "$moduleNs.${n.pkg}"
    val code = "${javaRoot(p, m.dir)}/${pkg.replace('.', '/')}"
    if (File(p.root, code).exists()) throw CliError("$code/ already exists: the screen is there.")
    val res = "${p.rel(m.dir)}/src/main/res"
    val fqn = "$pkg.${n.pascal}Activity"
    val routed = route && routesFile(p) != null
    if (route && !routed) plan.notes += "No Routes.kt (make:app 0.25+): no route added."
    screenFiles(ScreenSpec(n, ns, pkg, moduleNs, code, res, context, false, routed, "make:screen ${n.kebab}", tests = testingPath(p) != null)).forEach { (k, v) -> plan.put(k, v) }
    plan.testsIn(m.name)
    plan.putStrings(res, appLanguageFolders(p), n)
    val manifest = "${p.rel(m.dir)}/src/main/AndroidManifest.xml"
    plan.put(manifest, addActivity(plan.text(manifest), fqn))
    plan.put(p.rel(build), addViewBinding(plan.text(p.rel(build))!!, build.name.endsWith(".kts")))
    if (routed) plan.routeInApp(n.route, fqn, needs)
    return plan
}

// ---------- make:app --multi ----------

/** Main's files in templates/app: in a multi-module app they go to :feature:main. */
internal val MAIN_FILES = setOf("feature/main/MainActivity.kt", "layout/activity_main.xml", "menu/main_toolbar.xml", "drawable/ic_settings.xml")

/** Main's strings (its menu): in a multi-module app, :feature:main gets its own copy. */
internal val MAIN_STRINGS = setOf("settings_title")

/**
 * The modules of a multi-module make:app around the screens planAppScreens(multi = true) wrote: :feature:main's
 * build file and manifest, :domain (the Container) and :data (DataServiceProvider), the settings groups, the app's
 * dependencies, Providers.kt and `Container.boot(Providers.all(this))` in App.kt.
 */
internal fun planMultiModules(p: Project, latest: (String) -> String? = ::fetchLatestVersion): GenPlan {
    val plan = GenPlan(p)
    val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
    val ns = appNamespace(p)
    val style = moduleStyle(p, latest, plan.notes)
    val bootstrap = bootstrapPath(p)

    plan.libraryModule(
        style, ":domain", "$ns.domain",
        "// The app's business logic, shared by every feature: models, repository interfaces, use cases and the Container.\n" +
            "// Plain Kotlin only, no Android types (artisan make:app). See README.md.\n",
        emptyList(), viewBinding = false,
    )
    plan.put("domain/README.md", fillCore(templateText("domain/README.md.stub"), ns, "$ns.domain"))
    plan.put(containerPath(ns), fillCore(templateText("domain/Container.kt.stub"), ns, "$ns.domain"))

    plan.libraryModule(
        style, ":data", "$ns.data",
        "// How the app stores and loads what :domain describes: the repository implementations, bound in\n" +
            "// DataServiceProvider (artisan make:app). See README.md.\n",
        listOf(style.project("implementation", ":domain"), "", coroutines(style)), viewBinding = false,
    )
    plan.put("data/README.md", fillCore(templateText("data/README.md.stub"), ns, "$ns.data"))
    plan.put("data/src/main/java/${ns.replace('.', '/')}/data/DataServiceProvider.kt", fillCore(templateText("data/DataServiceProvider.kt.stub"), ns, "$ns.data"))

    // :feature:main: the screen's files are there already (planAppScreens)
    val mainPkg = "$ns.feature.main"
    plan.put(
        "feature/main/${if (style.kts) "build.gradle.kts" else "build.gradle"}",
        style.buildFile(
            "// The main screen: the app's home, on :domain and the core modules, never on another feature (artisan make:app).\n" +
                "// It opens Settings with open(Routes.SETTINGS); the app opens it with Routes.MAIN.\n",
            ":feature:main", mainPkg,
            listOf(
                "// BaseActivity, screenViewModel { }, routes, every core module (re-exported)",
                style.project("implementation", bootstrap),
                "// the shared models and repositories, and the Container",
                style.project("implementation", ":domain"),
                "",
            ) + featureLibs(style),
            viewBinding = true,
        ),
    )
    plan.put("feature/main/.gitignore", "/build\n")
    plan.put("feature/main/src/main/AndroidManifest.xml", addActivity(null, "$mainPkg.MainActivity"))

    plan.include(":feature:main", "feature", FEATURE_GROUP)
    plan.include(":domain", "data", DATA_GROUP)
    plan.include(":data", "data", DATA_GROUP)
    plan.depend(app.name, ":feature:main")
    plan.depend(app.name, ":data")
    plan.provider(ns, "$ns.data.DataServiceProvider")
    plan.containerTests(style, ns)
    style.putShared(plan.changed)
    return plan
}

/** Where :domain's Container.kt goes. */
private fun containerPath(ns: String) = "domain/src/main/java/${ns.replace('.', '/')}/domain/Container.kt"

/**
 * The container's wiring, then [providerFqn] in Providers.kt: Container.kt in :domain (an app from before the
 * container keeps its Locator next to it), Providers.kt in :app, and the boot line in App.kt. Each only when missing.
 */
internal fun GenPlan.provider(ns: String, providerFqn: String) {
    val app = p.appModule ?: return
    if (text(containerPath(ns)) == null) {
        put(containerPath(ns), fillCore(templateText("domain/Container.kt.stub"), ns, "$ns.domain"))
    }
    // App.kt and Providers.kt use the Container: :app needs :domain itself (:data's implementation doesn't pass it on)
    depend(app.name, ":domain")
    val appDir = javaRoot(p, app.dir)
    // next to AppBoot.kt (boot/), or in the app package for an app from before boot/
    val start = startFile(p)
    val boot = start?.name == "AppBoot.kt"
    val providers = providersFile(p)?.let { p.rel(it) } ?: "$appDir/${ns.replace('.', '/')}/${if (boot) "boot/" else ""}Providers.kt"
    val stub = fillCore(templateText("app/Providers.kt.stub"), ns, ns).let { if (providers.endsWith("/boot/Providers.kt")) it else it.replaceFirst("package $ns.boot", "package $ns") }
    val current = text(providers) ?: stub
    val withLine = addProviderLine(current, providerFqn)
    if (withLine == null) notes += "No \"$PROVIDER_MARKER\" line in $providers: add ${providerFqn.substringAfterLast('.')}(app) to its list."
    else put(providers, withLine)
    start?.let { f ->
        val t = addContainerBoot(text(p.rel(f))!!, ns, if (boot) "app" else "this")
        if (t == null) notes += "No Bootstrap chain in ${p.rel(f)}: add $CONTAINER_BOOT at the start of onCreate."
        else put(p.rel(f), t)
    }
}

/**
 * App.kt with `Container.boot(Providers.all(this))` before the Bootstrap chain (after an older app's
 * `XData.provide(this)` lines), and its import. Unchanged when it has it; null when there's no Bootstrap chain.
 */
internal fun addContainerBoot(appKt: String, ns: String, app: String = "this"): String? {
    val bootLine = "Container.boot(Providers.all($app))"
    if ("Container.boot(Providers.all(" in appKt) return appKt
    val withBoot = if (PROVIDE_MARKER in appKt) {
        insertBeforeMarker(appKt, PROVIDE_MARKER, bootLine)!!
    } else {
        val nl = if ("\r\n" in appKt) "\r\n" else "\n"
        val chain = Regex("""(?m)^([ \t]*)Bootstrap\s*$""").find(appKt) ?: Regex("""(?m)^([ \t]*)Bootstrap\b""").find(appKt) ?: return null
        val i = chain.groupValues[1]
        val lines = "${i}// every module's dependencies (the Container, in :domain): each module's ServiceProvider, listed in Providers.kt$nl" +
            "${i}$bootLine$nl$nl"
        // above the comment lines that introduce the chain, so they stay with it
        var at = chain.range.first
        while (at > 0) {
            val prevStart = appKt.lastIndexOf('\n', at - 2) + 1
            if (!appKt.substring(prevStart, at).trimStart().startsWith("//")) break
            at = prevStart
        }
        appKt.substring(0, at) + lines + appKt.substring(at)
    }
    return addImport(withBoot, "$ns.domain.Container")
}

// ---------- the commands ----------

/** A yes/no question where Enter (and no terminal) means [default]. */
internal fun askYesNo(question: String, default: Boolean = false): Boolean {
    if (Ui.assumeYes) return default
    if (!Ui.canAsk) return default
    val a = Ui.readLine("$question ${if (default) "[Y/n]" else "[y/N]"}").lowercase()
    return if (a.isEmpty()) default else a == "y" || a == "yes"
}

/** The name: the argument, else asked. */
private fun askName(ctx: Ctx, what: String, command: String, example: String): FeatureName {
    // `make:feature photo editor` without quotes is one name too
    val raw = ctx.args.joinToString(" ").takeIf { it.isNotBlank() }
        ?: if (Ui.canAsk) Ui.ask("$what name (e.g. $example, photo editor)") else throw CliError("Give the ${what.lowercase()} a name: artisan $command $example")
    return featureName(raw)
}

private fun report(title: String, plan: GenPlan) {
    Ui.table(
        title, listOf("File", "What"),
        plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    plan.notes.distinct().forEach { Ui.say("  $it", Tone.WARN) }
}

/** Documents the screen's events in the :ai workspace's event.md, when there is one. */
private fun documentScreen(p: Project, plan: GenPlan, n: FeatureName) {
    val fresh = Project.find(p.root) ?: p
    documentEvents(fresh, screenEvents(n), plan.created.keys)?.let { Ui.say("  event.md: $it events added (${n.snake}_*).", Tone.DIM) }
}

/**
 * Brings the base module's classes (BaseViewModel, BaseAndroidViewModel...) up to this artisan before a screen uses them,
 * so a project made by an older artisan gets the current `state` chain. Unedited files are updated; an edited one gets a `.new`.
 */
private fun refreshBase(p: Project) {
    val fresh = Project.find(p.root) ?: p
    ensurePipelineModule(fresh).forEach { Ui.say("  $it (the base module today's code uses)", Tone.OK) }
    ensureCoreModule(Project.find(p.root) ?: fresh, ModuleKind.TESTING).forEach { Ui.say("  $it: added (the new screen's tests run on it)", Tone.OK) }
}

/** `--needs id,mode`: the extras a route needs, in order. */
private fun needsOption(ctx: Ctx): List<String> =
    ctx.option("--needs")?.split(',', ' ')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct().orEmpty()

/** How a screen opens: `open(Routes.EDITOR, "id" to ...)`. */
internal fun openExample(route: String, needs: List<String>): String =
    "open(Routes.$route" + needs.joinToString("") { ", \"$it\" to ..." } + ")"

internal fun registerFeatures() {
    Registry.add(
        "make:feature", "make:feature [name] [--layers] [--context] [--needs id,...]",
        "A feature: its module (or a package in a single-module app) with Activity, ViewModel, State, Action, Event and layout, wired with a route",
    ) { ctx ->
        val p = ctx.project
        val n = askName(ctx, "Feature", "make:feature", "editor")
        val multi = isMultiModule(p)
        val layers = ctx.has("--layers") || (multi && askYesNo("Own domain and data modules for ${n.title} (code only this feature uses)?"))
        val context = ctx.has("--context") || askYesNo("Does ${n.pascal}ViewModel need a Context (files, resources, a content resolver)?")
        if (multi) Ui.say("Fetching the latest versions (AndroidX, Material)...", Tone.DIM)
        refreshBase(p)
        val plan = planFeature(p, n, layers, context, needs = needsOption(ctx))
        plan.apply()
        report("make:feature ${n.kebab}", plan)
        documentScreen(p, plan, n)
        val where = if (multi && layers) ":feature:${n.kebab}:presentation" else if (multi) ":feature:${n.kebab}" else "${p.appModule?.name ?: ":app"} (feature/${n.pkg})"
        Ui.say("${n.pascal}Activity, ${n.pascal}ViewModel (${if (context) "BaseAndroidViewModel" else "BaseViewModel"}), ${n.pascal}State, ${n.pascal}Action, ${n.pascal}Event in $where.", Tone.OK)
        if (layers) Ui.say("Next to it in feature/${n.kebab}/: :feature:${n.kebab}:domain (${n.pascal}Repository) and :data (${n.pascal}RepositoryImpl, bound in ${n.pascal}ServiceProvider, listed in Providers.kt).", Tone.OK)
        if (routesFile(p) != null) Ui.say("Open it from any module: ${openExample(n.route, needsOption(ctx))}", Tone.OK)
        else Ui.say("Open it: start<${n.pascal}Activity>()", Tone.OK)
        Ui.say("Its tests came with it: artisan test ${n.kebab}", Tone.OK)
        sayCasesFor(p, n.pascal)
        Ui.say("  Sync Gradle in Android Studio. Its texts are in English in every language folder: translate them there.", Tone.DIM)
        suggestPrompt("${n.kebab} \"what it should do\"")
    }

    Registry.add(
        "make:screen", "make:screen [name] [--module <path>] [--context] [--route] [--needs id,...]",
        "A screen in a module you pick: Activity, ViewModel, State, Action, Event and layout, with its manifest entry",
    ) { ctx ->
        val p = ctx.project
        val n = askName(ctx, "Screen", "make:screen", "preview")
        val modules = screenModules(p)
        if (modules.isEmpty()) throw CliError("No app module (com.android.application) found.")
        val module = ctx.option("--module")?.let { if (it.startsWith(":")) it else ":$it" }
            ?: if (modules.size == 1 || !Ui.canAsk) modules.first()
            else modules[Ui.pick("Which module gets ${n.pascal}Activity?", modules.map { it to if (it == p.appModule?.name) "the app (launcher screens)" else "a feature module" })]
        if (module !in modules) throw CliError("$module isn't a screen module. Pick one of: ${modules.joinToString(", ")}")
        val context = ctx.has("--context") || askYesNo("Does ${n.pascal}ViewModel need a Context (files, resources, a content resolver)?")
        refreshBase(p)
        val plan = planScreen(p, n, module, context, ctx.has("--route"), needsOption(ctx))
        plan.apply()
        report("make:screen ${n.kebab}", plan)
        documentScreen(p, plan, n)
        Ui.say("${n.pascal}Activity, ${n.pascal}ViewModel (${if (context) "BaseAndroidViewModel" else "BaseViewModel"}), ${n.pascal}State, ${n.pascal}Action, ${n.pascal}Event in $module.", Tone.OK)
        if (ctx.has("--route") && routesFile(p) != null) Ui.say("Open it from any module: ${openExample(n.route, needsOption(ctx))}", Tone.OK)
        else Ui.say("Open it from $module: start<${n.pascal}Activity>()", Tone.OK)
        Ui.say("Its tests came with it: artisan test ${n.pascal}ViewModelTest", Tone.OK)
        sayCasesFor(p, n.pascal)
        suggestPrompt("${n.kebab} \"what it should do\"")
    }
}

// ---------- purge feature ----------

/** [kt] without the lines that hold [needle] (a route line, a provide line, an import). */
internal fun removeLinesWith(kt: String, needle: Regex): String =
    kt.replace(Regex("""(?m)^[^\r\n]*(?:${needle.pattern})[^\r\n]*(\r?\n|$)"""), "")

/** [manifest] without the `<activity>` of [fqn] (self-closing or with a body). */
internal fun removeActivity(manifest: String, fqn: String): String =
    manifest.replace(Regex("""[ \t]*<activity\s+[^>]*android:name\s*=\s*"${Regex.escape(fqn)}"[^>]*?(/>|>[\s\S]*?</activity>)[ \t]*\r?\n"""), "")

/** [strings] without the `<string>` lines named [names]. */
internal fun removeStrings(strings: String, names: Set<String>): String =
    names.fold(strings) { s, n -> s.replace(Regex("""(?m)^[ \t]*<string\s+name="${Regex.escape(n)}"[^\r\n]*</string>[ \t]*\r?\n"""), "") }

/** What `purge feature <name>` removes: the folders to delete, and the new text of each file it changes. */
internal class FeaturePurge(val delete: List<File>, val change: LinkedHashMap<File, String>)

/** `purge feature [n]`: undoes make:feature (its module or package, includes, dependencies, route, provider, strings, events). */
internal fun planFeaturePurge(p: Project, n: FeatureName): FeaturePurge {
    if (n.pkg in TAKEN) throw CliError("${n.snake} is one of make:app's own screens: purge takes out only what make:feature wrote.")
    val ns = appNamespace(p)
    val pkg = "$ns.feature.${n.pkg}"
    val change = linkedMapOf<File, String>()
    fun text(f: File) = change[f] ?: f.readText()
    fun edit(f: File, t: String) { if (t != text(f)) change[f] = t }
    val delete = mutableListOf<File>()
    val path = ":feature:${n.kebab}"
    val modules = p.modules.filter { it.name == path || it.name.startsWith("$path:") }
    if (modules.isNotEmpty()) {
        // the feature's folder: one module, or presentation / domain / data side by side (--layers)
        delete += modules.firstOrNull { it.name == path }?.dir ?: File(p.root, path.trimStart(':').replace(':', '/'))
        for (m in modules) {
            edit(p.settingsFile, removeInclude(text(p.settingsFile), m.name))
            for (other in p.modules.filter { o -> modules.none { it == o } }) other.buildFile?.let { edit(it, removeProjectDependency(text(it), m.name)) }
        }
    } else {
        val app = p.appModule ?: throw CliError("No app module (com.android.application) found.")
        val code = File(p.root, "${javaRoot(p, app.dir)}/${pkg.replace('.', '/')}").takeIf { it.isDirectory }
            ?: throw CliError("No feature ${n.snake} here: no $path module and no feature/${n.pkg} package in ${app.name}.")
        delete += code
        File(testDir(code.path.replace('\\', '/'))).takeIf { it.isDirectory }?.let { delete += it }
        File(app.dir, "src/main/res/layout/activity_${n.snake}.xml").takeIf { it.isFile }?.let { delete += it }
        File(app.dir, "src/main/AndroidManifest.xml").takeIf { it.isFile }?.let { edit(it, removeActivity(text(it), "$pkg.${n.pascal}Activity")) }
        File(app.dir, "src/main/res").listFiles().orEmpty().filter { it.name == "values" || it.name.startsWith("values-") }
            .mapNotNull { File(it, "strings.xml").takeIf { f -> f.isFile } }
            .forEach { edit(it, removeStrings(text(it), setOf("${n.snake}_title", "${n.snake}_back"))) }
    }
    routesFile(p)?.let { edit(it, removeLinesWith(text(it), Regex("""\bconst\s+val\s+${n.route}\s*="""))) }
    listOfNotNull(routesMapFile(p), appKtFile(p)).distinct().forEach { f ->
        var t = removeRouteLine(text(f), n.route)
        t = removeLinesWith(t, Regex("""\b${n.pascal}Data\.provide\("""))
        t = removeLinesWith(t, Regex("""^import\s+${Regex.escape(pkg)}\.""".removePrefix("^")))
        edit(f, t)
    }
    providersFile(p)?.let { f ->
        val t = removeLinesWith(text(f), Regex("""\b${n.pascal}ServiceProvider\("""))
        edit(f, removeLinesWith(t, Regex("""import\s+${Regex.escape(pkg)}\.""")))
    }
    eventFile(p)?.takeIf { it.isFile }?.let { doc ->
        edit(doc, removeEventRows(text(doc), screenEvents(n).flatMap { s -> s.third.map { it.first } }.toSet()).first)
    }
    return FeaturePurge(delete, change)
}

/** `purge feature [name]`: asks the name from the :feature:* modules when not given. */
internal fun purgeFeature(ctx: Ctx) {
    val p = ctx.project
    val raw = ctx.args.drop(1).joinToString(" ").takeIf { it.isNotBlank() } ?: run {
        val features = p.modules.map { it.name }.filter { it.startsWith(":feature:") }
            .map { ":feature:" + it.removePrefix(":feature:").substringBefore(':') }.distinct().filter { it != ":feature:main" }
        if (features.isEmpty() || !Ui.canAsk) throw CliError("Which feature? artisan purge feature <name>")
        features[Ui.pick("artisan purge feature: which one", features.map { it to "its module, include, route and events" })].substringAfterLast(':')
    }
    val n = featureName(raw)
    val plan = planFeaturePurge(p, n)
    Ui.table(
        "artisan purge feature ${n.kebab}", listOf("File", "Action"),
        plan.delete.map { Row(listOf(p.rel(it) + if (it.isDirectory) "/" else "", "delete"), colors = listOf(null, Tone.BAD)) } +
            plan.change.keys.map { Row(listOf(p.rel(it), "change"), colors = listOf(null, Tone.WARN)) },
    )
    if (ctx.has("--dry-run")) { Ui.say("Dry run: nothing removed.", Tone.OK); return }
    if (!Ui.confirm("Delete and change the files above?")) throw io.github.ravisorathiya.artisan.core.Cancelled
    val backup = backupForPurge(p.root, plan.delete + plan.change.keys, "purge feature ${n.kebab}")
    plan.delete.forEach { it.deleteRecursively() }
    plan.change.forEach { (f, t) -> f.writeText(t) }
    eventFile(p)?.takeIf { it.isFile }?.let { syncEventSheet(p) }
    Ui.say("Purged feature ${n.kebab}. Code that opened it (open(Routes.${n.route})) won't compile: remove those calls.", Tone.OK)
    Ui.say("  Undo: artisan purge undo   (a copy of every file it touched is in ${p.rel(backup)}/)", Tone.DIM)
    Ui.say("  Sync Gradle in Android Studio.", Tone.DIM)
}
