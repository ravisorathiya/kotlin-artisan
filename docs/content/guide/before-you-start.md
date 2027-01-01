# Before You Start

artisan is for developers who have built an Android app, and felt it get messy. It takes away the typing, not the understanding.

Nobody knows everything, and you don't have to. But the code artisan writes is real Android code, and it's yours: you read it, change it
and fix it. For that you need a decent base. This page says which one, so you know in a minute if artisan is for you today.

## The shape your project gets

artisan has an opinion about structure, and every command follows it. Two ideas you may know by name:

| The idea | In an artisan app |
|---|---|
| **MVI-style screens** | The user does something (`Action`), the ViewModel decides, and the screen draws the new `State`. What happens once is an `Event`. |
| **Clean-Architecture-style layers** | The screen is in `presentation`, the promise is in `domain`, and the work is in `data`. The ViewModel sees the interface, never the class behind it. |

"Style", because artisan takes the ideas and leaves the ceremony. There's no reducer class: the ViewModel updates its State itself. And it
calls the repository directly: you add a use case when you have one, not for every screen.

## What to know first

You don't need to be an expert in any of these. The middle column is enough:

| Know this | Well enough to | Learn it at |
|---|---|---|
| Kotlin | Read a lambda, a data class and a `sealed interface` | [Kotlin tour](https://kotlinlang.org/docs/kotlin-tour-welcome.html), [Sealed classes](https://kotlinlang.org/docs/sealed-classes.html) |
| Coroutines | Say what `suspend` and `launch` do | [Coroutines basics](https://kotlinlang.org/docs/coroutines-basics.html) |
| The Activity lifecycle | Say what happens when the phone turns | [Activity lifecycle](https://developer.android.com/guide/components/activities/activity-lifecycle) |
| Views and XML | Change a layout, and reach it with ViewBinding | [Layouts](https://developer.android.com/develop/ui/views/layout/declaring-layout), [View binding](https://developer.android.com/topic/libraries/view-binding) |
| ViewModel and `StateFlow` | Say why the data isn't in the Activity | [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel), [StateFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow) |
| Repository | Say why a screen doesn't load its own data | [Data layer](https://developer.android.com/topic/architecture/data-layer) |
| Dependency injection | Pass a class what it needs through its constructor | [Manual injection](https://developer.android.com/training/dependency-injection/manual) |
| Gradle | Add a dependency, know what a module is, read a build error | [Modularization](https://developer.android.com/topic/modularization) |

## What you can learn here

Some names in these docs are artisan's own. Nobody knows them on the first day, so don't let them stop you. Each has a page, and your own
app is the example:

| The name | In one sentence |
|---|---|
| [House Rules](#/architecture/override) | Every screen behaves the same, and one line makes an exception |
| [The Screen Pipeline](#/architecture/pipeline) | A behaviour all screens can have is one small file |
| [The Container](#/architecture/container) | One place that knows how to make a repository |
| [Navigation](#/architecture/navigation) | A screen is opened by its route, from any module |
| [The Config Folder](#/architecture/configuration) | Every switch of the app, in one module |

## A one-minute check

This is the editor of PhotoCraft, the app in these docs. Read it once:

```kotlin title="EditorState.kt · EditorEvent.kt"
data class EditorState(
    val photoId: Long = 0,
    val brightness: Float = 0f,
    val saving: Boolean = false,
)

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object SaveFailed : EditorEvent
}
```

Why is `saving` in the State, and `Saved` an Event? If you have an answer, even a rough one, you're ready.

::: details The answer
The phone turns in the middle of a save. The spinner must still be there, so `saving` is State. The "Saved" message must not show a second
time, so `Saved` is an Event. [The Screen Cycle](#/basics/screen-cycle) follows that one tap all the way round.
:::

## Not there yet?

Then artisan can wait, and that's fine. Build one small app by hand first: one screen, a ViewModel, and a repository that loads a list.
Google's [guide to app architecture](https://developer.android.com/topic/architecture) shows the way. Turn the phone, lose your data, and find out why.

Come back after that. The files artisan writes will make sense, because you've typed them yourself once.

An AI agent doesn't replace this step. It can write the code for you, but you're the one who has to see when it's wrong.

## From here

Ready? [Install artisan](#/guide/installation), then build [your first app](#/guide/first-app). To see the shape up close before that,
read [The Screen Cycle](#/basics/screen-cycle) for one screen, and [The Structure](#/architecture/structure) for the whole project.
