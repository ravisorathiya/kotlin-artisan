package io.github.ravisorathiya.artisan.commands

import com.github.ajalt.mordant.rendering.AnsiLevel
import com.github.ajalt.mordant.rendering.TextColors.black
import com.github.ajalt.mordant.rendering.TextColors.cyan
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import java.io.File
import java.io.RandomAccessFile
import kotlin.concurrent.thread

/*
 * artisan test, live: templates/testing/live.gradle writes a line when a test starts and ends, [LiveTests] keeps the cards, and
 * [LiveScreen] redraws the card that runs. A finished card is printed once and stays in the scrollback.
 */

private val RUNS_BADGE = black on cyan

/** What runs now. Modules run side by side, so events of many cards come mixed: one card shows at a time, the others wait. */
internal class LiveTests(chosen: List<TestClass>, private val filter: String? = null, private val compact: Boolean = false) {
    private class Card(val place: Place, val classes: Set<String>) {
        val tests = linkedMapOf<Pair<String, String>, TestResult?>()
        val ended = mutableSetOf<String>()
        val done get() = ended.containsAll(classes)
    }

    private val known = chosen.associateBy { it.module to it.fqn }
    private val cards = chosen.groupBy { it.place }.mapValues { (place, l) -> Card(place, l.map { it.module + it.fqn }.toSet()) }
    private val waiting = mutableListOf<Card>()
    private var current: Card? = null
    private var group: String? = null
    private var ran = 0
    private var failed = 0
    private val total = chosen.sumOf { c -> c.tests.count { matches(it.name) } }

    /** The cards already printed: the summary at the end leaves them out. */
    val shown = mutableSetOf<Place>()

    /** What Gradle does before the first test. */
    var doing = ""

    private fun matches(name: String) = filter == null || name.contains(filter, ignoreCase = true)

    /** One line of the events file. Returns the lines of the cards it finished. */
    fun event(line: String): List<Line> {
        val bits = line.split('\t')
        if (bits.size < 3) return emptyList()
        val c = known[bits[1] to bits[2]] ?: return emptyList()
        val card = cards.getValue(c.place)
        if (bits[0] == "class") card.ended += c.module + c.fqn
        else {
            val name = testName(bits.getOrNull(3) ?: return emptyList())
            if (!matches(name)) return emptyList()
            val key = c.fqn to name
            val source = c.tests.firstOrNull { it.name == name }
            if (bits[0] == "start") card.tests.putIfAbsent(key, null)
            else {
                val outcome = when (bits.getOrNull(4)) { "FAILURE" -> Outcome.FAILED; "SKIPPED" -> Outcome.TODO; else -> Outcome.PASSED }
                val before = card.tests[key]
                if (before == null) ran++
                if (outcome == Outcome.FAILED && before?.outcome != Outcome.FAILED) failed++
                // a test that runs once per value failed when one of them did
                if (before?.outcome != Outcome.FAILED) card.tests[key] = TestResult(c.module, c.fqn, name, outcome, seconds = (bits.getOrNull(5)?.toLongOrNull() ?: 0) / 1000.0, cases = source?.cases.orEmpty())
            }
            if (card !== current && card !in waiting && card.place !in shown) waiting += card
        }
        return advance()
    }

    private fun advance(): List<Line> {
        val out = mutableListOf<Line>()
        while (true) {
            val card = current ?: (waiting.firstOrNull { it.place.group == group } ?: waiting.firstOrNull())?.also { waiting -= it; current = it } ?: return out
            if (!card.done) return out
            current = null
            if (compact) continue
            out += heading(card)
            out += cardLines(card.place, card.tests.values.filterNotNull())
            group = card.place.group
            shown += card.place
        }
    }

    private fun heading(card: Card): List<Line> = if (card.place.group == group) emptyList() else listOf(listOf(Bit(" " + card.place.group.uppercase(), Tone.STRONG)), emptyList())

