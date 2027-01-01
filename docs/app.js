/* kotlin-artisan docs: Vue 3 + Tailwind, both served from here (site/ builds them). Pages are Markdown files in content/: no build step. */
const { createApp, nextTick } = Vue;

const REPO = 'https://github.com/ravisorathiya/kotlin-artisan';
const RAW = 'https://raw.githubusercontent.com/ravisorathiya/kotlin-artisan/main/';
const FALLBACK_VERSION = 'v0.31.0';

/* Search and social metadata. index.html holds the same values for crawlers that don't run JavaScript. */
const SITE_URL = 'https://ravisorathiya.github.io/kotlin-artisan/';
const SEO_HOME = {
  title: 'kotlin-artisan · the artisan for Android developers',
  desc: 'The artisan for Android developers: one command sets up Firebase, ads, networking, languages and whole screens, and teaches your AI agent how.',
};
/* Where the site is served from: /kotlin-artisan/ on GitHub Pages, / on a local server. */
const ROOT = new URL('.', document.currentScript.src).pathname;
/** A page's address: `/basics/theme#use-it` -> `/kotlin-artisan/basics/theme/#use-it`. site/pages.js writes a file at each. */
function href(route) {
  const [path, id] = route.split('#');
  return ROOT + path.replace(/^\/|\/$/g, '') + (path === '/' ? '' : '/') + (id ? '#' + id : '');
}
/** The other way round: a pathname to a page's path. */
function routeOf(pathname) {
  const path = '/' + pathname.slice(ROOT.length).replace(/index\.html$/, '').replace(/\/$/, '');
  return PAGES.some((p) => p.path === path + '/') ? path + '/' : path;
}
/** Sets the title, description, address and social tags of the page on screen. site/pages.js writes the same into each file. */
function setSeo(title, desc, path = '/') {
  const put = (id, value) => { const el = document.getElementById(id); if (el) el.setAttribute('content', value); };
  document.title = title;
  for (const id of ['seo-desc', 'og-desc', 'tw-desc']) put(id, desc);
  put('og-title', title); put('tw-title', title);
  const url = SITE_URL + href(path).slice(ROOT.length);
  document.querySelector('link[rel="canonical"]')?.setAttribute('href', url);
  const og = document.getElementById('og-url');
  if (og) og.setAttribute('content', url);
}

/* The sidebar: one entry per page. `file` is under content/, `remote` is a file of the repo (always current). */
const SIDEBAR = [
  { text: 'Getting Started', section: 'guide', items: [
    { text: 'Introduction', path: '/guide/introduction', file: 'guide/introduction.md' },
    { text: 'Before You Start', path: '/guide/before-you-start', file: 'guide/before-you-start.md' },
    { text: 'The Steering Wheel', path: '/guide/steering-wheel', file: 'guide/steering-wheel.md' },
    { text: 'Why the Artisan Way', path: '/guide/artisan-way', file: 'guide/artisan-way.md' },
    { text: 'Installation', path: '/guide/installation', file: 'guide/installation.md' },
    { text: 'Add It to Your App', path: '/guide/existing-app', file: 'guide/existing-app.md' },
    { text: 'Configuration', path: '/guide/configuration', file: 'guide/configuration.md' },
    { text: 'In Your Terminal', path: '/guide/terminal', file: 'guide/terminal.md' },
  ] },
  { text: 'Build PhotoCraft', section: 'build', items: [
    { text: 'The App We Build', path: '/build/', file: 'build/index.md' },
    { text: '1. Create It', path: '/guide/first-app', file: 'guide/first-app.md' },
    { text: '2. Gallery, Editor, Preview', path: '/build/screens', file: 'build/screens.md' },
    { text: '3. Ads', path: '/build/ads', file: 'build/ads.md' },
    { text: '4. Events and Remote Config', path: '/build/firebase', file: 'build/firebase.md' },
    { text: '5. Translate, Test, Ship', path: '/build/ship', file: 'build/ship.md' },
  ] },
  { text: 'Architecture', section: 'architecture', items: [
    { text: 'Building Blocks', path: '/architecture/building-blocks', file: 'architecture/building-blocks.md' },
    { text: 'The Lifecycle', path: '/architecture/lifecycle', file: 'architecture/lifecycle.md' },
    { text: 'The Structure', path: '/architecture/structure', file: 'architecture/structure.md' },
    { text: 'Modules and Features', path: '/architecture/modules', file: 'architecture/modules.md' },
    { text: 'The Container', path: '/architecture/container', file: 'architecture/container.md' },
    { text: 'Swap a Driver', path: '/architecture/drivers', file: 'architecture/drivers.md' },
    { text: 'Add a Battery', path: '/architecture/batteries', file: 'architecture/batteries.md' },
    { text: 'Navigation', path: '/architecture/navigation', file: 'architecture/navigation.md' },
    { text: 'Conventions', path: '/architecture/conventions', file: 'architecture/conventions.md' },
    { text: 'The Config Folder', path: '/architecture/configuration', file: 'architecture/configuration.md' },
    { text: 'Feature Flags', path: '/architecture/flags', file: 'architecture/flags.md' },
    { text: 'House Rules', path: '/architecture/override', file: 'architecture/override.md' },
    { text: 'The Screen Pipeline', path: '/architecture/pipeline', file: 'architecture/pipeline.md' },
    { text: 'Convention over Configuration', path: '/architecture/philosophy', file: 'architecture/philosophy.md' },
    { text: 'Don’t Reinvent Android', path: '/architecture/dont-reinvent', file: 'architecture/dont-reinvent.md' },
    { text: 'Not Another Library', path: '/architecture/not-a-library', file: 'architecture/not-a-library.md' },
  ] },
  { text: 'The Basics', section: 'basics', items: [
    { text: 'Screens', path: '/basics/screens', file: 'basics/screens.md' },
    { text: 'The Screen Cycle', path: '/basics/screen-cycle', file: 'basics/screen-cycle.md' },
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
    { text: 'Events', path: '/integrations/events', file: 'integrations/events.md' },
    { text: 'Remote Config', path: '/integrations/remote-config', file: 'integrations/remote-config.md' },
    { text: 'Ads', path: '/integrations/ads', file: 'integrations/ads.md' },
    { text: 'Play Store', path: '/integrations/playstore', file: 'integrations/playstore.md' },
  ] },
  { text: 'Recipes', section: 'recipes', items: [
    { text: 'See Your Whole App', path: '/recipes/dashboard', file: 'recipes/dashboard.md' },
    { text: 'Build an APK or AAB', path: '/recipes/build', file: 'recipes/build.md' },
    { text: 'Ship a Release', path: '/recipes/release', file: 'recipes/release.md' },
    { text: 'QA on a Phone', path: '/recipes/qa', file: 'recipes/qa.md' },
    { text: 'Keep a Project Up to Date', path: '/recipes/update', file: 'recipes/update.md' },
    { text: 'Troubleshooting', path: '/recipes/troubleshooting', file: 'recipes/troubleshooting.md' },
  ] },
  { text: 'Commands', section: 'commands', items: [
    { text: 'All Commands', path: '/commands/', file: 'commands/index.md' },
    { text: 'Generators (make:)', path: '/commands/generators', file: 'commands/generators.md' },
    { text: 'Phone (app:)', path: '/commands/phone', file: 'commands/phone.md' },
    { text: 'Checks and Lists', path: '/commands/checks', file: 'commands/checks.md' },
    { text: 'Open, Build, Tools', path: '/commands/tools', file: 'commands/tools.md' },
  ] },
  { text: 'Workspaces', section: 'workspace', items: [
    { text: 'You and Your Agent', path: '/workspace/agent', file: 'workspace/agent.md' },
    { text: 'Agent Skills', path: '/workspace/skills', file: 'workspace/skills.md' },
    { text: 'AI Agent Workspace', path: '/workspace/ai', file: 'workspace/ai.md' },
    { text: 'Notes Workspace', path: '/workspace/notes', file: 'workspace/notes.md' },
  ] },
  { text: 'Project', section: 'project', items: [
    { text: 'Changelog', path: '/changelog', remote: 'CHANGELOG.md' },
    { text: 'Contributing', path: '/contributing', remote: 'CONTRIBUTING.md' },
  ] },
];

/**
 * The life of an artisan app, shown above each page's title. `pages`: a page's path, or a whole section (`basics/`).
 * A page in none of them (the introduction, the list of commands, the workspaces) shows no strip.
 */
