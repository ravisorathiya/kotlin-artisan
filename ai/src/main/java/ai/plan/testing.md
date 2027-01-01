# Proven code: tests from every generator, `artisan test`, edge cases, a Tests page

Version: 0.30.0
Workflow: v_0_17
Summary: Generated code comes with passing tests; `artisan test`, 207 edge cases, tests that grow with the app, a Tests page on the dashboard and in the docs
Status: `[~]` (2026-12-30)

## What the user asked (2026-12-30)

- "It doesn't just boilerplate random code, it writes proven, test-covered code": like Laravel's starter apps, to win adopters' trust.
- `make:app` runs its tests at the end and shows them in the terminal, with the number of edge cases covered.
- Container bindings, fake repositories and constructor injection make testing easy; tests grow with domain, data and ViewModels, the important edge cases first.
- Passed and failed with clear names and groups in the terminal and on the dashboard, and a prompt to copy for a failure.
- The docs show the loop: `make:app -> test -> pass -> ok`, `fail -> fix it -> ok`; and for a feature: a feature in mind, scaffold it with artisan, hand it to
  the agent: **make it, check it, fix it, confirm it**.
- Also: compileSdk and targetSdk 37, minSdk 28, and the libraries at their latest version.

- "The best of both worlds" (2026-12-30): test-driven with the ready-made cases, and the other way round: code it, find the possible edge cases, write their
  tests. So the project scales. The tone: artisan helps you write the code **like it's your next big thing**.

## Two ways in, one finish

| | Test first | Code first |
|---|---|---|
| Start | `list:cases <area>`: pick the ready-made cases that apply | write the feature, as always |
| Then | `test:sync <feature> --cases TC-168,...` writes them as "to write"; write each test, see it fail | `check:tests <feature>` names what has no test and the cases that may apply |
| Then | write the code until they pass | write their tests; what fails is a bug found early |
| Finish | `artisan test <feature>` green | the same |

- Neither is the default: the skill `edge-cases` asks the agent to say which one it takes. New logic with known rules: test first. A screen being explored, or
  code that exists: code first. A bug fix: always test first.
- `check:tests` suggests cases from what the code has (a search field, a list, a network call, an ad placement). It says "may apply": a person or an agent decides.

## Decisions

- JUnit 4, Truth, coroutines-test, Turbine; Robolectric where a real Context is needed (the user, 2026-12-22). No Kotest, no mocking library.
- Edge cases (`assets/test_cases.md`, 207): shipped publicly, used before and after coding (the user, 2026-12-30).
- Groups: **Features / App start / Foundation**; rows **Rules / Data / Screen / Wiring**; words **passed, failed, to write, no test yet**. The same in the terminal, on the
  dashboard and in prompts.
- A number comes from a real run, with its date. An `@Ignore` test is "to write", never passed. No empty test to raise the number.
- A prompt for a failure says: fix the code, not the test.
- The testing module is `:core:platform:testing`, not `foundation`: `ScreenRule` makes a `BaseViewModel`, and a module uses only its own layer or the ones below.
- A ViewModel takes a value or a property reference (`SettingsViewModel(savedTheme = AppPrefs::theme)`) where an interface would have one member.
- **Not answered by the user:** does a release stop on an open P0 case? Assumed: it lists them and still builds; a red unit test stops it (`--skip-tests` goes on).

## Steps

1. [x] The scaffold comes with passing tests: `TestSetup.kt`, `templates/testing/`, `test` lines in each `files.txt`, `Container.verify()`.
2. [x] `artisan test` (`Testing.kt`), prompts for a failure, `make:app` ends with its tests.
3. [x] The edge cases: `templates/ai/test/`, `list:cases`, the skill `edge-cases` with both ways in ([artisan_project.md](delivered/artisan_project.md)). `test:set` moved to step 4.
4. [ ] Tests grow with the app: `test:set` (a result per case), `test:sync` (`--cases`), `check:tests` with the cases that may apply.
5. [ ] The numbers: the dashboard's Tests page, the docs page "Tested From Day One" with the two loops and the two ways in, "like it's your next big thing", `proveApp`.

## Found by the tests

- The first load's `loading = true` never reached the screen: `_state.onStart { onStart() }` holds the state back until the load is done. Now `withLoad`.
- `SplashViewModel` read the shared `state`, which stops when nobody watches (an ad covers the splash). Now `_state`.
- `bumpCatalogVersion` did nothing when a version and a library had the same key (`material`).

## Done

Stage 1 (2026-12-30), installed locally:
- A new app has 85 passing tests with two features, one of them `--layers` (multi-module), 71 with one module. Both build at SDK 37 with Kotlin 2.5.0, also with a database (KSP).
- Every test class was seen red once: the code it covers was broken on purpose. The splash needed one more test for that.
- An app made by 0.29.0, then `project:update`: the tests are added, 60 pass, it builds. Its Splash, Language and Settings stay as they are.
- The docs home: 17 tabs with icons and arrows, from `make:app` to the test (`SHOWCASE` in `docs/home.js`); Instrument Sans.
- Not checked: a real phone.
- Added on the way (the user, 2026-12-30): the skill `new_battery` and the docs page Add a Battery. The skill says **where**, the agent decides **what**, the developer
  decides **whether** and watches the shape. Proven by following it: a reminders module in a scratch app builds, with 87 tests passing.

Stage 2 (2026-12-30), installed locally:
- `Testing.kt` (find, group, run, read the reports, print) and `TestPrompt.kt` (`artisan prompt tests`, `test:<Class>`). The last run is `test/last_run.json` in the
  workspace, git-ignored; a run of one feature leaves the other results as they were. The dashboard reads the same file in stage 5.
- The release gate runs first, before a key or the build file is touched.
- Seen in a scratch app: green, two wrong values, a missing binding, a compile error. Each prompt named the right file and line.
- A test class that ran and left no result is named, so the count can't be short in silence (the first try lost 19 tests).
- A brand-new single-module app: `make:app` built it and ended with its own 65 tests, all passing.
- The look (the user's ask, 2026-12-30: "like Laravel, which passes, which fails"): every test by name with its time, PASS / FAIL on each layer, the failures in full
  at the end. `--compact` is a line per feature; `make:app` and a release build print that. An old `camelCase` name is shown as words.
- From stage 5, done early (the user's ask): the dashboard's Tests page and overview panel, from `test/last_run.json`. Still open there: `check:health tests`, the edge cases.
- Live (the user's ask): `templates/testing/live.gradle`, an init script in `build/artisan/`, writes a line per test; `TestLive.kt` redraws the card that runs. Gradle's own
  output can't do it: it holds a task's lines back. It works with parallel modules and the configuration cache, and makes the tests run every time.
- Published in 0.30.0 (2026-12-30): stages 1 and 2, and the dashboard's Tests page. Stages 3 to 5 come in a later version.
