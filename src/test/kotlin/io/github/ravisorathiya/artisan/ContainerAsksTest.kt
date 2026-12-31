package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.containerAsksIn
import io.github.ravisorathiya.artisan.commands.parseBindings
import io.github.ravisorathiya.artisan.commands.unbound
import io.github.ravisorathiya.artisan.commands.withoutComments
import kotlin.test.Test
import kotlin.test.assertEquals

/** What screens ask the container for, and what nobody binds. */
class ContainerAsksTest {
    private fun asks(vararg code: String) = containerAsksIn(code.mapIndexed { i, c -> Triple("F$i.kt", ":app", withoutComments(c)) })
    private fun types(vararg code: String) = asks(*code).map { it.type }

    @Test
    fun `the constructor says what a bare get asks for`() {
        val model = "class EditorViewModel(private val handle: SavedStateHandle, private val photos: PhotoRepository, api: Api<Photo>? = null) : BaseViewModel()"
        assertEquals(listOf("PhotoRepository"), types("class EditorActivity { val vm by screenViewModel { handle -> EditorViewModel(handle, Container.get()) } }", model))
        assertEquals(listOf("PhotoRepository", "Api"), types("class A { val vm by screenViewModel { EditorViewModel(it, Container.get(), Container.get()) } }", model))
        assertEquals(listOf("Api"), types("class A { val vm by screenViewModel { EditorViewModel(it, photos = x(1, 2), api = Container.get()) } }", model))
        assertEquals(listOf("PhotoRepository"), types("class A { val vm = EditorViewModel(\n    handle, // the saved state, and more\n    Container.get(),\n) }", model))
    }

    @Test
    fun `a named type is read where it stands`() {
        assertEquals(
            listOf("Api", "Store", "Clock", "Photos", "Cache"),
            types("""class A {
                val a = Container.get<com.x.Api>()
                val b = Container.get(Store::class)
                private val c: Clock by inject()
                val d by inject<Photos>()
                val e: Cache = Container.get()
            }"""),
        )
    }

    @Test
    fun `no guess when the type can't be told, and no ask in a comment`() {
        assertEquals(emptyList(), types("class A { val x = Unknown(Container.get()) }"))
        assertEquals(emptyList(), types("class A { val x = listOf(Container.get()) }"))
        assertEquals(emptyList(), types("class A { val x = Two(Container.get()) }", "class Two(a: Api)", "class Two(b: Store)"))
        assertEquals(emptyList(), types("// ask: Container.get<Api>()\nclass A"))
    }

    @Test
    fun `only what nobody binds is a problem`() {
        val asks = asks("class EditorActivity {\n    val a: Api by inject()\n    val s: Store by inject()\n}")
        val left = unbound(asks, parseBindings("class DataServiceProvider : ServiceProvider { override fun register() { singleton<Api> { ApiImpl() } } }"))
        assertEquals(listOf("Store by EditorActivity, line 3"), left.map { "${it.type} by ${it.by}, line ${it.line}" })
        assertEquals(emptyList(), unbound(asks, emptyList(), setOf("Api", "Store")))
    }
}
