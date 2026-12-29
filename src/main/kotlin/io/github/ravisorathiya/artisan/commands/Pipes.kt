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
 * The Screen Pipeline's commands. The Override sets a screen behaviour (`screenConfig.copy(...)`), a pipe handles
 * it: one `object XPipe : ScreenPipe` per behaviour in :core:platform:pipeline's pipes/, and its pipeline.kt, the
 * timetable, says when each runs (`KeepScreenOnPipe runs onCreate`). ScreenConfig and the engine stay in base.
 *   - make:pipe <name>: a ScreenConfig setting (on/off, one of, several of, a value, or none), its pipe, its line.
 *   - list:pipes: every pipe, when it runs, the setting it reads and the screens that set it.
 *   - purge pipe <name>: the pipe, its line, and the setting make:pipe wrote.
 */

/** Where make:pipe adds a setting in ScreenConfig.kt, a type under it, and a line in pipeline/pipeline.kt. */
internal const val PIPE_SETTING_MARKER = "// artisan make:pipe adds a setting here"
internal const val PIPE_TYPE_MARKER = "// artisan make:pipe adds a type here"
internal const val PIPE_MARKER = "// artisan make:pipe adds a pipe here"

/** The moments a pipe can run at, as the timetable writes them, in the order a screen meets them. */
internal val PIPE_MOMENTS = listOf(
    "beforeCreate" to "before super.onCreate: the theme, window features (no views yet)",
    "onCreate" to "after super.onCreate: window flags, orientation, keyboard, back handling",
    "onContent" to "after each setContentView: insets, the cutout, the content view",
    "onResume" to "every onResume: the bars, what may have changed while away",
    "onLeave" to "onUserLeaveHint: the user leaves (Home, Recents): picture-in-picture",
    "onTouch" to "onUserInteraction: any touch or key: idle timers",
)

/** What kind of ScreenConfig setting a pipe reads. */
internal enum class PipeKind(val key: String, val label: String, val what: String) {
    ON_OFF("on-off", "on/off", "a Boolean, off by default: copy(pip = true)"),
    ONE_OF("one-of", "one of", "an enum, the first value the default: copy(backPress = BackPress.BLOCK)"),
    SEVERAL("several", "several of", "a Set of an enum, empty by default: copy(privacy = setOf(Privacy.NO_SCREENSHOTS))"),
    VALUE("value", "a value", "an Int, Long, Float or String, null = off: copy(idleLockMillis = 60_000)"),
    NONE("none", "none", "no setting: a screen opts in with copy(pipes = pipeline { XPipe runs onCreate })"),
}

/** What make:pipe writes, from the answers. */
internal data class PipeSpec(
    val name: FeatureName,
    val doc: String,
    val kind: PipeKind,
    /** When it runs: onCreate, or onResume and onTouch. */
    val moments: List<String>,
    /** ONE_OF / SEVERAL: the enum's values (UPPER_SNAKE). */
    val values: List<String> = emptyList(),
    /** VALUE: Int, Long, Float or String. */
    val type: String = "Long",
) {
    /** The ScreenConfig field: backPress. */
    val setting get() = name.camel

    /** The enum: BackPress. */
    val enumName get() = name.pascal

    val pipe get() = "${name.pascal}Pipe"

    /** Its timetable line: `PipPipe runs onLeave`, `IdleLockPipe runs onResume and onTouch`. */
    val runsLine get() = "$pipe runs ${moments.joinToString(" and ")}"

    /** The field's type and default, as written in ScreenConfig. */
    val fieldDecl: String
        get() = when (kind) {
            PipeKind.ON_OFF -> "val $setting: Boolean = false,"
            PipeKind.ONE_OF -> "val $setting: $enumName = $enumName.${values.first()},"
            PipeKind.SEVERAL -> "val $setting: Set<$enumName> = emptySet(),"
            PipeKind.VALUE -> "val $setting: $type? = null,"
            PipeKind.NONE -> ""
        }
}

/** :core:platform:base's package folder (src/main/java/<app>/base), the app's namespace, or null without the module. */
internal fun baseCode(p: Project): Pair<File, String>? {
    val path = ModuleKind.BASE.pathIn(p) ?: return null
    val module = p.modules.firstOrNull { it.name == path } ?: return null
    val ns = appNamespace(p)
    return File(module.dir, "src/main/java/${ns.replace('.', '/')}/base") to ns
}