const PHASES = [
  { name: 'Install', about: 'Put artisan on your computer.', cmd: 'doctor', path: '/guide/installation', pages: ['/guide/installation', '/guide/configuration', '/guide/terminal'] },
  { name: 'Create', about: 'One command makes the whole app.', cmd: 'make:app', path: '/guide/first-app', pages: ['/guide/first-app', '/guide/existing-app', '/build/'] },
  { name: 'Build', about: 'Add the screens that make it yours.', cmd: 'make:feature', path: '/build/screens', pages: ['/build/screens', '/commands/generators', 'basics/', 'architecture/'] },
  { name: 'Connect', about: 'Ads, events and Remote Config.', cmd: 'make:ads', path: '/build/ads', pages: ['/build/ads', '/build/firebase', 'integrations/'] },
  { name: 'Check', about: 'See it the way your users will.', cmd: 'check:strings', path: '/recipes/qa', pages: ['/recipes/qa', '/recipes/dashboard', '/commands/phone', '/commands/checks'] },
  { name: 'Ship', about: 'A signed build for the Play Console.', cmd: 'make:aab', path: '/recipes/release', pages: ['/recipes/release', '/recipes/build', '/build/ship'] },
  { name: 'Update', about: 'Bring the project to the newest artisan.', cmd: 'project:update', path: '/recipes/update', pages: ['/recipes/update'] },
];
const phaseOf = (path) => PHASES.find((p) => p.pages.some((x) => x.startsWith('/') ? x === path : path.startsWith('/' + x)));

/** The page behind the header's >_ button. Drawn by run.js, not from Markdown, so it isn't in the sidebar. */
const RUN = { text: 'See It Run', path: '/run' };

const PAGES = SIDEBAR.flatMap(g => g.items.map(i => ({ ...i, group: g.text, section: g.section })));

/**
 * What a search result shows for each page: a title (up to 45 characters) and a description (up to 155), in the words
 * people type. DocsLinksTest checks that every page has one.
 */
const SEO = {
  '/run': ['See the artisan commands run', 'Watch kotlin-artisan in a terminal: create an Android app, add screens, ads and Firebase, test on a phone, check a release and build a signed APK.'],
  '/guide/introduction': ['Android code generator in Kotlin', 'What kotlin-artisan is: a CLI that generates a whole Android app in Kotlin, with modules, Firebase, ads, themes, languages and screens, by convention.'],
  '/guide/before-you-start': ['What to know before you use artisan', 'kotlin-artisan is for Android developers who know the basics: ViewModel, state, repository. It builds MVI screens in Clean Architecture layers.'],
  '/guide/steering-wheel': ['One convention for your Android team', 'Why one way of writing Android code helps a team and its AI agents: artisan keeps every screen, module and name on the same road.'],
  '/guide/artisan-way': ['Why a strict Android architecture pays off', 'One Android app, one year of changes: what each artisan rule costs on day one and saves later, from a rebrand to fewer ads without a release.'],
  '/guide/installation': ['Install kotlin-artisan', 'Install the kotlin-artisan CLI on Windows, macOS or Linux with one command. Check Java 17 and adb, fix what is missing, and keep it up to date.'],
  '/guide/existing-app': ['Add artisan to an existing Android app', 'Use artisan in an Android app you already have: which commands work, what make:firebase and make:ads change, how to try it on a branch and take it out again.'],
  '/guide/configuration': ['artisan.json configuration', 'Configure the artisan CLI for your Android project: package, app module, logcat tags, hotkeys, languages, environment variables and your own commands.'],
  '/guide/terminal': ['Tab completion, hotkeys and git hooks', 'Use artisan faster in PowerShell, zsh, bash or fish: suggestions as you type, Tab completion, Ctrl+g hotkeys and git hooks for Android projects.'],
  '/build/': ['Build an Android photo editor app', 'A step-by-step tutorial: build PhotoCraft, a real multi-module Android app in Kotlin with ads, Firebase events, 12 languages and a signed release.'],
  '/guide/first-app': ['Create a multi-module Android app', 'Turn a new Android Studio project into a complete Kotlin app with one command: modules, theme, splash, settings, Firebase and ads, ready to run.'],
  '/build/screens': ['Add feature modules and screens', 'Tutorial, step 2: add gallery, editor and preview screens to a multi-module Android app with ViewModel, state, actions and routes between modules.'],
  '/build/ads': ['Add banner, native and interstitial ads', 'Tutorial, step 3: add an AdMob banner, a native ad and an interstitial to an Android app in Kotlin, each with a shimmer, a fallback and events.'],
  '/build/firebase': ['Add Firebase events and Remote Config', 'Tutorial, step 4: log Firebase Analytics events in an Android app, keep them documented, and switch an ad on or off with Remote Config.'],
  '/build/ship': ['Translate, test and ship an Android app', 'Tutorial, step 5: translate an Android app, test it in dark mode and large fonts, flip the release switches and build a signed AAB for Google Play.'],
  '/architecture/building-blocks': ['Where does this Android code go?', 'Common Android problems and the one place that solves each: pipes, routes, guards, flags, remote keys, providers, drivers, events and ad placements.'],
  '/architecture/lifecycle': ['Android app startup, step by step', 'What runs when an Android app starts, in order: Application, theme, Firebase, ads and consent, the splash, language and main screens. In plain Kotlin.'],
  '/architecture/structure': ['Android modular project structure', 'A layered module structure for Android apps in Kotlin: foundation, integration and platform modules, what each one owns, and which may depend on which.'],
  '/architecture/modules': ['Android feature modules', 'Split an Android app into feature modules without cycles: navigation by route, shared domain and data modules, and generated Gradle wiring.'],
  '/architecture/container': ['Android dependency injection without Hilt', 'Manual dependency injection for Android in plain Kotlin: a small service container, service providers per module, and fakes in tests. No library.'],
  '/architecture/batteries': ['Add a module to an Android app with AI', 'Where a new SDK or core module goes in a Kotlin Android app, so your AI agent writes the code and the architecture stays the same: module, config, start and tests.'],
  '/architecture/drivers': ['Swap an SDK with one line in Android', 'Put payments, storage or any SDK behind a Kotlin interface, and swap Play Billing for RevenueCat with one line of config. The driver pattern for Android.'],
  '/architecture/navigation': ['Android navigation between modules', 'Open Android screens across feature modules by route. One Kotlin routes file with required extras, feature flags and guards such as a paywall.'],
  '/architecture/conventions': ['Android project conventions', 'Naming and file conventions for Android apps in Kotlin: five files per screen, event names, string keys, theme colours, logging and generated files.'],
  '/architecture/configuration': ['Android app config in one folder', 'Keep every build-time switch of an Android app in one config module: ads, logging, splash, languages, animations, and the release flags Gradle checks.'],
  '/architecture/flags': ['Android feature flags in Kotlin', 'Feature flags for Android in one line of Kotlin: a default in code, Remote Config for users, an adb override for your phone, and fakes for tests.'],
  '/architecture/override': ['Per-screen settings in Android', 'Set orientation, brightness, keep-screen-on, screenshots or system bars for one Android screen in one line, with no checks in BaseActivity.'],
  '/architecture/pipeline': ['Keep BaseActivity small with pipes', 'Move screen behaviour out of BaseActivity: one small Kotlin object per behaviour, and one file that says when each runs. Generated by make:pipe.'],
  '/architecture/philosophy': ['Convention over configuration on Android', 'Why kotlin-artisan is opinionated: convention over configuration for Android development, with ideas from Laravel and Rails, in Kotlin.'],
  '/architecture/dont-reinvent': ['Simple Android code over clever code', 'BaseActivity with abstract methods, log wrappers and navigation helpers: what over-engineered Android code costs, and the simple Kotlin that replaces it.'],
  '/architecture/not-a-library': ['Generated code or an Android library?', 'Why kotlin-artisan writes code into your Android project instead of shipping a library: you own it, can change it, and depend on nothing.'],
  '/basics/screen-cycle': ['State, Action, Event and Channel in an Android ViewModel', 'Follow one tap through an Android screen in Kotlin: the Action, the ViewModel, the Repository, the State, and one-time Events through a Channel.'],
  '/basics/screens': ['Android screens with ViewModel and state', 'Build an Android screen in Kotlin: BaseActivity, a ViewModel with state, actions and events, loading, saved state, and one-line screen settings.'],
  '/basics/theme': ['Android dark mode and theme colours', 'Light and dark themes for Android from one brand colour: theme attributes instead of hex values, a colour palette in one file, and a mode switch.'],
  '/basics/animation': ['Android view animations in Kotlin', 'One-line animations for Android Views in Kotlin: fades, pops, shakes, counters, list entrances, screen transitions, loaders and a spotlight tour.'],
  '/basics/preferences': ['SharedPreferences in Kotlin, typed', 'Read and save Android preferences like normal Kotlin properties: typed keys, no Context, and a Flow when a screen needs to follow a setting.'],
  '/basics/helpers': ['Kotlin extension functions for Android', 'Small Kotlin helpers every Android app needs: debounced clicks, dp to px, toasts, edge to edge, clipboard, network check, and dates and file sizes.'],
  '/basics/network': ['Retrofit API calls that never throw', 'Call an API in Android with Retrofit and Kotlin coroutines: safeCall, retries, clear errors for no internet or a bad response, and repositories.'],
  '/basics/database': ['Room database setup in Kotlin', 'Generate a Room database for Android: entities, DAOs with Flow, migrations, one shared instance, and an in-memory database for tests.'],
  '/basics/languages': ['Android app localization', 'Add languages to an Android app with one command: strings.xml for each language, per-app language in Android 13, and checks for missing translations.'],
  '/integrations/firebase': ['Firebase in a Kotlin Android app', 'Set up Firebase for Android in one module: Analytics, Crashlytics, Performance, Remote Config, Cloud Messaging and safe logging, wired by one command.'],
  '/integrations/events': ['Firebase Analytics events for Android', 'Name, document and check Firebase Analytics events in an Android app: one line in Kotlin, one list, a sheet for QA, and an on-screen event box.'],
  '/integrations/remote-config': ['Firebase Remote Config in Kotlin', 'Use Firebase Remote Config in Android as typed Kotlin properties: defaults, live updates, an audit table, and publishing every key from a file.'],
  '/integrations/ads': ['AdMob ads for Android in Kotlin', 'Add AdMob banner, native, interstitial, app open and splash ads to an Android app: one line per slot, a shimmer, fallback ads, GDPR consent and events.'],
  '/integrations/playstore': ['In-app updates and reviews', 'Google Play in-app updates and in-app reviews for Android in one Kotlin call each, plus a force-update dialog switched on from Remote Config.'],
  '/recipes/dashboard': ['Android project dashboard', 'See an Android app on one page: screens, navigation routes, the Gradle module graph, ads, Remote Config, analytics events, translations, and what to fix before a release.'],
  '/recipes/build': ['Build a signed APK from the terminal', 'Build and sign an Android APK or AAB with one command: the key, ProGuard (R8) rules, a readable file name, one release folder, and install on your phone.'],
  '/recipes/release': ['Release an Android app to Google Play', 'A checklist to ship an Android app: live AdMob ids, logging off, Remote Config, R8 rules, the version, and a signed AAB for the Play Console.'],
  '/recipes/qa': ['Test an Android app on a phone with adb', 'Test an Android app faster: dark mode, font scale, rotation, language, permissions, deep links, screenshots and logcat, one adb command each.'],
  '/recipes/update': ['Update generated Android modules', 'Bring the modules kotlin-artisan generated to the newest version without losing your changes: what is replaced, what is kept, and how to merge.'],
  '/recipes/troubleshooting': ['Fix kotlin-artisan errors', 'What each artisan error means and how to fix it: adb not found, no device connected, nothing bound, ads that do not show, a failed build or a missing key.'],
  '/commands/': ['All artisan commands', 'Every kotlin-artisan command for Android projects, by what you want to do: generate, run on a phone, check, build and release. Copy or try each one.'],
  '/commands/generators': ['Android generators: make commands', 'Generate Android code in Kotlin: apps, feature modules, screens, a database, networking, Firebase, ads, languages, pipes, guards and tests.'],
  '/commands/phone': ['Control an Android phone from the terminal', 'adb made simple: install, dark mode, font scale, rotation, language, screenshots, recordings, logcat, permissions and deep links from the terminal.'],
  '/commands/checks': ['Check an Android project', 'Find missing translations, undocumented analytics events, leftover TODOs and switches that are not ready for a release, from the terminal.'],
  '/commands/tools': ['Build, sign, version and clean up', 'Build and sign an Android APK or AAB, raise the version, open the Firebase or Play console, and remove generated modules with one command.'],
  '/workspace/agent': ['Use an AI agent on your Android app', 'Give Claude Code, Codex or Cursor a prompt with the right files, skills and checks of your Android app: artisan prompt writes it and copies it.'],
  '/workspace/skills': ['Android skills for AI coding agents', 'Teach Claude Code, Codex and Cursor how your Android project works: skills generated for each module, kept up to date, with your own rules added.'],
  '/workspace/ai': ['AI agent workspace for Android', 'A folder in your Android project where AI agents and people share plans, bugs, events and how-tos in Markdown. Never shipped with the app.'],
  '/workspace/notes': ['Bug and release notes in Markdown', 'Track versions, bugs, plans and screenshots of an Android app in Markdown files next to the code, with commands to add and list them.'],
  '/changelog': ['Changelog', 'What is new in each release of kotlin-artisan, the code generator for Android developers.'],
  '/contributing': ['Contributing', 'How to contribute to kotlin-artisan: build it, add a command, write its docs and send a pull request.'],
};
/** The title and description of a page, for the tab, search results and shared links. */
function seoOf(page) {
  const [title, desc] = SEO[page.path] || [page.text, SEO_HOME.desc];
  return { title: `${title} · kotlin-artisan`, desc };
}

