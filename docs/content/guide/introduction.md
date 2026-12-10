# Introduction

**kotlin-artisan** is a code generator for Android, run from the terminal. One command turns a new Android Studio
project into a whole app: nine core modules in three layers, a theme from one colour, four connected screens, and one
chain in `App.kt` that starts everything. Each module is the same in every app you make, so you set it up once and
then build your own screens.

```sh
artisan make:app --color blue     # a new Studio project becomes the whole app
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
| 🎨 **One colour, both modes** | Pick a brand colour. It stays the same in light and dark; only the surfaces change. |
| 🔁 **Kept up to date** | artisan's files carry a marker. Running a generator again updates the ones you didn't change and leaves a `.new` next to the ones you did. |
| 📱 **Phone switches for QA** | Dark mode, font scale, per-app language, screenshots, recordings, logcat, permissions: `artisan app:*`. |
| 🩺 **Checks** | Missing translations, events in code vs in `event.md`, release switches left on. |
| 🤖 **Made for AI agents too** | An `:ai` workspace with skills that explain how the app fits together, plus event docs and plans. |

## How to read these docs

::: steps
### Getting started
[Install it](#/guide/installation), then build [your first app](#/guide/first-app) in five minutes.

### Architecture
How the pieces connect: [the lifecycle](#/architecture/lifecycle) (what runs when the app starts),
[the structure](#/architecture/structure) (the layers and what each module owns), and [the conventions](#/architecture/conventions)
(a screen's four files, which files are yours).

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
