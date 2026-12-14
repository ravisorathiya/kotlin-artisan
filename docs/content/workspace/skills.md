# Agent skills

::: tip The code is for you, the skills are for your agent
Both come from the same artisan, so they never disagree. Update artisan, and the next generator or `install:skills` teaches
your agent the new way too.
:::

## How the dots connect

<div class="flow" role="img" aria-label="artisan writes your code, writes a skill for each module, copies the skills into each agent's folder, and the agent reads the skill before it edits">
<span class="flow-pulse" aria-hidden="true"></span>
<span class="flow-node"><b>1</b> artisan writes your code</span>
<span class="flow-node"><b>2</b> a skill for that module</span>
<span class="flow-node"><b>3</b> agent folders: .claude, .agents, .cursor</span>
<span class="flow-node"><b>4</b> the agent reads it before it edits</span>
</div>

<div class="loop" role="img" aria-label="Update artisan, run a generator or install:skills, unedited skills refresh and edited ones get a .new, and the agent learns the new rule">
<span class="loop-node">Update artisan</span>
<span class="loop-arrow">→</span>
<span class="loop-node">run a generator or <code>install:skills</code></span>
<span class="loop-arrow">→</span>
<span class="loop-node">unedited skills refresh, edited ones get a <code>.new</code></span>
<span class="loop-back">↺ the agent learns the new rule</span>
</div>

## For the developer, for the agent

<div class="why-row two">
<div class="why yes">
<p class="why-title">For you</p>
<ul>
<li>The same how-tos sit in the <code>:ai</code> workspace, one file per topic, in plain words.</li>
<li>You run the commands; the skills explain the reason behind each step.</li>
<li>Your team's rule goes into a skill once, and every agent follows it.</li>
</ul>
</div>
<div class="why yes">
<p class="why-title">For your agent</p>
<ul>
<li>It reads each skill's description and loads the one that matches the task.</li>
<li>It follows this project's way instead of guessing a new one.</li>
<li>It knows the release, Firebase, ads and network rules before it edits a line.</li>
</ul>
</div>
</div>

## Run it

```sh
artisan install:skills                  # every agent, the skills for what this project has
artisan install:skills --agent claude   # Claude Code only
artisan install:skills --all            # every skill, even for modules not added yet
```

You don't have to remember it: `make:app`, `make:ads`, `make:firebase` and `make:ai` refresh the skills they bring, and
artisan asks **Update first?** before a generator when a newer release is out.

## Which skill when

| Skill | Use it for | Comes with |
|---|---|---|
| `artisan` | the commands that generate and check the app | always |
| `permission`, `crash-hardening`, `r8-keep` | runtime permissions, crash stack traces, reflection classes | always |
| `dependency-update`, `upgrade`, `release-build` | libraries, AGP and SDK levels, the signed release | always |
| `app-map`, `feature`, `bootstrap`, `theme`, `testing` | the layers, a new screen, the core modules, colours, ViewModel tests | the app |
| `firebase`, `analytics-events`, `logging`, `remote-keys` | Firebase, events, logs, Remote Config values | Firebase |
| `ads`, `wire-ad` | a banner, native or interstitial, and placing one in a screen | ads |
| `network` | a Retrofit API, a repository with `safeCall`, errors on screen | network |
| `workflow` | plans, stages, bug lists, the release folder | the `:ai` workspace |

## Where they land

| Agent | Folder | Also |
|---|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` | |
| Codex and other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` | a list in `AGENTS.md`, between `<!-- artisan:skills -->` markers |
| Cursor | `.cursor/rules/artisan-<name>.mdc` | |

## How a skill stays current

1. Update artisan (`artisan self:update`).
2. Run a generator, or `artisan install:skills`.
3. A file you never edited is refreshed. A file you edited keeps your text, and the new version goes next to it as `.new`.
4. Merge the two, then delete the `.new`.

Each skill carries a managed marker with a hash of its text. That is how artisan tells an untouched file from one you changed.

## Teach it your rule

Open a skill and add your team's rule under the artisan text, for example "our screens always log `_on_resume`". On the next
run, artisan keeps your edit and shows the new artisan text as `.new`, so nothing you wrote is lost.

::: info Remove it
`artisan purge skills` removes what `install:skills` wrote and leaves the rest of `AGENTS.md` alone.
:::

## Takeaways

- The skills are the same conventions as the generators, written for an agent.
- Update artisan, run one command, and your agent knows the new way.
- Edit a skill freely: artisan never overwrites an edit, it shows the new version next to it.
- One skill per module, installed only for what your project has.
