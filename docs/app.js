/* kotlin-artisan docs: Vue 3 + Tailwind (both from a CDN), no build step. Pages are Markdown files in content/. */
const { createApp, nextTick } = Vue;

const REPO = 'https://github.com/ravisorathiya/kotlin-artisan';
const RAW = 'https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/';
const FALLBACK_VERSION = 'v0.25.10';

/* Search and social metadata. index.html holds the same values for crawlers that don't run JavaScript. */
const SITE_URL = 'https://ravisorathiya.github.io/kotlin-artisan/';
const SEO_HOME = {
  title: 'kotlin-artisan · the artisan for Android developers',
  desc: 'The artisan for Android developers: one command sets up Firebase, ads, networking, languages and whole screens, and teaches your AI agent how.',
};
/** Sets the title, description and social tags of the page on screen (the hash route is the page's address). */
function setSeo(title, desc, hash = '') {
  const put = (id, value) => { const el = document.getElementById(id); if (el) el.setAttribute('content', value); };
  const text = desc.replace(/\s+/g, ' ').trim().slice(0, 158);
  document.title = title;
  put('seo-desc', text); put('og-desc', text); put('tw-desc', text);
  put('og-title', title); put('tw-title', title);
  const url = SITE_URL + hash;
  const og = document.getElementById('og-url');
  if (og) og.setAttribute('content', url);
}

/* The sidebar: one entry per page. `file` is under content/, `remote` is a file of the repo (always current). */
const SIDEBAR = [
  { text: 'Getting started', section: 'guide', items: [
    { text: 'Introduction', path: '/guide/introduction', file: 'guide/introduction.md' },
    { text: 'The steering wheel', path: '/guide/steering-wheel', file: 'guide/steering-wheel.md' },
    { text: 'Installation', path: '/guide/installation', file: 'guide/installation.md' },
    { text: 'Configuration', path: '/guide/configuration', file: 'guide/configuration.md' },
    { text: 'In your terminal', path: '/guide/terminal', file: 'guide/terminal.md' },
  ] },
  { text: 'Build PhotoCraft', section: 'build', items: [
    { text: 'The app we build', path: '/build/', file: 'build/index.md' },
    { text: '1. Create it', path: '/guide/first-app', file: 'guide/first-app.md' },
    { text: '2. Gallery, editor, preview', path: '/build/screens', file: 'build/screens.md' },
    { text: '3. Ads', path: '/build/ads', file: 'build/ads.md' },
    { text: '4. Events and Remote Config', path: '/build/firebase', file: 'build/firebase.md' },
    { text: '5. Translate, test, ship', path: '/build/ship', file: 'build/ship.md' },
  ] },
  { text: 'Architecture', section: 'architecture', items: [
    { text: 'The lifecycle', path: '/architecture/lifecycle', file: 'architecture/lifecycle.md' },
    { text: 'The structure', path: '/architecture/structure', file: 'architecture/structure.md' },
    { text: 'Modules and features', path: '/architecture/modules', file: 'architecture/modules.md' },
    { text: 'The container', path: '/architecture/container', file: 'architecture/container.md' },
    { text: 'Swap a driver', path: '/architecture/drivers', file: 'architecture/drivers.md' },
    { text: 'Navigation', path: '/architecture/navigation', file: 'architecture/navigation.md' },
    { text: 'Conventions', path: '/architecture/conventions', file: 'architecture/conventions.md' },
    { text: 'The config folder', path: '/architecture/configuration', file: 'architecture/configuration.md' },
    { text: 'Feature flags', path: '/architecture/flags', file: 'architecture/flags.md' },
    { text: 'The Override', path: '/architecture/override', file: 'architecture/override.md' },
    { text: 'Convention over configuration', path: '/architecture/philosophy', file: 'architecture/philosophy.md' },
    { text: 'Not another library', path: '/architecture/not-a-library', file: 'architecture/not-a-library.md' },
  ] },
  { text: 'The basics', section: 'basics', items: [
    { text: 'Screens', path: '/basics/screens', file: 'basics/screens.md' },
    { text: 'Theme', path: '/basics/theme', file: 'basics/theme.md' },
    { text: 'Animation', path: '/basics/animation', file: 'basics/animation.md' },
    { text: 'Preferences', path: '/basics/preferences', file: 'basics/preferences.md' },
    { text: 'Helpers', path: '/basics/helpers', file: 'basics/helpers.md' },
    { text: 'Network', path: '/basics/network', file: 'basics/network.md' },
    { text: 'Database', path: '/basics/database', file: 'basics/database.md' },
    { text: 'Languages', path: '/basics/languages', file: 'basics/languages.md' },
  ] },
  { text: 'Integrations', section: 'integrations', items: [
    { text: 'Firebase', path: '/integrations/firebase', file: 'integrations/firebase.md' },
    { text: 'Ads', path: '/integrations/ads', file: 'integrations/ads.md' },
    { text: 'Play Store', path: '/integrations/playstore', file: 'integrations/playstore.md' },
  ] },
  { text: 'Recipes', section: 'recipes', items: [
    { text: 'Ship a release', path: '/recipes/release', file: 'recipes/release.md' },
    { text: 'QA on a phone', path: '/recipes/qa', file: 'recipes/qa.md' },
    { text: 'Keep a project up to date', path: '/recipes/update', file: 'recipes/update.md' },
  ] },
  { text: 'Commands', section: 'commands', items: [
    { text: 'All commands', path: '/commands/', file: 'commands/index.md' },
    { text: 'Generators (make:)', path: '/commands/generators', file: 'commands/generators.md' },
    { text: 'Phone (app:)', path: '/commands/phone', file: 'commands/phone.md' },
    { text: 'Checks and lists', path: '/commands/checks', file: 'commands/checks.md' },
    { text: 'Open, build, tools', path: '/commands/tools', file: 'commands/tools.md' },
  ] },
  { text: 'Workspaces', section: 'workspace', items: [
    { text: 'Agent skills', path: '/workspace/skills', file: 'workspace/skills.md' },
    { text: 'AI agent workspace', path: '/workspace/ai', file: 'workspace/ai.md' },
    { text: 'Notes workspace', path: '/workspace/notes', file: 'workspace/notes.md' },
  ] },
  { text: 'Project', section: 'project', items: [
    { text: 'Changelog', path: '/changelog', remote: 'CHANGELOG.md' },
    { text: 'Contributing', path: '/contributing', remote: 'CONTRIBUTING.md' },
  ] },
];