/** Headings that moved to another page: old links still arrive. */
const MOVED = {
  '/integrations/firebase#events': '/integrations/events',
  '/integrations/firebase#name-rules': '/integrations/events#name-rules',
  '/integrations/firebase#add-an-event': '/integrations/events#add-an-event',
  '/integrations/firebase#keep-them-in-sync': '/integrations/events#keep-them-in-sync',
  '/integrations/firebase#watch-them': '/integrations/events#watch-them',
  '/integrations/firebase#what-the-event-box-shows-bypass': '/integrations/events#what-the-event-box-shows-bypass',
  '/integrations/firebase#remote-config': '/integrations/remote-config',
  '/integrations/firebase#keys-every-app-has': '/integrations/remote-config#keys-every-app-has',
  '/integrations/firebase#publish-the-keys': '/integrations/remote-config#publish-the-keys',
  '/architecture/override#the-screen-pipeline-who-does-the-work': '/architecture/pipeline',
  '/architecture/override#a-new-behaviour-artisan-make-pipe-first': '/architecture/pipeline#a-new-behaviour-artisan-make-pipe-first',
  '/architecture/override#see-them-all-artisan-list-pipes': '/architecture/pipeline#see-them-all-artisan-list-pipes',
  '/architecture/override#by-hand-and-taking-one-out': '/architecture/pipeline#by-hand-and-taking-one-out',
  '/architecture/override#the-rules-that-keep-it-scaling': '/architecture/pipeline#the-rules-that-keep-it-scaling',
};

/**
 * Words the docs explain somewhere. The first time a page's text says one as `code`, it links there by itself (not in
 * headings, tables, code blocks or on its own page). DocsLinksTest checks every target.
 */
