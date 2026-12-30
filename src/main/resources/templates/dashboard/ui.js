/* The pieces of the page: icons, the little phones, the command chip, tables, the map. app.js puts them together. */
(function () {
  if (!window.Vue) return;
  const { h, ref, computed, watch, nextTick, onMounted, onBeforeUnmount } = Vue;
  const num = n => Number(n).toLocaleString('en-US');
  const base = p => p.split('/').pop();

  /* ---------- icons: 24 x 24, drawn with lines ---------- */
  const ICONS = {
    file: 'M7 3h7l5 5v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M14 3v5h5',
    folder: 'M3 6.500a1 1 0 0 1 1-1h5l2 2.500h9a1 1 0 0 1 1 1V18a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z',
    overview: 'M4 5h7v7H4z M15 5h5v4h-5z M15 13h5v6h-5z M4 16h7v3H4z',
    health: 'M3 12h4l2.5-6 4 12 2.5-6h5',
    tests: 'M9 3h6 M10 3v6l-5.500 9.500A1.700 1.700 0 0 0 6 21h12a1.700 1.700 0 0 0 1.500-2.500L14 9V3 M7.500 15h9',
    screens: 'M7 3h10a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M10.5 18h3',
    routes: 'M6 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4z M18 9a2 2 0 1 0 0-4 2 2 0 0 0 0 4z M8 17h6a4 4 0 0 0 0-8h-4a2 2 0 0 1 0-4h6',
    modules: 'M12 3l7.5 4.3v9.4L12 21l-7.500-4.300V7.300z M4.500 7.300L12 11.700l7.500-4.400 M12 11.700V21',
    data: 'M12 8c4.400 0 7-1.300 7-2.800S16.400 2.500 12 2.500 5 3.700 5 5.200 7.600 8 12 8z M5 5.200v13.600c0 1.500 2.600 2.700 7 2.700s7-1.200 7-2.700V5.200 M5 12c0 1.500 2.600 2.700 7 2.700s7-1.200 7-2.700',
    ads: 'M4 10v4h3l8 4.500v-13L7 10z M18.500 9a4 4 0 0 1 0 6 M8 14l1.500 6',
    config: 'M8 7h12 M4 7h0 M16 17H4 M20 17h0 M6 9.500a2.500 2.500 0 1 0 0-5 2.500 2.500 0 0 0 0 5z M18 19.500a2.500 2.500 0 1 0 0-5 2.500 2.500 0 0 0 0 5z',
    events: 'M5 20v-7 M12 20V4 M19 20v-10',
    languages: 'M3 6h10 M8 3.500V6 M11 6c-.8 4-4 7-7.500 8.500 M5.500 9c1.200 2.500 3.500 4.500 6 5.500 M12.500 20.500L17 10l4.500 10.500 M14 17h6',
    pipeline: 'M2.500 12h4 M17.500 12h4 M6.500 8h4v8h-4z M13.500 8h4v8h-4z M10.500 12h3',
    work: 'M9 6h11 M9 12h11 M9 18h11 M4 6l1 1 2-2 M4 12l1 1 2-2 M4.500 18h1',
    commands: 'M4 5h16v14H4z M7.500 9.500L10 12l-2.500 2.500 M12.500 15h4',
    search: 'M10.500 17a6.500 6.500 0 1 0 0-13 6.500 6.500 0 0 0 0 13z M15.500 15.500L20 20',
    grid: 'M4 4h6.500v6.500H4z M13.500 4H20v6.500h-6.500z M4 13.500h6.500V20H4z M13.500 13.500H20V20h-6.500z',
    table: 'M4 5h16v14H4z M4 10h16 M4 14.500h16 M10 10v9',
    export: 'M12 4v11 M7.500 10.500L12 15l4.500-4.500 M5 19.500h14',
    print: 'M7 9V4h10v5 M7 17H4V9h16v8h-3 M7 14h10v6H7z',
    present: 'M3 4h18 M5 4v11h14V4 M12 15v3 M8 21l4-3 4 3',
    sun: 'M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M12 2.500v2 M12 19.500v2 M2.500 12h2 M19.500 12h2 M5.300 5.300l1.400 1.400 M17.300 17.300l1.400 1.400 M5.300 18.700l1.400-1.400 M17.300 6.700l1.400-1.400',
    moon: 'M20 14.500A8.500 8.500 0 0 1 9.500 4a8.500 8.500 0 1 0 10.500 10.500z',
    copy: 'M9 9h11v11H9z M5 15H4V4h11v1', done: 'M5 12.500l4.500 4.500L19 7.500', close: 'M6 6l12 12 M18 6L6 18', menu: 'M4 7h16 M4 12h16 M4 17h16',
    plus: 'M12 5v14 M5 12h14', minus: 'M5 12h14', fit: 'M4 9V4h5 M20 9V4h-5 M4 15v5h5 M20 15v5h-5', arrow: 'M5 12h14 M13 6l6 6-6 6', guard: 'M12 3l7 2.500V11c0 4.500-3 8-7 10-4-2-7-5.500-7-10V5.500z', key: 'M8 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M12 12h9 M18 12v3.500',
  };
  const Icon = { props: { n: String }, setup: p => () => h('svg', { viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': 1.8, 'stroke-linecap': 'round', 'stroke-linejoin': 'round', 'aria-hidden': 'true' }, [h('path', { d: ICONS[p.n] || ICONS.overview })]) };

  /* ---------- copying ---------- */
  /** Whether it worked: a browser can refuse. */
  async function copyText(text) {
    try { await navigator.clipboard.writeText(text); return true; } catch (e) {
      const t = document.createElement('textarea'), on = document.activeElement;
      t.value = text; ([...document.querySelectorAll('dialog[open]')].pop() || document.body).append(t); t.select();
      let ok = false;
      try { ok = document.execCommand('copy'); } catch (no) {}
      t.remove(); if (on && on.focus) on.focus();
      return ok;
    }
  }
  const useCopy = () => {
    const done = ref(false);
    return { done, copy: async text => { done.value = await copyText(text); setTimeout(() => { done.value = false; }, 1300); } };
  };
  const CopyPath = {
    props: { path: String, short: Boolean },
    template: `<button class="path mono text-left text-dim break-all hover:text-ink" style="font-size:.75rem" :title="'Copy ' + path" @click="copy(path)">{{ done ? 'Copied' : short ? base(path) : path }}</button>`,
    setup: () => ({ ...useCopy(), base }),
  };
  /** The command that prints the same data. A click copies it: the page has no server, so it can't run it. */
  const Cmd = {
    props: { c: String, what: String, right: Boolean }, components: { Icon },
    template: `<button class="cmd over" :class="right && 'right'" :aria-label="'Copy: artisan ' + c" @click.stop="copy('artisan ' + c)"><span class="truncate"><i>$ artisan</i> {{ c }}</span><icon :n="done ? 'done' : 'copy'"></icon><span class="tip" role="tooltip">{{ done ? 'Copied. Paste it in a terminal.' : (what ? what + '. ' : '') + 'Click to copy.' }}</span></button>`,
    setup: useCopy,
  };
  /** Opens the terminal with a prompt for an AI agent, already copied. */
  const CopyPrompt = {
    props: { n: Number, what: { type: String, default: 'prompt' }, one: { type: String, default: 'issue' }, right: Boolean }, emits: ['go'],
    template: `<button class="cmd over" :class="right && 'right'" @click.stop="$emit('go')"><span class="truncate"><i>$ copy</i> {{ what }}<i v-if="n"> · {{ n }} {{ n === 1 ? one : one + 's' }}</i></span><span class="tip" role="tooltip">{{ what === 'prompt' ? one === 'test' ? 'The test, what came, and the files it tests, to paste in your AI agent.' : 'The issue, its code and the fix, to paste in your AI agent.' : 'What it is made of, to paste in your AI agent before your task.' }}</span></button>`,
  };
  /** A terminal over the page: the command types itself, then the text it prints. The text was copied by the click that opened it.
      term: { command, note, text }. command: what prints the same; note: what to say when no command does. */
  const Term = {
    props: { term: Object, root: String }, emits: ['close'], components: { Icon },
    template: `<dialog ref="box" class="term" aria-label="The prompt for your AI agent" @close="$emit('close')" @click="$event.target === box && box.close()"><template v-if="term">
      <div class="term-top"><span class="term-dots" aria-hidden="true"><i></i><i></i><i></i></span><span class="truncate">{{ root }}</span><button class="btn ml-auto" aria-label="Close" @click="box.close()"><icon n="close"></icon></button></div>
      <div ref="view" class="term-view" tabindex="0"><p class="line"><template v-if="term.command"><b>$ </b>{{ typed }}</template><span v-if="term.note" class="dim">{{ term.command ? ' ' : '' }}# {{ term.note }}</span><span v-if="!ready" class="term-caret"></span></p>
        <template v-if="ready"><div ref="body" class="term-body"><p v-for="(l, i) in lines" :key="i" class="line" :class="l.look"><template v-for="(b, k) in l.bits" :key="k"><mark v-if="b.ask">{{ b.t }}</mark><template v-else>{{ b.t }}</template></template><br v-if="!l.bits.length"></p></div></template></div>
      <div class="term-foot"><p role="status" class="line" :class="ok ? 'in' : 'mark'">{{ status }}<span v-if="ready" class="term-caret"></span></p>
        <p class="flex flex-wrap items-center gap-2"><button ref="again" class="term-key" @click="copy(false)">Copy again <kbd>C</kbd></button><button v-if="term.command && !term.note" class="term-key" @click="copy(true)">Copy the command</button><span class="dim ml-auto tabular-nums">{{ lines.length }} lines</span></p></div></template></dialog>`,
    setup(p, { expose }) {
      const box = ref(null), body = ref(null), again = ref(null), view = ref(null), typed = ref(''), ready = ref(false), status = ref(''), ok = ref(true);
      const lines = computed(() => p.term ? PROMPT.paint(p.term.text) : []);
      let timer;
      const select = () => { if (body.value) getSelection().selectAllChildren(body.value); };
      const copy = async command => {
        const t = p.term;
        if (!t) return;
        const done = await copyText(command ? 'artisan ' + t.command : t.text);
        if (p.term !== t) return;
        ok.value = done;
        status.value = done ? (command ? '✓ Command copied. Paste it in a terminal.' : '✓ Copied. Paste it in your agent\'s terminal.') : 'The browser didn\'t allow it. The text is selected: press Ctrl+C.';
        if (!done) nextTick(select);
      };
      watch(() => p.term, t => {
        clearInterval(timer);
        if (!t) return;
        const all = t.command ? 'artisan ' + t.command : '', still = matchMedia('(prefers-reduced-motion: reduce)').matches;
        typed.value = still ? all : ''; ready.value = still || !all; status.value = ''; ok.value = true;
        copy(false);
        nextTick(() => { if (!box.value.open) box.value.showModal(); view.value.scrollTop = 0; again.value.focus(); });
        if (ready.value) return;
        const from = performance.now();
        timer = setInterval(() => {
          const part = Math.min(1, (performance.now() - from) / 380);
          typed.value = all.slice(0, Math.ceil(all.length * part));
          if (part === 1) { clearInterval(timer); ready.value = true; if (!ok.value) nextTick(select); }
        }, 16);
      });
      onBeforeUnmount(() => clearInterval(timer));
      expose({ copy });
      return { box, body, again, view, typed, ready, status, ok, lines, copy };
    },
  };

  /* ---------- a screen, as a phone of 100 x 178 ---------- */
  const KINDS = [
    [/splash|launch|start/, 'splash'], [/onboard|intro|welcome|tour|guide/, 'pages'], [/lang/, 'choice'], [/setting|prefer|about|profile|account/, 'settings'],
    [/edit|crop|draw|paint|filter|creat/, 'editor'], [/player|video|music|audio/, 'player'], [/preview|detail|photo|image|view|result|full/, 'photo'],
    [/login|sign|auth|form|feedback|premium|paywall|purchase|subscri/, 'form'], [/gallery|categor|album|collection|favou?rite|saved|download|main|home|dashboard|browse/, 'grid'],
    [/list|histor|search|note|chat|inbox|native/, 'list'], [/anim|demo/, 'shapes'],
  ];
  const kindOf = name => { const n = name.replace(/Activity$|Screen$/, '').toLowerCase(); return (KINDS.find(k => k[0].test(n)) || [0, 'plain'])[1]; };
  // x, y, w, h, round, strength
  const grid = (cols, rows, y, hh) => Array.from({ length: cols * rows }, (_, i) => [10 + (i % cols) * (82 / cols), y + Math.floor(i / cols) * (hh + 4), 80 / cols - 3, hh, 5, i % 3 ? .3 : .6]);
  const lines = (n, y, step, f) => Array.from({ length: n }, (_, i) => f(y + i * step, i)).flat();
  const DRAW = {
    splash: [[34, 62, 32, 32, 10, .9], [28, 104, 44, 6, 3, .45], [38, 150, 24, 4, 2, .3]],
    pages: [[18, 30, 64, 66, 14, .45], [24, 106, 52, 6, 3, .7], [32, 117, 36, 5, 2.5, .35], [39, 134, 10, 4, 2, .9], [52, 134, 4, 4, 2, .35], [59, 134, 4, 4, 2, .35], [22, 147, 56, 14, 7, .8]],
    choice: [[10, 18, 40, 7, 3, .7], ...lines(6, 34, 20, (y, i) => [[10, y, 80, 15, 5, i === 1 ? .5 : .18], [15, y + 5, 26, 5, 2.500, .6], [79, y + 4, 7, 7, 3.500, i === 1 ? .95 : .35]])],
    settings: [[10, 18, 40, 7, 3, .7], ...lines(6, 36, 19, (y, i) => [[10, y, 12, 12, 4, .5], [27, y + 3.500, 34 - (i % 3) * 6, 5, 2.500, .4], [74, y + 2, 16, 8, 4, i % 2 ? .3 : .8]])],
    editor: [[10, 16, 14, 7, 3, .4], [70, 16, 20, 9, 4.500, .85], [10, 31, 80, 88, 6, .4], [26, 54, 46, 40, 3, .55], ...lines(1, 128, 1, y => [0, 1, 2, 3, 4].map(i => [11 + i * 16.300, y, 12, 12, 4, i === 1 ? .9 : .35])), [14, 150, 72, 4, 2, .5]],
    player: [[6, 12, 88, 60, 4, .55], [42, 34, 16, 16, 8, .95], [10, 80, 60, 6, 3, .6], [10, 91, 40, 5, 2.500, .3], ...lines(3, 104, 19, y => [[10, y, 26, 15, 4, .4], [40, y + 3, 44, 4, 2, .4], [40, y + 9, 28, 3, 1.500, .25]])],
    photo: [[6, 12, 88, 108, 6, .5], [20, 86, 30, 22, 3, .35], [10, 128, 50, 6, 3, .6], [10, 141, 80, 16, 8, .85]],
    form: [[38, 24, 24, 24, 12, .7], [26, 56, 48, 6, 3, .6], [10, 74, 80, 16, 5, .22], [10, 95, 80, 16, 5, .22], [10, 120, 80, 18, 9, .9], [32, 146, 36, 4, 2, .3]],
    grid: [[10, 18, 34, 7, 3, .7], [80, 17, 10, 9, 4.500, .4], ...grid(2, 3, 33, 38)],
    list: [[10, 18, 34, 7, 3, .7], ...lines(5, 34, 25, y => [[10, y, 20, 20, 6, .5], [35, y + 4, 46, 5, 2.500, .5], [35, y + 12, 30, 4, 2, .28]])],
    shapes: [[10, 18, 40, 7, 3, .7], [16, 38, 28, 28, 14, .7], [54, 38, 28, 28, 6, .4], [16, 78, 28, 28, 6, .4], [54, 78, 28, 28, 14, .7], [10, 122, 80, 14, 7, .3], [10, 122, 46, 14, 7, .8]],
    plain: [[10, 18, 40, 7, 3, .7], [10, 34, 80, 44, 7, .35], [10, 86, 66, 5, 2.500, .45], [10, 96, 76, 5, 2.500, .3], [10, 106, 50, 5, 2.500, .3], [10, 140, 80, 16, 8, .7]],
  };
  const rect = ([x, y, w, hh, r, o], fill) => h('rect', { x, y, width: w, height: hh, rx: r, fill: fill || 'var(--c)', opacity: o });
  /** [ads]: the formats shown on it, drawn in the ads colour where they sit. */
  const Phone = {
    props: { kind: String, ads: { type: Array, default: () => [] }, group: Number },
    setup: p => () => {
      const out = [];
      if (p.group) out.push(h('rect', { x: 10, y: -8, width: 90, height: 170, rx: 14, class: 'frame', opacity: .5 }), h('rect', { x: 5, y: -4, width: 92, height: 174, rx: 14, class: 'frame', opacity: .75 }));
      out.push(h('rect', { class: 'frame', width: 100, height: 178, rx: 15 }), h('rect', { x: 40, y: 6, width: 20, height: 3, rx: 1.5, fill: 'var(--edge)' }));
      (DRAW[p.kind] || DRAW.plain).forEach(r => out.push(rect(r)));
      const ad = (x, y, w, hh, r) => out.push(h('rect', { x: x - 2, y: y - 2, width: w + 4, height: hh + 4, rx: r + 2, fill: 'var(--panel)' }), h('rect', { x, y, width: w, height: hh, rx: r, fill: 'var(--orange)' }), h('text', { x: x + w / 2, y: y + hh / 2 + 3.5, 'text-anchor': 'middle', style: 'font:700 9px var(--sans);fill:#1c0d04' }, 'Ad'));
      const f = p.ads.join(' ');
      if (/native/i.test(f)) ad(10, 122, 80, /banner/i.test(f) ? 24 : 34, 6);
      if (/banner/i.test(f)) ad(6, 154, 88, 16, 5);
      if (/inter|full|open|splash|reward/i.test(f)) out.push(h('rect', { x: 5, y: 12, width: 90, height: 159, rx: 10, fill: 'none', stroke: 'var(--orange)', 'stroke-width': 3 }));
      return h('g', out);
    },
  };

  /* ---------- the app map: drag, zoom, hover ---------- */
  const clip = (s, n) => s.length > n ? s.slice(0, n - 1) + '…' : s;
  const AppMap = {
    props: { map: Object, chosen: String, look: Function, aside: String }, emits: ['pick'], components: { Phone, Icon },
    template: `<svg ref="svg" class="canvas" :class="{ drag: drag, draw: first }" :height="high" role="group" aria-label="App map: the screens, and which one opens which" @pointerdown="down" @pointermove="move" @pointerup="up" @pointercancel="up" @wheel="wheel">
      <defs><marker id="tip" viewBox="0 0 8 8" refX="6" refY="4" markerWidth="5" markerHeight="5" orient="auto-start-reverse"><path d="M0,0 L8,4 L0,8z" fill="color-mix(in oklab, var(--c) 62%, var(--panel))"></path></marker>
      <marker id="tip-on" viewBox="0 0 8 8" refX="6" refY="4" markerWidth="5" markerHeight="5" orient="auto-start-reverse"><path d="M0,0 L8,4 L0,8z" fill="var(--ink)"></path></marker></defs>
      <g :transform="'translate(' + v.x + ',' + v.y + ') scale(' + v.k + ')'">
        <g v-if="map.apartX != null"><line :x1="map.apartX" :x2="map.apartX" :y1="map.box.y + 40" :y2="map.box.y + map.box.h - 30" stroke="var(--edge)" stroke-width="2"></line>
          <text :x="map.apartX + 18" :y="map.box.y + 30" style="font:500 13px var(--sans);fill:var(--dim)">{{ aside || 'No link found to these' }}</text></g>
        <path v-for="e in map.edges" :key="e.id" class="edge" :class="{ on: lit(e), flow: lit(e) && !first, off: active && !lit(e) }" :d="e.d" :pathLength="first ? 1 : null" :marker-end="first ? null : lit(e) ? 'url(#tip-on)' : 'url(#tip)'" :style="first ? { animationDelay: .25 + e.step * .3 + 's' } : null"></path>
        <g v-for="n in map.nodes" :key="n.name" class="node" :class="{ on: chosen === n.name, off: active && !near(n.name) }" :transform="'translate(' + n.x + ',' + n.y + ')'" tabindex="0" role="button" :aria-label="look(n).say" :style="first ? { animationDelay: n.step * .3 + 's' } : null"
           @pointerenter="over = n.name" @pointerleave="over = null" @focus="seen(n)" @blur="over = null" @click="moved || $emit('pick', n.name)" @keydown.enter="$emit('pick', n.name)" @keydown.space.prevent="$emit('pick', n.name)">
          <phone :kind="look(n).kind" :ads="look(n).ads" :group="look(n).group"></phone>
          <g v-if="look(n).guard" transform="translate(84,-10)"><circle cx="13" cy="13" r="13" fill="var(--ink)"></circle><g transform="translate(5,5) scale(.67)" fill="none" stroke="var(--page)" stroke-width="2.4"><path d="M12 3l7 2.5V11c0 4.500-3 8-7 10-4-2-7-5.500-7-10V5.500z"></path></g></g>
          <g v-if="look(n).bad" transform="translate(-10,-10)"><circle cx="13" cy="13" r="12" fill="var(--warn)"></circle><text x="13" y="18" text-anchor="middle" style="font:700 14px var(--sans);fill:var(--panel)">!</text></g>
          <text class="name" x="50" y="198">{{ clip(look(n).name, 17) }}</text><text class="sub" x="50" y="214">{{ clip(look(n).sub, 20) }}</text>
        </g>
      </g></svg>
      <div class="absolute right-4 bottom-4 flex gap-1 rounded-2xl p-1 no-print" style="background:var(--panel);box-shadow:var(--float)">
        <button class="btn" aria-label="Zoom out" @click="zoom(.8)"><icon n="minus"></icon></button><button class="btn" aria-label="Show the whole map" @click="fit"><icon n="fit"></icon></button><button class="btn" aria-label="Zoom in" @click="zoom(1.25)"><icon n="plus"></icon></button></div>`,
    setup(p) {
      const svg = ref(null), v = ref({ x: 0, y: 0, k: 1 }), over = ref(null), drag = ref(false), moved = ref(false), first = ref(true), high = ref(460);
      let from = null, touched = false, watcher;
      const fit = () => {
        const w = svg.value ? svg.value.clientWidth : 0, b = p.map.box;
        if (!w) return;
        touched = false;
        high.value = Math.round(Math.min(Math.max(w * b.h / b.w, 340), b.h * 1.2, Math.max(380, innerHeight * .66)));
        const least = w < 700 ? .55 : .3, k = Math.min(1.15, Math.max(least, Math.min(w / b.w, high.value / b.h)));
        const spare = w - b.w * k;
        v.value = { k, x: (spare > 0 ? spare / 2 : 0) - b.x * k, y: (high.value - b.h * k) / 2 - b.y * k };
      };
      const zoom = (f, cx, cy) => {
        const s = v.value, k = Math.min(2.5, Math.max(.15, s.k * f)), x = cx ?? svg.value.clientWidth / 2, y = cy ?? high.value / 2;
        touched = true;
        v.value = { k, x: x - (x - s.x) * k / s.k, y: y - (y - s.y) * k / s.k };
      };
      const down = e => { if (e.button) return; moved.value = false; from = { x: e.clientX - v.value.x, y: e.clientY - v.value.y, sx: e.clientX, sy: e.clientY }; };
      const move = e => {
        if (!from) return;
        if (!moved.value && Math.hypot(e.clientX - from.sx, e.clientY - from.sy) < 5) return;
        if (!moved.value) { moved.value = drag.value = touched = true; svg.value.setPointerCapture(e.pointerId); }
        v.value = { ...v.value, x: e.clientX - from.x, y: e.clientY - from.y };
      };
      const up = () => { from = null; drag.value = false; };
      const wheel = e => { if (!e.ctrlKey && !e.metaKey) return; e.preventDefault(); const r = svg.value.getBoundingClientRect(); zoom(Math.exp(-e.deltaY / 300), e.clientX - r.left, e.clientY - r.top); };
      // the keyboard can reach a phone outside the view: bring it in
      const seen = n => {
        over.value = n.name;
        const s = v.value, w = svg.value.clientWidth, x = n.x * s.k + s.x;
        if (x < 0 || x + 100 * s.k > w) v.value = { ...s, x: w / 2 - (n.x + 50) * s.k };
      };
      const active = computed(() => over.value || (p.map.nodes.some(n => n.name === p.chosen) ? p.chosen : null));
      const lit = e => !!active.value && (e.from === active.value || e.to === active.value);
      const near = n => n === active.value || p.map.edges.some(e => lit(e) && (e.from === n || e.to === n));
      watch(() => p.map, () => nextTick(() => { if (!touched) fit(); }));
      onMounted(() => { fit(); watcher = new ResizeObserver(() => { if (!touched) fit(); }); watcher.observe(svg.value); setTimeout(() => { first.value = false; }, 1100 + 300 * Math.max(0, ...p.map.nodes.map(n => n.step))); });
      onBeforeUnmount(() => watcher && watcher.disconnect());
      return { svg, v, over, drag, moved, first, high, fit, zoom, down, move, up, wheel, seen, active, lit, near, clip };
    },
  };

  /* ---------- lists ---------- */
  const TTable = {
    props: ['rows', 'cols'],
    template: `<div class="overflow-x-auto"><table class="table"><thead><tr>
        <th v-for="c in cols" :key="c.k" :class="c.num && 'text-right'" :aria-sort="sort === c.k ? (down ? 'descending' : 'ascending') : 'none'"><button @click="by(c.k)">{{ c.label }}<span v-if="sort === c.k"> {{ down ? '↓' : '↑' }}</span></button></th></tr></thead>
      <tbody><tr v-for="(r, i) in sorted" :key="i"><td v-for="c in cols" :key="c.k" :class="[c.num && 'text-right tabular-nums', c.mono && 'mono', c.wide && 'min-w-64']"><slot :name="c.k" :r="r">{{ show(r[c.k]) }}</slot></td></tr></tbody></table>
      <p v-if="!rows.length" class="py-6 text-dim">Nothing matches.</p></div>`,
    setup(p) {
      const sort = ref(null), down = ref(false);
      const by = k => { if (sort.value === k) down.value = !down.value; else { sort.value = k; down.value = false; } };
      const show = v => Array.isArray(v) ? v.join(', ') : typeof v === 'number' ? num(v) : v;
      const sorted = computed(() => {
        if (!sort.value) return p.rows;
        const k = sort.value, text = v => Array.isArray(v) ? v.join() : String(v ?? '');
        const out = p.rows.slice().sort((a, b) => typeof a[k] === 'number' ? a[k] - b[k] : text(a[k]).localeCompare(text(b[k])));
        return down.value ? out.reverse() : out;
      });
      return { sort, down, by, show, sorted };
    },
  };
  const LEVELS = [{ id: 'FIX', name: 'Fix', icon: '✕' }, { id: 'LOOK', name: 'Worth a look', icon: '!' }, { id: 'NOTE', name: 'Good to know', icon: 'i' }];
  // the command with the details, when the fix itself isn't one
  const DETAILS = { Release: 'config:show', Ads: 'list:keys', Container: 'list:bindings', Routes: 'route:list', Modules: 'list:modules', Events: 'check:events', Languages: 'check:strings', Code: 'stats' };
  const issueCmd = i => i.fix.startsWith('artisan ') ? i.fix.slice(8) : i.area === 'Ads' && i.what.includes('placement') ? 'list:placements' : DETAILS[i.area];
  /** Every issue, with a ? that opens how to fix it. brief: only what it is. */
  const IssueList = {
    props: { items: Array, brief: Boolean, open: String }, emits: ['fix', 'prompt'], components: { CopyPath, Cmd, CopyPrompt },
    template: `<ul><li v-for="i in items" :key="i.id" class="issue" :class="{ on: open === 'fix:' + i.id, brief }"><span class="sign" :class="i.level" :title="l(i).name">{{ l(i).icon }}</span>
      <div class="min-w-0 flex-1"><p :class="brief ? 'line-clamp-2' : 'font-medium'">{{ i.what }}</p><p v-if="!brief && !i.fix.startsWith('artisan ')" class="text-dim">{{ i.fix }}</p>
      <div v-if="!brief" class="mt-1.5 flex flex-wrap items-center gap-x-4 gap-y-1"><cmd v-if="cmdOf(i)" :c="cmdOf(i)" what="The details"></cmd><copy-prompt v-if="i.prompt" :aria-label="'Copy a prompt for your AI agent: ' + i.what" @go="$emit('prompt', i)"></copy-prompt><copy-path v-if="i.where" :path="i.where"></copy-path></div></div>
      <button class="ask" :class="i.level" :aria-expanded="open === 'fix:' + i.id" :aria-label="'How to fix: ' + i.what" title="How to fix it" @click="$emit('fix', i)">?</button></li></ul>`,
    setup: () => ({ l: i => LEVELS.find(x => x.id === i.level), cmdOf: issueCmd }),
  };

  /* ---------- a window on the code: the old line, the new one, and what is around them ---------- */
  const WORDS = { kt: /^(package|import|class|object|interface|fun|val|var|const|override|private|internal|public|protected|suspend|return|if|else|when|for|while|by|get|set|true|false|null|this|in|is|opens|needs|behind|onlyWhen|implementation|api|include)$/ };
  const TOKENS = { kt: /(\/\/.*$|\/\*.*?\*\/|"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|\b\d[\w.]*\b|[A-Za-z_]\w*)/, xml: /(<!--.*?-->|"[^"]*"|<\/?[\w-]+|\/?>)/, md: /(`[^`]*`|^#+ .*$)/ };
  const tokens = (text, lang) => text.split(TOKENS[lang] || /(?!)/).filter(Boolean).map(t => [t,
    /^(\/\/|\/\*|<!--)/.test(t) ? 'cm' : /^["'`]/.test(t) ? 'st' : lang === 'xml' ? (/^(<|\/?>)/.test(t) ? 'kw' : '') : lang === 'md' ? (t[0] === '#' ? 'kw' : '') : WORDS.kt.test(t) ? 'kw' : /^\d/.test(t) ? 'nu' : /^[A-Z]/.test(t) ? 'ty' : '']);
  /** The part of a line that differs from the other one: [from, to]. */
  const changed = (a, b) => {
    let s = 0, e = 0;
    while (s < a.length && s < b.length && a[s] === b[s]) s++;
    while (e < a.length - s && e < b.length - s && a[a.length - 1 - e] === b[b.length - 1 - e]) e++;
    // whole words: true and false share an e
    const word = c => /\w/.test(c || '');
    while (s > 0 && word(a[s - 1])) s--;
    while (e > 0 && word(a[a.length - e])) e--;
    return [s, a.length - e];
  };
  const langOf = file => /\.md$/.test(file) ? 'md' : /\.xml$/.test(file) ? 'xml' : 'kt';
  /** A line as coloured pieces. mark: [from, to] gets the class cls too. */
  const coloured = (text, lang, mark, cls) => {
    let at = 0; const out = [];
    for (const [t, c] of tokens(text, lang)) {
      const cuts = [0, t.length]; if (mark) mark.forEach(m => { if (m > at && m < at + t.length) cuts.push(m - at); });
      cuts.sort((a, b) => a - b);
      for (let i = 1; i < cuts.length; i++) if (cuts[i] > cuts[i - 1]) out.push(h('span', { class: [c, mark && at + cuts[i - 1] >= mark[0] && at + cuts[i] <= mark[1] && cls] }, t.slice(cuts[i - 1], cuts[i])));
      at += t.length;
    }
    return out;
  };
  const CodeView = {
    props: { step: Object }, components: { CopyPath },
    setup(p) {
      const { done, copy } = useCopy();
      const lang = computed(() => langOf(p.step.file));
      const lines = computed(() => {
        const all = p.step.code, cut = Math.min(...all.filter(l => l.text.trim()).map(l => /^[ \t]*/.exec(l.text)[0].length), 99);
        const pair = new Map();
        for (let i = 0; i < all.length; i++) {
          let a = i; while (a < all.length && all[a].kind === 'OUT') a++;
          let b = a; while (b < all.length && all[b].kind === 'IN') b++;
          if (a > i && b - a === a - i) for (let k = 0; k < a - i; k++) { pair.set(i + k, all[a + k].text); pair.set(a + k, all[i + k].text); }
          if (a > i) i = Math.max(b, a) - 1;
        }
        return all.map((l, i) => {
          const text = l.text.slice(cut), at = l.fill ? l.text.lastIndexOf(l.fill) - cut : -1;
          const mark = at >= 0 ? [at, at + l.fill.length] : pair.has(i) ? changed(text, pair.get(i).slice(cut)) : null;
          return { ...l, text, mark, cls: at >= 0 ? 'fill' : 'chg' };
        });
      });
      const SAY = { OUT: 'old line: ', IN: 'new line: ' };
      return () => {
        const add = p.step.code.filter(l => l.kind === 'IN').map(l => l.text);
        return h('div', { class: 'code' }, [
          h('div', { class: 'code-top' }, [
            p.step.file ? h(CopyPath, { path: p.step.file + (p.step.line ? ':' + p.step.line : ''), short: true }) : h('span', { class: 'text-dim' }, 'In your screen'),
            add.length ? h('button', { class: 'btn', onClick: () => copy(add.join('\n')) }, done.value ? 'Copied' : add.length > 1 ? 'Copy the new lines' : 'Copy the new line') : null]),
          h('div', { class: 'code-in', tabindex: 0, role: 'group', 'aria-label': 'The code to change' }, h('div', { class: 'code-lines' }, lines.value.map(l => l.kind === 'GAP' ? h('div', { class: 'ln GAP', 'aria-hidden': true }, '...') :
            h('div', { class: ['ln', l.kind] }, [h('i', l.n || ''), h('b', { 'aria-hidden': true }, l.kind === 'OUT' ? '-' : l.kind === 'IN' ? '+' : ''), SAY[l.kind] ? h('span', { class: 'sr-only' }, SAY[l.kind]) : null, h('code', coloured(l.text, lang.value, l.mark, l.cls)), l.note ? h('em', l.note) : null])))),
        ]);
      };
    },
  };
  /* ---------- the change, played in an editor like Android Studio: find the file, go to the line, type ---------- */
  /** The folders down to a file, the way the Project view shows them: packages on one row. */
  const treeOf = (root, file) => {
    const m = /^(.*?)\/?(src\/\w+\/(?:java|kotlin))\/(.+)\/([^/]+)$/.exec(file);
    const names = m ? [...m[1].split('/').filter(Boolean), ...m[2].split('/'), m[3].replace(/\//g, '.'), m[4]] : file.split('/');
    return [root, ...names].map((name, i, all) => ({ name, deep: i, file: i === all.length - 1 }));
  };
  const Studio = {
    props: { steps: Array, at: Number, root: String }, emits: ['at'], components: { Icon, CodeView },
    template: `<div class="studio" :class="{ still }">
      <div class="st-top"><span class="st-app"><i></i>{{ root }}</span><span class="st-say" :key="say">{{ say }}</span>
        <span class="flex items-center gap-1 ml-auto"><button v-if="!still" class="btn" :aria-label="paused ? 'Play' : 'Pause'" :title="paused ? 'Play' : 'Pause'" @click="paused = !paused"><svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="paused ? 'M7 4.500v15l12.500-7.500z' : 'M6 4.500h4v15H6z M14 4.500h4v15h-4z'"></path></svg></button>
          <span class="seg" role="group" aria-label="How to show it"><button :aria-pressed="!still" @click="mode(false)">Play</button><button :aria-pressed="still" @click="mode(true)">Old and new</button></span></span></div>
      <div v-if="still" class="p-4"><code-view v-if="step.code.length" :step="step"></code-view><p v-else class="text-dim">{{ step.note || step.title }}</p></div>
      <div v-else class="st-body" aria-hidden="true">
        <div class="st-tree"><p class="st-head">Project</p>
          <div v-for="(r, i) in tree" v-show="i < shown" :key="r.name + i" class="st-row" :class="{ on: r.file && picked, leaf: r.file }" :style="{ paddingLeft: .55 + r.deep * .65 + 'rem' }"><svg v-if="!r.file" viewBox="0 0 24 24" class="st-fold"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2"></path></svg><icon :n="r.file ? 'file' : 'folder'"></icon><span class="truncate" :title="r.name">{{ r.name }}</span></div>
          <svg class="st-mouse" :class="{ click: clicking }" :style="{ transform: 'translate(' + mouse.x + 'px,' + mouse.y + 'px)', opacity: mouse.on ? 1 : 0 }" viewBox="0 0 24 24"><path d="M5 2l14 11-6.500 1 3.700 7-3 1.500L9.500 15.500 5 20z"></path></svg></div>
        <div class="st-main"><div class="st-tabs"><span v-if="picked" class="st-tab"><icon n="file"></icon>{{ tab }}<em v-if="finished">✓</em></span></div>
          <div ref="ed" class="st-ed"><template v-if="picked"><div v-for="(l, i) in lines" :key="l.id" class="ln" :class="{ cur: caret.line === i, fresh: l.fresh, MARK: l.mark, GAP: l.gap, sel: l.sel === true }"><template v-if="l.gap">...</template><template v-else><i>{{ step.file ? l.no : '' }}</i><code><paint :l="l" :lang="lang" :caret="caret.line === i ? caret.col : -1"></paint></code><em v-if="l.note && l.mark">{{ l.note }}</em></template></div></template>
            <p v-if="words" class="st-words">{{ words }}</p></div>
          <div v-if="step.command" class="st-term"><p class="st-head">Terminal</p><p class="mono">$ {{ typed }}<span class="st-caret"></span></p></div></div>
      </div></div>`,
    setup(p, { emit }) {
      const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
      const still = ref(calm), paused = ref(false), ed = ref(null), lines = ref([]), caret = ref({ line: -1, col: 0 }), say = ref(''), shown = ref(0), picked = ref(false), finished = ref(false), clicking = ref(false), mouse = ref({ x: 90, y: 230, on: false }), typed = ref(''), words = ref('');
      const step = computed(() => p.steps[p.at] || { code: [], title: '', file: '', note: '' });
      const lang = computed(() => langOf(step.value.file)), tab = computed(() => step.value.file ? base(step.value.file) : 'Your screen');
      const tree = computed(() => step.value.command ? [] : treeOf(p.root, step.value.file || 'Your screen'));
      let run = 0;
      const STOP = {};
      const sleep = async ms => { const mine = run; for (let left = ms; left > 0;) { await new Promise(r => setTimeout(r, Math.min(left, 60))); if (mine !== run) throw STOP; if (!paused.value) left -= 60; } };
      const seat = () => nextTick(() => { // keep the caret in the window
        const c = ed.value && ed.value.querySelector('.st-caret, .cur'); if (!c) return;
        const a = c.getBoundingClientRect(), b = ed.value.getBoundingClientRect(), one = c.classList.contains('st-caret');
        if (a.top < b.top + 30) ed.value.scrollTop -= b.top + 60 - a.top; else if (a.bottom > b.bottom - 40) ed.value.scrollTop += a.bottom - b.bottom + 90;
        if (one && a.right > b.right - 30) ed.value.scrollLeft += a.right - b.right + 120; else if (one && a.left < b.left + 60) ed.value.scrollLeft = 0;
      });
      const number = () => { let last = 0, more = 0, gone = 0; for (const l of lines.value) { if (l.gap) continue; if (l.n) { gone = l.cut || 0; last = l.n + more - gone; } else { last++; more++; } l.no = last; } };
      /** The step's lines before the change, and what to do to them: { at: the line's id, out: [ids], put: [lines] }. */
      const plan = code => {
        const cut = Math.min(...code.filter(l => l.text.trim()).map(l => /^[ \t]*/.exec(l.text)[0].length), 99), start = [], jobs = [];
        let after = null;
        for (let i = 0; i < code.length;) {
          const outs = [], ins = [];
          while (i < code.length && code[i].kind === 'OUT') outs.push(i++);
          while (i < code.length && code[i].kind === 'IN') ins.push(i++);
          outs.forEach(k => start.push({ id: k, n: code[k].n, text: code[k].text.slice(cut) }));
          if (outs.length || ins.length) { jobs.push({ after, out: outs, put: ins.map(k => ({ id: k, text: code[k].text.slice(cut), fill: code[k].fill })) }); if (outs.length) after = outs[outs.length - 1]; continue; }
          const l = code[i]; start.push({ id: i, n: l.n, text: l.text.slice(cut), gap: l.kind === 'GAP', mark: false, look: l.kind === 'MARK', note: l.note }); if (l.kind !== 'GAP') after = i; i++;
        }
        return { start, jobs };
      };
      const find = id => lines.value.findIndex(l => l.id === id);
      const type = async (l, from, text, quick) => { // text goes in at from, a few letters at a time
        const head = l.text.slice(0, from), tail = l.text.slice(from), size = quick ? text.length : Math.max(1, Math.ceil(text.length / 34));
        for (let k = size; ; k += size) { const t = text.slice(0, k); l.text = head + t + tail; caret.value = { line: find(l.id), col: from + t.length }; seat(); await sleep(quick ? 40 : 45); if (k >= text.length) break; }
      };
      const short = t => t.length <= 24 ? t : t.slice(0, 22) + '...';
      const play = async () => {
        const mine = ++run, s = step.value;
        try {
          lines.value = []; caret.value = { line: -1, col: 0 }; shown.value = 0; picked.value = finished.value = clicking.value = false; typed.value = words.value = ''; mouse.value = { x: 150, y: 250, on: false };
          if (ed.value) ed.value.scrollTop = ed.value.scrollLeft = 0;
          if (s.command) {
            say.value = 'Run it in the terminal'; await sleep(700);
            const t = 'artisan ' + s.command; for (let k = 1; k <= t.length; k++) { typed.value = t.slice(0, k); await sleep(55); }
          } else if (!s.code.length && !s.file) { say.value = s.title; words.value = s.note; await sleep(3500); }
          else {
            const { start, jobs } = plan(s.code), rows = tree.value.length;
            say.value = s.file ? 'Open ' + tab.value : 'Open your screen';
            for (let k = 1; k <= rows; k++) { shown.value = k; await sleep(75); }
            mouse.value.on = true; await sleep(120);
            await nextTick(); const row = ed.value.closest('.st-body').querySelector('.st-row.leaf'); mouse.value = { x: Math.min(row.offsetLeft + 60 + tree.value[rows - 1].deep * 8, 190), y: row.offsetTop + 10, on: true }; await sleep(720);
            clicking.value = true; await sleep(180); clicking.value = false; picked.value = true;
            lines.value = start; number(); await sleep(550); mouse.value.on = false;
            if (start.some(l => l.look)) {
              say.value = 'Look at ' + (start.filter(l => l.look).length === 1 ? 'line ' + start.find(l => l.look).n : 'these lines');
              for (const l of lines.value) if (l.look) { l.mark = true; caret.value = { line: find(l.id), col: 0 }; seat(); await sleep(500); }
            } else if (!jobs.length) { say.value = s.title; words.value = s.note; await sleep(2500); }
            for (let j = 0; j < jobs.length; j++) {
              const { after, out, put } = jobs[j], quick = j > 1;
              if (!quick) {
                const first = out.length ? find(out[0]) : Math.max(0, after == null ? 0 : find(after));
                if (lines.value[first]) { caret.value = { line: first, col: out.length ? lines.value[first].text.length : lines.value[first].text.length }; seat(); if (s.file) say.value = 'Go to line ' + lines.value[first].no; await sleep(750); }
              }
              if (out.length && out.length === put.length) for (let k = 0; k < out.length; k++) { // the part that differs is selected, then typed over
                const l = lines.value[find(out[k])], a = changed(l.text, put[k].text), b = changed(put[k].text, l.text), old = l.text.slice(a[0], a[1]), now = put[k].text.slice(b[0], b[1]);
                say.value = put[k].fill ? 'Type your own value here' : old && now ? short(old) + ' becomes ' + short(now) : now ? 'Type ' + short(now) : 'Take out ' + short(old);
                caret.value = { line: find(l.id), col: a[1] }; if (old) { l.sel = a; seat(); await sleep(quick ? 60 : 800); }
                l.sel = null; l.text = l.text.slice(0, a[0]) + l.text.slice(a[1]); await type(l, a[0], now, quick); l.fresh = true;
                if (put[k].fill) l.fill = put[k].fill;
              } else {
                if (out.length) {
                  say.value = out.length === 1 ? 'Delete line ' + lines.value[find(out[0])].no : 'Delete these ' + out.length + ' lines';
                  out.forEach(id => { lines.value[find(id)].sel = true; }); await sleep(quick ? 130 : 1100);
                  const n = out.length; let past = false; lines.value.forEach(l => { if (l.id === out[n - 1]) past = true; else if (past) l.cut = (l.cut || 0) + n; });
                  lines.value = lines.value.filter(l => !out.includes(l.id)); number(); caret.value = { line: -1, col: 0 }; await sleep(quick ? 40 : 350);
                }
                let place = after == null ? 0 : find(after) + 1;
                for (let k = 0; k < put.length; k++) {
                  if (!quick && k < 2) say.value = put.length === 1 ? 'Add this line' : 'Add these ' + put.length + ' lines';
                  lines.value.splice(place, 0, { id: put[k].id, text: '', fresh: true }); number(); await type(lines.value[place], 0, put[k].text, quick || k > 1); lines.value[place].fill = put[k].fill; place++;
                }
              }
              await sleep(quick ? 60 : 350);
            }
            if (jobs.length) { caret.value = { line: -1, col: 0 }; ed.value.scrollLeft = 0; finished.value = true; say.value = 'Done'; }
          }
          await sleep(3000);
          if (p.steps.length > 1) emit('at', (p.at + 1) % p.steps.length); else play();
        } catch (e) { if (e !== STOP) throw e; }
      };
      const mode = v => { still.value = v; if (v) run++; else { paused.value = false; nextTick(play); } };
      watch(() => [p.at, p.steps], ([a, s], [b, t]) => { if (!still.value && (a !== b || JSON.stringify(s) !== JSON.stringify(t))) nextTick(play); });
      onMounted(() => { if (!still.value) play(); });
      onBeforeUnmount(() => { run++; });
      return { still, paused, ed, lines, caret, say, shown, picked, finished, clicking, mouse, typed, words, step, lang, tab, tree, mode };
    },
  };
  /** A line of the editor: coloured, with what is selected and where the caret is. */
  Studio.components.Paint = (p => {
    const { l, lang, caret } = p, mark = Array.isArray(l.sel) ? l.sel : l.fill && l.text.includes(l.fill) ? [l.text.lastIndexOf(l.fill), l.text.lastIndexOf(l.fill) + l.fill.length] : null, cls = Array.isArray(l.sel) ? 'picked' : 'fill';
    if (caret < 0) return coloured(l.text, lang, mark, cls);
    const cut = (from, to) => mark && mark[0] < to && mark[1] > from ? [Math.max(mark[0], from) - from, Math.min(mark[1], to) - from] : null;
    return [...coloured(l.text.slice(0, caret), lang, cut(0, caret), cls), h('span', { class: 'st-caret' }), ...coloured(l.text.slice(caret), lang, cut(caret, l.text.length), cls)];
  });
  Studio.components.Paint.props = ['l', 'lang', 'caret'];
  /** Rows of { name, n, note, miss }: miss is the part of n that needs a look. */
  const Bars = {
    props: { rows: Array, unit: String, pick: Function },
    template: `<div class="grid grid-cols-[minmax(6rem,max-content)_1fr] gap-x-4 gap-y-2 items-center"><template v-for="r in rows" :key="r.path || r.name">
      <component :is="pick ? 'button' : 'span'" class="mono truncate max-w-60 text-left" :class="pick && 'link'" :title="r.path || r.name" @click="pick && pick(r)">{{ r.name }}</component>
      <span class="flex items-center gap-2 min-w-0" :title="r.name + ': ' + num(r.n) + ' ' + (unit || '')"><span class="flex gap-[2px]" :style="{ width: r.n / max * 72 + '%' }"><span v-if="r.n - (r.miss || 0)" class="track" :style="{ flex: r.n - (r.miss || 0) }"></span><span v-if="r.miss" class="track" :style="{ flex: r.miss, background: 'var(--warn)' }"></span></span><span class="tabular-nums whitespace-nowrap">{{ num(r.n) }}<span v-if="r.miss" class="text-warn">, ! {{ r.miss === r.n ? 'all' : r.miss }}</span></span></span></template></div>`,
    setup: p => ({ num, max: computed(() => Math.max(1, ...p.rows.map(r => r.n))) }),
  };
  /** A part of a whole, as a ring. */
  const Ring = {
    props: { part: Number, all: Number, label: String },
    template: `<svg viewBox="0 0 120 120" class="w-32 h-32 shrink-0" role="img" :aria-label="part + ' of ' + all + ' ' + label"><circle cx="60" cy="60" r="50" fill="none" stroke="var(--edge)" stroke-width="13" opacity=".45"></circle>
      <circle v-if="part" cx="60" cy="60" r="50" fill="none" stroke="var(--c)" stroke-width="13" stroke-linecap="round" pathLength="100" :stroke-dasharray="Math.max(1, part / (all || 1) * 100 - (part < all ? 4 : 0)) + ' 100'" transform="rotate(-90 60 60)"></circle>
      <text x="60" y="62" text-anchor="middle" style="font:650 25px var(--sans);fill:var(--ink)">{{ part }}/{{ all }}</text><text x="60" y="79" text-anchor="middle" style="font:500 11.5px var(--sans);fill:var(--dim)">{{ label }}</text></svg>`,
  };
  /** Code size as blocks. The names of the small ones are in their tooltip and in the table. */
  const Treemap = {
    props: { items: Array, ratio: { type: Number, default: .45 }, pick: Function },
    template: `<div ref="box" class="relative w-full" :style="{ height: H + 'px' }"><button v-for="b in blocks" :key="b.name" class="absolute overflow-hidden text-left rounded-lg hover:brightness-95" :title="b.name + ': ' + num(b.n) + ' lines'" :aria-label="b.name + ', ' + num(b.n) + ' lines'"
      :style="{ left: b.x + 'px', top: b.y + 'px', width: Math.max(1, b.w - 3) + 'px', height: Math.max(1, b.h - 3) + 'px', background: 'color-mix(in oklab, var(--c) ' + b.tone + '%, var(--panel))' }" @click="pick(b.name)">
      <span v-if="b.w > 76 && b.h > 44" class="block px-2.5 py-2 leading-tight"><span class="block font-semibold truncate">{{ b.label }}</span><span class="tabular-nums" style="font-size:.78rem">{{ num(b.n) }}</span></span></button></div>`,
    setup(p) {
      const box = ref(null), W = ref(600), H = computed(() => Math.max(190, Math.round(W.value * p.ratio)));
      let o;
      onMounted(() => { W.value = box.value.clientWidth; o = new ResizeObserver(() => { if (box.value) W.value = box.value.clientWidth; }); o.observe(box.value); });
      onBeforeUnmount(() => o && o.disconnect());
      return { box, H, num, blocks: computed(() => GRAPH.treemap(p.items, W.value, H.value)) };
    },
  };

  window.UI = { num, base, kindOf, copyText, LEVELS, issueCmd, parts: { Icon, CopyPath, Cmd, CopyPrompt, Term, Phone, AppMap, TTable, IssueList, CodeView, Studio, Bars, Ring, Treemap } };
})();
