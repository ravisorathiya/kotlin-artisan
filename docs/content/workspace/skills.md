# Agent skills

::: tip The code is for you, the skills are for your agent
Both come from the same artisan, so they never disagree. Update artisan, and the next generator or `install:skills` teaches
your agent the new way too.
:::

## How the dots connect

<div class="walk ctl" role="group" aria-label="How a skill connects artisan, your project and your agent, in five steps">
<input type="radio" name="walk" id="walk-1" checked aria-label="Step 1: Run a generator"><input type="radio" name="walk" id="walk-2" aria-label="Step 2: A skill is written"><input type="radio" name="walk" id="walk-3" aria-label="Step 3: Every agent gets it"><input type="radio" name="walk" id="walk-4" aria-label="Step 4: Your agent uses it"><input type="radio" name="walk" id="walk-5" aria-label="Step 5: Update, it learns">
<div class="ctl-tabs walk-tabs">
<label for="walk-1"><b>1</b><span><strong>Run a generator</strong><small>make:ads</small></span></label>
<label for="walk-2"><b>2</b><span><strong>A skill is written</strong><small>SKILL.md</small></span></label>
<label for="walk-3"><b>3</b><span><strong>Every agent gets it</strong><small>three folders</small></span></label>
<label for="walk-4"><b>4</b><span><strong>Your agent uses it</strong><small>plain words in</small></span></label>
<label for="walk-5"><b>5</b><span><strong>Update, it learns</strong><small>self:update</small></span></label>
</div>
<div class="ctl-win">
<div class="gh-head"><svg viewBox="0 0 16 16" width="16" height="16" aria-hidden="true"><path d="M2 1.75C2 .784 2.784 0 3.75 0h6.586c.464 0 .909.184 1.237.513l2.914 2.914c.329.328.513.773.513 1.237v9.586A1.75 1.75 0 0 1 13.25 16h-9.5A1.75 1.75 0 0 1 2 14.25Zm1.75-.25a.25.25 0 0 0-.25.25v12.5c0 .138.112.25.25.25h9.5a.25.25 0 0 0 .25-.25V6h-2.75A1.75 1.75 0 0 1 9 4.25V1.5Zm6.75.062V4.25c0 .138.112.25.25.25h2.688l-.011-.013-2.914-2.914-.013-.011Z"/></svg><span class="gh-name"><span class="w1">Terminal</span><span class="w2">.claude/skills/artisan-wire-ad/SKILL.md</span><span class="w3">your project</span><span class="w4">your agent</span><span class="w5">Terminal</span></span><span class="gh-meta"><span class="w1">step 1 of 5</span><span class="w2">step 2 of 5</span><span class="w3">step 3 of 5</span><span class="w4">step 4 of 5</span><span class="w5">step 5 of 5</span></span></div>
<pre class="ctl-pane w1"><code><span class="ln"><span class="k">$</span> artisan make:ads</span>
<span class="ln"><span class="c">  :core:integration:ads  the module, wired in</span></span>
<span class="ln"><span class="c">  AdPlacements.kt        your placements, one line each</span></span>
<span class="ln add">  Agent skills: <span class="n">4</span> file(s) added or refreshed</span></code></pre>
<pre class="ctl-pane w2"><code><span class="ln"><span class="c">---</span></span>
<span class="ln"><span class="t">name</span>: artisan-wire-ad</span>
<span class="ln"><span class="t">description</span>: Use to place an ad in a screen, step by step:</span>
<span class="ln">  the keys, the AdPlacements line, the layout slot, the call.</span>
<span class="ln"><span class="c">---</span></span>
<span class="ln"><span class="f"># Skill: Wire ad X into screen Y</span></span>
<span class="ln"></span>
<span class="ln">Use this when the developer says "wire &lt;ad&gt; in &lt;screen&gt;"</span>
<span class="ln">(or "add a banner to the detail screen", "native in the exit sheet", ...).</span>
<span class="ln"></span>
<span class="ln"><span class="f">## 0. Read the request</span></span>
<span class="ln"><span class="c">... the ad, the screen, where and when; then each step,</span></span>
<span class="ln"><span class="c">    with its file and the exact line.</span></span></code></pre>
<pre class="ctl-pane w3"><code><span class="ln add"><span class="f">.claude/skills/artisan-wire-ad/SKILL.md</span>  <span class="c">Claude Code</span></span>
<span class="ln add"><span class="f">.agents/skills/artisan-wire-ad/SKILL.md</span>  <span class="c">Codex, others</span></span>
<span class="ln add"><span class="f">AGENTS.md</span>                                <span class="c">+ the list of skills</span></span>
<span class="ln add"><span class="f">.cursor/rules/artisan-wire-ad.mdc</span>        <span class="c">Cursor</span></span>
<span class="ln"></span>
<span class="ln"><span class="c">One skill, three places: each agent reads the folder it knows.</span></span></code></pre>
<pre class="ctl-pane w4"><code><span class="ln"><span class="k">you</span>    add a native ad to the editor screen</span>
<span class="ln"><span class="t">agent</span>  Using skill <span class="f">artisan-wire-ad</span>.</span>
<span class="ln add"><span class="t">agent</span>  AdsConstant.kt   var editorNativeAd by remoteAdUnit(…)</span>
<span class="ln add"><span class="t">agent</span>  AdPlacements.kt  val editor = Placement.native(…)</span>
<span class="ln add"><span class="t">agent</span>  activity_editor  the ad slot, at the bottom</span>
<span class="ln add"><span class="t">agent</span>  EditorActivity   the call, one line</span>
<span class="ln add"><span class="t">agent</span>  event.md         editor_native_* events</span></code></pre>
<pre class="ctl-pane w5"><code><span class="ln"><span class="k">$</span> artisan self:update</span>
<span class="ln"><span class="k">$</span> artisan install:skills</span>
<span class="ln add">  artisan-wire-ad/SKILL.md: <span class="n">updated</span> <span class="c">(unchanged by you)</span></span>
<span class="ln del">  artisan-network.mdc: <span class="t">you edited it: a .new is next to it</span></span>
<span class="ln del">    <span class="c">merge, then delete the .new</span></span>
<span class="ln"><span class="c">  Re-run after artisan updates; files you edited are kept.</span></span></code></pre>
<div class="ctl-foot">
<span class="ctl-say w1">A generator writes the code, and the skill that explains it. Nothing to install by hand.</span>
<span class="ctl-say w2">A skill is a plain Markdown how-to: when to use it, then the exact steps, file by file.</span>
<span class="ctl-say w3">Every agent you use gets the same skill, in the folder it reads.</span>
<span class="ctl-say w4">Ask in plain words. The agent picks the skill and follows artisan's conventions, step by step.</span>
<span class="ctl-say w5">Update artisan and the skills come with it. One you changed is kept: the new text arrives as a .new.</span>
<span class="walk-progress" aria-hidden="true"><i></i></span>
</div>
</div>
</div>
<p class="cap" style="text-align:center">Click a step, or watch it play. Step 5 loops back to 4: every update teaches your agent the new rule.</p>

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
