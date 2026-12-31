package io.github.ravisorathiya.artisan.core

import com.github.ajalt.mordant.rendering.TextColors.brightWhite
import com.github.ajalt.mordant.rendering.TextColors.cyan
import com.github.ajalt.mordant.rendering.TextColors.gray
import com.github.ajalt.mordant.rendering.TextColors.green
import com.github.ajalt.mordant.rendering.TextColors.red
import com.github.ajalt.mordant.rendering.TextColors.yellow
import com.github.ajalt.mordant.rendering.TextStyle
import com.github.ajalt.mordant.rendering.TextStyles.dim
import com.github.ajalt.mordant.terminal.Terminal
import java.io.File
import java.nio.charset.Charset

/** Thrown when the user presses Enter on a picker/question to back out. Printed as "Cancelled." */
object Cancelled : RuntimeException("Cancelled.") {
    private fun readResolve(): Any = Cancelled
}

/** An expected, user-facing failure: printed as `error: <message>` without a stack trace. */
class CliError(message: String) : RuntimeException(message)

/** Named colours, so command code reads like the PowerShell original: Tone.OK, Tone.WARN, ... */
object Tone {
    val OK: TextStyle = green
    val WARN: TextStyle = yellow
    val BAD: TextStyle = red
    val INFO: TextStyle = cyan
    val DIM: TextStyle = gray
    val STRONG: TextStyle = brightWhite
    val SOFT_WARN: TextStyle = yellow + dim
}

/** One table row. [color] styles the whole row; [colors] (per cell, null = default) wins over it. */
class Row(val cells: List<String>, val color: TextStyle? = null, val colors: List<TextStyle?> = emptyList()) {
    constructor(vararg cells: String) : this(cells.toList())
}

object Ui {
    val terminal = Terminal()

    /** Set by `-y` / `--yes`: confirmations answer themselves. */
    var assumeYes = false

    /**
     * Compact output: tables as tab-separated rows, no borders, no truncation. Cheap for AI agents and easy for
     * scripts (`cut -f2`). On by default when output isn't a terminal; `--plain` forces it, `--table` turns it off.
     */
    var plain = false

    /** Set by `--json`: tables and lines are collected here, and Main prints them as one document. */
    var json: JsonOut? = null

    fun say(text: String = "", style: TextStyle? = null) {
        json?.let { return it.note(text) }
        terminal.println(style?.invoke(text) ?: text)
    }

    fun head(text: String) {
        if (json != null) return
        terminal.println()
        terminal.println(cyan("== $text =="))
    }

    /**
     * Reads one line; end of input counts as empty (never null). Strips a byte-order mark, which Windows
     * PowerShell 5.1 puts in front of text piped into a program (`'2' | artisan open:firebase`).
     */
    fun readLine(prompt: String): String {
        if (json != null) throw CliError("--json can't ask: put the value on the command line. ($prompt)")
        space()
        terminal.print(if (prompt.endsWith("> ")) prompt else "$prompt: ")
        val raw = readlnOrNull() ?: return ""
        return raw.removePrefix("﻿").removePrefix("ï»¿").trimStart('�', '?').trim()
    }

    /** An empty line before a question, for a person at the keyboard. Scripts and agents get compact output. */
    private fun space() {
        if (canAsk) terminal.println()
    }

    /**
     * Free-text question; Enter keeps [default]. A person gets it with room around it: the question, a dim line with
     * [hint] and the default, then a `>` to type after. Scripts get it on one line.
     */
    fun ask(question: String, default: String = "", hint: String = ""): String {
        if (!canAsk) return readLine(question + if (default.isNotEmpty()) " [$default]" else "").ifEmpty { default }
        return readLine(questionText(question, default, hint)).ifEmpty { default }
    }

