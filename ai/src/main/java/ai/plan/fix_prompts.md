# Copy a prompt for your AI agent

Version: 0.29.0
Workflow: v_0_17
Summary: `artisan prompt` and `$ copy prompt` on the dashboard: a task or an issue with its files, skills and checks, to paste in an agent
Status: `[x]` (2026-12-29)

## What the user asked (2026-12-29)

A button on the dashboard that copies a prompt with enough context, so an agent knows exactly what to solve. It has to feel like a terminal:
artisan is CLI first.

## Decisions (the user, 2026-12-29)

- One issue, an area, or everything shown (filters included). "Good to know" stays out unless it is asked for.
- The same text in the terminal: `artisan prompt [area|issue|all]` (it was `check:health --prompt` for a day, never published).
- "Copy context" for a screen or a module, in the same build.
- A copy opens a dark terminal: the command types itself, then what it prints.

## One system (the user, 2026-12-29)

"A connected ecosystem of an artisan driven project": a command builds it, a prompt hands it over, a skill does it your way, a check proves it.

- `artisan prompt [screen|module|area|issue|all] ["task"]`: shown and copied at a terminal; only the text in a pipe or for an agent.
- Prompts name the skills for the job (`SKILL_WORDS`, `AREA_SKILLS`); every skill ends with **Connected**; generators end with `suggestPrompt`, checks with
  `sayFixPrompt`. `PromptTest` keeps it linked: a new skill needs its words and its Connected table.
- Docs: "artisan pairs with AI, not against it", with a reminder (`::: agent`) where it makes sense. The rules are in `skill/docs_site.md`.

## How it fits

- `commands/Prompts.kt` writes all prompt text, from the guides of `HealthFix.kt`. A new `Fault` needs a look at `advice()` and `wholeList()`.
- `templates/dashboard/prompt.js` joins the pieces for the issues the page shows, and finds the command that prints the same. `HealthFixTest`
  runs it with Node and compares it with Kotlin's text (skipped without Node).
- `<ASK>`: only the developer has the value. `<HIDDEN>`: a secret. The rules at the end come along only when the text has one.
- Only the prompt goes to stdout, as UTF-8; the rest goes to stderr.

## Done (2026-12-29)

- The files above, `Health.kt`, `Dashboard.kt`, the page (`CopyPrompt`, `Term` in `ui.js`), docs, the `artisan` skill, a new `data.js` for the demo.
- Tried on a made-up PhotoCraft (`make:app --multi`, two features, a guard, a pipe): the page in headless Chrome (every button, filters, over the fix
  window, `C` / `Esc`, focus, a refused clipboard, reduced motion, light and dark, 390 px); the copied text is what the command prints. A script did only what the
  prompt says: what was left was the AdMob ids it asks for.

Not checked: a real agent, PowerShell's own pipe with emoji in the code, macOS, Linux, Firefox and Safari.

## Later, the user liked the idea but not now

- `artisan prompt <plan>`: hand over a plan of the workspace. `--run`: start the agent with the prompt in it.
- A crash prompt: the last crash from the phone, with the lines of the app's code in it.
- A build error prompt: only the real Gradle errors, with their files and lines.