const PAGES = SIDEBAR.flatMap(g => g.items.map(i => ({ ...i, group: g.text, section: g.section })));

const TOP_NAV = [
  { text: 'Docs', path: '/guide/introduction', section: 'guide' },
  { text: 'Tutorial', path: '/build/', section: 'build' },
  { text: 'Architecture', path: '/architecture/lifecycle', section: 'architecture' },
  { text: 'Modules', path: '/basics/screens', section: 'basics' },
  { text: 'Commands', path: '/commands/', section: 'commands' },
  { text: 'Changelog', path: '/changelog', section: 'project' },
];

/* ---------------- Markdown ---------------- */

const slug = s => s.toLowerCase().replace(/<[^>]+>/g, '').replace(/&[a-z]+;/g, '').replace(/[`'"]/g, '')
  .replace(/[^\p{L}\p{N}]+/gu, '-').replace(/^-+|-+$/g, '');
const escapeHtml = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

const LANG_ALIAS = { sh: 'bash', shell: 'bash', zsh: 'bash', console: 'bash', ps: 'powershell', ps1: 'powershell', kt: 'kotlin', kts: 'kotlin', text: 'plaintext', txt: 'plaintext', toml: 'ini' };

/** GitHub's file octicon, for a code block's title. */
const FILE_ICON = '<svg class="code-file" viewBox="0 0 16 16" width="14" height="14" aria-hidden="true"><path d="M2 1.75C2 .784 2.784 0 3.75 0h6.586c.464 0 .909.184 1.237.513l2.914 2.914c.329.328.513.773.513 1.237v9.586A1.75 1.75 0 0 1 13.25 16h-9.5A1.75 1.75 0 0 1 2 14.25Zm1.75-.25a.25.25 0 0 0-.25.25v12.5c0 .138.112.25.25.25h9.5a.25.25 0 0 0 .25-.25V6h-2.75A1.75 1.75 0 0 1 9 4.25V1.5Zm6.75.062V4.25c0 .138.112.25.25.25h2.688l-.011-.013-2.914-2.914-.013-.011Z"/></svg>';

/** A phone, for the PhotoCraft callout. */
const PHONE_ICON = '<svg class="demo-ic" viewBox="0 0 16 16" width="15" height="15" aria-hidden="true"><path d="M4.75 0h6.5C12.216 0 13 .784 13 1.75v12.5A1.75 1.75 0 0 1 11.25 16h-6.5A1.75 1.75 0 0 1 3 14.25V1.75C3 .784 3.784 0 4.75 0Zm0 1.5a.25.25 0 0 0-.25.25v12.5c0 .138.112.25.25.25h6.5a.25.25 0 0 0 .25-.25V1.75a.25.25 0 0 0-.25-.25ZM8 11.5a1 1 0 1 1 0 2 1 1 0 0 1 0-2Z"/></svg>';
const FOLDER_ICON = '<svg class="td-ic td-dir" viewBox="0 0 16 16" width="15" height="15" aria-hidden="true"><path d="M1.75 1A1.75 1.75 0 0 0 0 2.75v10.5C0 14.216.784 15 1.75 15h12.5A1.75 1.75 0 0 0 16 13.25v-8.5A1.75 1.75 0 0 0 14.25 3H7.5a.25.25 0 0 1-.2-.1l-.9-1.2C6.07 1.26 5.55 1 5 1H1.75Z"/></svg>';
const TREE_FILE_ICON = FILE_ICON.replace('class="code-file"', 'class="td-ic td-file"');
/** Inline `code` inside a diagram's text. */
const inlineCode = s => escapeHtml(s).replace(/`([^`]+)`/g, '<code>$1</code>');

/**
 * ```tree: a folder listing drawn as ASCII (├── │ └──) becomes a real tree.
 * A line is: the prefix (4 characters a level), the name (a folder ends in /), two or more spaces, a comment.
 */
function renderTree(text) {
  const rows = [];
  for (const line of text.split('\n')) {
    if (!line.trim()) continue;
    const m = /^((?:[│ ]   )*)([├└]── )?(.*)$/.exec(line);
    const depth = m[2] ? m[1].length / 4 + 1 : 0;
    const rest = m[3].trim();
    if (!m[2] && !/^\S/.test(line) && rows.length) {   // a wrapped comment: belongs to the row above
      rows[rows.length - 1].note += ' ' + rest;
      continue;
    }
    const [name, ...cols] = rest.split(/\s{2,}/);
    // three columns (a name, a class, a comment): the middle one is code
    const note = cols.length > 1 ? `\`${cols[0]}\` ${cols.slice(1).join(' ')}` : (cols[0] || '');
    rows.push({ depth, name, note });
  }
  const html = rows.map(r => {
    const dir = /\/$/.test(r.name) || r.depth === 0;   // the root is a folder or a package
    const name = `${dir ? FOLDER_ICON : TREE_FILE_ICON}<span>${escapeHtml(r.name)}</span>`;
    // a top-level row (often a long path) takes the whole width, so it doesn't widen the name column
    if (r.depth === 0) return `<div class="td-name td-root${dir ? ' is-dir' : ''}" style="--d:0">${name}${r.note ? `<span class="td-note">${inlineCode(r.note)}</span>` : ''}</div>`;
    return `<div class="td-name${dir ? ' is-dir' : ''}" style="--d:${r.depth}">${name}</div>` +
      `<div class="td-note" style="--d:${r.depth}">${inlineCode(r.note)}</div>`;
  }).join('');
  return `<div class="tree-d">${html}</div>`;
}

/**
 * ```flow: one row per line.
 *   A --> B --label--> C     arrows (<-- left, <--> both, <--label-- left with a label)
 *   A --> B | C | D          several targets
 *   "plain words"            a node that is prose, not code
 *   ... // note              a muted note at the end of the row
 *   (leading spaces)         a branch of the row above; an empty first node means "from the row above"
 *   # Title // subtitle      a titled group (a layer), up to the next #
 */
function renderFlow(text) {
  const arrow = /(?:^|\s)(<-->|-->|<--(?:([^\s-][^]*?)--)?|--([^\s-][^]*?)-->)(?=\s|$)/g;
  const node = (t, first) => {
    t = t.trim();
    if (!t) return '<span class="fd-hook" aria-hidden="true">↳</span>';
    const prose = /^".*"$/.test(t);
    const cls = prose ? 'fd-node is-prose' : `fd-node${first ? ' is-start' : ''}`;
    return `<span class="${cls}">${inlineCode(prose ? t.slice(1, -1) : t)}</span>`;
  };
  const nodes = (t, first) => t.includes(' | ')
    ? `<span class="fd-many">${t.split(' | ').map(x => node(x, false)).join('')}</span>` : node(t, first);
  let started = false;
  const row = (line) => {
    const indent = Math.min(3, Math.floor(line.match(/^ */)[0].length / 2));
    let body = line.trim(), note = '';
    const n = body.indexOf(' // ');
    if (n >= 0) { note = body.slice(n + 4); body = body.slice(0, n); }
    // node, arrow, node, arrow, node ...: each arrow stays with the node it points to when the row wraps
    const parts = [];
    let last = 0;
    for (const m of body.matchAll(arrow)) {
      const start = m.index + (m[0].length - m[0].trimStart().length);
      parts.push(nodes(body.slice(last, start), !started && last === 0));
      started = true;
      const [, tok, left, right] = m;
      const kind = tok === '<-->' ? 'both' : tok.startsWith('<') ? 'left' : 'right';
      const label = left || right || '';
      parts.push(`<span class="fd-arrow ${kind}">${label ? `<span class="fd-label">${inlineCode(label)}</span>` : ''}<span class="fd-line"></span></span>`);
      last = m.index + m[0].length;
    }
    parts.push(nodes(body.slice(last), !started));
    started = true;
    let html = parts[0];
    for (let k = 1; k < parts.length; k += 2) html += `<span class="fd-step">${parts[k]}${parts[k + 1]}</span>`;
    if (note) html += `<span class="fd-note">${inlineCode(note)}</span>`;
    return `<div class="fd-row" style="--i:${indent}">${html}</div>`;
  };
  let out = '', group = null;
  const close = () => { if (group !== null) { out += '</div></div>'; group = null; } };
  for (const line of text.split('\n')) {
    if (!line.trim()) continue;
    const g = /^#\s+(.*?)(?:\s+\/\/\s+(.*))?$/.exec(line.trim());
    if (g) {
      close();
      group = g[1];
      out += `<div class="fd-group"><p class="fd-title">${inlineCode(g[1])}${g[2] ? `<small>${inlineCode(g[2])}</small>` : ''}</p><div class="fd-rows">`;
      continue;
    }
    out += row(line);
  }
  close();
  return `<div class="flow-d">${out}</div>`;
}

function renderMarkdown(src, fromRepo) {
  src = src.replace(/\r\n?/g, '\n');   // files saved on Windows
  const used = {};
  const renderer = new marked.Renderer();
  renderer.heading = function ({ tokens, depth }) {
    const text = this.parser.parseInline(tokens);
    let id = slug(text) || 'section';
    if (used[id] != null) id = `${id}-${++used[id]}`; else used[id] = 0;
    if (depth === 1) return `<h1 id="${id}">${text}</h1>`;
    return `<h${depth} id="${id}"><a class="anchor" href="#${id}" data-anchor="${id}" aria-hidden="true">#</a>${text}</h${depth}>`;
  };
  // ```kotlin title="path/File.kt" diff
  //   title: a file header (where the code goes). diff: "+ " added, "- " removed, "  " unchanged (what changes).
  renderer.code = function ({ text, lang }) {
    const info = (lang || '').trim();
    const raw = info.split(/\s+/)[0].toLowerCase();
    if (raw === 'flow') return renderFlow(text);
    if (raw === 'tree') return renderTree(text);
    const name = LANG_ALIAS[raw] || raw || 'plaintext';
    const title = (info.match(/\btitle="([^"]+)"/) || [])[1];
    const diff = /(^|\s)diff(\s|$)/.test(info.replace(/\btitle="[^"]*"/, '').replace(/^\S+/, ''));
    const hl = (s) => {
      try { return hljs.getLanguage(name) && name !== 'plaintext' ? hljs.highlight(s, { language: name }).value : escapeHtml(s); }
      catch (e) { return escapeHtml(s); }
    };
    let body = '', copy = text;
    if (diff) {
      const rows = text.split('\n').map((line) => {
        const m = /^([+-])(?: |$)(.*)$/.exec(line);
        return m ? { kind: m[1] === '+' ? 'add' : 'del', code: m[2] } : { kind: 'ctx', code: line.replace(/^ {2}/, '') };
      });
      copy = rows.filter((r) => r.kind !== 'del').map((r) => r.code).join('\n');   // the code as it ends up
      body = rows.map((r) => `<span class="diff-line ${r.kind}">${hl(r.code) || ' '}</span>`).join('');
    } else body = hl(text);
    const label = raw && raw !== 'text' ? raw : '';
    const head = title
      ? `<div class="code-head code-title">${FILE_ICON}<span class="code-path">${escapeHtml(title)}</span><button class="copy-btn" data-copy>Copy</button></div>`
      : `<div class="code-head"><span>${label}</span><button class="copy-btn" data-copy>Copy</button></div>`;
    return `<div class="code-block${diff ? ' is-diff' : ''}${title ? ' has-title' : ''}">${head}` +
      `<pre><code class="hljs language-${name}">${body}</code></pre><textarea class="hidden" aria-hidden="true">${escapeHtml(copy)}</textarea></div>`;
  };
  renderer.link = function ({ href, title, tokens }) {
    const text = this.parser.parseInline(tokens);
    let url = href || '';
    // files of the repo, linked from the README-style files fetched from GitHub
    if (fromRepo && !/^([a-z]+:|#|\/)/i.test(url)) url = `${REPO}/blob/main/${url}`;
    const external = /^https?:/i.test(url);
    return `<a href="${url}"${title ? ` title="${escapeHtml(title)}"` : ''}${external ? ' target="_blank" rel="noopener"' : ''}>${text}</a>`;
  };
  renderer.table = function (token) {
    // long code like `purge [ai|ads|...]` or `Ads.setAppId(...).init(this)` may break after | . ( / ,
    // never inside a word
    let html = marked.Renderer.prototype.table.call(this, token)
      .replace(/<code>([^<]*)<\/code>/g, (m, c) => `<code>${c.replace(/([|/,(]|\.(?!\.))/g, '$1<wbr>')}</code>`);
    // each cell carries its column's name: phones show the rows as cards with these labels
    const labels = token.header.map(h => escapeHtml(h.text.replace(/[`*_]/g, '').trim()));
    html = html.replace(/<tr>([\s\S]*?)<\/tr>/g, (row, cells) => {
      let i = 0;
      return `<tr>${cells.replace(/<td(?=[\s>])/g, () => `<td data-label="${labels[i++] || ''}"`)}</tr>`;
    });
    const cols = token.header.length;
    return `<div class="table-wrap${cols > 2 ? ' is-wide' : ''}">${html}</div>`;
  };

  // ::: tip|warning|danger|info|details|demo [Title] ... :::   (VitePress-style blocks; demo: the PhotoCraft callout)
  const titles = { tip: 'Tip', warning: 'Warning', danger: 'Careful', info: 'Note', details: 'Details', demo: 'In PhotoCraft' };
  // innermost first: a body never holds a ::: line, so a tip inside steps closes the tip, not the steps
  const block = /^:::[ \t]*(tip|warning|danger|info|details|demo|steps)\b[ \t]*(.*)\n((?:(?!^:::)[^])*?)\n:::[ \t]*$/m;
  for (let m; (m = block.exec(src));) {
    const [all, kind, title, body] = m;
    const t = title.trim() || titles[kind];
    const html = kind === 'steps' ? `<div class="steps">\n\n${body}\n\n</div>`
      : kind === 'details' ? `<details class="custom-block details"><summary>${t}</summary>\n\n${body}\n\n</details>`
      : `<div class="custom-block ${kind}"><p class="custom-block-title">${kind === 'demo' ? PHONE_ICON : ''}${t}</p>\n\n${body}\n\n</div>`;
    // blank lines around it, so the Markdown after </div> isn't read as part of the HTML block
    src = src.slice(0, m.index) + `\n${html}\n` + src.slice(m.index + all.length);
  }
  return marked.parse(src, { renderer, gfm: true });
}

/* ---------------- loading pages ---------------- */

const cache = {};
async function loadPage(page) {
  if (cache[page.path]) return cache[page.path];
  let text;
  if (page.remote) {
    // the repo's own file, so the page is never out of date; the local copy (../) when served from a clone
    for (const url of [RAW + page.remote, '../' + page.remote]) {
      try { const r = await fetch(url); if (r.ok) { text = await r.text(); break; } } catch (e) { /* next */ }
    }
    if (text == null) text = `# ${page.text}\n\nCouldn't load it. Read it [on GitHub](${REPO}/blob/main/${page.remote}).`;
  } else {
    try {
      const r = await fetch('content/' + page.file);
      text = r.ok ? await r.text() : `# Not found\n\nThis page is missing: \`content/${page.file}\`.`;
    } catch (e) {
      // opened as a file: browsers don't let a page read files next to it
      text = location.protocol === 'file:'
        ? `# Preview with a local server\n\nBrowsers block pages opened from disk from loading the docs. From the repo root:\n\n\`\`\`sh\npython -m http.server 8000 -d docs\n\`\`\`\n\nThen open http://localhost:8000.`
        : `# Couldn't load this page\n\nCheck your connection and reload.`;
    }
  }
  return (cache[page.path] = text.replace(/\r\n?/g, '\n'));
}

/* Search index: each page split at its ## / ### headings. */
let index = null;
async function buildIndex() {
  if (index) return index;
  const entries = [];
  await Promise.all(PAGES.map(async p => {
    const md = await loadPage(p);
    let title = p.text, id = '', buf = [];
    const used = {};
    const flush = () => {
      const body = buf.join(' ').replace(/```[\s\S]*?```/g, ' ').replace(/[`*_>|#\[\]()]/g, ' ').replace(/\s+/g, ' ').trim();
      entries.push({ key: p.path + '#' + id, path: p.path, id, page: `${p.group} › ${p.text}`, title, body, lower: (title + ' ' + body).toLowerCase(), titleLower: title.toLowerCase() });
    };
    for (const line of md.split('\n')) {
      const m = /^(#{1,3})\s+(.*)$/.exec(line);
      if (m) {
        flush();
        buf = [];
        const text = m[2].replace(/`/g, '');
        let s = slug(marked.parseInline(m[2]));
        if (used[s] != null) s = `${s}-${++used[s]}`; else used[s] = 0;
        title = m[1].length === 1 ? p.text : text;
        id = m[1].length === 1 ? '' : s;
      } else buf.push(line);
    }
    flush();
  }));
  return (index = entries);
}

function search(entries, q) {
  const words = q.toLowerCase().split(/\s+/).filter(Boolean);
  if (!words.length) return [];
  const hits = [];
  for (const e of entries) {
    if (!words.every(w => e.lower.includes(w))) continue;
    let score = 0;
    for (const w of words) {
      if (e.titleLower.includes(w)) score += 10;
      if (e.titleLower.startsWith(w)) score += 5;
    }
    if (!e.id) score += 2;
    const at = e.body.toLowerCase().indexOf(words[0]);
    const snippet = at < 0 ? e.body.slice(0, 110) : (at > 40 ? '…' : '') + e.body.slice(Math.max(0, at - 40), at + 80);
    hits.push({ ...e, score, snippet });
  }
  return hits.sort((a, b) => b.score - a.score).slice(0, 12);
}

/* ---------------- the app ---------------- */

createApp({
  data: () => ({
    repo: REPO,
    sidebar: SIDEBAR,
    topNav: TOP_NAV,
    path: '/',
    html: '',
    renderedPath: '',
    loading: false,
    progress: 0,
    toc: [],
    activeId: '',
    menuOpen: false,
    dark: document.documentElement.classList.contains('dark'),
    version: FALLBACK_VERSION,
    released: '',          // the latest release's date (ISO), for the update card
    searchOpen: false,
    query: '',
    results: [],
    selected: 0,
    copied: '',
    installTab: 'Windows',
    installs: {
      'Windows': 'irm https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.ps1 | iex',
      'macOS / Linux': 'curl -fsSL https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/install.sh | sh',
    },
    terminal: [
      { cmd: 'artisan make:app --color red', note: '  # a new Studio project' },
      { c: '  ✓ 11 core modules: foundation · integration · platform' },
      { c: '  ✓ App.kt: Bootstrap.inject(this), the start in boot/' },
      { c: '  ✓ Splash → Language → Main ↔ Settings, 12 languages' },
      { c: '  ✓ :app:assembleDebug OK' },
      { cmd: 'artisan app:install', note: '            # run it on the phone' },
      { cmd: 'artisan check:events', note: '           # code vs event.md' },
    ],
    layers: [
      { name: 'platform', modules: ['base', 'bootstrap'], text: 'What every screen plugs into: BaseActivity, BaseViewModel, the one init chain.' },
      { name: 'integration', modules: ['firebase', 'ads', 'playstore'], text: 'One SDK each, wrapped: events, logs, Remote Config, every ad format, update and review.' },
      { name: 'foundation', modules: ['common', 'prefs', 'anim', 'theme', 'network', 'database'], text: 'Helpers, saved settings, every animation, the colour scheme, HTTP, the database.' },
    ],
    features: [
      { icon: '🏗️', title: 'A whole app in one command', text: 'Splash, Language, Main and Settings, wired to Firebase, ads, in-app update and review, in 12 languages. It builds before it says done.', link: '/guide/first-app' },
      { icon: '🧱', title: 'Modules in layers', text: 'Eleven core modules, each one job. The app depends on one of them, and App.kt starts them all with one line.', link: '/architecture/structure' },
      { icon: '🎨', title: 'One colour, both modes', text: 'Pick a vibrant brand colour. It stays the same in light and dark; only the surfaces change. Rebrand in one file.', link: '/basics/theme' },
      { icon: '💰', title: 'Ads in one line', text: 'A line in AdPlacements, one call in the screen. Shimmer, More Apps fallback, events and the console switch come with it.', link: '/integrations/ads' },
      { icon: '🔥', title: 'Firebase, kept in sync', text: 'Events checked against event.md, Remote Config from one-line keys, the event box for QA, release guards.', link: '/integrations/firebase' },
      { icon: '🤖', title: 'Agents know the map', text: 'The :ai workspace explains how the app fits together, so an agent adds a screen the way you would.', link: '/workspace/ai' },
    ],
    shots: [
      { src: 'assets/app.svg', alt: 'artisan app: a numbered picker of every phone command', cap: '$ artisan app' },
      { src: 'assets/strings.svg', alt: 'artisan check:strings: missing translations per module and language', cap: '$ artisan check:strings' },
      { src: 'assets/doctor.svg', alt: 'artisan doctor: Java, SDK, adb, phone, git and notes checks', cap: '$ artisan doctor' },
      { src: 'assets/stats.svg', alt: 'artisan stats: Kotlin and Java lines per module', cap: '$ artisan stats' },
    ],
  }),
  computed: {
    isHome() { return this.path === '/' || this.path === ''; },
    page() { return PAGES.find(p => p.path === this.path) || null; },
    section() { return this.page ? this.page.section : ''; },
    prev() { const i = PAGES.indexOf(this.page); return i > 0 ? PAGES[i - 1] : null; },
    next() { const i = PAGES.indexOf(this.page); return i >= 0 && i < PAGES.length - 1 ? PAGES[i + 1] : null; },
    editUrl() { return this.page && this.page.file ? `${REPO}/edit/main/docs/content/${this.page.file}` : REPO; },
    releaseUrl() { return `${REPO}/releases/latest`; },
    releasedText() {
      if (!this.released) return '';
      const d = new Date(this.released);
      if (isNaN(d)) return '';
      const days = Math.floor((Date.now() - d.getTime()) / 86400000);
      const ago = days <= 0 ? 'today' : days === 1 ? 'yesterday' : days < 30 ? days + ' days ago' : '';
      const date = d.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
      return ago ? date + ' · ' + ago : date;
    },
  },
  watch: {
    async query(q) {
      this.selected = 0;
      this.results = search(await buildIndex(), q);
    },
    dark: { immediate: true, handler(on) {
      document.getElementById('hljs-light').disabled = on;
      document.getElementById('hljs-dark').disabled = !on;
    } },
  },
  methods: {
    /* #/guide/installation#updating -> path + heading */
    parseHash() {
      const h = decodeURIComponent(location.hash.replace(/^#/, ''));
      if (!h.startsWith('/')) return { path: this.path || '/', anchor: h };
      const at = h.indexOf('#');
      return at < 0 ? { path: h, anchor: '' } : { path: h.slice(0, at), anchor: h.slice(at + 1) };
    },
    async route() {
      const { path, anchor } = this.parseHash();
      const changed = path !== this.path || !this.html;
      this.path = path;
      this.menuOpen = false;
      if (this.isHome) { setSeo(SEO_HOME.title, SEO_HOME.desc); window.scrollTo(0, 0); return; }
      if (changed) {
        const page = this.page;
        if (!page) { this.html = renderMarkdown(`# Page not found\n\nThere's no page at \`${path}\`. [Back to the introduction](#/guide/introduction).`); this.toc = []; return; }
        // keep the current page on screen while the next one loads; a skeleton only when it's slow
        let slow = null;
        if (!cache[page.path]) {
          this.progress = 0.3;
          slow = setTimeout(() => { if (this.path === path) this.loading = true; }, 250);
        }
        const md = await loadPage(page);
        clearTimeout(slow);
        if (this.path !== path) return;
        this.html = renderMarkdown(md, !!page.remote);
        this.renderedPath = page.path;
        this.loading = false;
        this.progress = 1;
        setTimeout(() => (this.progress = 0), 350);
        window.scrollTo({ top: 0 });
        await nextTick();
        this.buildToc();
        // the page's own description: its first real paragraph (not a tip's title)
        const lead = document.querySelector('.doc p:not(.custom-block-title)');
        setSeo(`${page.text} · kotlin-artisan`, lead?.textContent || SEO_HOME.desc, `#${page.path}`);
      }
      await nextTick();
      if (anchor) setTimeout(() => this.scrollTo(anchor, false), 180);
    },
    buildToc() {
      const el = this.$refs.article;
      if (!el) return;
      this.toc = [...el.querySelectorAll('h2, h3')].map(h => ({ id: h.id, level: +h.tagName[1], text: h.textContent.replace(/^#/, '').trim() }));
      this.onScroll();
    },
    scrollTo(id, push = true) {
      const el = document.getElementById(id);
      if (!el) return;
      el.scrollIntoView({ behavior: push ? 'smooth' : 'auto', block: 'start' });
      if (push) history.replaceState(null, '', `#${this.path}#${id}`);
      this.activeId = id;
    },
    onScroll() {
      if (this.isHome || !this.toc.length) return;
      let current = this.toc[0].id;
      for (const h of this.toc) {
        const el = document.getElementById(h.id);
        if (el && el.getBoundingClientRect().top < 120) current = h.id;
      }
      if (window.innerHeight + window.scrollY >= document.body.scrollHeight - 4) current = this.toc[this.toc.length - 1].id;
      this.activeId = current;
    },
    onArticleClick(e) {
      const copy = e.target.closest('[data-copy]');
      if (copy) {
        const text = copy.closest('.code-block').querySelector('textarea').value;
        navigator.clipboard.writeText(text).then(() => { copy.textContent = 'Copied'; setTimeout(() => (copy.textContent = 'Copy'), 1500); });
        return;
      }
      const a = e.target.closest('a[data-anchor]') || e.target.closest('a[href^="#"]:not([href^="#/"])');
      if (a) { e.preventDefault(); this.scrollTo(a.getAttribute('href').slice(1)); }
    },
    copy(text, key) {
      navigator.clipboard.writeText(text).then(() => { this.copied = key; setTimeout(() => (this.copied = ''), 1500); });
    },
    toggleDark() {
      this.dark = !this.dark;
      document.documentElement.classList.toggle('dark', this.dark);
      localStorage.setItem('theme', this.dark ? 'dark' : 'light');
    },
    async openSearch() {
      this.searchOpen = true;
      await nextTick();
      this.$refs.searchInput && this.$refs.searchInput.focus();
      buildIndex();
    },
    move(d) { if (this.results.length) this.selected = (this.selected + d + this.results.length) % this.results.length; },
    go(r) {
      if (!r) return;
      this.searchOpen = false;
      this.query = '';
      location.hash = r.path + (r.id ? '#' + r.id : '');
    },
    /** The latest release: its tag (the header badge) and its date (the update card). Once per tab session. */
    async fetchVersion() {
      try {
        const saved = JSON.parse(sessionStorage.getItem('artisan-release') || 'null');
        if (saved && saved.tag) { this.version = saved.tag; this.released = saved.date || ''; return; }
      } catch (e) { /* an old or broken entry: fetch again */ }
      try {
        const r = await fetch('https://api.github.com/repos/ravisorathiya/kotlin-artisan/releases/latest');
        if (r.ok) {
          const j = await r.json();
          if (j.tag_name) {
            this.version = j.tag_name;
            this.released = j.published_at || '';
            sessionStorage.setItem('artisan-release', JSON.stringify({ tag: j.tag_name, date: this.released }));
          }
        }
      } catch (e) { /* offline: keep the fallback */ }
    },
  },
  mounted() {
    window.addEventListener('hashchange', () => this.route());
    window.addEventListener('scroll', () => this.onScroll(), { passive: true });
    window.addEventListener('keydown', e => {
      if ((e.key === 'k' && (e.ctrlKey || e.metaKey)) || (e.key === '/' && !/input|textarea/i.test(document.activeElement.tagName))) {
        e.preventDefault();
        this.searchOpen ? (this.searchOpen = false) : this.openSearch();
      }
    });
    document.addEventListener('mouseover', e => {
      const a = e.target.closest && e.target.closest('a[href^="#/"]');
      if (!a) return;
      const p = PAGES.find(x => x.path === a.getAttribute('href').slice(1).split('#')[0]);
      if (p && !cache[p.path]) loadPage(p);
    }, { passive: true });
    this.route().then(() => (window.requestIdleCallback || setTimeout)(() => buildIndex(), 1200));
    this.fetchVersion();
  },
}).mount('#app');
