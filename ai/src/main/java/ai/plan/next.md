# Next: what to do when the user says "go ahead"

The user points an agent at this file and says go ahead. Do the **first open item** below, end to end, in this
repository only. Then update this file for the one after it.

**Read [direction.md](direction.md) first.** Since 2026-12-02 artisan generates whole setups (a module and its
wiring), not single items, and every module docs page is a wiring guide.

## Where things stand (2026-12-24)

Every plan's stage: `artisan list:plans` (or the table in [MASTER_OVERVIEW.md](MASTER_OVERVIEW.md), written from the
plan files). Change a stage with `artisan plan:set <plan> <stage>` ([../skill/workflow.md](../skill/workflow.md)).

- **Docs published** on 2026-12-25, no version: the Laravel look, one real address per page, code colours, PhotoCraft in
  Helpers ([docs_laravel_look.md](docs_laravel_look.md), [docs_quicker.md](docs_quicker.md)). The new usage lines wait under
  `## Unreleased` in CHANGELOG.md for the next version.
- **Published:** 0.27.1 on 2026-12-24 (`v0.27.1`): "artisan first" in the agent skill and `AGENTS.md`, everyday words in
  `artisan find`, the docs pages "Swap a driver" and "Not another library" ([direction.md](direction.md)). Before:
  0.27.0 on 2026-12-23 (`v0.27.0`): the service container and providers, `about` / `config:show` /
  `route:list`, feature flags, `make:database`, a thin App.kt (`boot/`) ([laravel_magic.md](laravel_magic.md));
  `navigation/routes.kt` + `make:guard` ([navigation.md](navigation.md)); the Screen Pipeline, its own module
  `:core:platform:pipeline`, `make:pipe` / `list:pipes` / `purge pipe` ([screen_pipeline.md](screen_pipeline.md));
  `:config` at the root; Kotlin 2.4.21 from make:app; the `figma-screen` skill. Before: 0.26.0 on 2026-12-15 (the
  config folder, [config_folder.md](config_folder.md)); 0.25.x before that (each plan has its version).
- 0.27.0 changed the make:app templates on purpose: `boot/`, `navigation/routes.kt`, `Providers.kt`, base's engine
  (`screen/ScreenPipe.kt`, `screen/ScreenPipeline.kt`), the pipeline module (`templates/pipeline/`), `:config` at the
  root. An ArtisanPlay re-import (`scripts/import_core.py`) must keep them, and the 0.24.1 changes (wait loader,
  `debug_config.gradle` export, `TestAdIds`, perf is build-file only).
- Still open, only the user can do these:
  - device runs: the pipes on a phone (keepScreenOn, orientation, a make:pipe pip), guard redirects, make:app's
    screens in light / dark, the 0.26.0 config switches ([config_folder.md](config_folder.md) › Verify);
  - ads v2 on device (the four cases in the `:ai` skill `ads.md`); make:lang on device; purge in Studio.
- `gradle/gradle-daemon-jvm.properties` is untracked from before; leave it unless the user says otherwise.
- **Built, not published (2026-12-25):** the docs, quicker to write, read and load, and the Building blocks page
  ([docs_quicker.md](docs_quicker.md)). Published 2026-12-25. It touches three usage lines in
  `src/main`, so publishing it is a version (or publish the docs with the next one).
- **Built, not published (2026-12-25):** the docs in Laravel's look, and four pages rewritten so each detail leads to the next
  ([docs_laravel_look.md](docs_laravel_look.md)). Published 2026-12-25.
  Liked: rewrite the other pages the same way. It ships together with the docs above.
- Don't change the version until the user asks: build, install locally, the user tests, then publish.

## Now: testing, then make:ci / make:lint (ask which first)

The rest of [laravel_magic.md](laravel_magic.md): step 6, testing that feels like Pest on JUnit 4 (`artisan test`,
tests from every generator, `:core:foundation:testing`; the user chose JUnit 4 + Truth + Turbine +
coroutines-test + Robolectric on 2026-12-22), and step 5, `make:ci` + `make:lint`. Ask the user which goes first.
No version until they ask; CHANGELOG lines under `## Unreleased`.

## Small, ready to pick up: three list commands

[list_blocks.md](list_blocks.md): what the container binds, the ad placements, the Remote Config keys. The Building
blocks page names them as missing.

## Then: make:billing (0.28.0)

Plan: [make_billing.md](make_billing.md). `:core:integration:billing`; Premium turns off ads through `.setEnabled { }`
in the `Bootstrap.setAds { }` block. Its switches go in `config/billing.kt` (`object BillingConfig`). Read
[direction.md](direction.md) first: a whole setup and its wiring-guide page.

## After that

0.29.0 [make_update.md](make_update.md) (Play update is in `:core:integration:playstore` and the update dialog now:
check what's left) → 0.30.0 [make_notify.md](make_notify.md) → 0.31.0 [make_worker.md](make_worker.md) → 0.32.0
[check_release.md](check_release.md) (a gate in `make:apk` / `make:aab --release`) → 0.33.0 [deps.md](deps.md).

Each generator ships with its wiring-guide page. Each version: build → install locally → the user tests → publish
only when the user says so ([../skill/release.md](../skill/release.md), stages in
[../README.md](../README.md#stages-of-a-feature)).

## Queued, no slot yet: make:app in Views or Compose

[make_app_compose.md](make_app_compose.md): asked for on 2026-12-25, parked by the user. Pick it up only when they ask, and go
over its decisions with them first: they haven't approved them.

## How to work here

Read `CLAUDE.md` and `../README.md` first, then the skills in `../skill/` (start with `add_command.md` and
`release.md`). `DocsSyncTest` fails `./gradlew test` when the README, docs or CHANGELOG miss a command.