/** :core:platform:pipeline's package folder (src/main/java/<app>/pipeline), the app's namespace, or null without it. */
internal fun pipelineCode(p: Project): Pair<File, String>? {
    val path = ModuleKind.PIPELINE.pathIn(p) ?: return null
    val module = p.modules.firstOrNull { it.name == path } ?: return null
    val ns = appNamespace(p)
    return File(module.dir, "src/main/java/${ns.replace('.', '/')}/pipeline") to ns
}

/** What today's base code needs and a build file from before 0.24.2 / 0.25.0 lacks: anim, `by viewModels`, SavedStateHandle. */
private fun upgradeBaseBuild(p: Project, latest: (String) -> String?): List<String> {
    val base = ModuleKind.BASE.pathIn(p)?.let { path -> p.modules.firstOrNull { it.name == path } } ?: return emptyList()
    val build = base.buildFile ?: return emptyList()
    val out = mutableListOf<String>()
    useCore(p, base.name, ModuleKind.ANIM, api = true)?.let { out += "$it: api ${ModuleKind.ANIM.pathIn(p)}" }
    val tomlFile = File(p.root, "gradle/libs.versions.toml").takeIf { it.isFile }
    val toml = tomlFile?.readText()
    val old = build.readText()
    val (text, catalog) = addLibraries(old, toml, build.name.endsWith(".kts"), BASE_LIBS, latest, config = "api")
    if (text != old) { build.writeText(text); out += "${p.rel(build)}: the ViewModel libraries screenViewModel uses" }
    if (tomlFile != null && catalog != null && catalog != toml) tomlFile.writeText(catalog)
    return out
}

private val BASE_LIBS = listOf(
    "androidx.lifecycle:lifecycle-viewmodel-savedstate" to "androidx-lifecycle-viewmodel-savedstate",
    "androidx.activity:activity-ktx" to "androidx-activity-ktx",
)

/**
 * Brings an app up to today's Screen Pipeline before make:pipe / make:screen use it: base's engine refreshed, and
 * :core:platform:pipeline written (with bootstrap's `api` line) when the app is from before it. What changed.
 */
internal fun ensurePipelineModule(p: Project, latest: (String) -> String? = ::fetchLatestVersion): List<String> {
    if (!ModuleKind.BASE.existsIn(p)) return emptyList()
    val out = refreshCoreCode(p, ModuleKind.BASE).map { (f, what) -> "$f: $what" }.toMutableList()
    out += upgradeBaseBuild(p, latest)
    if (ModuleKind.PIPELINE.existsIn(p)) return out
    out += ensureCoreModule(p, ModuleKind.PIPELINE, latest).map { "$it: added" }
    val q = Project.find(p.root) ?: p
    val bootstrap = ModuleKind.BOOTSTRAP.pathIn(q)?.let { path -> q.modules.firstOrNull { it.name == path } }
    val build = bootstrap?.buildFile ?: return out
    val text = build.readText()
    val module = ModuleKind.PIPELINE.defaultPath
    if (!Regex("""project\(\s*["']${Regex.escape(module)}["']\s*\)""").containsMatchIn(text)) {
        val kts = build.name.endsWith(".kts")
        build.writeText(addDependencyLine(text, "api(project(${if (kts) "\"$module\"" else "'$module'"}))"))
        out += "${q.rel(build)}: api $module"
    }
    return out
}

/** A pipe's name: like a feature's, without the length rule (a pipe has no events). "Pipe" at the end is dropped. */
internal fun pipeName(input: String): FeatureName {
    val words = input.trim().replace(Regex("""(?<=[a-z0-9])(?=[A-Z])"""), " ").split(Regex("""[\s_\-.]+""")).filter { it.isNotEmpty() }
        .map { it.lowercase() }.toMutableList()
    if (words.size > 1 && words.last() == "pipe") words.removeAt(words.size - 1)
    if (words.isEmpty()) throw CliError("Give the pipe a name, like back press or pip.")
    words.firstOrNull { !Regex("""[a-z0-9]+""").matches(it) }?.let { throw CliError("\"$input\": letters and digits only (got \"$it\").") }
    if (!words.first().first().isLetter()) throw CliError("\"$input\" must start with a letter.")
    if (words.size == 1 && words[0] == "pipes") throw CliError("\"pipes\" is ScreenConfig's own list: pick another name.")
    val pascal = words.joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
    val snake = words.joinToString("_")
    return FeatureName(kebab = words.joinToString("-"), pkg = words.joinToString(""), pascal = pascal, snake = snake,
        camel = pascal.replaceFirstChar { it.lowercase() }, route = snake.uppercase(), title = words.joinToString(" ").replaceFirstChar { it.uppercase() })
}

