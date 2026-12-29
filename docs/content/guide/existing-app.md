# Add Artisan to Your App

You have an app, it has users, and a tool wants to write into it. The fair question is: what will it touch?

Less than you'd think. An artisan module arrives in a folder of its own, `core/`, and the rest of your app gets a line here
and there. `git diff` shows every one of them, and one command takes it all out again. This page shows what works in an app
artisan didn't make, and how to try it without risk.

## What works in your app

Not everything does. Some commands build on the modules that only `make:app` writes, and `make:app` wants an empty project.
Better to know that before you install anything:

| You want to | Command | In your app |
|---|---|---|
| Try the app on a phone | [`app:install`, `app:dark`, `app:lang`, `app:logcat`](#/commands/phone) | Yes, and it changes no file |
| Find missing translations, TODOs | [`check:strings`, `list:todo`, `about`](#/commands/checks) | Yes, and it changes no file |
| Add every language | [`make:lang`](#/basics/languages) | Yes |
| Events, crashes, Remote Config | [`make:firebase`](#/integrations/firebase) | Yes |
| Every ad format | [`make:ads`](#/integrations/ads) | Yes, after `make:firebase`. You add its start line to your `Application`, and it prints that line for you |
| Call your server | [`make:network`](#/basics/network) | Yes |
| Screens, routes, guards, pipes | `make:feature`, `make:screen`, `make:guard`, `make:pipe` | No: they build on `make:app`'s core modules |
| A database | `make:database` | No: it needs a multi-module `make:app` project |

A command that can't work says so and stops, before it writes anything:

```text
$ artisan make:feature editor
error: No :core:platform:bootstrap here: make:feature and make:screen build on make:app's core modules.
```

## Try it without risk

Ten minutes on a branch tell you more than any page here.

::: steps
### Start with commands that only read

Nothing to undo, and they're useful on the first day:

```sh
artisan about                  # the app, its version, its build
artisan check:strings          # what's not translated, per module and language
artisan app:dark on            # your app in dark mode, on the phone
```

Want to see the app instead of reading lists? [`artisan app:dashboard`](#/recipes/dashboard) draws its screens and modules on one page. It
needs a small `:ai` folder for that page, so run `artisan make:ai` first, on the branch of the next step.

::: agent
A long list in an old app? Pick one part, and let your agent start there:

```sh
artisan prompt languages
```
:::

### Make a branch

From here on, files change. A clean branch makes every change easy to see, and easy to throw away:

```sh
git switch -c try-artisan
```

### Add one module

Firebase is the usual first one, because the ads need it too:

```sh
artisan make:firebase
```

It fetches the newest versions, writes the module and compiles it. If the newest Firebase was built with a newer Kotlin than
yours, it takes the newest one that fits and tells you.

### Read the diff

This is the moment to be strict. Commit nothing until you've seen it:

```sh
git status
git diff
```

The new folders are `core/` and `config/`, plus a small `artisan.json`. In your own files, you'll find this and no more:

| File | What was added |
|---|---|
| `settings.gradle.kts` | An `include` per module, and JitPack |
| `build.gradle.kts` | The Android library plugin, if you didn't have it |
| `app/build.gradle.kts` | The dependency, and one `apply(from = ...)` line with the release checks |
| `gradle/libs.versions.toml` | The libraries. One you already had only ever moves up |
| Your `Application` class | `Analytics` and its settings, in `onCreate()` |

### Build it, then decide

Build the app the way you always do. Happy? Commit the branch. Not for you? Throw the branch away, or ask artisan to take
the module out:

```sh
artisan purge firebase         # shows everything first, then asks
```

If you've used it in your code by then, it removes nothing and lists each line that still does. And `artisan purge undo`
puts everything back.
:::

## What can surprise you

Five things we'd want to be told:

- **A bubble floats over your app.** It's the event box: every event you log shows up in it. It's for you and your testers, so
  set `EVENT_BOX` to `false` in `config/app.kt` before a release, or now if it's in your way.
- **Your release build may stop.** The module's release check fails on `import android.util.Log`, `printStackTrace()` and
  `println()` in your code. It lists each line, and `./gradlew checkLogging` shows them today. Not ready to clean up? Set
  `FAIL_RELEASE_ON_RAW_LOGS` to `false` in `config/logging.kt`, and it only warns.
- **You have a `firebaseEvent` function already.** Then `make:firebase` stops: it won't add a second one beside yours.
- **There's no `google-services.json`.** The code compiles, but Firebase stays silent. artisan leaves the plugins out and
  says which to add once the file is there.
- **A few lines stay after a purge**: JitPack, `artisan.json`, a plugin line and an unused library or two. It keeps what
  something else may need by now.

## What it affects

Only what you call. The module starts with your `Application`, and after that it waits. Apart from the bubble, no screen
looks different, and no ad shows until a line of yours asks for one. Your architecture stays what it is, with one module or thirty.

## From here

[Firebase](#/integrations/firebase) shows the first event, and [Ads](#/integrations/ads) the first banner. When a new artisan
comes out, [Keep a Project Up to Date](#/recipes/update) brings those modules along and leaves your edits alone.

And for the next app, the one that's still an idea: [start it with `make:app`](#/guide/first-app), and everything in that table
says yes.
