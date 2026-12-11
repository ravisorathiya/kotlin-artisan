# v_0_17 → v_0_29

Status: `[~]` in progress. Roadmap from 2026-11-05; one version per feature, each with README, docs/ and CHANGELOG
updated in the same change (`DocsSyncTest` checks it).

## Phases

| Phase | File | Summary | Status |
|---|---|---|---|
| 1 | [phase_1.md](phase_1.md) | Roadmap: repo workspace, make:lang, purge, the generator focus, ads v2, make:billing, make:update, make:notify, make:worker, check:release, deps | `[~]` |

## Releases

| Version | What | Plan | Status |
|---|---|---|---|
| (internal) | Repo AI workspace (`ai/`, CLAUDE.md) + DocsSyncTest | [repo_workspace.md](../../plan/repo_workspace.md) | `[x]` |
| 0.17.0 | `make:lang`: the 11 default locales, English copy marked for translation, localeConfig | [make_lang.md](../../plan/make_lang.md) | `[x]` |
| 0.18.0 | `purge`: remove what artisan generated (:ai, :core:firebase, :core:ads, ...) | [purge.md](../../plan/purge.md) | `[x]` |
| 0.19.0 | `make:firebase`: QA_BUILD switch, live/test ads, logging volume, logger wrappers + R8 strip, release guards, the logging skill | [debug_config.md](../../plan/debug_config.md) | `[x]` |
| 0.19.1 | `make:firebase` / `event:box` on Event Box 1.5.0: setAvailability, setBubbleStyle, clock + start state | [event_box_1_5.md](../../plan/event_box_1_5.md) | `[x]` |
| 0.20.0 | `make:firebase` files in the boxed region style; `ENABLE_EVENT_BOX` + `ENABLE_LIVE_AD` instead of `QA_BUILD` | [firebase_style.md](../../plan/firebase_style.md) | `[x]` |
| 0.21.0 | artisan is a generator: make:string, make:event, make:screen, stub:publish, make:permission removed; docs lead with the generators, module pages are wiring guides | [generator_focus.md](../../plan/generator_focus.md) | `[x]` |
| 0.21.0 | `make:ads` v2: one call per placement (`AdPlacements.kt`), XML native layouts + shimmer, premium switch, wait loader (shipped in 0.21.0) | [ads_v2.md](../../plan/ads_v2.md) | `[x]` |
| 0.22.0 | `make:app`: a new Studio project becomes the whole app (5 core modules from ArtisanPlay, Splash / Language / Main / Settings, SDK 36/36/26); make:firebase and make:ads on the same templates | [make_app.md](../../plan/make_app.md) | `[x]` |
| 0.23.0 | `make:app` v2: 8 core modules by layer (as ArtisanPlay), a theme from one colour (`?attr/app*`, 12 presets or a hex), the theme sheet, no language flash, the `:ai` workspace; make:ai asks only the version; DebugConfig → AppSwitches | [make_app_v2.md](../../plan/make_app_v2.md) | `[x]` |
| 0.23.1 | `make:ads` layouts in the MarcosAdDemo look: rounded icon, AD tag beside the title, advertiser / price / store, pill button, matching shimmers, a sample-colour preview | [ads_layouts.md](../../plan/ads_layouts.md) | `[x]` |
| 0.24.0 | `make:app` v3: the reference app as it is now (9 modules with `anim`, the update dialog, every fix), one brand colour in both modes, ad layouts without `ads_`, `skill/app_map.md`, Laravel-style docs in red | [make_app_v3.md](../../plan/make_app_v3.md) | `[x]` |
| 0.24.1 | make:app polish: nosensor + `ScreenConfig` switches, ad events `<where>_<ad>_<what>` once each, `admob_init`, `TEST_AD_IDS`, Main SMALL native, app-open loads from Main, splash bar in the ViewModel, no backup, network config, wait loader in AppSwitches, `remote_config.json` export, firebase-perf | [ads_events_rotation.md](../../plan/ads_events_rotation.md) | `[x]` |
| 0.25.0 | `make:billing`: `:core:integration:billing`, Premium turns off ads | [make_billing.md](../../plan/make_billing.md) | `[ ]` |
| 0.26.0 | `make:update`: in-app update + review in `:core:firebase` | [make_update.md](../../plan/make_update.md) | `[ ]` |
| 0.27.0 | `make:notify`: push (FirebaseMessagingService) + Notifier in `:core:firebase` | [make_notify.md](../../plan/make_notify.md) | `[ ]` |
| 0.28.0 | `make:worker`: a WorkManager worker + its schedule | [make_worker.md](../../plan/make_worker.md) | `[ ]` |
| 0.29.0 | `check:release` + gate in `build:release` | [check_release.md](../../plan/check_release.md) | `[ ]` |
| 0.30.0 | `deps:outdated` / `deps:update` | [deps.md](../../plan/deps.md) | `[ ]` |
