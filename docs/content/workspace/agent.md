# You and Your Agent

::: picture
You play a game on your phone. You know where to go, one thumb walks, the other one aims. Each does what the other two can't. Alone, none of them gets far.
Together, you win.
:::

You're the player. In one hand you have **artisan**, in the other **your agent**. You use each one directly, and the three of you build one app: yours.

<figure class="hands">
<svg viewBox="0 0 640 350" role="img" aria-label="A developer holds artisan in one hand and an AI agent in the other. artisan puts a screen in the phone above, the agent adds stars to it. The idea is the developer's. A line joins artisan and the agent too: the three complete each other.">
<path class="th-floor" d="M0 318H640V350H0z"/>
<g class="th-phone"><rect x="280" y="10" width="80" height="122" rx="13"/>
<rect class="th-title" x="290" y="21" width="42" height="9" rx="4.5"/>
<g class="th-base"><rect class="tile" x="290" y="38" width="28" height="38" rx="5"/><rect class="tile b" x="322" y="38" width="28" height="38" rx="5"/><rect class="tile b" x="290" y="81" width="28" height="38" rx="5"/><rect class="tile" x="322" y="81" width="28" height="38" rx="5"/></g>
<g class="th-stars"><path id="th-star" d="M304 47l3.300 6.900 7.500 1-5.500 5.200 1.400 7.500-6.700-3.700-6.700 3.700 1.400-7.500-5.500-5.200 7.500-1z"/><use href="#th-star" x="32" y="43"/></g></g>
<path class="th-join" d="M198 246Q210 296 320 296T442 244"/>
<path class="dd-leg" d="M308 272V316M332 272V316"/>
<path class="dd-arm" d="M302 222L238 206"/><path class="dd-arm" d="M338 222L402 206"/>
<rect class="dd-shirt" x="294" y="210" width="52" height="68" rx="15"/><text class="th-you" x="320" y="250">you</text>
<circle class="dd-skin" cx="320" cy="184" r="22"/><path class="dd-hair" d="M297 184a23 23 0 0 1 46 0c-8-9-31-12-46 0z"/><circle class="dd-eye" cx="312" cy="187" r="2.500"/><circle class="dd-eye" cx="328" cy="187" r="2.500"/><path class="th-smile" d="M313 195q7 6 14 0"/>
<g class="th-hold"><rect class="th-tile" x="160" y="164" width="76" height="76" rx="17"/><path class="th-sign" d="M181 188l14 14-14 14M202 218h16"/></g>
<g class="th-hold two"><path class="th-antenna" d="M442 172V156"/><circle class="th-dot" cx="442" cy="152" r="6"/><rect class="th-head" x="402" y="170" width="80" height="66" rx="20"/><rect class="th-face" x="412" y="182" width="60" height="40" rx="13"/><g class="th-eyes"><rect x="426" y="193" width="9" height="16" rx="4.500"/><rect x="449" y="193" width="9" height="16" rx="4.500"/></g></g>
<g class="th-idea"><circle cx="320" cy="146" r="9"/><path d="M316 158h8"/></g>
<g class="th-card one"><rect x="68" y="92" width="136" height="38" rx="9"/><text x="136" y="117">make:feature</text></g>
<g class="th-card two"><rect x="436" y="92" width="136" height="38" rx="9"/><text x="504" y="117">★ favourites</text></g>
<text class="th-name" x="112" y="198">artisan</text><text class="th-sub" x="104" y="222">what repeats</text>
<text class="th-name" x="542" y="198">your agent</text><text class="th-sub" x="548" y="222">what's new</text>
</svg>
</figure>

**The three complete each other.** You know what the app should be. artisan knows how it's built, the same way every time. Your agent writes what nobody has written
before. And those two know each other: artisan writes the prompt your agent reads, and your agent runs the commands artisan has.

**So you never explain your architecture to an agent.** What repeats and what gives the app its structure is there already, made by a command. Your agent finds the
screen, the ViewModel and the route where they always are, and you only say what's new.

## The base and the toppings

So which hand for which job? Some of the work is the same in every app:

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

Let's be honest: an agent could build everything artisan gives you. The modules, the ads, Firebase, eleven languages, all of it.

But somebody has to teach it the architecture first. Where does a screen live? Who may talk to the database? What happens when the phone turns? To explain that well, you
need to have built a few apps, and lived with the mistakes. Not everyone has, and nobody should have to before their first good app. **artisan fills that gap:** the
architecture is there from the first command.

And if you do know it, there's still the boilerplate: five classes, a layout, a test and a route for every screen. It's the same each time, and the agent writes it from zero
each time. It costs you time and tokens, and it comes out a little different. That's asking the cook to invent dough.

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
