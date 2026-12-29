# Skill: Unit-test a screen's ViewModel

Use it when the user asks for tests, or when a ViewModel gets logic worth guarding: a calculation, a state change
with conditions, an event that must fire once. The screens here are five files (Activity, ViewModel, State, Action,
Event; see [feature.md](feature.md)). The ViewModel is where the logic is, and it is plain Kotlin, so it is tested on
the JVM with no phone.

## 1. The shape being tested

```kotlin
class EditorViewModel(
    private val handle: SavedStateHandle,
    private val repo: EditorRepository,          // from Container.get() in the Activity
) : BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState(id = handle["id"] ?: 0)) {
    override fun onAction(action: EditorAction) { ... _state.update { ... }  ...  _event.trySend(...) }
}
```

- `state: StateFlow<S>`: read `viewModel.state.value` after an action.
- `onStart()` loads on the first collect of `state`, and again after 5 s with no collector (`WhileSubscribed(5_000)`).
  A test that checks loaded data collects it first: `backgroundScope.launch { vm.state.collect { } }`, then asserts.
  To test the reload, cancel that collector, advance 5 s of virtual time, collect again. A ViewModel with
  `viewModelConfig` `sharing = StateSharing.ONCE` loads once only; with `loadOnStart = false`, send `Refresh` first.
- `event: Flow<E>`: a Channel. Read the next one with `viewModel.event.first()` inside `runTest`.
- Dependencies are constructor parameters, so a test passes a **fake**. Never call the `Container` in a unit test.

## 2. Setup (once per module)

In the module's build file (Kotlin DSL shown; Groovy uses `testImplementation '...'`):

```kotlin
android {
    testOptions { unitTests.isReturnDefaultValues = true }   // android.* calls return defaults instead of throwing
}
dependencies {
    testImplementation(libs.junit)                            // or "junit:junit:4.13.2"
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:<the project's coroutines version>")
}
```

A rule that swaps `Dispatchers.Main` (the ViewModel's `viewModelScope` uses it), in `src/test/java/<pkg>/MainRule.kt`:

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MainRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
```

## 3. A test

```kotlin
class EditorViewModelTest {
    @get:Rule val main = MainRule()

    private class FakeRepo : EditorRepository {
        var saved: Note? = null
        override suspend fun save(note: Note) { saved = note }
    }

    @Test fun `save sends Saved once and stores the note`() = runTest {
        val repo = FakeRepo()
        val vm = EditorViewModel(SavedStateHandle(mapOf("id" to 7)), repo)

        vm.onAction(EditorAction.Save)

        assertEquals(EditorEvent.Saved, vm.event.first())
        assertEquals(7, repo.saved?.id)
    }
}
```

| Placeholder | Meaning |
|---|---|
| `<Screen>ViewModel` | the ViewModel under test |
| `Fake<Repo>` | a small class implementing the repository interface, with fields the test reads |
| `SavedStateHandle(mapOf(...))` | the Intent's extras the screen gets |

## 4. What's worth testing

- Yes: state changes with conditions, calculations, validation, which event fires and how many times, what the
  ViewModel does with the SavedStateHandle values, error paths of a repository call.
- No: that `copy()` copies, layouts, the Activity, ads, analytics.

## Checklist

1. The module has `isReturnDefaultValues`, JUnit and coroutines-test (add them if missing).
2. `MainRule` in the module's `src/test`.
3. One test class per ViewModel: `src/test/java/<package>/<Screen>ViewModelTest.kt`.
4. Fakes for each constructor dependency.
5. `./gradlew :<module>:testDebugUnitTest`.

## Gotchas

- A ViewModel that calls singletons (`AppPrefs`, `firebaseEvent`, `Analytics`) directly is hard to test. With
  `isReturnDefaultValues` the Android calls return defaults and `firebaseEvent` does nothing. `AppPrefs` still needs
  a real Context: move that value behind a repository interface, or use Robolectric when the user wants it.
- `BaseAndroidViewModel` needs an `Application`. Test the logic through a plain helper class, or use Robolectric.
- Don't read `event` with `toList()`: the Channel never closes, so the test hangs. Use `first()` or `take(n)`.
- `UnconfinedTestDispatcher` runs coroutines at once. For code with `delay`, use `StandardTestDispatcher` and
  `advanceUntilIdle()`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."` |
| Commands | `artisan list:screens` |
| Prove it | `./gradlew test` |
| Next to it | [feature.md](feature.md), [container.md](container.md) |
