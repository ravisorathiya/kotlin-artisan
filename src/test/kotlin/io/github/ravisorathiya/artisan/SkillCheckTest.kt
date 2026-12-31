package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.codeNames
import io.github.ravisorathiya.artisan.commands.skillProblems
import kotlin.test.Test
import kotlin.test.assertEquals

/** check:skills: what a skill names and the code doesn't have. */
class SkillCheckTest {
    private val code = codeNames(listOf("object Ads { fun inter() {} }\nclass EditorActivity\nobject Routes"), setOf("app/src/main/java/com/x/EditorActivity.kt", "README.md"))
    private fun found(text: String, own: Boolean = false) = skillProblems("s.md", text.trimIndent(), setOf("make:ads", "list", "check:events"), code) { own }.map { "${it.line}: ${it.what}" }

    @Test
    fun `a command, or a member of an object, that is gone`() {
        assertEquals(listOf("1: artisan make:gone is not a command", "2: Ads.reward is not in the code"), found("Run `artisan make:gone` or `artisan make:ads`.\n`Ads.reward()` after `Ads.inter()`."))
        assertEquals(listOf("2: artisan make:gone is not a command"), found("```sh\nartisan make:gone\n```"))
    }

    @Test
    fun `examples, text and older apps are left alone`() {
        assertEquals(emptyList(), found("open(Routes.EDITOR)\n`PhotoDao.kt` and PhotoActivity\nThe file\nartisan generated for you"))
        assertEquals(emptyList(), found("From an older app:\n\n| Old | New |\n|---|---|\n| `Ads.old()` | `Ads.inter()` |"))
        assertEquals(listOf("4: Ads.old is not in the code"), found("| older app |\n| `Ads.old()` |\n\n`Ads.old()`"))
    }

    @Test
    fun `a line the team wrote names files and classes that exist`() {
        assertEquals(
            listOf("1: PhotoActivity is not a class here", "2: ui/Gone.kt is not a file here"),
            found("PhotoActivity opens EditorActivity.\nSee `ui/Gone.kt` and `x/EditorActivity.kt:12`.", own = true),
        )
    }
}
