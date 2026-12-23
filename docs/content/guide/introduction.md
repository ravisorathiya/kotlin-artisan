# Introduction

**kotlin-artisan: the artisan for Android developers.** What `php artisan` is to Laravel, built the Android way,
opinionated, on [convention over configuration](#/architecture/philosophy), learned from DHH and Taylor Otwell. Ideas
and pull requests welcome.

::: tip A steering wheel for your code
Think of artisan as a steering wheel: you or your agent drive, and artisan keeps the code on one road.
[The steering wheel](#/guide/steering-wheel).
:::

**kotlin-artisan** is a code generator for Android, run from the terminal. One command turns a new Android Studio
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

## What you get

| | |
|---|---|
| 🏗️ **A whole app** | Splash, Language, Main and Settings, wired to Firebase, every ad format, in-app update and review, saved settings, light and dark, 12 languages. |
| 🧱 **Modules in layers** | foundation (helpers, prefs, theme, animation) → integration (Firebase, ads, Play) → platform (screen bases, the one init chain). The app depends on one of them. |
| 🧩 **Features and screens** | One app module or many. `make:feature` writes a feature module (or package) wired in with a route; `make:screen` writes one screen: Activity, ViewModel, State, Action, Event, layout, texts, events. |
| 🎨 **One colour, both modes** | Pick a brand colour. It stays the same in light and dark; only the surfaces change. |
| 🔁 **Kept up to date** | artisan's files carry a marker. Running a generator again updates the ones you didn't change and leaves a `.new` next to the ones you did. |
| 📱 **Phone switches for QA** | Dark mode, font scale, per-app language, screenshots, recordings, logcat, permissions: `artisan app:*`. |
| 🩺 **Checks** | Missing translations, events in code vs in `event.md`, release switches left on. |
| 🤖 **Made for AI agents too** | `install:skills` gives Claude Code, Codex and Cursor a skill for each module the app has, and updating artisan updates them. [How the skills connect](#/workspace/skills). The `:ai` workspace adds plans and event docs. |

## How to read these docs

::: steps
### Getting started
[Install it](#/guide/installation).

### Build PhotoCraft
[Five short steps](#/build/) build one real app, a photo editor: screens, ads, events, a signed release. Every other
page uses the same app, so its examples are code you've already written.

### Architecture
How the pieces connect: [the lifecycle](#/architecture/lifecycle) (what runs when the app starts),
[the structure](#/architecture/structure) (the layers and what each module owns), and [the conventions](#/architecture/conventions)
(a screen's five files, which files are yours).

### The basics and the integrations
One page per module: screens, theme, animation, preferences, helpers, languages; then Firebase, ads and the
Play Store. Each page follows the same order: what it is, how it connects, how to use it, how to configure it.

### Recipes and reference
Whole jobs (ship a release, QA on a phone, keep a project up to date), then every command.
:::

## Requirements

- **Java 17+.** Android Studio's bundled JDK works.
- **adb**, for the phone commands (`app:*`). It comes with the Android SDK's platform-tools.
- A Gradle project. Commands that don't need one (`doctor`, `setup`, `self:update`) work anywhere.
