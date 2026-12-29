# You and Your Agent

::: tip Artisan makes the base. Your agent adds the toppings.
The work that repeats in every app is a command. What makes it *your* app goes to your AI agent.
:::

::: picture
You order a pizza in the app. The base is the same every time, and nobody invents new dough for you. You only pick the toppings. The order
slip tells the kitchen, the recipe says how, and you look in the box before you eat.
:::

The base is a **command**. The order slip is the **prompt**, the recipe is a **skill**, and the look in the box is the **check**. Your agent is the cook who does the
toppings.

## The problem

An agent can do the heavy lifting too: write the ads module, wire Firebase, copy every text into eleven languages. But you've done that work in every app, and the
agent starts from zero each time. It costs you time and tokens, and it comes out a little different in each app. That's asking the cook to invent dough.

Then there's the part you do want from it. You type "add a favourite button to the gallery". The agent doesn't know your app yet, so it searches: which file is the gallery, how are
screens built here, where does saved data go? It reads twenty files to change two. What it can't find, it guesses.

So artisan does the first part with a command, and makes the second part easy: it reads your code and tells your agent what it needs to know.

## The command to remember

The base is there. Write the order slip: name the screen, then say what you want:

```live
prompt gallery "add a favourite button"
```

The files, the skills for this job and the checks at the end are filled in for you. It's on your clipboard: paste it in Claude Code, Codex,
Cursor or any other agent.

## How it connects

Four things, and each one hands over to the next:

<div class="sw-box sw-life ag-loop">
<svg viewBox="80 30 480 340" role="img" aria-label="A loop of four steps. A command builds the screen, a prompt hands it to your agent, a skill tells the agent how this app does it, a check proves it. When the check finds something, a prompt hands that over too.">
<defs><marker id="ag-ah" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0 L10 5 L0 10 z"/></marker></defs>
<path class="arc a-slate" d="M405 72 A150 135 0 0 1 468 160" marker-end="url(#ag-ah)"/>
<path class="arc a-slate" d="M468 240 A150 135 0 0 1 405 328" marker-end="url(#ag-ah)"/>
<path class="arc a-slate" d="M235 328 A150 135 0 0 1 172 240" marker-end="url(#ag-ah)"/>
<path class="arc a-slate" d="M172 160 A150 135 0 0 1 235 72" marker-end="url(#ag-ah)"/>
<path class="arc a-violet" d="M250 200 L384 200" marker-end="url(#ag-ah)"/>
<g class="node"><rect x="240" y="40" width="160" height="58" rx="10"/><text class="name" x="320" y="65" text-anchor="middle">make:feature</text><text class="role" x="320" y="84" text-anchor="middle">a command builds it</text></g>
<g class="node"><rect x="392" y="171" width="160" height="58" rx="10"/><text class="name" x="472" y="196" text-anchor="middle">artisan prompt</text><text class="role" x="472" y="215" text-anchor="middle">a prompt hands it over</text></g>
<g class="node n-vm"><rect x="240" y="302" width="160" height="58" rx="10"/><text class="name" x="320" y="327" text-anchor="middle">your agent</text><text class="role" x="320" y="346" text-anchor="middle">a skill shows it how</text></g>
<g class="node"><rect x="88" y="171" width="160" height="58" rx="10"/><text class="name" x="168" y="196" text-anchor="middle">check:health</text><text class="role" x="168" y="215" text-anchor="middle">a check proves it</text></g>
<text class="note" x="320" y="190" text-anchor="middle">not right yet?</text>
</svg>
<p class="sw-cap">Three of the four are artisan, the same every time. The red one is your agent: the toppings.</p>
</div>

You don't have to remember the order. Each piece names the next one: a generator ends with the prompt to go on, a check that finds something
ends with the prompt that fixes it, and every skill ends with the check that proves its work.

## One evening in PhotoCraft

The gallery shows photos. Tonight it gets favourites:

```story in order
You make a place for the data | A table is a setup, so a command writes it. | artisan make:database --tables favourite
You hand over the rest | The screen, in your own words. | artisan prompt gallery "add a star, keep the favourites"
Your agent builds it | It opens the right files first, and follows the database skill. |
A check looks around | Two new events have no row yet. It tells you what to run. | artisan check:events
You hand that over too | The rows are written in the prompt already. | artisan prompt events
You try it | The part no command and no agent does for you. | artisan app:install
```

## Who does what

| | artisan | Your agent |
|---|---|---|
| Its part | The base: setup, wiring, names, languages, checks | The toppings: logic, design, words |
| Run it twice | The same result | A new idea each time |
| It costs | Nothing | Tokens |
| When it doesn't know | It asks you, or stops | It asks you, when the prompt says so |

artisan doesn't compete with your agent. It knows what an agent does better, and leaves that part open on purpose. Each works without the other; together, neither does
the other's job.

## What it never does

- **Make up a value.** What only you know, like an ad unit id, says `<ASK>` in the prompt: the agent asks you.
- **Show a secret.** A password says `<HIDDEN>`.
- **Change your code, or send it anywhere.** `artisan prompt` writes text to your clipboard. You decide who gets it.

## From here

- Every form of the command: [`prompt`](#/commands/tools#prompt).
- The how-tos your agent reads, and where they live: [Agent Skills](#/workspace/skills).
- The same prompts with a button: [See Your Whole App](#/recipes/dashboard).
- What your agent should still know next week: [AI Agent Workspace](#/workspace/ai).
