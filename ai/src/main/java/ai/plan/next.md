# Next: what to do when the user says "go ahead"

The user points an agent at this file and says go ahead. Do the **first open item** below, end to end, in this
repository only. Then update this file for the one after it.

**Read [direction.md](direction.md) first.** Since 2026-12-02 artisan generates whole setups (a module and its
wiring), not single items, and every module docs page is a wiring guide.

## Where things stand (2026-12-15)

Every plan's stage: `artisan list:plans` (or the table in [MASTER_OVERVIEW.md](MASTER_OVERVIEW.md), written from the
plan files). Change a stage with `artisan plan:set <plan> <stage>` ([../skill/workflow.md](../skill/workflow.md)).

- **Published:** 0.26.0 on 2026-12-15 (`v0.26.0`): the config folder, `:core:foundation:config`, one file per concern ([config_folder.md](config_folder.md)); the docs' explainers as written steps and code (animations later, simpler). Before: 0.25.10 on 2026-12-14 (`v0.25.10`): a ViewModel's state with a default, `ViewModelConfig` and control ([viewmodel_config.md](viewmodel_config.md)); the docs diagrams and code blocks. Before: 0.25.9 (`v0.25.9`): screens load their data in `onStart()` ([viewmodel_onstart.md](viewmodel_onstart.md)),
  the agent skills page, the convention page, the docs SEO. Before: 0.25.8 on 2026-12-12 (`v0.25.8`), with 0.25.3 [skills_v2.md](skills_v2.md) (six more skills,
  `.isOn`), 0.25.4 [make_apk.md](make_apk.md) (`make:apk` / `make:aab` into `release/`), 0.25.5
  [r8_package_scope.md](r8_package_scope.md) (the Kotlin keep rule against AGP 9's `packageScope` crash), 0.25.6
  [release_rules.md](release_rules.md) (`app/proguard-rules.pro`, the obfuscation dictionary, the Language toolbar),
  0.25.7 and 0.25.8 [network_module.md](network_module.md) (`make:network`, More Apps on Retrofit; build names
  `<Dev>_<App>_v_<version>_<date>`). Before: 0.25.2 (`make:feature --layers`).
- Their **Verify** lists still need the user's own projects (ASASASS: `make:ads`, then a release with More Apps).
- 0.25.0 changed the make:app templates on purpose (routes in Main / Splash / Language, `{{R}}` in Main, base's
  BaseViewModel / BaseAndroidViewModel / screenViewModel / Navigator; ScreenStore was removed in 0.25.10): an ArtisanPlay re-import must keep them.
- ArtisanPlay (the template source, `scripts/import_core.py`) doesn't have the 0.24.1 template changes yet: a later
  import must keep them (wait loader, `debug_config.gradle` export, `TestAdIds`, perf is build-file only).
- Still open, only the user can do these:
  - make:app device test (splash → language radar → main → settings, the update dialog, light / dark), and the
    0.24.1 device test in [ads_events_rotation.md](ads_events_rotation.md);
  - ads v2: VERIFY ON DEVICE (the four cases in the `:ai` skill `ads.md`); banner pause/resume is not done;
  - make:lang: VERIFY ON DEVICE; purge: VERIFY IN STUDIO;
  - 0.19.x / 0.20.0: device runs, and a Studio build on AGP 8.
- `gradle/gradle-daemon-jvm.properties` is untracked from before; leave it unless the user says otherwise.
- Don't change the version until the user asks.

## Now: make:billing (0.27.0)

Plan: [make_billing.md](make_billing.md). `:core:billing`; Premium turns off ads through `.setEnabled { }` in the
`Bootstrap.setAds { }` block of `App.kt`; the module goes in `:core:integration:billing` (make:app writes `.setEnabled { true }` with a comment for it). Its switches go in
`config/billing.kt` (`object BillingConfig`). Read [direction.md](direction.md) first: a whole setup and its
wiring-guide page.

Still open from 0.26.0, only the user can do it: on a device, `LOADER = NONE`, `SHOW_FIRST_LAUNCH = false`,
`MIN_MILLIS = 2000`, `LIST_STYLE = POP` ([config_folder.md](config_folder.md) › Verify).

## After that

0.28.0 [make_update.md](make_update.md) (Play update is in `:core:integration:playstore` and the update dialog now:
check what's left) → 0.29.0 [make_notify.md](make_notify.md) → 0.30.0 [make_worker.md](make_worker.md) → 0.31.0
[check_release.md](check_release.md) (now a gate in `make:apk` / `make:aab --release`, not `build:release`) → 0.32.0
[deps.md](deps.md) (the `dependency_update` skill points at it).

Each generator ships with its wiring-guide page. Each version: build → install locally → the user tests → publish
only when the user says so ([../skill/release.md](../skill/release.md), stages in
[../README.md](../README.md#stages-of-a-feature)).

## How to work here

Read `CLAUDE.md` and `../README.md` first, then the skills in `../skill/` (start with `add_command.md` and
`release.md`). `DocsSyncTest` fails `./gradlew test` when the README, docs or CHANGELOG miss a command.
