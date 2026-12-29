# The Steering Wheel

::: tip artisan doesn't drive. It steers.
You, your team or your AI agent write the code. artisan keeps it on one road, so every app comes out the same way.
:::

Three developers build three screens, and you get three ways to load data. Add an AI agent, and there's a fourth by lunch. All of
them work. None of them look alike, and next month somebody has to change all four.

## The car and the wheel

Think of your favourite car. The engine gives it power, the driver decides where to go, and the steering wheel keeps it
in the lane. artisan is that wheel for an Android project.

| In the car | In artisan |
|---|---|
| The engine | Kotlin, Gradle and the Android SDK |
| The driver | You, a teammate, or an agent (Claude Code, Codex, Cursor) |
| The steering wheel | The generators (`make:*`): the shape and the place of every file |
| The lane markings | The [conventions](#/architecture/conventions): five files per screen, `logDebug`, `?attr/app*` colours |
| The address you type in | [`artisan prompt`](#/workspace/agent): where to go, said once, with the street and the number |
| The GPS voice | The [agent skills](#/workspace/skills): the next turn, in plain words |
| The dashboard | [`app:dashboard`](#/recipes/dashboard): the whole app on one page, and a light for each thing to fix |

## One way, every day

Every app needs the same jobs done. Done by hand, each one comes out a little different in every app. Done by artisan,
it comes out the same every time.

<div class="sw-box">
<div class="sw-jobs">
<span class="h0"></span><span class="h sw-no">✕ Your own way</span><span class="h sw-yes">✓ artisan</span>
<span class="sw-job">A screen</span><span class="sw-shapes no"><i class="sh-c" style="--k:0"></i><i class="sh-t" style="--k:2"></i><i class="sh-d" style="--k:1"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:1"></i><i style="--k:1"></i><i style="--k:1"></i><small>make:screen</small></span>
<span class="sw-job">Firebase events</span><span class="sw-shapes no"><i class="sh-h" style="--k:3"></i><i class="sh-c" style="--k:1"></i><i class="sh-s" style="--k:4"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:2"></i><i style="--k:2"></i><i style="--k:2"></i><small>make:firebase</small></span>
<span class="sw-job">Ads</span><span class="sw-shapes no"><i class="sh-t" style="--k:2"></i><i class="sh-r" style="--k:5"></i><i class="sh-h" style="--k:3"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:3"></i><i style="--k:3"></i><i style="--k:3"></i><small>make:ads</small></span>
<span class="sw-job">Network calls</span><span class="sw-shapes no"><i class="sh-s" style="--k:6"></i><i class="sh-d" style="--k:4"></i><i class="sh-c" style="--k:5"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:4"></i><i style="--k:4"></i><i style="--k:4"></i><small>make:network</small></span>
<span class="sw-job">12 languages</span><span class="sw-shapes no"><i class="sh-r" style="--k:7"></i><i class="sh-t" style="--k:5"></i><i class="sh-s" style="--k:6"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:5"></i><i style="--k:5"></i><i style="--k:5"></i><small>make:lang</small></span>
<span class="sw-job">A signed release</span><span class="sw-shapes no"><i class="sh-d" style="--k:6"></i><i class="sh-h" style="--k:8"></i><i class="sh-r" style="--k:7"></i><small>3 ways</small></span><span class="sw-shapes yes"><i style="--k:6"></i><i style="--k:6"></i><i style="--k:6"></i><small>make:aab</small></span>
<span class="sw-jobs-foot"><span class="h0"></span><span>app 1 · app 2 · app 3</span><span>app 1 · app 2 · app 3</span></span>
</div>
<p class="sw-cap">Each shape is how one app does the job. Left: a new shape every time, to learn, review and fix. Right: one shape, everywhere.</p>
</div>

A home-made framework in every head is not a feature for the user. It is work for the team: three ways to load data,
three network styles, `Log.d` in release, hard-coded colours, event names nobody trusts.

## One screen, one loop

`artisan make:screen editor` writes five files, and every screen of every app runs the same loop:

<div class="sw-box sw-life">
<svg viewBox="0 0 640 430" role="img" aria-label="The screen loop: the user taps, EditorActivity sends an EditorAction to EditorViewModel, the ViewModel runs the logic and makes a new EditorState, the Activity draws it. One-time things go back as an EditorEvent.">
<defs>
<marker id="sw-ah-amber" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 L10 5 L0 10 z" fill="#f59e0b"/></marker>
<marker id="sw-ah-green" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 L10 5 L0 10 z" fill="#10b981"/></marker>
<marker id="sw-ah-violet" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 L10 5 L0 10 z" fill="#8b5cf6"/></marker>
<marker id="sw-ah-slate" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 L10 5 L0 10 z" fill="#94a3b8"/></marker>
</defs>
<circle class="ring" cx="300" cy="215" r="140"/>
<path class="arc a-amber" d="M173.1 155.8 A140 140 0 0 1 230 93.8" marker-end="url(#sw-ah-amber)"/>
<path class="arc a-amber" d="M370 93.8 A140 140 0 0 1 426.9 155.8" marker-end="url(#sw-ah-amber)"/>
<path class="arc a-green" d="M426.9 274.2 A140 140 0 0 1 370 336.2" marker-end="url(#sw-ah-green)"/>
<path class="arc a-green" d="M230 336.2 A140 140 0 0 1 173.1 274.2" marker-end="url(#sw-ah-green)"/>
<path class="arc a-violet" d="M372 215 L230 215" marker-end="url(#sw-ah-violet)"/>
<circle class="mover" r="7"><animateMotion dur="6s" repeatCount="indefinite" path="M160 215 A140 140 0 0 1 440 215 A140 140 0 0 1 160 215"/></circle>
<text class="step t-amber" x="168" y="100" text-anchor="end">① a tap sends an Action</text>
<text class="step t-amber" x="432" y="100" text-anchor="start">② onAction(): the logic</text>
<text class="step t-green" x="432" y="338" text-anchor="start">③ a new State</text>
<text class="step t-green" x="168" y="338" text-anchor="end">④ the screen draws it</text>
<text class="step t-violet" x="300" y="206" text-anchor="middle">⑤ Event, once</text>
<text class="note" x="300" y="233" text-anchor="middle">a toast, open a screen</text>
<g class="node n-act"><rect x="95" y="186" width="130" height="58" rx="12"/><text class="role" x="160" y="208" text-anchor="middle">📱 shows</text><text class="name" x="160" y="230" text-anchor="middle">EditorActivity</text></g>
<g class="node n-action"><rect x="235" y="46" width="130" height="58" rx="12"/><text class="role" x="300" y="68" text-anchor="middle">👆 asks</text><text class="name" x="300" y="90" text-anchor="middle">EditorAction</text></g>
<g class="node n-vm"><rect x="375" y="186" width="130" height="58" rx="12"/><text class="role" x="440" y="208" text-anchor="middle">🧠 thinks</text><text class="name" x="440" y="230" text-anchor="middle">EditorViewModel</text></g>
<g class="node n-state"><rect x="235" y="326" width="130" height="58" rx="12"/><text class="role" x="300" y="348" text-anchor="middle">📦 holds</text><text class="name" x="300" y="370" text-anchor="middle">EditorState</text></g>
<g class="node n-event"><rect x="235" y="250" width="130" height="34" rx="10"/><text class="name" x="300" y="272" text-anchor="middle">EditorEvent</text></g>
<circle class="user" cx="40" cy="215" r="24"/><text x="40" y="223" text-anchor="middle" font-size="22">🧑</text>
<path class="arc a-slate" d="M66 215 L92 215" marker-end="url(#sw-ah-slate)"/>
<text class="note" x="40" y="258" text-anchor="middle">the user</text>
<path class="arc a-slate" d="M612 215 L510 215" marker-end="url(#sw-ah-slate)"/>
<text class="note" x="561" y="203" text-anchor="middle">screen opens</text>
<text class="note mono" x="561" y="236" text-anchor="middle">onStart()</text>
</svg>
<ol class="sw-steps">
<li class="t-amber"><b>Tap.</b> The user taps Save. <code>EditorActivity</code> sends <code>EditorAction.Save</code>. It changes nothing itself.</li>
<li class="t-amber"><b>Think.</b> <code>EditorViewModel</code> runs the logic in <code>onAction()</code>. When the screen opens, <code>onStart()</code> loads the data the same way.</li>
<li class="t-green"><b>Hold.</b> The result goes into a new <code>EditorState</code>, a data class. It survives rotation.</li>
<li class="t-green"><b>Draw.</b> <code>EditorActivity</code> draws the state, every time it changes.</li>
<li class="t-violet"><b>Once.</b> A toast or a new screen goes out as an <code>EditorEvent</code>: it fires once, not again on rotation.</li>
</ol>
<p class="sw-cap">A bug on screen? Look at the State. A tap does the wrong thing? Look at onAction(). The same answer in every screen, whoever wrote it.</p>
</div>

## Why it pays off

- **Easy to read.** Same five files, same names (`editor_title`, `editor_save_click`, `Routes.EDITOR`). You know where
  the logic is before you open a file.
- **Easy to maintain.** One way to do a thing is one place to fix it. A new rule reaches every app with an update.
- **Easy for a team.** A new developer adds a screen on day one. Reviews look at logic, not style.
- **Easy for agents.** With the [skills](#/workspace/skills), an agent writes the way your team does, not a sixth style.

<div class="sw-team">
<div class="sw-side no">
<p class="sw-title sw-no">✕ A home-made framework</p>
<span class="sw-file">HomeHelperManager.kt</span>
<p class="sw-down">↓ who can change it</p>
<span class="sw-people"><span class="sw-person on"><i>🧑‍💻</i>its author<em>✓</em></span><span class="sw-person"><i>🧑</i>new dev<em>?</em></span><span class="sw-person"><i>🧑</i>teammate<em>?</em></span><span class="sw-person"><i>🤖</i>agent<em>?</em></span></span>
<p class="sw-cap">Only the person who invented it. When they leave, so does the know-how.</p>
</div>
<div class="sw-side yes">
<p class="sw-title sw-yes">✓ The artisan shape</p>
<span class="sw-file">EditorViewModel.kt</span>
<p class="sw-down">↓ who can change it</p>
<span class="sw-people"><span class="sw-person on"><i>🧑‍💻</i>its author<em>✓</em></span><span class="sw-person on"><i>🧑</i>new dev<em>✓</em></span><span class="sw-person on"><i>🧑</i>teammate<em>✓</em></span><span class="sw-person on"><i>🤖</i>agent<em>✓</em></span></span>
<p class="sw-cap">Anyone who has seen one artisan screen. The know-how is in the shape.</p>
</div>
</div>

## A better idea? Once, for everyone

Make it the convention: change the skill for your team, or send artisan a pull request
([Build with us](#/architecture/philosophy)). A better idea used in one file is just one more style to learn.

The team rule, in five lines:

1. Follow the shape the generator wrote.
2. Name things by the pattern: `<screen>_<what>`, `<screen>_<thing>_<action>`.
3. No new pattern in one place: change the convention for everyone, or don't.
4. Let the checks decide: `check:strings`, `check:events`, `doctor`.
5. artisan first: look for a command (`artisan find <words>`) before you write a setup by hand.

## You still drive

The wheel guides; it doesn't lock. Do nothing and the default works. Change one line of `screenConfig` or
`viewModelConfig`. Or remove the `artisan:managed` marker and the file is yours. More in
[Three steps of control](#/architecture/philosophy).

## From here

What do these rules cost, and when do they pay back? [Why the Artisan Way](#/guide/artisan-way) follows one app for a year.

## Takeaways

- artisan sets the direction; you or your agent drive.
- The same job gives the same code, whoever writes it.
- Every screen is one loop: Action in, State out, Event once.
- A new style every day is a cost the whole team pays.
