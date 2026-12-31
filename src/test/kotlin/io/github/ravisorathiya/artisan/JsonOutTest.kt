package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.core.JsonOut
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What --json prints. */
class JsonOutTest {
    @Test
    fun `tables become rows with keys, lines become notes`() {
        val out = JsonOut("list:keys")
        out.table("Keys", listOf("Ad unit key", "#", "P0"), listOf(Row("a\t\"b\"", "\u001B[31m2\u001B[0m")))
        out.note("  done  ")
        out.note("")
        assertEquals(
            """{"command":"list:keys","error":null,"tables":[{"title":"Keys","rows":[{"ad_unit_key":"a\t\"b\"","number":"2","p0":""}]}],"notes":["done"]}""", out.text(),
        )
    }

    @Test
    fun `only commands that read take it`() {
        listOf("list", "list:screens", "check:health", "route:list", "about").forEach { assertTrue(JsonOut.reads(it), it) }
        listOf("make:app", "purge", "app:clear", "del:asset").forEach { assertFalse(JsonOut.reads(it), it) }
        registerBuiltIns()
        JsonOut.ALSO.forEach { assertTrue(Registry.find(it) != null, "$it is not a command") }
    }
}
