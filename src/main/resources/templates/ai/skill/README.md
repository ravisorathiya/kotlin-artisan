# Skills

A skill is a **reusable how-to** an agent follows whenever the same kind of task comes up again: the rules, the code
shape, the event names, the checklist and the traps. It isn't tied to one bug or one release. A task (in
`workflow/`) says *what* to do; a skill says *how this project does it*.

| Skill | Use it when |
|---|---|
| [workflow.md](workflow.md) | Work starts, changes stage or ends: a plan per feature, `plan:set`, bug lists, release folders |
| [artisan.md](artisan.md) | Before you hand-write a screen, feature or module, before a commit, or to run the app on a phone: the artisan commands |
| [app_map.md](app_map.md) | Read first in a `make:app` app: the layers, start-up order, adding a screen, where each kind of thing goes |
| [feature.md](feature.md) | A new screen or feature (`make:screen`, `make:feature`), opening another module's screen (routes), a repository (the Container), the ViewModel's SavedStateHandle |
| [navigation.md](navigation.md) | Open a screen or add one: read `app/navigation/routes.kt` first, `open(Routes.X, "id" to id)`, `needs`, `onlyWhen`, guards (`artisan make:guard`) |
| [screen_pipeline.md](screen_pipeline.md) | A screen behaves differently (orientation, flags, bars, Back, PiP, privacy): `artisan list:pipes`, then `artisan make:pipe`; never an `if` in BaseActivity |
| [flags.md](flags.md) | A feature ships off or rolls out: one line in `config/features.kt`, `.isOn`, Remote Config, `artisan app:flag` |
| [container.md](container.md) | Code needs something another module makes (a repository, the database, the API): bind it in a `ServiceProvider`, take it in the constructor |
| [firebase_module.md](firebase_module.md) | Anything Firebase: a remote key / ad unit / ad switch (`AdsConstant`), events, Crashlytics, push, a new Firebase product, versions |
| [bootstrap.md](bootstrap.md) | Anything the core modules already do (`make:app`): an event, a log, a remote flag, an ad, share / rate, an in-app update or review, a small helper; the `Bootstrap` chain in `App.kt` |
| [new_battery.md](new_battery.md) | The app needs something no core module does yet (an SDK, payments, reminders): where a new core module goes and how it is joined; what it does is up to you |
| [figma_screen.md](figma_screen.md) | A screen from a Figma design, pixel-perfect (XML or Compose): read every layer, map it onto the theme and ScreenConfig, run it on a phone, compare the screenshot (`scripts/figma_compare.py`) until it matches |
| [theme.md](theme.md) | A colour in a layout, drawable or code, light / dark, a rebrand (`?attr/app*`, `app_colors.xml`) |
| [wire_ad.md](wire_ad.md) | Placing an ad in a screen, step by step: keys, the `AdPlacements` line, the layout slot, the call |
| [ads.md](ads.md) | An ad: a banner / native placement, the More Apps fallback, the interstitial, app open, splash (`core/integration/ads/`) |
| [logging.md](logging.md) | Any code you write: which log call, where to log, what never goes in a log, the logging switches (config/logging.kt) |
| [permission.md](permission.md) | A screen asks for runtime permissions (ask → 1st deny → 2nd deny → back → Settings, with events) |
| [analytics_events.md](analytics_events.md) | You add, rename or remove a `firebaseEvent`, or wire analytics into a new app |
| [crash_hardening.md](crash_hardening.md) | A Crashlytics / Play Console stack trace comes in, or a screen must be made crash-safe |
| [r8_keep.md](r8_keep.md) | A class read by reflection (Gson, Firestore, an enum by name): `@Keep` on the class; a crash only in release |
| [remote_keys.md](remote_keys.md) | You add or read an `AdsConstant` key: `.isOn`, clamped numbers, URLs, JSON, renames, so a console value can't break the app |
| [dependency_update.md](dependency_update.md) | Updating libraries (Firebase BOM, AdMob, AndroidX...) one group at a time, without breaking the build |
| [upgrade.md](upgrade.md) | Moving AGP, Gradle, Kotlin, KSP, the JDK, or raising compileSdk / targetSdk (the behaviour changes per level) |
| [database.md](database.md) | Data on the phone (Room): a table with `artisan make:database`, a column and its Migration, a DAO in a repository, an in-memory test |
| [network.md](network.md) | Data from a server: a Retrofit API, `@Keep` response classes, `safeCall`, `ApiResult` errors on screen |
| [release_build.md](release_build.md) | A release APK / AAB: version, switches, live ids, signing in `release/`, `make:aab`, testing the build that ships |
| [edge_cases.md](edge_cases.md) | Before you build or change anything a user can touch, and after a bug: the edge cases by area in `test/cases/` (`artisan list:cases`), which to cover and how |
| [testing.md](testing.md) | Tests with `ScreenRule` and a fake repository: a screen's ViewModel, a repository, the container's wiring |

## Writing a new skill

- One file per skill, `skill/<topic>.md`, starting with `# Skill: <what it does>` and one paragraph on when to use it.
- Show the real shape from this project (class and file names, with the paths), then a generic template with
  `<placeholders>` and a table explaining them.
- End with **Checklist** (the steps in order) and **Gotchas** (what went wrong before and why).
- Then **Connected**, the last section: a table with where to start (`artisan prompt ...`), its commands, the check that proves it, and
  the skills next to it. Copy it from another skill.
- Add a row to the table above. Keep it current: when the code it describes changes, update the skill in the same change.
- No secrets, keys or customer data.
- `artisan check:skills` finds what a skill names and the code no longer has. Run it after a rename, and after you edit a skill.
- `artisan install:skills` copies these skills into the project's agent folders (`.claude/skills/`, `.agents/skills/`
  + `AGENTS.md`, `.cursor/rules/`, and `CLAUDE.md`) so Claude Code, Codex and Cursor load them by themselves.
