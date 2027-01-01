# Troubleshooting

::: demo
PhotoCraft's editor closes the moment it opens. Logcat says `Nothing bound for EditorRepository`. You find that line on this page, and the fix is one line of code.
:::

Something stopped, and there's a message. Each heading here is the part of a message that never changes, so press `/`
and paste the message, or type two or three of its words. Under it is why it happened, and the way out.

Not sure where to start? These two look for you. The first checks your computer, the second your project:

```sh
artisan doctor                 # Java, the Android SDK, adb, the phone, git
artisan check:health           # everything to fix in the app, the worst first
```

## Your computer and phone

### `artisan` isn't found

The installer put it on your PATH, and a terminal reads the PATH only when it opens. Open a new one. In Android Studio's terminal, restart
Studio. Still nothing? [Run the installer again](#/guide/installation).

### `adb not found on PATH`

Every `app:` command talks to the phone through adb. Android Studio has a copy, but your terminal doesn't know where. This finds it, or
installs one:

```sh
artisan setup
```

Then open a new terminal.

### `No device connected`

The cable is in, and the phone still has to agree. Turn on **USB debugging** in its developer options, unlock it, and accept the question
about your computer. Then look again:

```sh
adb devices                    # your phone, with the word "device" after it
```

`unauthorized` means the question is still waiting on the phone's screen.

### `Not inside an Android/Gradle project`

artisan looks for `settings.gradle` or `settings.gradle.kts` in this folder and the ones above it. Go to your project's folder, and run it again.

## Making things

### `No :core:platform:bootstrap here`

`make:feature` and `make:screen` build on the modules `make:app` writes, and this project doesn't have them. In an app you already had,
that's normal. [Add It to Your App](#/guide/existing-app) lists what works there.

### `make:app is for a fresh project`

`make:app` writes a whole app, so it stops before it can write over yours. In this project, add what you need instead:

```sh
artisan make:firebase
artisan make:ads
```

### `No google-services.json`

Firebase doesn't know your app yet. Download the file from the Firebase console, put it in the app module's folder (`app/`), and run this once
more, so it can add the Firebase plugins:

```sh
artisan make:firebase
```

### `failed (exit`

Gradle stopped, and artisan only passes it on. The reason is higher up: look for the first line that starts with `e:`, or for
`What went wrong`. It names the file and the line.

### I want it back the way it was

After a `make:` command, git is the way back. Commit before you run one, and the change is a diff of its own. After a
[`purge`](#/commands/tools#remove-what-artisan-made), artisan kept a copy of every file it touched:

```sh
artisan purge undo
```

## The app stops, or does nothing

### `Nothing bound for`

A screen asked the [container](#/architecture/container) for something, and no provider makes it. The message names the class. Add its line to
the module's `ServiceProvider`, and check that the provider is listed in `Providers.kt`:

```kotlin title="EditorServiceProvider.kt"
singleton<EditorRepository> { EditorRepositoryImpl(app) }
```

`artisan check:health` finds these before a user does, with the file and the line.

### `no screen for it`

You called `open(Routes.EDITOR)` and nothing happened. The app doesn't crash here. It writes this line in logcat and stays where it is. The
route has a name, but no screen:

```kotlin title="navigation/routes.kt"
Routes.EDITOR opens EditorActivity::class
```

`artisan route:list` shows every route and the screen it opens. If the log names a flag or a guard instead, the route works and
[one of its rules](#/architecture/navigation) kept it shut.

### An ad doesn't show

First, does a screen ask for it? Look at the last column:

```sh
artisan list:placements        # "nothing" under Used by: no screen shows it
```

Then ask the phone. Every step of an ad is an event, so open the screen and read along:

```sh
artisan app:logcat GlobalFirebaseEventNameTag
```

| You see | It means | Do this |
|---|---|---|
| `editor_native_fail` | Google had no ad, or the unit is wrong | Read its `error` |
| `editor_inter_skip` | The pacing said no | Read its `reason`: `gap`, `cooldown`, `max`, `premium` |
| `ads_disabled` | Ads are off in this build | `AdsConfig.ADS_ENABLED = true` |
| Nothing at all | The switch says no, or the call never runs | Look at its `show...` key in [Remote Config](#/integrations/remote-config) |

### `app:flag needs the debug build`

Android lets artisan change a [flag](#/architecture/flags) on the phone only in a debug build, and yours is a release. Put the debug build on it:

```sh
artisan app:install
```

If Android refuses because the signature is different, uninstall the app first. Its data on the phone goes with it.

## Updating

### `Still to merge, then delete the .new`

You changed a file, and so did artisan. Yours stayed, and the new version is next to it as `.new`. Take what you need from each one, delete
it, and say you're done:

```sh
artisan project:update --done
```

[Keep a Project Up to Date](#/recipes/update) goes through one, and your agent can do the merging.

### `newer than this one`

Somebody on your team updated the project with a newer artisan than yours. Get the same one:

```sh
artisan self:update
```

## Tests and releases

### `No build was made`

A test failed, or the code doesn't compile, so the release stopped before a user could find out. See which one:

```sh
artisan test
```

Your agent can take it from there: `artisan prompt tests` copies what failed, with the lines around it.

### `Logging guard:`

A release shouldn't print to logcat. The message lists each `file:line` with a `Log`, `println()` or `printStackTrace()`, and what to write
instead, like `logDebug`. Run the check alone until it's quiet:

```sh
./gradlew checkLogging
```

### `RELEASE GUARD: the config is not ready`

Only a warning: the build went on. But with these switches it isn't one for the Play Store, because it has test ads or the event box in it.
[Ship a Release](#/recipes/release) goes through each value.

### `No release key in`

A script or your agent ran the build, and the first time artisan has questions about the key. Answer them once, in your own terminal:

```sh
artisan make:apk --release
```

### `Put the key there, or delete`

`signing.properties` names a key that isn't in the `release/` folder. On a new computer that's normal, since git never had it. Copy the `.jks`
from your backup.

::: danger Don't make a new key for an app that's already out
Deleting `signing.properties` lets you create another key, and Play refuses an update signed with the wrong one. Find the old key first.
:::

### `Commit stopped by artisan`

The [git hook](#/guide/terminal) found an event or a translation that's missing. Each line above the message says which one. In a hurry? Git can skip the hook once:

```sh
git commit --no-verify
```

## Still stuck?

If the message makes no sense, ask artisan for the whole story. Set `ARTISAN_DEBUG`, and an unexpected error prints its stack trace:

```sh
ARTISAN_DEBUG=1 artisan make:ads                   # macOS, Linux
$env:ARTISAN_DEBUG = '1'; artisan make:ads         # Windows (PowerShell)
```

Then [open an issue](https://github.com/ravisorathiya/kotlin-artisan/issues) with the command, the message and what `artisan doctor` says. Take
out anything private first.

## From here

It runs again? Go back to where you were: [QA on a Phone](#/recipes/qa) if you were testing, [Ship a Release](#/recipes/release) if you were
on your way out. What each check looks at is on [Checks and Lists](#/commands/checks).
