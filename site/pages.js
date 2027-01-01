// Gives every docs page an address of its own that search engines can read: docs/basics/theme/index.html, with the
// page's title, description, canonical link and full text in the HTML. The site itself still draws the page from its
// Markdown, so these files are only the way in. Also writes docs/sitemap.xml and the page list in docs/index.html.
//
//   npm run pages      after a page's text, docs/index.html or the sidebar changed (npm run build runs it too)
const fs = require('fs'), path = require('path'), vm = require('vm'), crypto = require('crypto');

const DOCS = path.join(__dirname, '../docs');
const SITE = 'https://ravisorathiya.github.io/kotlin-artisan/';
const read = (file) => fs.readFileSync(path.join(DOCS, file), 'utf8').replace(/\r\n?/g, '\n');
const esc = (s) => s.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

/** app.js itself, without a browser: its sidebar, its Markdown and its titles, so both sides always agree. */
function site() {
  const node = { classList: { contains: () => false } };
  const context = vm.createContext({
    URL, console, setTimeout, matchMedia: () => ({ matches: false }),
    Vue: { createApp: () => ({ mount() {} }), nextTick() {} },
    marked: require('marked').marked,
    hljs: require('@highlightjs/cdn-assets/highlight.min.js'),
    location: new URL(SITE), // app.js starts on the page in the address bar: home
    document: { currentScript: { src: SITE + 'app.js' }, documentElement: node },
  });
  vm.runInContext(read('live.js') + '\n' + read('home.js') + '\n' + read('run.js') + '\n' + read('app.js') + '\n;globalThis.site = { PAGES, RUN, RUN_GROUPS, SIDEBAR, SEO_HOME, renderMarkdown, seoOf, href };', context);
  return context.site;
}
const { PAGES, RUN, RUN_GROUPS, SIDEBAR, SEO_HOME, renderMarkdown, seoOf, href } = site();

/** The page as plain HTML: no buttons, icons or copy sources. */
const plain = (html) => html
  .replace(/<(svg|button|textarea)\b[^]*?<\/\1>/g, '').replace(/<span class="code-(?:gut|band)"[^]*?<\/span>/g, '')
  .replace(/<a class="anchor"[^]*?<\/a>/g, '').replace(/ (?:tabindex|style|data-[a-z]+)="[^"]*"/g, '')
  .replace(/<pre>[^]*?<\/pre>/g, (pre) => pre.replace(/<\/?span[^>]*>/g, ''));

const nav = `<nav aria-label="All pages">\n    <p><a href="${href(RUN.path)}">${RUN.text}</a></p>\n${SIDEBAR.map((g) => `    <p>${esc(g.text)}</p>\n    <ul>\n` +
  g.items.map((p) => `      <li><a href="${href(p.path)}">${esc(p.text)}</a></li>`).join('\n') + '\n    </ul>').join('\n')}\n  </nav>`;
const fallback = (html, body) => {
  const from = html.indexOf('<noscript>'), to = html.indexOf('</noscript>');
  return `${html.slice(0, from)}<noscript>\n  ${body}\n${html.slice(to)}`;
};

const index = fallback(read('index.html'), `<h1>kotlin-artisan: the artisan for Android developers</h1>
  <p>${esc(SEO_HOME.desc)}</p>
  ${nav}
  <p>Open source under the MIT licence: <a href="https://github.com/ravisorathiya/kotlin-artisan">github.com/ravisorathiya/kotlin-artisan</a>.</p>`);
fs.writeFileSync(path.join(DOCS, 'index.html'), index);

/** See It Run without a browser: the commands by group, and what each one is for. */
const runText = `<main><h1>${RUN.text}</h1>\n${RUN_GROUPS.map((g) => `  <h2>${esc(g.name)}: ${esc(g.about)}</h2>\n  <ul>\n` +
  g.cmds.map((c) => `    <li><code>artisan ${esc(c.cmd)}</code> ${esc(c.say)} <a href="${href(c.page)}">Read more</a></li>`).join('\n') + '\n  </ul>').join('\n')}\n  </main>`;

for (const page of [RUN, ...PAGES]) {
  const folder = page.path.replace(/^\/|\/$/g, '');
  const url = SITE + folder + '/';
  const md = page.file ? read('content/' + page.file) : '';
  const { title, desc } = seoOf(page);
  const crumbs = [['kotlin-artisan', SITE], ...(page.group ? [[page.group, null]] : []), [page.text, url]];
  const data = [
    { '@context': 'https://schema.org', '@type': 'TechArticle', headline: page.text, description: desc, url, inLanguage: 'en',
      isPartOf: { '@type': 'WebSite', name: 'kotlin-artisan', url: SITE }, author: { '@type': 'Person', name: 'ravisorathiya', url: 'https://github.com/ravisorathiya' } },
    { '@context': 'https://schema.org', '@type': 'BreadcrumbList',
      itemListElement: crumbs.map(([name, item], i) => ({ '@type': 'ListItem', position: i + 1, name, ...(item ? { item } : {}) })) },
  ];
  const put = (html, id, value) => html.replace(new RegExp(`(id="${id}" content=")[^"]*`), (m, a) => a + esc(value));
  let html = index.replace(/<title>[^<]*/, () => `<title>${esc(title)}`)
    .replace(/(<link rel="canonical" href=")[^"]*/, (m, a) => a + url)
    .replace('property="og:type" content="website"', 'property="og:type" content="article"')
    .replace(/(<script type="application\/ld\+json">)[^]*?(<\/script>)/, (m, a, b) => `${a}\n  ${JSON.stringify(data).replace(/</g, '\\u003c')}\n  ${b}`)
    .replace(/((?:href|src)=")(?=(?:assets|vendor|style\.css|app\.js|live\.js|home\.js|run\.js))/g, '$1' + '../'.repeat(folder.split('/').length));
  for (const id of ['og-title', 'tw-title']) html = put(html, id, title);
  for (const id of ['seo-desc', 'og-desc', 'tw-desc']) html = put(html, id, desc);
  html = put(html, 'og-url', url);
  html = fallback(html, (page === RUN ? runText : md ? `<main class="doc prose">${plain(renderMarkdown(md, false, page.path))}</main>` : `<h1>${esc(page.text)}</h1>`) + `\n  ${nav}`);
  // the page's text comes down beside the scripts, so app.js has it for its first draw
  if (md) html = html.replace('</head>', `  <link rel="preload" href="${'../'.repeat(folder.split('/').length)}content/${page.file}" as="fetch" crossorigin>\n</head>`);
  // DocsLinksTest compares this with the Markdown, so a page can't go out of date
  if (md) html = html.replace('<head>', `<head>\n  <!-- written by site/pages.js from content/${page.file} ${crypto.createHash('sha256').update(md).digest('hex').slice(0, 12)} -->`);
  fs.mkdirSync(path.join(DOCS, folder), { recursive: true });
  fs.writeFileSync(path.join(DOCS, folder, 'index.html'), html);
}

fs.writeFileSync(path.join(DOCS, 'sitemap.xml'), `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${['', 'run/', ...PAGES.map((p) => p.path.replace(/^\/|\/$/g, '') + '/')].map((p) => `  <url><loc>${SITE}${p}</loc></url>`).join('\n')}
</urlset>
`);
console.log(`docs/: ${PAGES.length} pages, sitemap.xml`);
