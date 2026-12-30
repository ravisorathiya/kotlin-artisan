/* Copies the libraries and fonts the site uses into docs/vendor/, so it needs no CDN. Versions: package.json. */
const fs = require('fs');
const path = require('path');
const out = path.join(__dirname, '../docs/vendor');
const from = (p) => path.join(__dirname, 'node_modules', p);
fs.mkdirSync(out, { recursive: true });
const hljs = '@highlightjs/cdn-assets/';
const files = {
  'vue.js': 'vue/dist/vue.global.prod.js',
  'marked.js': 'marked/marked.min.js',
  'highlight.js': hljs + 'highlight.min.js',
  'highlight-powershell.js': hljs + 'languages/powershell.min.js',
  'highlight-kotlin.js': hljs + 'languages/kotlin.min.js',
  'highlight-groovy.js': hljs + 'languages/groovy.min.js',
  'instrument-sans.woff2': '@fontsource-variable/instrument-sans/files/instrument-sans-latin-wght-normal.woff2',
  'instrument-sans-ext.woff2': '@fontsource-variable/instrument-sans/files/instrument-sans-latin-ext-wght-normal.woff2',
  'jetbrains-mono.woff2': '@fontsource-variable/jetbrains-mono/files/jetbrains-mono-latin-wght-normal.woff2',
  'vue.LICENSE': 'vue/LICENSE',
  'marked.LICENSE': 'marked/LICENSE.md',
  'highlight.LICENSE': hljs + 'LICENSE',
  'instrument-sans.LICENSE': '@fontsource-variable/instrument-sans/LICENSE',
  'jetbrains-mono.LICENSE': '@fontsource-variable/jetbrains-mono/LICENSE',
};
for (const [name, src] of Object.entries(files)) fs.copyFileSync(from(src), path.join(out, name));

const latin = 'U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD';
const face = (family, file, weight, range) => `@font-face{font-family:"${family}";font-style:normal;font-display:swap;font-weight:${weight};src:url(${file}) format("woff2")${range ? `;unicode-range:${range}` : ''}}`;
fs.writeFileSync(path.join(out, 'fonts.css'), [
  face('Instrument Sans', 'instrument-sans-ext.woff2', '400 700', 'U+0100-0130,U+0132-0151,U+0154-02BA,U+1E00-1E9F,U+1EF2-1EFF'),
  face('Instrument Sans', 'instrument-sans.woff2', '400 700', latin),
  face('JetBrains Mono', 'jetbrains-mono.woff2', '100 800', latin),
].join('\n') + '\n');
console.log(`docs/vendor: ${Object.keys(files).length + 1} files`);