/** A value name in UPPER_SNAKE: "double tap exit" → DOUBLE_TAP_EXIT. */
internal fun enumValue(raw: String): String {
    val v = raw.trim().replace(Regex("""(?<=[a-z0-9])(?=[A-Z])"""), "_").replace(Regex("""[\s\-.]+"""), "_").uppercase()
    if (!Regex("""[A-Z][A-Z0-9_]*""").matches(v)) throw CliError("\"$raw\" isn't a value name: letters, digits and _ , starting with a letter.")
    return v
}

/** Names an Activity already has: a verb named like one would call the Activity's own instead. */
private val ACTIVITY_NAMES = setOf(
    "finish", "recreate", "close", "show", "hide", "open", "start", "stop", "pause", "resume", "create", "destroy",
    "restart", "back", "title", "intent", "window", "theme", "lock", "block",
)

/** The verb a value becomes in a pipe: CONFIRM_EXIT → confirmExit; a name the Activity has gets "Screen" after it. */
internal fun pipeVerb(raw: String): String {
    val words = raw.lowercase().split('_', ' ', '-').filter { it.isNotEmpty() }
    val verb = words.first() + words.drop(1).joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
    return if (verb in ACTIVITY_NAMES) "${verb}Screen" else verb
}

/**
 * The pipe's file, written to read aloud: `handle` says what, a line per case, and a private verb holds the how.
 * When it runs is its line in pipeline/pipeline.kt.
 *
 *     object PipPipe : ScreenPipe {
 *
 *         override fun handle(screen: BaseActivity, config: ScreenConfig) {
 *             if (config.pip) pip(screen)
 *         }
 *     }
 */
internal fun pipeFile(s: PipeSpec, ns: String): String {
    val nl = "\n"
    val imports = sortedSetOf("$ns.base.BaseActivity", "$ns.base.ScreenConfig", "$ns.base.screen.ScreenPipe")
    if (s.kind == PipeKind.ONE_OF || s.kind == PipeKind.SEVERAL) imports += "$ns.base.${s.enumName}"
    val todo = "TODO(artisan)"
    // what the pipe says, and the verbs it calls (name to what it does)
    val (lines, verbs) = when (s.kind) {
        PipeKind.ON_OFF -> {
            val verb = pipeVerb(s.name.snake)
            listOf("if (config.${s.setting}) $verb(screen)") to listOf(verb to s.doc)
        }
        PipeKind.ONE_OF -> {
            val rest = s.values.drop(1).map { it to pipeVerb(it) }
            (listOf("when (config.${s.setting}) {", "    ${s.enumName}.${s.values.first()} -> Unit // the default: nothing changes") +
                rest.map { (v, verb) -> "    ${s.enumName}.$v -> $verb(screen)" } + "}") to
                rest.map { (v, verb) -> verb to "what $v does" }
        }
        PipeKind.SEVERAL -> {
            s.values.map { v -> "if (${s.enumName}.$v in config.${s.setting}) ${pipeVerb(v)}(screen)" } to
                s.values.map { v -> pipeVerb(v) to "what $v does" }
        }
        PipeKind.VALUE -> {
            val verb = pipeVerb(s.name.snake)
            listOf("config.${s.setting}?.let { $verb(screen, it) } // null: off") to listOf(verb to s.doc)
        }
        PipeKind.NONE -> listOf("// $todo: ${s.doc}") to emptyList()
    }
    val body = lines.joinToString(nl) { "        $it" }
    val param = if (s.kind == PipeKind.VALUE) ", ${s.setting}: ${s.type}" else ""
    val helpers = verbs.joinToString("") { (verb, what) ->
        "$nl/** ${what.replaceFirstChar { it.uppercase() }}. $todo: how. */$nl" +
            "private fun $verb(screen: BaseActivity$param) {$nl}$nl"
    }
    val reads = when (s.kind) {
        PipeKind.NONE -> "A screen opts in: `override val screenConfig get() = super.screenConfig.copy(pipes = pipeline { ${s.runsLine} })`."
        else -> "Set by ScreenConfig.${s.setting} (artisan make:pipe ${s.name.kebab}); runs as pipeline.kt says."
    }
    return "package $ns.pipeline.pipes$nl$nl" + imports.joinToString(nl) { "import $it" } + nl + nl +
        "/**$nl * ${s.doc.replaceFirstChar { it.uppercase() }}.$nl * $reads$nl */$nl" +
        "object ${s.pipe} : ScreenPipe {$nl$nl" +
        "    override fun handle(screen: BaseActivity, config: ScreenConfig) {$nl$body$nl    }$nl}$nl$helpers"
}

