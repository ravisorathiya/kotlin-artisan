# 0.25.1: install:skills, update before a generator

Version: 0.25.1
Workflow: v_0_17
Summary: `install:skills` writes the project's agent skills (Claude Code, Codex / AGENTS.md, Cursor) for the modules it has; generators offer to update artisan first
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

An `artisan install:skills` that installs the skills for the scaffolded setup, so whatever agent works in the project
uses the modules the way this app does. And when a command like `make:app` runs and an update is out, wire
`self:update` in so the user updates smoothly before important commands.

## Decisions

- 2026-12-12: all three agents: Claude Code (`.claude/skills/artisan-<name>/SKILL.md`), Codex and other AGENTS.md
  agents (`.agents/skills/artisan-<name>/SKILL.md` + a marked block in `AGENTS.md`), Cursor
  (`.cursor/rules/artisan-<name>.mdc`). Project level only, never global.
- Self-contained copies of `templates/ai/skill/*.md` (works without `:ai`), links rewritten to the installed copies.
  Managed marker after the frontmatter: unedited = refreshed, edited = `.new` next to it.
- Only the skills for what the project has (ModuleKind detection); `--all` for every one. A new `artisan` skill (the
  CLI flow) for every project, also in the `:ai` workspace.
- `make:app`, `make:ads`, `make:firebase`, `make:ai` refresh installed skills by themselves; otherwise one hint line.
- Update gate: before `make:*` and `install:skills`, "Update first?" (Enter = yes) when the cached latest is newer.
  Yes: update, then the same command re-runs on the new version (macOS / Linux) or prints the line to run again
  (Windows). No: `skipped` in `update.json`, not asked again for that version. Never with `-y`, scripts, agents, CI.
- `purge skills` removes the files and only artisan's AGENTS.md block.
- Version 0.25.1 (0.25.0 installed, not published; billing stays 0.26.0).

## Done

- `commands/Skills.kt`: `AGENT_SKILLS`, `SkillAgent`, `installSkills`, `withAgentsBlock`, `afterGeneratorSkills`,
  `install:skills`. `Main.kt`: registered, the gate before dispatch, the skill refresh after it.
- `commands/Update.kt`: `installRelease(latest, home, rerun)`, `shouldAskBefore`, `UpdateCheck.gate`, `skipped` kept.
- `commands/Purge.kt`: `skills` kind. `commands/Ai.kt`: `skill/artisan.md` in `AI_TEMPLATE_FILES`.
- `templates/ai/skill/artisan.md` + both READMEs.
- README (table, Updating, "Your agent knows the app"), `docs/content/commands/{tools,index}.md`,
  `docs/content/workspace/ai.md`, CHANGELOG, version.
- `SkillsTest`: detection, formats and links, second run unchanged, `.new` for an edited file, AGENTS.md block,
  purge, the gate's truth table.

## Verify

- [ ] In a copy of a make:app project: `install:skills`, run again (all current), edit one (→ `.new`), `make:ads`
  adds the ads skills, `purge skills`.
- [ ] Gate: a copy built with `-PreportedVersion=0.20.0` asks before `make:feature`; `n` isn't asked again; `-y` never.