    /** Like [ask], without echo where the terminal allows it. */
    fun askSecret(question: String, hint: String = ""): String {
        val console = System.console() ?: return ask(question, hint = hint)
        space()
        terminal.print(if (canAsk) questionText(question, "", hint) else "$question: ")
        return console.readPassword()?.let { String(it) } ?: ""
    }

    /** What [ask] prints: the question, the dim line under it when there's something to say, and the `>`. */
    internal fun questionText(question: String, default: String, hint: String): String {
        val under = listOf(hint, if (default.isEmpty()) "" else "Enter = $default").filter { it.isNotEmpty() }.joinToString(". ")
        return listOfNotNull("  " + Tone.STRONG(question), under.ifEmpty { null }?.let { "  " + Tone.DIM(it) }, "  > ").joinToString("\n")
    }

    /**
     * [f]'s full path, as a clickable file:// link where the terminal supports links (Windows Terminal, iTerm2,
     * kitty, WezTerm, ...). Elsewhere, and in pipes, it's the plain full path.
     */
    fun fileLink(f: File, style: TextStyle? = Tone.INFO): String {
        val path = f.absoluteFile.normalize()
        val link = TextStyle(hyperlink = path.toPath().toUri().toString())
        return (style?.plus(link) ?: link).invoke(path.path)
    }

    /** `  label  D:\full\path` with the path clickable. */
    fun sayFile(label: String, f: File) = json?.note("$label ${f.absoluteFile.normalize().path}") ?: terminal.println("  " + label + "  " + fileLink(f))

    /**
     * After making [f]: `--open` shows it in the file manager. With [ask], a person at a terminal is asked first
     * (Enter = yes, `-y` = yes). Never opens anything for scripts or agents.
     */
    fun offerReveal(ctx: Ctx, f: File, ask: Boolean, what: String = "folder") {
        val open = ctx.has("--open") ||
            (ask && interactive && !plain && (assumeYes || (canAsk && readLine("Open the $what? [Y/n]").lowercase().let { it.isEmpty() || it == "y" || it == "yes" })))
        if (open) Proc.reveal(f)
    }

    /** A yes/no offer: `-y` = yes, Enter = yes for a person at the keyboard, no for scripts and agents. */
    fun offer(question: String): Boolean =
        assumeYes || (canAsk && readLine("$question [Y/n]").lowercase().let { it.isEmpty() || it == "y" || it == "yes" })

    /** Asks for the word "yes" unless `-y` was passed. */
    fun confirm(question: String): Boolean {
        if (assumeYes) return true
        return readLine("$question Type 'yes' to continue") == "yes"
    }

    /** Numbered picker of (option, description). Returns the chosen index. Enter cancels. */
    fun pick(title: String, items: List<Pair<String, String>>): Int {
        if (json != null) throw CliError("--json can't ask: $title? One of: ${items.joinToString(", ") { it.first }}")
        table(
            title, listOf("#", "Option", "What it does"),
            items.mapIndexed { i, (opt, desc) -> Row(listOf("${i + 1}", opt, desc), colors = listOf(cyan, green, null)) },
            right = setOf(0),
        )
        val answer = readLine("Pick a number (Enter = cancel)")
        if (answer.isEmpty()) throw Cancelled
        answer.toIntOrNull()?.let { if (it in 1..items.size) return it - 1 }
        items.indexOfFirst { it.first == answer }.let { if (it >= 0) return it }
        throw CliError("Pick 1-${items.size} (got '$answer').")
    }

    /** stdout is a real terminal (not a pipe/file). Works on every JDK, unlike System.console() on 22+. */
    val interactive: Boolean by lazy { runCatching { terminal.terminalInfo.outputInteractive }.getOrDefault(false) }

    /**
     * A person is at the keyboard: both ends are a terminal and compact output wasn't asked for. Extra prompts
     * (did-you-mean, the live palette) only show then, never for scripts or AI agents.
     */
    val canAsk: Boolean
        get() = interactive && !plain && !assumeYes && runCatching { terminal.terminalInfo.inputInteractive }.getOrDefault(false)