/** A timetable line: `KeepScreenOnPipe runs onCreate // why`. */
private val RUNS_LINE = Regex("""(?m)^([ \t]*)(\w+)[ \t]+runs[ \t]+(\w+(?:[ \t]+and[ \t]+\w+)*)(?:[ \t]+(//[^\r\n]*?))?[ \t]*$""")

/** "onResume   and onTouch" → "onResume and onTouch". */
private fun moments(raw: String) = raw.trim().split(Regex("""\s+and\s+""")).joinToString(" and ")

/** The timetable with [s]'s line and import. Null without the marker; unchanged when the pipe has a line. */
internal fun addPipeLine(kt: String, s: PipeSpec, ns: String): String? {
    if (Regex("""(?m)^[ \t]*${s.pipe}[ \t]+runs\b""").containsMatchIn(kt)) return kt
    val withLine = insertBeforeMarker(kt, PIPE_MARKER, s.runsLine) ?: return null
    return addImport(withLine, "$ns.pipeline.pipes.${s.pipe}")
}

/** The timetable without [pipe]'s line and import. */
internal fun removePipeLine(kt: String, pipe: String, ns: String): String {
    var t = removeLinesWith(kt, Regex("""^[ \t]*$pipe[ \t]+runs\b"""))
    t = removeLinesWith(t, Regex("""import[ \t]+${Regex.escape("$ns.pipeline.pipes.$pipe")}(?![\w.])"""))
    return t
}

/** When each pipe runs, from the timetable: pipe → "onResume and onTouch", in the order written. */
internal fun pipeMoments(kt: String): Map<String, String> =
    RUNS_LINE.findAll(kt).associate { it.groupValues[2] to moments(it.groupValues[3]) }

/** ScreenConfig.kt with the setting (and its enum) of [s]. Null when a marker is missing. */
internal fun addPipeSetting(config: String, s: PipeSpec): String? {
    if (s.kind == PipeKind.NONE) return config
    var out = insertBeforeMarker(config, PIPE_SETTING_MARKER, s.fieldDecl) ?: return null
    if (s.kind == PipeKind.ONE_OF || s.kind == PipeKind.SEVERAL) {
        out = insertBeforeMarker(out, PIPE_TYPE_MARKER, "enum class ${s.enumName} { ${s.values.joinToString(", ")} }") ?: return null
    }
    return out
}

/** make:pipe's plan: the pipe file, ScreenConfig's setting and the timetable line. */
internal fun planPipe(p: Project, s: PipeSpec): GenPlan {
    val (code, ns) = baseCode(p) ?: throw CliError("No :core:platform:base here: make:pipe needs an app from artisan make:app.")
    val (pipes, _) = pipelineCode(p) ?: throw CliError("No :core:platform:pipeline here: run artisan make:pipe again (it adds the module first).")
    val plan = GenPlan(p)
    val pipeline = File(pipes, "pipeline.kt")
    val config = File(code, "ScreenConfig.kt")
    if (!pipeline.isFile) throw CliError("No pipeline.kt in ${p.rel(pipes)}: it holds the timetable (see the template).")
    val pipeFile = File(pipes, "pipes/${s.pipe}.kt")
    if (pipeFile.exists()) throw CliError("${p.rel(pipeFile)} is already here.")
    val configText = plan.text(p.rel(config)) ?: throw CliError("No ScreenConfig.kt in the base module.")
    if (s.kind != PipeKind.NONE && Regex("""\bval\s+${s.setting}\s*:""").containsMatchIn(configText)) throw CliError("ScreenConfig already has a setting named ${s.setting}.")
    if ((s.kind == PipeKind.ONE_OF || s.kind == PipeKind.SEVERAL) && Regex("""\b(enum\s+)?class\s+${s.enumName}\b""").containsMatchIn(configText)) throw CliError("ScreenConfig.kt already has a type named ${s.enumName}.")
    plan.put(p.rel(pipeFile), pipeFile(s, ns))
    if (s.kind != PipeKind.NONE) {
        val newConfig = addPipeSetting(configText, s) ?: throw CliError("No \"$PIPE_SETTING_MARKER\" / \"$PIPE_TYPE_MARKER\" line in ${p.rel(config)}: add them (see the template), then run again.")
        plan.put(p.rel(config), newConfig)
        val timetable = addPipeLine(plan.text(p.rel(pipeline))!!, s, ns)
            ?: throw CliError("No \"$PIPE_MARKER\" line in ${p.rel(pipeline)}: add it inside pipeline { }, then run again.")
        plan.put(p.rel(pipeline), timetable)
    }
    return plan
}

