/* Live demos on the Animation page (docs/content/basics/animation.md).
   Two showcases built here, plus the smaller demos in the page's HTML:
   - Scenes  (.ad-scenes): a phone plays real app moments; the code line that runs lights up.
   - Studio  (.ad-studio): every call of the module on a live app screen, with its parameters as controls and
     the Kotlin written as you change them.
   Every effect uses the :core:foundation:anim module's own Duration and Ease values and keyframes, so what you see
   is what the app does. The switches bar acts like ANIM_SPEED and ENABLE_ANIMATIONS: off lands every demo on its end
   state at once, like the module. Plain DOM, no library. */
(() => {
  const D = { QUICK: 150, SHORT: 250, MEDIUM: 350, LONG: 500, STAGGER: 40 };
  const CURVE = {
    STANDARD: [0.2, 0, 0, 1], EMPHASIZED: [0.4, 0, 0.2, 1], DECELERATE: [0.33, 1, 0.68, 1],
    ACCELERATE: [0.32, 0, 0.67, 0], OVERSHOOT: [0.34, 1.56, 0.64, 1], LINEAR: [0, 0, 1, 1],
    SCREEN: [0.4, 0, 0.2, 1], // @android:interpolator/fast_out_slow_in, used by res/anim
  };
  const css = name => `cubic-bezier(${CURVE[name].join(',')})`;
  const tok = t => (typeof t === 'number' ? t : D[t] ?? +t);

  let speed = 1;
  let off = false;
  const reduced = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  const isOff = () => off || reduced();
  const ms = d => (isOff() ? 0 : d * speed);
  const sleep = d => new Promise(r => setTimeout(r, d));
  const wait = d => sleep(ms(d));
  const esc = s => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  const kt = code => (window.hljs ? hljs.highlight(code, { language: 'kotlin' }).value : esc(code));

  /* cubic-bezier as a function, for values the browser can't animate itself (count-up, progress) */
  function bezier([x1, y1, x2, y2]) {
    const cx = 3 * x1, bx = 3 * (x2 - x1) - cx, ax = 1 - cx - bx;
    const cy = 3 * y1, by = 3 * (y2 - y1) - cy, ay = 1 - cy - by;
    const X = t => ((ax * t + bx) * t + cx) * t, Y = t => ((ay * t + by) * t + cy) * t, dX = t => (3 * ax * t + 2 * bx) * t + cx;
    return x => {
      if (x <= 0) return 0;
      if (x >= 1) return 1;
      let t = x;
      for (let i = 0; i < 8; i++) { const e = X(t) - x, d = dX(t); if (Math.abs(e) < 1e-5 || Math.abs(d) < 1e-6) break; t -= e / d; }
      return Y(t);
    };
  }

  /* view.tween(spec) { f -> }: 0..1 on the frame clock; off = one call with 1 */
  const tweens = new WeakMap();
  function tween(key, d, ease, update) {
    cancelAnimationFrame(tweens.get(key));
    return new Promise(done => {
      const total = ms(d);
      if (!total) { update(1); done(); return; }
      const curve = bezier(CURVE[ease]);
      const t0 = performance.now();
      const step = now => {
        const f = Math.min(1, (now - t0) / total);
        update(curve(f));
        if (f < 1) tweens.set(key, requestAnimationFrame(step)); else done();
      };
      tweens.set(key, requestAnimationFrame(step));
    });
  }

  /* play(effect, spec): one running animation per element, a new one replaces it ("no stacking") */
  function play(el, frames, { d = D.SHORT, ease = 'STANDARD', delay = 0, iter = 1, dir = 'normal', fill = 'both' } = {}) {
    if (!el) return null;
    el.getAnimations().forEach(a => a.cancel());
    return el.animate(frames, {
      duration: ms(d), delay: isOff() ? 0 : delay * speed, easing: css(ease),
      iterations: isOff() ? 1 : iter, direction: dir, fill,
    });
  }
  const finished = a => (a ? a.finished.catch(() => {}) : Promise.resolve());
  const still = el => el && el.getAnimations().forEach(a => a.cancel());
  /* An exit leaves the demo empty: bring the view back quietly after a beat, so it can be played again */
  function exit(el, frames, d, ease = 'ACCELERATE') {
    const a = play(el, frames, { d, ease });
    setTimeout(() => still(el), Math.max(1000, ms(d) + 900));
    return a;
  }
  const edgeXY = (edge, n) => ({ TOP: [0, -n], BOTTOM: [0, n], START: [-n, 0], END: [n, 0] })[edge];
  const ENTRANCE = {
    FADE: [{ opacity: 0 }, { opacity: 1 }],
    SLIDE_UP: [{ opacity: 0, transform: 'translateY(16px)' }, { opacity: 1, transform: 'none' }],
    SLIDE_START: [{ opacity: 0, transform: 'translateX(16px)' }, { opacity: 1, transform: 'none' }],
    POP: [{ opacity: 0, transform: 'scale(.85)' }, { opacity: 1, transform: 'scale(1)' }],
    ZOOM: [{ opacity: 0, transform: 'scale(.96)' }, { opacity: 1, transform: 'scale(1)' }],
  };

  /* reveal / conceal: a circle from a point (the tap, else the centre) */
  function circle(el, show, e, d = D.MEDIUM) {
    const r = el.getBoundingClientRect();
    const x = e && e.clientX ? e.clientX - r.left : r.width / 2;
    const y = e && e.clientY ? e.clientY - r.top : r.height / 2;
    const big = Math.hypot(Math.max(x, r.width - x), Math.max(y, r.height - y));
    const frames = [{ clipPath: `circle(0px at ${x}px ${y}px)` }, { clipPath: `circle(${big}px at ${x}px ${y}px)` }];
    return show ? play(el, frames, { d, ease: 'EMPHASIZED' }) : exit(el, frames.reverse(), d, 'EMPHASIZED');
  }

  /* ---------- the module's calls, with their parameters ---------- */
  const A = {
    fadeIn: (el, p) => play(el, [{ opacity: 0 }, { opacity: 1 }], { d: tok(p.duration), ease: 'DECELERATE' }),
    fadeOut: (el, p) => exit(el, [{ opacity: 1 }, { opacity: 0 }], tok(p.duration)),
    slideIn: (el, p) => { const [x, y] = edgeXY(p.from, p.distanceDp); return play(el, [{ opacity: 0, transform: `translate(${x}px,${y}px)` }, { opacity: 1, transform: 'none' }], { d: tok(p.duration) }); },
    slideOut: (el, p) => { const [x, y] = edgeXY(p.to, p.distanceDp); return exit(el, [{ opacity: 1, transform: 'none' }, { opacity: 0, transform: `translate(${x}px,${y}px)` }], tok(p.duration)); },
    popIn: (el, p) => play(el, [{ opacity: 0, transform: `scale(${p.fromScale})` }, { opacity: 1, transform: 'scale(1)' }], { d: tok(p.duration), ease: 'OVERSHOOT' }),
    popOut: (el, p) => exit(el, [{ opacity: 1, transform: 'scale(1)' }, { opacity: 0, transform: 'scale(.6)' }], tok(p.duration)),
    reveal: (el, p, e) => circle(el, true, e, tok(p.duration)),
    conceal: (el, p, e) => circle(el, false, e, tok(p.duration)),
    enter: (el, p) => play(el, ENTRANCE[p.entrance], { d: tok(p.duration) }),
    pulse: (el, p) => play(el, [1, p.scale, 1].map(s => ({ transform: `scale(${s})` })), { d: tok(p.duration), iter: p.times }),
    shake: (el, p) => {
      if (p.haptic) buzz(el);
      return play(el, [0, -1, 1, -0.7, 0.7, -0.35, 0.35, 0].map(k => ({ transform: `translateX(${k * p.distanceDp}px)` })), { d: tok(p.duration), ease: 'LINEAR' });
    },
    wiggle: (el, p) => play(el, [0, -1, 1, -0.6, 0.6, 0].map(k => ({ transform: `rotate(${k * p.degrees}deg)` })), { d: tok(p.duration), ease: 'LINEAR', iter: p.times }),
    bounce: (el, p) => play(el, [0, -1, 0, -0.4, 0].map(k => ({ transform: `translateY(${k * p.heightDp}px)` })), { d: tok(p.duration), iter: p.times }),
    heartbeat: (el, p) => play(el, [1, 1.18, 1, 1.12, 1].map(s => ({ transform: `scale(${s})` })), { d: D.LONG + D.QUICK, iter: p.times }),
    nudge: (el, p) => { const [x, y] = edgeXY(p.edge, p.distanceDp); return play(el, [{ transform: 'none' }, { transform: `translate(${x}px,${y}px)` }, { transform: 'none' }], { d: D.MEDIUM + D.QUICK, iter: p.times }); },
    jelly: el => play(el, [[1, 1], [1.25, 0.75], [0.85, 1.15], [1.1, 0.9], [0.95, 1.05], [1, 1]].map(([x, y]) => ({ transform: `scale(${x},${y})` })), { d: D.LONG, ease: 'LINEAR' }),
    press: (el, bounce) => play(el, bounce
      ? [{ transform: 'scale(1)' }, { transform: 'scale(.92)', offset: 0.3 }, { transform: 'scale(1.04)', offset: 0.7 }, { transform: 'scale(1)' }]
      : [{ transform: 'scale(1)' }, { transform: 'scale(.95)', offset: 0.35 }, { transform: 'scale(1)' }], { d: bounce ? 420 : 300 }),
  };

  /* shake(haptic = true): the phone buzzes */
  function buzz(el) {
    const phone = el.closest('.md-phone');
    if (!phone) return;
    play(phone, [0, -1.5, 1.5, -1.5, 1.5, 0].map(x => ({ transform: `translateX(${x}px)` })), { d: 220, ease: 'LINEAR', fill: 'none' });
    const tag = phone.querySelector('.md-haptic');
    if (tag) play(tag, [{ opacity: 0, transform: 'translate(-50%,-4px)' }, { opacity: 1, transform: 'translate(-50%,0)', offset: 0.2 }, { opacity: 1, offset: 0.8 }, { opacity: 0 }], { d: 900, fill: 'none' });
  }

  /* ---------- loops: spin, breathe, float, blink; stop() lands at rest ---------- */
  const LOOP = {
    spin: (period = 1000) => [[{ transform: 'rotate(0)' }, { transform: 'rotate(360deg)' }], { d: +period, ease: 'LINEAR', dir: 'normal' }],
    breathe: (s = 1.06) => [[{ transform: 'scale(1)' }, { transform: `scale(${s})` }], { d: 800 }],
    float: (h = 6) => [[{ transform: 'translateY(0)' }, { transform: `translateY(${-h}px)` }], { d: 1000 }],
    blink: (a = 0.3) => [[{ opacity: 1 }, { opacity: a }], { d: 500 }],
    sweep: () => [[{ transform: 'rotate(0)' }, { transform: 'rotate(360deg)' }], { d: 1600, ease: 'LINEAR', dir: 'normal' }],
    ring: () => [[{ opacity: 0.9, transform: 'scale(.2)' }, { opacity: 0, transform: 'scale(1)' }], { d: 1600, ease: 'LINEAR', dir: 'normal' }],
    hint: () => [[{ opacity: 0.9, transform: 'scale(.6)' }, { opacity: 0, transform: 'scale(1.6)' }], { d: 1200, ease: 'DECELERATE', dir: 'normal' }],
  };
  function loop(el, name, arg, delay = 0) {
    still(el);
    if (isOff() || !el) return null; // ANIM_LOOPS / off: it stands still at rest
    const [frames, o] = LOOP[name](arg);
    return el.animate(frames, { duration: o.d * speed, delay: delay * speed, easing: css(o.ease || 'STANDARD'), iterations: Infinity, direction: o.dir || 'alternate' });
  }
  function startLoops(root) {
    root.querySelectorAll('[data-loop]').forEach(el => {
      const rings = el.dataset.loop === 'ring' ? +el.dataset.rings || 1 : 0;
      loop(el, el.dataset.loop, undefined, rings ? (1600 / rings) * (+el.dataset.i || 0) : 0);
    });
  }

  /* ---------- values ---------- */
  const fmt = n => Math.round(n).toLocaleString('en-US');
  const num = el => +String(el.textContent).replace(/[^\d.-]/g, '') || 0;
  function countTo(el, to, { from = num(el), d = D.LONG * 2, format = fmt } = {}) {
    return tween(el, d, 'STANDARD', f => (el.textContent = format(from + (to - from) * f)));
  }
  function typewriter(el, text, perChar = 35) {
    return tween(el, perChar * text.length, 'LINEAR', f => (el.textContent = text.slice(0, Math.round(text.length * f))));
  }
  function progressTo(el, to, label) {
    const from = parseFloat(el.style.width) || 0;
    return tween(el, D.MEDIUM, 'STANDARD', f => {
      const v = from + (to - from) * f;
      el.style.width = `${v}%`;
      if (label) label.textContent = `${Math.round(v)}%`;
    });
  }
  async function swapText(el, text, d = D.SHORT) {
    await finished(play(el, [{ opacity: 1 }, { opacity: 0 }], { d: d / 2 }));
    el.textContent = text;
    return play(el, [{ opacity: 0 }, { opacity: 1 }], { d: d / 2 });
  }
  function stagger(list, entrance = 'SLIDE_UP', max = 14, d = D.SHORT) {
    [...list.children].forEach((c, i) => play(c, ENTRANCE[entrance], { d, delay: Math.min(i, max) * D.STAGGER }));
  }
  function showState(area, state) {
    area.querySelectorAll('[data-panel]').forEach(p => {
      const on = p.dataset.panel === state;
      if (on === p.classList.contains('is-shown')) return;
      p.classList.toggle('is-shown', on);
      play(p, on ? [{ opacity: 0 }, { opacity: 1 }] : [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT });
    });
  }

  /* ---------- the spotlight: shared by the tour section and the First run scene ---------- */
  function spotlight(screen, target, { title, text, circle: round, hint, step, steps }) {
    const spot = screen.querySelector('.ad-spot'), bubble = screen.querySelector('.ad-bubble'), tap = screen.querySelector('.ad-taphint');
    if (!target) {
      play(spot, [{ opacity: getComputedStyle(spot).opacity }, { opacity: 0 }], { d: D.SHORT });
      bubble.classList.remove('is-shown');
      tap.classList.remove('is-shown');
      screen.classList.remove('is-touring');
      return;
    }
    const sr = screen.getBoundingClientRect(), r = target.getBoundingClientRect();
    const pad = 6, size = Math.max(r.width, r.height) + pad * 2;
    const box = round
      ? { left: r.left - sr.left + r.width / 2 - size / 2, top: r.top - sr.top + r.height / 2 - size / 2, width: size, height: size, radius: '9999px' }
      : { left: r.left - sr.left - pad, top: r.top - sr.top - pad, width: r.width + pad * 2, height: r.height + pad * 2, radius: '12px' };
    const to = { left: `${box.left}px`, top: `${box.top}px`, width: `${box.width}px`, height: `${box.height}px`, borderRadius: box.radius };
    const first = !screen.classList.contains('is-touring');
    screen.classList.add('is-touring');
    const cs = getComputedStyle(spot);
    const from = first ? { ...to, opacity: 0 } : { left: cs.left, top: cs.top, width: cs.width, height: cs.height, borderRadius: cs.borderRadius, opacity: 1 };
    play(spot, [from, { ...to, opacity: 1 }], { d: D.MEDIUM, ease: 'EMPHASIZED' });
    bubble.querySelector('b').textContent = title;
    bubble.querySelector('span').textContent = text;
    bubble.querySelector('small').textContent = steps ? `${step + 1} / ${steps}` : '';
    const below = box.top + box.height + 10;
    bubble.style.top = below + 96 < sr.height ? `${below}px` : `${Math.max(8, box.top - 104)}px`;
    bubble.classList.add('is-shown');
    play(bubble, [{ opacity: 0, transform: 'translateY(6px)' }, { opacity: 1, transform: 'none' }], { d: D.SHORT, delay: D.QUICK });
    tap.classList.toggle('is-shown', !!hint);
    tap.style.left = `${box.left + box.width / 2 - 14}px`;
    tap.style.top = `${box.top + box.height / 2 - 14}px`;
    if (hint) loop(tap, 'hint');
  }

  /* ======================================================================================
     The phone: one realistic device, with the app screens the showcases play on
     ====================================================================================== */
  const STATUS = '<div class="md-status"><b>9:41</b><span class="md-island"></span><span class="md-sys"><i></i><i></i><em></em></span></div><div class="md-haptic">📳 haptic</div>';
  const phone = (inner, cls = '') => `<div class="md-phone ${cls}">${STATUS}<div class="md-screen">${inner}</div><div class="md-home"></div></div>`;

  /* The Studio's app: a rewards wallet with one place for every call */
  const STUDIO_SCREEN = `
<div class="md-appbar"><span class="md-greet" data-t="greet">Hi, Riya</span><span class="md-icons">
<span class="md-ico" data-t="theme"><span class="md-xf is-shown">☀️</span><span class="md-xf">🌙</span></span>
<span class="md-ico" data-t="sync">⟳</span><span class="md-ico" data-t="bell">🔔</span>
<span class="md-ico md-cart">🛒<b class="md-badge" data-t="badge">3</b></span></span></div>
<div class="md-balance"><div><small>Coins</small><b data-t="coins">1,200</b></div><span class="md-gift" data-t="gift">🎁</span>
<div class="md-level"><div class="md-track"><i data-t="level" style="width:60%"></i></div><small data-t="levelLabel">60%</small></div></div>
<div class="md-field" data-t="promo"><span>PROMO-2024</span><em>Code expired</em></div>
<div class="md-chips" data-t="chips"><span>All</span><span>Deals</span><span>New</span><span>Saved</span></div>
<div class="md-area" data-t="area">
<div class="md-list is-shown" data-panel="CONTENT" data-t="list">
<div class="md-row"><i>☕</i><span><b>Coffee</b><small>+40 coins</small></span><em data-t="heart">♥</em></div>
<div class="md-row"><i>🎬</i><span><b>Movie night</b><small>+120 coins</small></span><em data-t="more">›</em></div>
<div class="md-row"><i>🛍️</i><span><b>Groceries</b><small>+65 coins</small></span><em>›</em></div>
</div>
<div class="md-panel" data-panel="LOADING"><span class="md-spin"></span><small>Loading</small></div>
<div class="md-panel" data-panel="EMPTY">📭<small>No rewards yet</small></div>
<div class="md-panel" data-panel="ERROR">⚠️<small>Couldn't load. Pull to retry.</small></div>
</div>
<div class="md-offer" data-t="offer"><b>Offer unlocked</b><small>2× coins this weekend</small><span class="md-live" data-t="live">● LIVE</span></div>
<div class="md-snack" data-t="snack">Reward saved <b>UNDO</b></div>
<div class="md-fab" data-t="fab">+</div>`;

  const P = { // parameter kinds: control, Kotlin name, how it prints
    duration: (def) => ({ k: 'duration', type: 'token', def, kotlin: v => `duration = Duration.${v}` }),
    edge: (name, def) => ({ k: name, type: 'edge', def, kotlin: v => `${name === 'edge' ? '' : ''}Edge.${v}`, positional: true }),
    times: (def = 1) => ({ k: 'times', type: 'int', def, min: 1, max: 4, kotlin: v => `times = ${v}` }),
    float: (k, def, min, max, step, unit = 'f') => ({ k, type: 'range', def, min, max, step, kotlin: v => `${k} = ${+(+v).toFixed(2)}${unit}` }),
    bool: (k, def = false) => ({ k, type: 'bool', def, kotlin: v => `${k} = ${v}` }),
    pick: (k, def, opts, kotlin) => ({ k, type: 'pick', def, opts, kotlin }),
    int: (k, def, min, max, step) => ({ k, type: 'range', def, min, max, step, positional: true, kotlin: v => `${v}` }),
  };
  const ENTR = ['FADE', 'SLIDE_UP', 'SLIDE_START', 'POP', 'ZOOM'];

  /* Every call: where it plays, its parameters (with the module's defaults), how it reads in Kotlin */
  const CATALOG = [
    { group: 'Enter and exit', pkg: 'view', items: [
      { id: 'fadeIn', t: 'offer', v: 'offer', params: [P.duration('SHORT')], use: 'Anything that appears: a banner, a hint, a button that becomes available.', run: (el, p) => A.fadeIn(el, p) },
      { id: 'fadeOut', t: 'offer', v: 'offer', params: [P.duration('SHORT'), P.bool('gone', true)], use: 'Anything that goes. gone = false keeps its space (INVISIBLE).', run: (el, p) => A.fadeOut(el, p) },
      { id: 'slideIn', t: 'snack', v: 'snackbar', params: [P.edge('from', 'BOTTOM'), P.float('distanceDp', 24, 8, 80, 4), P.duration('SHORT')], use: 'Bars, snackbars, a panel from its own side. START and END follow RTL.', run: (el, p) => { A.slideIn(el, p); clearTimeout(el._hide); el._hide = setTimeout(() => A.fadeOut(el, { duration: 'SHORT' }), Math.max(1600, ms(1600))); } },
      { id: 'slideOut', t: 'snack', v: 'snackbar', params: [P.edge('to', 'BOTTOM'), P.float('distanceDp', 24, 8, 80, 4), P.duration('SHORT')], use: 'The same, on the way out.', run: (el, p) => { clearTimeout(el._hide); A.slideOut(el, p); } },
      { id: 'popIn', t: 'badge', v: 'badge', params: [P.float('fromScale', 0.6, 0.1, 0.95, 0.05), P.duration('MEDIUM')], use: 'Badges, a FAB, a "new" dot, a check mark: small things with some joy.', run: (el, p) => A.popIn(el, p) },
      { id: 'popOut', t: 'badge', v: 'badge', params: [P.duration('SHORT')], use: 'A badge that clears, a chip that is removed.', run: (el, p) => A.popOut(el, p) },
      { id: 'reveal', t: 'offer', v: 'offer', params: [P.duration('MEDIUM')], use: 'A panel opening from the button you tapped: pass x, y (else the centre).', run: (el, p) => A.reveal(el, p) },
      { id: 'conceal', t: 'offer', v: 'offer', params: [P.duration('MEDIUM')], use: 'The panel closing back into its button.', run: (el, p) => A.conceal(el, p) },
      { id: 'enter', t: 'offer', v: 'offer', params: [P.pick('entrance', 'POP', ENTR, v => `Entrance.${v}`), P.duration('SHORT')], positional: 'entrance', use: 'The same five motions a list uses, on one view.', run: (el, p) => A.enter(el, p) },
    ] },
    { group: 'Swap', pkg: 'view', items: [
      { id: 'swapText', t: 'greet', v: 'greeting', arg: '"Welcome back"', params: [P.duration('SHORT')], use: 'Text that changes in place: Save → Saved ✓, a status, a greeting.', run: el => swapText(el, el.textContent === 'Hi, Riya' ? 'Welcome back' : 'Hi, Riya') },
      { id: 'crossfade', t: 'theme', v: null, code: 'crossfade(sun, moon)', params: [P.duration('SHORT')], use: 'One view goes, another comes in its place.', run: el => {
        const [a, b] = el.querySelectorAll('.md-xf');
        const [from, to] = a.classList.contains('is-shown') ? [a, b] : [b, a];
        from.classList.remove('is-shown'); to.classList.add('is-shown');
        play(from, [{ opacity: 1 }, { opacity: 0 }]); play(to, [{ opacity: 0 }, { opacity: 1 }]);
      } },
      { id: 'showState', t: 'area', v: null, params: [P.pick('state', 'LOADING', ['LOADING', 'CONTENT', 'EMPTY', 'ERROR'], v => `State.${v}`)], code: p => `showState(loading, list, empty, State.${p.state}, error = error)`, use: 'One call for a screen with four faces: it crossfades to the one you name, and does nothing if it is already there.', run: (el, p) => showState(el, p.state) },
    ] },
    { group: 'Look here', pkg: 'attention', items: [
      { id: 'pulse', t: 'badge', v: 'badge', params: [P.float('scale', 1.08, 1.02, 1.5, 0.02), P.times(1), P.duration('MEDIUM')], use: 'A count that changed, a field that is now ready.', run: (el, p) => A.pulse(el, p) },
      { id: 'shake', t: 'promo', v: 'promo', params: [P.float('distanceDp', 8, 2, 24, 1), P.bool('haptic', true), P.duration('LONG')], use: 'Wrong input: a PIN, a password, a code. haptic = true buzzes once.', run: (el, p) => A.shake(el, p) },
      { id: 'wiggle', t: 'bell', v: 'bell', params: [P.float('degrees', 6, 2, 30, 1), P.times(1), P.duration('LONG')], use: 'A bell with news, an icon asking to be tapped.', run: (el, p) => A.wiggle(el, p) },
      { id: 'bounce', t: 'gift', v: 'gift', params: [P.float('heightDp', 10, 4, 30, 1), P.times(1), P.duration('LONG')], use: '"Scroll down", a pull handle, a gift waiting.', run: (el, p) => A.bounce(el, p) },
      { id: 'heartbeat', t: 'heart', v: 'heart', params: [P.times(1)], use: 'A like, a favourite, a reward.', run: (el, p) => A.heartbeat(el, p) },
      { id: 'nudge', t: 'more', v: 'arrow', params: [P.edge('edge', 'END'), P.float('distanceDp', 10, 4, 30, 1), P.times(2)], use: '"Swipe me", "there is more this way".', run: (el, p) => A.nudge(el, p) },
    ] },
    { group: 'Loops', pkg: 'loop', loop: true, items: [
      { id: 'spin', t: 'sync', v: 'sync', params: [P.pick('periodMs', 1000, [600, 1000, 1600], v => `periodMs = ${v}`)], use: 'Working in the background. Keep the handle: sync.stop() lands it upright.', run: (el, p) => loop(el, 'spin', p.periodMs) },
      { id: 'breathe', t: 'fab', v: 'fab', params: [P.float('scale', 1.06, 1.02, 1.3, 0.02)], use: 'A button that should be noticed: upgrade, claim. bindTo(this) stops it with the screen.', run: (el, p) => loop(el, 'breathe', p.scale) },
      { id: 'float', t: 'gift', v: 'gift', params: [P.float('heightDp', 6, 2, 20, 1)], use: 'An illustration that feels alive: an empty state, a mascot.', run: (el, p) => loop(el, 'float', p.heightDp) },
      { id: 'blink', t: 'live', v: 'live', params: [P.float('minAlpha', 0.3, 0, 0.9, 0.05)], use: 'Live, recording, unread.', run: (el, p) => loop(el, 'blink', p.minAlpha) },
    ] },
    { group: 'Press', pkg: 'touch', items: [
      { id: 'pressScale', t: 'fab', v: 'fab', params: [P.float('scale', 0.95, 0.8, 0.99, 0.01), P.bool('haptic', false)], use: 'Installed once: every touch after shrinks a little. Hold the + in the phone.', run: el => { setPress(el, 'scale'); A.press(el, false); } },
      { id: 'pressBounce', t: 'fab', v: 'fab', params: [P.float('scale', 0.92, 0.8, 0.99, 0.01), P.bool('haptic', false)], use: 'Shrinks more and springs back with an overshoot. Hold the + in the phone.', run: el => { setPress(el, 'bounce'); A.press(el, true); } },
    ] },
    { group: 'Numbers and text', pkg: 'value', items: [
      { id: 'countTo', t: 'coins', v: 'coins', params: [P.int('to', 2480, 0, 9900, 20)], tail: ' { "%,d".format(it) }', use: 'A balance, a score, a total: from the number on screen to the new one.', run: (el, p) => countTo(el, +p.to) },
      { id: 'typewriter', t: 'greet', v: 'greeting', arg: '"Good morning, Riya"', params: [P.pick('perCharMs', 35, [20, 35, 60], v => `perCharMs = ${v}`)], use: 'A message that is being written: an assistant, an onboarding line.', run: (el, p) => typewriter(el, el.textContent.startsWith('Good') ? 'Hi, Riya' : 'Good morning, Riya', +p.perCharMs) },
      { id: 'animateTo', t: 'level', v: 'level', params: [P.int('progress', 90, 0, 100, 5)], use: 'ProgressBar: a level, an upload, a step of a flow.', run: (el, p, s) => progressTo(el, +p.progress, s.querySelector('[data-t="levelLabel"]')) },
    ] },
    { group: 'Lists', pkg: 'list', items: [
      { id: 'animateItems', t: 'list', v: 'list', params: [P.pick('entrance', 'SLIDE_UP', ENTR, v => `Entrance.${v}`)], positional: 'entrance', use: 'Once, after the adapter: rows arrive 40 ms apart, and again as they scroll in. After a reload: motion.replay().', run: (el, p, s) => { showState(s.querySelector('[data-t="area"]'), 'CONTENT'); stagger(el, p.entrance); } },
      { id: 'staggerIn', t: 'chips', v: 'chips', params: [P.pick('entrance', 'POP', ENTR, v => `Entrance.${v}`), P.float('maxItems', 12, 2, 14, 1, '')], use: 'A ViewGroup\'s children one by one: chips, a menu grid, a settings page.', run: (el, p) => stagger(el, p.entrance, +p.maxItems) },
      { id: 'smoothItemChanges', t: 'list', v: 'list', params: [], use: 'Inserts, removals and moves animate on their own. animateItems() turns it on.', run: (el, p, s) => { showState(s.querySelector('[data-t="area"]'), 'CONTENT'); insertRow(el); } },
    ] },
  ];
  const ITEMS = Object.fromEntries(CATALOG.flatMap(g => g.items.map(i => [i.id, { ...i, group: g.group, pkg: g.pkg, isLoop: !!g.loop }])));

  function setPress(el, kind) { el.classList.remove('press-scale', 'press-bounce'); el.classList.add(`press-${kind}`); }
  let rowN = 0;
  async function insertRow(list) {
    const items = [['🍕', 'Pizza Friday', '+80 coins'], ['🚕', 'Ride home', '+25 coins'], ['📚', 'New book', '+50 coins']];
    const [i, b, s] = items[rowN++ % items.length];
    const row = document.createElement('div');
    row.className = 'md-row';
    row.innerHTML = `<i>${i}</i><span><b>${b}</b><small>${s}</small></span><em>›</em>`;
    list.prepend(row);
    const h = row.offsetHeight;
    play(row, [{ opacity: 0, height: '0px', marginBottom: '-6px', transform: 'translateX(-14px)' }, { opacity: 1, height: `${h}px`, marginBottom: '0px', transform: 'none' }], { d: D.SHORT, fill: 'none' });
    await wait(700);
    const last = list.lastElementChild;
    if (list.children.length > 3 && last !== row) {
      await finished(play(last, [{ opacity: 1, height: `${last.offsetHeight}px` }, { opacity: 0, height: '0px', marginTop: '-6px' }], { d: D.SHORT, ease: 'ACCELERATE' }));
      last.remove();
    }
  }

  /* the Kotlin for an item and its current values (only what differs from the defaults is written) */
  function codeFor(item, vals) {
    const imp = `import <app>.anim.${item.pkg}.${item.id === 'enter' ? 'enter' : item.id}`;
    if (item.code) return `${imp.replace(/\.\w+$/, '.*')}\n\n${typeof item.code === 'function' ? item.code(vals) : item.code}`;
    const args = [];
    if (item.arg) args.push(item.arg);
    for (const p of item.params) {
      const v = vals[p.k];
      if (p.positional || item.positional === p.k) { args.push(p.kotlin(v)); continue; }
      if (String(v) !== String(p.def)) args.push(p.kotlin(v));
    }
    const recv = item.id === 'animateItems' || item.id === 'smoothItemChanges' ? 'binding.list' : `binding.${item.v}`;
    let line = `${recv}.${item.id}(${args.join(', ')})${item.tail || ''}`;
    if (item.id === 'animateItems') line = `val motion = ${line}\n// after a reload\nmotion.replay()`;
    if (item.isLoop) line = `val ${item.v} = ${line}${item.id === 'breathe' ? '.bindTo(this)' : ''}\n// later: ${item.v}.stop()  (lands at rest)`;
    return `${imp}\n\n${line}`;
  }

  /* ---------- the Studio ---------- */
  function studio(block) {
    if (block.dataset.ready) return;
    block.dataset.ready = '1';
    block.innerHTML = `
<div class="ms-head"><div><b>Motion Studio</b><small>Every call in the module, on a real screen. Pick one, change it, copy it.</small></div>
<div class="ms-auto"><span>Auto-playing</span><i><em></em></i><button class="ad-btn" data-ms-auto>Pause</button></div></div>
<div class="ms-body">
<div class="ms-device">${phone(STUDIO_SCREEN)}<div class="ms-focus"></div></div>
<div class="ms-side">
<div class="ms-catalog">${CATALOG.map(g => `<div class="ms-group"><small>${g.group}</small><div>${g.items.map(i => `<button class="ms-pick" data-pick="${i.id}">${i.id}</button>`).join('')}</div></div>`).join('')}</div>
<div class="ms-inspect">
<div class="ms-title"><h4></h4><span class="ms-pkg"></span></div>
<p class="ms-use"></p>
<div class="ms-params"></div>
<div class="ms-actions"><button class="ad-btn primary" data-ms-play>▶ Play</button><span class="ms-hint"></span></div>
<div class="code-block ms-code"><div class="code-head"><span>kotlin</span><button class="copy-btn" data-copy>Copy</button></div><pre><code class="hljs language-kotlin"></code></pre><textarea class="hidden" aria-hidden="true"></textarea></div>
</div></div></div>`;
    const screen = block.querySelector('.md-screen');
    const state = { id: null, vals: {}, running: new Set(), auto: !reduced(), timer: null, visible: false };
    block._ms = state;
    const tgt = k => screen.querySelector(`[data-t="${k}"]`);

    function focus(el) {
      const ring = block.querySelector('.ms-focus');
      const dr = block.querySelector('.ms-device').getBoundingClientRect(), r = el.getBoundingClientRect();
      Object.assign(ring.style, { left: `${r.left - dr.left - 5}px`, top: `${r.top - dr.top - 5}px`, width: `${r.width + 10}px`, height: `${r.height + 10}px` });
      play(ring, [{ opacity: 0, transform: 'scale(1.08)' }, { opacity: 1, transform: 'scale(1)', offset: 0.25 }, { opacity: 1, offset: 0.75 }, { opacity: 0 }], { d: 1400, fill: 'none' });
    }
    function select(id, run = true) {
      const item = ITEMS[id];
      state.id = id;
      state.vals = Object.fromEntries(item.params.map(p => [p.k, p.def]));
      block.querySelectorAll('[data-pick]').forEach(b => b.classList.toggle('is-on', b.dataset.pick === id));
      block.querySelector('.ms-title h4').textContent = `${id}()`;
      block.querySelector('.ms-pkg').textContent = `anim.${item.pkg}`;
      block.querySelector('.ms-use').textContent = item.use;
      block.querySelector('.ms-hint').textContent = item.isLoop ? 'Play starts it, again stops it' : (item.id.startsWith('press') ? 'or hold the + in the phone' : '');
      block.querySelector('.ms-params').innerHTML = item.params.map(p => control(p)).join('') || '<small class="ms-none">No parameters: it just works.</small>';
      write();
      if (run) fire();
    }
    function control(p) {
      const v = state.vals[p.k];
      const label = `<span>${p.k}</span>`;
      if (p.type === 'token') return `<label class="ms-p">${label}<span class="ms-seg">${['QUICK', 'SHORT', 'MEDIUM', 'LONG'].map(t => `<button data-p="${p.k}" data-v="${t}" class="${t === v ? 'is-on' : ''}">${t}</button>`).join('')}</span></label>`;
      if (p.type === 'edge') return `<label class="ms-p">${label}<span class="ms-seg">${['TOP', 'BOTTOM', 'START', 'END'].map(t => `<button data-p="${p.k}" data-v="${t}" class="${t === v ? 'is-on' : ''}">${t}</button>`).join('')}</span></label>`;
      if (p.type === 'pick') return `<label class="ms-p">${label}<span class="ms-seg">${p.opts.map(t => `<button data-p="${p.k}" data-v="${t}" class="${String(t) === String(v) ? 'is-on' : ''}">${t}</button>`).join('')}</span></label>`;
      if (p.type === 'bool') return `<label class="ms-p">${label}<span class="ms-seg"><button data-p="${p.k}" data-v="false" class="${!v ? 'is-on' : ''}">false</button><button data-p="${p.k}" data-v="true" class="${v ? 'is-on' : ''}">true</button></span></label>`;
      if (p.type === 'int') return `<label class="ms-p">${label}<span class="ms-seg">${[1, 2, 3, 4].map(t => `<button data-p="${p.k}" data-v="${t}" class="${t === +v ? 'is-on' : ''}">${t}</button>`).join('')}</span></label>`;
      return `<label class="ms-p">${label}<span class="ms-range"><input type="range" data-p="${p.k}" min="${p.min}" max="${p.max}" step="${p.step}" value="${v}"><output>${v}</output></span></label>`;
    }
    function write() {
      const code = codeFor(ITEMS[state.id], state.vals);
      block.querySelector('.ms-code code').innerHTML = kt(code);
      block.querySelector('.ms-code textarea').value = code;
    }
    function fire() {
      const item = ITEMS[state.id];
      const el = tgt(item.t);
      if (!el) return;
      focus(el);
      if (item.isLoop) {
        if (state.running.has(el) && state.loopId === item.id) { still(el); state.running.delete(el); state.loopId = null; return; }
        state.running.forEach(x => still(x));
        state.running.clear();
        state.running.add(el);
        state.loopId = item.id;
        item.run(el, state.vals, screen);
        return;
      }
      state.running.forEach(x => still(x));
      state.running.clear();
      item.run(el, state.vals, screen);
    }
    block.addEventListener('click', e => {
      const pick = e.target.closest('[data-pick]');
      const param = e.target.closest('button[data-p]');
      if (pick || param || e.target.closest('[data-ms-play]') || e.target.closest('.md-screen')) stopAuto();
      if (pick) return select(pick.dataset.pick);
      if (param) {
        const p = ITEMS[state.id].params.find(x => x.k === param.dataset.p);
        let v = param.dataset.v;
        if (p.type === 'bool') v = v === 'true';
        else if (p.type === 'int' || p.type === 'range') v = +v;
        state.vals[p.k] = v;
        param.parentElement.querySelectorAll('button').forEach(b => b.classList.toggle('is-on', b === param));
        write();
        return fire();
      }
      if (e.target.closest('[data-ms-play]')) return fire();
      if (e.target.closest('[data-ms-auto]')) return state.auto ? stopAuto() : startAuto();
      // tap an element in the phone: play the call that belongs to it
      const hit = e.target.closest('.md-screen [data-t]');
      if (hit) {
        const id = Object.keys(ITEMS).find(k => ITEMS[k].t === hit.dataset.t && !ITEMS[k].isLoop && !/Out|conceal/.test(k));
        if (id) select(id);
      }
    });
    block.addEventListener('input', e => {
      const r = e.target.closest('input[data-p]');
      if (!r) return;
      stopAuto();
      state.vals[r.dataset.p] = +r.value;
      r.nextElementSibling.textContent = r.value;
      write();
    });
    block.addEventListener('change', e => { if (e.target.closest('input[data-p]')) fire(); });

    // attract mode: a tour of the catalog until someone takes over; only while on screen
    const TOUR = ['popIn', 'shake', 'countTo', 'animateItems', 'wiggle', 'reveal', 'slideIn', 'heartbeat', 'swapText', 'animateTo', 'staggerIn', 'pulse', 'showState', 'nudge', 'typewriter', 'smoothItemChanges', 'crossfade', 'bounce'];
    let ti = 0;
    const bar = block.querySelector('.ms-auto em');
    function tick() {
      if (!state.auto || !state.visible || !block.isConnected) return;
      if (state.id === 'showState') showState(tgt('area'), 'CONTENT');
      select(TOUR[ti++ % TOUR.length]);
      if (state.id === 'showState') { state.vals.state = 'LOADING'; write(); fire(); }
      play(bar, [{ width: '0%' }, { width: '100%' }], { d: 2600, ease: 'LINEAR' });
      state.timer = setTimeout(tick, Math.max(1800, 2600 * speed));
    }
    function startAuto() { state.auto = true; block.classList.remove('is-manual'); block.querySelector('[data-ms-auto]').textContent = 'Pause'; clearTimeout(state.timer); tick(); }
    function stopAuto() { if (!state.auto) return; state.auto = false; clearTimeout(state.timer); block.classList.add('is-manual'); block.querySelector('[data-ms-auto]').textContent = 'Auto-play'; still(bar); }
    block._stopAuto = stopAuto;
    new IntersectionObserver(([en]) => {
      const was = state.visible;
      state.visible = en.isIntersecting;
      if (state.visible && !was && state.auto) { clearTimeout(state.timer); state.timer = setTimeout(tick, 600); }
    }, { threshold: 0.35 }).observe(block);
    select('popIn', false);
    if (!state.auto) block.classList.add('is-manual');
  }

  /* ======================================================================================
     Scenes: real app moments, the code line that runs lights up
     ====================================================================================== */
  const SCENES = [
    { id: 'pin', name: 'Wrong PIN', sub: 'shake, swapText, reveal', screen: `
<div class="sc-center"><div class="sc-lock">🔒</div><b class="sc-h">Enter your PIN</b>
<div class="sc-pin" data-s="pin"><i></i><i></i><i></i><i></i></div>
<small class="sc-err" data-s="err">&nbsp;</small>
<div class="sc-btn" data-s="unlock">Unlock</div></div>
<div class="sc-done" data-s="done"><span data-s="check">✓</span><b>Welcome back</b></div>`,
      code: ['binding.pin.shake(haptic = true)', 'binding.error.swapText(getString(R.string.pin_wrong, triesLeft))', 'binding.unlock.pressBounce()', 'binding.done.reveal(x, y) { binding.check.popIn() }'],
      async run(s, mark) {
        const pin = s('pin'), dots = [...pin.children], err = s('err'), done = s('done');
        done.classList.remove('is-open'); err.innerHTML = '&nbsp;'; still(done);
        const fill = async n => { for (let i = 0; i < 4; i++) { dots[i].classList.toggle('on', i < n); } };
        for (let i = 1; i <= 4; i++) { await fill(i); await sleep(220); }
        mark(0); A.shake(pin, { distanceDp: 8, haptic: true, duration: 'LONG' });
        await wait(D.LONG);
        mark(1); await swapText(err, 'Wrong PIN. 2 tries left');
        await sleep(900);
        await fill(0); err.innerHTML = '&nbsp;';
        for (let i = 1; i <= 4; i++) { await fill(i); await sleep(180); }
        mark(2); A.press(s('unlock'), true);
        await wait(420);
        mark(3); done.classList.add('is-open');
        const b = s('unlock').getBoundingClientRect();
        await finished(circle(done, true, { clientX: b.left + b.width / 2, clientY: b.top + b.height / 2 }, D.MEDIUM));
        A.popIn(s('check'), { fromScale: 0.6, duration: 'MEDIUM' });
        await sleep(1500);
        done.classList.remove('is-open'); still(done); await fill(0);
      } },
    { id: 'cart', name: 'Add to cart', sub: 'pressBounce, popIn, countTo, slideIn', screen: `
<div class="md-appbar"><b>Shop</b><span class="md-ico md-cart">🛒<b class="md-badge" data-s="badge">2</b></span></div>
<div class="sc-product"><div class="sc-img">👟</div><b>Runner Pro</b><small>Light, quick, yours.</small><div class="sc-price">$89</div><div class="sc-btn" data-s="add">Add to cart</div></div>
<div class="sc-total"><small>Cart total</small><b data-s="total">$120</b></div>
<div class="md-snack" data-s="snack" style="opacity:0">Added to cart <b>VIEW</b></div>`,
      code: ['binding.add.pressBounce()', 'binding.badge.popIn { binding.badge.pulse() }', 'binding.total.countTo(cart.total) { money(it) }', 'binding.snack.slideIn(Edge.BOTTOM)'],
      async run(s, mark) {
        const badge = s('badge'), total = s('total'), snack = s('snack');
        badge.textContent = '2'; total.textContent = '$120'; snack.style.opacity = '0'; still(snack);
        await sleep(500);
        mark(0); A.press(s('add'), true); await wait(380);
        mark(1); badge.textContent = '3'; await finished(A.popIn(badge, { fromScale: 0.4, duration: 'MEDIUM' })); A.pulse(badge, { scale: 1.2, times: 1, duration: 'MEDIUM' });
        mark(2); countTo(total, 209, { from: 120, format: n => `$${Math.round(n)}` }); await wait(600);
        mark(3); snack.style.opacity = ''; A.slideIn(snack, { from: 'BOTTOM', distanceDp: 24, duration: 'SHORT' });
        await sleep(1800); A.slideOut(snack, { to: 'BOTTOM', distanceDp: 24, duration: 'SHORT' }); await wait(300); snack.style.opacity = '0'; still(snack);
      } },
    { id: 'feed', name: 'A feed loads', sub: 'RadarLoader, showState, animateItems', screen: `
<div class="md-appbar"><b>For you</b><span class="md-ico">⟳</span></div>
<div class="sc-feed" data-s="area">
<div class="md-list is-shown" data-panel="CONTENT" data-s="list">${['🏔️ Trails near you|12 new routes', '🎧 Your mix|Updated today', '🍜 Ramen spots|4 open now', '📸 Weekly challenge|Theme: blue'].map(t => { const [a, b] = t.split('|'); return `<div class="md-row tall"><i>${a.split(' ')[0]}</i><span><b>${a.slice(a.indexOf(' ') + 1)}</b><small>${b}</small></span></div>`; }).join('')}</div>
<div class="md-panel" data-panel="LOADING"></div></div>
<div class="ad-loader" data-s="loader"><div class="ad-radar"><div class="sweep" data-s="sweep"></div></div><div class="ad-loader-cap" data-s="cap">Finding things you'll like</div><div class="ad-loader-track"><div class="ad-loader-fill" data-s="fill"></div></div></div>`,
      code: ['binding.loader.show()', 'binding.loader.hide(fast = true)', 'showState(loading, list, empty, State.CONTENT)', 'val motion = binding.list.animateItems()'],
      async run(s, mark) {
        const area = s('area'), ov = s('loader'), fill = s('fill');
        showState(area, 'LOADING');
        mark(0); ov.classList.add('is-open'); circle(ov, true); loop(s('sweep'), 'sweep'); fill.style.width = '0%';
        tween(fill, 2200, 'DECELERATE', f => (fill.style.width = `${90 * f}%`));
        await sleep(1300); swapText(s('cap'), 'Almost there'); await sleep(1000);
        mark(1); tween(fill, D.SHORT, 'STANDARD', f => (fill.style.width = `${90 + 10 * f}%`));
        await finished(play(ov, [{ opacity: 1 }, { opacity: 0 }], { d: D.QUICK, delay: D.QUICK }));
        ov.classList.remove('is-open'); still(ov); s('cap').textContent = "Finding things you'll like";
        mark(2); showState(area, 'CONTENT');
        mark(3); stagger(s('list'), 'SLIDE_UP');
        await sleep(1600);
      } },
    { id: 'like', name: 'A like', sub: 'jelly (your own), countTo, heartbeat', screen: `
<div class="md-appbar"><b>Photos</b><span class="md-ico">⋯</span></div>
<div class="sc-post"><div class="sc-photo">🌅</div><div class="sc-post-bar"><span class="sc-like"><span class="sc-burst" data-s="ring"></span><span class="sc-heart" data-s="heart">♥</span></span><b data-s="likes">1,203</b><small>likes</small></div><small class="sc-cap"><b>riya</b> Golden hour from the roof</small></div>`,
      code: ['binding.heart.jelly()            // your own: see "Grow the package"', 'binding.ring.play(Burst)', 'binding.likes.countTo(post.likes)', 'binding.heart.heartbeat()'],
      async run(s, mark) {
        const heart = s('heart'), likes = s('likes');
        heart.classList.remove('on'); likes.textContent = '1,203';
        await sleep(600);
        mark(0); heart.classList.add('on'); A.jelly(heart);
        mark(1); play(s('ring'), [{ opacity: 0.8, transform: 'scale(.5)' }, { opacity: 0, transform: 'scale(2.4)' }], { d: 700, ease: 'DECELERATE' });
        await wait(250);
        mark(2); countTo(likes, 1204, { from: 1203, d: D.MEDIUM }); await wait(900);
        mark(3); A.heartbeat(heart, { times: 1 }); await sleep(1500);
      } },
    { id: 'save', name: 'Save', sub: 'pressBounce, spin, swapText, popIn', screen: `
<div class="md-appbar"><b>Edit note</b><span class="md-ico">✕</span></div>
<div class="sc-memo"><b>Trip to Goa</b><small>Flights on Friday. Book the beach hut, and ask Mom about the dog.</small><i></i><i></i><i></i></div>
<div class="sc-save" data-s="save"><span class="sc-spin" data-s="spin">⟳</span><span data-s="label">Save</span><span class="sc-ok" data-s="ok">✓</span></div>`,
      code: ['binding.save.pressBounce()', 'val spin = binding.spinner.spin()', 'spin.stop(); binding.label.swapText(getString(R.string.saved))', 'binding.ok.popIn()'],
      async run(s, mark) {
        const btn = s('save'), spin = s('spin'), label = s('label'), ok = s('ok');
        btn.classList.remove('is-busy', 'is-done'); label.textContent = 'Save'; still(spin);
        await sleep(600);
        mark(0); A.press(btn, true); await wait(400);
        mark(1); btn.classList.add('is-busy'); await swapText(label, 'Saving…'); loop(spin, 'spin');
        await sleep(1400);
        mark(2); still(spin); btn.classList.remove('is-busy'); btn.classList.add('is-done'); await swapText(label, 'Saved');
        mark(3); A.popIn(ok, { fromScale: 0.4, duration: 'MEDIUM' });
        await sleep(1600);
      } },
    { id: 'first', name: 'First run', sub: 'staggerIn, guide { step() }', screen: `
<div class="md-appbar"><span class="sc-search" data-s="search">🔍 Search notes</span><span class="sc-avatar" data-s="avatar"></span></div>
<div class="sc-grid" data-s="grid"><i>📝</i><i>✅</i><i>📅</i><i>🎨</i><i>📌</i><i>🗂️</i></div>
<div class="md-fab" data-s="fab">+</div>
<div class="ad-spot"></div><div class="ad-taphint"></div><div class="ad-bubble"><b></b><span></span><small></small></div>`,
      code: ['binding.menu.staggerIn(Entrance.POP)', 'guide("home_v1") {', '    step(binding.search) { title(R.string.tour_search) }', '    step(binding.fab) { circle(); tapHint(); title(R.string.tour_new) }', '}.showOnce()'],
      async run(s, mark, screen) {
        spotlight(screen, null, {});
        mark(0); stagger(s('grid'), 'POP', 12);
        await wait(900);
        mark(1); await sleep(300);
        mark(2); spotlight(screen, s('search'), { title: 'Search everything', text: 'Notes, lists and files, from one box.', step: 0, steps: 2 });
        await sleep(2000);
        mark(3); spotlight(screen, s('fab'), { title: 'Make something new', text: 'Tap + to start a note.', circle: true, hint: true, step: 1, steps: 2 });
        await sleep(2200);
        mark(4); spotlight(screen, null, {});
        await sleep(600);
      } },
  ];

  function scenes(block) {
    if (block.dataset.ready) return;
    block.dataset.ready = '1';
    block.innerHTML = `
<div class="sc-body">
<div class="sc-device">${SCENES.map((sc, i) => `<div class="sc-slot${i ? '' : ' is-shown'}" data-scene="${sc.id}">${phone(sc.screen)}</div>`).join('')}</div>
<div class="sc-side">
<div class="sc-tabs" role="tablist">${SCENES.map((sc, i) => `<button role="tab" class="sc-tab${i ? '' : ' is-on'}" data-tab="${sc.id}"><b>${sc.name}</b><small>${sc.sub}</small></button>`).join('')}</div>
<div class="sc-code"><div class="sc-code-head"><span>kotlin</span><button class="ad-btn" data-sc-replay>↻ Replay</button></div><div class="sc-lines"></div></div>
<p class="sc-note"><span class="sc-dot"></span><span class="sc-status">Plays by itself. Pick a moment to watch it again.</span></p>
</div></div>`;
    const st = { i: 0, token: 0, auto: !reduced(), visible: false };
    const lines = block.querySelector('.sc-lines');
    async function show(i, byHand) {
      const sc = SCENES[i];
      const token = ++st.token;
      st.i = i;
      block.querySelectorAll('.sc-tab').forEach((t, j) => t.classList.toggle('is-on', j === i));
      block.querySelectorAll('.sc-slot').forEach((t, j) => t.classList.toggle('is-shown', j === i));
      lines.innerHTML = sc.code.map(c => `<div class="ln">${kt(c)}</div>`).join('');
      const slot = block.querySelectorAll('.sc-slot')[i];
      const screen = slot.querySelector('.md-screen');
      const s = k => screen.querySelector(`[data-s="${k}"]`);
      const lns = [...lines.children];
      const mark = n => { if (token === st.token) lns.forEach((l, j) => { l.classList.toggle('is-on', j === n); l.classList.toggle('is-done', j < n); }); };
      if (byHand) play(slot, [{ opacity: 0, transform: 'scale(.98)' }, { opacity: 1, transform: 'none' }], { d: D.SHORT });
      try { await sc.run(s, mark, screen); } catch (e) { /* a newer scene took over */ }
      if (token !== st.token) return;
      lns.forEach(l => { l.classList.remove('is-on'); l.classList.add('is-done'); });
      if (st.auto && st.visible) { await sleep(1200); if (token === st.token && st.auto && st.visible) show((i + 1) % SCENES.length, true); }
    }
    block.addEventListener('click', e => {
      const tab = e.target.closest('[data-tab]');
      if (tab) { st.auto = false; block.querySelector('.sc-status').textContent = 'Your pick. Replay to watch it again.'; block.classList.add('is-manual'); return show(SCENES.findIndex(x => x.id === tab.dataset.tab), true); }
      if (e.target.closest('[data-sc-replay]')) return show(st.i, false);
    });
    new IntersectionObserver(([en]) => {
      const was = st.visible;
      st.visible = en.isIntersecting;
      if (st.visible && !was && !st.started) { st.started = true; show(0, false); }
      else if (st.visible && !was && st.auto) show(st.i, false);
    }, { threshold: 0.4 }).observe(block);
  }

  /* ======================================================================================
     The smaller demos in the page's HTML (screens, loader, tour, timing, ideas, builder)
     ====================================================================================== */
  const SCREEN = {
    SLIDE: {
      openEnter: [[{ opacity: 0, transform: 'translateX(8%)' }, { opacity: 1, transform: 'none' }], 300],
      openExit: [[{ opacity: 1, transform: 'scale(1)' }, { opacity: 0.85, transform: 'scale(.96)' }], 300],
      closeEnter: [[{ opacity: 0.85, transform: 'scale(.96)' }, { opacity: 1, transform: 'scale(1)' }], 300],
      closeExit: [[{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateX(8%)' }], 260],
    },
    RISE: {
      openEnter: [[{ opacity: 0, transform: 'translateY(10%)' }, { opacity: 1, transform: 'none' }], 320],
      openExit: [[{ opacity: 1 }, { opacity: 1 }], 320], closeEnter: [[{ opacity: 1 }, { opacity: 1 }], 320],
      closeExit: [[{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateY(10%)' }], 240],
    },
    FADE: {
      openEnter: [[{ opacity: 0 }, { opacity: 1 }], 250], openExit: [[{ opacity: 1 }, { opacity: 0 }], 250],
      closeEnter: [[{ opacity: 0 }, { opacity: 1 }], 250], closeExit: [[{ opacity: 1 }, { opacity: 0 }], 250],
    },
    ZOOM: {
      openEnter: [[{ opacity: 0, transform: 'scale(.92)' }, { opacity: 1, transform: 'scale(1)' }], 300],
      openExit: [[{ opacity: 1 }, { opacity: 1 }], 320], closeEnter: [[{ opacity: 1 }, { opacity: 1 }], 320],
      closeExit: [[{ opacity: 1, transform: 'scale(1)' }, { opacity: 0, transform: 'scale(.92)' }], 240],
    },
    NONE: { openEnter: [[{ opacity: 1 }, { opacity: 1 }], 0], openExit: [[{ opacity: 1 }, { opacity: 1 }], 0], closeEnter: [[{ opacity: 1 }, { opacity: 1 }], 0], closeExit: [[{ opacity: 0 }, { opacity: 0 }], 0] },
  };
  let screenBusy = false;
  async function screen(block, name, fromRow) {
    if (screenBusy) return;
    screenBusy = true;
    const a = block.querySelector('.ad-scr-a'), b = block.querySelector('.ad-scr-b');
    const s = SCREEN[name] || SCREEN.SLIDE;
    block.querySelector('.ad-scr-b .ad-scr-call').textContent = fromRow ? 'startFrom<DetailActivity>(row)' : `startWith<DetailActivity>(Screen.${name})`;
    block.querySelectorAll('[data-screen]').forEach(x => x.classList.toggle('is-on', x.dataset.screen === name && !fromRow));
    b.classList.add('is-open');
    if (fromRow) {
      const pr = a.getBoundingClientRect(), rr = fromRow.getBoundingClientRect();
      play(b, [{ clipPath: `inset(${rr.top - pr.top}px ${pr.right - rr.right}px ${pr.bottom - rr.bottom}px ${rr.left - pr.left}px round 10px)` }, { clipPath: 'inset(0 0 0 0 round 0)' }], { d: 320, ease: 'SCREEN' });
    } else {
      play(b, s.openEnter[0], { d: s.openEnter[1], ease: 'SCREEN' });
      play(a, s.openExit[0], { d: s.openExit[1], ease: 'SCREEN' });
    }
    await wait(1300);
    if (fromRow) play(b, [{ opacity: 1 }, { opacity: 0 }], { d: 250, ease: 'SCREEN' });
    else { play(b, s.closeExit[0], { d: s.closeExit[1], ease: 'SCREEN' }); play(a, s.closeEnter[0], { d: s.closeEnter[1], ease: 'SCREEN' }); }
    await wait(360);
    b.classList.remove('is-open');
    still(b); still(a);
    screenBusy = false;
  }

  let loaderTimer = null;
  function loader(block, show, fast) {
    const ov = block.querySelector('.ad-loader'), fill = ov.querySelector('.ad-loader-fill'), cap = ov.querySelector('.ad-loader-cap');
    clearInterval(loaderTimer);
    if (show) {
      ov.classList.add('is-open');
      circle(ov, true);
      startLoops(ov);
      const caps = ['Getting things ready', 'Almost there', 'One moment'];
      let i = 0;
      cap.textContent = caps[0];
      fill.style.width = '0%';
      tween(fill, 3000, 'DECELERATE', f => (fill.style.width = `${90 * f}%`));
      loaderTimer = setInterval(() => { i = (i + 1) % caps.length; swapText(cap, caps[i]); }, Math.max(1200 * speed, 400));
    } else {
      tween(fill, D.SHORT, 'STANDARD', f => (fill.style.width = `${90 + 10 * f}%`));
      finished(play(ov, [{ opacity: 1 }, { opacity: 0 }], { d: fast ? D.QUICK : D.MEDIUM, delay: fast ? 0 : D.SHORT })).then(() => { ov.classList.remove('is-open'); still(ov); });
    }
  }

  function tour(block, step) {
    const screenEl = block.querySelector('.ad-tour-screen');
    const targets = [...block.querySelectorAll('[data-tour-step]')];
    const btn = block.querySelector('[data-fx="tour"]');
    if (step < 0 || step >= targets.length) { block.dataset.step = ''; spotlight(screenEl, null, {}); btn.textContent = 'Start the tour'; return; }
    block.dataset.step = step;
    const t = targets[step];
    spotlight(screenEl, t, { title: t.dataset.title, text: t.dataset.text, circle: t.dataset.shape === 'circle', hint: t.dataset.hint === 'true', step, steps: targets.length });
    btn.textContent = step === targets.length - 1 ? 'Done' : 'Next';
  }

  function runTracks(block) {
    block.querySelectorAll('[data-track]').forEach(dot => {
      const dist = dot.parentElement.clientWidth - dot.offsetWidth - 6;
      const [d, ease] = dot.dataset.track.split(':');
      play(dot, [{ transform: 'translateX(0)' }, { transform: `translateX(${dist}px)` }], { d: +d, ease });
    });
  }

  /* the ideas in "Grow the package" */
  const IDEAS = {
    async heartBurst(el, tile) {
      play(tile.querySelector('.ad-burst'), [{ opacity: 0.7, transform: 'scale(.6)' }, { opacity: 0, transform: 'scale(2.2)' }], { d: 750, ease: 'DECELERATE' });
      el.classList.toggle('is-on');
      A.jelly(el);
    },
    async stamp(el) {
      await finished(play(el, [{ opacity: 0, transform: 'scale(2.2) rotate(-12deg)' }, { opacity: 1, transform: 'scale(1) rotate(-12deg)' }], { d: D.MEDIUM, ease: 'OVERSHOOT' }));
      play(el, [0, -3, 3, -2, 2, 0].map(x => ({ transform: `translateX(${x}px) rotate(-12deg)` })), { d: D.MEDIUM, ease: 'LINEAR' });
    },
    async countdown(el) {
      for (const t of ['3', '2', '1', 'Go']) {
        el.textContent = t;
        play(el, [{ opacity: 0, transform: 'scale(1.8)' }, { opacity: 1, transform: 'scale(1)' }], { d: D.MEDIUM, ease: 'OVERSHOOT' });
        await wait(700);
      }
    },
    idle(el) { still(el); setTimeout(() => loop(el, 'breathe', 1.04), isOff() ? 0 : 1200 * speed); },
  };

  function builder(block) {
    const v = n => block.querySelector(`[name="${n}"]`);
    const from = +v('from').value, to = +v('to').value, dur = v('dur').value, ease = v('ease').value;
    const repeat = +v('repeat').value, reverse = v('reverse').checked, fade = v('fade').checked;
    block.querySelector('[data-out="from"]').textContent = from.toFixed(2);
    block.querySelector('[data-out="to"]').textContent = to.toFixed(2);
    block.querySelector('[data-out="repeat"]').textContent = repeat;
    const f = n => `${+n.toFixed(2)}f`;
    let code;
    if (to === 1 && from < 1 && fade && ease === 'OVERSHOOT' && !repeat) {
      code = `// a built-in call already does this one\nview.popIn(fromScale = ${f(from)}, duration = Duration.${dur})`;
    } else {
      const holders = [`PropertyValuesHolder.ofFloat(View.SCALE_X, ${f(from)}, ${f(to)})`, `PropertyValuesHolder.ofFloat(View.SCALE_Y, ${f(from)}, ${f(to)})`];
      if (fade) holders.push('PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f)');
      const rest = reverse && repeat % 2 === 1 ? from : to;
      const spec = [`Duration.${dur}`, `ease = Ease.${ease}`];
      if (repeat) spec.push(`repeat = ${repeat}`);
      if (repeat && reverse) spec.push('reverse = true');
      code = `val Grow = effect(\n    Category.VIEW,\n    start = { it.scaleX = ${f(from)}; it.scaleY = ${f(from)}${fade ? '; it.alpha = 0f' : ''} },\n` +
        `    end = { it.scaleX = ${f(rest)}; it.scaleY = ${f(rest)}${fade ? '; it.alpha = 1f' : ''} },  // also the "off" state\n` +
        `) { v, spec ->\n    spec.on(ObjectAnimator.ofPropertyValuesHolder(v,\n        ${holders.join(',\n        ')}))\n}\n\n` +
        `view.play(Grow, Spec(${spec.join(', ')}))`;
    }
    block.querySelector('.ad-builder-code code').innerHTML = kt(code);
    block.querySelector('.ad-builder-code textarea').value = code;
    const frames = [{ transform: `scale(${from})`, ...(fade ? { opacity: 0 } : {}) }, { transform: `scale(${to})`, ...(fade ? { opacity: 1 } : {}) }];
    play(block.querySelector('.ad-obj'), frames, { d: D[dur], ease, iter: repeat + 1, dir: reverse ? 'alternate' : 'normal' });
  }

  function rubber(el) {
    let x0 = 0, dragging = false;
    el.addEventListener('pointerdown', e => { dragging = true; x0 = e.clientX; el.setPointerCapture(e.pointerId); still(el); });
    el.addEventListener('pointermove', e => {
      if (!dragging) return;
      const dx = e.clientX - x0;
      const pull = Math.sign(dx) * 60 * (1 - Math.exp(-Math.abs(dx) / 120)); // resists more the further it goes
      el.style.transform = `translateX(${pull}px) scale(${1 - Math.abs(pull) / 600}, ${1 + Math.abs(pull) / 900})`;
    });
    const release = () => {
      if (!dragging) return;
      dragging = false;
      const now = el.style.transform;
      el.style.transform = '';
      play(el, [{ transform: now || 'none' }, { transform: 'none' }], { d: D.LONG, ease: 'OVERSHOOT', fill: 'none' });
    };
    el.addEventListener('pointerup', release);
    el.addEventListener('pointercancel', release);
  }

  /* ---------- wiring ---------- */
  function onClick(e) {
    if (e.target.closest('.ad-studio, .ad-scenes')) return; // they handle their own clicks
    const trigger = e.target.closest('[data-fx], [data-speed], [data-off], [data-screen], [data-loader]');
    const block = trigger && trigger.closest('.ad');
    if (!block) return;
    const tile = trigger.closest('.ad-tile') || block;
    const target = tile.querySelector('.ad-obj');
    if (trigger.dataset.speed) return setSpeed(trigger.dataset.speed);
    if (trigger.hasAttribute('data-off')) return setOff(!off);
    if (trigger.dataset.screen) return screen(block, trigger.dataset.screen);
    if (trigger.dataset.loader) return loader(block, trigger.dataset.loader === 'show', trigger.dataset.loader === 'fast');
    const name = trigger.dataset.fx;
    switch (name) {
      case 'startFrom': return screen(block, 'SLIDE', trigger);
      case 'tour': return tour(block, block.dataset.step === undefined || block.dataset.step === '' ? 0 : +block.dataset.step + 1);
      case 'tourSkip': return tour(block, -1);
      case 'tracks': return runTracks(block);
      case 'magnify':
        tile.querySelectorAll('.ad-chip').forEach(c => {
          const on = c === trigger;
          if (on === c.classList.contains('is-on')) return;
          c.classList.toggle('is-on', on);
          play(c, [{ transform: getComputedStyle(c).transform }, { transform: on ? 'scale(1.12)' : 'scale(1)' }], { d: D.MEDIUM, ease: on ? 'OVERSHOOT' : 'STANDARD', fill: 'forwards' });
        });
        return;
      default: if (IDEAS[name]) return IDEAS[name](target, tile);
    }
  }
  function onKey(e) {
    if (e.key !== 'Enter' && e.key !== ' ') return;
    const t = e.target.closest('.ad [role="button"]');
    if (!t) return;
    e.preventDefault();
    t.click();
  }

  let current = null;
  function setSpeed(s) {
    speed = +s;
    document.querySelectorAll('[data-speed]').forEach(b => b.classList.toggle('is-on', +b.dataset.speed === speed));
    if (current) { current.style.setProperty('--ad-speed', speed); startLoops(current); }
  }
  function setOff(v) {
    off = v;
    document.querySelectorAll('[data-off]').forEach(b => { b.classList.toggle('is-on', off); b.setAttribute('aria-pressed', String(off)); });
    if (current) { current.classList.toggle('ad-off', isOff()); startLoops(current); }
  }

  window.animDemos = root => {
    if (!root || !root.querySelector('.ad')) return;
    current = root;
    root.querySelectorAll('.ad-studio').forEach(studio);
    root.querySelectorAll('.ad-scenes').forEach(scenes);
    if (!root.dataset.adBound) {
      root.dataset.adBound = '1';
      root.addEventListener('click', onClick);
      root.addEventListener('keydown', onKey);
      root.addEventListener('input', e => { const b = e.target.closest('.ad-builder'); if (b) builder(b); });
    }
    setSpeed(speed);
    setOff(off);
    // the switches follow you down the page: once their place scrolls away, they float at the bottom
    const bar = root.querySelector('.ad-bar');
    if (bar && !bar.dataset.io && 'IntersectionObserver' in window) {
      bar.dataset.io = '1';
      const io = new IntersectionObserver(([en]) => {
        if (!bar.isConnected) return io.disconnect();
        bar.classList.toggle('is-floating', !en.isIntersecting && en.boundingClientRect.top < 0);
      });
      io.observe(bar.parentElement);
    }
    root.querySelectorAll('.ad-rubber').forEach(el => { if (!el.dataset.bound) { el.dataset.bound = '1'; rubber(el); } });
    root.querySelectorAll('.ad-builder').forEach(builder);
  };

  /* Start by itself: the docs app renders pages into an <article> after a transition, so watch for the demos to
     appear instead of waiting for a hook. Each article starts once. */
  let queued = false;
  function boot() {
    queued = false;
    const ad = document.querySelector('article .ad');
    const root = ad && ad.closest('article');
    if (!root || root.dataset.adInit) return;
    root.dataset.adInit = '1';
    window.animDemos(root);
  }
  new MutationObserver(() => { if (!queued) { queued = true; requestAnimationFrame(boot); } })
    .observe(document.body, { childList: true, subtree: true });
})();