    /** Terminal width; 160 when output is piped/redirected (no real width to fit). */
    private fun width(): Int {
        System.getenv("COLUMNS")?.toIntOrNull()?.let { return it }
        if (!interactive) return 160
        return terminal.updateSize().width.takeIf { it >= 60 } ?: 160
    }

    /** The output encoding can show [chars]; otherwise they'd print as '?'. */
    private fun canShow(chars: String): Boolean {
        val enc = System.getProperty("stdout.encoding") ?: Charset.defaultCharset().name()
        return runCatching { Charset.forName(enc).newEncoder().canEncode(chars) }.getOrDefault(false)
    }

    /** Arrows and pointers for the palette (›▸↑↓…), or ASCII stand-ins. */
    val unicode: Boolean by lazy { canShow("›▸↑↓…·") }

    /** Box-drawing characters, or ASCII when the output encoding can't show them. */
    private val box: CharArray by lazy {
        val unicode = canShow("─│┌┼")
        //            H        V        TL       TM       TR       ML       MM       MR       BL       BM       BR
        if (unicode) charArrayOf('─', '│', '┌', '┬', '┐', '├', '┼', '┤', '└', '┴', '┘')
        else charArrayOf('-', '|', '+', '+', '+', '+', '+', '+', '+', '+', '+')
    }

    /**
     * Boxed table. [right] = column indexes to right-align. [flex] = the column that shrinks (cut with "...")
     * so the table fits the terminal; default: the last one. Prints [empty] (green) when there are no rows.
     */
    fun table(
        title: String?, headers: List<String>, rows: List<Row>, right: Set<Int> = emptySet(),
        empty: String = "(none)", flex: Int = headers.size - 1,
    ) {
        json?.let { return it.table(title, headers, rows) }
        if (plain) {
            // == Title ==, then TSV: header line + one line per row. Tabs/newlines inside cells become spaces.
            if (title != null) terminal.println("== $title ==")
            if (rows.isEmpty()) { terminal.println(empty); return }
            fun tsv(cells: List<String>) = cells.joinToString("\t") { it.replace(Regex("[\t\r\n]+"), " ") }
            terminal.println(tsv(headers))
            rows.forEach { terminal.println(tsv(List(headers.size) { c -> it.cells.getOrElse(c) { "" } })) }
            return
        }
        if (title != null) head(title)
        if (rows.isEmpty()) {
            say("  $empty", green)
            return
        }
        val n = headers.size
        val w = IntArray(n) { c -> maxOf(headers[c].length, rows.maxOf { it.cells.getOrElse(c) { "" }.length }) }
        val total = 3 + w.sum() + 3 * n
        val win = width() - 1
        if (total > win) w[flex] = maxOf(12, w[flex] - (total - win))

        val (h, v) = box[0] to box[1]
        fun edge(l: Char, m: Char, r: Char) = say("  $l" + w.joinToString("$m") { "$h".repeat(it + 2) } + r, gray)
        fun line(cells: List<String>, styleOf: (Int) -> TextStyle?) {
            val sb = StringBuilder("  " + gray("$v"))
            for (c in 0 until n) {
                var t = cells.getOrElse(c) { "" }
                if (t.length > w[c]) t = t.take(maxOf(1, w[c] - 3)) + "..."
                t = if (c in right) t.padStart(w[c]) else t.padEnd(w[c])
                val s = styleOf(c)
                sb.append(" ").append(s?.invoke(t) ?: t).append(" ").append(gray("$v"))
            }
            terminal.println(sb.toString())
        }
        edge(box[2], box[3], box[4])
        line(headers) { cyan }
        edge(box[5], box[6], box[7])
        rows.forEach { r -> line(r.cells) { c -> r.colors.getOrNull(c) ?: r.color } }
        edge(box[8], box[9], box[10])
    }
}