// ---------- list:pipes ----------

/** One row of list:pipes. */
@Serializable
internal data class PipeInfo(val name: String, val runs: String, val settings: List<String>, val inPipeline: Boolean, val usedBy: List<String>)

/** The settings and pipes each screen sets in `screenConfig.copy(...)`: screen name → names. */
internal fun screenOverrides(kt: String): Set<String> {
    val out = mutableSetOf<String>()
    var at = kt.indexOf("screenConfig.copy(")
    while (at >= 0) {
        var i = at + "screenConfig.copy(".length
        var depth = 1
        val start = i
        while (i < kt.length && depth > 0) {
            when (kt[i]) { '(' -> depth++; ')' -> depth-- }
            i++
        }
        val args = kt.substring(start, (i - 1).coerceAtLeast(start))
        Regex("""\b(\w+)\s*=(?!=)""").findAll(args).forEach { out += it.groupValues[1] }
        Regex("""\b(\w+Pipe)\b""").findAll(args).forEach { out += it.groupValues[1] }
        at = kt.indexOf("screenConfig.copy(", i)
    }
    return out
}

/** Every pipe in the pipeline module: from pipes/, in the timetable's order first. */
internal fun pipeInfos(p: Project): List<PipeInfo> {
    val (code, _) = pipelineCode(p) ?: return emptyList()
    val timetable = pipeMoments(File(code, "pipeline.kt").takeIf { it.isFile }?.readText().orEmpty())
    val order = timetable.keys.toList()
    val files = File(code, "pipes").listFiles().orEmpty().filter { it.extension == "kt" }.associateBy { it.nameWithoutExtension }
    val screens = p.root.walkTopDown().onEnter { it.name !in setOf("build", ".gradle", ".git", ".idea", "node_modules") }
        .filter { it.isFile && it.extension == "kt" && it.name.endsWith("Activity.kt") && it.name != "BaseActivity.kt" }
        .associate { it.nameWithoutExtension to screenOverrides(it.readText()) }
    val names = order.filter { it in files } + files.keys.filter { it !in order }.sorted()
    return names.map { name ->
        val text = files.getValue(name).readText()
        // what the code reads, else what its KDoc names (a pipe that calls a helper: "(ScreenConfig.systemBars, barIcons)")
        val settings = Regex("""\bconfig\.(\w+)""").findAll(text).map { it.groupValues[1] }.distinct().toList().ifEmpty {
            Regex("""ScreenConfig\.(\w+)((?:,\s*\w+)*)""").find(text)?.let { m -> listOf(m.groupValues[1]) + m.groupValues[2].split(',').map { it.trim() }.filter { it.isNotEmpty() } }.orEmpty()
        }
        val usedBy = screens.filter { (_, set) -> name in set || settings.any { it in set } }.keys.sorted()
        PipeInfo(name, timetable[name].orEmpty(), settings, name in order, usedBy)
    }
}

// ---------- purge pipe ----------

