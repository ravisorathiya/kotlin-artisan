<!-- artisan:ignore (example paths below are not real links) -->
# `:ai` — AI Agent Workspace

> **Agent-only workspace. Not application code, not product docs. Never ship this module with the app.**

Repo-local working memory for AI coding agents: what's being worked on, what changed and why, what's left, and what
still needs a human or a device — so the next agent (or model) can pick a task up cold without repeating the work.
Written by agents for agents: it doesn't need polish, but it must be accurate, short and useful.

---

## Quick map

| Where | What goes there | artisan |
|---|---|---|
| [`workflow/<version>/`](#workflow) | Bug lists, feature requests, crash fixes, QA/manager feedback — one folder per release | `make:version`, `make:phase`, `make:bug`, `list:verify`, `status` |
| [`plan/`](#plan) | One file per plan; re-apply bundles for porting a shipped feature | `make:plan`, `plan:set`, `plan:sync`, `list:plans`, `make:bundle` |
| [`event/`](#event) | `event.md`: every active `firebaseEvent`, one table per screen · `event_sheet.xlsx`: the same as a sheet (generated) | `check:events`, `event:sheet` |
| `core/integration/firebase/` (a Gradle module) | All of Firebase: `firebaseEvent`, remote keys in `AdsConstant`, Crashlytics, push, Timber. Not part of `:ai` | `make:firebase`, `event:box`, `app:logcat RemoteConfigAudit` |
| `core/integration/ads/` (a Gradle module) | Every ad: banner, native, interstitial, app open, splash, More Apps fallback. Not part of `:ai` | `make:ads` |
| [`skill/`](#skill) | Reusable how-tos: the workflow itself, logging, permission flow, analytics events, crash hardening | `make:firebase`, `make:ads` |
| [`test/`](#test) | `test_cases.md`: the index of the edge cases and the rules of a test run · `cases/<area>.md`: the cases · `cases/app.md`: this app's own | `list:cases` |
| [`scripts/`](#scripts) | Helper scripts agents run (resource variants, bulk edits, checks) | |
| `dashboard/` | The app on one page: screens, modules, ads, events, what to fix. Generated and git-ignored: never edit it | `app:dashboard`, `check:health`, `list:screens` |
| [`assets/`](#assets) | Screenshots, mockups, screen recordings | `app:shot`, `app:record`, `make:bug --shot` |
| `README.md` | These rules | `check:links` |

---

## Start here

Before changing production code:

1. Read the repo's `AGENTS.md` / `CLAUDE.md`, then this README.
2. Look at the current `:ai` tree (it may differ from the example below).
3. Open the newest `workflow/v_*` folder: its `overview.md`, then the relevant `phase_N.md`. Read the whole task entry.
4. Open any screenshots it references, then the actual production code, earlier notes and pending verification.
   If the task is a kind `skill/` covers, read that skill too:
   - a new screen, feature or module, a check before a commit, the phone (the artisan commands): `skill/artisan.md`;
   - starting, moving or finishing any piece of work (plans, stages, release folders): `skill/workflow.md`;
   - how the app fits together, a new screen, where a thing goes (`make:app` apps): `skill/app_map.md`;
   - a new screen or feature, a route between modules, a repository (`make:feature`, `make:screen`): `skill/feature.md`;
   - Firebase, a remote key, push: `skill/firebase_module.md`;
   - anything the core modules do (`make:app`: events, logs, ads, share / rate, update / review, helpers): `skill/bootstrap.md`;
   - something no core module does yet (an SDK, payments, reminders): `skill/new_battery.md`;
   - placing an ad in a screen: `skill/wire_ad.md`;
   - a colour, light / dark, a rebrand (`?attr/app*`): `skill/theme.md`;
   - an ad (placement, More Apps fallback, interstitial, app open, splash): `skill/ads.md`;
   - any code you write or change (how and where to log): `skill/logging.md`;
   - analytics events: `skill/analytics_events.md`;
   - permissions: `skill/permission.md`;
   - a crash: `skill/crash_hardening.md`; a crash only in release, a class read by reflection: `skill/r8_keep.md`;
   - adding or reading a Remote Config key (`AdsConstant`): `skill/remote_keys.md`;
   - updating libraries: `skill/dependency_update.md`; AGP / Gradle / Kotlin / targetSdk: `skill/upgrade.md`;
   - data from a server (Retrofit, `safeCall`): `skill/network.md`;
   - data on the phone (Room tables, migrations): `skill/database.md`;
   - a release APK or AAB, signing: `skill/release_build.md`;
   - anything a user can touch, before you build it: the edge cases of its area, `skill/edge_cases.md`;
   - unit tests for a ViewModel: `skill/testing.md`;
   - a screen from a Figma design, checked on a phone: `skill/figma_screen.md`.
5. Only then change code. Search for an existing implementation, utility or earlier fix first — extend, don't duplicate.

**Source of truth, in order:** (1) the developer's current instruction, (2) repo `AGENTS.md`/`CLAUDE.md`,
(3) the production source code, (4) the current task/checklist, (5) older agent notes, (6) examples in this README.
Old notes go stale: never change working code just to match one. Repo-level instructions say *how* to work; `:ai`
records *what* is being worked on. On conflict, repo-level instructions win.

---

## Folders

The tree is an example — **the repository is the source of truth**:

```text
{{TREE}}
```

Add a new category (`migration/`, `investigations/`, `release-checks/`, ...) only when nothing existing fits; don't
create folders ahead of time. The developer may rename, move, add or remove folders at any time.

### workflow

**What goes here:** all task tracking, one folder per release, `v_<major>_<minor>_<stage>/` (e.g. `{{VERSION_DIR}}`).
**Work for the current release goes in the newest version folder** — never add items to an older release.

- **`phase_N.md`** — one file per bug list / feedback round, in the order received. Starts with a header naming its
  source (`Bug List 2`, `Bug List 3 ~ From Manager`), then the checklist.
  - New list from the developer/manager/QA → new `phase_N+1.md`.
  - Follow-up on an existing item → update that item in place; don't duplicate it.
- **`overview.md`** — the release summary: phase table (phase / file / summary / status), highlights of what changed
  and why, and what's still open. If it holds a release-level list (e.g. the crash-fix list with its Crashlytics
  link), track those items there. Its **Plans** table (between the `artisan:plans` markers) is written by
  `artisan plan:sync` from the plan files: never edit it by hand.
- Keep an item's original wording (it may be in another language); add your notes after it
  (` — root cause / change / VERIFY ON DEVICE`), never in place of it.

### plan

**What goes here:** plans and re-apply bundles.

- **Plan** — one file, `plan/<name>.md` (`artisan make:plan <name>`): a header (Version, Workflow, Status, Summary),
  then goal, decisions, steps, what was done and verified. **The plan file is the only place its status is written:**
  `artisan plan:set <name> <stage>` changes it and rewrites the plan tables in the release overview and
  `MASTER_OVERVIEW.md`. [skill/workflow.md](skill/workflow.md) has the stages and the header.
- **Re-apply bundle** — `artisan make:bundle <feature> --since <tag>`: everything needed to port a shipped feature into
  a new copy of this project without re-designing it. Each one is `plan/<feature>/`:
  - `overview.md` — self-contained guide: new files, modified files and their changes, preconditions, device checklist.
  - `reference/` — final source of every new/modified file, with a `.txt` suffix so it never compiles.
  - `apply_bundle.ps1` (optional) — dry run by default.
- **`MASTER_OVERVIEW.md`** — the entry point for bundles: feature index, apply order, which snapshot wins, and every
  plan with its status (written by `plan:sync`).
- Update a bundle when its feature changes. Never put secrets in snapshots.

### event

**What goes here:**

- **`event.md`**: every active `firebaseEvent` call, one table per screen (event name, fired from, when).
  - Its top part explains the wiring, the event box and the naming rules, plus `## Example: ...` sections to copy.
  - It must match the code exactly. See [Analytics event sync](#analytics-event-sync--critical).
- **`event_sheet.xlsx`**: the same events as a spreadsheet for product, QA and managers.
  - Three columns: No., Event Name and Description (the When text). Each screen is a box in its own colour: a
    coloured band with its name, then its events on a light tint of it. Lexend 13, the header stays on top.
  - **Generated from event.md, never edit it.** `check:events`, `event:sheet` and the pre-commit hook rebuild it, and the hook stages it with event.md.

### skill

**What goes here:** reusable how-tos, one file per kind of task. A skill gives the rules, the code shape, the event names, the checklist and the gotchas. [skill/README.md](skill/README.md) lists them.

- `workflow.md`: how work is tracked here: a plan per feature, its stage set with `plan:set`, the tables artisan writes.
- `feature.md`: a new screen or feature (`make:screen`, `make:feature`), routes between modules, the Container, the ViewModel's SavedStateHandle.
- `navigation.md`: open or add a screen: read `app/navigation/routes.kt` first; `needs`, `onlyWhen`, guards (`artisan make:guard`).
- `screen_pipeline.md`: a screen behaves differently at the window level: a `ScreenConfig` setting and a pipe, `artisan make:pipe` first.
- `figma_screen.md`: a screen from a Figma design, pixel-perfect: every layer read, mapped onto the theme, run on a phone, compared with `scripts/figma_compare.py`.
- `flags.md`: a feature ships off or rolls out: `val X by flag(false)` in `config/features.kt`, read `.isOn`.
- `container.md`: code needs something another module makes: bind it in a `ServiceProvider` (listed in `Providers.kt`), take it in the constructor.
- `permission.md`: runtime permissions (ask → 1st deny → 2nd deny → back → Settings) with events, by hand.
- `analytics_events.md`: `firebaseEvent` wiring, naming, and keeping event.md and the sheet in sync.
- `crash_hardening.md`: fixing a stack trace without changing behaviour (guard, narrow catch, log, fallback).
- `firebase_module.md`: the `:core:integration:firebase` module. Covers adding a remote key in one `AdsConstant` line, the audit
  table, a new Firebase product or feature folder, and versions.
- `bootstrap.md`: the core modules `make:app` writes (`:core:foundation:common`, `:core:integration:firebase`, `:core:integration:ads`, `:core:integration:playstore`,
  `:core:platform:bootstrap`): which call to use for what, and the start in `boot/` (`App.kt` is one line, `Bootstrap.inject(this)`).
- `wire_ad.md`: placing an ad in a screen, step by step (keys, the `AdPlacements` line, the slot, the call).
- Add a skill when the same kind of task comes up a second time. Update it when the code it describes changes.

### test

**What goes here:** the edge cases an Android app should get right, and the last test run.

- **`test_cases.md`**: the index of the areas, the status values, and the rules and order of a run on a phone.
- **`cases/<area>.md`**: the `TC-` cases of one area, for any app. They come from artisan: don't change them.
- **`cases/apps/<kind>.md`**: the cases of one kind of app (phone calls), only when this app is one: `artisan make:cases <kind>`.
- **`cases/app.md`**: this app's own cases, `APP-001` and up. Add one for each bug that no other case covers.
- Before you build something a user can touch, read its area: `artisan list:cases <words>`. [skill/edge_cases.md](skill/edge_cases.md) has the way to cover them.
- `last_run.json` is written by `artisan test` and git-ignored.

### scripts

**What goes here:** helper scripts agents run against the project, such as theme image variants, bulk renames or checks.

- Run them from the project root with paths as arguments. Each one starts with a docstring giving its usage and what it needs.
- [scripts/README.md](scripts/README.md) has the rules and one row per script.
- They are never part of the build or the app.

### assets

**What goes here:** screenshots, mockups and recordings for tasks. Not normal Android resources.

- `remote_config.json` is written by the build (the Firebase module's `exportRemoteConfig`): every Remote Config key
  with its default, to publish in the console (Remote Config › Publish from a file). Don't edit it by hand.

- Flat, named `img.png`, `img_1.png`, ... Split into subfolders only when it stops scaling.
- Link from the task with a path relative to the Markdown file: from `workflow/v_x/phase_N.md` that's
  `../../assets/img_N.png`.

---

## Writing notes

**Checklist states:** `[ ]` not done · `[~]` in progress · `[x]` done · `[-]` blocked / needs a human.
`[ x ]` and `[]` also work — within one file, match the style it already uses.

**Verification tags**, for what an agent can't check itself: `VERIFY ON DEVICE`, `TEST OEM DEVICE`, `ASK DEV`.
Add project-specific ones (e.g. `TEST WITHOUT SIM`) when needed.

```markdown
- [~] Fix the download progress notification
  - Implementation complete.
  - VERIFY ON DEVICE — test when leaving the screen during a download.
```

- **Compiling is not done.** Builds, unit tests and reading code are not device verification. Never write "tested on
  device" unless it happened; leave the item open and say what's untested.
- **Say what changed and why** ("Popup now opens only from the button, not from route updates"), not just "Fixed".
  Record root cause, key decisions, files changed, preserved behaviour, limitations and pending checks — not a log of
  every command you ran.

**Task format** — for non-trivial tasks, enough for a new agent to continue cold:

```markdown
## TASK-018 — Search results flicker
Status: `[~]`

### Problem
The result list flashes empty for a frame on every keystroke.

### Relevant code
`SearchActivity.kt`, `SearchViewModel.kt`, `ResultAdapter.kt`

### Investigation
The adapter gets an empty list before the new results arrive.

### Changes
Debounced the query and kept the old list until the new one is ready; kept the existing ViewModel/repository flow.

### Remaining
VERIFY ON DEVICE — fast typing, slow network, rotation while searching.

### Do not change
Existing repository caching; paging setup.
```

Small bugs don't need the full format — just enough that the next agent doesn't repeat the investigation.

---

## Analytics event sync — CRITICAL

`event/event.md` is the analytics team's reference for what the app sends to Firebase. If it drifts from the code,
dashboards get built on events that don't exist. **Updating it is part of the same change as the code edit.**

### When the code changes

| You… | Then in `event.md` |
|---|---|
| Added an event | Add a row under that screen (create the `## <Screen>` section if needed) |
| Removed or commented out an event | Delete its row — commented-out calls are not listed |
| Renamed an event | Update the name |
| Split / merged an event (`X_Toggle` → `X_Toggle_ON` / `X_Toggle_OFF`) | Replace the old row with the new ones |
| Changed parameters or the trigger | Update the description |
| Moved an event to another screen | Move its row to that screen's table |

### Naming

Full table and samples are in `event.md` ("How to name an event").

- **`snake_case`, under 30 characters, `<screen>_<thing>_<action>`**: `splash_on_create`, `permi_phone_deny_1st`,
  `setting_theme_dialog_show`. One prefix per screen — check that screen's section before inventing one.
- Actions: lifecycle `on_create` / `on_resume` / `on_backpress` · taps `click` · dialogs `dialog_show` /
  `dialog_dismiss` / `dialog_ok_click` · permissions `ask` / `grant` / `deny_1st` / `deny_2nd` / `back` · ads
  `loading` / `loaded` / `failed` / `show` / `click`.
- Too long: shorten the words (`act`, `frag`, `dlg`, `perm`, `noti`, `btn`), never the action. If the file already
  uses another style, follow it. **Never rename a shipped event for style** — Firebase treats it as a new event.
- `artisan check:events` checks this and compares the code with this file.

### Row format

- Each screen: `## ClassName`, the file path in backticks, then a table. Keep the padding the section already uses:
  ```markdown
  | Event name           | Fired from   | When                        |
  |----------------------|--------------|-----------------------------|
  | `splash_on_create`   | `onCreate()` | Splash screen created       |
  ```
- **When**: in user/app terms (it is the sheet's Description, so no method names or permission constants); name every `Bundle` key and its values; say when personal data (numbers, names,
  message text, URIs) is **not** logged.
- One row per event per screen. Don't list `logging()` calls (ad plumbing, error logs).

### Wiring and testing

Every event goes through the app's `firebaseEvent(...)` (`event.md` says where; `artisan make:firebase` adds it).
To watch events: the event box, the [Event Box](https://github.com/JpOriginDev/event-box) library (`EVENT_BOX = true` in `config/app.kt`, set up by `Analytics.init(this)` in `Application.onCreate()`) or
`artisan app:logcat GlobalFirebaseEventNameTag`. **The event box must be `false` in any release build** — note it if
you turned it on.

### Before finishing

`event_sheet.xlsx` is generated from event.md: never edit it, never hand-merge it. Edit event.md, and `check:events`
(or the hook) rebuilds it.

Run `artisan check:events`, and grep the changed files for `firebaseEvent(`: diff the names against that screen's
section both ways. Calls can span lines or pick the name with `if/else`, so search for the names too. Report any
older mismatches you notice on a screen you touched.

---

## Rules

### Keep `:ai` out of production

`:ai` is a Gradle `java-library` only so it shows up in Android Studio. That does **not** make it part of the app.

**Hard rule: no production module may depend on `:ai`.** Never add `implementation(project(":ai"))` (or similar)
from {{PROD_LIST}} or any other production module:

```text
{{GRAPH}}
```

- Nothing here ships: no app code, resources, assets, dependencies, APK/AAB content, runtime config or API
  integration. Real functionality goes in a real module.
- A real AI feature in the app is production code in its own module (`:ai-core`, `:feature-ai`, ...). `:ai` stays a
  workspace. If a change would make `:ai` a runtime dependency, **stop and ask the developer**.
- **Never store secrets here**: no API keys, tokens, passwords or credentials, in any file or asset. Ask the
  developer how credentials should be provided. The one exception is `release/`: `artisan make:apk` / `make:aab`
  keep the signing key and `signing.properties` there, and its `.gitignore` keeps them out of git. Never copy them
  anywhere else, never print the passwords, and never commit them.

### Working rules

- **You keep this workspace, not the developer.** Open the plan, move its stage, tick what is done and write down bugs without being
  asked ([skill/workflow.md](skill/workflow.md)). Only `published` waits for the developer.
- **Smallest sensible change.** Keep the existing architecture and behaviour; don't rename or reorganise unrelated
  code, add a dependency without need, or replace working code because another way looks cleaner. If a big refactor
  is truly needed, explain why in the task.
- **Don't invent product behaviour.** If the code, notes, screenshots or repo instructions don't settle it, record
  the doubt and tag `ASK DEV`.
- **A screenshot shows appearance, not logic.** Reuse existing resources, match the design without rewriting
  unrelated UI, and note what the image can't tell you.
- **Every `firebaseEvent` change ships with its `event.md` update** — see [Analytics event sync](#analytics-event-sync--critical).
- **Follow the skill** when one covers the task (`skill/`). If you change how the project does that kind of task, update
  the skill in the same change.
- **Before stopping on an unfinished task**, write down: status, what you found, what changed, what's left, key
  files/symbols, why it's unfinished, and what needs a human or device.

### When to stop and ask the developer

- The task is already `[-]` or tagged `ASK DEV`.
- The required behaviour is genuinely ambiguous, or instructions conflict.
- The change alters major architecture, or a migration is destructive.
- An API, model or provider must be chosen, or credentials / secret storage are needed.
- A production module would need to depend on `:ai`.
- The implementation depends on real-device behaviour that can't be safely inferred.

Don't guess just to tick a checklist.

---

## Core principle

`:ai` is working memory: the next agent should see what happened, what changed, what's left and what still needs a
human — without rebuilding the task from scratch.
