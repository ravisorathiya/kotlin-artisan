# Skill: Test what you write

Use it whenever you add or change logic: a ViewModel, a repository, a rule in `:domain`. Every screen artisan makes comes
with its test; this skill grows it. The tests run on the computer, no phone needed.

**Fix the code, not the test.** Never delete, skip or loosen a test to get green. If the test itself is wrong, say why and ask.

## 1. What is there

| Where | What |
|---|---|
| `:core:platform:testing` | `ScreenRule`, `withEach`; brings JUnit 4, Truth (`assertThat`), Turbine, coroutines-test |
| `<screen>/src/test/` | `<Name>ViewModelTest`, written by `make:feature` and `make:screen` |
| `feature/<name>/domain/src/testFixtures/` | `Fake<Name>Repository` (`--layers`): `item` to give, `fails`, `takes`, `calls` |
| `feature/<name>/data/src/test/` | `<Name>RepositoryTest` |
| `app/src/test/.../boot/` | `ContainerWiringTest`: makes every binding in `Providers.kt` once |

## 2. A screen's test

```kotlin
class EditorViewModelTest {
    private val repo = FakeEditorRepository()

    @get:Rule
    val screen = ScreenRule { handle -> EditorViewModel(handle, repo) }

    @Test
    fun `a failed load can be tried again`() = screen.test {
        repo.fails = true
        start()
        repo.fails = false
        send(EditorAction.Refresh)
        assertThat(state.error).isNull()
    }
}
```

The same constructor as in the Activity; the app passes the real repository, the test passes the fake.

| In a test | What it is |
|---|---|
| `start()` / `stop()` | the screen shows (it loads) / goes out of sight |
| `send(action)` | the user did something |
| `state`, `nextEvent()`, `noEvent()` | what the screen draws, the next one-time event, none left |
| `after(millis)` | time goes by, with no real waiting |
| `rotate()` / `restore()` | the phone turns / Android closed the app: a new ViewModel with what `handle` kept |
| `ScreenRule { ... }.extras("id" to 7L)` | what the Intent brought |
| `ScreenRule { GalleryViewModel(app, it) }` | `app` is an empty Application, for a `BaseAndroidViewModel` |
| `ScreenRule { TimerViewModel(clock) }` | `clock` is the test's time, in place of `SystemClock::elapsedRealtime` |
| `withEach("", " ") { ... }` | one check, many values; a failure names the value |

## 3. The rule that keeps it easy

A ViewModel never calls `Container`, `AppPrefs` or another singleton. It takes what it needs in its constructor: a repository, a
value (`languageDone: Boolean`), or a property (`savedTheme: KMutableProperty0<Int>`, given `AppPrefs::theme`). `firebaseEvent`
is fine: it is logging, and does nothing in a test.

## 4. The edge cases that matter, by layer

| Layer | Test | Always first |
|---|---|---|
| Domain (rules) | plain JUnit, `withEach` | empty, zero, negative, the largest value, wrong format, duplicate |
| Data (repository) | a fake DAO and a fake API | no internet, timeout, server error, empty answer, broken answer |
| Screen (ViewModel) | `ScreenRule` and the fake repository | loading, empty, error then retry, double tap, rotation, restored, a late answer |

The workspace has these by area, from real apps: `artisan list:cases search` ([edge_cases.md](edge_cases.md)). A test for one has its ID in the name.

Not worth a test: that `copy()` copies, layouts, ads, analytics.

## Checklist

1. Name the test as a sentence about what the user gets: `a double tap on refresh loads once`.
2. A bug fix starts with a test that fails.
3. A new function in a repository interface gets its line in `Fake<Name>Repository`.
4. A new provider needs no test: `ContainerWiringTest` makes everything `Providers.kt` lists.
5. Run the feature's tests, then all of them: `artisan test <feature>`, `artisan test`. A failure in full, with its files: `artisan prompt test:<Class>`.

## Gotchas

- `state` stays at its first value until `start()`: a screen that isn't shown isn't loading.
- Inside a ViewModel read `_state.value`, not `state.value`: `state` stops when nobody watches the screen.
- A real Context (files, resources, a content resolver) needs Robolectric: `@RunWith(RobolectricTestRunner::class)`,
  `@Config(sdk = [35], application = Application::class)`, as in `ContainerWiringTest`.
- An API is behind `safeCall`: a fake API throws `IOException`, and the repository gives back an `ApiResult.Failure`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."` |
| Commands | `artisan test <feature>`, `artisan prompt tests`, `artisan make:feature <name> --layers`, `artisan list:screens` |
| Prove it | `artisan test` |
| Next to it | [edge_cases.md](edge_cases.md), [feature.md](feature.md), [container.md](container.md) |
