package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.core.Ui
import kotlin.test.Test
import kotlin.test.assertEquals

class UiTest {

    private fun plain(question: String, default: String = "", hint: String = "") =
        Ui.questionText(question, default, hint).replace(Regex("\u001B\\[[0-9;]*m"), "")

    @Test
    fun `a question has its hint and default on a line of their own`() =
        assertEquals("  Key alias\n  The key's name. Enter = upload\n  > ", plain("Key alias", "upload", "The key's name"))

    @Test
    fun `nothing to explain, no empty line`() {
        assertEquals("  Tag\n  > ", plain("Tag"))
        assertEquals("  Database name?\n  Enter = app.db\n  > ", plain("Database name?", "app.db"))
    }
}
