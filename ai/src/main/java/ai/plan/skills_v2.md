# 0.25.3: six more agent skills, safer Remote Config switches

Version: 0.25.3
Workflow: v_0_17
Summary: Skills `r8_keep`, `remote_keys`, `dependency_update`, `upgrade`, `release_build`, `testing` (`:ai` + `install:skills`); `.isOn` for switches; a duplicate key no longer crashes a release
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

More skills for the agents in their apps, through `install:skills`: migrating to the latest versions, updating
dependencies without breaking the build, `@Keep` on classes at the class level so R8 can't cause runtime crashes,
and AdsConstant keys that can break at run time because of their dynamic values ("fix if needed"). Also a release
build skill and a ViewModel test skill.

## Decisions

- 2026-12-12: six skills, in the house format, for every project unless noted: `r8_keep`, `dependency_update`,
  `upgrade`, `release_build`; `remote_keys` with the Firebase module; `testing` in a `make:app` app.
- AdsConstant: the code already guards case and spaces (`Ads.isYes`, `UpdateDialog`), the cooldown is clamped, and
  cleartext is allowed only for the feed hosts. The real gaps: the READMEs and skills taught `== "yes"`, and a
  duplicate key crashed a release at start-up. Fixed with `String.isOn` in `RemoteValue.kt` and a logged duplicate
  in release. `Ads.kt` / `AdPlacements.kt` don't import `isOn`, so `make:ads` still works on an older Firebase module.
- No `min` on `remoteInt`: `remote_keys.md` tells the reader to clamp where the value is used.

## Done

- `templates/ai/skill/{r8_keep,remote_keys,dependency_update,upgrade,release_build,testing}.md`, rows in
  `skill/README.md` and `templates/ai/README.md`; links from `crash_hardening`, `firebase_module`, `artisan`.
- `Skills.kt` `AGENT_SKILLS` (6 entries), `Ai.kt` `AI_TEMPLATE_FILES`.
- `RemoteValue.kt.stub` (`isOn`, release-safe duplicate), `Ads.kt.stub` (`isYes` takes 1 / on too),
  `UpdateDialog.kt.stub` (`isOn`), `== "yes"` → `.isOn` in the ads / analytics READMEs and `firebase_module.md`.
- README (AI agents), `docs/content/workspace/ai.md`, `docs/content/commands/tools.md`, CHANGELOG, version.
- `SkillsTest`: the new skills per kind of project. `./gradlew test installDist` passes.

## Verify

- [x] Copy of ArtisanPlay (2026-12-12): `install:skills` added all 19 skills for each of the 3 agents, the six new ones
  included; a second run left all 58 files "already current"; no broken links between installed skills. ArtisanPlay keeps its
  own `RemoteValue.kt` / `UpdateDialog.kt`, so the new templates weren't compiled there: the item below is still open.
- [ ] A `make:app` project compiles with the new `RemoteValue.kt` / `UpdateDialog.kt`; `updateNow = "Yes"` shows the
  dialog.
