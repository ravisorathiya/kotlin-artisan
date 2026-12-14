/* Live demos on the Animation page (docs/content/basics/animation.md).
   Every effect here uses the :core:foundation:anim module's own Duration and Ease values and the same keyframes,
   so what you see is what the app does. The bar's speed and "Animations off" act like ANIM_SPEED and
   ENABLE_ANIMATIONS: off lands every demo on its end state at once, like the module.
   Markup: a [data-fx="name"] element plays on click (or Enter / Space). Its target is [data-target] (a selector
   inside the same .ad block), else the closest .ad-tile's .ad-obj. Plain DOM, no library. */
(() => {
  const D = { QUICK: 150, SHORT: 250, MEDIUM: 350, LONG: 500, STAGGER: 40 };
  const CURVE = {
    STANDARD: [0.2, 0, 0, 1], EMPHASIZED: [0.4, 0, 0.2, 1], DECELERATE: [0.33, 1, 0.68, 1],
    ACCELERATE: [0.32, 0, 0.67, 0], OVERSHOOT: [0.34, 1.56, 0.64, 1], LINEAR: [0, 0, 1, 1],
    SCREEN: [0.4, 0, 0.2, 1], // @android:interpolator/fast_out_slow_in, used by res/anim
  };
  const css = name => `cubic-bezier(${CURVE[name].join(',')})`;

  let speed = 1;
  let off = false;
  const reduced = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  const isOff = () => off || reduced();
  const ms = d => (isOff() ? 0 : d * speed);
  const wait = d => new Promise(r => setTimeout(r, ms(d)));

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
    const a = el.animate(frames, {
      duration: ms(d), delay: isOff() ? 0 : delay * speed, easing: css(ease),
      iterations: isOff() ? 1 : iter, direction: dir, fill,
    });
    return a;
  }
  const finished = a => (a ? a.finished.catch(() => {}) : Promise.resolve());

  /* An exit leaves the demo empty: bring the view back quietly after a beat, so the tile can be played again */
  function restoreLater(el, after = 900) {
    setTimeout(() => el.getAnimations().forEach(a => a.cancel()), Math.max(after, ms(after)));
  }

  const slideFrom = { TOP: [0, -24], BOTTOM: [0, 24], START: [-24, 0], END: [24, 0] };

  /* ---------- the module's effects, one entry per call ---------- */
  const FX = {
    fadeIn: el => play(el, [{ opacity: 0 }, { opacity: 1 }], { d: D.SHORT, ease: 'DECELERATE' }),
    fadeOut: el => { const a = play(el, [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT, ease: 'ACCELERATE' }); restoreLater(el); return a; },
    popIn: el => play(el, [{ opacity: 0, transform: 'scale(.6)' }, { opacity: 1, transform: 'scale(1)' }], { d: D.MEDIUM, ease: 'OVERSHOOT' }),
    popOut: el => { const a = play(el, [{ opacity: 1, transform: 'scale(1)' }, { opacity: 0, transform: 'scale(.6)' }], { d: D.SHORT, ease: 'ACCELERATE' }); restoreLater(el); return a; },
    pulse: el => play(el, [{ transform: 'scale(1)' }, { transform: 'scale(1.08)' }, { transform: 'scale(1)' }], { d: D.MEDIUM }),
    shake: el => play(el, [0, -8, 8, -5.6, 5.6, -2.8, 2.8, 0].map(x => ({ transform: `translateX(${x}px)` })), { d: D.LONG, ease: 'LINEAR' }),
    wiggle: el => play(el, [0, -6, 6, -3.6, 3.6, 0].map(r => ({ transform: `rotate(${r}deg)` })), { d: D.LONG, ease: 'LINEAR' }),
    bounce: el => play(el, [0, -10, 0, -4, 0].map(y => ({ transform: `translateY(${y}px)` })), { d: D.LONG }),
    heartbeat: el => play(el, [1, 1.18, 1, 1.12, 1].map(s => ({ transform: `scale(${s})` })), { d: D.LONG + D.QUICK }),
    nudge: el => play(el, [0, 10, 0].map(x => ({ transform: `translateX(${x}px)` })), { d: D.MEDIUM + D.QUICK, iter: 2 }),
    // made with effect { } (the "Grow the package" section)
    jelly: el => play(el, [[1, 1], [1.25, 0.75], [0.85, 1.15], [1.1, 0.9], [0.95, 1.05], [1, 1]].map(([x, y]) => ({ transform: `scale(${x},${y})` })), { d: D.LONG, ease: 'LINEAR' }),
    async stamp(el) {
      const a = play(el, [{ opacity: 0, transform: 'scale(2.2) rotate(-12deg)' }, { opacity: 1, transform: 'scale(1) rotate(-12deg)' }], { d: D.MEDIUM, ease: 'OVERSHOOT' });
      await finished(a);
      play(el, [0, -3, 3, -2, 2, 0].map(x => ({ transform: `translateX(${x}px) rotate(-12deg)` })), { d: D.MEDIUM, ease: 'LINEAR' });
    },
    async heartBurst(el, tile) {
      const ring = tile.querySelector('.ad-burst');
      play(ring, [{ opacity: 0.7, transform: 'scale(.6)' }, { opacity: 0, transform: 'scale(2.2)' }], { d: D.LONG + D.SHORT, ease: 'DECELERATE' });
      el.classList.toggle('is-on');
      FX.jelly(el);
    },
    async countdown(el) {
      for (const t of ['3', '2', '1', 'Go']) {
        el.textContent = t;
        play(el, [{ opacity: 0, transform: 'scale(1.8)' }, { opacity: 1, transform: 'scale(1)' }], { d: D.MEDIUM, ease: 'OVERSHOOT' });
        await wait(700);
      }
    },
    idle(el) { // breathe after the screen has been still for a while
      el.getAnimations().forEach(a => a.cancel());
      setTimeout(() => loop(el, 'breathe-soft'), Math.max(isOff() ? 0 : 1200 * speed, 0));
    },
  };
  for (const [edge, [x, y]] of Object.entries(slideFrom)) {
    FX[`slideIn-${edge}`] = el => play(el, [{ opacity: 0, transform: `translate(${x}px,${y}px)` }, { opacity: 1, transform: 'none' }], { d: D.SHORT });
    FX[`slideOut-${edge}`] = el => { const a = play(el, [{ opacity: 1, transform: 'none' }, { opacity: 0, transform: `translate(${x}px,${y}px)` }], { d: D.SHORT, ease: 'ACCELERATE' }); restoreLater(el); return a; };
  }
  const ENTRANCE = {
    FADE: [{ opacity: 0 }, { opacity: 1 }],
    SLIDE_UP: [{ opacity: 0, transform: 'translateY(16px)' }, { opacity: 1, transform: 'none' }],
    SLIDE_START: [{ opacity: 0, transform: 'translateX(16px)' }, { opacity: 1, transform: 'none' }],
    POP: [{ opacity: 0, transform: 'scale(.85)' }, { opacity: 1, transform: 'scale(1)' }],
    ZOOM: [{ opacity: 0, transform: 'scale(.96)' }, { opacity: 1, transform: 'scale(1)' }],
  };
  for (const [name, frames] of Object.entries(ENTRANCE)) FX[`enter-${name}`] = (el, _t, delay = 0) => play(el, frames, { d: D.SHORT, delay });

  /* reveal / conceal: a circle from the point you tapped */
  function circle(el, show, e) {
    const r = el.getBoundingClientRect();
    const x = e && e.clientX ? e.clientX - r.left : r.width / 2;
    const y = e && e.clientY ? e.clientY - r.top : r.height / 2;
    const big = Math.hypot(Math.max(x, r.width - x), Math.max(y, r.height - y));
    const frames = [{ clipPath: `circle(0px at ${x}px ${y}px)` }, { clipPath: `circle(${big}px at ${x}px ${y}px)` }];
    const a = play(el, show ? frames : frames.reverse(), { d: D.MEDIUM, ease: 'EMPHASIZED' });
    if (!show) restoreLater(el);
    return a;
  }

  /* ---------- loops: spin, breathe, float, blink; stop() lands at rest ---------- */
  const LOOP = {
    spin: [[{ transform: 'rotate(0)' }, { transform: 'rotate(360deg)' }], { d: 1000, ease: 'LINEAR', dir: 'normal' }],
    breathe: [[{ transform: 'scale(1)' }, { transform: 'scale(1.06)' }], { d: 800 }],
    'breathe-soft': [[{ transform: 'scale(1)' }, { transform: 'scale(1.04)' }], { d: 1000 }],
    float: [[{ transform: 'translateY(0)' }, { transform: 'translateY(-6px)' }], { d: 1000 }],
    blink: [[{ opacity: 1 }, { opacity: 0.3 }], { d: 500 }],
    sweep: [[{ transform: 'rotate(0)' }, { transform: 'rotate(360deg)' }], { d: 1600, ease: 'LINEAR', dir: 'normal' }],
    ring: [[{ opacity: 0.9, transform: 'scale(.2)' }, { opacity: 0, transform: 'scale(1)' }], { d: 1600, ease: 'LINEAR', dir: 'normal' }],
    hint: [[{ opacity: 0.9, transform: 'scale(.6)' }, { opacity: 0, transform: 'scale(1.6)' }], { d: 1200, ease: 'DECELERATE', dir: 'normal' }],
  };
  function loop(el, name, delay = 0) {
    el.getAnimations().forEach(a => a.cancel());
    if (isOff()) return null; // ANIM_LOOPS / off: it stands still at rest
    const [frames, o] = LOOP[name];
    return el.animate(frames, { duration: o.d * speed, delay: delay * speed, easing: css(o.ease || 'STANDARD'), iterations: Infinity, direction: o.dir || 'alternate' });
  }
  function startLoops(root) {
    root.querySelectorAll('[data-loop]').forEach(el => {
      if (el.dataset.stopped) return;
      const rings = el.dataset.loop === 'ring' ? +el.dataset.rings || 1 : 0;
      loop(el, el.dataset.loop, rings ? (LOOP.ring[1].d / rings) * (+el.dataset.i || 0) : 0);
    });
  }

  /* ---------- values ---------- */
  const fmt = n => Math.round(n).toLocaleString('en-US');
  function countTo(el) {
    const to = +el.dataset.to;
    return tween(el, D.LONG * 2, 'STANDARD', f => (el.textContent = fmt(to * f)));
  }
  function typewriter(el) {
    const text = el.dataset.text;
    return tween(el, 35 * text.length, 'LINEAR', f => (el.textContent = text.slice(0, Math.round(text.length * f))));
  }
  function progressTo(el, to) {
    const from = parseFloat(el.style.width) || 0;
    const target = to ?? +el.dataset.to;
    const label = el.closest('.ad-stage')?.querySelector('.ad-progress-label');
    return tween(el, D.MEDIUM, 'STANDARD', f => {
      const v = from + (target - from) * f;
      el.style.width = `${v}%`;
      if (label) label.textContent = `${Math.round(v)}%`;
    });
  }

  /* ---------- lists ---------- */
  function stagger(list, entrance = 'SLIDE_UP', max = 14) {
    [...list.children].forEach((c, i) => play(c, ENTRANCE[entrance], { d: D.SHORT, delay: Math.min(i, max) * D.STAGGER }));
  }
  let rowId = 4;
  function addRow(list) {
    const li = document.createElement('div');
    li.className = 'ad-row';
    li.innerHTML = `<i></i><span>Item ${rowId++}</span><b data-fx="removeRow" role="button" tabindex="0" aria-label="Remove">×</b>`;
    list.prepend(li);
    const h = li.offsetHeight;
    play(li, [{ opacity: 0, height: '0px', transform: 'translateX(-12px)' }, { opacity: 1, height: `${h}px`, transform: 'none' }], { d: D.SHORT, fill: 'none' });
  }
  async function removeRow(row) {
    const h = row.offsetHeight;
    const a = play(row, [{ opacity: 1, height: `${h}px` }, { opacity: 0, height: '0px', paddingTop: 0, paddingBottom: 0 }], { d: D.SHORT, ease: 'ACCELERATE' });
    await finished(a);
    row.remove();
  }

  /* ---------- swap ---------- */
  async function swapText(el) {
    const texts = el.dataset.texts.split('|');
    const next = texts[(texts.indexOf(el.textContent.trim()) + 1) % texts.length];
    await finished(play(el, [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT / 2 }));
    el.textContent = next;
    play(el, [{ opacity: 0 }, { opacity: 1 }], { d: D.SHORT / 2 });
  }
  function crossfade(stage) {
    const [a, b] = stage.querySelectorAll('.ad-xf');
    const [from, to] = a.classList.contains('is-shown') ? [a, b] : [b, a];
    from.classList.remove('is-shown');
    to.classList.add('is-shown');
    play(from, [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT });
    play(to, [{ opacity: 0 }, { opacity: 1 }], { d: D.SHORT });
  }
  function showState(block, state) {
    block.querySelectorAll('[data-state-btn]').forEach(b => b.classList.toggle('is-on', b.dataset.state === state));
    block.querySelectorAll('.ad-panel').forEach(p => {
      const on = p.dataset.panel === state;
      if (on === p.classList.contains('is-shown')) return;
      p.classList.toggle('is-shown', on);
      play(p, on ? [{ opacity: 0 }, { opacity: 1 }] : [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT });
    });
  }
  /* showAnimated(visible), from where it is now: tap twice fast and the second picks up mid-way */
  function showAnimated(el) {
    const now = getComputedStyle(el).opacity;
    const visible = el.dataset.visible !== 'true';
    el.dataset.visible = String(visible);
    el.closest('.ad-tile').querySelector('.ad-call code').textContent = `view.showAnimated(${visible})`;
    play(el, [{ opacity: now }, { opacity: visible ? 1 : 0 }], { d: D.SHORT * 2 });
  }

  /* ---------- screens: res/anim, with fast_out_slow_in ---------- */
  const HOLD = [{ opacity: 1 }, { opacity: 1 }];
  const SCREEN = {
    SLIDE: {
      openEnter: [[{ opacity: 0, transform: 'translateX(8%)' }, { opacity: 1, transform: 'none' }], 300],
      openExit: [[{ opacity: 1, transform: 'scale(1)' }, { opacity: 0.85, transform: 'scale(.96)' }], 300],
      closeEnter: [[{ opacity: 0.85, transform: 'scale(.96)' }, { opacity: 1, transform: 'scale(1)' }], 300],
      closeExit: [[{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateX(8%)' }], 260],
    },
    RISE: {
      openEnter: [[{ opacity: 0, transform: 'translateY(10%)' }, { opacity: 1, transform: 'none' }], 320],
      openExit: [HOLD, 320], closeEnter: [HOLD, 320],
      closeExit: [[{ opacity: 1, transform: 'none' }, { opacity: 0, transform: 'translateY(10%)' }], 240],
    },
    FADE: {
      openEnter: [[{ opacity: 0 }, { opacity: 1 }], 250], openExit: [[{ opacity: 1 }, { opacity: 0 }], 250],
      closeEnter: [[{ opacity: 0 }, { opacity: 1 }], 250], closeExit: [[{ opacity: 1 }, { opacity: 0 }], 250],
    },
    ZOOM: {
      openEnter: [[{ opacity: 0, transform: 'scale(.92)' }, { opacity: 1, transform: 'scale(1)' }], 300],
      openExit: [HOLD, 320], closeEnter: [HOLD, 320],
      closeExit: [[{ opacity: 1, transform: 'scale(1)' }, { opacity: 0, transform: 'scale(.92)' }], 240],
    },
    NONE: { openEnter: [HOLD, 0], openExit: [HOLD, 0], closeEnter: [HOLD, 0], closeExit: [[{ opacity: 0 }, { opacity: 0 }], 0] },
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
      // startFrom(row): the new screen grows out of the row you tapped
      const pr = a.getBoundingClientRect(), rr = fromRow.getBoundingClientRect();
      const top = rr.top - pr.top, left = rr.left - pr.left, right = pr.right - rr.right, bottom = pr.bottom - rr.bottom;
      play(b, [{ clipPath: `inset(${top}px ${right}px ${bottom}px ${left}px round 10px)` }, { clipPath: 'inset(0 0 0 0 round 0)' }], { d: 320, ease: 'SCREEN' });
    } else {
      play(b, s.openEnter[0], { d: s.openEnter[1], ease: 'SCREEN' });
      play(a, s.openExit[0], { d: s.openExit[1], ease: 'SCREEN' });
    }
    await wait(1300);
    if (fromRow) {
      play(b, [{ opacity: 1 }, { opacity: 0 }], { d: 250, ease: 'SCREEN' });
    } else {
      play(b, s.closeExit[0], { d: s.closeExit[1], ease: 'SCREEN' });
      play(a, s.closeEnter[0], { d: s.closeEnter[1], ease: 'SCREEN' });
    }
    await wait(360);
    b.classList.remove('is-open');
    b.getAnimations().forEach(x => x.cancel());
    a.getAnimations().forEach(x => x.cancel());
    screenBusy = false;
  }

  /* ---------- RadarLoader ---------- */
  let loaderTimer = null;
  function loader(block, show, fast) {
    const ov = block.querySelector('.ad-loader');
    const fill = ov.querySelector('.ad-loader-fill');
    const cap = ov.querySelector('.ad-loader-cap');
    clearInterval(loaderTimer);
    if (show) {
      ov.classList.add('is-open');
      circle(ov, true);
      startLoops(ov);
      const caps = ['Getting things ready', 'Almost there', 'One moment'];
      let i = 0;
      cap.textContent = caps[0];
      fill.style.width = '0%';
      tween(fill, 3000, 'DECELERATE', f => (fill.style.width = `${90 * f}%`)); // creeps toward 90 until hide()
      loaderTimer = setInterval(() => { i = (i + 1) % caps.length; cap.textContent = caps[i]; play(cap, [{ opacity: 0 }, { opacity: 1 }], { d: D.SHORT }); }, Math.max(1200 * speed, 400));
    } else {
      tween(fill, D.SHORT, 'STANDARD', f => (fill.style.width = `${90 + 10 * f}%`));
      const a = play(ov, [{ opacity: 1 }, { opacity: 0 }], { d: fast ? D.QUICK : D.MEDIUM, delay: fast ? 0 : D.SHORT });
      finished(a).then(() => { ov.classList.remove('is-open'); ov.getAnimations().forEach(x => x.cancel()); });
    }
  }

  /* ---------- the spotlight tour ---------- */
  function tour(block, step) {
    const stage = block.querySelector('.ad-tour-screen');
    const spot = block.querySelector('.ad-spot');
    const bubble = block.querySelector('.ad-bubble');
    const hint = block.querySelector('.ad-taphint');
    const targets = [...block.querySelectorAll('[data-tour-step]')];
    block.dataset.step = step;
    if (step >= targets.length || step < 0) {
      play(spot, [{ opacity: 1 }, { opacity: 0 }], { d: D.SHORT }).finished.then(() => block.classList.remove('is-touring')).catch(() => {});
      bubble.classList.remove('is-shown');
      hint.classList.remove('is-shown');
      block.querySelector('[data-fx="tour"]').textContent = 'Start the tour';
      return;
    }
    const t = targets[step];
    const sr = stage.getBoundingClientRect(), r = t.getBoundingClientRect();
    const pad = 6, round = t.dataset.shape === 'circle';
    const size = round ? Math.max(r.width, r.height) + pad * 2 : 0;
    const box = round
      ? { left: r.left - sr.left + r.width / 2 - size / 2, top: r.top - sr.top + r.height / 2 - size / 2, width: size, height: size, radius: '9999px' }
      : { left: r.left - sr.left - pad, top: r.top - sr.top - pad, width: r.width + pad * 2, height: r.height + pad * 2, radius: '10px' };
    const first = !block.classList.contains('is-touring');
    block.classList.add('is-touring');
    const to = { left: `${box.left}px`, top: `${box.top}px`, width: `${box.width}px`, height: `${box.height}px`, borderRadius: box.radius };
    const from = first ? { ...to, opacity: 0 } : (({ left, top, width, height, borderRadius }) => ({ left, top, width, height, borderRadius }))(getComputedStyle(spot));
    play(spot, [from, { ...to, opacity: 1 }], { d: D.MEDIUM, ease: 'EMPHASIZED' });
    bubble.querySelector('b').textContent = t.dataset.title;
    bubble.querySelector('span').textContent = t.dataset.text;
    bubble.querySelector('small').textContent = `${step + 1} / ${targets.length}`;
    const below = box.top + box.height + 8;
    bubble.style.top = below + 90 < sr.height ? `${below}px` : `${Math.max(8, box.top - 98)}px`;
    bubble.classList.add('is-shown');
    play(bubble, [{ opacity: 0, transform: 'translateY(6px)' }, { opacity: 1, transform: 'none' }], { d: D.SHORT, delay: D.QUICK });
    hint.classList.toggle('is-shown', t.dataset.hint === 'true');
    hint.style.left = `${box.left + box.width / 2 - 14}px`;
    hint.style.top = `${box.top + box.height / 2 - 14}px`;
    if (t.dataset.hint === 'true') loop(hint, 'hint');
    block.querySelector('[data-fx="tour"]').textContent = step === targets.length - 1 ? 'Done' : 'Next';
  }

  /* ---------- timing ---------- */
  function runTracks(block) {
    block.querySelectorAll('[data-track]').forEach(dot => {
      const lane = dot.parentElement;
      const dist = lane.clientWidth - dot.offsetWidth;
      const [d, ease] = dot.dataset.track.split(':');
      play(dot, [{ transform: 'translateX(0)' }, { transform: `translateX(${dist}px)` }], { d: +d, ease });
    });
  }

  /* ---------- the hero: five calls, one scene ---------- */
  async function hero(block) {
    const coin = block.querySelector('.ad-coin'), coins = block.querySelector('.ad-coins');
    const bar = block.querySelector('.ad-hero-fill'), perks = block.querySelector('.ad-perks'), cta = block.querySelector('.ad-claim');
    cta.getAnimations().forEach(a => a.cancel());
    coins.textContent = '0';
    bar.style.width = '0%';
    [...perks.children].forEach(c => (c.style.opacity = isOff() ? '' : '0'));
    const lines = [...block.querySelectorAll('.ad-hero-code .ln')];
    const mark = i => lines.forEach((l, j) => l.classList.toggle('is-on', j === i));
    mark(0);
    await finished(FX.popIn(coin));
    FX.heartbeat(coin);
    mark(1);
    const counting = tween(coins, D.LONG * 2, 'STANDARD', f => (coins.textContent = fmt(1200 * f)));
    await wait(D.SHORT);
    mark(2);
    progressTo(bar, 80);
    await wait(D.MEDIUM);
    mark(3);
    [...perks.children].forEach(c => (c.style.opacity = ''));
    stagger(perks, 'SLIDE_UP', 12);
    await counting;
    mark(4);
    loop(cta, 'breathe');
  }

  /* ---------- the scale builder ---------- */
  function builder(block) {
    const v = n => block.querySelector(`[name="${n}"]`);
    const from = +v('from').value, to = +v('to').value, dur = v('dur').value, ease = v('ease').value;
    const repeat = +v('repeat').value, reverse = v('reverse').checked, fade = v('fade').checked;
    block.querySelector('[data-out="from"]').textContent = from.toFixed(2);
    block.querySelector('[data-out="to"]').textContent = to.toFixed(2);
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
    const codeEl = block.querySelector('.ad-builder-code code');
    codeEl.innerHTML = window.hljs ? hljs.highlight(code, { language: 'kotlin' }).value : code.replace(/</g, '&lt;');
    block.querySelector('.ad-builder-code textarea').value = code;
    const obj = block.querySelector('.ad-obj');
    const frames = [{ transform: `scale(${from})`, ...(fade ? { opacity: 0 } : {}) }, { transform: `scale(${to})`, ...(fade ? { opacity: 1 } : {}) }];
    play(obj, frames, { d: D[dur], ease, iter: repeat + 1, dir: reverse ? 'alternate' : 'normal' });
  }

  /* ---------- rubber band: drag past the edge, let go ---------- */
  function rubber(el) {
    let x0 = 0, dragging = false;
    el.addEventListener('pointerdown', e => { dragging = true; x0 = e.clientX; el.setPointerCapture(e.pointerId); el.getAnimations().forEach(a => a.cancel()); });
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
    const trigger = e.target.closest('[data-fx], [data-speed], [data-off], [data-state-btn], [data-screen], [data-loader]');
    const block = trigger && trigger.closest('.ad');
    if (!block) return;
    const tile = trigger.closest('.ad-tile') || block;
    const target = trigger.dataset.target ? block.querySelector(trigger.dataset.target) : tile.querySelector('.ad-obj');
    if (trigger.dataset.speed) return setSpeed(trigger.dataset.speed);
    if (trigger.hasAttribute('data-off')) return setOff(!off);
    if (trigger.hasAttribute('data-state-btn')) return showState(block, trigger.dataset.state);
    if (trigger.dataset.screen) return screen(block, trigger.dataset.screen);
    if (trigger.dataset.loader) return loader(block, trigger.dataset.loader === 'show', trigger.dataset.loader === 'fast');
    const name = trigger.dataset.fx;
    switch (name) {
      case 'reveal': return circle(target, true, e);
      case 'conceal': return circle(target, false, e);
      case 'showAnimated': return showAnimated(target);
      case 'swapText': return swapText(target);
      case 'crossfade': return crossfade(tile.querySelector('.ad-stage'));
      case 'count': return countTo(target);
      case 'type': return typewriter(target);
      case 'progress': {
        const next = +(trigger.dataset.to || (parseFloat(target.style.width) >= 80 ? 20 : 80));
        trigger.dataset.to = '';
        return progressTo(target, next);
      }
      case 'stagger': return stagger(target, trigger.dataset.entrance || 'SLIDE_UP', +(trigger.dataset.max || 14));
      case 'addRow': return addRow(block.querySelector('.ad-rows'));
      case 'removeRow': e.stopPropagation(); return removeRow(trigger.closest('.ad-row'));
      case 'startFrom': return screen(block, 'SLIDE', trigger);
      case 'loop': {
        const el = target;
        const tileEl = trigger.closest('.ad-tile');
        if (el.dataset.stopped) { delete el.dataset.stopped; loop(el, el.dataset.loop); tileEl.classList.remove('is-stopped'); }
        else { el.dataset.stopped = '1'; el.getAnimations().forEach(a => a.cancel()); tileEl.classList.add('is-stopped'); }
        return;
      }
      case 'tour': return tour(block, block.classList.contains('is-touring') ? +block.dataset.step + 1 : 0);
      case 'tourSkip': return tour(block, -1);
      case 'tracks': return runTracks(block);
      case 'hero': return hero(block);
      case 'magnify': {
        tile.querySelectorAll('.ad-chip').forEach(c => {
          const on = c === trigger.closest('.ad-chip') || c === trigger;
          if (on === c.classList.contains('is-on')) return;
          c.classList.toggle('is-on', on);
          play(c, [{ transform: getComputedStyle(c).transform }, { transform: on ? 'scale(1.12)' : 'scale(1)' }], { d: D.MEDIUM, ease: on ? 'OVERSHOOT' : 'STANDARD', fill: 'forwards' });
        });
        return;
      }
      default: {
        const fn = FX[name];
        if (!fn) return;
        if (target && target.classList.contains('is-gone')) target.classList.remove('is-gone');
        return fn(target, tile);
      }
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
    root.style.setProperty('--ad-speed', speed);
    root.classList.toggle('ad-off', isOff());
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
    if (bar && 'IntersectionObserver' in window) {
      const io = new IntersectionObserver(([en]) => {
        if (!bar.isConnected) return io.disconnect();
        bar.classList.toggle('is-floating', !en.isIntersecting && en.boundingClientRect.top < 0);
      });
      io.observe(bar.parentElement);
    }
    root.querySelectorAll('.ad-rubber').forEach(el => { if (!el.dataset.bound) { el.dataset.bound = '1'; rubber(el); } });
    root.querySelectorAll('.ad-builder').forEach(builder);
    root.querySelectorAll('[data-count-now]').forEach(countTo);
    const h = root.querySelector('.ad-hero');
    if (h) requestAnimationFrame(() => hero(h));
  };
})();