const TERMS = {
  'make:app': '/guide/first-app', 'make:feature': '/commands/generators#make-feature', 'make:screen': '/basics/screens#add-a-screen',
  'make:pipe': '/architecture/pipeline', 'make:guard': '/architecture/navigation', 'make:firebase': '/integrations/firebase',
  'make:ads': '/integrations/ads', 'make:network': '/basics/network', 'make:database': '/basics/database', 'make:lang': '/basics/languages',
  'make:apk': '/recipes/build', 'make:aab': '/recipes/build', 'make:ai': '/workspace/ai', 'make:bug': '/recipes/qa',
  'install:skills': '/workspace/skills', 'artisan prompt': '/workspace/agent', 'self:update': '/recipes/update', 'project:update': '/recipes/update', 'purge': '/commands/tools#remove-what-artisan-made',
  'check:strings': '/commands/checks#translations', 'check:events': '/integrations/events#keep-them-in-sync', 'config:show': '/commands/checks',
  'app:dashboard': '/recipes/dashboard', 'check:health': '/commands/checks#what-to-fix',
  'route:list': '/architecture/navigation', 'list:pipes': '/architecture/pipeline', 'app:flag': '/architecture/flags', 'artisan.json': '/guide/configuration',
  'firebaseEvent': '/integrations/events', 'event.md': '/integrations/events', 'AdsConstant': '/integrations/remote-config', 'AdPlacements': '/integrations/ads',
  'ScreenConfig': '/architecture/override', 'screenConfig': '/architecture/override', 'ViewModelConfig': '/architecture/override', 'pipeline.kt': '/architecture/pipeline',
  'Channel': '/basics/screen-cycle#why-a-channel', '_event': '/basics/screen-cycle#why-a-channel', 'BaseActivity': '/basics/screens', 'BaseViewModel': '/basics/screens', 'Bootstrap': '/architecture/lifecycle', 'boot/': '/architecture/lifecycle',
  'App.kt': '/architecture/lifecycle', 'AppPrefs': '/basics/preferences', 'AppTheme': '/basics/theme', 'safeCall': '/basics/network',
  'Container': '/architecture/container', 'Providers.kt': '/architecture/container', 'routes.kt': '/architecture/navigation', 'navigation/routes.kt': '/architecture/navigation',
  ':config': '/architecture/configuration', ':ai': '/workspace/ai', 'logDebug': '/integrations/firebase#logging', 'logging': '/integrations/firebase#logging',
};
/** `artisan make:ads --x`, `firebaseEvent(...)`, `safeCall { }` -> the term's page, or undefined. */
function termTarget(code) {
  const word = code.replace(/^artisan\s+/, '').split(/[\s({]/)[0];
  return Object.hasOwn(TERMS, word) ? TERMS[word] : undefined;
}

const TOP_NAV = [
  { text: 'Docs', path: '/guide/introduction', section: 'guide' },
  { text: 'Tutorial', path: '/build/', section: 'build' },
  { text: 'Architecture', path: '/architecture/building-blocks', section: 'architecture' },
  { text: 'Modules', path: '/basics/screens', section: 'basics' },
  { text: 'Commands', path: '/commands/', section: 'commands' },
  { text: 'Changelog', path: '/changelog', section: 'project' },
];

/* ---------------- Markdown ---------------- */

const slug = s => s.toLowerCase().replace(/<[^>]+>/g, '').replace(/&#?\w+;/g, '').replace(/[`'"]/g, '')
  .replace(/[^\p{L}\p{N}]+/gu, '-').replace(/^-+|-+$/g, '');
const escapeHtml = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

const LANG_ALIAS = { sh: 'bash', shell: 'bash', zsh: 'bash', console: 'bash', ps: 'powershell', ps1: 'powershell', kt: 'kotlin', kts: 'kotlin', text: 'plaintext', txt: 'plaintext', toml: 'ini' };

/** The copy button: two sheets, then a check once it's copied. */
const COPY_ICON = '<svg class="ic-copy" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v1"/></svg><svg class="ic-done" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg>';
/** A callout's icon: a bulb for something good to know, a ! for something that bites. */
const BULB_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 18h6M10 21.5h4M12 2.5a6.5 6.5 0 0 0-3.9 11.7c.6.5.9 1.1.9 1.8h6c0-.7.3-1.3.9-1.8A6.5 6.5 0 0 0 12 2.5Z"/></svg>';
const ALERT_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="square" aria-hidden="true"><path d="M12 4v10M12 19.5v.01"/></svg>';

/** A prompt in a terminal, for the box that hands the next step to an agent. */
const AGENT_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 7l5 5-5 5M13 17h6"/></svg>';

/** GitHub's file octicon, for a file in a tree. */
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

/**
 * A `| Command | What it does |` table: one row per command. The name (tap to copy), what it does in one line,
 * the details under it, and each option as a chip: `[on|off]` reads "on · off", a required one is outlined.
 */
function renderCommands(rows, parser) {
  const html = rows.map(([cmd, about]) => {
    const [, name, rest] = /^(\S+)\s*(.*)$/.exec(cmd.text.replace(/^`|`$/g, '').replace(/\\\|/g, '|'));
    const chips = (rest.match(/\[[^\]]*\]|--\S+ <[^>]*>|\S+/g) || []).map((o) => {
      const optional = o.startsWith('[');
      const words = (optional ? o.slice(1, -1) : o).split('|').map(escapeHtml).join('<i>·</i><wbr>');
      return `<span class="cmd-opt${optional ? '' : ' is-needed'}">${words}</span>`;
    }).join('');
    // a long description: its first part is the line to scan, the rest is detail
    const text = parser.parseInline(about.tokens);
    const cut = about.text.length > 70 ? /^(.{9,}?)(?:: |; | (?=\())(.+)$/.exec(text) : null;
    return `<div class="cmd-row"><button class="cmd-name" data-cmd="artisan ${escapeHtml(name)}" title="Copy: artisan ${escapeHtml(name)}">${escapeHtml(name).replace(':', ':<wbr>')}</button>` +
      `<div class="cmd-about"><p>${cut ? cut[1] : text}</p>${cut ? `<p class="cmd-more">${cut[2].replace(/^[a-z]/, (c) => c.toUpperCase())}</p>` : ''}${chips ? `<div class="cmd-opts">${chips}</div>` : ''}</div>` +
      `<div class="cmd-side">${demoFor(name) ? `<button class="cmd-play" data-play="${escapeHtml(name)}">▶ Play</button>` : ''}${TERMS[name] ? `<a class="cmd-guide" href="#${TERMS[name]}">Guide</a>` : ''}</div></div>`;
  }).join('');
  return `<div class="cmd-list">${html}</div>`;
}

/** A line artisan printed: its heading, modules, files, values and statuses in colour, the sentences plain. */
function outputHtml(line) {
  const span = (kind, s) => `<span class="sh-${kind}">${escapeHtml(s)}</span>`;
  if (/^\s*==.*==\s*$/.test(line)) return span('prog', line);
  if (/^[\s|+-]*-{3}[\s|+-]*$/.test(line)) return span('note', line);
  const word = /"[^"]*"|\[[^\]\s][^\]]*\]|<[^<>\n]+>|(?<![\w:]):[a-z][\w-]*(?::[\w-]+)*|--[\w-]+|[\w./-]*\w\.(?:kts?|new|xml|mdc?|json|gradle|pro|properties|yml)\b|(?<!\S)\.?[\w.-]+\/(?=\s|$)|\bartisan [a-z]+:[a-z]+|\b[A-Z][A-Z0-9]*_[A-Z0-9_]+\b|\b[A-Z][a-z]\w*[A-Z]\w*\b|\b(?:new|filled|updated|added|true|MATCH|OK)\b|\b(?:false|missing|LOCAL MISSING|MISSING|OVERRIDE|changed)\b|(?<![\w.])\d+(?:\.\d+)*(?![\w.])|[✓›│|→↔·]/g;
  let html = '', at = 0;
  for (const m of line.matchAll(word)) {
    const t = m[0];
    const kind = /^["[<]/.test(t) ? 'str' : /^artisan /.test(t) || /^:/.test(t) ? 'cmd' : /^--/.test(t) ? 'flag'
      : /^(✓|new|filled|updated|added|true|MATCH|OK)$/.test(t) ? 'ok' : /^(false|missing|LOCAL MISSING|MISSING|OVERRIDE|changed)$/.test(t) ? 'flag'
        : /^\d/.test(t) ? 'cmd' : /^[›│|→↔·]$/.test(t) ? 'note' : /^[A-Z][A-Z0-9_]+$/.test(t) ? 'cmd' : /[./]/.test(t) ? 'flag' : 'prog';
    html += escapeHtml(line.slice(at, m.index)) + span(kind, t);
    at = m.index + t.length;
  }
  return html + escapeHtml(line.slice(at));
}

/**
 * A shell line in colour: the program, its command (make:app), --flags, "strings" and the comment.
 * After a `$ ` prompt too. highlight.js leaves all of these plain.
 */
function shellHtml(line) {
  const span = (kind, s) => `<span class="sh-${kind}">${escapeHtml(s)}</span>`;
  const cmd = shellCommand(line);
  const at = cmd ? line.indexOf(cmd) + cmd.length : 0;
  const code = cmd ? line.slice(0, at) : (/^\s*#/.test(line) ? '' : line), note = line.slice(code.length);
  let next = 'prog';   // what the next plain word is
  const html = code.replace(/"[^"]*"?|'[^']*'?|\s+|&&|\|\|?|;|[^\s"';|]+/g, (t) => {
    if (/^\s/.test(t)) return t;
    if (/^["']/.test(t)) return span('str', t);
    if (t === '$' || /^(&&|\|\|?|;)$/.test(t)) { next = 'prog'; return span('op', t); }
    if (/^-/.test(t)) return span('flag', t);
    if (next === 'prog') { if (!/^\w+=/.test(t)) next = 'cmd'; return span(next === 'cmd' ? 'prog' : 'flag', t); }
    if (next === 'cmd') { next = 'arg'; return span('cmd', t); }
    return escapeHtml(t);
  });
  return html + (note ? span('note', note) : '');
}

/** A shell line without its comment: `artisan app:dark on   # dark` -> `artisan app:dark on`. A # in quotes stays. */
function shellCommand(line) {
  let quote = '';
  for (let i = 0; i < line.length; i++) {
    const c = line[i];
    if (quote) { if (c === quote) quote = ''; } else if (c === '"' || c === "'") quote = c;
    else if (c === '#' && (i === 0 || /\s/.test(line[i - 1]))) return line.slice(0, i).trimEnd();
  }
  return line.trimEnd();
}
/** What to paste from a shell block: only its commands. With `$ ` prompts, only those lines (the rest is output). */
function shellLines(text) {
  const rows = text.split('\n');
  const prompts = rows.some((r) => /^\$ /.test(r));
  return rows.map((r) => (prompts ? (/^\$ /.test(r) ? shellCommand(r.slice(2)) : '') : shellCommand(r)));
}

/** Splits `a | b | c` into at most three parts, so a | inside the code (the last part) stays. */
const three = (l) => { const p = l.replace(/ \|$/, '').split(' | '); return [p[0], p[1] || '', p.slice(2).join(' | ')].map((x) => x.trim()); };

/**
 * ```story: what happens, in order, in plain words. One moment per line: `Title | one sentence | code`
 * (the sentence and the code are optional). `# Title` names a part.
 */
function renderStory(text, ordered) {
  return `<div class="walk${ordered ? ' is-ordered' : ''}">${text.split('\n').filter((l) => l.trim()).map((l) => {
    if (l.startsWith('# ')) return `<p class="walk-part">${inlineCode(l.slice(2))}</p>`;
    const [title, words, code] = three(l);
    return `<div class="walk-row"><div class="walk-words"><strong>${inlineCode(title)}</strong>${words ? `<p>${inlineCode(words)}</p>` : ''}</div><div class="walk-code">${code ? `<code>${escapeHtml(code)}</code>` : ''}</div></div>`;
  }).join('')}</div>`;
}

/**
 * ```screens: the app's screens as small phones. `Splash:splash --first launch--> Language:list <--> ...`, one row per
 * line. After the colon, what to draw: splash, list, main, settings, grid, editor, photo, dialog. `// note` under a row.
 */
const SCREEN_ART = {
  splash: '<b class="sc-logo"></b><u></u>', list: '<i></i><i class="on"></i><i></i><i></i><u></u>', main: '<em></em><b class="sc-big"></b><s></s>',
  settings: '<em></em><i></i><i></i><i></i>', grid: '<em></em><span><b></b><b></b><b></b><b></b><b></b><b></b></span>',
  editor: '<em></em><b class="sc-big"></b><q></q><u></u>', photo: '<b class="sc-full"></b><u></u>', dialog: '<span class="sc-dlg"><i></i><u></u></span>',
};
function renderScreens(text) {
  return `<div class="screens">${text.split('\n').filter((l) => l.trim()).map((line) => {
    if (line.startsWith('// ')) return `<p class="sc-note">${inlineCode(line.slice(3))}</p>`;
    const bits = line.split(/\s+(<-->|--[^-].*?-->|-->)\s+/);
    return `<div class="sc-row">${bits.map((b, k) => {
      if (k % 2) { const label = /^--(.+)-->$/.exec(b)?.[1] || ''; return `<span class="sc-go"><small>${inlineCode(label)}</small><i>${b === '<-->' ? '⇄' : '→'}</i></span>`; }
      const [name, art] = b.trim().split(':');
      return `<figure style="--i:${k / 2}"><div class="sc-phone is-${art}" aria-hidden="true">${SCREEN_ART[art] || ''}</div><figcaption>${escapeHtml(name)}</figcaption></figure>`;
    }).join('')}</div>`;
  }).join('')}</div>`;
}

/** ```layers: what stands on what, top first. `# Name // what it is for`, then `module | what it gives | /its/page`.
 *  `↓ note` between two layers says which way the calls go. */
function renderLayers(text) {
  const parts = [];
  for (const l of text.split('\n').filter((x) => x.trim())) {
    const h = /^# (.*?)(?: \/\/ (.*))?$/.exec(l);
    const down = /^↓\s*(.*)$/.exec(l);
    if (h) parts.push({ name: h[1], about: h[2] || '', items: [] });
    else if (down) parts.push({ down: down[1] });
    else parts[parts.length - 1].items.push(l.split('|').map((s) => s.trim()));
  }
  const item = ([name, what = '', to]) => {
    const inside = `<code>${escapeHtml(name)}</code><span>${inlineCode(what)}</span>`;
    return to ? `<a href="#${escapeHtml(to)}">${inside}</a>` : `<p>${inside}</p>`;
  };
  return `<div class="layers">${parts.map((y) => y.down != null
    ? `<div class="layers-down"><i aria-hidden="true">↓</i><span>${inlineCode(y.down)}</span></div>`
    : `<section><header><strong>${inlineCode(y.name)}</strong><span>${inlineCode(y.about)}</span></header><div>${y.items.map(item).join('')}</div></section>`).join('')}</div>`;
}

/** The changelog: each version in a section of its own, the number beside its notes. */
const releases = (html) => html.split(/(?=<h2 )/).map((part) => {
  const v = /^<h2 [^>]*><span class="ver">([\w.]+)/.exec(part);
  return v ? `<section class="release"><p class="release-v" aria-hidden="true">${v[1]}</p><div>${part}</div></section>` : part;
}).join('');

function renderMarkdown(src, fromRepo, path) {
  src = src.replace(/\r\n?/g, '\n');   // files saved on Windows
  const used = {};
  const renderer = new marked.Renderer();
  // where a term must stay plain: headings, tables and links set this while they render
  let plain = 0;
  const linked = new Set();
  const plainly = (render) => { plain++; try { return render(); } finally { plain--; } };
  renderer.codespan = function ({ text }) {
    const html = `<code>${escapeHtml(text)}</code>`;
    const to = plain || fromRepo || !path ? undefined : termTarget(text);
    if (!to || to.split('#')[0] === path || linked.has(to)) return html;
    linked.add(to);
    return `<a class="term" href="#${to}">${html}</a>`;
  };
  renderer.heading = function ({ tokens, depth }) {
    const text = plainly(() => this.parser.parseInline(tokens));
    let id = slug(text) || 'section';
    if (used[id] != null) id = `${id}-${++used[id]}`; else used[id] = 0;
    if (depth === 1) return `<h1 id="${id}">${text}</h1>`;
    const ver = path === '/changelog' && depth === 2 && /^(\d+\.\d+\.\d+|Unreleased)(?:: (.+))?$/.exec(text);
    if (ver) return `<h2 id="${id}"${ver[2] ? '' : ' class="is-bare"'}><span class="ver">${ver[1]}${ver[2] ? ': ' : ''}</span>${ver[2] || ''}</h2>`;
    return `<h${depth} id="${id}"><a class="anchor" href="#${id}" data-anchor="${id}" aria-hidden="true">#</a>${text}</h${depth}>`;
  };
  // ```kotlin title="path/File.kt" {3,5-6}   or   ```kotlin diff
  //   title: a file header (where the code goes). {3,5-6}: the lines the sentence is about.
  //   diff: "+ " added, "- " removed, "  " unchanged (what changes).
  renderer.code = function ({ text, lang }) {
    const info = (lang || '').trim();
    const raw = info.split(/[\s{]/)[0].toLowerCase();
    if (raw === 'flow') return renderFlow(text);
    if (raw === 'tree') return renderTree(text);
    if (raw === 'story') return renderStory(text, /\bin order$/.test(info));
    if (raw === 'screens') return renderScreens(text);
    if (raw === 'layers') return renderLayers(text);
    if (raw === 'live') return `<div class="live" data-cmds="${escapeHtml(text)}"></div>`;
    const name = LANG_ALIAS[raw] || raw || 'plaintext';
    const title = (info.match(/\btitle="([^"]+)"/) || [])[1];
    const marks = (info.replace(/\btitle="[^"]*"/, '').match(/\{([\d,\s-]+)\}/) || [])[1];
    const diff = /(^|\s)diff(\s|$)/.test(info.replace(/\btitle="[^"]*"/, '').replace(/^\S+/, ''));
    const hl = (s) => {
      if (name === 'kotlin') return kotlinHtml(s);
      if (name === 'plaintext') return s.split('\n').map(outputHtml).join('\n');
      try { return hljs.getLanguage(name) ? hljs.highlight(s, { language: name }).value : escapeHtml(s); }
      catch (e) { return escapeHtml(s); }
    };
    const prompts = /^\$ /m.test(text);   // with prompts, the other lines are output
    const sh = (l) => prompts && !/^(\$ |\s*#)/.test(l) ? outputHtml(l) : shellHtml(l);
    let body = '', copy = text, all = 'Copy';
    if (diff) {
      const rows = text.split('\n').map((line) => {
        const m = /^([+-])(?: |$)(.*)$/.exec(line);
        return m ? { kind: m[1] === '+' ? 'add' : 'del', code: m[2] } : { kind: 'ctx', code: line.replace(/^ {2}/, '') };
      });
      copy = rows.filter((r) => r.kind !== 'del').map((r) => r.code).join('\n');   // the code as it ends up
      body = rows.map((r) => `<span class="diff-line ${r.kind}">${hl(r.code) || ' '}</span>`).join('');
    } else if (name === 'bash' || name === 'powershell' || /^\$ artisan/m.test(text)) {
      // pastes clean: the button copies the commands without comments, and each command has its own copy
      const cmds = shellLines(text);
      const count = cmds.filter(Boolean).length;
      copy = cmds.filter(Boolean).join('\n');
      const whole = /\\$|<<|`$/m.test(text);   // a command over several lines stays in one piece
      if (whole) copy = text;
      body = whole || count < 2 ? text.split('\n').map(sh).join('\n')
        : text.split('\n').map((l, i) => cmds[i] ? `<span class="sh-line">${sh(l)}<button class="sh-copy" data-cmd="${escapeHtml(cmds[i])}" title="Copy this command" aria-label="Copy ${escapeHtml(cmds[i])}">${COPY_ICON}</button></span>` : sh(l) + '\n').join('');
      if (!whole && count > 1) all = 'Copy all';
    } else body = hl(text);
    // the numbers and the marked lines sit beside the code, not in it: a comment or a string can span lines
    const gutter = diff || name === 'plaintext' ? ''
      : `<span class="code-gut" aria-hidden="true">${text.split('\n').map((_, i) => i + 1).join('\n')}</span>`;
    const bands = !marks ? '' : marks.split(',').map((m) => {
      const [from, to = from] = m.split('-').map(Number);
      return `<span class="code-band" style="--at:${from - 1};--n:${to - from + 1}" aria-hidden="true"></span>`;
    }).join('');
    return `<div class="code-block${diff ? ' is-diff' : ''}">${title ? `<div class="code-title" title="${escapeHtml(title)}">${escapeHtml(title)}</div>` : ''}` +
      `<div class="code-body"><button class="copy-btn" data-copy title="${all}" aria-label="${all}">${COPY_ICON}</button>` +
      `<pre tabindex="0"><span class="code-in">${bands}${gutter}<code class="hljs language-${name}">${body}</code></span></pre></div>` +
      `<textarea class="hidden" aria-hidden="true">${escapeHtml(copy)}</textarea></div>`;
  };
  renderer.link = function ({ href, title, tokens }) {
    if (href?.startsWith('#/')) linked.add(href.slice(1));   // linked by hand: not again
    const text = plainly(() => this.parser.parseInline(tokens));
    let url = href || '';
    // files of the repo, linked from the README-style files fetched from GitHub
    if (fromRepo && !/^([a-z]+:|#|\/)/i.test(url)) url = `${REPO}/blob/main/${url}`;
    const external = /^https?:/i.test(url);
    return `<a href="${url}"${title ? ` title="${escapeHtml(title)}"` : ''}${external ? ' target="_blank" rel="noopener"' : ''}>${text}</a>`;
  };
  renderer.table = function (token) {
    if (token.header[0].text === 'Command' && token.header.length === 2) return plainly(() => renderCommands(token.rows, this.parser));
    // long code like `purge [ai|ads|...]` or `Ads.setAppId(...).init(this)` may break after | . ( / ,
    // never inside a word
    let html = plainly(() => marked.Renderer.prototype.table.call(this, token))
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

  // ::: tip|important|warning|danger|info|details|demo [Title] ... :::   (VitePress-style blocks; demo: the PhotoCraft callout;
  // picture: the idea told as something from home, set as a quote; agent: the next step, handed to an AI agent, its title opens the page that explains it)
  const titles = { tip: 'Tip', important: 'Important', warning: 'Warning', danger: 'Careful', info: 'Note', details: 'Details', demo: 'In PhotoCraft', picture: 'Picture this', agent: 'With your agent' };
  // innermost first: a body never holds a ::: line, so a tip inside steps closes the tip, not the steps
  const block = /^:::[ \t]*(tip|important|warning|danger|info|details|demo|steps|picture|agent)\b[ \t]*(.*)\n((?:(?!^:::)[^])*?)\n:::[ \t]*$/m;
  for (let m; (m = block.exec(src));) {
    const [all, kind, title, body] = m;
    const t = title.trim() || titles[kind];
    const html = kind === 'steps' ? `<div class="steps">\n\n${body}\n\n</div>`
      : kind === 'details' ? `<details class="custom-block details"><summary>${t}</summary>\n\n${body}\n\n</details>`
      : kind === 'picture' ? `<div class="picture"><p class="picture-label">${t}</p>\n\n${body}\n\n</div>`
      : `<div class="custom-block ${kind}"><span class="cb-ic">${kind === 'demo' ? PHONE_ICON : kind === 'agent' ? AGENT_ICON : kind === 'warning' || kind === 'danger' ? ALERT_ICON : BULB_ICON}</span><div class="cb-in"><p class="custom-block-title">${kind === 'agent' ? `<a href="#/workspace/agent">${t}</a>` : t}</p>\n\n${body}\n\n</div></div>`;
    // blank lines around it, so the Markdown after </div> isn't read as part of the HTML block
    src = src.slice(0, m.index) + `\n${html}\n` + src.slice(m.index + all.length);
  }
  const html = marked.parse(src, { renderer, gfm: true });
  return (path === '/changelog' ? releases(html) : html)
    .replace(/href="#(\/[^"]*)"/g, (m, route) => `href="${href(route)}"`)   // pages link to each other as #/basics/theme
    .replace(/src="assets\//g, `src="${ROOT}assets/`)
    .replace(/href="demo\//g, `href="${ROOT}demo/`);
}

/**
 * A picture that opens the real thing: `<a class="try-it" href="demo/dashboard/index.html">`. It loads on a click, in a window
 * over the page. On a phone, or with Ctrl, the link opens as any link does.
 */
function openDemo(e) {
  const a = e.target.closest && e.target.closest('a.try-it');
  if (!a || e.button || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey || innerWidth < 760) return;
  e.preventDefault();
  try { localStorage.setItem('artisan-theme', document.documentElement.classList.contains('dark') ? 'dark' : 'light'); } catch (x) { /* its own choice then */ }
  const win = document.createElement('dialog');
  win.className = 'demo-win';
  win.setAttribute('aria-label', 'The dashboard of PhotoCraft');
  win.innerHTML = '<div class="demo-bar"><b>PhotoCraft, a demo app</b><a target="_blank" rel="noopener">Open in a tab</a><button type="button">Close</button></div><iframe title="The dashboard of PhotoCraft"></iframe>';
  win.querySelector('a').href = win.querySelector('iframe').src = a.href;
  win.querySelector('button').onclick = () => win.close();
  win.onclick = (x) => { if (x.target === win) win.close(); };
  win.onclose = () => { win.remove(); a.focus(); };
  document.body.append(win);
  win.showModal();
}

/* ---------------- loading pages ---------------- */

const cache = {}, coming = {};
/** A page's Markdown. Asked twice while it's on its way, it still downloads once. */
async function loadPage(page) {
  return cache[page.path] || (coming[page.path] ||= fetchPage(page));
}
async function fetchPage(page) {
  let text;
  if (page.remote) {
    // the repo's own file, so the page is never out of date; the local copy (../) when served from a clone
    for (const url of [RAW + page.remote, ROOT + '../' + page.remote]) {
      try { const r = await fetch(url); if (r.ok) { text = await r.text(); break; } } catch (e) { /* next */ }
    }
    if (text == null) text = `# ${page.text}\n\nCouldn't load it. Read it [on GitHub](${REPO}/blob/main/${page.remote}).`;
  } else {
    try {
      const r = await fetch(ROOT + 'content/' + page.file);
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

/** Text without Markdown's signs. The index and the query both go through it, so `a_b` and (c) still meet. */
const plain = (s) => s.replace(/[`*_>|#\[\]()]/g, ' ').replace(/\s+/g, ' ').trim();
/** Only the words, with a space on both sides: ` no device connected `. */
const wordsOnly = (s) => ` ${s.toLowerCase().replace(/[^\p{L}\p{N}]+/gu, ' ').trim()} `;

/* Search index: each page split at its ## / ### headings. */
let index = null;
async function buildIndex() {
  if (index) return index;
  const entries = [];
  await Promise.all(PAGES.map(async p => {
    const md = (await loadPage(p)).replace(/<!--[^]*?-->/g, '');
    let title = p.text, id = '', buf = [];
    const used = {};
    const flush = () => {
      const body = plain(buf.join(' '));
      entries.push({ key: p.path + '#' + id, path: p.path, id, page: `${p.group} › ${p.text}`, title, body, lower: plain(title + ' ' + body).toLowerCase(), titleLower: plain(title).toLowerCase(), titleWords: wordsOnly(title) });
    };
    let fenced = false; // a `# comment` in a code block isn't a heading
    for (const line of md.split('\n')) {
      if (/^\s*```/.test(line)) { fenced = !fenced; continue; }
      if (fenced) continue;
      const m = /^(#{1,3})\s+(.*)$/.exec(line);
      if (m) {
        flush();
        buf = [];
        const text = m[2].replace(/`/g, '');
        let s = slug(marked.parseInline(m[2]));
        if (used[s] != null) s = `${s}-${++used[s]}`; else used[s] = 0;
        title = m[1].length === 1 ? p.text : text;
        id = m[1].length === 1 ? '' : s;
      } else buf.push(line.replace(/^:::\s*[a-z]*\s*/, ''));
    }
    flush();
  }));
  return (index = entries);
}

function search(entries, q) {
  // "error:" and "empty)." are typed or pasted with their punctuation: only the word counts
  const words = plain(q).toLowerCase().split(' ').map((w) => w.replace(/^["'“‘]+|["'”’.,:;!?]+$/g, '')).filter(Boolean);
  if (!words.length) return [];
  const pasted = wordsOnly(q);
  const hits = [];
  for (const e of entries) {
    // a whole message was pasted, with names and paths of its own: the heading inside it is the answer
    const quoted = e.id && e.titleWords.trim().includes(' ') && pasted.includes(e.titleWords);
    if (!quoted && !words.every(w => e.lower.includes(w))) continue;
    let score = quoted ? 100 + e.titleWords.length : 0;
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

/** The address bar -> path + heading. An old #/guide/installation#updating link moves to its real address. */
function where() {
  const old = decodeURIComponent(location.hash.slice(1));
  if (old.startsWith('/')) history.replaceState(null, '', href(MOVED[old] || old));
  const route = routeOf(location.pathname), id = decodeURIComponent(location.hash.slice(1));
  const moved = id && MOVED[`${route}#${id}`];
  if (moved) history.replaceState(null, '', href(moved));
  return { path: routeOf(location.pathname), anchor: decodeURIComponent(location.hash.slice(1)) };
}
/** How far down the reader was before this refresh; 0 when the page was opened any other way. */
function placeBefore(path) {
  try {
    const was = JSON.parse(sessionStorage.getItem('artisan-place') || 'null');
    return was && was.path === path && performance.getEntriesByType('navigation')[0]?.type === 'reload' ? was.y : 0;
  } catch (e) { return 0; }
}

/** Back to where the reader was. The code font may still be on its way, and the text above grows when it lands: so once more then,
    unless the reader has moved on. */
function returnTo(y) {
  window.scrollTo(0, y);
  if (!y || !document.fonts) return;
  let moved = false;
  const signs = ['wheel', 'touchstart', 'pointerdown', 'keydown'], stop = () => { moved = true; };
  signs.forEach((s) => window.addEventListener(s, stop, { passive: true }));
  document.fonts.ready.then(() => {
    signs.forEach((s) => window.removeEventListener(s, stop));
    if (!moved) window.scrollTo(0, y);
  });
}

/* The app starts on the page in the address bar, with its text already there: a refresh never shows another page first.
   A slow connection gets that page's frame and a skeleton instead, and route() fills it in. */
async function boot() {
const { path, anchor } = where();
const start = { path, runGroup: path === RUN.path ? anchor : '', html: '', renderedPath: '', loading: false };
const first = PAGES.find((p) => p.path === path);
if (first) {
  const md = await Promise.race([loadPage(first), new Promise((r) => setTimeout(r, 400))]);
  if (md == null) start.loading = true;
  else { start.html = renderMarkdown(md, !!first.remote, first.path); start.renderedPath = first.path; }
}

createApp({
  components: { FriendsBanner, CodeShowcase, SeeItRun },   // home.js, run.js
  data: () => ({
    repo: REPO,
    sidebar: SIDEBAR,
    topNav: TOP_NAV,
    ...start,              // path, runGroup (/run#phone), html, renderedPath, loading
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
    // the home page's terminal: `line` is being typed, `n` letters of it are there. At rest, line = terminal.length
    typing: { line: 0, n: 0, run: 0, on: false },
    terminal: [
      { cmd: 'artisan make:app --color red', note: '  # a new Studio project' },
      { c: '  ✓ 12 core modules: foundation · integration · platform' },
      { c: '  ✓ App.kt: Bootstrap.inject(this), the start in boot/' },
      { c: '  ✓ Splash → Language → Main ↔ Settings, 12 languages' },
      { c: '  ✓ :app:assembleDebug OK' },
      { cmd: 'artisan app:install', note: '            # run it on the phone' },
      { cmd: 'artisan app:dashboard', note: '          # see your whole app' },
    ],
    layers: [
      { name: 'platform', modules: ['base', 'pipeline', 'bootstrap', 'testing'], text: 'What every screen plugs into: BaseActivity, BaseViewModel, the one init chain, and its tests.' },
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
  }),
  computed: {
    isHome() { return this.path === '/' || this.path === ''; },
    isRun() { return this.path === RUN.path; },
    page() { return PAGES.find(p => p.path === this.path) || null; },
    section() { return this.page ? this.page.section : ''; },
    prev() { const i = PAGES.indexOf(this.page); return i > 0 ? PAGES[i - 1] : null; },
    next() { const i = PAGES.indexOf(this.page); return i >= 0 && i < PAGES.length - 1 ? PAGES[i + 1] : null; },
    phases: () => PHASES,
    phase() { return phaseOf(this.path); },
    /** "Next phase: Ship" on the last page of a phase. */
    prevLabel() { const p = this.prev && phaseOf(this.prev.path); return p && p !== this.phase ? `Previous phase: ${p.name}` : 'Previous'; },
    nextLabel() { const p = this.next && phaseOf(this.next.path); return p && p !== this.phase ? `Next phase: ${p.name}` : 'Next'; },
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
  },
  methods: {
    href,
    isPage(pathname) { return pathname.startsWith(ROOT) && (pathname === ROOT || routeOf(pathname) === RUN.path || PAGES.some((p) => p.path === routeOf(pathname))); },
    /** Opens a page without loading the site again. */
    visit(url) {
      history.pushState(null, '', url);
      this.route();
    },
    /** One line of the home page's terminal, in colour. What isn't there yet keeps its place, unseen. */
    termLine(line, i) {
      const { line: now, n } = this.typing;
      const unseen = i > now || (i === now && line.c) ? ' class="tt-wait"' : '';
      if (line.c) return `<span${unseen}>${outputHtml(line.c)}</span>`;
      const typed = i < now ? line.cmd.length : i > now ? 0 : n;
      return `<span${unseen}>${shellHtml('$ ' + line.cmd.slice(0, typed))}${i === now ? '<i class="tt-cursor"></i>' : ''}</span>` +
        `<span class="tt-wait">${escapeHtml(line.cmd.slice(typed))}</span><span class="sh-note tt-note${i < now ? '' : ' tt-wait'}">${escapeHtml(line.note)}</span>`;
    },
    /** Types the home page's terminal once. A newer run, or another page, ends this one. */
    async playTerminal() {
      const t = this.typing, id = ++t.run;
      t.on = true;
      if (STILL) { t.line = this.terminal.length; return; }
      t.line = t.n = 0;
      const seen = () => {
        const box = this.$refs.terminal?.getBoundingClientRect();
        return box && !document.hidden && box.bottom > 0 && box.top < innerHeight;
      };
      const wait = async (ms) => {
        await new Promise((r) => setTimeout(r, ms));
        while (id === t.run && !seen()) await new Promise((r) => setTimeout(r, 200));
        return id === t.run;
      };
      for (const [i, line] of this.terminal.entries()) {
        if (line.cmd) {
          if (!await wait(i ? 700 : 500)) return;
          while (t.n < line.cmd.length) { t.n++; if (!await wait(35 + Math.random() * 45)) return; }
          if (!await wait(350)) return;
        } else if (!await wait(/assemble/.test(line.c) ? 1100 : 320)) return;   // a build takes its time
        t.line = i + 1;
        t.n = 0;
      }
    },
    /** Draws the page in the address bar. [place]: how far down to open it, after a refresh. */
    async route(place = 0) {
      const { path, anchor } = where();
      const changed = path !== this.path || !this.html;
      this.path = path;
      this.menuOpen = false;
      if (!this.isHome) { this.typing.run++; this.typing.on = false; } else if (!this.typing.on) this.playTerminal();
      if (this.isHome) { setSeo(SEO_HOME.title, SEO_HOME.desc); returnTo(place); return; }
      if (this.isRun) { const { title, desc } = seoOf(RUN); setSeo(title, desc, RUN.path); this.runGroup = anchor; returnTo(place); return; }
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
        this.html = renderMarkdown(md, !!page.remote, page.path);
        this.renderedPath = page.path;
        this.loading = false;
        this.progress = 1;
        setTimeout(() => (this.progress = 0), 350);
        window.scrollTo({ top: 0 });
        await nextTick();
        this.buildToc();
        const { title, desc } = seoOf(page);
        setSeo(title, desc, page.path);
      }
      await nextTick();
      if (place) returnTo(place);
      else if (anchor) setTimeout(() => this.scrollTo(anchor, false), 180);
    },
    buildToc() {
      const el = this.$refs.article;
      if (!el) return;
      this.toc = [...el.querySelectorAll('h2, h3')].map(h => ({ id: h.id, level: +h.tagName[1], text: h.textContent.replace(/^#/, '').trim() }));
      this.onScroll();
      this.showInSidebar();
    },
    /** The sidebar scrolls by itself: bring this page's link into it when it's out of sight. */
    showInSidebar() {
      // phones: the strip of phases too, so "Update" isn't off the screen
      const strip = document.querySelector('.phases ol'), now = strip && strip.querySelector('a[aria-current]');
      if (now) strip.scrollLeft = now.offsetLeft - strip.offsetLeft - strip.clientWidth / 2 + now.offsetWidth / 2;
      const nav = this.$refs.sidebar, a = nav && nav.querySelector('a[aria-current]');
      if (!a) return;
      const box = nav.getBoundingClientRect(), at = a.getBoundingClientRect();
      if (at.top < box.top || at.bottom > box.bottom) nav.scrollTop += at.top - box.top - box.height / 3;
    },
    scrollTo(id, push = true) {
      const el = document.getElementById(id);
      if (!el) return;
      el.scrollIntoView({ behavior: push ? 'smooth' : 'auto', block: 'start' });
      if (push) history.replaceState(null, '', href(`${this.path}#${id}`));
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
        navigator.clipboard.writeText(text).then(() => { copy.classList.add('is-copied'); setTimeout(() => copy.classList.remove('is-copied'), 1500); });
        return;
      }
      const play = e.target.closest('[data-play]');
      if (play) {
        const row = play.closest('.cmd-row');
        const open = row.nextElementSibling?.classList.contains('live');
        play.textContent = open ? '▶ Play' : '✕ Close';
        if (open) { row.nextElementSibling.remove(); return; }
        const el = document.createElement('div');
        el.className = 'live is-inline';
        row.after(el);
        mountLive(el, [demoFor(play.dataset.play)]);
        return;
      }
      const cmd = e.target.closest('[data-cmd]');
      if (cmd) {
        navigator.clipboard.writeText(cmd.dataset.cmd).then(() => { cmd.classList.add('is-copied'); setTimeout(() => cmd.classList.remove('is-copied'), 1200); });
        return;
      }
      const a = e.target.closest('a[data-anchor]') || e.target.closest('a[href^="#"]');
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
    /** The search index is every page, so it loads only when a reader reaches for search. */
    warmSearch() { buildIndex(); },
    async openSearch() {
      this.searchOpen = true;
      await nextTick();
      this.$refs.searchInput && this.$refs.searchInput.focus();
      buildIndex();
    },
    /** The arrow keys: the next result is picked, and scrolled into view. */
    async move(d) {
      if (!this.results.length) return;
      this.selected = (this.selected + d + this.results.length) % this.results.length;
      await nextTick();
      this.$refs.searchList?.children[this.selected]?.scrollIntoView({ block: 'nearest' });
    },
    /** [text] in pieces, the words of the search marked as hits. */
    marked(text) {
      const words = this.query.trim().split(/\s+/).filter(Boolean).map((w) => w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
      if (!words.length) return [{ text }];
      return text.split(new RegExp(`(${words.join('|')})`, 'gi')).map((t, i) => ({ text: t, hit: i % 2 === 1 })).filter((p) => p.text);
    },
    go(r) {
      if (!r) return;
      this.searchOpen = false;
      this.query = '';
      this.visit(href(r.path + (r.id ? '#' + r.id : '')));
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
  async mounted() {
    // the article arrives after the page transition, so watch for it rather than guess when
    new MutationObserver(() => mountLives(document)).observe(document.getElementById('app'), { childList: true, subtree: true });
    window.addEventListener('popstate', () => this.route());   // back, forward, and a # typed by hand
    // a link to a docs page: swap the page in place (a new tab or a modified click stays the browser's)
    document.addEventListener('click', openDemo);
    document.addEventListener('click', (e) => {
      const a = e.target.closest && e.target.closest('a[href]');
      if (!a || e.defaultPrevented || e.button || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey || a.target) return;
      if (a.origin !== location.origin || !this.isPage(a.pathname)) return;
      e.preventDefault();
      if (a.href !== location.href) this.visit(a.href); else this.route();
    });
    window.addEventListener('scroll', () => this.onScroll(), { passive: true });
    window.addEventListener('keydown', e => {
      if ((e.key === 'k' && (e.ctrlKey || e.metaKey)) || (e.key === '/' && !/input|textarea/i.test(document.activeElement.tagName))) {
        e.preventDefault();
        this.searchOpen ? (this.searchOpen = false) : this.openSearch();
      }
    });
    document.addEventListener('mouseover', e => {
      const a = e.target.closest && e.target.closest('a[href]');
      if (!a || a.origin !== location.origin || !a.pathname.startsWith(ROOT)) return;
      const p = PAGES.find(x => x.path === routeOf(a.pathname));
      if (p && !cache[p.path]) loadPage(p);
    }, { passive: true });
    window.addEventListener('pagehide', () => {
      try { sessionStorage.setItem('artisan-place', JSON.stringify({ path: this.path, y: window.scrollY })); } catch (e) { /* no storage: the top, then */ }
    });
    const place = placeBefore(path);
    await nextTick();   // v-cloak is off now: nothing can scroll before that
    if (this.html) {   // boot() drew it already
      const { title, desc } = seoOf(first);
      setSeo(title, desc, path);
      mountLives(document);
      this.buildToc();
      if (place) returnTo(place); else if (anchor) this.scrollTo(anchor, false);
    } else this.route(place);
    this.fetchVersion();
  },
}).mount('#app');
}
boot();