/** What `purge pipe <name>` removes: the pipe file, and the new text of pipeline.kt / ScreenConfig.kt. */
internal fun planPipePurge(p: Project, raw: String): FeaturePurge {
    val (code, ns) = baseCode(p) ?: throw CliError("No :core:platform:base here.")
    val (pipes, _) = pipelineCode(p) ?: throw CliError("No :core:platform:pipeline here.")
    val n = pipeName(raw)
    val pipe = "${n.pascal}Pipe"
    val file = File(pipes, "pipes/$pipe.kt").takeIf { it.isFile } ?: throw CliError("No ${p.rel(pipes)}/pipes/$pipe.kt here (artisan list:pipes shows them).")
    val change = linkedMapOf<File, String>()
    File(pipes, "pipeline.kt").takeIf { it.isFile }?.let { f ->
        val t = removePipeLine(f.readText(), pipe, ns)
        if (t != f.readText()) change[f] = t
    }
    File(code, "ScreenConfig.kt").takeIf { it.isFile }?.let { f ->
        // the setting make:pipe wrote: its field, and its one-line enum
        val text = f.readText()
        var t = removeLinesWith(text, Regex("""^[ \t]+val[ \t]+${n.camel}[ \t]*:"""))
        t = removeLinesWith(t, Regex("""^enum[ \t]+class[ \t]+${n.pascal}[ \t]*\{[^\r\n]*\}[ \t]*$"""))
        if (t != text) change[f] = t
    }
    return FeaturePurge(listOf(file), change)
}

// ---------- the commands ----------

private fun askPipeSpec(ctx: Ctx): PipeSpec {
    val raw = ctx.args.joinToString(" ").takeIf { it.isNotBlank() }
        ?: if (Ui.canAsk) Ui.ask("Pipe name (e.g. back press, pip, privacy)") else throw CliError("Give the pipe a name: artisan make:pipe back-press")
    val name = pipeName(raw)
    val doc = ctx.option("--doc") ?: if (Ui.canAsk) Ui.ask("What does it do? (one line)", "what ${name.title.lowercase()} does").trim() else "what ${name.title.lowercase()} does"
    val kind = ctx.option("--kind")?.let { k -> PipeKind.entries.firstOrNull { it.key == k || it.name.equals(k, true) } ?: throw CliError("--kind is one of ${PipeKind.entries.joinToString { it.key }}.") }
        ?: if (Ui.canAsk) PipeKind.entries[Ui.pick("A ScreenConfig setting for ${name.title.lowercase()}?", PipeKind.entries.map { it.label to it.what })]
        else PipeKind.ON_OFF
    val values = if (kind == PipeKind.ONE_OF || kind == PipeKind.SEVERAL) {
        val text = ctx.option("--values") ?: if (Ui.canAsk) Ui.ask(if (kind == PipeKind.ONE_OF) "Values, comma separated (the first is the default, e.g. DEFAULT, BLOCK)" else "Values, comma separated (e.g. NO_SCREENSHOTS, HIDE_OVERLAYS)")
        else throw CliError("Give the values: --values DEFAULT,BLOCK")
        text.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map(::enumValue).distinct()
            .also { if (it.isEmpty() || (kind == PipeKind.ONE_OF && it.size < 2)) throw CliError(if (kind == PipeKind.ONE_OF) "One of needs two values or more (the first is the default)." else "Give at least one value.") }
    } else emptyList()
    val type = if (kind == PipeKind.VALUE) {
        val types = listOf("Long", "Int", "Float", "String")
        ctx.option("--type")?.replaceFirstChar { it.uppercase() }?.also { if (it !in types) throw CliError("--type is one of ${types.joinToString()}.") }
            ?: if (Ui.canAsk) types[Ui.pick("Its type (null = off)", listOf("Long" to "millis, sizes", "Int" to "counts, dp", "Float" to "a ratio, a scale", "String" to "a text, a tag"))] else "Long"
    } else "Long"
    val moments = ctx.option("--when")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()
        ?.onEach { w -> if (PIPE_MOMENTS.none { it.first == w }) throw CliError("--when is one or more of ${PIPE_MOMENTS.joinToString { it.first }}.") }
        ?.sortedBy { w -> PIPE_MOMENTS.indexOfFirst { it.first == w } }
        ?: if (Ui.canAsk) listOf(PIPE_MOMENTS[Ui.pick("When does it run?", PIPE_MOMENTS)].first) else listOf("onCreate")
    return PipeSpec(name, doc, kind, moments, values, type)
}

