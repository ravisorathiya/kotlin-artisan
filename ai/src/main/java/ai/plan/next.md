# Next: what to do when the user says "go ahead"

The user points an agent at this file and says go ahead. Do the **first open item** below, end to end, in this
repository only. Then update this file for the one after it.

**Read [direction.md](direction.md) first.** Since 2026-12-02 artisan generates whole setups (a module and its
wiring), not single items, and every module docs page is a wiring guide.

## Where things stand (2027-01-01)

Every plan's stage: `artisan list:plans` (or the table in [MASTER_OVERVIEW.md](MASTER_OVERVIEW.md), written from the
plan files). Change a stage with `artisan plan:set <plan> <stage>` ([../skill/workflow.md](../skill/workflow.md)).

- **Published:** 0.31.1 on 2027-01-01 (`v0.31.1`): `plan:sync` sorts `plan/` in `queue/`, `ideas/` and `delivered/`, and `config:show` and the dashboard read
  `config/database.kt`.
- Before that: 0.31.0 on 2026-12-31 (`v0.31.0`): the 207 edge cases in the scaffold, `list:cases`, `make:cases`, `CLAUDE.md` / `AGENTS.md` from `make:app`, the agent keeps
  the workflow, `check:skills`, unbound asks in `check:health`, `--json` ([artisan_project.md](delivered/artisan_project.md)); ads mirror in Arabic and Urdu, a missing ad picture is
  hidden, and the More Apps card crash is fixed ([ads_rtl.md](delivered/ads_rtl.md)).
