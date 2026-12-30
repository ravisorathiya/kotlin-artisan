/* "See It Run" (/run): the commands by what you want to do, played in one big terminal. The player and the demos are live.js. */

/** One group per job, in the order an app is made. `cmd` is a demo in DEMOS (live.js), `say` the line under the terminal, `page` where to read more. */
const RUN_GROUPS = [
  { id: 'create', name: 'Create', about: 'Start an app', cmds: [
    { cmd: 'doctor', say: 'Is this computer ready? One list, and what to do about each line.', page: '/guide/installation' },
    { cmd: 'make:app --color purple', say: 'A whole app: modules, theme, splash, settings, Firebase and ads.', page: '/guide/first-app' },
  ] },
  { id: 'build', name: 'Build', about: 'Add screens and data', cmds: [
    { cmd: 'make:feature editor', say: 'A feature in its own module: five files, a layout and a route.', page: '/commands/generators#make-feature' },
    { cmd: 'make:screen preview', say: 'One more screen, in a module you already have.', page: '/commands/generators#make-screen' },
    { cmd: 'make:database --tables photo', say: 'A Room database: the table, its DAO and the migrations.', page: '/basics/database' },
    { cmd: 'make:pipe pip', say: 'A behaviour any screen can switch on in one line.', page: '/architecture/pipeline' },
    { cmd: 'make:guard premium --on editor', say: 'A paywall in front of a screen, asked before it opens.', page: '/architecture/navigation' },
    { cmd: 'route:list', say: 'Every route, the screen it opens and the module it lives in.', page: '/architecture/navigation' },
  ] },
  { id: 'connect', name: 'Connect', about: 'Firebase, ads, languages', cmds: [
    { cmd: 'make:firebase', say: 'Events, crashes, messages and Remote Config, in one module.', page: '/integrations/firebase' },
    { cmd: 'make:ads', say: 'Every ad format. Showing one is one line in a screen.', page: '/integrations/ads' },
    { cmd: 'make:network', say: 'Retrofit calls that return the data or the reason, never a crash.', page: '/basics/network' },
    { cmd: 'make:lang hi ar de', say: 'Three languages, each with every string, ready to translate.', page: '/basics/languages' },
  ] },
  { id: 'phone', name: 'Phone', about: 'Run it and test it', cmds: [
    { cmd: 'app:install', say: 'Build it, install it, open it.', page: '/commands/phone#build-and-run' },
    { cmd: 'app:dark on', say: 'Dark mode on your phone, without opening Settings.', page: '/commands/phone#display' },
    { cmd: 'app:font 1.5', say: 'Larger text: does your button still fit?', page: '/commands/phone#display' },
    { cmd: 'app:rotate land', say: 'Turn the screen, and leave the phone on the desk.', page: '/commands/phone#display' },
    { cmd: 'app:lang hi', say: 'Your app in Hindi. The rest of the phone stays as it is.', page: '/commands/phone#display' },
    { cmd: 'app:flag new_editor on', say: 'A feature your users don\'t see yet, switched on for you.', page: '/architecture/flags' },
    { cmd: 'app:shot home', say: 'A screenshot, saved on your computer.', page: '/commands/phone#capture' },
    { cmd: 'app:demo on', say: 'A clean status bar for the Play Store pictures.', page: '/commands/phone#capture' },
    { cmd: 'app:logcat GlobalFirebaseEventNameTag', say: 'Only the log lines you care about: here, every event.', page: '/commands/phone#logcat' },
  ] },
  { id: 'check', name: 'Check', about: 'Find what\'s missing', cmds: [
    { cmd: 'test editor', say: 'The feature\'s tests, without a phone: what passed, what failed and why.', page: '/commands/checks#test' },
    { cmd: 'check:health', say: 'Everything to fix before a release, in one list.', page: '/commands/checks#what-to-fix' },
    { cmd: 'check:strings', say: 'Which words are still not translated, and where.', page: '/commands/checks#translations' },
    { cmd: 'check:events', say: 'Events the code sends that nobody wrote down.', page: '/commands/checks#analytics-events' },
    { cmd: 'list:screens', say: 'Every screen, its ads, and the screens it opens.', page: '/commands/checks#what-the-app-is-made-of' },
    { cmd: 'config:show app', say: 'Every switch, and the ones a release needs changed.', page: '/architecture/configuration' },
    { cmd: 'app:dashboard', say: 'The whole app on one page, in your browser.', page: '/recipes/dashboard' },
  ] },
  { id: 'ship', name: 'Ship', about: 'Build and sign', cmds: [
    { cmd: 'bump minor', say: 'The next version. It shows the change and asks first.', page: '/commands/generators#bump' },
    { cmd: 'make:apk --release', say: 'A signed APK with a name you can read, then on your phone.', page: '/recipes/build' },
    { cmd: 'make:aab --release', say: 'The bundle for the Play Console, and an APK to test it.', page: '/recipes/build' },
  ] },
  { id: 'agent', name: 'Agent', about: 'Work with your AI', cmds: [
    { cmd: 'prompt gallery "add a favourite button"', say: 'A prompt with the right files and skills, copied for your agent.', page: '/workspace/agent' },
    { cmd: 'install:skills', say: 'Teach Claude Code, Codex and Cursor how this app is built.', page: '/workspace/skills' },
    { cmd: 'make:ai', say: 'A place for plans and bugs that you and your agent both read.', page: '/workspace/ai' },
  ] },
];

