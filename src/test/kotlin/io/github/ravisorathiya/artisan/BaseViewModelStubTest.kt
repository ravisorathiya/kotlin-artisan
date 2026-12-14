package io.github.ravisorathiya.artisan

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The base ViewModels give `state` a sensible default (the `onStart { }.stateIn(...)` chain, shaped by ViewModelConfig),
 * and a screen takes control by overriding `viewModelConfig` or `state`. These checks keep that shape in the stubs.
 */
class BaseViewModelStubTest {

    private fun resource(path: String) = assertNotNull(javaClass.getResource(path), path).readText().replace("\r\n", "\n")

    private val bases = listOf("/templates/base/BaseViewModel.kt.stub", "/templates/base/BaseAndroidViewModel.kt.stub")

    @Test
    fun `base view models have a default chain a screen can override`() {
        for (stub in bases) {
            val text = resource(stub)
            assertTrue("open val state: StateFlow<S> by lazy {" in text, "$stub: state is open, built on first read")
            assertTrue("_state.onStart { onStart() }" in text, "$stub: the onStart step of the chain")
            assertTrue(".stateIn(viewModelScope, config.sharing.started(config.stopTimeoutMs), initial)" in text, "$stub: shared as the config says")
            assertTrue("open val viewModelConfig: ViewModelConfig get() = ViewModelConfig()" in text, "$stub: the config switch")
            assertFalse("ScreenStore" in text, "$stub does not use ScreenStore")
        }
    }

    @Test
    fun `ViewModelConfig has the three sharing modes and a 5 s default`() {
        val config = resource("/templates/base/ViewModelConfig.kt.stub")
        assertTrue("val sharing: StateSharing = StateSharing.WHILE_VISIBLE" in config, config)
        assertTrue("val stopTimeoutMs: Long = 5_000" in config && "val loadOnStart: Boolean = true" in config, config)
        assertTrue("StateSharing.WHILE_VISIBLE -> SharingStarted.WhileSubscribed(timeoutMs)" in config, config)
        assertTrue("StateSharing.ONCE -> SharingStarted.Lazily" in config && "StateSharing.EAGER -> SharingStarted.Eagerly" in config, config)
        val files = resource("/templates/base/files.txt")
        assertTrue("src ViewModelConfig.kt" in files, "make:app and the base refresh copy it")
        assertFalse("ScreenStore.kt" in files, "ScreenStore is gone")
        assertFalse(javaClass.getResource("/templates/base/ScreenStore.kt.stub") != null, "the ScreenStore stub is deleted")
    }

    @Test
    fun `a generated ViewModel uses the default and shows how to take control`() {
        for (stub in listOf("/templates/feature/ViewModel.kt.stub", "/templates/feature/AndroidViewModel.kt.stub")) {
            val text = resource(stub)
            assertTrue("override suspend fun onStart() = load()" in text, "$stub: loads through the default chain")
            assertTrue("super.viewModelConfig.copy(" in text && "override val state = " in text, "$stub: both ways to take control")
        }
    }
}
