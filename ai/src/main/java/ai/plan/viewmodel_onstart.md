# 0.25.9: screens load their own data in onStart()

Version: 0.25.9
Workflow: v_0_17
Summary: a generated ViewModel loads in `onStart()`, the first time the screen shows; the Activity has no `savedInstanceState` check and no load call; a retry sends `Refresh`. Plus the agent skills, the convention page and the docs site (SEO, skills, philosophy).
Status: `[x]` (2026-12-14)

## What the user asked

- "viewmodel init block should be the thing to do default load stuff, rather than savedInstanceState == null".
- Use the `onStart` pattern with a state data class in a StateFlow.

## Decisions

- `BaseViewModel` and `BaseAndroidViewModel` get an open `onStart()`. `ScreenStore` runs it on the first collect of
  `state` (`onStart` before `stateIn`, `WhileSubscribed(5 s)`), so a rotation doesn't load again.
- Generated screens: `override suspend fun onStart() = load()`, a private `load()` with the screen's body, and
  `Action.Refresh` for a retry button. `Action.Load` is gone from new screens.
- Existing ViewModels (Splash, Settings, Language) keep their constructor state: no flash, and no change.
- MainActivity (`askNotificationsOnce`) and LanguageActivity (radar) keep their `savedInstanceState` guards: one-time
  UI, not data.

## Done

- Templates: `base/ScreenStore`, `base/BaseViewModel`, `base/BaseAndroidViewModel`, `feature/ViewModel`,
  `feature/AndroidViewModel`, `feature/Action`, `feature/Activity`, `feature/State`; `Features.kt` `{{LOAD}}` indentation.
- Skill templates: `app_map`, `network`, `testing` show `onStart()`; `network` README stub.
- Docs: the philosophy page, the agent skills page, the screens, conventions, network and update pages.
- `ai/skill/pull_request.md` (repo skill for reviewing and merging a pull request).

Followed by 0.25.10: [viewmodel_config.md](viewmodel_config.md) (a default state, ViewModelConfig, control).

## Verify

- `./gradlew test installDist` passes (DocsSyncTest, the skill-list test, the feature tests).
- Not yet: a generated screen in a copy of an Android project (generate with `make:feature`, rotate, confirm one load);
  the docs pages in a browser (the live site is the check).