- **Next, first open item:** step 4 of [testing.md](testing.md): `test:set`, `test:sync`, `check:tests`. Ask then if a release build should stop on an open P0 case (today it doesn't look).
- Before that: 0.30.0 on 2026-12-30 (`v0.30.0`): generated code comes with passing tests, `artisan test` live by name, prompts for a failure, the dashboard's Tests page, the
  release gate, the new battery skill, the docs home's code tabs ([testing.md](testing.md)).
- Before that: 0.29.0 on 2026-12-29 (`v0.29.0`): `artisan prompt`, `$ copy prompt` on the dashboard, and commands, prompts, skills and checks that name
  each other ([fix_prompts.md](delivered/fix_prompts.md)). Its docs: the three characters on the home page ([home_banner.md](delivered/home_banner.md)), See It Run at `/run`
  ([see_it_run.md](delivered/see_it_run.md)).
- Before that: 0.28.0 on 2026-12-28 (`v0.28.0`): `artisan app:dashboard`, `check:health` and five `list:` commands
  ([dashboard.md](delivered/dashboard.md)), `artisan project:update` and the `artisan-project-update` skill ([project_update.md](delivered/project_update.md)), easier
  questions, and the docs that waited (Build an APK or AAB, usage lines, the dashboard page with its live demo).
- **Docs in progress** (2026-12-26): [docs_for_the_dev.md](queue/docs_for_the_dev.md). The user reads the tutorial, "Add it to your app" and
  Theme's "What it affects" first; the rest follows. New on 2026-12-28, for the user to look at: coloured tables, no boxes, the strip of phases,
  no animation on concept pages.
- **Docs published** on 2027-01-01, no version: Troubleshooting, "What it affects" on six pages, a search that finds a pasted error, Before You Start, and a
  refresh that keeps your place. Next there: [docs_for_the_dev.md](queue/docs_for_the_dev.md), steps 6 to 8.
- **Docs published** on 2026-12-25, no version: the Laravel look, one real address per page, code colours, PhotoCraft in
  Helpers ([docs_laravel_look.md](delivered/docs_laravel_look.md), [docs_quicker.md](delivered/docs_quicker.md)).
- Before that: 0.27.1 on 2026-12-24 (`v0.27.1`): "artisan first" in the agent skill and `AGENTS.md`, everyday words in
  `artisan find`, the docs pages "Swap a driver" and "Not another library" ([direction.md](direction.md)). Before:
  0.27.0 on 2026-12-23 (`v0.27.0`): the service container and providers, `about` / `config:show` /
  `route:list`, feature flags, `make:database`, a thin App.kt (`boot/`) ([laravel_magic.md](delivered/laravel_magic.md));
  `navigation/routes.kt` + `make:guard` ([navigation.md](delivered/navigation.md)); the Screen Pipeline, its own module
  `:core:platform:pipeline`, `make:pipe` / `list:pipes` / `purge pipe` ([screen_pipeline.md](delivered/screen_pipeline.md));
  `:config` at the root; Kotlin 2.4.21 from make:app; the `figma-screen` skill. Before: 0.26.0 on 2026-12-15 (the
  config folder, [config_folder.md](delivered/config_folder.md)); 0.25.x before that (each plan has its version).
- 0.27.0 changed the make:app templates on purpose: `boot/`, `navigation/routes.kt`, `Providers.kt`, base's engine
  (`screen/ScreenPipe.kt`, `screen/ScreenPipeline.kt`), the pipeline module (`templates/pipeline/`), `:config` at the
  root. An ArtisanPlay re-import (`scripts/import_core.py`) must keep them, and the 0.24.1 changes (wait loader,
  `debug_config.gradle` export, `TestAdIds`, perf is build-file only).
- Still open, only the user can do these:
  - device runs: the pipes on a phone (keepScreenOn, orientation, a make:pipe pip), guard redirects, make:app's
    screens in light / dark, the 0.26.0 config switches ([config_folder.md](delivered/config_folder.md) › Verify);
  - ads v2 on device (the four cases in the `:ai` skill `ads.md`); make:lang on device; purge in Studio.
- `gradle/gradle-daemon-jvm.properties` is untracked from before; leave it unless the user says otherwise.
- Don't change the version until the user asks: build, install locally, the user tests, then publish.

## Now: testing, then make:ci / make:lint (ask which first)

The rest of [laravel_magic.md](delivered/laravel_magic.md): step 6, testing that feels like Pest on JUnit 4 (`artisan test`,
tests from every generator, `:core:foundation:testing`; the user chose JUnit 4 + Truth + Turbine +
coroutines-test + Robolectric on 2026-12-22), and step 5, `make:ci` + `make:lint`. Ask the user which goes first.
No version until they ask; CHANGELOG lines under `## Unreleased`.

## Then: make:billing (0.30.0)

Plan: [make_billing.md](queue/make_billing.md). `:core:integration:billing`; Premium turns off ads through `.setEnabled { }`
in the `Bootstrap.setAds { }` block. Its switches go in `config/billing.kt` (`object BillingConfig`). Read
[direction.md](direction.md) first: a whole setup and its wiring-guide page.

## After that

0.31.0 [make_update.md](queue/make_update.md) (Play update is in `:core:integration:playstore` and the update dialog now:
check what's left) → 0.32.0 [make_notify.md](queue/make_notify.md) → 0.33.0 [make_worker.md](queue/make_worker.md) → 0.34.0
[check_release.md](queue/check_release.md) (a gate in `make:apk` / `make:aab --release`) → 0.35.0 [deps.md](queue/deps.md).

Each generator ships with its wiring-guide page. Each version: build → install locally → the user tests → publish
only when the user says so ([../skill/release.md](../skill/release.md), stages in
[../README.md](../README.md#stages-of-a-feature)).

## Queued, no slot yet: make:app in Views or Compose

[make_app_compose.md](ideas/make_app_compose.md): asked for on 2026-12-25, parked by the user. Pick it up only when they ask, and go
over its decisions with them first: they haven't approved them.

## How to work here

Read `CLAUDE.md` and `../README.md` first, then the skills in `../skill/` (start with `add_command.md` and
`release.md`). `DocsSyncTest` fails `./gradlew test` when the README, docs or CHANGELOG miss a command.
