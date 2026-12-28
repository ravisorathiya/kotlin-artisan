# The Screen Cycle

::: demo
The user taps **Save** in PhotoCraft's editor. A spinner shows, the photo is written, and "Saved" appears once. This page follows that one tap all the way round.
:::

You tap Save. The Activity saves the photo, shows a spinner, hides it, shows a toast. It works, until the phone turns halfway:
the spinner is gone, the save is running for a screen that no longer exists, and the toast shows twice or never.

::: picture
A lamp stays on, and whoever walks in sees it. A doorbell rings once.
:::

The spinner is a lamp: turn the phone, and it should still be lit. That's **State**. The toast is a doorbell: one ring, never
two. That's an **Event**. Give each its own way to the screen, and let everything move in one direction only.

## The command to remember

You never build the lamp and the doorbell yourself. Every new screen comes with both:

```live
make:screen preview
```

State and Event are two of those five files.

## The whole loop

<div class="sw-box sw-life cy">
<svg viewBox="0 0 400 440" role="img" aria-label="The loop: EditorActivity sends an Action down to EditorViewModel, which asks EditorRepository. The answer comes back up, and the ViewModel sends a new State to the screen every time, and an Event through the Channel once.">
<defs><marker id="cy-ah" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 L10 5 L0 10 z"/></marker></defs>
<path class="arc a-amber" d="M70 72 L70 194" marker-end="url(#cy-ah)"/>
<path class="arc a-green" d="M185 198 L185 76" marker-end="url(#cy-ah)"/>
<path class="arc a-violet" d="M300 198 L300 76" marker-end="url(#cy-ah)"/>
<path class="arc a-amber" d="M110 258 L110 366" marker-end="url(#cy-ah)"/>
<path class="arc a-green" d="M260 370 L260 262" marker-end="url(#cy-ah)"/>
<g class="cy-chan"><rect x="282" y="104" width="36" height="66" rx="8"/><path d="M282 126 H318 M282 148 H318"/></g>
<circle class="mover" r="6"><animateMotion dur="7s" repeatCount="indefinite" calcMode="linear" path="M70 44 L70 228 L110 228 L110 398 L260 398 L260 228 L185 228 L185 44"/></circle>
<circle class="mover" r="6"><animateMotion dur="7s" repeatCount="indefinite" calcMode="linear" keyPoints="0;0;0.55;0.55;1" keyTimes="0;0.76;0.84;0.9;1" path="M300 228 L300 44"/></circle>
<text class="step" x="80" y="128">① Action</text><text class="note" x="80" y="146">what the user did</text>
<text class="step" x="195" y="128">④ State</text><text class="note" x="195" y="146">every change</text>
<text class="step" x="326" y="132">⑤ Event</text><text class="note" x="326" y="150">once</text>
<text class="step" x="120" y="308">② asks</text><text class="note" x="120" y="326">save(...)</text>
<text class="step" x="270" y="308">③ answers</text><text class="note" x="270" y="326">true or false</text>
<g class="node n-act"><rect x="20" y="14" width="360" height="56" rx="12"/><text class="role" x="200" y="36" text-anchor="middle">The screen: draws and sends</text><text class="name" x="200" y="57" text-anchor="middle">EditorActivity</text></g>
<g class="node n-vm"><rect x="20" y="200" width="360" height="56" rx="12"/><text class="role" x="200" y="222" text-anchor="middle">Decides</text><text class="name" x="200" y="243" text-anchor="middle">EditorViewModel</text></g>
<g class="node n-state"><rect x="20" y="372" width="360" height="56" rx="12"/><text class="role" x="200" y="394" text-anchor="middle">Gets it and saves it</text><text class="name" x="200" y="415" text-anchor="middle">EditorRepository</text></g>
</svg>
<p class="sw-cap">Down: a wish. Up: an answer. The box on the Event's line is the Channel, where an Event waits until the screen is there to take it.</p>
</div>

Five things move, and each has one job:

| | What it is | Example |
|---|---|---|
| **Action** | What the user did | `EditorAction.Save` |
| **Repository** | Where the data comes from and goes to | `repository.save(...)` |
| **State** | What the screen looks like now | `saving = true` |
| **Event** | Something that happens once | `EditorEvent.Saved` |
| **Channel** | The queue an Event waits in | `_event` |

## Follow one tap

::: steps
### The user taps: an Action

The Activity doesn't save anything. It says what happened, and that's all it does:

```kotlin title="feature/editor/.../EditorActivity.kt"
binding.editorSave.onClick { viewModel.onAction(EditorAction.Save) }
```

`EditorAction` is the list of everything a user can do on this screen, so you can read the screen without opening its layout:

```kotlin title="EditorAction.kt"
sealed interface EditorAction {
    data class Brightness(val value: Float) : EditorAction
    data object Save : EditorAction
}
```

### The ViewModel decides

Every Action arrives in one function, `onAction()`. A quick one, like the slider, changes the State right away. Saving takes time,
so it gets a coroutine:

```kotlin title="EditorViewModel.kt" {4-5}
override fun onAction(action: EditorAction) {
    when (action) {
        is EditorAction.Brightness -> _state.update { it.copy(brightness = action.value) }
        EditorAction.Save -> viewModelScope.launch { save() }
    }
}
```

Why `viewModelScope`? It lives as long as the ViewModel, not the Activity. The phone can turn in the middle of a save, and the save
goes on. When the user closes the screen, it's cancelled. Work that has to finish even then, like a long upload, belongs in
WorkManager.

