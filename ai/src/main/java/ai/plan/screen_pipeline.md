# Plan: The Screen Pipeline (make:pipe, list:pipes, purge pipe)

Version: 0.27.0
Workflow: v_0_17
Summary: ScreenConfig's work moves out of BaseActivity into one pipe per setting; make:pipe adds one
Status: `[x]` (2026-12-23). PLANNED

## Decisions (the user, 2026-12-22)

- Name: **the Screen Pipeline**. "The Override sets it, the Pipeline does it."
- ScreenConfig only. ViewModelConfig stays read in BaseViewModel (three settings).
- `make:pipe` is the generator it unlocks, and the first thought for any new screen behaviour, for developers and
  agents alike (skill `screen_pipeline.md`, artisan.md, app_map.md, feature.md, the Override page).
- Kinds: on/off, one of (enum), several of (Set of an enum), a value (Long/Int/Float/String, null = off), none (opt-in).
- No version until the user keeps it (CHANGELOG under `## Unreleased`).

## Done

- **The timetable, like routes.kt (2026-12-23, the user asked; "pipe name is fine").** `screen/pipeline.kt`
  (app-owned) says when each pipe runs, one line each: `KeepScreenOnPipe runs onCreate`,
  `IdleLockPipe runs onResume and onTouch`. A pipe is `val XPipe = pipe { }` with `screen` and `config` inside
  (the user found `override fun BaseActivity.act` weird; make:pipe's verbs are `private fun x(screen: BaseActivity)`).
  The engine is
  `screen/ScreenPipeline.kt` (managed): `Moment`, `Moments`, `Timing` (so `and` chains after `runs`: infix is
  left-associative), `pipeline { }`, `noPipes`, `BaseActivity.flow(moment)`. `ScreenConfig.pipes` is a `Pipeline`.
  make:pipe `--when` (was `--hook`); `addPipeLine` / `removePipeLine` / `pipeMoments` in Pipes.kt; list:pipes
  column "Runs". `ScreenConfig.kt` is a box header, one line per field with no comment, one-line enums (the user:
  "variable should be enough to explain"); purge finds a setting by its name.
- **Studio's format (2026-12-23, the user asked: Ctrl+Alt+L must change nothing).** No lined-up columns anywhere
  (alignRoutes / alignPipes / alignScreenConfig removed), lines of 100 at most in the templates artisan writes into.
  Checked with Android Studio's format.bat on a fresh scratch app (`fx8`, 47 files): no diff. Tests:
  `reformattedLines`. Scratch `fx5`: every kind, a feature screen's own
  `pipeline { FullScreenVideoPipe runs onCreate and onResume }`, `:app:compileDebugKotlin` passes.
- **Restyled to read like a poem (2026-12-23, the user asked).** Hooks are member extensions
  (`override fun BaseActivity.created(config: ScreenConfig)`); the window work moved to named verbs in
  `screen/Window.kt` (keepScreenOn, blockScreenshots, shineAtFullBrightness, turn, makeRoomForKeyboard, lockTheme,
  fitCutout, skipAppOpenAds, contentRoot, padsTop / padsBottom / liftsContent). make:pipe writes one line per case
  and a private verb per case (`pipeVerb`: a name the Activity has gets "Screen", BLOCK → blockScreen).
  `list:pipes` reads both hook forms. Scratch `fx4`: every kind generated, `:app:compileDebugKotlin` passes.
- `templates/base/`: `screen/ScreenPipe.kt` (6 hooks), `screen/ScreenPipeline.kt` (the ordered list + marker),
  11 pipes holding BaseActivity's old code line for line, `ScreenConfig.pipes` + markers, BaseActivity thin.
- `ScreenConfig.kt` and `screen/ScreenPipeline.kt` are app-owned (`ModuleKind.BASE.owned`): written once. A copy
  still marked `artisan:managed` (an app from 0.26) is replaced when unchanged, else a `.new` goes next to it.
  `refreshCoreCode` handles that (`ownedRefresh`); make:screen and make:pipe run it, so old apps get the pipeline.
- `commands/Pipes.kt`: `make:pipe` (asks or flags `--kind --values --type --when --doc`), `list:pipes`,
  `purge pipe <name>` (dispatched from `purge`).
- Tests: FeaturesTest (every kind, refused twice, list:pipes, purge back to make:app's text, the old-app refresh),
  AppSetupTest (no if/when in BaseActivity, 11 pipes with files).
- Docs: the Override page "The Screen Pipeline: who does the work" (tree, hooks, make:pipe with 5 realistic previews,
  list:pipes, by hand, rules); generators.md `## make:pipe`; checks.md + index.md; philosophy row; screens.md link.
- Skill `screen_pipeline.md` (AGENT_SKILLS when the base module exists), README rows, CHANGELOG.
- 2026-12-23, the user: "proper naming, like an override interface method", and "a dedicated module for pipeline so
  it scales". Each pipe is `object XPipe : ScreenPipe { override fun handle(screen, config) }` (the user picked
  `handle`, Laravel middleware's name; `pipe { }` and `PipeScope` are gone). The pipes, `Window.kt` and the timetable
  `pipeline.kt` (`val appPipeline`) moved to `:core:platform:pipeline` (`ModuleKind.PIPELINE`, `templates/pipeline/`).
  The engine stays in base: BaseActivity calls it and `ScreenConfig.pipes` holds a `Pipeline`, so a module base
  depends on would loop. The module installs the timetable with App Startup (`PipelineInitializer` →
  `ScreenPipeline.install(appPipeline)`); `flow()` errors when nothing is installed. Bootstrap has `api` pipeline.
  `ensurePipelineModule` (Pipes.kt) adds the module to a 0.26.0 app on make:pipe / make:screen. Base dropped its
  `common` dependency (only InsetsPipe used it). Verified: 186 tests; scratch fx9 (make:app --multi, every pipe kind,
  a feature's own `MainOnlyPipe` + `FullScreenVideoPipe runs onCreate and onResume`) compiles; list:pipes and purge
  dry-run right; Studio's formatter leaves the module unchanged. Apps made with the earlier local builds (pipes in
  base) aren't migrated: never released.

## Verify

- Scratch app (`scratchpad/fx`, make:app --multi): `:core:platform:base:compileDebugKotlin` passes with the pipeline.
  The scratch app pins Firebase BOM 34.10.0: 35.x pulls measurement 24.0.0 built with Kotlin 2.4 metadata, which a
  Kotlin 2.2 project can't read (open question to the user: pin the BOM or raise Kotlin).
- VERIFY ON DEVICE: a screen with `copy(keepScreenOn = true, orientation = Orientation.SENSOR)` and one without; a
  `make:pipe` pip on a player screen (Home → PiP).

## Published: 0.27.0 (2026-12-23)

The user said "publish with new version" and picked 0.27.0 for the whole batch (the container, routes.kt, flags,
make:database, about / config:show / route:list, this pipeline, the figma-screen skill, `:config` at the root).
The Firebase BOM question: the user chose to raise Kotlin, not pin the BOM. `make:app` declares Kotlin 2.4.21 at
the root when the project's is older (`raiseKotlin`, AppSetup.kt); a fresh scratch app (fx11) compiles on BOM 35.3.0
with nothing pinned. The pipeline module stays at `:core:platform:pipeline` (the user, 2026-12-23).
`gradle/gradle-daemon-jvm.properties` stays out of the commit.
