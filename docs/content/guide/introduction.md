# Introduction

**kotlin-artisan: the artisan for Android developers.** Batteries included, opinionated, on
[convention over configuration](#/architecture/philosophy). Laravel's ideas now run in PHP, Rust and Go; kotlin-artisan
brings them to Kotlin and Android. Learned from DHH and Taylor Otwell. Ideas and pull requests welcome.

::: tip A steering wheel for your code
Think of artisan as a steering wheel: you or your agent drive, and artisan keeps the code on one road.
[The Steering Wheel](#/guide/steering-wheel).
:::

Think of your last Android app. How many days went by before you wrote the first line that made it *that* app? Firebase, ads, a
splash, languages, dark mode: you've built them before, and you'll build them again.

**kotlin-artisan** does that part. It's a code generator for Android, run from the terminal. One command turns a new Android Studio
project into a whole app: a config module and eleven core modules in three layers, a theme from one colour, four connected screens, and one
chain, in `boot/`, that starts everything (`App.kt` is one line). Each module is the same in every app you make, so you set it up once and
then build your own screens.

```sh
artisan make:app --color blue     # a new Studio project becomes the whole app
artisan make:feature editor       # a feature module or screen, wired in with a route
artisan make:firebase             # or one piece at a time, in an existing app
artisan make:ads
artisan make:lang hi ar de        # every language at once
```

It's written in Kotlin and runs anywhere a JDK runs: Windows, macOS and Linux.

**Who it's for:** developers who know the basics of Android. artisan shapes a project as MVI-style screens in Clean-Architecture-style layers,
so a ViewModel, a state and a repository shouldn't be new to you. [Before You Start](#/guide/before-you-start) has the short list.

## Why it exists

A good Android architecture pays off for years: you find things, you test them, and a change stays small. It also asks for two things before it gives you anything back:

| It asks you to | Which means | With artisan |
|---|---|---|
| **Learn it** | Modules, a ViewModel, state and events, a container, routes. It takes months to know which goes where, and why. | You bring the concepts. Each piece is in its place from the first command, and artisan's own parts you learn by reading your app. |
| **Type it** | One new screen is five classes, a layout, a test and a route, before the first line that is yours. Then the next screen. | One command, the same every time. |

So people skip it. The first app gets everything in one Activity, and a year later nobody dares to touch it. That's not laziness: the price comes on day one, and the
reward comes much later.

**That's artisan's purpose: it takes the price away and leaves you the architecture.** The code it writes is yours, in your project, so nothing is hidden from you.

## Think it, then `artisan` it

Before you create a file by hand, ask artisan. There's a verb for most of what you do in a day:

| You want to | Type | For example |
|---|---|---|
| **Make** or scaffold something | `artisan make:` | `make:screen`, `make:feature`, `make:database`, `make:ads` |
| **See** what the app has | `artisan about` | `route:list`, `config:show`, `list:pipes`, `list:todo` |
| **Check** it before a commit | `artisan check:` | `check:strings`, `check:events`, `doctor` |
| **Try** it on a phone | `artisan app:` | `app:install`, `app:dark`, `app:shot`, `app:logcat` |
| [**Ship** it](#/recipes/build) | `artisan make:aab` | `bump`, `make:apk --release` |
| **Take it out** again | `artisan purge` | `purge ads`, `purge undo` |

Don't know the name? Type `artisan` and start typing what you want, or `artisan find dark`. Your agent works the same
way: after `artisan install:skills` its first rule is [artisan first](#/workspace/skills).

One string or one permission has no command, on purpose: that's a line of code, not a setup.

## Artisan pairs with your AI

**Artisan makes the base. Your agent adds the toppings.** The work that repeats in every app is a command, so your agent doesn't spend time and tokens on it. What makes it
*your* app is the part it gets.

| artisan | Your agent |
|---|---|
| Modules, wiring, names, languages, checks | The logic, the design, the words |
| The same result every time, and no tokens | A new idea every time |

They hand work to each other. A generator builds the empty screen, and one line gives it to your agent with the right files, rules and checks:

```sh
artisan make:feature gallery
artisan prompt gallery "show my photos in a grid"   # copied: paste it in your agent
```

You need neither to use the other. [You and Your Agent](#/workspace/agent) shows how they work together.

## What you get

Here's what you no longer build yourself:

| | |
|---|---|
| 🏗️ **A whole app** | Splash, Language, Main and Settings, wired to Firebase, every ad format, in-app update and review, saved settings, light and dark, 12 languages. |
| 🧱 **Modules in layers** | Foundation (helpers, prefs, theme, animation) → integration (Firebase, ads, Play) → platform (screen bases, the one init chain). The app depends on one of them. |
| 🧩 **Features and screens** | One app module or many. `make:feature` writes a feature module (or package) wired in with a route; `make:screen` writes one screen: Activity, ViewModel, State, Action, Event, layout, texts, events. |
| 🎨 **One colour, both modes** | Pick a brand colour. It stays the same in light and dark; only the surfaces change. |
| 🔁 **Kept up to date** | Artisan's files carry a marker. Running a generator again updates the ones you didn't change and leaves a `.new` next to the ones you did. |
| 📱 **Phone switches for QA** | Dark mode, font scale, per-app language, screenshots, recordings, logcat, permissions: `artisan app:*`. |
| 🩺 **Checks** | Missing translations, events in code vs in `event.md`, release switches left on. |
| 🤖 **Made for AI agents too** | `install:skills` gives Claude Code, Codex and Cursor a skill for each module the app has, and updating artisan updates them. [How the skills connect](#/workspace/skills). The `:ai` workspace adds plans and event docs. |

## How to read these docs

::: steps
### Getting started
[Install it](#/guide/installation). Do you have an app already? [Add artisan to it](#/guide/existing-app), one module at a time.

### Build PhotoCraft
[Five short steps](#/build/) build one real app, a photo editor: screens, ads, events, a signed release. Every other
page uses the same app, so its examples are code you've already written.

### Architecture
Start with [the building blocks](#/architecture/building-blocks): the problem each piece solves, and where your code
goes. Then how they connect: [the lifecycle](#/architecture/lifecycle) (what runs when the app starts),
[the structure](#/architecture/structure) (the layers and what each module owns), and [the conventions](#/architecture/conventions)
(a screen's five files, which files are yours).

### The basics and the integrations
One page per module: screens, theme, animation, preferences, helpers, languages; then Firebase, ads and the
Play Store. Each page follows the same order: what it is, how it connects, how to use it, how to configure it.

### Recipes and reference
Whole jobs (ship a release, QA on a phone, keep a project up to date), then every command.
:::

## Requirements

- **The basics of Android**: [what to know first](#/guide/before-you-start).
- **Java 17+.** Android Studio's bundled JDK works.
- **adb**, for the phone commands (`app:*`). It comes with the Android SDK's platform-tools.
- A Gradle project. Commands that don't need one (`doctor`, `setup`, `self:update`) work anywhere.
