# Skill: Add a battery (a new core module, wired like the others)

Use it when the app needs something no core module does yet: reminders, payments, maps, a support chat, any SDK. First make
sure nothing has it: `artisan find <words>`, then §6 of [bootstrap.md](bootstrap.md). Naming, placing and joining are decided
here. Read this once, and spend your thinking on the job itself.

> **"A framework is an intelligence cache."** Aaron Francis, [on X](https://x.com/aarondfrancis/status/2106406761708089849)

## 0. Who decides what

| | Decides | Never |
|---|---|---|
| **This skill: where** | The module, the file names, the switch, the start, the tests | What the battery does |
| **You, the agent: what** | The SDK calls, the functions a screen needs, the edge cases | A new place, a second way to start, a shortcut past `Bootstrap` |
| **The developer: whether** | Which SDK, accounts, keys, prices, texts, and if it ships | Has to read every line: §5 is what they look at |

Something here doesn't fit? Stop and `ASK DEV`. Don't invent a new place: the next agent looks in the usual one.

## 1. Which layer, which name

| The battery | Layer | Like |
|---|---|---|
| Helps any code; no SDK, no screen, knows nothing of this app | `:core:foundation:<name>` | `prefs`, `anim` |
| Talks to something outside the app: an SDK, a company, a system service | `:core:integration:<name>` | `ads`, `playstore` |
| Changes how every screen behaves | not a module: a pipe, `artisan make:pipe` | `pipeline` |
| Belongs to one feature | not a battery: `artisan make:feature` | |

One lowercase word (`reminders`), and its front door is that word: `object Reminders`. A module uses only its own layer or
the ones below, and never `:app` or a feature.

## 2. Where everything goes

`<name>` = `reminders`, `<Name>` = `Reminders`, `<app>` = the app's package.

| # | What | Where |
|---|---|---|
| 1 | The module | `core/<layer>/<name>/`, one `include(":core:<layer>:<name>")` next to its layer in `settings.gradle.kts` |
| 2 | Its build file | Copy `core/integration/playstore/build.gradle.kts`: same SDK levels, `namespace = "<app>.core.<name>"`, only its own libraries (versions in `gradle/libs.versions.toml`), and `implementation(project(":config"))` for its switches |
| 3 | Its switches | `config/.../config/<name>.kt`: `object <Name>Config`, one `const val` per line. `ENABLED` first |
| 4 | The front door | `core/<layer>/<name>/.../<name>/<Name>.kt`: `object <Name>`, the only class a screen calls. Everything else is `internal` |
| 5 | The plug | `core/platform/bootstrap`: `api(project(":core:<layer>:<name>"))`, a `set<Name> { }` step and its lines in `Bootstrap.init` |
| 6 | The app's part | `app/.../boot/<Name>Boot.kt` (texts, colours, callbacks) and `.set<Name>(<Name>Boot.<name>)` in `boot/AppBoot.kt` |
| 7 | What the user reads | the app's `strings.xml` and every `values-xx`, handed over in `<Name>Texts`. No `res/values` in the module |
| 8 | Numbers and switches the console changes | `AdsConstant.kt` ([remote_keys.md](remote_keys.md)) |
| 9 | Events and errors | `setEvents` / `setLogger`, joined to Firebase in `Bootstrap.init`; rows in `event.md` |
| 10 | The proof | `core/<layer>/<name>/src/test/`: the rules as plain Kotlin functions ([testing.md](testing.md)); the build file gets `testImplementation(libs.junit)` and `testImplementation(libs.truth)` |
| 11 | The memory | the module's `README.md`, a row in §1 of [app_map.md](app_map.md), and `skill/<name>.md` when others will build on it |

A ViewModel needs it? Then also a promise: `interface <Name>Api` in `:domain`, bound in a `ServiceProvider`
([container.md](container.md)), so a test can pass a fake. Two companies may do the job? One class each, and the choice is one line in
`<Name>Config`.

## 3. The shape

The front door:

```kotlin
object Reminders {
    private var events: (String) -> Unit = {}
    private var logger: (String, Throwable) -> Unit = { _, _ -> }
    private var texts: ReminderTexts? = null

    fun setTexts(texts: ReminderTexts) = apply { this.texts = texts }
    fun setEvents(sink: (String) -> Unit) = apply { events = sink }
    fun setLogger(sink: (String, Throwable) -> Unit) = apply { logger = sink }

    /** Called by Bootstrap, once. Off in the config: every call does nothing. */
    fun init(app: Application) { ... }

    fun remindLater(...) { ... }    // ← yours: what a screen asks for, in the app's words
}
```

The plug, in `Bootstrap.kt` (two places):

```kotlin
/** Not called = no reminders in this app. */
fun setReminders(setup: Reminders.() -> Unit): Bootstrap = apply { reminders = setup }

// in init(), after Analytics: everything logs and sends events through it
reminders?.let { setup ->
    Reminders.apply(setup)
        .setEvents { name -> firebaseEvent(name) }
        .setLogger { tag, e -> logging(tag, e) }
        .init(app)
}
```

The app's part, in `boot/RemindersBoot.kt`, and one line in `AppBoot.kt`:

```kotlin
object RemindersBoot {
    val reminders: Reminders.() -> Unit = {
        setTexts(ReminderTexts(title = R.string.reminder_title))
    }
}

.setReminders(RemindersBoot.reminders)    // before .init(app)
```

## 4. What is yours

- The functions of the front door: what a screen asks for (`remindLater`), never what the SDK calls it (`enqueueUniqueWork`).
- Everything behind it: SDK calls, threads, retries, what is saved. In small `internal` files.
- The edge cases: no internet, permission refused, called twice, called before `init`, the SDK throws. Each rule gets a test.
- A call that can fail tells the screen or does nothing. It never crashes the app.

## 5. What the developer looks at

Tell them when you're done, in this order:

1. **It's plugged in:** `artisan list:modules` shows it, and what it uses.
2. **It turns off:** `ENABLED = false` in `config/<name>.kt`, and the app runs as before.
3. **It's proven:** the tests by name, and one you saw fail.
4. **It needs you:** accounts, keys, prices, texts, a test on a real phone.
5. **It can leave:** one front door, so taking it out is steps 1 to 11 backwards.

## Checklist

- [ ] No core module or command does it already
- [ ] Layer and name from §1; every row of §2 done, or "not needed" with a reason
- [ ] Screens import `<Name>` and nothing from the SDK; the app depends on `:core:platform:bootstrap` only
- [ ] No key, id or price in the code: the config or `ASK DEV`
- [ ] `artisan test`, `./gradlew :app:assembleDebug`, then `artisan check:health`
- [ ] README, `app_map.md` and `event.md` updated in the same change

## Gotchas

- **`Bootstrap.kt` is a file artisan refreshes.** Yours is edited now, so `project:update` leaves it and writes `Bootstrap.kt.new`
  when artisan's changes. Bring the new lines over, keep your step.
- **Forgot the `api(...)` line:** the module builds, and the app can't find `<Name>`.
- **Started in a screen, or in `App.kt`:** it works until a second screen needs it. The start is `Bootstrap`.
- **An SDK that starts itself** (a ContentProvider in its manifest) runs before your switch. Remove its initializer in the module's manifest.
- **A library that needs a newer compileSdk** fails the app's build, not the module's: build the app.

## Connected

| | |
|---|---|
| Start from | `artisan prompt "add a battery: <what it does>"` |
| Commands | `artisan find`, `artisan list:modules` |
| Prove it | `artisan test`, `./gradlew :app:assembleDebug`, `artisan check:health` |
| Next to it | [bootstrap.md](bootstrap.md), [container.md](container.md), [testing.md](testing.md), [app_map.md](app_map.md) |
