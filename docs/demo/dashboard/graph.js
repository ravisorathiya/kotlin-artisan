/* Where things go: the app map, the module graph and the treemap. Only numbers in, numbers out: no Vue, no page. */
(function (root) {
  const by = (list, key) => Object.fromEntries(list.map(x => [x[key], x]));
  const mean = a => a.reduce((s, n) => s + n, 0) / a.length;

  /* ---------- the app map: left to right from the screen that starts the app ---------- */
  const NODE = { w: 100, h: 178, label: 44 };
  const GAP = { col: 92, sub: 56, row: 26 };

  /**
   * [nodes] are { name, opens, launcher }. A node's column is how many taps it is from the start. A screen nothing opens
   * goes to its own part on the right (`apart` is where that starts).
   */
  function appMap(nodes) {
    const names = by(nodes, 'name'), incoming = {};
    nodes.forEach(n => n.opens.forEach(o => { if (names[o] && o !== n.name) (incoming[o] = incoming[o] || []).push(n.name); }));
    const seen = {}, rows = nodes.length > 60 ? 6 : nodes.length > 30 ? 5 : nodes.length > 16 ? 4 : 3;

    const layers = starts => {
      const out = [];
      let now = starts.filter(s => !seen[s]);
      now.forEach(s => { seen[s] = true; });
      while (now.length) {
        out.push(now);
        const next = [];
        now.forEach(n => names[n].opens.forEach(o => { if (names[o] && !seen[o]) { seen[o] = true; next.push(o); } }));
        now = next;
      }
      return out;
    };

    let starts = nodes.filter(n => n.launcher).map(n => n.name);
    if (!starts.length) starts = nodes.filter(n => !incoming[n.name] && n.opens.length).map(n => n.name);
    if (!starts.length && nodes.length) starts = [nodes[0].name];
    const main = layers(starts);
    const rest = nodes.filter(n => !seen[n.name] && !incoming[n.name]).map(n => n.name);
    const apart = layers(rest);
    nodes.forEach(n => { if (!seen[n.name]) apart.push(...layers([n.name])); }); // a circle nothing leads to

    const at = {}, cellH = NODE.h + NODE.label + GAP.row;
    let x = 0, order = 0;
    const place = list => list.forEach(layer => {
      const pull = n => { const up = (incoming[n] || []).filter(u => at[u]); return up.length ? mean(up.map(u => at[u].y)) : 0; };
      const sorted = layer.slice().sort((a, b) => pull(a) - pull(b));
      for (let i = 0; i < sorted.length; i += rows) {
        const col = sorted.slice(i, i + rows);
        col.forEach((n, j) => { at[n] = { x, y: (j - (col.length - 1) / 2) * cellH, step: order }; });
        x += NODE.w + (i + rows < sorted.length ? GAP.sub : GAP.col);
      }
      order++;
    });
    place(main);
    const apartX = apart.length ? x + 20 : null;
    if (apart.length) { x += 60; place(apart); }

    const ys = Object.values(at).map(p => p.y);
    const top = Math.min(0, ...ys), low = Math.max(0, ...ys) + NODE.h + NODE.label;
    const edges = [];
    nodes.forEach(n => [...new Set(n.opens)].forEach(o => {
      if (!at[o] || o === n.name) return;
      const a = at[n.name], b = at[o], my = NODE.h / 2;
      let d;
      if (b.x > a.x) { // ahead: side to side
        const x1 = a.x + NODE.w, y1 = a.y + my, x2 = b.x - 5, y2 = b.y + my, k = Math.max(34, (x2 - x1) / 2);
        d = `M${x1},${y1} C${x1 + k},${y1} ${x2 - k},${y2} ${x2},${y2}`;
      } else if (b.x === a.x) { // the same column: around the side
        const x1 = a.x + NODE.w, y1 = a.y + my + 22, y2 = b.y + my + (b.y > a.y ? -22 : 22), k = x1 + 46;
        d = `M${x1},${y1} C${k},${y1} ${k},${y2} ${x1 + 5},${y2}`;
      } else if (b.y !== a.y) { // back, another row: out of the left side
        const x1 = a.x, y1 = a.y + my + 30, x2 = b.x + NODE.w + 5, y2 = b.y + my + 30, k = Math.max(34, (x1 - x2) / 2);
        d = `M${x1},${y1} C${x1 - k},${y1} ${x2 + k},${y2} ${x2},${y2}`;
      } else { // back, the same row: over the top
        const x1 = a.x + NODE.w / 2, x2 = b.x + NODE.w / 2, up = Math.min(a.y, b.y) - 34 - (a.x - b.x) * .05;
        d = `M${x1},${a.y} C${x1},${up} ${x2},${up} ${x2},${b.y - 5}`;
      }
      edges.push({ id: n.name + '>' + o, from: n.name, to: o, d, step: a.step });
    }));
    const pad = 58;
    return {
      nodes: nodes.map(n => ({ ...n, ...at[n.name] })), edges, apartX, node: NODE,
      box: { x: -pad, y: top - pad - 8, w: Math.max(NODE.w, x - GAP.col) + pad * 2, h: low - top + pad * 2 },
    };
  }

  /** One node per module, for an app with too many screens to show at once. */
  function byModule(screens) {
    const home = Object.fromEntries(screens.map(s => [s.name, s.module])), out = {};
    screens.forEach(s => {
      const g = out[s.module] = out[s.module] || { name: s.module, group: true, launcher: false, opens: [], screens: [] };
      g.screens.push(s.name);
      g.launcher = g.launcher || s.launcher;
      s.opens.forEach(o => { if (home[o] && home[o] !== s.module && !g.opens.includes(home[o])) g.opens.push(home[o]); });
    });
    return Object.values(out);
  }

  /* ---------- the module graph: a module stands right of everything that uses it ---------- */
  function moduleGraph(mods) {
    const names = by(mods, 'name'), depth = {};
    const walk = (name, on) => {
      if (depth[name] != null) return depth[name];
      if (on.includes(name)) return 0; // a circle
      const up = names[name].usedBy.filter(u => names[u]);
      const v = up.length ? 1 + Math.max(...up.map(u => walk(u, on.concat(name)))) : 0;
      return on.length && up.some(u => on.includes(u)) ? v : (depth[name] = v);
    };
    const columns = [];
    mods.forEach(m => { const c = walk(m.name, []); (columns[c] = columns[c] || []).push(m); });
    const list = columns.filter(Boolean), W = 138, H = 56, gx = 42, gy = 14, at = {};
    const tall = Math.max(1, ...list.map(c => c.length)), most = Math.max(1, ...mods.map(m => m.lines));
    list.forEach((c, i) => {
      const pull = m => { const u = m.usedBy.filter(x => at[x]); return u.length ? mean(u.map(x => at[x].y)) : 1e6; };
      c.slice().sort((a, b) => pull(a) - pull(b)).forEach((m, j) => { at[m.name] = { x: 4 + i * (W + gx), y: 4 + (j + (tall - c.length) / 2) * (H + gy) }; });
    });
    const edges = mods.flatMap(m => m.uses.filter(u => at[u]).map(u => {
      const a = at[m.name], b = at[u], x1 = a.x + W, y1 = a.y + H / 2, x2 = b.x, y2 = b.y + H / 2, k = Math.max(24, (x2 - x1) / 2);
      return { id: m.name + '>' + u, from: m.name, to: u, d: `M${x1},${y1} C${x1 + k},${y1} ${x2 - k},${y2} ${x2},${y2}` };
    }));
    return { W, H, w: list.length * (W + gx) - gx + 8, h: tall * (H + gy) - gy + 8, edges, nodes: mods.map(m => ({ ...m, ...at[m.name], share: m.lines / most })) };
  }

  /* ---------- the treemap: area = size, blocks as square as they get ---------- */
  function treemap(items, W, H) {
    const list = items.filter(i => i.n > 0).sort((a, b) => b.n - a.n), out = [];
    let left = list.reduce((s, i) => s + i.n, 0), x = 0, y = 0, w = W, h = H, i = 0;
    while (i < list.length) {
      const scale = w * h / left, side = Math.min(w, h);
      const worst = row => {
        const s = row.reduce((t, r) => t + r.n, 0) * scale;
        return Math.max(side * side * row[0].n * scale / (s * s), s * s / (side * side * row[row.length - 1].n * scale));
      };
      let row = [list[i]];
      while (i + row.length < list.length && worst(row.concat(list[i + row.length])) <= worst(row)) row.push(list[i + row.length]);
      const sum = row.reduce((t, r) => t + r.n, 0), thick = sum * scale / side;
      let off = 0;
      row.forEach(r => {
        const len = r.n / sum * side;
        out.push(w >= h ? { ...r, x, y: y + off, w: thick, h: len } : { ...r, x: x + off, y, w: len, h: thick });
        off += len;
      });
      if (w >= h) { x += thick; w -= thick; } else { y += thick; h -= thick; }
      left -= sum; i += row.length;
    }
    return out;
  }

  root.GRAPH = { appMap, byModule, moduleGraph, treemap };
})(typeof window === 'undefined' ? globalThis : window);
