# Add a Battery

::: picture
A new pair of earbuds. You open Bluetooth, tap once, and they play. The phone didn't need a new menu for them. Every speaker, watch and
car you ever connect goes through that same screen.
:::

Your app comes with batteries: ads, events, a database. One day it needs one that isn't in the box, like reminders. The place where it
connects is there already, and it's the same for every battery:

```kotlin title="boot/AppBoot.kt" {4}
Bootstrap
    .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)
    .setAds(AdsBoot.ads)
    .setReminders(RemindersBoot.reminders)
    .init(app)
```

## The problem

Ask an agent for reminders in an empty project, and you get working code. Ask again next month for payments, and you get working code in a
different shape: one starts in the `Application`, the other in a screen, a third in a class called `Manager`. Each is fine alone. Together
they're an app nobody knows their way around, and the next agent has to read all of it first.

The agent didn't write bad code. Nobody told it where things go.

## The command to remember

Say what you want, and artisan adds where it goes:

```live
prompt "add a battery: reminders"
```

Paste it in your agent. The skill it names, `new_battery`, has a place for every part.

## Who decides what

Three of you build it, and each has one job:

```story
artisan: where | The module, the names, the switch, the start, the tests. The same for every battery. | skill/new_battery.md
Your agent: what | What a screen can ask for, and everything behind it. | Reminders.remindLater()
You: whether | Which SDK, which accounts, what it costs, and if it ships. | RemindersConfig.ENABLED
```

Aaron Francis, whom many Laravel developers learned from, says it in one line:
[**"A framework is an intelligence cache."**](https://x.com/aarondfrancis/status/2106406761708089849) What has been decided well once doesn't
need to be thought out again, by you or by your agent.

Agents write more of the code every month. Your part moves up: you decide the shape, watch what comes in, and keep the app healthy.

## What it adds

Seven places, and you know most of them from the other batteries:

```story
The module | Everything about reminders, and nothing else. | :core:integration:reminders
The front door | The one class a screen may call. | object Reminders
The switches | On, off, and after how long. | config/reminders.kt
The plug | Joins it to events and logs, the same in every app. | Bootstrap.setReminders { }
Your app's part | The texts, in your languages. | boot/RemindersBoot.kt
The proof | Its rules, tested without a phone. | RemindAtTest.kt
The memory | So the next agent knows it's there. | README.md
```

## How it connects

The editor closes with a photo half done. The screen says what it wants, in the app's own words:

```kotlin title="EditorActivity.kt"
Reminders.remindLater()
```

It doesn't know about alarms or notifications. The front door does, and it asks the switch first:

```kotlin title="core/integration/reminders/.../Reminders.kt" {2,7}
fun init(app: Application) {
    if (RemindersConfig.ENABLED) this.app = app
}

/** One reminder; a second call moves it. */
fun remindLater() {
    val app = app ?: return
    ...
}
```

Switched off, every call does nothing, and no screen needs an `if`. When it did set one, it says `reminder_set`, and doesn't know that Firebase is
listening. `Bootstrap` joined the two:

```kotlin title="core/platform/bootstrap/.../Bootstrap.kt"
reminders?.let { setup ->
    Reminders.apply(setup)
        .setEvents { name -> firebaseEvent(name) }
        .setLogger { tag, e -> logging(tag, e) }
        .init(app)
}
```

## What you win

| Later | A shape per feature | A battery |
|---|---|---|
| The next SDK | Think about where it goes, again | The same seven places |
| A new agent, or a new teammate | Reads the whole app | Reads one front door |
| It breaks on a Friday | Find everything it touches | `ENABLED = false` |
| You don't want it any more | Dig it out of every screen | One module and its plug |

## What you check

When your agent says it's done, look at five things. You don't have to read every line:

1. It's plugged in: `artisan list:modules` shows it, and what it uses.
2. It turns off: `ENABLED = false`, and the app runs as before.
3. It's proven: its tests pass, and your agent saw one fail.
4. What it needs from you: accounts, keys, prices, texts.
5. Your phone: try it once.

## From here

Two companies could do the job, and you may change your mind? Put a promise in front: [Swap a Driver](#/architecture/drivers). A ViewModel needs
it? [The Container](#/architecture/container) hands it over. What your agent reads besides this skill is in
[Agent Skills](#/workspace/skills).