### The Repository does the work

The ViewModel knows that a photo can be saved, but not how. That's the Repository's business, and the interface is all the
ViewModel sees:

```kotlin title="domain: EditorRepository.kt"
interface EditorRepository {
    suspend fun save(photoId: Long, brightness: Float): Boolean
}
```

The class that does it can use a file, the [database](#/basics/database) or a [server](#/basics/network). It also picks the
thread, so nobody else has to think about it:

```kotlin title="data: EditorRepositoryImpl.kt" {4}
internal class EditorRepositoryImpl(private val context: Context) : EditorRepository {

    override suspend fun save(photoId: Long, brightness: Float): Boolean =
        withContext(Dispatchers.IO) {
            try {
                writePhoto(photoId, brightness)   // your code
                true
            } catch (e: IOException) {
                false
            }
        }
}
```

A full disk isn't a crash here. It's an answer, `false`, and the ViewModel decides what that means. How the two find each
other is [the container](#/architecture/container)'s job.

### The answer comes back

Now the ViewModel has something to say, and it says it in two ways:

```kotlin title="EditorViewModel.kt" {2,4-5}
private suspend fun save() {
    _state.update { it.copy(saving = true) }
    val saved = repository.save(state.value.photoId, state.value.brightness)
    _state.update { it.copy(saving = false) }
    _event.trySend(if (saved) EditorEvent.Saved else EditorEvent.SaveFailed)
}
```

`saving` is **State**: it's true for a while, and the screen has to look like it. `Saved` is an **Event**: it happens, and then it's
over. The ViewModel says *what* happened, and leaves the words to the screen, which knows the user's language.

### The screen draws the State

The Activity watches the State, and draws all of it, every time it changes:

```kotlin title="EditorActivity.kt"
viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
    binding.editorProgress.isVisible = state.saving
    binding.editorSave.isEnabled = !state.saving
}.launchIn(lifecycleScope)
```

After a rotation the new Activity gets the latest State at once. The spinner is still there, because `saving` is still true.

### The screen handles the Event

Events are collected next to it. This is the "on event" side of the screen, one line for each thing that can happen:

```kotlin title="EditorActivity.kt" {4}
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.event.collect { event ->
            when (event) {
                EditorEvent.Saved -> toast(R.string.editor_saved)
                EditorEvent.SaveFailed -> toast(R.string.editor_save_failed)
            }
        }
    }
}
```

`make:screen` writes this block for you. You only add lines to the `when`.
:::

## Why a Channel

Couldn't "Saved" be a field in the State too? Try it: `EditorState(message = "Saved")`. The toast shows. Then the user turns the phone,
the new Activity draws the State again, and the toast shows a second time.

A State is a picture on the wall: whoever walks in sees it. An Event is a letter: one person opens it, once. `BaseViewModel` has a
letterbox for it, and that's the Channel:

```kotlin title="core/platform/base/.../BaseViewModel.kt"
protected val _event = Channel<E>(Channel.BUFFERED)
val event: Flow<E> = _event.receiveAsFlow()
```

`trySend` puts the letter in and moves on. `collect` takes it out. `BUFFERED` means it can wait in between, and that matters more than it
looks:

```story in order
The save is running | The user presses Home. The screen stops collecting. | repeatOnLifecycle
The save is done | Nobody is there. The Event waits in the Channel. | _event.trySend(EditorEvent.Saved)
The user comes back | The screen collects again, and the toast shows. | viewModel.event.collect
The phone is rotated | The Channel is empty, so nothing shows twice.
```

The other two you'll meet each get one of those moments wrong:

| | Nobody is looking | After a rotation | Use it for |
|---|---|---|---|
| `StateFlow` | Keeps the latest value | Gives it again | What the screen shows |
| `SharedFlow` (no replay) | The Event is lost | Nothing | Telling several listeners at once |
| `Channel` | The Event waits | Nothing, it was taken | One screen, once |

::: warning One Channel, one collector
Each Event goes to one collector only. If two places collect `viewModel.event`, each gets some of them. Collect it once, in the
Activity.
:::

## State or Event?

Ask one question: **if the phone turns now, should it still be there?** Yes is State. No is an Event.

| It's | Put it in |
|---|---|
| A spinner, a list, a disabled button | State |
| "No internet" with a Retry button on the screen | State |
| A toast | Event |
| Opening the next screen, or closing this one | Event |
| The text in a search box | State, and in `handle` to outlive the app |

An Event lives in memory. If Android kills the app, it's gone, so nothing important should exist only as an Event. The photo is saved
by the Repository. The toast only talks about it.

::: info Two things called an event
`EditorEvent` is a message from the ViewModel to its screen. `firebaseEvent("editor_save_click")` is a line in your statistics. They
have nothing to do with each other: see [Events](#/integrations/events).
:::

## When something is wrong

Because everything moves one way, a bug has one place to be:

| You see | Look at |
|---|---|
| A tap does nothing | The `onClick`, then `onAction()` |
| The wrong thing on screen | The State, then the line that draws it |
| Old or missing data | The Repository |
| A toast shows twice | Something that should be an Event is in the State |
| A toast never shows | The `when` over `viewModel.event`, or a second collector |

## From here

To make a screen with all of this in place, run `artisan make:screen preview`, and follow [Screens](#/basics/screens). When the first
load runs, and when it runs again, is in [How state and onStart() run](#/basics/screens#how-state-and-onstart-run). For a Repository
that talks to a server, continue with [Network](#/basics/network).
