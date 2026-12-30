/*
 * The live terminal: ```live blocks and the Play buttons of the command lists. It types a command, prints what artisan
 * prints, and the phone next to it does what your phone would. Readers can type too: Tab completes, Enter runs.
 *
 * It is laid out like Android Studio, so the eye knows it: the editor on top, the terminal under it, the phone beside.
 *
 * A demo: the command it types -> `file` + `code` (what you write or read after it; the line starting with ">" lights
 * up, together with the part of the phone named in `phone.lit`), `out` (lines as artisan prints them; "+ path" is a created file), `phone` (what
 * changes on the phone, see .lv-phone in style.css; no `phone` = terminal only). DocsLinksTest checks that each one is a real command.
 */
const DEMOS = {
  'make:app --color purple': { out: ['+ config/app.kt', '+ core/foundation/theme/', '+ core/integration/firebase/', '+ core/integration/ads/', '✓ Screens: Splash -> Language (first launch) -> Main <-> Settings'], file: 'App.kt', code: 'class App : Application() {\n    override fun onCreate() {\n        super.onCreate()\n>       Bootstrap.inject(this)\n    }\n}', phone: { app: 'PhotoCraft', color: '#ab47bc', lit: 'title' } },
  'make:feature editor': { out: ['+ EditorActivity.kt', '+ EditorViewModel.kt', '+ EditorState.kt', '+ EditorAction.kt', '+ EditorEvent.kt', '✓ Open it from any module: open(Routes.EDITOR)'], file: 'GalleryActivity.kt', code: '// your one line\n>photo.onClick { open(Routes.EDITOR) }', phone: { app: 'Editor', screen: 'editor', lit: 'title' } },
  'make:screen preview': { out: ['+ PreviewActivity.kt', '+ PreviewViewModel.kt', '+ PreviewState.kt', '+ PreviewAction.kt', '+ PreviewEvent.kt'], file: 'EditorActivity.kt', code: '// same module, so no route\n>start<PreviewActivity>()', phone: { app: 'Preview', screen: 'editor', lit: 'title' } },
  'make:ads': { out: ['+ core/integration/ads/Ads.kt', '+ core/integration/ads/AdPlacements.kt'], file: 'EditorActivity.kt', code: '// load, shimmer, fallback, events:\n// all behind this line\n>Ads.native(this, AdPlacements.editor, binding.flNative)', phone: { app: 'Editor', screen: 'editor', ad: true, lit: 'ad' } },
  'make:firebase': { out: ['+ core/integration/firebase/', '+ remote/AdsConstant.kt'], file: 'EditorActivity.kt', code: 'binding.editorSave.onClick {\n>   firebaseEvent("editor_save_click")\n}', phone: { app: 'Editor', screen: 'editor', bubble: true, lit: 'bubble' } },
  'make:database --tables photo': { out: ['+ photo/Photo.kt', '+ photo/PhotoDao.kt', '+ AppDatabase.kt'], file: 'PhotoRepositoryImpl.kt', code: 'class PhotoRepositoryImpl(private val dao: PhotoDao) {\n>   fun photos(): Flow<List<Photo>> = dao.all()\n}' },
  'make:lang hi ar de': { out: ['+ values-hi/strings.xml', '+ values-ar/strings.xml', '+ values-de/strings.xml', '✓ Translations still to do: artisan check:strings'], file: 'values-de/strings.xml', code: '<!-- in English until you translate it -->\n><string name="save">Save</string> <!-- artisan: translate -->' },
  'app:install': { out: ['✓ Installed and launched com.demo.photocraft'], phone: { launch: true } },
  'make:apk --release': { out: ['Building :app:assembleRelease...', '  APK  release/apk/Ravi_PhotoCraft_v_1.2.0_12_12_2026.apk', 'Install on R5CT10XXXXX? [Y/n] y', '✓ Installed and launched com.demo.photocraft.'], file: 'app/build.gradle.kts', code: '// artisan wrote this on the first release\nrelease {\n>   signingConfig = signingConfigs.getByName("release")\n}', phone: { launch: true } },
  'make:aab --release': { out: ['Building :app:bundleRelease...', '  AAB  release/aab/Ravi_PhotoCraft_v_1.2.0_12_12_2026.aab', '  APK  the same name, ending in _universal.apk'], file: 'release/signing.properties', code: '# asked once, ignored by git\n>storeFile=upload.jks\nkeyAlias=upload' },
  'app:dark on': { out: ['✓ Theme: DARK'], file: 'activity_editor.xml', code: '<!-- one attribute, right in both modes -->\n<LinearLayout\n>   android:background="?attr/appBackground">', phone: { dark: true, lit: 'screen' } },
  'app:light': { out: ['✓ Theme: LIGHT'], phone: {}, from: { dark: true } },
  'app:font 1.5': { out: ['✓ Font scale: 1.5'], file: 'activity_editor.xml', code: '<Button\n>   android:textSize="16sp"\n    android:text="@string/save" />', phone: { font: true, lit: 'save' } },
  'app:rotate land': { out: ['✓ Rotation: land'], file: 'PlayerActivity.kt', code: 'override val screenConfig get() =\n    super.screenConfig.copy(\n>       orientation = Orientation.SENSOR,\n    )', phone: { land: true, lit: 'screen' } },
  'app:lang hi': { out: ['✓ App locale now: Locales for com.demo.photocraft for user 0 are [hi]'], file: 'values-hi/strings.xml', code: '<resources>\n>   <string name="save">सहेजें</string>\n</resources>', phone: { save: 'सहेजें', lit: 'save' } },
  'app:text "hello@example.com"': { out: ['✓ Typed 17 character(s) into the focused field.'], phone: { field: 'hello@example.com', lit: 'field' } },
  'app:demo on': { out: ['✓ Demo mode on: 12:00, full battery and signal, no notification icons.'], phone: { demo: true, lit: 'status' } },
  'app:shot home': { out: ['✓ Saved home.png'], phone: { shot: true, lit: 'screen' } },
  'app:clear': { out: ['✓ Cleared com.demo.photocraft and launched it fresh.'], phone: { launch: true } },
  'list:pipes': { out: [' Pipe              Runs      Used by', ' OrientationPipe   onCreate  PlayerActivity', ' KeepScreenOnPipe  onCreate  PlayerActivity'], file: 'PlayerActivity.kt', code: 'override val screenConfig get() =\n    super.screenConfig.copy(\n        orientation = Orientation.SENSOR,\n>       keepScreenOn = true,\n    )', phone: { app: 'Player', screen: 'editor', land: true, lit: 'screen' } },
  'route:list': { out: [' Route     Screen            Module', ' MAIN      MainActivity      :feature:main', ' EDITOR    EditorActivity    :feature:editor', ' SETTINGS  SettingsActivity  :app'], file: 'navigation/routes.kt', code: 'Routes.MAIN opens MainActivity::class\n>Routes.EDITOR opens EditorActivity::class needs "id"\nRoutes.SETTINGS opens SettingsActivity::class' },
  'config:show app': { out: [' Switch      Value   Note', ' EVENT_BOX   true    release: set false', ' LIVE_ADS    false   release: set true'], file: 'config/app.kt', code: 'object AppConfig {\n>   const val EVENT_BOX = true\n    const val LIVE_ADS = false\n}' },
  'make:pipe pip': { out: ['When does it run?  onLeave', '+ pipeline/pipes/PipPipe.kt', 'PipPipe, in pipeline.kt: PipPipe runs onLeave.'], file: 'PlayerActivity.kt', code: '// any screen can ask for it now\noverride val screenConfig\n>   get() = super.screenConfig.copy(pip = true)' },
  'make:guard premium --on editor': { out: ['+ navigation/guards/PremiumGuard.kt', 'Behind it now: Routes.EDITOR.'], file: 'navigation/guards/PremiumGuard.kt', code: 'object PremiumGuard : Guard {\n    override fun check(route: String) =\n>       if (Premium.active) letThrough()\n        else sendTo(Routes.PAYWALL)\n}' },
  'make:feature editor --layers': { out: ['+ feature/editor/domain/', '+ feature/editor/data/', '+ feature/editor/presentation/', '(EditorRepositoryImpl, bound in EditorServiceProvider, listed in Providers.kt)'], file: 'EditorServiceProvider.kt', code: '// the recipe card\n>singleton<EditorRepository> {\n>   EditorRepositoryImpl(app)\n>}' },
  'make:network': { out: ['+ core/foundation/network/'], file: 'PhotoRepositoryImpl.kt', code: '// the data, or the reason: never an exception\noverride suspend fun photos() =\n>   safeCall { api.photos() }' },
  'app:flag new_editor on': { out: ['✓ NEW_EDITOR = on on this phone (debug builds only). The app restarted.'], file: 'config/features.kt', code: 'object FeaturesConfig {\n>   val NEW_EDITOR by flag(false)\n}', phone: { app: 'New editor', screen: 'editor', launch: true, lit: 'title' } },
  'prompt "add a battery: reminders"': { out: ['✓ Copied, 29 lines. Paste it in your agent.'], file: 'what your agent reads', code: '## Skills for this job\n- artisan-new-battery\n## When done\n- A new text goes in every language: artisan check:strings\n- A new event gets its row in event.md: artisan check:events\n>Task: add a battery: reminders' },
  'prompt gallery "add a favourite button"': { out: ['✓ Copied, 27 lines. Paste it in your agent.'], file: 'what your agent reads', code: '## GalleryActivity\n- feature/gallery/.../GalleryActivity.kt\n## Skills for this job\n- artisan-database, artisan-feature\n>Task: add a favourite button' },
  'app:dashboard': { out: ['6 screens, 21 modules, 4 to fix.', '  Dashboard  ai/dashboard/index.html', '✓ Opened in your browser.'], file: 'MainActivity.kt', code: '// on the page: an arrow from Main to Gallery\nbinding.gallery.onClick {\n>   open(Routes.GALLERY)\n}' },
  'test editor': { out: [' FEATURES', '', '   PASS   Editor › Data', '  ✓ load gives an item with a title', '', '   FAIL   Editor › Screen', '  ✓ it shows what the repository has', '  ⨯ a failed load can be tried again', '', '  expected   Seven', '  but was    null', '  $ artisan prompt test:EditorViewModelTest', '', '  Tests:  1 failed, 2 passed (3)'], file: 'EditorViewModelTest.kt', code: '@Test\nfun `a failed load can be tried again`() = screen.test {\n    repo.fails = true\n    start()\n    repo.fails = false\n    send(EditorAction.Refresh)\n>   assertThat(state.message).isEqualTo("Seven")\n}' },
  'check:health': { out: ['== Health ==', ' Level  Area     What', " fix    Release  AppConfig.EVENT_BOX isn't ready for a release", ' fix    Ads      7 ad units with no live id', ' look   Events   28 events not in event.md', '4 to fix, 1 to look at.'], file: 'config/app.kt', code: 'object AppConfig {\n>   const val EVENT_BOX = true   // a release needs false\n    const val LIVE_ADS = false\n}' },
  'list:screens': { out: [' Screen           Route    Ads     Opens', ' SplashActivity   -        splash  MainActivity, LanguageActivity', ' MainActivity     MAIN     main    SettingsActivity, GalleryActivity', ' GalleryActivity  GALLERY  -       EditorActivity', ' EditorActivity   EDITOR   -       -'], file: 'GalleryActivity.kt', code: '// Opens: EditorActivity\n>open(Routes.EDITOR, "id" to photo.id)' },
  'check:events': { out: ['== event.md vs code ==', ' Problem          Event              Where', ' not in event.md  editor_save_click  EditorViewModel'], file: 'ai/event/event.md', code: '## Editor\n| Event | Fired from | When |\n>| editor_save_click | EditorViewModel | Save |' },
  'check:strings': { out: ['  Total missing: 0', '== Waiting for translation ==', ' Module         Lang  Keys', ' :feature:main  de    1'], file: 'values-de/strings.xml', code: '<!-- take the sticker off when it is translated -->\n><string name="save">Speichern</string>' },
  'make:ai': { out: ['+ ai/src/main/java/ai/README.md', '+ ai/src/main/java/ai/plan/', '+ ai/src/main/java/ai/workflow/', '+ ai/src/main/java/ai/skill/'], file: 'ai/workflow/v_1_0/phase_1.md', code: '## Changes\n- Save keeps the brightness\n\n## Bugs\n>- Rotate loses the crop: half fixed' },
  'doctor': { out: ['== Doctor ==', ' Check           Result  Detail', ' Java            OK      17.0.12, JAVA_HOME=C:/Java/jdk-17', ' Gradle wrapper  OK      gradlew.bat', ' App module      OK      :app -> com.demo.photocraft', ' Phone           OK      R5CT10XXXXX (SDK 35, 1 connected)', ' Git hooks       FAIL    off (optional: artisan hooks install)', '  1 problem(s).'] },
  'bump minor': { out: ['== Bump (app/build.gradle.kts) ==', '              Now    New', ' versionName  1.2.0  1.3.0', ' versionCode  7      8', "Write this? Type 'yes' to continue: yes", '✓ 1.2.0 (7) -> 1.3.0 (8)', '  Next: git commit -am "Version 1.3.0 (8)" && git tag v1.3.0'], file: 'app/build.gradle.kts', code: 'defaultConfig {\n>   versionCode = 8\n>   versionName = "1.3.0"\n}' },
  'app:logcat GlobalFirebaseEventNameTag': { out: ['Streaming tag(s): GlobalFirebaseEventNameTag  (Ctrl+C to stop)', 'D GlobalFirebaseEventNameTag: gallery_photo_click', 'D GlobalFirebaseEventNameTag: editor_save_click'], file: 'EditorActivity.kt', code: 'binding.editorSave.onClick {\n>   firebaseEvent("editor_save_click")\n}', phone: { app: 'Editor', screen: 'editor', lit: 'save' } },
  'install:skills': { out: ['== Agent skills ==', ' File                                      State', ' .claude/skills/artisan/SKILL.md           added', ' .claude/skills/artisan-feature/SKILL.md   added', ' .agents/skills/artisan-feature/SKILL.md   added', ' .cursor/rules/artisan-feature.mdc         added', '  Re-run after artisan updates; files you edited are kept, the new text goes next to them as .new.'] },
  'purge ads --dry-run': { out: ['✓ Dry run: nothing removed.'] },
};
/**
 * Kotlin with GitHub's colours. highlight.js marks keywords, strings and declared types only, so most lines of a screen
 * stay plain: this adds the calls, the properties, the class names and the constants. Strings and comments stay as they are.
 */
