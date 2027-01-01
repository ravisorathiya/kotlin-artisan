<p align="center">
  <a href="https://github.com/ravisorathiya/kotlin-artisan"><img src=".github/assets/banner.png" alt="kotlin-artisan: type a word, your Android project does the rest" width="100%"></a>
</p>

<p align="center">
  <a href="https://github.com/ravisorathiya/kotlin-artisan/releases/latest"><img src="https://img.shields.io/github/v/release/ravisorathiya/kotlin-artisan?style=flat-square&color=10b981&label=release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-8b5cf6?style=flat-square" alt="MIT license"></a>
  <img src="https://img.shields.io/badge/Java-17%2B-0ea5e9?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17+">
  <img src="https://img.shields.io/badge/Windows%20%C2%B7%20macOS%20%C2%B7%20Linux-334155?style=flat-square" alt="Windows, macOS, Linux">
</p>

<p align="center">
  <b><a href="https://ravisorathiya.github.io/kotlin-artisan/">Documentation</a></b> ·
  <a href="#install">Install</a> ·
  <a href="#how-it-works">How it works</a> ·
  <a href="#ai-agents">AI agents</a> ·
  <a href="#commands">Commands</a>
</p>

# kotlin-artisan

**The artisan for Android developers.** Batteries included, opinionated, on
[convention over configuration](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/philosophy). Laravel's
ideas now run in PHP, Rust and Go; kotlin-artisan brings them to Kotlin and Android. Learned from DHH and Taylor
Otwell. Ideas and pull requests welcome. Made by [@ravi__sorathiya](https://x.com/ravi__sorathiya).

> **A library hugs you, then it squeezes. artisan hands you the keys.**
> [Why it's not another library](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/not-a-library)
> · [Why it doesn't reinvent Android](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/dont-reinvent)

**A code generator for Android apps, in your terminal.** One command writes a whole setup (a module and its
wiring) into your project, the way you'd copy it from your last app, but without the copying.

- `make:app`: a new Android Studio project becomes a full app: core modules, a theme from one colour, Splash,
  Language, Main and Settings.
- `make:feature` / `make:screen`: a new feature module or screen, wired in with a route.
- `make:firebase`, `make:ads`, `make:lang`: Firebase, every ad format, every language.
- `prompt`: copies a prompt for your coding agent, with the files, skills and checks of the job.
- `install:skills`: teaches your coding agent (Claude Code, Codex, Cursor) how the generated app works.

> **artisan pairs with your AI.** artisan makes the base, your agent adds the toppings: what repeats in every app
> is a command, and what makes it *your* app goes to the agent.
> [You and your agent](https://ravisorathiya.github.io/kotlin-artisan/#/workspace/agent)

**artisan first.** Want to make, see, check, ship or remove something? Type `artisan` and say what you want, or
`artisan find <words>`. Your agent gets the same rule from `install:skills`.

Plus phone switches for QA (`app:dark`, `app:shot`, `app:logcat`...) and project checks (`check:strings`,
`check:events`). Kotlin, Java 17+, Windows, macOS and Linux.

<p align="center">
  <img src=".github/assets/app.svg" alt="artisan app: a numbered picker of every phone command" width="49%" align="top">
  <img src=".github/assets/strings.svg" alt="artisan check:strings: missing translations per module and language" width="49%" align="top">
</p>

## Who it's for

Developers who know the basics of Android. artisan shapes a project as MVI-style screens in Clean-Architecture-style
layers, so a ViewModel, a state and a repository shouldn't be new to you. Not there yet?
[Before You Start](https://ravisorathiya.github.io/kotlin-artisan/#/guide/before-you-start) says what to learn first, and where.

## Install

**Windows (PowerShell)**
```powershell
irm https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.ps1 | iex
```

**macOS / Linux**
```sh
curl -fsSL https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.sh | sh
```

Open a new terminal and run `artisan doctor`. It needs Java 17+ and, for the phone commands, `adb`. Android Studio
has both; `artisan setup` puts them on your PATH. More: [Installation](https://ravisorathiya.github.io/kotlin-artisan/#/guide/installation).

**Updating:** `artisan self:update`, then `artisan project:update` in each project: it refreshes what artisan made, keeps your
edits, and gives your agent the notes for the rest ([how](https://ravisorathiya.github.io/kotlin-artisan/#/recipes/update)). artisan also tells you when a new release is out, and asks "Update first?"
before a generator, so you never generate with old templates.

## How it works

Run artisan anywhere inside your Android project. It finds the modules, the app, the package and your build style
(Kotlin or Groovy DSL, version catalog or not) by itself.

**1. Start an app.** Create an "Empty Views Activity" project in Android Studio, then:

```sh
artisan make:app          # asks for one brand colour, then one module or many
```

You get `:config` (every switch) and 12 core modules by layer (foundation, integration, platform), Firebase, ads, Play update and review, a theme
for light and dark, 4 connected screens with their tests, a one-line `App.kt` (`Bootstrap.inject(this)`, the start in `boot/`, one file per concern) and the `:ai` workspace. It ends with a build.
Walk-through: [Your first app](https://ravisorathiya.github.io/kotlin-artisan/#/guide/first-app).

**2. Add features and screens.**

```sh
artisan make:feature editor   # :feature:editor: Activity, ViewModel, State, Action, Event, layout, route
artisan make:feature gallery --layers   # feature/gallery/: :presentation, :domain and :data side by side
artisan make:screen preview   # one screen in the module you pick
```

Each screen comes with its manifest entry, its texts in every language, its analytics events and its tests. With `--layers` there is a
fake repository too, so the tests need no phone and no internet. In a multi-module
app, other modules open the feature with `open(Routes.EDITOR)`. Guide: [Modules and Features](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/modules).

**3. Add a setup to any project** (it doesn't have to come from `make:app`):

| Command | What it writes | Guide |
|---|---|---|
| `make:firebase` | `:core:integration:firebase`: events, Crashlytics, Performance, Remote Config from one-line keys, logging, the [Event Box](https://github.com/JpOriginDev/event-box) by Jaydeep Patel | [Firebase](https://ravisorathiya.github.io/kotlin-artisan/#/integrations/firebase) |
| `make:ads` | `:core:integration:ads`: banner, native, interstitial, app open, splash, exit sheet, GDPR, More Apps fallback. One line per placement | [Ads](https://ravisorathiya.github.io/kotlin-artisan/#/integrations/ads) |
| `make:network` | `:core:foundation:network`: Retrofit, OkHttp, Gson, coroutines; `safeCall { }` never crashes, retries, knows "no internet". More Apps uses it | [Network](https://ravisorathiya.github.io/kotlin-artisan/#/basics/network) |
| `make:database` | `:core:foundation:database` (Room): asks the name, the tables and their columns. One entity and DAO per table, ONE database for the app (a container singleton). Again: new tables, with their migration | [Database](https://ravisorathiya.github.io/kotlin-artisan/#/basics/database) |
| `make:lang [codes]` | Every string in 11 languages (or the ones you name) and the Android 13 locale config | [Languages](https://ravisorathiya.github.io/kotlin-artisan/#/basics/languages) |

**Every switch in one folder.** Like Laravel's `config/`, the app's switches live in `:config`, one
file per concern: `app.kt` (the two release flips), `ads.kt`, `splash.kt`, `language.kt`, `anim.kt` and more. Change
one line, build: `LanguageConfig.LOADER = LangLoader.NONE`, `SplashConfig.MIN_MILLIS = 2000L`. Guide:
[The Config Folder](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/configuration).

**Dependencies by hand, like Laravel's container.** No Hilt, no Koin. Each data module binds what it makes in its own
`ServiceProvider` (`singleton<EditorRepository> { EditorRepositoryImpl(app, get()) }`), `Providers.kt` lists them
(artisan adds the line), and `boot/AppBoot.kt` boots them once. A screen passes `Container.get()` to its ViewModel; a test passes
a fake. Guide: [The Container](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/container). To change what's
behind an interface with one line: [Swap a Driver](https://ravisorathiya.github.io/kotlin-artisan/#/architecture/drivers).

**4. Keep it current.** Run a generator again after an artisan update: it refreshes the files artisan owns and
never touches the ones your app owns. `artisan purge <name>` takes a setup out again; `artisan purge undo` brings it
back.

**5. See it, check it, test it.** `app:dashboard` shows the whole app on one page: screens, routes, modules, ads, events, and what to
fix first. [Try it on a demo app](https://ravisorathiya.github.io/kotlin-artisan/demo/dashboard/), or read
[See Your Whole App](https://ravisorathiya.github.io/kotlin-artisan/#/recipes/dashboard).

[![The dashboard of a demo app: a map of its screens with arrows between them](docs/assets/dashboard.webp)](https://ravisorathiya.github.io/kotlin-artisan/demo/dashboard/)

```sh
artisan app:dashboard     # the app on one page in your browser (--watch keeps it up to date)
artisan test              # the tests that came with the code, by feature: passed, failed and why
artisan check:health      # everything to fix, the worst first
artisan check:strings     # missing translations, per module and language
artisan check:events      # analytics events in code vs. event.md
artisan app:install       # build, install and launch on the phone
artisan app:dark on       # dark mode on the phone (app:font 1.3, app:rotate land, app:lang ar...)
artisan app:shot          # screenshot
```

### Build and install

```sh
artisan make:apk --release   # or --debug
artisan make:aab --release   # the bundle for Play, + a universal APK to install
```

Then look in `ai/src/main/java/ai/release/`: `<YourName>_<App>_v_<versionName>_<DD_MM_YYYY>.apk`, signed. The first release asks
your name and creates a key (or copies yours in). After that it's one line, and it offers to install the build on the connected
phone. The signing config and the app's ProGuard (R8) rules are written when the app has none. Git ignores the key, the passwords
and the builds, so back up the key yourself. [The whole walk](https://ravisorathiya.github.io/kotlin-artisan/#/recipes/build).

## AI agents

artisan is built for coding agents as much as for people. Update artisan and your agent's skills follow:
[how the skills connect](https://ravisorathiya.github.io/kotlin-artisan/#/workspace/skills).

**A command builds it. A prompt hands it over. A skill does it your way. A check proves it.** Each one names the next:

```sh
artisan make:feature gallery                       # the screen, wired in and empty
artisan prompt gallery "show my photos in a grid"  # its files, skills and checks, copied for your agent
artisan prompt ads                                 # or what is wrong with the ads, and the fix
artisan prompt tests                               # or what failed in the last artisan test
artisan list:cases search                          # the edge cases to get right, 207 in 15 areas
artisan make:cases phone_call                      # and the ones of your kind of app
```

A new app from `make:app` has all of this: its `CLAUDE.md` and `AGENTS.md` say what artisan is, so your agent looks for a command first, reads the
edge cases before it builds a feature, and keeps the plans itself. In an app you already have:

```sh
artisan install:skills    # skills for Claude Code, Codex and Cursor, for the modules this project has
artisan make:ai           # the :ai workspace: plans, events sheet, release folders, the same skills
```

| Agent | Where `install:skills` writes |
|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md`, and a part of `CLAUDE.md` |
| Codex and other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md`, listed in `AGENTS.md` |
| Cursor | `.cursor/rules/artisan-<name>.mdc` |

- One skill per area the project has: placing an ad, adding a screen or feature, Firebase keys, logging, theme,
  permissions, crash fixes, and an `artisan` skill that tells the agent which generator to run instead of
  hand-writing code.
- And the jobs that break apps: updating libraries and the toolchain without breaking the build, `@Keep` on classes
  read by reflection, Remote Config values that can't crash the app, a release build, ViewModel tests.
- They stay current: generators refresh them, and a skill you edited is kept (the new text goes next to it as `.new`).
- When an agent runs artisan, tables print as compact tab-separated rows, and every value can be passed on the
  command line.

More: [AI workspace](https://ravisorathiya.github.io/kotlin-artisan/#/workspace/ai).

## Commands

<!-- commands:all -->

| To | Run `artisan ...` |
|---|---|
| **Build the app** | `make:app` · `make:feature` · `make:screen` · `make:pipe` · `make:guard` |
| **Add a service** | `make:firebase` · `make:ads` · `make:network` · `make:database` · `make:lang` |
| **Ship it** | `make:apk` · `make:aab` · `bump` |
| **Plan the work** | `make:ai` · `make:cases` · `make:plan` · `make:version` · `make:phase` · `make:bug` · `make:bundle` |
| **Run and watch** | `app:install` · `app:logcat` · `app:mirror` · `app:clean` |
| **Capture** | `app:shot` · `app:record` · `app:demo` |
| **Change how it looks** | `app:dark` · `app:light` · `app:font` · `app:rotate` · `app:lang` |
| **Test a flow** | `app:open` · `app:text` · `app:flag` · `app:grant` · `app:revoke` · `app:reset-perms` · `app:clear` |
| **Before you ship** | `test` · `check:health` · `check:strings` · `check:events` · `check:skills` · `check:staged` · `config:show` · `list:verify` |
| **See what's there** | `app:dashboard` · `list:screens` · `route:list` · `list:modules` · `list:bindings` · `list:pipes` · `list:placements` · `list:keys` · `list:cases` · `list:todo` · `list:plans` |
| **Keep files in sync** | `plan:set` · `plan:sync` · `event:sheet` · `event:box` |
| **Tidy the notes** | `check:links` · `check:assets` · `del:asset` |
| **In the browser** | `open:firebase` · `open:play` · `open:admob` · `open:report` |
| **On your computer and phone** | `open:studio` · `open:folder` · `open:app` |
| **Find your way** | `find` · `list` · `about` · `status` · `stats` · `version` |
| **Set up this computer** | `setup` · `doctor` · `completion` · `hotkeys` · `self:update` |
| **Work with your agent** | `prompt` · `install:skills` |
| **Set up a project** | `init` · `hooks` · `project:update` · `purge` |

<!-- /commands -->

`artisan list` shows them all; `artisan <command>` with a value left out asks for it; plain `artisan` searches as
you type. Flags: `-y` answers yes, `-v` shows details. Every command with an example: [Commands](https://ravisorathiya.github.io/kotlin-artisan/#/commands/).
Settings (`artisan.json`, environment variables): [Configuration](https://ravisorathiya.github.io/kotlin-artisan/#/guide/configuration).

## Contributing

Issues and PRs welcome. See [CONTRIBUTING.md](CONTRIBUTING.md). If artisan saves you time, a ⭐ helps other Android
devs find it.

## License

[MIT](LICENSE) © 2026 ravisorathiya
