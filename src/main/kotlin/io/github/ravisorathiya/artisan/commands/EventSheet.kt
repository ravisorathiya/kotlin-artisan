package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/*
 * event/event_sheet.xlsx: the event.md tables as a spreadsheet for product / QA / managers.
 * artisan owns the file: it's rebuilt from event.md by check:events, event:sheet and the
 * pre-commit hook, so it never drifts. A small OOXML writer, no dependency; the same event.md always gives the same
 * bytes, so git only sees a change when an event changed.
 */

internal const val EVENT_SHEET = "event_sheet.xlsx"

internal fun registerEventSheet() {
    Registry.add("event:sheet", "event:sheet", "Rebuild event/event_sheet.xlsx from event.md (No., Event Name, Description, one colour per screen)") { eventSheetCmd(it) }
}

internal class SheetRow(val screen: String, val name: String, val firedFrom: String, val whenText: String)
internal class SheetScreen(val name: String, val source: String, val rows: List<SheetRow>)

/** The screens of event.md with their source path (the `` `path` `` line under the heading) and rows split into cells. */
internal fun sheetScreens(doc: String): List<SheetScreen> {
    val parsed = parseEventDoc(doc)
    val sources = HashMap<String, String>()
    var screen: String? = null
    for (line in doc.lines()) {
        val heading = Regex("""^##\s+(.+?)\s*$""").find(line)
        if (heading != null) { screen = heading.groupValues[1]; continue }
        val path = Regex("""^`([^`]+\.(kt|java))`\s*$""").find(line) ?: continue
        screen?.let { sources.putIfAbsent(it, path.groupValues[1]) }
    }
    // a heading without event rows (the ScreenName placeholder, a prefix table) isn't a screen of the sheet
    return parsed.filter { it.key != "ScreenName" && it.value.isNotEmpty() }.map { (s, rows) ->
        SheetScreen(s, sources[s] ?: "", rows.map { (name, rest) ->
            val cells = rest.split(Regex("""(?<!\\)\|""")).map { it.trim().replace("\\|", "|") }
            if (cells.size >= 2) SheetRow(s, name, plain(cells[0]), plain(cells.drop(1).joinToString(" | ")))
            else SheetRow(s, name, "", plain(cells.firstOrNull() ?: ""))
        })
    }
}

/** Markdown cell -> plain text: no backticks, bold or links. */
private fun plain(s: String): String = s
    .replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
    .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
    .replace("`", "")
    .replace("<br>", "\n")
    .trim()

/** Each screen's colours, in turn: the band (white bold text on it), and the light tint of its event rows. */
internal val SHEET_PALETTE = listOf(
    "1F6FB5" to "EAF3FB", // blue
    "2E7D4F" to "EAF6EE", // green
    "6A45A8" to "F1ECF9", // purple
    "B8560F" to "FDF1E7", // orange
    "0F7480" to "E6F5F6", // teal
    "B0306A" to "FBEBF2", // pink
)

/** A row's height in points: 24 for one line, 18 more per line (about 88 characters a line in the Description column). */
internal fun sheetRowHeight(text: String): Double {
    val lines = text.split('\n').sumOf { maxOf(1, (it.length + 87) / 88) }
    return 24.0 + 18.0 * (lines - 1)
}

/**
 * The .xlsx bytes for [doc]: one Events tab, columns No., Event Name, Description (the When text of event.md).
 * Each screen is a coloured band across the three columns, then its events tinted in the same colour; the colours
 * take turns (SHEET_PALETTE). Lexend 13, header frozen, numbers run through the whole sheet.
 */