function kotlinHtml(code) {
  const html = hljs.highlight(code, { language: 'kotlin' }).value;
  const open = [], quiet = /hljs-(string|comment|doctag|meta|type|title|number|keyword|literal|built_in|symbol)/;
  return html.split(/(<[^>]*>)/).map((part) => {
    if (part[0] === '<') { if (part[1] === '/') open.pop(); else open.push(part); return part; }
    if (open.length && quiet.test(open[open.length - 1])) return part;
    return part.replace(/&\w+;|&#\w+;|(\.)?\b([A-Za-z_]\w*)\b/g, (all, dot, word, at, text) => {
      if (!word) return all;
      const rest = text.slice(at + all.length);
      const kind = /^[A-Z][A-Z0-9_]+$/.test(word) ? 'const' : /^[A-Z]/.test(word) ? 'type'
        : /^(&lt;[\w\s.,?*]+&gt;)?( ?\{|\()/.test(rest) ? 'call' : dot ? 'prop' : '';
      return kind ? `${dot || ''}<span class="hljs-${kind}">${word}</span>` : all;
    });
  }).join('');
}
const demoName = (cmd) => cmd.split(' ')[0];
/** The demo of a command (`app:dark`), or undefined. */
const demoFor = (name) => Object.keys(DEMOS).find((c) => demoName(c) === name);

const STILL = matchMedia('(prefers-reduced-motion: reduce)').matches;

/**
 * Plays `cmds` in `host`. One command: once, with Replay. Several: one after another until the reader takes over.
 * The See It Run page (run.js) has its own buttons: `picks: false` leaves these out, `onPlay` and `onState` keep its own up to date.
 */
function mountLive(host, cmds, { picks = true, first = cmds[0], onPlay, onState } = {}) {
  if (host.dataset.ready) return;
  host.dataset.ready = '1';
  const many = cmds.length > 1;
  const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
  host.innerHTML = `<div class="lv-stage"><div class="lv-ide"><div class="lv-bar"><i></i><i></i><i></i><span class="lv-file"></span><button class="lv-btn" data-toggle></button></div><pre class="lv-code"></pre>
    <div class="lv-tab">Terminal${many ? '<small>type a command, Tab completes, Enter runs</small>' : ''}</div>
    <div class="lv-body"><label class="lv-line"><b>$ artisan&nbsp;</b><span class="lv-edit"><span class="lv-ghost" aria-hidden="true"></span><input spellcheck="false" autocomplete="off" autocapitalize="off" aria-label="Type an artisan command"${many ? '' : ' readonly tabindex="-1"'}></span></label><div class="lv-out"></div></div></div>
    <div class="lv-desk" aria-hidden="true"><div class="lv-phone"><div class="lv-status"><span class="lv-time">9:41</span><span class="lv-icons">✉ ◔ 37%</span></div><div class="lv-app"><p class="lv-title"></p><div class="lv-grid"><i></i><i></i><i></i><i></i></div><div class="lv-field"></div><div class="lv-ad"><b>Ad</b><span></span></div><p class="lv-save"></p></div><span class="lv-bubble">⚡</span><span class="lv-flash"></span></div></div></div>
    ${many && picks ? `<div class="lv-picks">${cmds.map((c) => `<button data-pick="${esc(c).replace(/"/g, '&quot;')}">${esc(demoName(c))}</button>`).join('')}</div>` : ''}`;
  const $ = (q) => host.querySelector(q);
  const input = $('input'), ghost = $('.lv-ghost'), out = $('.lv-out'), phone = $('.lv-phone'), toggle = $('[data-toggle]');
  let run = 0, at = 0, seen = false, auto = many && !STILL, playing = false;

  const look = (p) => {
    phone.className = 'lv-phone ' + ['dark', 'font', 'land', 'demo', 'ad', 'bubble', 'shot', 'launch'].filter((k) => p[k]).map((k) => 'is-' + k).join(' ') + (p.screen ? ' is-editor' : '') + (p.lit ? ' lit-' + p.lit : '');
    phone.style.setProperty('--brand', p.color || '#ff2d20');
    $('.lv-title').textContent = p.app || 'PhotoCraft';
    $('.lv-save').textContent = p.save || 'Save';
    $('.lv-field').textContent = p.field || '';
    $('.lv-time').textContent = p.demo ? '12:00' : '9:41';
    $('.lv-icons').textContent = p.demo ? '▲ 100%' : '✉ ◔ 37%';
  };
  /** Opens the demo's file in the editor; `lit` lights the line that matters. */
  const edit = (demo, lit) => {
    $('.lv-file').textContent = demo?.file || 'PhotoCraft';
    const kind = /xml$/.test(demo?.file || '') ? 'xml' : 'kotlin';
    $('.lv-code').innerHTML = !demo?.code ? '' : demo.code.split('\n').map((l, i) => {
      const key = l[0] === '>';
      const src = key ? l.slice(1) : l, html = kind === 'kotlin' ? kotlinHtml(src) : hljs.highlight(src, { language: kind }).value;
      return `<span class="${key && lit ? 'is-lit' : ''}"><b>${i + 1}</b>${key && l[1] === ' ' ? ' ' + html : html}</span>`;
    }).join('');
  };
  const label = () => { toggle.textContent = playing || auto ? 'Pause' : 'Replay'; onState?.(playing || auto); };
  const line = (text) => {
    const el = document.createElement('div');
    const kind = text[0];
    el.className = kind === '+' ? 'is-new' : kind === '✓' ? 'is-ok' : '';
    if (!picks && !el.className) el.innerHTML = outputHtml(text);
    else el.textContent = kind === '✓' ? text.slice(2) : text;
    out.append(el);
  };
  const say = (text) => { out.textContent = ''; line(text); };

  /** Types and runs `cmd`. A newer run, or leaving the page, ends this one. */
  async function play(cmd, typed = false) {
    const id = ++run, demo = DEMOS[cmd];
    const live = () => id === run && host.isConnected;
    const wait = async (ms) => {
      if (!STILL) await new Promise((r) => setTimeout(r, ms));
      while (live() && !seen && !STILL) await new Promise((r) => setTimeout(r, 300));   // off screen: hold
      return live();
    };
    playing = true; label(); onPlay?.(cmd);
    at = Math.max(0, cmds.indexOf(cmd));
    host.querySelectorAll('[data-pick]').forEach((b) => b.classList.toggle('is-on', b.dataset.pick === cmd));
    out.textContent = ''; ghost.textContent = '';
    host.classList.toggle('no-phone', !demo.phone);
    host.classList.toggle('no-code', !demo.code);
    look(demo.from || {}); edit(null);
    if (!typed && !STILL) {
      input.value = '';
      if (!await wait(350)) return;
      for (const ch of cmd) { input.value += ch; if (!await wait(38 + Math.random() * 45)) return; }
      if (!await wait(380)) return;
    } else input.value = cmd;
    for (const text of demo.out) { line(text); if (!await wait(text[0] === '+' ? 170 : 90)) return; }
    // command -> code -> phone, a beat apart, so the eye follows
    if (demo.code) { edit(demo, false); if (!await wait(450)) return; edit(demo, true); if (!await wait(500)) return; }
    if (demo.phone) look(demo.phone);
    if (!await wait(3000)) return;
    playing = false; label();
    if (auto) play(cmds[(at + 1) % cmds.length]);
  }
  const stop = () => { run++; auto = false; playing = false; label(); };

  const pause = () => { if (playing || auto) stop(); else { auto = many && !STILL; play(cmds[at]); } };
  toggle.addEventListener('click', pause);
  host.querySelectorAll('[data-pick]').forEach((b) => b.addEventListener('click', () => { auto = false; play(b.dataset.pick); }));
  if (many) {
    // the reader's own typing: the first demo that starts with it, else holds it (`dark` finds app:dark)
    const match = (q) => { const all = Object.keys(DEMOS); return q && (all.find((c) => c.startsWith(q)) || all.find((c) => demoName(c) === demoName(q)) || all.find((c) => c.includes(q))); };
    const typed = () => input.value.trimStart().replace(/^artisan\s+/, '').toLowerCase();
    input.addEventListener('focus', () => { if (playing || auto) { stop(); out.textContent = ''; } input.value = ''; });
    input.addEventListener('input', () => {
      const hit = match(typed());
      ghost.textContent = !hit ? '' : hit.startsWith(input.value) ? hit : `${input.value}  → ${hit}`;
    });
    input.addEventListener('keydown', (e) => {
      const hit = match(typed());
      if (e.key === 'Tab' && hit && input.value !== hit && !e.shiftKey) { e.preventDefault(); input.value = hit; ghost.textContent = ''; }
      if (e.key === 'Enter' && typed()) {
        ghost.textContent = '';
        if (hit) { play(hit, true); input.select(); } else { run++; playing = false; label(); say(`No demo for that here. In your terminal: artisan find ${typed()}`); }
      }
    });
  }
  look({}); edit(null);
  label();
  new IntersectionObserver(([e], io) => {
    if (!host.isConnected) { io.disconnect(); return; }
    const arrived = e.isIntersecting && !host.dataset.started;
    seen = e.isIntersecting;
    if (arrived) { host.dataset.started = '1'; if (!run) play(first); }
  }, { threshold: 0.25 }).observe(host);
  /** `on`: goes on to the next command after it. */
  return { play(cmd, on = false) { auto = on && !STILL; play(cmd); }, toggle: pause };
}

/** Every ```live block of the page on screen. */
function mountLives(root) {
  root?.querySelectorAll('.live[data-cmds]').forEach((el) => mountLive(el, el.dataset.cmds.split('\n').filter((c) => DEMOS[c])));
}
