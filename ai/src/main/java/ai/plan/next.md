# Next: what to do when the user says "go ahead"

The user points an agent at this file and says go ahead. Do the **first open item** below, end to end, in this
repository only. Then update this file for the one after it.

**Read [direction.md](direction.md) first.** Since 2026-12-02 artisan generates whole setups (a module and its
wiring), not single items, and every module docs page is a wiring guide.

## Where things stand (2026-12-02)

- **v0.21.0 is published: artisan is a generator**, with **make:ads v2** in the same version
  ([generator_focus.md](generator_focus.md), [ads_v2.md](ads_v2.md)). make:string, make:event, make:screen,
  stub:publish and make:permission are removed; ads are one line per placement in `AdPlacements.kt`.
- Released before it: v0.20.0 ([firebase_style.md](firebase_style.md)), v0.19.1, v0.19.0, purge (0.18.0),
  make:lang (0.17.0).
- Roadmap: [workflow/v_0_17/overview.md](../workflow/v_0_17/overview.md). Plans: [MASTER_OVERVIEW.md](MASTER_OVERVIEW.md).
- Still open, only the user can do these:
  - ads v2: VERIFY ON DEVICE (the four cases in the `:ai` skill `ads.md`); banner pause/resume is not done;
  - make:lang: VERIFY ON DEVICE; purge: VERIFY IN STUDIO;
  - 0.19.x / 0.20.0: device runs, and a Studio build on AGP 8.
- `gradle/gradle-daemon-jvm.properties` is untracked from before; leave it unless the user says otherwise.
- Don't change the version until the user asks.

## Up next: make:billing

Plan: [make_billing.md](make_billing.md). `:core:billing`; Premium turns off ads through `Ads.enabled`
(`Ads.enabled = { !Premium.active }`, already in the ads module). Read [direction.md](direction.md) first: a whole
setup and its wiring-guide page.

## After that

0.24.0 [make_update.md](make_update.md) → 0.25.0
[make_notify.md](make_notify.md) → 0.26.0 [make_worker.md](make_worker.md) → 0.27.0
[check_release.md](check_release.md) → 0.28.0 [deps.md](deps.md).

Each generator ships with its wiring-guide page. Each version: build → install locally → the user tests → publish
only when the user says so ([../skill/release.md](../skill/release.md), stages in
[../README.md](../README.md#stages-of-a-feature)).

## How to work here

Read `CLAUDE.md` and `../README.md` first, then the skills in `../skill/` (start with `add_command.md` and
`release.md`). `DocsSyncTest` fails `./gradlew test` when the README, docs or CHANGELOG miss a command.