internal fun eventSheetBytes(doc: String, app: String): ByteArray {
    // styles, made as they're first used (the same event.md gives the same file): fonts 0 normal, 1 bold white, 2 grey
    val side = { tag: String, style: String?, rgb: String -> if (style == null) "<$tag/>" else """<$tag style="$style"><color rgb="FF$rgb"/></$tag>""" }
    val solid = { rgb: String -> """<fill><patternFill patternType="solid"><fgColor rgb="FF$rgb"/><bgColor indexed="64"/></patternFill></fill>""" }
    val fills = mutableListOf("""<fill><patternFill patternType="none"/></fill>""", """<fill><patternFill patternType="gray125"/></fill>""")
    val borders = mutableListOf("<border><left/><right/><top/><bottom/><diagonal/></border>")
    val xfs = mutableListOf("""<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""")
    fun <T> MutableList<T>.id(x: T) = indexOf(x).takeIf { it >= 0 } ?: run { add(x); size - 1 }
    /** A cell style: font, fill colour, its four sides (style to colour, null = none), alignment. */
    fun style(font: Int, fill: String, l: Pair<String, String>?, r: Pair<String, String>?, t: Pair<String, String>?, b: Pair<String, String>?, align: String): Int {
        val border = borders.id("<border>" + listOf("left" to l, "right" to r, "top" to t, "bottom" to b).joinToString("") { (tag, v) -> side(tag, v?.first, v?.second ?: "") } + "<diagonal/></border>")
        return xfs.id("""<xf numFmtId="0" fontId="$font" fillId="${fills.id(solid(fill))}" borderId="$border" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment $align/></xf>""")
    }
    val grid = "thin" to "D0D0D0"
    val head = style(1, "1F4E79", grid, grid, grid, grid, """vertical="center"""")
    val headNo = style(1, "1F4E79", grid, grid, grid, grid, """horizontal="center" vertical="center"""")

    val rows = mutableListOf(SheetLine(listOf("No.", "Event Name", "Description"), listOf(headNo, head, head), 28.0))
    val merges = mutableListOf<String>()
    var n = 0
    sheetScreens(doc).forEachIndexed { i, s ->
        // each screen is a box in its colour: a band with a dark frame, then its tinted rows framed in the band's colour
        val (strong, tint) = SHEET_PALETTE[i % SHEET_PALETTE.size]
        val dark = "medium" to "1F2933"
        val frame = "medium" to strong
        val line = "thin" to "A9B2BD"
        val bandAlign = """vertical="center" indent="1""""
        rows += SheetLine(
            listOf(s.name, "", ""),
            listOf(style(1, strong, dark, null, dark, dark, bandAlign), style(1, strong, null, null, dark, dark, bandAlign), style(1, strong, null, dark, dark, dark, bandAlign)),
            28.0,
        )
        merges += "A${rows.size}:C${rows.size}"
        s.rows.forEachIndexed { j, e ->
            val bottom = if (j == s.rows.lastIndex) frame else line
            val text = """vertical="top" wrapText="1""""
            rows += SheetLine(
                listOf((++n).toString(), e.name, e.whenText),
                listOf(
                    style(2, tint, frame, line, line, bottom, """horizontal="center" vertical="top""""),
                    style(0, tint, line, line, line, bottom, text),
                    style(0, tint, line, frame, line, bottom, text),
                ),
                sheetRowHeight(e.whenText),
            )
        }
    }
    val font = { extra: String -> """<font>$extra<sz val="13"/><name val="Lexend"/></font>""" }
    val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="3">${font("")}${font("""<b/><color rgb="FFFFFFFF"/>""")}${font("""<color rgb="FF6B7480"/>""")}</fonts><fills count="${fills.size}">${fills.joinToString("")}</fills><borders count="${borders.size}">${borders.joinToString("")}</borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="${xfs.size}">${xfs.joinToString("")}</cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""

    val files = linkedMapOf(
        "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/><Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/></Types>""",
        "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/></Relationships>""",
        "docProps/core.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>${xml("$app analytics events")}</dc:title><dc:creator>kotlin-artisan (generated from event.md, do not edit)</dc:creator></cp:coreProperties>""",
        "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Events" sheetId="1" r:id="rId1"/></sheets></workbook>""",
        "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""",
        "xl/styles.xml" to styles,
        "xl/worksheets/sheet1.xml" to sheetXml(rows, listOf(9.0, 46.0, 120.0), merges),
    )
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        for ((path, text) in files) {
            // fixed time: the same event.md gives the same bytes
            zip.putNextEntry(ZipEntry(path).apply { time = 315576000000L })
            zip.write(text.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }
    return out.toByteArray()
}

/** One sheet row: its cells, each cell's style, its height. */
internal class SheetLine(val cells: List<String>, val styles: List<Int>, val height: Double)

/** The rows as worksheet XML. */
private fun sheetXml(rows: List<SheetLine>, widths: List<Double>, merges: List<String>): String {
    val cols = widths.mapIndexed { i, w -> """<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""" }.joinToString("")
    val data = rows.mapIndexed { r, line ->
        val cells = line.cells.mapIndexed { c, v ->
            val ref = "${'A' + c}${r + 1}"
            val style = line.styles[c]
            if (v.isEmpty()) """<c r="$ref" s="$style"/>"""
            else """<c r="$ref" s="$style" t="inlineStr"><is><t xml:space="preserve">${xml(v)}</t></is></c>"""
        }.joinToString("")
        """<row r="${r + 1}" ht="${line.height}" customHeight="1">$cells</row>"""
    }.joinToString("")
    val merge = if (merges.isEmpty()) "" else """<mergeCells count="${merges.size}">${merges.joinToString("") { """<mergeCell ref="$it"/>""" }}</mergeCells>"""
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><sheetFormatPr defaultRowHeight="24"/><cols>$cols</cols><sheetData>$data</sheetData>$merge</worksheet>"""
}

private fun xml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    .filter { it == '\n' || it == '\t' || it >= ' ' }

/** The generated sheet next to [doc] (event/event.md). */
internal fun eventSheetFile(doc: File): File = File(doc.parentFile, EVENT_SHEET)

/** Writes the sheet for [docText] next to [doc] when its bytes changed. True when it wrote. */
internal fun writeEventSheet(doc: File, docText: String, app: String): Boolean {
    val f = eventSheetFile(doc)
    val bytes = eventSheetBytes(docText, app)
    if (f.isFile && f.readBytes().contentEquals(bytes)) return false
    f.parentFile.mkdirs()
    f.writeBytes(bytes)
    return true
}

/** Rebuilds event_sheet.xlsx from the project's event.md. The sheet when it changed, else null (also when there's no event.md). */
internal fun syncEventSheet(p: Project): File? {
    val doc = eventFile(p)?.takeIf { it.isFile } ?: return null
    return if (writeEventSheet(doc, doc.readText(), sheetAppName(p))) eventSheetFile(doc) else null
}

internal fun sheetAppName(p: Project): String = p.root.name

private fun eventSheetCmd(ctx: Ctx) {
    val p = ctx.project
    val doc = eventFile(p)?.takeIf { it.isFile } ?: throw CliError("No event/event.md here (artisan make:ai creates one).")
    val changed = writeEventSheet(doc, doc.readText(), sheetAppName(p))
    val screens = sheetScreens(doc.readText())
    val f = eventSheetFile(doc)
    Ui.say("${if (changed) "Wrote" else "Up to date:"} ${p.rel(f)}  (${screens.sumOf { it.rows.size }} event(s), ${screens.size} screen(s))", if (changed) Tone.OK else Tone.DIM)
    Ui.sayFile("Sheet".padEnd(8), f)
    Ui.say("  Generated from event.md: edit event.md, never the sheet (check:events, event:sheet and the git hook rebuild it).", Tone.DIM)
}
