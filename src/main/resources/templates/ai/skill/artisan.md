# Skill: Use artisan in this project

This Android app was set up with **artisan**, a command-line tool that generates whole setups (a module and its
wiring) and checks the project. **artisan first:** when the task is to make, scaffold, show, check, manage or remove
something, look for a command before you write it by hand. A generator writes the files the same way every time and
wires them in; hand-written copies drift.

1. `artisan find <words>` (`artisan find database`) searches the commands; `artisan list` shows them all.
2. A command fits: run it, then fill in what is special to this app.
3. Nothing fits: write it by hand, in the shape the area's skill describes. Never invent a command.

**The loop this app works in.** A command builds it (`make:*`). A prompt hands it over (`artisan prompt`: the files, the skills and the
checks for one job). A skill says how this app does it. A check proves it (`check:*`). Asked to work on a screen without its files in
the message? Run `artisan prompt <screen>` first and read what it prints: it costs less than searching. Each skill ends with
**Connected**: where to start, its commands, its check, and the skills next to it.

Run `artisan <command>` with a value left out to have it ask. When the output
goes to an agent it prints compact tab-separated rows (`== Title ==`, a header line, the rows). To read it with code, add `--json` to a
`list:` or `check:` command, `about`, `status`, `config:show` or `route:list`: `{"command", "error", "tables": [{"title", "rows"}], "notes"}`.

## 1. Generate, don't hand-write

| You need | Run | Then |
|---|---|---|
| A whole app from a new Studio project | `artisan make:app --color <name> --multi` | build your screens on it |
| A new screen (Activity, ViewModel, State, Action, Event, layout, manifest, texts, events) | `artisan make:screen <Name>` | fill in the ViewModel and layout (see the feature skill) |
| A new feature module wired in with a route | `artisan make:feature <name>` | open it from another screen through its route |
| A new screen behaviour (Back, PiP, privacy, a window flag) that screens turn on with `screenConfig.copy(...)` | `artisan make:pipe <name>` (`artisan list:pipes` first) | fill the branches in its pipe (see the screen-pipeline skill) |
| A question asked before a screen opens (premium, signed in) | `artisan make:guard <name> --on <routes>` | write its answer in the guard |
| Data kept on the phone (Room tables, DAOs, migrations) | `artisan make:database` | a repository takes the DAO (see the database skill) |
| Calls to a server (Retrofit, retries, no-internet) | `artisan make:network` | a repository uses `safeCall { }` (see the network skill) |
| The Firebase module (events, Crashlytics, Remote Config keys) | `artisan make:firebase` | keys go in `AdsConstant` |
| The ads module (every format, More Apps fallback) | `artisan make:ads` | one line per placement in `AdPlacements.kt` |
| Every language with every string | `artisan make:lang [codes]` | |
| The `:ai` agent workspace (plans, events sheet, skills) | `artisan make:ai` | |
| The edge cases of this kind of app (phone calls), on top of the common ones | `artisan make:cases phone_call` | edge-cases |

Re-running a generator **updates** the files artisan owns and never overwrites the ones the app owns
(`AdsConstant` values, `AdPlacements.kt`, `Routes.kt`, `Bootstrap.kt`, `app_colors.xml`). So after an artisan update,
run `artisan project:update` instead of editing generated files by hand.

Don't add a command for one item: one string, one event row or one permission is written in the code, and the
checks below keep it honest.

## 2. Look before you change

| To see | Run |
|---|---|
| The app at a glance: version, SDKs, core modules, features, routes, providers, release state | `artisan about` |
| Every switch in the config folder and its value; what a release still needs | `artisan config:show [file]` |
| One screen before you work on it: its files, route, events, ads, the skills for it | `artisan prompt <screen>` |
| Every screen: module, route, layout, ViewModel, events, ads, the screens it opens | `artisan list:screens` |
| The module graph: what each uses, what uses it, circles | `artisan list:modules` |
| What the container binds, its provider, and who asks for it | `artisan list:bindings` |
| Every ad placement and where it shows; every Remote Config key | `artisan list:placements`, `artisan list:keys` |
| Every route, the Activity it opens and its module | `artisan route:list` |
| Every screen pipe, its setting and the screens that set it | `artisan list:pipes` |
| The edge cases of what you build, by area or by words | `artisan list:cases search` |
| The feature flags and the phone's overrides | `artisan config:show features`, `artisan app:flag` |

Read these instead of guessing from memory: they read the code each time. In an app you don't know, start with
`artisan list:screens` and `artisan check:health`. The developer sees the same as a page with `artisan app:dashboard`
(`--no-open` when you run it); its folder `dashboard/` is generated and git-ignored, never edit it.

## 3. Check before a commit

| Check | Run |
|---|---|
| It still works: every test, by feature | `artisan test`, `artisan test <feature>` |
| Why a test failed: the values, the line, the files | `artisan prompt tests` |
| Everything at once, the worst first | `artisan check:health` |
| How to fix them: file, line, old and new code, what to ask the developer | `artisan prompt <area or issue>`, or `artisan prompt all` |
| Every string translated in every language | `artisan check:strings` |
| Every `firebaseEvent` documented in the events table, and the sheet current | `artisan check:events` |
| The skills still match the code: commands, files and classes they name | `artisan check:skills` |
| What's staged (strings, events, links, assets) | `artisan check:staged` |
| Broken links in Markdown, unused assets | `artisan check:links`, `artisan check:assets` |
| Java, SDK, adb, phone and project health | `artisan doctor` |

## 4. Drive the phone

`artisan app:install` builds and installs the debug app, `make:apk --debug|--release` / `make:aab --release` build
into `ai/src/main/java/ai/release/` (signing key included, see [release_build.md](release_build.md)), `app:logcat [tag]` shows the app's log, `app:shot [name]` takes a
screenshot, `app:dark on|off`, `app:lang <code>`, `app:font <scale>` and `app:rotate` switch the phone for a check,
`app:flag <name> on|off|reset` switches a feature flag (debug builds), `app:clear` clears the app's data, `app:grant` / `app:revoke` handle permissions.

## 5. Undo and update

- `artisan purge <what>` removes what a generator wrote (`ads`, `firebase`, `ai`, `feature <name>`, `skills`). It
  shows everything first and stops if your code still uses it; `artisan purge undo` brings it back.
- `artisan self:update` installs the latest artisan. Before a generator, artisan offers to update first.
- `artisan project:update` then moves this project to it: every module artisan made, the workspace and the skills. The
  installed skill `artisan-project-update` has what changed since this project's version and how to finish.
- `artisan install:skills` refreshes these agent skills and artisan's part of `CLAUDE.md` and `AGENTS.md` (after an update, or when a new module came in).

## Checklist

1. Unsure where it goes: `artisan about`, `artisan list:screens`, `artisan route:list`, `artisan config:show`.
2. New UI or module: the generator first (`make:screen`, `make:feature`, `make:ads`...), then your code.
3. Follow the skill for the area (app map, feature, ads, Firebase, theme, logging).
4. `artisan test <feature>` until it passes. Fix the code, not the test.
5. `artisan check:strings` and `artisan check:events` before the commit.
6. Try it on a phone with `app:install`, `app:logcat`, `app:shot`.

## Gotchas

- Editing a file artisan owns: the next generator run replaces it. Put app code in the files the app owns.
- `-y` answers yes to every confirmation; don't pass it to `purge` unless the user asked for that purge.
- A command that needs a value asks for it at a terminal; from an agent, pass the value on the command line.
