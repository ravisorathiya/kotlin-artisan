# v_0_17 → v_0_29

Status: `[~]` in progress. Roadmap from 2026-11-05; one version per feature, each with README, docs/ and CHANGELOG
updated in the same change (`DocsSyncTest` checks it).

## Phases

| Phase | File | Summary | Status |
|---|---|---|---|
| 1 | [phase_1.md](phase_1.md) | Roadmap: repo workspace, make:lang, purge, the generator focus, ads v2, make:billing, make:update, make:notify, make:worker, check:release, deps | `[~]` |

## Releases

<!-- artisan:plans: written by `artisan plan:sync` from the plan files; edit those, not this table -->
| Version | What | Plan | Status |
|---|---|---|---|
| - | a tutorial that runs, existing apps, errors, "You're in charge", and what each page affects | [docs_for_the_dev.md](../../plan/queue/docs_for_the_dev.md) | `[ ]` |
| - | Laravel-style code blocks and callouts, warm greys instead of red, pages that connect the dots | [docs_laravel_look.md](../../plan/delivered/docs_laravel_look.md) | `[x]` |
| - | generated command tables, story diagrams, a live terminal, linked pages, a Building blocks page, no CDN | [docs_quicker.md](../../plan/delivered/docs_quicker.md) | `[x]` |
| - | `make:app` asks Views or Compose; the screens, `make:feature` and `make:screen` follow the pick, same functionality | [make_app_compose.md](../../plan/ideas/make_app_compose.md) | `[ ]` |
| (internal) | Repo AI workspace (`ai/`, CLAUDE.md) + DocsSyncTest | [repo_workspace.md](../../plan/delivered/repo_workspace.md) | `[x]` |
| 0.17.0 | `make:lang`: the 11 default locales, English copy marked for translation, localeConfig | [make_lang.md](../../plan/delivered/make_lang.md) | `[x]` |
| 0.18.0 | `purge`: remove what artisan generated (:ai, :core:firebase, :core:ads, ...) | [purge.md](../../plan/delivered/purge.md) | `[x]` |
| 0.19.0 | `make:firebase`: QA_BUILD switch, live/test ads, logging volume, logger wrappers + R8 strip, release guards, the logging skill | [debug_config.md](../../plan/delivered/debug_config.md) | `[x]` |
| 0.19.1 | `make:firebase` / `event:box` on Event Box 1.5.0: setAvailability, setBubbleStyle, clock + start state | [event_box_1_5.md](../../plan/delivered/event_box_1_5.md) | `[x]` |
| 0.20.0 | `make:firebase` files in the boxed region style; `ENABLE_EVENT_BOX` + `ENABLE_LIVE_AD` instead of `QA_BUILD` | [firebase_style.md](../../plan/delivered/firebase_style.md) | `[x]` |
| 0.21.0 | `make:ads` v2: one call per placement (`AdPlacements.kt`), XML native layouts + shimmer, premium switch, wait loader (shipped in 0.21.0) | [ads_v2.md](../../plan/delivered/ads_v2.md) | `[x]` |
| 0.21.0 | artisan is a generator: make:string, make:event, make:screen, stub:publish, make:permission removed; docs lead with the generators, module pages are wiring guides | [generator_focus.md](../../plan/delivered/generator_focus.md) | `[x]` |
| 0.22.0 | `make:app`: a new Studio project becomes the whole app (5 core modules from ArtisanPlay, Splash / Language / Main / Settings, SDK 36/36/26); make:firebase and make:ads on the same templates | [make_app.md](../../plan/delivered/make_app.md) | `[x]` |
| 0.23.0 | `make:app` v2: 8 core modules by layer (as ArtisanPlay), a theme from one colour (`?attr/app*`, 12 presets or a hex), the theme sheet, no language flash, the `:ai` workspace; make:ai asks only the version; DebugConfig → AppSwitches | [make_app_v2.md](../../plan/delivered/make_app_v2.md) | `[x]` |
| 0.23.1 | `make:ads` layouts in the MarcosAdDemo look: rounded icon, AD tag beside the title, advertiser / price / store, pill button, matching shimmers, a sample-colour preview | [ads_layouts.md](../../plan/delivered/ads_layouts.md) | `[x]` |
| 0.24.0 | `make:app` v3: the reference app as it is now (9 modules with `anim`, the update dialog, every fix), one brand colour in both modes, ad layouts without `ads_`, `skill/app_map.md`, Laravel-style docs in red | [make_app_v3.md](../../plan/delivered/make_app_v3.md) | `[x]` |
| 0.24.1 | make:app polish: nosensor + `ScreenConfig` switches, ad events `<where>_<ad>_<what>` once each, `admob_init`, `TEST_AD_IDS`, Main SMALL native, app-open loads from Main, splash bar in the ViewModel, no backup, network config, wait loader in AppSwitches, `remote_config.json` export, firebase-perf | [ads_events_rotation.md](../../plan/delivered/ads_events_rotation.md) | `[x]` |
| 0.24.2 | `ScreenConfig` v2: enums (orientation, systemBars, barIcons) and insets, transition, themeLock, cutout, keyboard, brightness; BaseActivity does edge-to-edge | [screen_config_v2.md](../../plan/delivered/screen_config_v2.md) | `[x]` |
| 0.24.3 | `plan:set` / `plan:sync`: the plan file holds the status, artisan writes the overview and MASTER tables; `skill/workflow.md` | [workflow_sync.md](../../plan/delivered/workflow_sync.md) | `[x]` |
| 0.25.0 | make:app asks multi-module (:app launcher, :feature:main, :domain, :data); make:feature / make:screen; routes, Locator, screenViewModel, BaseAndroidViewModel | [multi_module.md](../../plan/delivered/multi_module.md) | `[x]` |
| 0.25.1 | `install:skills` writes the project's agent skills (Claude Code, Codex / AGENTS.md, Cursor) for the modules it has; generators offer to update artisan first | [install_skills.md](../../plan/delivered/install_skills.md) | `[x]` |
| 0.25.2 | `make:feature --layers`: `feature/<name>/` holds `:presentation`, `:domain`, `:data` as siblings (screens no longer in the parent module) | [feature_layers.md](../../plan/delivered/feature_layers.md) | `[x]` |
| 0.25.3 | Skills `r8_keep`, `remote_keys`, `dependency_update`, `upgrade`, `release_build`, `testing` (`:ai` + `install:skills`); `.isOn` for switches; a duplicate key no longer crashes a release | [skills_v2.md](../../plan/delivered/skills_v2.md) | `[x]` |
| 0.25.4 | `make:apk` / `make:aab --release\|--debug` (replace `build:release`): builds, key and passwords in the `:ai` `release/` folder (git-ignored), then `adb install` | [make_apk.md](../../plan/delivered/make_apk.md) | `[x]` |
| 0.25.5 | Kotlin keep rule in the Firebase module's `consumer-rules.pro` against AGP 9's `packageScope` crash (`IllegalAccessError ... kotlin.text`); `make:apk --release` warns | [r8_package_scope.md](../../plan/delivered/r8_package_scope.md) | `[x]` |
| 0.25.6 | `app/proguard-rules.pro` (from the user's production rules) + an obfuscation dictionary in `:ai` `release/` + `proguardFiles` wiring (make:app, make:apk --release); `@Keep` on `MoreApp`; Language's toolbar = Settings' | [release_rules.md](../../plan/delivered/release_rules.md) | `[x]` |
| 0.25.7 | `:core:foundation:network` (Retrofit, OkHttp, Gson, coroutines, `safeCall` → `ApiResult`, consumer R8 rules); More Apps fetches through it; `make:network`; 0.25.8: `<Dev>_<App>_v_<versionName>_DD_MM_YYYY` build names | [network_module.md](../../plan/delivered/network_module.md) | `[x]` |
| 0.25.9 | a generated ViewModel loads in `onStart()`, the first time the screen shows; the Activity has no `savedInstanceState` check and no load call; a retry sends `Refresh`. Plus the agent skills, the convention page and the docs site (SEO, skills, philosophy). | [viewmodel_onstart.md](../../plan/delivered/viewmodel_onstart.md) | `[x]` |
| 0.25.10 | `BaseViewModel` / `BaseAndroidViewModel` build `state` in the open (`_state.onStart { onStart() }.stateIn(...)`), shaped by a new `ViewModelConfig` (like `ScreenConfig`); `state` is open for a chain of your own; make:feature / make:screen refresh the base module first. Docs: animated architecture diagrams, a rebuilt philosophy page, code blocks with file titles and diffs. | [viewmodel_config.md](../../plan/delivered/viewmodel_config.md) | `[x]` |
| 0.26.0 | `:core:foundation:config`, like Laravel's `config/`: `app.kt`, `ads.kt`, `splash.kt`, `language.kt`, `anim.kt`... one object each (`AppConfig.LIVE_ADS`, `LanguageConfig.LOADER`), replacing `AppSwitches.kt`; new switches (language loader and first launch, splash minimum, list style); older apps migrate with their values. Docs: "The config folder", with a playable demo. | [config_folder.md](../../plan/delivered/config_folder.md) | `[x]` |
| 0.27.0 | A service container with providers, `config:show` / `about` / `route:list`, feature flags, `make:database`, a thin App.kt, skills to match (testing and `make:ci` / `make:lint` come later) | [laravel_magic.md](../../plan/delivered/laravel_magic.md) | `[x]` |
| 0.27.0 | The app's map of screens in one file that reads like sentences, like Laravel's routes/web.php; make:guard | [navigation.md](../../plan/delivered/navigation.md) | `[x]` |
| 0.27.0 | ScreenConfig's work moves out of BaseActivity into one pipe per setting; make:pipe adds one | [screen_pipeline.md](../../plan/delivered/screen_pipeline.md) | `[x]` |
| 0.28.0 | `app:dashboard`: screens, routes, modules, ads, events and what to fix, on one page; `check:health` and five `list:` commands behind it | [dashboard.md](../../plan/delivered/dashboard.md) | `[x]` |
| 0.28.0 | three list commands, so every building block can be seen from the terminal | [list_blocks.md](../../plan/delivered/list_blocks.md) | `[x]` |
| 0.28.0 | `project:update`: every module, the workspace and the skills to this artisan in one go; the `project-update` skill has the notes for the project's own range | [project_update.md](../../plan/delivered/project_update.md) | `[x]` |
| 0.29.0 | `artisan prompt` and `$ copy prompt` on the dashboard: a task or an issue with its files, skills and checks, to paste in an agent | [fix_prompts.md](../../plan/delivered/fix_prompts.md) | `[x]` |
| 0.29.0 | An animated banner on the docs home: a developer, artisan and an AI agent build one feature together | [home_banner.md](../../plan/delivered/home_banner.md) | `[x]` |
| 0.29.0 | See It Run, a docs page behind the header's `>_` button: the commands by group, played in one big terminal | [see_it_run.md](../../plan/delivered/see_it_run.md) | `[x]` |
| 0.30.0 | `make:billing`: `:core:integration:billing`, Premium turns off ads | [make_billing.md](../../plan/queue/make_billing.md) | `[ ]` |
| 0.30.0 | Generated code comes with passing tests; `artisan test`, 207 edge cases, tests that grow with the app, a Tests page on the dashboard and in the docs | [testing.md](../../plan/testing.md) | `[~]` |
| 0.31.0 | Native ads, shimmers and More Apps mirror in Arabic and Urdu; Google's "i" stays top right with its corner free; `project:update` edits the app's copies | [ads_rtl.md](../../plan/delivered/ads_rtl.md) | `[x]` |
| 0.31.0 | 207 edge cases in the scaffold (`list:cases`, the skill `edge-cases`); `make:app` writes `CLAUDE.md`, `AGENTS.md` and the skills; the agent keeps the workflow itself | [artisan_project.md](../../plan/delivered/artisan_project.md) | `[x]` |
| 0.31.0 | `make:update`: in-app update + review in `:core:firebase` | [make_update.md](../../plan/queue/make_update.md) | `[ ]` |
| 0.32.0 | `make:notify`: push (FirebaseMessagingService) + Notifier in `:core:firebase` | [make_notify.md](../../plan/queue/make_notify.md) | `[ ]` |
| 0.33.0 | `make:worker`: a WorkManager worker + its schedule | [make_worker.md](../../plan/queue/make_worker.md) | `[ ]` |
| 0.34.0 | `check:release` + gate in `make:apk` / `make:aab --release` | [check_release.md](../../plan/queue/check_release.md) | `[ ]` |
| 0.35.0 | `deps:outdated` / `deps:update` | [deps.md](../../plan/queue/deps.md) | `[ ]` |
<!-- /artisan:plans -->