    /** The part that is redrawn, at most [height] lines: the card that runs, and how far the run is. */
    fun frame(tick: Int, seconds: Long, height: Int): List<Line> {
        val spin = SPIN[tick % SPIN.length].toString()
        val card = current
        val rows = mutableListOf<Line>()
        val top = mutableListOf<Line>()
        if (card != null) {
            if (!compact) top += heading(card)
            top += listOf(Bit("  "), Bit(" RUNS ", RUNS_BADGE), Bit("  " + title(card.place), Tone.STRONG), Bit("   " + card.place.layer, Tone.DIM))
            card.tests.forEach { (key, t) -> if (t != null) { if (!compact) rows += named(t) } else rows += listOf(Bit("  $spin ", Tone.INFO), Bit(sentence(key.second))) }
        }
        val foot = mutableListOf<Line>(emptyList())
        foot += if (card == null) listOf(Bit("  $spin ", Tone.INFO), Bit(if (ran == 0) "Building the code" else "Building the next module"), Bit(if (doing.isEmpty()) "" else "   $doing", Tone.DIM), Bit("   ${clock(seconds)}", Tone.DIM))
        else listOfNotNull(Bit("  "), bar(true), bar(false), Bit("  $ran of $total"), failed.takeIf { it > 0 }?.let { Bit("   $it failed", Tone.BAD) }, Bit("   ${clock(seconds)}", Tone.DIM))
        // a card taller than the window: its last tests, the one that runs is among them
        return top + rows.takeLast((height - top.size - foot.size).coerceAtLeast(1)) + foot
    }

    private fun bar(full: Boolean): Bit {
        val n = if (total == 0) 0 else (ran * BAR / total).coerceAtMost(BAR)
        return if (full) Bit((if (Ui.unicode) "━" else "#").repeat(n), if (failed > 0) Tone.BAD else Tone.OK) else Bit((if (Ui.unicode) "━" else ".").repeat(BAR - n), Tone.DIM)
    }

    private companion object {
        const val BAR = 24
        val SPIN = if (Ui.unicode) "⠋⠙⠹⠸⠼⠴⠦⠧⠇⠏" else "|/-\\"
    }
}

/** Cut to [width], so a line of the live part never wraps and the redraw finds its first line again. */
internal fun clip(line: Line, width: Int): Line {
    var left = width
    return line.mapNotNull { b -> if (left <= 0) null else Bit(b.text.take(left), b.style).also { left -= it.text.length } }
}

/** Draws [tests] while [events] grows. */
internal class LiveScreen(private val tests: LiveTests, private val events: File) : AutoCloseable {
    private val t0 = System.currentTimeMillis()
    private var drawn = 0
    private var read = 0L
    @Volatile private var open = true
    private val t = Ui.terminal
    private val drawer = thread(isDaemon = true, name = "live tests") {
        var tick = 0
        while (open) {
            runCatching { draw(tick++) }
            Thread.sleep(FRAME)
        }
    }

    private fun newLines(): List<String> {
        if (!events.isFile || events.length() <= read) return emptyList()
        val bytes = RandomAccessFile(events, "r").use { f -> f.seek(read); ByteArray((f.length() - read).toInt()).also { f.readFully(it) } }
        // only whole lines: half a line can be half a letter
        val end = bytes.lastIndexOf('\n'.code.toByte()) + 1
        read += end
        return String(bytes, 0, end, Charsets.UTF_8).lines().filter { it.isNotEmpty() }
    }

    private fun text(line: Line) = line.joinToString("") { b -> if (b.text.isEmpty()) "" else b.style?.invoke(b.text) ?: b.text }

    private fun draw(tick: Int, last: Boolean = false) {
        val done = newLines().flatMap { tests.event(it) }
        val size = t.updateSize()
        val frame = if (last) emptyList() else tests.frame(tick, (System.currentTimeMillis() - t0) / 1000, size.height - 2).map { clip(it, size.width - 1) }
        // one write: a frame never shows half drawn
        val up = if (drawn > 0) "\u001b[${drawn}A\r\u001b[J" else ""
        t.rawPrint(up + (done + frame).joinToString("") { t.render(text(it)) + "\n" })
        System.out.flush()
        drawn = frame.size
    }

    /** Prints what is left and takes the live part away. */
    override fun close() {
        open = false
        drawer.join()
        runCatching { draw(0, last = true) }
        t.cursor.show()
    }

    init { t.cursor.hide(showOnExit = true) }

    companion object {
        private const val FRAME = 80L

        val possible: Boolean get() = Ui.interactive && !Ui.plain && runCatching { Ui.terminal.terminalInfo.ansiLevel != AnsiLevel.NONE }.getOrDefault(false)
    }
}
