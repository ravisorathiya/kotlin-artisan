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
`docs/content/architecture/philosophy.md`, and new work follows it. Before a new command or a first-party package:

- Can a name, a folder or a file type decide it? (`make:screen editor` decides five classes, a layout and the events.)
- Is there a default that works with no flag? A missing value is asked (`Ui.ask`, `Ui.pick`).
- Is there one obvious place for it, and one short call in the app? (`Ads.banner(this, AdPlacements.main, ...)`)
- Does it write files the app owns (no `artisan:managed` marker) only when they are missing?
- Is it an opinion the docs state, with its escape hatch? Say why in one line.

Welcome: a command that sets up a whole job, or a first-party package with an intuitive API and a wiring-guide page,
sent as a pull request (CONTRIBUTING.md has the steps).