const SeeItRun = {
  props: { group: String },   // from the address: /run#phone
  template: `
  <div>
    <div class="run">
      <div class="run-bar"><i></i><i></i><i></i><b>~/PhotoCraft</b><small>type a command, Tab completes, Enter runs</small><button type="button" @click="player.toggle()">{{ playing ? 'Pause' : 'Play' }}</button></div>
      <nav class="run-side" aria-label="Commands">
        <div v-for="g in groups" :key="g.id" class="run-group" :class="{ 'is-open': g === open }">
          <button type="button" class="run-name" :aria-expanded="g === open" @click="pick(g)">{{ g.name }}<small>{{ g.about }}</small></button>
          <ul v-if="g === open"><li v-for="c in g.cmds" :key="c.cmd"><button type="button" :aria-current="c === now ? 'true' : null" :title="'artisan ' + c.cmd" @click="player.play(c.cmd)">{{ short(c.cmd) }}</button></li></ul>
        </div>
      </nav>
      <div class="run-live dark" ref="host"></div>
    </div>
    <p class="run-say" v-if="now"><span>{{ now.say }}</span><button type="button" @click="copy">{{ copied ? 'Copied' : 'Copy' }}</button><a :href="link(now.page)">Read more →</a></p>
  </div>`,
  data: () => ({ groups: RUN_GROUPS, open: RUN_GROUPS[0], now: RUN_GROUPS[0].cmds[0], playing: false, copied: false }),
  watch: { group() { if (this.asked()) this.player.play(this.asked().cmds[0].cmd, true); } },
  mounted() {
    this.player = mountLive(this.$refs.host, RUN_GROUPS.flatMap((g) => g.cmds.map((c) => c.cmd)), {
      picks: false,
      first: (this.asked() || RUN_GROUPS[0]).cmds[0].cmd,
      onState: (on) => { this.playing = on; },
      onPlay: (cmd) => {
        const g = RUN_GROUPS.find((x) => x.cmds.some((c) => c.cmd === cmd));
        this.now = g ? g.cmds.find((c) => c.cmd === cmd) : null;   // typed by hand: it may be in no group
        if (g) this.open = g;
      },
    });
  },
  methods: {
    asked() { return RUN_GROUPS.find((g) => g.id === this.group); },
    /** Plays a group from its first command on, and puts it in the address, to share. */
    pick(g) {
      history.replaceState(null, '', href('/run#' + g.id));
      this.player.play(g.cmds[0].cmd, true);
    },
    short: (cmd) => demoName(cmd),
    link: (page) => href(page),
    copy() {
      navigator.clipboard.writeText('artisan ' + this.now.cmd).then(() => { this.copied = true; setTimeout(() => (this.copied = false), 1500); });
    },
  },
};
