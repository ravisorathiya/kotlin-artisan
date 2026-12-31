package io.github.ravisorathiya.artisan.core

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonArray
import java.io.FileDescriptor
import java.io.FileOutputStream

/**
 * What `--json` prints: `{"command", "error", "tables": [{"title", "rows": [{...}]}], "notes": [...]}`. The keys of a row are the
 * table's headers in snake_case ("Ad unit key" is `ad_unit_key`), and every value is a string, as in the table. The notes are
 * the lines around the tables. On an error `error` has the message, and the exit code is 1.
 */
class JsonOut(private val command: String) {
    var error: String? = null
    private val tables = mutableListOf<JsonObject>()
    private val notes = mutableListOf<String>()

    fun note(text: String) { text.replace(ANSI, "").trim().takeIf { it.isNotEmpty() }?.let { notes += it } }

    fun table(title: String?, headers: List<String>, rows: List<Row>) {
        val keys = headers.map(::key)
        tables += buildJsonObject {
            put("title", JsonPrimitive(title.orEmpty()))
            put("rows", JsonArray(rows.map { r -> buildJsonObject { keys.forEachIndexed { i, k -> put(k, JsonPrimitive(r.cells.getOrElse(i) { "" }.replace(ANSI, ""))) } } }))
        }
    }

    fun text(): String = buildJsonObject {
        put("command", JsonPrimitive(command))
        put("error", error?.let { JsonPrimitive(it) } ?: JsonNull)
        put("tables", buildJsonArray { tables.forEach { add(it) } })
        put("notes", buildJsonArray { notes.forEach { add(JsonPrimitive(it)) } })
    }.toString()

    /** UTF-8, whatever this computer's own encoding is. */
    fun print() {
        System.out.flush()
        FileOutputStream(FileDescriptor.out).write((text() + "\n").toByteArray())
    }

    companion object {
        private val ANSI = Regex("\u001B(?:\\[[0-9;?]*[ -/]*[@-~]|][^\u0007\u001B]*(?:\u0007|\u001B\\\\))")

        /** Commands that only read, besides `list:` and `check:`. */
        val ALSO = listOf("about", "status", "stats", "version", "config:show", "route:list")
        fun reads(command: String): Boolean = command.lowercase().let { it == "list" || it.startsWith("list:") || it.startsWith("check:") || it in ALSO }

        internal fun key(header: String): String = when (header) {
            "#" -> "number"
            else -> header.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_').ifEmpty { "value" }
        }
    }
}
