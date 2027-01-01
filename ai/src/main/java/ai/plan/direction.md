# Direction: artisan is a code generator

Decided by the user on 2026-12-02. Read this before planning a new command or a docs page.

## What artisan is for

artisan generates **whole setups** for an Android app and wires them in. That's the setup a developer would
otherwise copy from their last app and adjust by hand, every time. The reference examples:

- `make:firebase`: one `:core:firebase` module with the BOM, `firebaseEvent`, Crashlytics, Remote Config from
  one-line keys (`AdsConstant`), logging, the Event Box, and the `ENABLE_EVENT_BOX` / `ENABLE_LIVE_AD` switches.
  It's wired into every Android module.
- `make:ads`: every ad format with the More Apps fallback, keys in `AdsConstant`, one call per placement.
- `make:lang`: 11 languages with every string, and the Android 13 locale config.

## Who artisan is for (2027-01-01)

Developers who know the basics of Android, not beginners (the user). You need a decent base to use it: ViewModel, state, actions, a repository,
passing dependencies in. Nobody has to know everything.

- The shape is MVI-style screens in Clean-Architecture-style layers. Every new generator keeps to it.
- Docs explain artisan's own parts fully (House Rules, the pipeline, the Container, routes) and link out for Android basics.
- The tone is honest, never insulting: say what to know and where to learn it.
- The friendly explanations stay (House Rules, The Screen Cycle). They teach artisan's way, not Android from zero.
- The page: `docs/content/guide/before-you-start.md`.

## The test for a new command

A new command belongs in artisan when it does at least one of these:

- It sets up a whole piece of an app: a module, a library with its wiring, a config across files.
- It wires that piece into the app's modules, in the project's own style (Kotlin or Groovy DSL, catalog or not).
- It removes a repeated, error-prone setup the user does in every app.

It doesn't belong when it adds or edits **one item**: one string, one event row, one screen, one permission. The
developer writes those in the code; checks (`check:strings`, `check:events`) keep them honest. That's why 0.21.0
removed `make:string`, `make:event`, `make:screen` + `stub:publish` and `make:permission`.

**Screens and features are setups (2026-12-12, 0.25.0).** `make:screen` and `make:feature` came back: a screen
is now five classes (Activity, ViewModel, State, Action, Event), a layout with ViewBinding, the manifest entry, its
texts in every language and its events; a feature is a module wired in with a route. That's a whole setup, not one
item. One string or one event row still isn't a command.

What stays besides the generators, because people use it every day:

- the phone switches for QA (`app:`);
- the checks (`check:`, `list:`, `doctor`);
- the workspaces (`make:ai`, notes);
- `purge`, which undoes what a generator wrote.

## A generated module's API

- **Intuitive, little to learn.** The app makes one short call per use (`Ads.banner(this, AdPlacements.main,
  binding.flAd)`), and the module hides the rest: keys, switches, fallback, loading UI, events and lifecycle.
- **Powerful when needed.** Defaults that work out of the box; an optional parameter or a remote key for the
  unusual case, off by default.
- **One place per concern.** Keys in `AdsConstant`, settings in `DebugConfig`, placements in one file. A screen never
  copies load or fallback code.
- **Re-running the generator updates it.** The files artisan owns are refreshed; the files the app owns
  (`AdsConstant` values, `AdPlacements.kt`) are never overwritten.

## A module's docs page is a wiring guide

Every page in `docs/content/modules/` (and the README section that points at it) follows this order:

1. **What it sets up.** One paragraph and the file tree.
2. **Run it.** The command and its options.
3. **What it changed in your project.** Settings, build files, catalog, manifest, Application class.
4. **Wire it.** Numbered steps with the code to paste, in the order you do them: where `init` goes, the first
   placement or key, the switch for the release.
5. **How it works.** The switches, the Remote Config flow, the guards. Enough to debug it.
6. **Takeaways.** Three to five lines to remember (e.g. "a new remote key is one line in AdsConstant").
7. **Remove it.** `artisan purge <name>`.

A reader should be able to wire the module by following the page from top to bottom, without opening the code.

## Convention over configuration (2026-12-14)

artisan is opinionated on purpose, in the school of DHH (Rails) and Taylor Otwell (Laravel): the docs say so in
`docs/content/architecture/philosophy.md`, and new work follows it. Before a new command or a first-party module:

- Can a name, a folder or a file type decide it? (`make:screen editor` decides five classes, a layout and the events.)
- Is there a default that works with no flag? A missing value is asked (`Ui.ask`, `Ui.pick`).
- Is there one obvious place for it, and one short call in the app? (`Ads.banner(this, AdPlacements.main, ...)`)
- Does it write files the app owns (no `artisan:managed` marker) only when they are missing?
- Is it an opinion the docs state, with its escape hatch? Say why in one line.

Welcome: a command that sets up a whole job, or a first-party module (generated, never a library) with an intuitive API and a wiring-guide page,
sent as a pull request (CONTRIBUTING.md has the steps).

## Don't reinvent Android (2026-12-28)

Use what Android has, and set up the tool that does one job well (Event Box, Room, Retrofit). Generate the wiring, never a rename or a copy. The docs call the
opposite **No-Purpose Code**: fancy syntax that solves no real issue. artisan is strictly against it; its boilerplate always has a purpose.

- Android's names stay: `onCreate`, never an `initView()`. A base class never asks for a method a screen would leave empty.
- A helper does something Android doesn't (`open(Routes.X)` across modules), or it isn't written.
- No global flags (`isFromSplash`). Every answer has one address: `AppPrefs`, `:config`, the screen's State, an extra, a guard.
- Never take the framework's freedom away. Plain Android must always work next to a generated helper: a door, not a wall.
- People copy what is already there. What artisan generates is the example every later screen follows, so it must be the good one.
- A little boilerplate is fine when it's the same in every screen. Clever code that differs per screen isn't.
- The page: `docs/content/architecture/dont-reinvent.md`.

## Batteries included, one way to swap (2026-12-24)

The user's direction: kotlin-artisan works in Laravel's fashion. The common setups are in the box, and there is one
specific way to wire, adjust or swap a thing (a database, a payment package...), the same for the tenth as for the first.

- The mindset: learn from how great minds solved it in their stack, and apply it to any software (mobile, web, ...),
  built the platform's own way. AI lowered the language barrier, so proven ideas can move to Android. The goal is
  developer happiness.
- **Never a library.** Improve artisan instead: convention first, plain generated code the app owns, an override where
  it's needed. The app must never depend on an artisan runtime, and a new module adds an outside library only when the
  job needs it (an ad SDK for ads). A library for its own sake doesn't last; a convention scales.
- **artisan first.** The first thing a developer or an agent thinks of to make, scaffold, show, check or manage
  something. A new command is easy to find (`artisan find`), and is listed in the `artisan` skill template.
- The way: an interface in `:domain`, a class per driver in `:data`, a `DRIVER` line in `:config`, a binding in the
  provider. The page: `docs/content/architecture/drivers.md`.
- A new module around an outside SDK is planned with this in mind: the SDK's types stay inside its driver.
- Docs only so far. No generator writes drivers, and ads and database are not swappable with one line; the docs say so.
- Laravel is PHP, Rust and Go now (the last two in beta since December 2026). `php artisan` is Laravel PHP's command;
  Rust and Go use `laravel`. Never imply that Laravel endorses us.
