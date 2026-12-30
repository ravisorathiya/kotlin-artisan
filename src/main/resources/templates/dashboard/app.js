/* The dashboard: what data.js holds, page by page. ui.js has the pieces, graph.js the drawing maths, prompt.js the text for an agent. */
(function () {
  const wait = document.getElementById('wait');
  if (!window.Vue) { wait.textContent = 'This page needs the internet once, for Vue and Tailwind from cdn.jsdelivr.net. Your app data stays on this computer. Connect and reload.'; return; }
  if (!window.ARTISAN) { wait.textContent = 'No data yet. Run: artisan app:dashboard'; return; }
  const { createApp, ref, reactive, shallowRef, computed, watch, nextTick, onMounted } = Vue;
  const { num, base, kindOf, copyText, LEVELS, issueCmd, parts } = UI;
  const many = (n, one, more) => num(n) + ' ' + (n === 1 ? one : more || one + 's');
  const store = { get(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }, set(k, v) { try { localStorage.setItem(k, v); } catch (e) {} } };

  const col = (k, label, more) => Object.assign({ k, label }, more);
  const mono = { mono: true }, right = { num: true };
  const cols = {
    screens: [col('name', 'Screen', mono), col('module', 'Module', mono), col('route', 'Route', mono), col('viewModel', 'ViewModel', mono), col('opens', 'Opens'), col('ads', 'Ads', mono), col('events', 'Events', right), col('lines', 'Lines', right)],
    routes: [col('route', 'Route', mono), col('value', 'Value', mono), col('activity', 'Opens'), col('module', 'Module', mono), col('needs', 'Needs', mono), col('onlyWhen', 'Only when', mono), col('guards', 'Behind', mono)],
    modules: [col('name', 'Module', mono), col('uses', 'Uses', { mono: true, wide: true }), col('usedBy', 'Used by', { mono: true, wide: true }), col('files', 'Files', right), col('lines', 'Lines', right)],
    bindings: [col('type', 'Type', mono), col('make', 'Made by', mono), col('once', 'When'), col('provider', 'Provider'), col('file', 'Where')],
    placements: [col('name', 'Placement', mono), col('format', 'Format'), col('size', 'Size', mono), col('unit', 'Ad unit key', mono), col('switch', 'Switch key', mono), col('usedBy', 'Shown in'), col('file', 'Where')],
    keys: [col('key', 'Key', mono), col('type', 'Type'), col('default', 'Default', mono), col('test', 'Test', mono), col('live', 'Live', mono)],
    flags: [col('name', 'Flag', mono), col('key', 'Remote Config key', mono), col('default', 'Default')],
    events: [col('name', 'Event', mono), col('screen', 'Screen'), col('whenText', 'When', { wide: true }), col('state', 'Matches')],
    pipes: [col('name', 'Pipe', mono), col('runs', 'Runs', mono), col('settings', 'Setting', mono), col('usedBy', 'Set by')],
    tests: [col('outcome', 'Result'), col('name', 'Test', { wide: true }), col('part', 'Part'), col('row', 'Layer'), col('cls', 'Class', mono), col('seconds', 'Seconds', right)],
    todos: [col('kind', 'Kind'), col('text', 'Comment', { wide: true }), col('file', 'Where')],
  };
  const LAYERS = [['app', 'App', 62], ['feature', 'Features', 52], ['domain', 'Domain and data', 43], ['core/platform', 'Platform', 34], ['core/integration', 'Integration', 25], ['core/foundation', 'Foundation', 16], ['', 'Config and the rest', 7]];
  const layerOf = m => LAYERS.find(l => l[0] && (m.layer === l[0] || m.layer.startsWith(l[0] + '/'))) || (m.layer === 'data' ? LAYERS[2] : LAYERS[6]);
  const RUNS = ['beforeCreate', 'onCreate', 'onContent', 'onStart', 'onResume', 'onPause', 'onStop', 'onDestroy'];
  const LIFE = { beforeCreate: 'Before the screen exists', onCreate: 'The screen is made', onContent: 'Its layout is in', onResume: 'It is in front', onPause: 'It goes back' };
  const PAGES_WITH_TABLE = ['tests', 'screens', 'routes', 'modules', 'ads', 'events', 'pipeline'];
  // the words and signs artisan test prints
  const RESULT = { FAILED: ['✕', 'failed', 'text-bad'], PASSED: ['✓', 'passed', 'text-good'], TODO: ['-', 'to write', 'text-warn'], NOT_RUN: ['·', 'not run yet', 'text-dim'] };

  const app = createApp({
    template: '#t-app',
    setup() {
      const src = shallowRef(window.ARTISAN), d = computed(() => src.value.data), made = computed(() => src.value.made);
      const page = ref('overview'), f = ref(''), chips = ref([]), open = ref(null), lang = ref(null), group = ref(null);
      const note = ref(''), dark = ref(document.documentElement.classList.contains('dark')), present = ref(false), menu = ref(''), views = reactive({});
      const said = ref('');

      /* ---------- names and shortcuts ---------- */
      const short = n => n.replace(/(Activity|Screen)$/, '') || n;
      const mod = n => { const p = n.split(':').filter(Boolean); return p[p.length - 1] || n; };
      const feature = n => n.split(':').filter(Boolean).slice(0, -1).join('/') || 'module';
      const count = a => (a || []).length;
      const by = computed(() => ({
        screen: Object.fromEntries(d.value.screens.map(s => [s.name, s])), module: Object.fromEntries(d.value.modules.map(m => [m.name, m])),
        placement: Object.fromEntries((d.value.placements || []).map(p => [p.name, p])), route: Object.fromEntries((d.value.routes || []).filter(r => r.activity).map(r => [r.activity, r])),
      }));
      const source = part => (d.value.sources || []).find(s => s.part === part) || { command: '', what: '' };

      const langs = computed(() => [...new Set(d.value.languages.flatMap(m => Object.keys(m.per)))].sort());
      const switches = computed(() => d.value.config.flatMap(c => c.switches.map(s => ({ ...s, file: c.file }))));
      const toSet = computed(() => switches.value.filter(s => s.note.startsWith('release:')));
      const odd = computed(() => d.value.events.filter(e => e.problem || !e.inDoc || !e.inCode));
      const missing = computed(() => d.value.languages.reduce((s, m) => s + Object.values(m.per).reduce((t, x) => t + x.missing.length, 0), 0) + d.value.waiting.reduce((s, w) => s + w.keys.length, 0));
      const lines = computed(() => d.value.modules.reduce((s, m) => s + m.lines, 0));
      const opener = computed(() => { const o = {}; d.value.screens.forEach(s => s.opens.forEach(x => { if (x !== s.name) (o[x] = o[x] || []).push(s.name); })); return o; });
      const tests = computed(() => d.value.tests || []), run = computed(() => d.value.testRun || { errors: [], stopped: [], none: [], prompts: {} });
      const tally = list => Object.fromEntries(Object.keys(RESULT).map(k => [k, list.filter(t => t.outcome === k).length]));
      const totals = computed(() => tally(tests.value)), broken = computed(() => totals.value.FAILED + run.value.errors.length + (run.value.errors.length ? 0 : run.value.stopped.length));
      const emptyIds = computed(() => (d.value.keys || []).filter(k => k.type === 'ad unit' && k.live === ''));
      const hidden = computed(() => (d.value.placements || []).filter(p => !p.usedBy.length));

      /* ---------- the pages: only the ones this app has something for ---------- */
      const sections = computed(() => {
        const x = d.value;
        const fix = x.health.filter(h => h.level === 'FIX').length;
        return [
          { id: 'overview', name: 'Overview', c: 'blue', on: true },
          { id: 'health', name: 'Health', c: fix ? 'bad' : 'good', n: count(x.health), about: 'Everything to fix, the worst first.', part: ['health'], on: true,
            facts: LEVELS.map(l => [x.health.filter(h => h.level === l.id).length, l.name.toLowerCase()]) },
          { id: 'tests', name: 'Tests', c: broken.value ? 'bad' : totals.value.PASSED ? 'good' : 'grey', n: count(x.tests), about: run.value.time ? 'Every test by name. Last run: ' + run.value.time + '.' : 'Every test by name. They haven\'t run here yet.', part: ['tests'], on: count(x.tests),
            facts: Object.keys(RESULT).filter(k => totals.value[k] || k === 'PASSED').map(k => [totals.value[k], RESULT[k][1]]) },
          { id: 'screens', name: 'Screens', c: 'blue', n: count(x.screens), about: 'Every Activity, and what it is made of.', part: ['screens'], on: count(x.screens),
            facts: [[count(x.screens), 'screens'], [x.screens.filter(s => s.ads.length).length, 'with ads'], [x.screens.reduce((s, y) => s + y.lines, 0), 'lines']] },
          { id: 'routes', name: 'Routes', c: 'blue', n: count(x.routes), about: 'What it takes to open a screen from anywhere.', part: ['routes'], on: count(x.routes),
            facts: [[count(x.routes), 'routes'], [(x.routes || []).filter(r => r.guards.length).length, 'behind a guard']] },
          { id: 'modules', name: 'Modules', c: 'violet', n: count(x.modules), about: 'Who uses whom, and how big each one is.', part: ['modules'], on: count(x.modules),
            facts: [[count(x.modules), 'modules'], [x.modules.reduce((s, m) => s + m.uses.length, 0), 'links'], [lines.value, 'lines of Kotlin']] },
          { id: 'data', name: 'Data', c: 'aqua', n: count(x.bindings), about: 'What the container hands out, and who makes it.', part: ['bindings'], on: count(x.bindings),
            facts: [[count(x.bindings), 'bindings'], [new Set((x.bindings || []).map(b => b.provider)).size, 'providers']] },
          { id: 'ads', name: 'Ads and Remote Config', c: 'orange', n: count(x.placements) + count(x.keys), about: 'Where ads show, and the values you change without a release.', part: [], on: count(x.placements) + count(x.keys),
            facts: [[count(x.placements), 'placements'], [count(x.keys), 'remote keys'], [emptyIds.value.length, 'with no live id']] },
          { id: 'config', name: 'Config and flags', c: 'yellow', n: switches.value.length + count(x.flags), about: 'Every switch, and what a release still needs.', part: ['config'], on: switches.value.length + count(x.flags),
            facts: [[switches.value.length, 'switches'], [toSet.value.length, 'to set for a release'], [count(x.flags), 'flags']] },
          { id: 'events', name: 'Events', c: 'magenta', n: count(x.events), about: 'The analytics events in the code and in event.md.', part: ['events'], on: count(x.events),
            facts: [[count(x.events), 'events'], [x.events.length - odd.value.length, 'match'], [odd.value.length, 'need a look']] },
          { id: 'languages', name: 'Languages', c: 'green', n: langs.value.length, about: 'What is translated, module by module.', part: ['languages'], on: langs.value.length,
            facts: [[langs.value.length, 'languages'], [x.languages.reduce((s, m) => s + m.keys, 0), 'texts'], [missing.value, 'missing']] },
          { id: 'pipeline', name: 'Pipeline', c: 'grey', n: count(x.pipes), about: 'What runs on every screen, and who changes it.', part: ['pipeline'], on: count(x.pipes),
            facts: [[count(x.pipes), 'pipes'], [x.pipes.filter(p => p.usedBy.length).length, 'set by a screen']] },
          { id: 'work', name: 'Work', c: 'grey', n: count(x.plans) + count(x.openItems) + count(x.todos), about: 'Plans, open items and notes in the code.', part: [], on: count(x.plans) + count(x.openItems) + count(x.todos),
            facts: [[count(x.plans), 'plans'], [count(x.openItems), 'open items'], [count(x.todos), 'comments']] },
          { id: 'commands', name: 'Commands', c: 'grey', about: 'The command behind each part of this page.', part: [], on: true, facts: [] },
        ].filter(s => s.on);
      });
      const current = computed(() => sections.value.find(s => s.id === page.value) || sections.value[0]);
      const has = id => sections.value.some(s => s.id === id);

      const fixes = computed(() => d.value.health.filter(h => h.level === 'FIX'));
      const verdict = computed(() => fixes.value.length ? many(fixes.value.length, 'thing') + ' to fix before a release' : broken.value ? (totals.value.FAILED ? many(totals.value.FAILED, 'failed test') : 'The code doesn\'t compile') : switches.value.length ? 'Ready to ship' : 'Nothing to fix');
      const facts = computed(() => {
        const a = d.value.app, v = [a.versionName, a.versionCode && '(' + a.versionCode + ')'].filter(Boolean).join(' ');
        return [v && 'Version ' + v, a.minSdk && 'Android SDK ' + a.minSdk + (a.targetSdk ? ' to ' + a.targetSdk : ''), 'artisan ' + (a.projectArtisan || a.artisan).split(/ \(|,/)[0]].filter(Boolean);
      });

      /* ---------- what a screen looks like on the map and on its card ---------- */
      const formats = s => s.ads.map(a => a.startsWith('inter') ? 'interstitial' : by.value.placement[a] ? by.value.placement[a].format : a);
      const issue = computed(() => (open.value || '').startsWith('fix:') ? d.value.health.find(h => 'fix:' + h.id === open.value) : null);
      const troubles = s => d.value.health.filter(h => h.level !== 'NOTE' && (h.where === s.name || h.where.includes('/' + s.name + '.kt') || new RegExp('\\b' + s.name + '\\b').test(h.what)));
      const routeOf = s => by.value.route[s.name];
      const big = computed(() => d.value.screens.length > 40);
      const mapNodes = computed(() => {
        if (!big.value) return d.value.screens;
        if (!group.value) return GRAPH.byModule(d.value.screens);
        const mine = d.value.screens.filter(s => s.module === group.value), names = new Set(mine.flatMap(s => [s.name, ...s.opens, ...(opener.value[s.name] || [])]));
        return d.value.screens.filter(s => names.has(s.name));
      });
      const map = computed(() => GRAPH.appMap(mapNodes.value));
      const looks = computed(() => Object.fromEntries(mapNodes.value.map(n => {
        if (n.group) return [n.name, { name: mod(n.name), sub: many(n.screens.length, 'screen'), kind: 'grid', ads: [], group: n.screens.length, say: n.name + ', ' + many(n.screens.length, 'screen') }];
        const r = routeOf(n), guard = !!(r && r.guards.length), bad = troubles(n).length > 0;
        return [n.name, { name: short(n.name), sub: n.launcher ? 'starts the app' : mod(n.module) === 'presentation' ? feature(n.module).split('/').pop() : mod(n.module), kind: kindOf(n.name), ads: formats(n), guard, bad,
          say: short(n.name) + ', opens ' + (n.opens.map(short).join(', ') || 'nothing') + (guard ? ', behind a guard' : '') + (bad ? ', needs a look' : '') }];
      })));
      const look = n => looks.value[n.name] || { name: n.name, sub: '', kind: 'plain', ads: [], say: n.name };
      const pickNode = n => { if (by.value.screen[n]) show(n); else group.value = n; };

      /* ---------- the drawer: a screen, a module, or how to fix an issue ---------- */
      const lastIssue = shallowRef(null);
      watch(issue, i => { if (i) lastIssue.value = i; }, { immediate: true });
      // the order the Health page shows them in
      const walk = computed(() => page.value === 'health' ? areas.value.flatMap(a => a[1]) : d.value.health);
      // the steps that go together are numbered; "or" starts another way
      const ways = steps => { const out = []; steps.forEach(s => { if (s.or || !out.length) out.push({ steps: [] }); out[out.length - 1].steps.push(s); }); return out; };
      const fixIt = i => show('fix:' + i.id);
      const stepFix = n => { const all = walk.value, at = fix.value.at < 0 ? (n > 0 ? -1 : 0) : fix.value.at; if (!all.length) return; open.value = 'fix:' + all[(at + n + all.length) % all.length].id; keep(); nextTick(() => { if (fixBox.value) fixBox.value.scrollTop = 0; const on = document.querySelector('.issue.on'); if (on) on.scrollIntoView({ block: 'nearest' }); }); };
      const chosen = computed(() => {
        const s = by.value.screen[open.value], m = by.value.module[open.value];
        if (s) return { type: 'screen', ...s, bad: troubles(s), from: opener.value[s.name] || [], r: routeOf(s), eventRows: d.value.events.filter(e => s.events.includes(e.name)) };
        return m ? { type: 'module', ...m } : null;
      });
      const isFix = computed(() => (open.value || '').startsWith('fix:'));
      const fix = computed(() => {
        if (!isFix.value) return null;
        const i = issue.value, all = walk.value, at = all.findIndex(h => 'fix:' + h.id === open.value);
        const steps = i && i.guide ? i.guide.steps : [];
        if (i) return { name: 'How to fix: ' + i.what, i, c: i.level === 'FIX' ? 'bad' : i.level === 'LOOK' ? 'yellow' : 'grey', at, all: all.length, way: ways(steps) };
        return { name: 'Fixed', gone: true, was: lastIssue.value && 'fix:' + lastIssue.value.id === open.value ? lastIssue.value.what : '', c: 'good', at: -1, all: all.length, way: [] };
      });
      // the step that plays: which way, which step of it
      const wayAt = ref(0), stepAt = ref(0), fixBox = ref(null);
      const playStep = (w, n) => { wayAt.value = w; stepAt.value = n; };
      const newLines = s => s.code.filter(l => l.kind === 'IN').map(l => l.text).join('\n');
      const copied = shallowRef(null);
      const copyStep = async s => { await copyText(newLines(s)); copied.value = s; setTimeout(() => { copied.value = null; }, 1300); };
      watch(open, () => { wayAt.value = stepAt.value = 0; }, { flush: 'sync' });
      const syncFix = () => { const b = fixBox.value; if (!b) return; if (isFix.value && !b.open) b.showModal(); else if (!isFix.value && b.open) b.close(); };
      watch(isFix, syncFix, { flush: 'post' });
      const closeFix = () => { if (isFix.value) show(open.value); };
      const oddEvent = n => odd.value.some(e => e.name === n);

      /* ---------- the module graph and the treemap ---------- */
      const graph = computed(() => GRAPH.moduleGraph(d.value.modules));
      const overMod = ref(null);
      const focusMod = computed(() => overMod.value || (chosen.value && chosen.value.type === 'module' ? chosen.value.name : null));
      const litMod = e => !!focusMod.value && (e.from === focusMod.value || e.to === focusMod.value);
      const nearMod = n => n === focusMod.value || graph.value.edges.some(e => litMod(e) && (e.from === n || e.to === n));
      const tone = m => 'color-mix(in oklab, var(--c) ' + layerOf(m)[2] + '%, var(--panel))';
      const blocks = computed(() => d.value.modules.map(m => ({ name: m.name, label: mod(m.name), n: m.lines, tone: layerOf(m)[2] })));
      const layers = computed(() => LAYERS.filter(l => d.value.modules.some(m => layerOf(m) === l)).map(l => ({ name: l[1], tone: l[2] })));
      const leaned = computed(() => d.value.modules.filter(m => m.usedBy.length).sort((a, b) => b.usedBy.length - a.usedBy.length).slice(0, 8).map(m => ({ name: mod(m.name), path: m.name, n: m.usedBy.length })));

      /* ---------- filters: the text box and the chips, together ---------- */
      const CHIPS = {
        health: LEVELS.map(l => [l.id.toLowerCase(), l.name, 'health', h => h.level === l.id]),
        tests: Object.keys(RESULT).map(k => [k.toLowerCase(), RESULT[k][1][0].toUpperCase() + RESULT[k][1].slice(1), 'tests', t => t.outcome === k]),
        screens: [['fix', 'Needs a look', 'screens', s => troubles(s).length], ['ads', 'Has ads', 'screens', s => s.ads.length], ['noroute', 'No route', 'screens', s => count(d.value.routes) && !s.route && !s.launcher], ['alone', 'No link found', 'screens', s => !s.launcher && !opener.value[s.name]], ['novm', 'No ViewModel', 'screens', s => !s.viewModel]],
        routes: [['guard', 'Behind a guard', 'routes', r => r.guards.length], ['needs', 'Needs a value', 'routes', r => r.needs.length], ['when', 'Has a condition', 'routes', r => r.onlyWhen.length], ['broken', 'Opens nothing', 'routes', r => !r.activity || r.value == null]],
        modules: [['feature', 'Features', 'modules', m => m.layer.startsWith('feature')], ['core', 'Core', 'modules', m => m.layer.startsWith('core')], ['fix', 'Needs a look', 'modules', m => m.problems.length], ['unused', 'Nothing uses it', 'modules', m => !m.usedBy.length && m.layer !== 'app' && m.layer !== 'ai']],
        ads: [['unused', 'Shown nowhere', 'placements', p => !p.usedBy.length], ['noid', 'No live value', 'keys', k => k.live === ''], ['units', 'Ad units', 'keys', k => k.type === 'ad unit'], ['other', 'Other keys', 'keys', k => k.type !== 'ad unit']],
        config: [['release', 'Release needs it', 'config', s => s.note.startsWith('release:')], ['on', 'On', 'config', s => s.value === 'true'], ['off', 'Off', 'config', s => s.value === 'false']],
        events: [['nodoc', 'Not in event.md', 'events', e => !e.inDoc], ['nocode', 'Not in the code', 'events', e => !e.inCode], ['rule', 'Breaks a rule', 'events', e => e.problem]],
        pipeline: [['set', 'Set by a screen', 'pipes', p => p.usedBy.length], ['own', 'Not in the pipeline', 'pipes', p => !p.inPipeline]],
      };
      const listOf = kind => kind === 'config' ? switches.value : d.value[kind] || [];
      const quick = computed(() => (CHIPS[page.value] || []).map(([id, name, kind, test]) => ({ id, name, kind, n: listOf(kind).filter(test).length })).filter(c => c.n || chips.value.includes(c.id)));
      const rows = (kind, list) => {
        const on = (CHIPS[page.value] || []).filter(c => chips.value.includes(c[0])), t = f.value.trim().toLowerCase();
        const mine = on.filter(c => c[2] === kind);
        if (on.length && !mine.length && (page.value === 'ads')) return []; // a chip about keys hides the placements
        return (list || listOf(kind)).filter(r => mine.every(c => c[3](r)) && (!t || JSON.stringify(Object.values(kind === 'health' ? { ...r, guide: 0, id: 0, prompt: 0 } : r)).toLowerCase().includes(t)));
      };
      const toggle = id => { chips.value = chips.value.includes(id) ? chips.value.filter(c => c !== id) : chips.value.concat(id); keep(); };
      const filtered = computed(() => !!(f.value.trim() || chips.value.length));
      const clear = () => { chips.value = []; f.value = ''; keep(); };

      const areas = computed(() => { const a = {}; rows('health').forEach(h => (a[h.area] = a[h.area] || []).push(h)); return Object.entries(a); });

      /* ---------- a prompt for an AI agent, in a terminal ---------- */
      const term = shallowRef(null), termBox = ref(null);
      const worth = items => PROMPT.toFix(items, chips.value.includes('note'));
      // everything shown; when only "good to know" is left it takes the chip to ask for it
      const all = computed(() => { if (!d.value.prompts) return []; const list = worth(areas.value.flatMap(a => a[1])); return chips.value.includes('note') ? list : list.filter(h => h.level !== 'NOTE'); });
      const copyIssues = items => {
        const list = d.value.health.filter(h => items.includes(h)), command = PROMPT.command(d.value.health, list); // the order the command prints them in
        term.value = { command: command || 'prompt all', note: command ? '' : 'only the ' + list.length + ' shown here', text: PROMPT.text(d.value.prompts, list, made.value) };
      };
      const copyTests = cls => { const k = cls ? 'test:' + cls : 'tests'; term.value = { command: 'prompt ' + k, note: '', text: run.value.prompts[k] }; };
      // group > part > layer, the cards artisan test prints
      const testGroups = computed(() => {
        const groups = [];
        const at = (list, name, make) => list.find(x => x.name === name) || (list.push(make), make);
        rows('tests').forEach(t => {
          const g = at(groups, t.group, { name: t.group, parts: [], none: [] }), p = at(g.parts, t.part, { name: t.part, tests: [], rows: [] });
          p.tests.push(t); at(p.rows, t.row, { name: t.row, layer: t.layer, tests: [] }).tests.push(t);
        });
        groups.forEach(g => g.parts.forEach(p => { p.n = tally(p.tests); p.is = p.n.FAILED ? 'FAIL' : p.n.PASSED ? 'PASS' : p.n.TODO ? 'TODO' : 'NOT RUN'; }));
        if (run.value.none.length && !filtered.value) at(groups, 'Features', { name: 'Features', parts: [], none: [] }).none = run.value.none;
        return groups;
      });
      const copyContext = name => { term.value = { command: 'prompt ' + name, note: '', text: d.value.contexts[name].replace('{time}', () => made.value) }; };

      const eventScreens = computed(() => {
        const g = {};
        rows('events').forEach(e => (g[short(e.screen)] = g[short(e.screen)] || []).push(e));
        return Object.entries(g).map(([name, list]) => ({ name, list, miss: list.filter(e => odd.value.includes(e)).length })).sort((a, b) => b.miss - a.miss || b.list.length - a.list.length);
      });
      const configFiles = computed(() => d.value.config.map(c => ({ ...c, shown: rows('config', c.switches), arg: base(c.file).replace(/\.kt$/, '') })).filter(c => c.shown.length));
      const stops = computed(() => {
        const runs = [...new Set(d.value.pipes.map(p => p.runs || ''))].sort((a, b) => (RUNS.indexOf(a) + 1 || 99) - (RUNS.indexOf(b) + 1 || 99));
        return runs.map(r => ({ run: r, about: r ? LIFE[r] || '' : 'Added by a screen itself', pipes: rows('pipes').filter(p => (p.runs || '') === r) })).filter(s => s.pipes.length);
      });
      const STAGES = [[' ', 'Planned'], ['~', 'In progress'], ['-', 'Blocked'], ['x', 'Done']];
      const board = computed(() => STAGES.map(([mark, name]) => ({ name, list: rows('plans').filter(p => p.mark === mark) })).filter(s => s.list.length));

      /* ---------- languages ---------- */
      const waiting = (m, l) => (d.value.waiting.find(w => w.module === m.module && w.lang === l) || { keys: [] }).keys;
      const cell = (m, l) => {
        const x = m.per[l];
        if (!x) return { text: '-', cls: 'none', say: 'no such language here' };
        const n = x.missing.length, w = waiting(m, l).length;
        return n || w ? { text: n || 'en ' + w, cls: 'miss', say: n ? n + ' missing' : w + ' still in English' } : { text: '✓', cls: '', say: 'complete' };
      };
      const langName = l => { try { return new Intl.DisplayNames(['en'], { type: 'language' }).of(l.replace(/^b\+/, '').replace(/\+/g, '-').replace('-r', '-')); } catch (e) { return l; } };
      const langMissing = computed(() => !lang.value ? [] : d.value.languages.map(m => ({ module: m.module, keys: (m.per[lang.value] ? m.per[lang.value].missing : []).concat(waiting(m, lang.value)) })).filter(m => m.keys.length));

      /* ---------- the commands behind it all ---------- */
      const PART_PAGE = { app: 'overview', health: 'health', tests: 'tests', screens: 'screens', routes: 'routes', modules: 'modules', files: 'modules', bindings: 'data', placements: 'ads', keys: 'ads', config: 'config', flags: 'config', events: 'events', languages: 'languages', pipeline: 'pipeline', plans: 'work', 'open items': 'work', todos: 'work' };
      const commands = computed(() => (d.value.sources || []).map(s => {
        const x = d.value, n = { app: 1, health: count(x.health), tests: count(x.tests), screens: count(x.screens), routes: count(x.routes), modules: count(x.modules), files: count(x.modules), bindings: count(x.bindings), placements: count(x.placements), keys: count(x.keys), config: switches.value.length, flags: count(x.flags), events: count(x.events), languages: count(x.languages), pipeline: count(x.pipes), plans: count(x.plans), 'open items': count(x.openItems), todos: count(x.todos) }[s.part];
        return { ...s, n, page: PART_PAGE[s.part], failed: x.failed[s.part] };
      }));

      /* ---------- the address: #/events/save?f=nodoc&open=MainActivity ---------- */
      const link = (id, text) => '#/' + id + (text ? '/' + encodeURIComponent(text) : '');
      const address = () => {
        const q = [chips.value.length && 'f=' + chips.value.join(), lang.value && page.value === 'languages' && 'lang=' + encodeURIComponent(lang.value), open.value && 'open=' + encodeURIComponent(open.value)].filter(Boolean).join('&');
        return link(page.value, f.value.trim()) + (q ? '?' + q : '');
      };
      const keep = () => history.replaceState(null, '', address()); // a filter isn't a step back
      const show = name => { open.value = open.value === name ? null : name; if (location.hash !== address()) location.hash = address(); };
      const pickLang = l => { lang.value = lang.value === l ? null : l; keep(); };
      const read = () => {
        const [path, query] = location.hash.replace(/^#\/?/, '').split('?'), [id, raw] = path.split('/'), q = new URLSearchParams(query || '');
        let text = raw || '';
        try { text = decodeURIComponent(text); } catch (e) {}
        const old = page.value;
        page.value = has(id) ? id : 'overview';
        chips.value = (q.get('f') || '').split(',').filter(Boolean);
        lang.value = q.get('lang');
        open.value = q.get('open');
        if (!open.value && text && ((page.value === 'screens' && by.value.screen[text]) || (page.value === 'modules' && by.value.module[text]))) { open.value = text; text = ''; }
        f.value = text;
        menu.value = '';
        if (old !== page.value) scrollTo(0, 0);
      };

      /* ---------- the toolbar ---------- */
      const flip = () => {
        dark.value = !dark.value;
        document.documentElement.classList.toggle('dark', dark.value);
        store.set('artisan-theme', dark.value ? 'dark' : 'light');
      };
      const tabled = computed(() => PAGES_WITH_TABLE.includes(page.value));
      const asTable = computed(() => tabled.value && views[page.value] === 'table');
      const view = v => { views[page.value] = v; store.set('artisan-view-' + page.value, v); };

      const sheets = () => {
        const pick = (list, c) => ({ cols: c.map(x => x.k), rows: list });
        const all = {
          health: () => ({ cols: ['level', 'area', 'what', 'where', 'fix'], rows: rows('health') }), tests: () => ({ cols: ['outcome', 'name', 'group', 'part', 'row', 'cls', 'file', 'line', 'seconds', 'expected', 'actual', 'error'], rows: rows('tests') }), screens: () => pick(rows('screens'), cols.screens.concat(col('file'))), routes: () => pick(rows('routes'), cols.routes),
          modules: () => pick(rows('modules'), cols.modules), data: () => pick(rows('bindings'), cols.bindings), ads: () => rows('placements').length ? pick(rows('placements'), cols.placements) : pick(rows('keys'), cols.keys),
          config: () => ({ cols: ['file', 'name', 'value', 'note'], rows: rows('config') }), events: () => ({ cols: ['name', 'screen', 'whenText', 'inCode', 'inDoc', 'problem'], rows: rows('events') }),
          languages: () => ({ cols: ['module', 'keys', ...langs.value], rows: d.value.languages.map(m => ({ module: m.module, keys: m.keys, ...Object.fromEntries(langs.value.map(l => [l, m.per[l] ? m.per[l].missing.length : ''])) })) }),
          pipeline: () => pick(rows('pipes'), cols.pipes), work: () => ({ cols: ['kind', 'text', 'file', 'line'], rows: d.value.plans.map(p => ({ kind: 'plan', text: p.title, file: p.file })).concat(d.value.openItems.map(o => ({ kind: 'open', ...o })), d.value.todos) }),
          commands: () => ({ cols: ['command', 'what', 'n'], rows: commands.value }),
        };
        return (all[page.value] || all.health)();
      };
      const cellText = v => {
        let t = Array.isArray(v) ? v.join(', ') : String(v ?? '');
        if (/^[=+\-@\t\r]/.test(t)) t = "'" + t; // a spreadsheet would run it as a formula
        return /[",\n\r]/.test(t) ? '"' + t.replace(/"/g, '""') + '"' : t;
      };
      const csv = () => { const s = sheets(); return [s.cols.join(','), ...s.rows.map(r => s.cols.map(c => cellText(r[c])).join(','))].join('\r\n'); };
      const saveCsv = () => {
        const a = document.createElement('a');
        a.href = URL.createObjectURL(new Blob(['\ufeff' + csv()], { type: 'text/csv' }));
        a.download = (d.value.app.name + '-' + (page.value === 'overview' ? 'health' : page.value)).replace(/[^\w-]+/g, '_') + '.csv';
        a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 5000); menu.value = '';
      };
      const printPage = () => { menu.value = ''; nextTick(() => print()); };
      const setPresent = on => {
        present.value = on; menu.value = ''; open.value = null; keep();
        document.documentElement.classList.toggle('present', on);
        if (on && document.documentElement.requestFullscreen) document.documentElement.requestFullscreen().catch(() => {});
        if (!on && document.fullscreenElement) document.exitFullscreen();
      };
      const step = n => { const s = sections.value, i = s.findIndex(x => x.id === page.value); location.hash = link(s[(i + n + s.length) % s.length].id); };

      /* ---------- the palette: everything in the app, the pages, the actions, the commands ---------- */
      const dialog = ref(null), box = ref(null), list = ref(null), q = ref(''), at = ref(0);
      const index = computed(() => {
        const x = d.value, out = [];
        const add = (kind, to, c, items, name, sub, go) => (items || []).forEach(r => out.push({ kind, icon: to, c, name: name(r), sub: sub(r) || '', go: () => go ? go(r) : (location.hash = link(to, name(r))) }));
        add('Screen', 'screens', 'blue', x.screens, r => r.name, r => r.module, r => { if (open.value !== r.name) show(r.name); });
        add('Route', 'routes', 'blue', x.routes, r => r.route, r => r.activity);
        add('Module', 'modules', 'violet', x.modules, r => r.name, r => many(r.lines, 'line'), r => { location.hash = '#/modules?open=' + encodeURIComponent(r.name); });
        add('How to fix', 'health', 'bad', x.health, r => r.what, r => r.fix.startsWith('artisan ') ? r.area : r.fix, r => { if (open.value !== 'fix:' + r.id) fixIt(r); });
        add('Test', 'tests', broken.value ? 'bad' : 'good', x.tests, r => r.name, r => RESULT[r.outcome][1] + ', ' + r.part);
        add('Binding', 'data', 'aqua', x.bindings, r => r.type, r => r.make);
        add('Placement', 'ads', 'orange', x.placements, r => r.name, r => r.format + ' ' + r.size);
        add('Remote key', 'ads', 'orange', x.keys, r => r.key, r => r.default || r.test);
        add('Switch', 'config', 'yellow', switches.value, r => r.name, r => r.value);
        add('Flag', 'config', 'yellow', x.flags, r => r.name, r => r.key);
        add('Event', 'events', 'magenta', x.events, r => r.name, r => r.whenText || r.screen);
        add('Pipe', 'pipeline', 'grey', x.pipes, r => r.name, r => r.settings.join(', '));
        add('Plan', 'work', 'grey', x.plans, r => r.title, r => r.summary);
        add('Comment', 'work', 'grey', x.todos, r => r.text, r => r.file);
        return out;
      });
      const start = computed(() => [
        ...sections.value.map(s => ({ kind: 'Page', icon: s.id, c: s.c, name: s.name, sub: s.about || 'The map and the panels', go: () => { location.hash = link(s.id); } })),
        { kind: 'Action', icon: dark.value ? 'sun' : 'moon', c: 'grey', name: dark.value ? 'Light theme' : 'Dark theme', sub: '', go: flip },
        { kind: 'Action', icon: 'present', c: 'grey', name: 'Present full screen', sub: 'Arrow keys change the page, Esc leaves', go: () => setPresent(true) },
        { kind: 'Action', icon: 'export', c: 'grey', name: 'Export this page as CSV', sub: '', go: saveCsv },
        ...(d.value.prompts && d.value.health.some(h => h.level !== 'NOTE') ? [{ kind: 'Action', icon: 'copy', c: 'grey', name: 'Copy a prompt for everything to fix', sub: 'To paste in your AI agent', go: () => copyIssues(d.value.health.filter(h => h.level !== 'NOTE')) }] : []),
        ...(run.value.prompts.tests ? [{ kind: 'Action', icon: 'copy', c: 'grey', name: 'Copy a prompt for the failed tests', sub: 'To paste in your AI agent', go: () => copyTests('') }] : []),
        { kind: 'Action', icon: 'print', c: 'grey', name: 'Print this page', sub: '', go: printPage },
        ...(d.value.sources || []).map(s => ({ kind: 'Copy', icon: 'commands', c: 'grey', name: 'artisan ' + s.command, sub: s.what, go: () => { copyText('artisan ' + s.command); say('Copied: artisan ' + s.command); } })),
      ]);
      const hits = computed(() => {
        const words = q.value.toLowerCase().split(/\s+/).filter(Boolean);
        if (!words.length) return start.value;
        const score = h => { const n = h.name.toLowerCase(); return (n.startsWith(words[0]) ? 0 : n.includes(words[0]) ? 1 : 2) + (h.kind === 'Page' ? -.5 : 0); };
        return start.value.concat(index.value).filter(h => words.every(w => (h.kind + ' ' + h.name + ' ' + h.sub).toLowerCase().includes(w))).sort((a, b) => score(a) - score(b)).slice(0, 40);
      });
      watch(q, () => { at.value = 0; });
      const ask = () => { q.value = ''; at.value = 0; menu.value = ''; dialog.value.showModal(); nextTick(() => box.value.focus()); };
      const choose = h => { dialog.value.close(); if (h) h.go(); };
      const move = n => { at.value = (at.value + n + hits.value.length) % (hits.value.length || 1); nextTick(() => { const el = list.value && list.value.querySelector('[aria-selected="true"]'); if (el) el.scrollIntoView({ block: 'nearest' }); }); };

      let quiet;
      const say = t => { said.value = t; clearTimeout(quiet); quiet = setTimeout(() => { said.value = ''; }, 2600); };

      /* ---------- new data: a page opened from disk can't fetch, but it can load a script again ---------- */
      const load = file => new Promise((ok, no) => {
        const s = document.createElement('script');
        s.src = file + '?' + Date.now();
        s.onload = () => { s.remove(); ok(); };
        s.onerror = () => { s.remove(); no(); };
        document.head.append(s);
      });
      let busy = false;
      const refresh = async () => {
        if (busy || document.hidden) return;
        busy = true;
        try {
          await load('stamp.js');
          if (window.ARTISAN_STAMP !== src.value.stamp) {
            await load('data.js');
            if (window.ARTISAN.stamp !== src.value.stamp) {
              src.value = window.ARTISAN;
              if (!has(page.value)) page.value = 'overview';
              note.value = 'Updated just now';
              setTimeout(() => { note.value = ''; }, 4000);
            }
          }
        } catch (e) { /* being written: the next look gets it */ }
        busy = false;
      };

      watch(() => d.value.app.name, n => { document.title = n + ' dashboard'; }, { immediate: true });
      PAGES_WITH_TABLE.forEach(p => { views[p] = store.get('artisan-view-' + p) || 'grid'; });
      read();
      onMounted(() => {
        addEventListener('hashchange', read);
        document.addEventListener('fullscreenchange', () => { if (!document.fullscreenElement && present.value) setPresent(false); });
        document.addEventListener('click', e => { if (menu.value && !e.target.closest('[data-menu]')) menu.value = ''; });
        addEventListener('keydown', e => {
          if (term.value) { // Esc is the dialog's own
            if (e.key.toLowerCase() === 'c' && !e.ctrlKey && !e.metaKey && !e.altKey) { e.preventDefault(); termBox.value.copy(false); }
            return;
          }
          if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); if (dialog.value.open) dialog.value.close(); else ask(); return; }
          if (dialog.value.open || /INPUT|TEXTAREA/.test(document.activeElement.tagName)) return;
          if (e.key === '/') { e.preventDefault(); ask(); }
          else if (e.key === 'Escape') { if (menu.value) menu.value = ''; else if (open.value) show(open.value); else if (present.value) setPresent(false); }
          else if (present.value && (e.key === 'ArrowRight' || e.key === 'PageDown')) step(1);
          else if (present.value && (e.key === 'ArrowLeft' || e.key === 'PageUp')) step(-1);
        });
        syncFix();
        if (!src.value.still) setInterval(refresh, 2000); // the demo in the docs never changes
      });
      return { d, made, page, f, chips, open, lang, group, note, said, dark, present, menu, short, mod, feature, count, many, num, base, source, langs, switches, toSet, odd, missing, lines, opener, emptyIds, hidden,
        sections, current, has, fixes, verdict, facts, formats, troubles, kindOf, big, map, look, pickNode, chosen, fix, fixBox, wayAt, stepAt, playStep, newLines, copied, copyStep, closeFix, fixIt, stepFix, oddEvent, graph, overMod, focusMod, litMod, nearMod, tone, blocks, layers, leaned,
        quick, rows, toggle, filtered, clear, keep, areas, eventScreens, configFiles, stops, board, cell, langName, langMissing, pickLang, commands, link, show, flip, tabled, asTable, view, csv, saveCsv, printPage, setPresent, step,
        term, termBox, worth, all, copyIssues, copyContext, tests, run, totals, broken, testGroups, copyTests, RESULT,
        dialog, box, list, q, at, hits, ask, choose, move, cols, issueCmd, isScreen: n => !!by.value.screen[n] };
    },
  });
  Object.entries(parts).forEach(([name, part]) => app.component(name, part));
  app.mount('#app');
})();
