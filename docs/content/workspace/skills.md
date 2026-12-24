# Agent skills

::: tip The code is for you, the skills are for your agent
Both come from the same artisan, so they never disagree. Update artisan, and the next generator or `install:skills` teaches
your agent the new way too.
:::

## artisan first

Ask an agent for a new screen and it starts typing files. With the skills installed, its first rule is another one:
**look for a command before writing by hand.** It applies whenever you ask it to make, scaffold, show, check, manage
or remove something.

```flow
"you: add a database for photos" --> "artisan find database" --> "artisan make:database" --> "it writes only what is special to your app"
```

No command fits? The agent writes the code by hand, in the shape the area's skill describes.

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
$ artisan install:skills
  artisan-wire-ad/SKILL.md: updated (unchanged by you)
  artisan-network.mdc: you edited it: a .new is next to it
    merge, then delete the .new
  Re-run after artisan updates; files you edited are kept.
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
| `figma-screen` | a screen from a Figma design, checked on a phone against the export (`scripts/figma_compare.py`) | the app |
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