internal fun registerPipes() {
    Registry.add(
        "make:pipe", "make:pipe [name] [--kind on-off|one-of|several|value|none] [--values A,B] [--type Long] [--when onCreate] [--doc text]",
        "A screen behaviour: a ScreenConfig setting, its pipe in the pipeline module, and its line in pipeline.kt",
    ) { ctx ->
        val p = ctx.project
        // an app from before the pipeline module gets it first, like make:screen does
        ensurePipelineModule(p).forEach { Ui.say("  $it (the Screen Pipeline today's code uses)", Tone.OK) }
        val s = askPipeSpec(ctx)
        val plan = planPipe(Project.find(p.root) ?: p, s)
        plan.apply()
        Ui.table(
            "artisan make:pipe ${s.name.kebab}", listOf("File", "Action"),
            plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
                plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
        )
        val use = when (s.kind) {
            PipeKind.ON_OFF -> "copy(${s.setting} = true)"
            PipeKind.ONE_OF -> "copy(${s.setting} = ${s.enumName}.${s.values.getOrElse(1) { s.values.first() }})"
            PipeKind.SEVERAL -> "copy(${s.setting} = setOf(${s.enumName}.${s.values.first()}))"
            PipeKind.VALUE -> "copy(${s.setting} = ${if (s.type == "String") "\"...\"" else if (s.type == "Float") "1f" else "1"})"
            PipeKind.NONE -> "copy(pipes = pipeline { ${s.runsLine} })"
        }
        val runs = if (s.kind == PipeKind.NONE) "a screen's own" else "in pipeline.kt: ${s.runsLine}"
        Ui.say("${s.pipe}, $runs. Fill in what it does, in its handle(): pipeline/pipes/${s.pipe}.kt.", Tone.OK)
        Ui.say("A screen uses it: override val screenConfig get() = super.screenConfig.$use", Tone.OK)
        suggestPrompt("\"finish the screen pipe ${s.pipe}: what it should do\"")
    }

    Registry.add("list:pipes", "list:pipes", "Every screen pipe: when it runs, the ScreenConfig setting it reads, the screens that set it") { ctx ->
        val p = ctx.project
        if (baseCode(p) == null) throw CliError("No :core:platform:base here: the Screen Pipeline comes with artisan make:app.")
        if (pipelineCode(p) == null) throw CliError("No :core:platform:pipeline here: artisan make:pipe or make:screen adds it.")
        val infos = pipeInfos(p)
        Ui.table(
            "Screen pipes", listOf("Pipe", "Runs", "Setting", "Used by"),
            infos.map { i ->
                Row(
                    listOf(i.name, i.runs.ifEmpty { "a screen's own" }, if (i.inPipeline) i.settings.joinToString(", ") else "(opt-in)", i.usedBy.joinToString(", ").ifEmpty { "-" }),
                    colors = listOf(Tone.OK, null, null, if (i.usedBy.isEmpty()) Tone.DIM else null),
                )
            },
            empty = "No pipes: this app is from before the Screen Pipeline (artisan make:screen brings it in).",
        )
        val unused = infos.count { it.usedBy.isEmpty() }
        Ui.say("${infos.size} pipes, $unused set by no screen (a default still applies to every screen). A new one: artisan make:pipe <name>", Tone.DIM)
    }
}

/** `purge pipe [name]`: asks the name from the pipes when not given. */
internal fun purgePipe(ctx: Ctx) {
    val p = ctx.project
    val raw = ctx.args.drop(1).joinToString(" ").takeIf { it.isNotBlank() } ?: run {
        val pipes = pipeInfos(p)
        if (pipes.isEmpty() || !Ui.canAsk) throw CliError("Which pipe? artisan purge pipe <name>")
        pipes[Ui.pick("artisan purge pipe: which one", pipes.map { it.name to it.settings.joinToString(", ") })].name
    }
    val plan = planPipePurge(p, raw)
    Ui.table(
        "artisan purge pipe", listOf("File", "Action"),
        plan.delete.map { Row(listOf(p.rel(it), "delete"), colors = listOf(null, Tone.BAD)) } +
            plan.change.keys.map { Row(listOf(p.rel(it), "edit"), colors = listOf(null, Tone.WARN)) },
    )
    if (ctx.has("--dry-run")) return
    if (!Ui.confirm("Remove it?")) return
    plan.delete.forEach { it.deleteRecursively() }
    plan.change.forEach { (f, t) -> f.writeText(t) }
    Ui.say("Removed. A screen that still sets it in screenConfig.copy(...) won't compile: take that out too.", Tone.OK)
}
