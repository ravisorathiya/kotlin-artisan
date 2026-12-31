# Agent Skills

::: tip The code is for you, the skills are for your agent
Both come from the same artisan, so they never disagree. Update artisan, and the next generator or `install:skills` teaches
your agent the new way too.
:::

## Artisan first

Ask an agent for a new [screen](#/basics/screens) and it starts typing files. With the skills installed, its first rule is another one:
**look for a command before writing by hand.** It applies whenever you ask it to make, scaffold, show, check, manage
or remove something.

```story in order
You ask, in your own words | "Add a database for photos." |
The agent looks before it writes | Is there a command for that? | artisan find database
The command does the setup | The same way as in every app. | artisan make:database
The agent writes the rest | Only what is special to your app. |
```

No command fits? The agent writes the code by hand, in the shape the area's skill describes, and in the place its [building block](#/architecture/building-blocks) gives it.

## How the dots connect

::: steps
### 1. Run a generator

A generator writes the code, and the skill that explains it. Nothing to install by hand.

```sh
$ artisan make:ads
  :core:integration:ads  the module, wired in
  AdPlacements.kt        your placements, one line each
  Agent skills: 4 file(s) added or refreshed
```

### 2. A skill is written

A skill is a plain Markdown how-to: when to use it, then the exact steps, file by file.

```markdown
---
name: artisan-wire-ad
description: Use to place an ad in a screen, step by step:
  the keys, the AdPlacements line, the layout slot, the call.
---
# Skill: Wire ad X into screen Y

Use this when the developer says "wire <ad> in <screen>"
(or "add a banner to the gallery screen", "native in the exit sheet", ...).

## 0. Read the request
... the ad, the screen, where and when; then each step,
    with its file and the exact line.
```

### 3. Every agent gets it

Every agent you use gets the same skill, in the folder it reads.

```text
.claude/skills/artisan-wire-ad/SKILL.md  Claude Code
.agents/skills/artisan-wire-ad/SKILL.md  Codex, others
AGENTS.md                                + the list of skills
CLAUDE.md                                what artisan is
.cursor/rules/artisan-wire-ad.mdc        Cursor

One skill, three places: each agent reads the folder it knows.
```

### 4. Your agent uses it

Ask in plain words. The agent picks the skill and follows artisan's conventions, step by step.

```text
you    add a native ad to the editor screen
agent  Using skill artisan-wire-ad.
agent  AdsConstant.kt   var editorNativeAd by remoteAdUnit(…)
agent  AdPlacements.kt  val editor = Placement.native(…)
agent  activity_editor  the ad slot, at the bottom
agent  EditorActivity   the call, one line
agent  event.md         editor_native_* events
```

### 5. Update, it learns

Update artisan and the skills come with it. One you changed is kept: the new text arrives as a .new.

```sh
$ artisan self:update
$ artisan project:update
  artisan-wire-ad/SKILL.md: updated (unchanged by you)
  artisan-network.mdc: you edited it: a .new is next to it
    merge, then delete the .new
```
:::

Step 5 loops back to 4: every update teaches your agent the new rule.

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

## It knows what artisan is

Say "artisan" to an agent in a new chat, and it may think of Laravel. Not in your project: `make:app` writes a short part in `CLAUDE.md` and
`AGENTS.md`, the files an agent reads first. It says that artisan made this app, to look for a command first, to read the
[edge cases](#/commands/checks) before it builds, and to keep the plans itself. What you wrote in those files stays.

## Run it

You can also install them yourself, for one agent or for all:

```sh
artisan install:skills                  # every agent, the skills for what this project has
artisan install:skills --agent claude   # Claude Code only
artisan install:skills --all            # every skill, even for modules not added yet
```

You don't have to remember it: `make:app`, `make:ads`, `make:firebase`, `make:network`, `make:database` and `make:ai` refresh the skills they bring, and
artisan asks **Update first?** before a generator when a newer release is out.

## Which skill when

You don't pick a skill: the agent does, from the task. But it's good to know what it has:

| Skill | Use it for | Comes with |
|---|---|---|
| `artisan` | The commands that generate and check the app | Always |
| `edge-cases` | The cases to get right before a feature is built, by area | The `:ai` workspace |
| `project-update` | Moving this project to a newer artisan: what changed since its version, and the steps left | Any artisan module |
| `permission`, `crash-hardening`, `r8-keep` | Runtime permissions, crash stack traces, reflection classes | Always |
| `dependency-update`, `upgrade`, `release-build` | Libraries, AGP and SDK levels, the signed release | Always |
| `app-map`, `feature`, `bootstrap`, `theme`, `testing` | The layers, a new screen, the core modules, colours, ViewModel tests | The app |
| `figma-screen` | A screen from a Figma design, checked on a phone against the export (`scripts/figma_compare.py`) | The app |
| `firebase`, `analytics-events`, `logging`, `remote-keys` | Firebase, events, logs, Remote Config values | Firebase |
| `ads`, `wire-ad` | A banner, native or interstitial, and placing one in a screen | Ads |
| `network` | A Retrofit API, a repository with `safeCall`, errors on screen | Network |
| `workflow` | Plans, stages, bug lists, the release folder | The `:ai` workspace |

## Where they land

Each agent looks in its own folder, so the same skill is written in each:

| Agent | Folder | Also |
|---|---|---|
| Claude Code | `.claude/skills/artisan-<name>/SKILL.md` | The same block in `CLAUDE.md`, without the list |
| Codex and other `AGENTS.md` agents | `.agents/skills/artisan-<name>/SKILL.md` | A list in `AGENTS.md`, between `<!-- artisan:skills -->` markers |
| Cursor | `.cursor/rules/artisan-<name>.mdc` | |

## How a skill stays current

1. Update artisan (`artisan self:update`).
2. Run `artisan project:update`, a generator, or `artisan install:skills`.
3. A file you never edited is refreshed. A file you edited keeps your text, and the new version goes next to it as `.new`.
4. Merge the two, then delete the `.new`.

Each skill carries a managed marker with a hash of its text. That is how artisan tells an untouched file from one you changed.

After you rename something, `artisan check:skills` finds the skills that still use the old name.

## Teach it your rule

Open a skill and add your team's rule under the artisan text, for example "our screens always log `_on_resume`". On the next
run, artisan keeps your edit and shows the new artisan text as `.new`, so nothing you wrote is lost.

::: info Remove it
`artisan purge skills` removes what `install:skills` wrote and leaves the rest of `CLAUDE.md` and `AGENTS.md` alone.
:::

## A skill is found by its prompt

`artisan prompt gallery "add a banner"` names the skills for that job, so the agent opens the right one first. Each skill ends with **Connected**:
the prompt to start from, its commands, the check that proves the work, and the skills next to it. How it all fits:
[You and Your Agent](#/workspace/agent).

## From here

Skills teach an agent *how*. The [`:ai` workspace](#/workspace/ai) tells it *what*: the plans, the events, what's done
and what's next. You and your agent then drive on the same road: [The Steering Wheel](#/guide/steering-wheel).

## Takeaways

- The skills are the same conventions as the generators, written for an agent.
- Update artisan, run one command, and your agent knows the new way.
- Edit a skill freely: artisan never overwrites an edit, it shows the new version next to it.
- One skill per [module](#/architecture/structure), installed only for what your project has.
