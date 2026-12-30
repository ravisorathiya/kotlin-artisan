/* The home page's three friends: you in the middle, artisan (a ninja robot) on one side and an AI agent on the other, building one feature into your phone. Six beats, then again.
   The scene is one SVG. The player only sets data-beat and data-who and types the terminal line; style.css (.fr-*) does the moving. */

/** What happens, in order. `who` has the turn: their colour lights up. `cmd` is typed, `out` is what artisan prints (or `code`, what the agent writes), `ms` is how long to look at it. */
const FRIENDS = [
  { name: 'Ask', who: 'you', say: 'Say what you want.', cmd: 'artisan make:feature editor', out: '', ms: 900 },
  { name: 'Base', who: 'artisan', say: 'Makes the base: what repeats, and the structure.', cmd: 'artisan make:feature editor', out: '✓ Open it from any module: open(Routes.EDITOR)', typed: true, ms: 2800 },
  { name: 'Hand over', who: 'you', say: 'Hand over the rest. No architecture to explain.', cmd: 'artisan prompt editor "save the photo"', out: '✓ Copied. Paste it in your agent.', ms: 2400 },
  { name: 'Toppings', who: 'agent', say: 'Adds the toppings: the part that is only your app.', code: 'binding.editorSave.onClick { save() }', out: '', ms: 2600 },
  { name: 'Check', who: 'artisan', say: 'Spots what\'s missing, and your agent fixes it.', cmd: 'artisan check:events', out: 'not in event.md: editor_save_click', ms: 3800 },
  { name: 'Run', who: 'all', say: 'It works. What\'s next?', cmd: 'artisan app:install', out: '✓ Installed and launched com.demo.photocraft', ms: 3200 },
];
const FRIENDS_WHO = { you: 'You', artisan: 'artisan', agent: 'Your agent', all: 'Together' };

const FRIENDS_CARDS = ['Activity', 'ViewModel', 'State', 'Action', 'Event'].map((name, i) => `
  <g class="fr-card" style="--x:${(i - 2) * 76}px;--y:${[34, 9, 0, 9, 34][i]}px;--r:${(i - 2) * 7}deg;--i:${i}"><g>
    <rect x="-35" y="-23" width="70" height="46" rx="7"/><path d="M-25 7H13M-25 14H1"/><text y="-5">${name}</text></g></g>`).join('');

/** Something a friend says. Hidden on a phone, where the line under the scene says enough. */
const friendsBubble = (beats, x, y, width, tail, text) => `
  <g class="fr-bubble ${beats}" style="transform-origin:${x + tail}px ${y + 48}px"><path d="M${x + tail - 9} ${y + 34}l9 16 9-16z"/><rect x="${x}" y="${y}" width="${width}" height="36" rx="18"/><text x="${x + width / 2}" y="${y + 23.5}">${text}</text></g>`;

const FRIENDS_SCENE = `
<svg viewBox="0 24 760 344" aria-hidden="true" focusable="false">
  <defs><linearGradient id="fr-red" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ff4a3d"/><stop offset="1" stop-color="#d81e10"/></linearGradient>
    <linearGradient id="fr-ai" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9b7bff"/><stop offset=".55" stop-color="#6d5cf0"/><stop offset="1" stop-color="#28b6e8"/></linearGradient>
    <linearGradient id="fr-hood" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#34b36b"/><stop offset="1" stop-color="#1f8a4c"/></linearGradient>
    <radialGradient id="fr-s-you"><stop offset="0" stop-color="#34b36b" stop-opacity=".38"/><stop offset="1" stop-color="#34b36b" stop-opacity="0"/></radialGradient>
    <radialGradient id="fr-s-artisan"><stop offset="0" stop-color="#ff4a3d" stop-opacity=".36"/><stop offset="1" stop-color="#ff4a3d" stop-opacity="0"/></radialGradient>
    <radialGradient id="fr-s-agent"><stop offset="0" stop-color="#7f6bff" stop-opacity=".42"/><stop offset="1" stop-color="#7f6bff" stop-opacity="0"/></radialGradient>
    <clipPath id="fr-glass"><rect x="219" y="184" width="66" height="124" rx="8"/></clipPath></defs>
  <ellipse class="fr-floor" cx="380" cy="356" rx="350" ry="12"/>

  <!-- whose turn it is -->
  <circle class="fr-spot you" cx="380" cy="205" r="165" fill="url(#fr-s-you)"/><circle class="fr-spot artisan" cx="120" cy="215" r="150" fill="url(#fr-s-artisan)"/><circle class="fr-spot agent" cx="640" cy="215" r="150" fill="url(#fr-s-agent)"/>

  <!-- the developer, in the middle: a green hoodie, headphones, an arm for each friend -->
  <g transform="translate(260 -26)"><g class="fr-dev fr-breath">
    <g class="fr-devarm left"><path class="fr-sleeve" d="M86 242Q70 260 82 280"/><circle class="fr-skin" cx="84" cy="286" r="10"/></g>
    <path class="fr-hoodback" d="M82 222q0-34 38-34t38 34q-6 14-38 14t-38-14z"/>
    <path class="fr-shirt" d="M74 322V246q0-32 32-32h28q32 0 32 32v96H74z"/>
    <path class="fr-skin" d="M109 194h22v22q-11 11-22 0z"/><path class="fr-string" d="M109 222v20M131 222v16"/>
    <g class="fr-devhead">
      <rect class="fr-skin" x="88" y="132" width="64" height="72" rx="30"/>
      <path class="fr-stubble" d="M88 172q4 8 12 6 8-6 20-6t20 6q8 2 12-6v2q0 30-32 30t-32-30z"/>
      <path class="fr-hair" d="M86 166c-7-30 4-52 30-54 6-6 16-5 18 0 18 2 27 22 20 54-4-5-6-12-6-20-10-2-15-6-18-10-9 7-24 9-36 8-1 9-3 17-8 22z"/>
      <path class="fr-brow" d="M100 158q7-4 13-1M127 157q6-3 13 1"/>
      <g class="fr-eyes"><circle cx="107" cy="168" r="3.8"/><circle cx="133" cy="168" r="3.8"/></g>
      <path class="fr-line fr-smile" d="M111 186q9 7 18 0"/><path class="fr-grin" d="M108 183h24q-2 13-12 13t-12-13z"/>
      <path class="fr-band" d="M84 164c-4-74 76-74 72 0"/><rect class="fr-cup" x="76" y="154" width="17" height="32" rx="8"/><rect class="fr-cup" x="147" y="154" width="17" height="32" rx="8"/><path class="fr-cupline" d="M81 163v14M159 163v14"/>
    </g>
    <g class="fr-devarm right"><path class="fr-sleeve" d="M154 242Q170 260 158 280"/><circle class="fr-skin" cx="156" cy="286" r="10"/></g>
  </g></g>

  <!-- the agent: it floats, thinks with a spark, and points with a cursor -->
  <g class="fr-bot fr-float">
    <path class="fr-orbit" d="M572 190a68 18 0 1 0 136 0a68 18 0 1 0-136 0" transform="rotate(-14 640 190)"/>
    <circle class="fr-dot" r="5"><animateMotion dur="5s" repeatCount="indefinite" path="M574 206C590 226 690 200 706 174C690 154 590 180 574 206"/></circle>
    <path class="fr-aibody" d="M612 252h56q10 34-6 62h-44q-16-28-6-62z"/>
    <g class="fr-bothead">
      <rect class="fr-aihead" x="588" y="140" width="104" height="96" rx="40"/><path class="fr-shine" d="M604 172q4-20 24-22"/>
      <rect class="fr-visor" x="600" y="164" width="80" height="50" rx="24"/>
      <g class="fr-boteyes"><rect x="619" y="179" width="9" height="18" rx="4.5"/><rect x="652" y="179" width="9" height="18" rx="4.5"/></g>
      <path class="fr-bothappy" d="M615 193q8-12 16 0M649 193q8-12 16 0"/>
      <g transform="translate(640 122)"><g class="fr-spark"><path d="M0 -4.2V-15" transform="rotate(0)"/><path d="M0 -4.2V-15" transform="rotate(45)"/><path d="M0 -4.2V-15" transform="rotate(90)"/><path d="M0 -4.2V-15" transform="rotate(135)"/><path d="M0 -4.2V-15" transform="rotate(180)"/><path d="M0 -4.2V-15" transform="rotate(225)"/><path d="M0 -4.2V-15" transform="rotate(270)"/><path d="M0 -4.2V-15" transform="rotate(315)"/></g></g>
    </g>
    <g class="fr-botarm"><circle class="fr-aihand" cx="572" cy="274" r="10"/><path class="fr-cursor" d="M556 254l4 24 6-7 9 1z"/></g>
  </g>

  <!-- artisan: a ninja robot -->
  <g class="fr-art" transform="translate(-260 0)">
    <g class="fr-artarm left"><path d="M344 262L304 282"/><circle cx="299" cy="284" r="11"/></g>
    <g class="fr-artarm right"><path d="M416 262L456 282"/><circle cx="461" cy="284" r="11"/></g>
    <g class="fr-artbody">
      <rect class="fr-suit" x="338" y="240" width="84" height="80" rx="22"/><path class="fr-fold" d="M352 244l28 26 28-26"/><rect class="fr-belt" x="338" y="292" width="84" height="12"/>
      <g class="fr-tails"><path d="M436 192q22-12 34 2t32-2"/><path d="M436 198q20 2 28 14t28 6"/></g>
      <rect class="fr-suit" x="322" y="158" width="116" height="94" rx="36"/>
      <rect class="fr-ear" x="313" y="194" width="12" height="28" rx="5"/><rect class="fr-ear" x="435" y="194" width="12" height="28" rx="5"/>
      <path class="fr-slit" d="M336 206q0-6 8-6h72q8 0 8 6v14q0 12-14 12h-60q-14 0-14-12z"/>
      <g class="fr-flat"><g class="fr-eyes white"><rect x="352" y="207" width="16" height="17" rx="7"/><rect x="392" y="207" width="16" height="17" rx="7"/></g></g>
      <path class="fr-face fr-happy" d="M350 221q10-15 20 0M390 221q10-15 20 0"/>
      <path class="fr-headband" d="M322 188q58-14 116 0v-13q-58-14-116 0z"/>
      <rect class="fr-plate" x="356" y="163" width="48" height="26" rx="7"/><path class="fr-logo" d="M367 170l7 6-7 6M380 183h12"/>
    </g>
  </g>

  <!-- the desk, and what stands on it -->
  <rect class="fr-desk" x="24" y="316" width="712" height="16" rx="8"/><path class="fr-legs" d="M72 332V354M688 332V354"/>
  <g class="fr-laptop"><rect x="328" y="254" width="104" height="62" rx="8"/><path d="M318 316H442"/></g>
  <g class="fr-laptop"><rect x="588" y="254" width="104" height="62" rx="8"/><path d="M578 316H702"/><path class="fr-typing" d="M622 278H650M622 290H662"/></g>
  <!-- your phone: both of them build into it -->
  <g transform="translate(173.360 56.880) scale(.82)"><g class="fr-phone"><rect class="fr-glow" x="207" y="172" width="90" height="148" rx="20"/><rect class="fr-case" x="213" y="178" width="78" height="138" rx="14"/>
    <g clip-path="url(#fr-glass)"><rect class="fr-glass" x="219" y="184" width="66" height="124"/>
      <g class="fr-screen"><rect class="fr-bar" x="219" y="184" width="66" height="20"/><text x="227" y="198">Editor</text><rect class="fr-empty" x="227" y="212" width="50" height="58" rx="5"/></g>
      <g class="fr-photo"><rect class="fr-sky" x="227" y="212" width="50" height="58" rx="5"/><circle class="fr-sun" cx="264" cy="226" r="6"/><path class="fr-hill" d="M227 270v-16l15-17 13 15 8-8 14 15v6a5 5 0 0 1-5 5h-40a5 5 0 0 1-5-5z"/>
        <rect class="fr-save" x="227" y="279" width="50" height="19" rx="9.5"/><text class="on" x="252" y="292.5">Save</text></g></g></g></g>

  <!-- what goes from hand to hand -->
  <g class="fr-cards">${FRIENDS_CARDS}</g>
  <g class="fr-map"><path class="slip" d="M-24-32H24V28l-8 6-8-6-8 6-8-6-8 6-8-6z"/><text y="-17">prompt</text><path class="way" d="M-15-7l3 3 5-6M-15 5l3 3 5-6M-15 17l3 3 5-6"/><path class="row" d="M0-6H15M0 6H11M0 18H14"/></g>
  <g class="fr-tops"><g style="--i:0"><path style="fill:#9b7bff" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:1"><path style="fill:#28b6e8" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:2"><path style="fill:#ffc93c" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:3"><path style="fill:#34b36b" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:4"><path style="fill:#ff6b5e" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g></g>
  <g class="fr-note"><rect x="-22" y="-26" width="44" height="52" rx="6"/><path d="M-12-13H12M-12-3H6"/><circle class="todo" cx="0" cy="12" r="7"/><g class="done"><circle cx="0" cy="12" r="9"/><path d="M-4 12l3 3 5-6"/></g></g>

  ${friendsBubble('b1', 274, 28, 212, 106, 'I need an editor screen')}
  ${friendsBubble('b3', 282, 28, 196, 98, 'It\'s all in the prompt')}
  ${friendsBubble('b4', 566, 54, 148, 74, 'I\'ll write Save!')}
  ${friendsBubble('b5', 8, 100, 224, 112, 'One event isn\'t noted yet')}
  ${friendsBubble('b6', 322, 28, 116, 58, 'It works!')}
  <g class="fr-cheer"><path d="M312 118l-15-5M318 92l-12-12M448 118l15-5M442 92l12-12"/></g>
  <g class="fr-tag artisan"><rect x="78" y="336" width="84" height="24" rx="12"/><text x="120" y="352.500">artisan</text></g>
  <g class="fr-tag you"><rect x="348" y="336" width="64" height="24" rx="12"/><text x="380" y="352.500">You</text></g>
  <g class="fr-tag agent"><rect x="592" y="336" width="96" height="24" rx="12"/><text x="640" y="352.500">Your agent</text></g>
</svg>`;

const FriendsBanner = {
  template: `
  <figure class="fr" :class="{ 'is-paused': !playing }" :data-beat="beat + 1" :data-who="now.who" ref="box">
    <figcaption class="sr-only">A developer in the middle, artisan on one side and an AI agent on the other, build one feature together.
      <ol><li v-for="b in beats" :key="b.name">{{ who[b.who] }}: {{ b.say }} {{ b.cmd || b.code }}</li></ol></figcaption>
    <div class="fr-scene">${FRIENDS_SCENE}</div>
    <p class="fr-say" aria-hidden="true"><span :key="beat"><b>{{ who[now.who] }}</b> {{ now.say }}</span></p>
    <div class="fr-term term-home dark" aria-hidden="true"><p v-html="line"></p><p v-html="printed"></p></div>
    <div class="fr-steps" role="group" aria-label="Steps of the animation">
      <button v-for="(b, i) in beats" :key="b.name" type="button" :aria-current="i === beat ? 'step' : null" @click="show(i)">{{ b.name }}</button>
      <button type="button" class="fr-play" @click="playing ? pause() : play()" :aria-label="playing ? 'Pause the animation' : 'Play the animation'">{{ playing ? 'Pause' : 'Play' }}</button>
    </div>
  </figure>`,
  data: () => ({ beats: FRIENDS, who: FRIENDS_WHO, beat: STILL ? FRIENDS.length - 1 : 0, letters: STILL ? 99 : 0, printing: STILL, playing: false, run: 0 }),
  computed: {
    now() { return this.beats[this.beat]; },
    line() {
      const b = this.now, text = (b.cmd || b.code).slice(0, this.letters), typing = this.letters < (b.cmd || b.code).length;
      return (b.code ? kotlinHtml(text) : shellHtml('$ ' + text)) + (typing ? '<i class="tt-cursor"></i>' : '');
    },
    printed() { return this.printing && this.now.out ? outputHtml(this.now.out) : '&nbsp;'; },
  },
  mounted() { if (!STILL) this.play(); },
  beforeUnmount() { this.run++; },
  methods: {
    /** Stays on one beat, all of it there. */
    show(i) { this.pause(); this.beat = i; },
    pause() { this.run++; this.playing = false; this.letters = 99; this.printing = true; },
    /** Plays from this beat on. Waits while nobody can see it; a newer run, or leaving the page, ends it. */
    async play() {
      const id = ++this.run;
      const seen = () => {
        const box = this.$refs.box?.getBoundingClientRect();
        return box && !document.hidden && box.bottom > 0 && box.top < innerHeight;
      };
      const wait = async (ms) => {
        await new Promise((r) => setTimeout(r, ms));
        while (id === this.run && !seen()) await new Promise((r) => setTimeout(r, 200));
        return id === this.run;
      };
      this.playing = true;
      if (this.beat === this.beats.length - 1) this.beat = 0;
      for (;; this.beat = (this.beat + 1) % this.beats.length) {
        const b = this.now, text = b.cmd || b.code;
        this.printing = false;
        this.letters = b.typed ? text.length : 0;
        if (!await wait(b.typed ? 150 : 500)) return;
        while (this.letters < text.length) { this.letters++; if (!await wait(28 + Math.random() * 30)) return; }
        if (!await wait(250)) return;
        this.printing = true;
        if (!await wait(b.ms)) return;
      }
    },
  },
};

/* Under the friends: one feature from make:app to its tests, a file per tab. Each file is what artisan writes, shortened. */

/** `tab` is the job, `icon` its line drawing (24 x 24), `path` where it sits (`main` is src/main, `test` is src/test, without java/<package>), `say` one sentence, `to` the page that explains it.
 * `run`: a terminal under a test, with what `artisan test` prints (testLines and testSummary in Testing.kt); `fail` is the same run with its first test broken at `line`. */
const SHOWCASE = [
  { tab: 'make:app', icon: 'M5 5l6 7-6 7M13 19h6', path: 'app/main/App.kt', to: '/guide/first-app', say: 'The whole app starts from one line. AppBoot.kt lists the rest, in order.', code: `
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Bootstrap.inject(this)
    }
}

// AppBoot.kt: what that line does
fun Bootstrap.inject(app: Application) {
    Container.boot(Providers.all(app))
    ...
}` },
  { tab: 'Core', icon: 'M12 3l9 5-9 5-9-5zM3 12.500l9 5 9-5M3 17l9 5 9-5', path: 'feature/editor/main/EditorActivity.kt', to: '/architecture/structure', say: 'The core modules do what you\'d copy from your last app, in one line each.', code: `
binding.editorSave.onClick {                // a double tap counts once
    viewModel.onAction(EditorAction.Save)
}
binding.editorPhoto.fadeIn()                // off when the phone says no motion
firebaseEvent("editor_save_click")          // Firebase, and the event box

Ads.inter(this, "editor_done") {            // shows only when it may
    open(Routes.PREVIEW)                    // and always goes on
}

when (event) {
    EditorEvent.Saved -> toast(R.string.editor_saved)
    EditorEvent.SaveFailed -> toast(R.string.editor_save_failed)
}` },
  { tab: 'Switches', icon: 'M8 7h8a5 5 0 0 1 0 10H8A5 5 0 0 1 8 7zM16 14.500a2.500 2.500 0 1 0 0-5 2.500 2.500 0 0 0 0 5z', path: 'config/main/app.kt', to: '/architecture/configuration',
    switches: [
      { name: 'EVENT_BOX', label: 'Event box', on: true, line: 4 },
      { name: 'LIVE_ADS', label: 'Live ads', on: false, line: 5 },
      { name: 'ADS_ENABLED', label: 'Ads', on: true, line: 10 },
    ],
    say: ({ EVENT_BOX: box, LIVE_ADS: live, ADS_ENABLED: ads }) => !ads ? 'No ads anywhere. Good for a demo or a store video.'
      : box && !live ? 'The build for your testers: every event on the phone, and Google\'s test ads.'
      : !box && live ? 'The build for the store. artisan config:show checks these before you ship.'
      : live ? 'Careful: real ads while you still test.' : 'Test ads, and no event box. One switch to go for the store.',
    code: `
// config/app.kt
object AppConfig {
    // the two switches of a release
    const val EVENT_BOX = true
    const val LIVE_ADS = false
}

// config/ads.kt
object AdsConfig {
    const val ADS_ENABLED = true
}` },
  { tab: 'Routes', icon: 'M6 21a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM18 7a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM8 19h7a3.500 3.500 0 0 0 0-7H9a3.500 3.500 0 0 1 0-7h7', path: 'app/main/navigation/routes.kt', to: '/architecture/navigation', say: 'Every screen on one page. Read a line aloud, and you know what it does.', code: `
val appRoutes = routes {

    Routes.MAIN opens MainActivity::class
    Routes.SETTINGS opens SettingsActivity::class
    Routes.GALLERY opens GalleryActivity::class
    Routes.EDITOR opens EditorActivity::class needs "id"

    behind(PremiumGuard) {
        Routes.EXPORT_HD opens ExportHdActivity::class
    }
}` },
  { tab: 'Guard', icon: 'M12 3l8 3v6c0 4.500-3.300 7.800-8 9-4.700-1.200-8-4.500-8-9V6zM9 12l2 2 4-4', path: 'app/main/navigation/guards/PremiumGuard.kt', to: '/architecture/navigation', say: 'One question, asked before the screen opens.', code: `
/** Paid screens. Everyone else meets the paywall first. */
object PremiumGuard : Guard {

    override fun check(route: String) =
        if (Premium.active) letThrough() else sendTo(Routes.PAYWALL)
}` },
  { tab: 'House rules', icon: 'M4 11l8-7 8 7v9H4zM10 20v-5h4v5', path: 'feature/player/main/PlayerActivity.kt', to: '/architecture/override', say: 'Every screen has the same good manners. An exception says so, in its own file.', code: `
class PlayerActivity : BaseActivity() {

    // the house rules for me too, but keep the screen on
    override val screenConfig
        get() = super.screenConfig.copy(keepScreenOn = true)
}

class PaymentActivity : BaseActivity() {

    // the house rules for me too, but no screenshots and no ads
    override val screenConfig
        get() = super.screenConfig.copy(blockScreenshots = true, showAppOpenAd = false)
}` },
  { tab: 'Pipe', icon: 'M3 9h5v6H3zM16 9h5v6h-5zM8 12h8M12 9l3 3-3 3', path: 'core/platform/pipeline/main/pipes/PipPipe.kt', to: '/architecture/pipeline', say: 'A house rule of your own: one switch, and one small file that does it.', code: `
// ScreenConfig.kt: the switch, off for every screen
val pip: Boolean = false,

// pipeline.kt: read it aloud
PipPipe runs onLeave

object PipPipe : ScreenPipe {

    override fun handle(screen: BaseActivity, config: ScreenConfig) {
        if (config.pip) pip(screen)
    }
}

// PlayerActivity.kt: the one screen that wants it
override val screenConfig get() = super.screenConfig.copy(pip = true)` },
  { tab: 'Theme', icon: 'M12 3s6.500 6.600 6.500 11.200a6.500 6.500 0 0 1-13 0C5.500 9.600 12 3 12 3zM12 17.500a3.300 3.300 0 0 0 3.300-3.300', path: 'core/foundation/theme/main/app_colors.xml', lang: 'xml', to: '/basics/theme', say: 'Change the brand here, and every screen follows, in light and dark.', code: `
<!-- the brand: both modes -->
<color name="primary">#FFAB47BC</color>
<color name="accent">#FFFFD54F</color>

<!-- light, and its twin for the night -->
<color name="light_background">#FFFAFAFA</color>
<color name="dark_background">#FF09090B</color>

<!-- a layout asks for the job, so it's right in both -->
<TextView
    android:background="?attr/appCard"
    android:textColor="?attr/appTextPrimary" />` },
  { tab: 'Motion', icon: 'M3 12h4l3-7 4 14 3-7h4', path: 'core/foundation/anim/main/Anim.kt', to: '/basics/animation', say: 'Say what it should do. It stops with the screen, and respects a phone that wants no motion.', code: `
savedBadge.popIn { savedBadge.heartbeat() }      // one, then the other
percent.countTo(100) { "$it%" }

binding.loader.show()
binding.loader.hide(fast = true)

startWith<EditorActivity>(Screen.RISE)           // open with a style
startFrom<PhotoActivity>(rowView)                // grow out of the photo
finishWith(Screen.FADE)                          // and close with one

// config/anim.kt: all of it, off
const val ENABLED = false` },
  { tab: 'Settings', icon: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 9a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM9 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4z', path: 'core/foundation/prefs/main/AppPrefs.kt', to: '/basics/preferences', say: 'A saved value is a variable. Set it, and it\'s on the phone.', code: `
object AppPrefs : PrefStore("app") {

    var languageDone by boolean("language_done", false)
    var language by stringOrNull("language")
    var sortOrder by string("sort_order", "date")
}

// anywhere in the app
if (!AppPrefs.languageDone) start<LanguageActivity>()

AppPrefs.sortOrder = "name"    // that's the save` },
  { tab: 'Languages', icon: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18', path: 'app/main/res/values-hi/strings.xml', lang: 'xml', to: '/basics/languages', say: 'Twelve languages from the first day. artisan check:strings names a text you forgot.', code: `
<!-- values/strings.xml: you write this one -->
<string name="settings">Settings</string>

<!-- values-hi/strings.xml: make:lang adds it -->
<string name="settings">Settings</string> <!-- artisan: translate -->

<!-- and after your agent translated it -->
<string name="settings">सेटिंग्स</string>` },
  { tab: 'Domain', icon: 'M9.500 18h5M10.500 21h3M12 3a6 6 0 0 0-3.600 10.800c.7.6 1.100 1.300 1.100 2.200h5c0-.9.4-1.600 1.100-2.200A6 6 0 0 0 12 3z', path: 'feature/gallery/domain/main/GalleryRepository.kt', to: '/architecture/modules', say: 'A promise: what the gallery needs, in plain words.', code: `
data class Photo(
    val id: Long,
    val title: String,
    val loved: Boolean = false,
)

interface GalleryRepository {

    fun photos(): Flow<List<Photo>>            // always the latest

    suspend fun love(photo: Photo)

    suspend fun refresh(): ApiResult<Unit>     // new ones from the server
}` },
  { tab: 'Data', icon: 'M7 18a4 4 0 0 1-.500-7.970A6 6 0 0 1 18 9.500a4.300 4.300 0 0 1-.500 8.500M12 12v9M9 18l3 3 3-3', path: 'feature/gallery/data/main/GalleryRepositoryImpl.kt', to: '/architecture/modules', say: 'How the promise is kept. The screen reads the phone, so it opens on a plane too.', code: `
internal class GalleryRepositoryImpl(
    private val dao: PhotoDao,
    private val api: GalleryApi,
) : GalleryRepository {

    override fun photos() = dao.all().map { rows -> rows.map { it.toPhoto() } }

    override suspend fun love(photo: Photo) =
        dao.love(photo.id, !photo.loved)

    override suspend fun refresh() =
        safeCall { api.photos() }
            .map { fresh -> fresh.forEach { dao.save(it.toRow()) } }
}` },
  { tab: 'Network', icon: 'M5 12.500a10 10 0 0 1 14 0M8 15.500a6 6 0 0 1 8 0M2 9.500a14.500 14.500 0 0 1 20 0M12 19h.01', path: 'feature/gallery/data/main/GalleryApi.kt', to: '/basics/network', say: 'Write what the server has. A lost connection is an answer, not a crash.', code: `
@Keep
data class PhotoDto(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("title") val title: String? = null,
)

interface GalleryApi {
    @GET("photos")
    suspend fun photos(): List<PhotoDto>
}

when (val r = safeCall { api.photos() }) {    // tries again when it helps
    is ApiResult.Success -> save(r.data)
    is ApiResult.Failure -> show(r.reason)
}` },
  { tab: 'Database', icon: 'M12 9c4.400 0 8-1.300 8-3s-3.600-3-8-3-8 1.300-8 3 3.600 3 8 3zM4 6v12c0 1.700 3.600 3 8 3s8-1.300 8-3V6M4 12c0 1.700 3.600 3 8 3s8-1.300 8-3', path: 'core/foundation/database/main/PhotoDao.kt', to: '/basics/database', say: 'The table and its everyday queries. The screen updates when a row changes.', code: `
@Dao
interface PhotoDao {

    /** Every row, newest first; emits again on each change. */
    @Query("SELECT * FROM photo ORDER BY createdAt DESC")
    fun all(): Flow<List<PhotoRow>>

    @Upsert
    suspend fun save(photo: PhotoRow): Long

    // yours: Room checks the SQL when you build
    @Query("UPDATE photo SET loved = :loved WHERE id = :id")
    suspend fun love(id: Long, loved: Boolean)
}` },
  { tab: 'Container', icon: 'M12 3l8 4.500v9L12 21l-8-4.500v-9zM4 7.500l8 4.500 8-4.500M12 12v9', path: 'feature/gallery/data/main/GalleryServiceProvider.kt', to: '/architecture/container', say: 'Where the promise meets the code. Ask by type, get the real one.', code: `
class GalleryServiceProvider : ServiceProvider {

    override fun register() {
        singleton<GalleryApi> { Network.api(BASE_URL) }
        singleton<GalleryRepository> { GalleryRepositoryImpl(get(), get()) }
    }
}

// GalleryActivity.kt: it never says which one
private val viewModel by screenViewModel {
    GalleryViewModel(repository = Container.get())
}` },
  { tab: 'ViewModel', icon: 'M7 7h10v10H7zM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4', path: 'feature/gallery/presentation/main/GalleryViewModel.kt', to: '/basics/screens', say: 'What the user did comes in, what the screen shows goes out.', code: `
class GalleryViewModel(
    private val repository: GalleryRepository,
) : BaseViewModel<GalleryState, GalleryAction, GalleryEvent>(GalleryState()) {

    override suspend fun onStart() = repository.photos().collect { photos ->
        _state.update { it.copy(photos = photos) }
    }

    override fun onAction(action: GalleryAction) {
        viewModelScope.launch {
            when (action) {
                is GalleryAction.Love -> repository.love(action.photo)
                GalleryAction.Refresh -> if (repository.refresh() is ApiResult.Failure)
                    _event.trySend(GalleryEvent.RefreshFailed)
            }
        }
    }
}` },
  { tab: 'Screen', icon: 'M7 3h10a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM11 18h2', path: 'feature/gallery/presentation/main/GalleryActivity.kt', to: '/basics/screen-cycle', say: 'Two jobs are left: draw what comes back, pass on what the user did.', code: `
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(binding.root)

    // draw it, every time it changes
    viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
        adapter.submitList(state.photos)
    }.launchIn(lifecycleScope)

    // pass it on
    adapter.onLove = { photo -> viewModel.onAction(GalleryAction.Love(photo)) }
}` },
  { tab: 'Ads', icon: 'M4 10v4h3l8 5V5L7 10zM18.500 9.500a4 4 0 0 1 0 5', path: 'core/integration/ads/main/AdPlacements.kt', to: '/integrations/ads', say: 'Name the place once, then one line fills it.', code: `
val gallery = Placement.banner(
    name = "gallery",
    unit = { AdsConstant.galleryBannerAd },          // from Remote Config
    show = { AdsConstant.showGalleryBannerAd },      // so you can turn it off
)

// GalleryActivity.kt
Ads.banner(this, AdPlacements.gallery, binding.galleryAd)

// EditorActivity.kt: the ad if it may, the preview always
Ads.inter(this, "editor_export") { openPreview() }` },
  { tab: 'Remote Config', icon: 'M6 15a4 4 0 0 1 .500-7.900A6 6 0 0 1 18 7.500a4 4 0 0 1 .500 7.500M12 11v9M9 14l3-3 3 3', path: 'core/integration/firebase/main/AdsConstant.kt', to: '/integrations/remote-config', say: 'A value you can change from the Firebase console, while the app is on the phone.', code: `
object AdsConstant {
    var showGalleryBannerAd by remoteString("yes")
    var interGapSeconds by remoteLong(30L)
    var galleryBannerAd by remoteAdUnit(
        test = "ca-app-pub-3940256099942544/9214589741",
        live = "ca-app-pub-xxx/yyy",
    )
}

// anywhere in the app: it's a variable
if (AdsConstant.showGalleryBannerAd == "yes") showBanner()` },
  { tab: 'Flags', icon: 'M5 21V4M5 5h12l-2.500 4L17 13H5', path: 'config/main/features.kt', to: '/architecture/flags', say: 'Ship it switched off. Open it for everyone without a new release.', code: `
object FeaturesConfig {
    val NEW_EDITOR by flag(false)
    val SHARE_SHEET by flag(true)
}

// anywhere in the app
if (FeaturesConfig.NEW_EDITOR.isOn) openNewEditor() else openEditor()

// or a whole screen, in routes.kt
Routes.FILTERS opens FiltersActivity::class onlyWhen FeaturesConfig.NEW_FILTERS` },
  { tab: 'Test', icon: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM8 12l3 3 5-6', path: 'feature/gallery/presentation/test/GalleryViewModelTest.kt', to: '/commands/checks#test', say: 'It comes with the feature: what the user does, then what they see. No phone needed.',
    run: { cmd: 'test gallery', title: 'Gallery › Screen', time: '4s', tests: [['a loved photo shows its heart at once', '0.02s'], ['turning the phone keeps the heart', '0.01s'], ['no internet says so, and the photos stay', '0.01s']],
      fail: { line: 8, why: 'expected to be true', cls: 'GalleryViewModelTest', file: 'feature/gallery/presentation/src/test/.../GalleryViewModelTest.kt', say: 'You read what broke, on which line, and what to give your agent.' } }, code: `
private val repo = FakeGalleryRepository(Photo(id = 7, title = "Sunset"))
@get:Rule val screen = ScreenRule { GalleryViewModel(repo) }

@Test
fun \`a loved photo shows its heart at once\`() = screen.test {
    start()
    send(GalleryAction.Love(state.photos.first()))
    assertThat(state.photos.first().loved).isTrue()
}` },
  { tab: 'Your agent', icon: 'M12 3l1.900 5.600L19.500 10.500l-5.600 1.900L12 18l-1.900-5.600L4.500 10.500l5.600-1.900zM19 16v5M16.500 18.500h5', path: 'ai/skill/new_battery.md', lang: 'markdown', to: '/architecture/batteries', say: 'It tells your agent where things go. What to write is up to the agent.', code: `
# Skill: Add a battery (a new core module)

Use it when the app needs something no core module does yet.

## Where everything goes

1. The module     core/integration/reminders/
2. Its switches   config/reminders.kt
3. The door       object Reminders
4. The plug       Bootstrap.setReminders { }
5. Your texts     app/boot/RemindersBoot.kt
6. The proof      src/test/

What it does is yours.` },
];

/** The other files of the tree. A click opens one in a tab of its own, after the tab named in `under`, and it stays. Every file in the tree has code: no click finds nothing. */
const SHOWCASE_FILES = [
  { under: 'Core', path: 'feature/editor/main/EditorAction.kt', to: '/basics/screen-cycle', say: 'What can the user do here? Read it, and you know the screen.', code: `
sealed interface EditorAction {
    data class Brightness(val value: Float) : EditorAction
    data object Save : EditorAction
}` },
  { under: 'Core', path: 'feature/editor/main/EditorViewModel.kt', to: '/basics/screen-cycle', say: 'What happens then? It decides, and never touches a view.', code: `
override fun onAction(action: EditorAction) {
    when (action) {
        is EditorAction.Brightness -> _state.update { it.copy(brightness = action.value) }
        EditorAction.Save -> viewModelScope.launch { save() }
    }
}

private suspend fun save() {
    _state.update { it.copy(saving = true) }
    val saved = repository.save(_state.value.photoId, _state.value.brightness)
    _state.update { it.copy(saving = false) }
    _event.trySend(if (saved) EditorEvent.Saved else EditorEvent.SaveFailed)
}` },
  { under: 'Core', path: 'feature/editor/main/EditorState.kt', to: '/basics/screen-cycle', say: 'What does the screen look like now? It\'s still true after a rotation.', code: `
data class EditorState(
    val photoId: Long = 0,
    val brightness: Float = 0f,
    val saving: Boolean = false,
)` },
  { under: 'Core', path: 'feature/editor/main/EditorEvent.kt', to: '/basics/screen-cycle', say: 'What happens once? A toast, not something that stays.', code: `
sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object SaveFailed : EditorEvent
}` },
  { under: 'Screen', path: 'feature/gallery/presentation/main/GalleryAction.kt', to: '/basics/screen-cycle', say: 'What can the user do here? Read it, and you know the screen.', code: `
sealed interface GalleryAction {
    data class Love(val photo: Photo) : GalleryAction
    data object Refresh : GalleryAction
}` },
  { under: 'Screen', path: 'feature/gallery/presentation/main/GalleryState.kt', to: '/basics/screen-cycle', say: 'What does the screen look like now? It\'s still true after a rotation.', code: `
data class GalleryState(
    val photos: List<Photo> = emptyList(),
)` },
  { under: 'Screen', path: 'feature/gallery/presentation/main/GalleryEvent.kt', to: '/basics/screen-cycle', say: 'What happens once? A toast, not something that stays.', code: `
sealed interface GalleryEvent {
    data object RefreshFailed : GalleryEvent
}` },
  { under: 'Core', path: 'feature/editor/test/EditorViewModelTest.kt', to: '/commands/checks#test', say: 'The bad day, tried on purpose: the save fails, and the user hears about it.',
    run: { cmd: 'test editor', title: 'Editor › Screen', time: '4s', tests: [['a save that fails says so, and the button works again', '0.02s'], ['the brightness is what the finger chose', '0.01s']] }, code: `
private val repo = FakeEditorRepository()
@get:Rule val screen = ScreenRule { handle -> EditorViewModel(handle, repo) }

@Test
fun \`a save that fails says so, and the button works again\`() = screen.test {
    repo.fails = true
    start()
    send(EditorAction.Save)
    assertThat(nextEvent()).isEqualTo(EditorEvent.SaveFailed)
    assertThat(state.saving).isFalse()
}` },
  { under: 'make:app', path: 'app/main/boot/AppBoot.kt', to: '/architecture/lifecycle', say: 'Everything the app sets up at start, in order. Something new is one more line.', code: `
fun Bootstrap.inject(app: Application) {
    Container.boot(Providers.all(app))

    Bootstrap
        .setTheme(ThemeR.style.AppTheme, mode = AppPrefs.theme)
        .setRoutes(appRoutes)
        .setAnalytics(AnalyticsBoot.eventBox(app))
        .setAds(AdsBoot.ads)
        .setPlayStore(PlayStoreBoot.playStore)
        .init(app)

    UpdateBoot.start(app)
}` },
  { under: 'make:app', path: 'app/main/boot/Providers.kt', to: '/architecture/container', say: 'Every module that brings something, in one list. artisan adds the line.', code: `
object Providers {
    fun all(context: Context): List<ServiceProvider> {
        val app = context.applicationContext
        return listOf(
            DataServiceProvider(app),
            GalleryServiceProvider(),
        )
    }
}` },
  { under: 'Switches', path: 'config/main/ads.kt', to: '/architecture/configuration', say: 'Everything about ads that is decided when you build.', code: `
object AdsConfig {
    // false = no ads anywhere: for a demo or a store video
    const val ADS_ENABLED = true

    // yours for the store, Google's while you test
    const val APP_ID_LIVE = ""
    const val APP_ID_TEST = "ca-app-pub-3940256099942544~3347511713"
    val APP_ID: String get() = if (AppConfig.LIVE_ADS) APP_ID_LIVE else APP_ID_TEST

    // a short "Loading ad" screen before a full-screen ad
    const val INTER_WAIT_LOADER = false
}` },
  { under: 'Switches', path: 'config/main/splash.kt', to: '/architecture/configuration', say: 'How long the splash waits, in one place.', code: `
object SplashConfig {
    // the longest it waits for its ad
    const val AD_WAIT_MILLIS = 3000L

    // no internet: go on sooner
    const val OFFLINE_MILLIS = 1000L

    // the shortest it shows, 0 = as fast as it can
    const val MIN_MILLIS = 0L
}` },
  { under: 'House rules', path: 'core/platform/base/main/BaseActivity.kt', to: '/architecture/pipeline', say: 'Where the house rules live. It says when, the pipes do the work.', code: `
abstract class BaseActivity : AppCompatActivity(), AdScreen {

    open val screenConfig = ScreenConfig()

    override fun onCreate(savedInstanceState: Bundle?) {
        flow(Moment.BEFORE_CREATE)
        super.onCreate(savedInstanceState)
        flow(Moment.CREATE)
    }

    override fun onResume() {
        super.onResume()
        flow(Moment.RESUME)
    }
}` },
  { under: 'House rules', path: 'feature/player/main/PlayerAction.kt', to: '/basics/screen-cycle', say: 'What can the user do here? Read it, and you know the screen.', code: `
sealed interface PlayerAction {
    data object PlayPause : PlayerAction
    data class SeekTo(val millis: Long) : PlayerAction
    data object Ended : PlayerAction
}` },
  { under: 'House rules', path: 'feature/player/main/PlayerViewModel.kt', to: '/basics/screen-cycle', say: 'What happens then? It decides, and never touches a view.', code: `
override fun onAction(action: PlayerAction) {
    when (action) {
        PlayerAction.PlayPause -> _state.update { it.copy(playing = !it.playing) }
        is PlayerAction.SeekTo -> _state.update { it.copy(position = action.millis) }
        PlayerAction.Ended -> {
            _state.update { it.copy(playing = false, position = 0) }
            _event.trySend(PlayerEvent.Finished)
        }
    }
}` },
  { under: 'House rules', path: 'feature/player/main/PlayerState.kt', to: '/basics/screen-cycle', say: 'What does the screen look like now? Turn the phone, and the video is where it was.', code: `
data class PlayerState(
    val playing: Boolean = false,
    val position: Long = 0,
)` },
  { under: 'House rules', path: 'feature/player/main/PlayerEvent.kt', to: '/basics/screen-cycle', say: 'What happens once? The video ended, so the screen closes.', code: `
sealed interface PlayerEvent {
    data object Finished : PlayerEvent
}` },
  { under: 'House rules', path: 'feature/player/test/PlayerViewModelTest.kt', to: '/commands/checks#test', say: 'Turn the phone in the middle of a video, without a phone.',
    run: { cmd: 'test player', title: 'Player › Screen', time: '3s', tests: [['turning the phone keeps the place in the video', '0.02s'], ['the end of the video closes the screen', '0.01s']] }, code: `
@get:Rule val screen = ScreenRule { PlayerViewModel() }

@Test
fun \`turning the phone keeps the place in the video\`() = screen.test {
    start()
    send(PlayerAction.SeekTo(42_000))
    rotate()
    assertThat(state.position).isEqualTo(42_000)
}` },
  { under: 'Theme', path: 'core/foundation/theme/main/AppTheme.kt', to: '/basics/theme', say: 'The colours for code that has no layout. Right in light and in dark.', code: `
// a colour, in the mode in use
AppTheme.color(context, R.attr.appPrimary)

// is it dark now?
if (AppTheme.isDark(context)) showStars()

// Settings > Theme: the open screens fade into it
AppTheme.switchTo(this, AppCompatDelegate.MODE_NIGHT_YES)` },
  { under: 'Settings', path: 'core/foundation/prefs/main/PrefStore.kt', to: '/basics/preferences', say: 'What makes a saved value feel like a variable. Any module can have its own store.', code: `
object EditorPrefs : PrefStore("editor") {

    var seenTips by boolean("seen_tips", false)

    private val brushPref = int("brush", 12)
    var brush by brushPref
    val brushFlow = brushPref.flow    // the screen redraws when it changes
}

// ready before the app starts: nothing to set up
EditorPrefs.brush = 20` },
  { under: 'Domain', path: 'feature/gallery/domain/main/Photo.kt', to: '/architecture/modules', say: 'One photo, as the app thinks of it. No table and no server in here.', code: `
data class Photo(
    val id: Long,
    val title: String,
    val loved: Boolean = false,
)` },
  { under: 'Container', path: 'domain/main/Container.kt', to: '/architecture/container', say: 'One box for what your classes need. No library, you can read all of it.', code: `
// made once, then kept
singleton<GalleryRepository> { GalleryRepositoryImpl(get(), get()) }

// made again each time you ask
bind<PhotoExporter> { PhotoExporter(get()) }

// ask by type
val photos: GalleryRepository = Container.get()

// forgot one? It tells you where to fix it
// Nothing bound for PhotoExporter: add singleton<PhotoExporter> { ... }` },
  { under: 'Container', path: 'data/main/DataServiceProvider.kt', to: '/architecture/container', say: 'What several features share is bound here. One feature\'s own things stay with the feature.', code: `
class DataServiceProvider(private val app: Context) : ServiceProvider {

    override fun register() {
        singleton<SettingsRepository> { SettingsRepositoryImpl(app) }
    }
}` },
  { under: 'Ads', path: 'core/integration/ads/main/Ads.kt', to: '/integrations/ads', say: 'The one door to every ad. Premium, no internet, no ad: your screen goes on.', code: `
Ads.banner(this, AdPlacements.gallery, binding.galleryAd)
Ads.native(this, AdPlacements.exit, binding.exitAd)

// full screen: what comes after runs with or without the ad
Ads.inter(this, "editor_export") { openPreview() }
Ads.interThenFinish(this, "editor_back")

// the user leaves to share: no ad when they come back
Ads.noAppOpen()
startActivity(shareIntent)` },
  { under: 'Your agent', path: 'ai/skill/feature.md', lang: 'markdown', to: '/workspace/agent', say: 'How this app adds a feature, so every agent does it your way.', code: `
# Skill: Features, screens and modules

## Checklist

1. artisan make:feature <name>; never copy another screen by hand
2. Fill State / Action / Event and the layout
3. Open another module's screen by route only
4. Translate the new strings: artisan check:strings
5. Build: ./gradlew assembleDebug` },
  { under: 'Your agent', path: 'ai/skill/testing.md', lang: 'markdown', to: '/workspace/agent', say: 'The rule that keeps an agent honest: fix the code, not the test.', code: `
# Skill: Test what you write

**Fix the code, not the test.** Never delete, skip or
loosen a test to get green.

## Checklist

1. Name it after what the user gets
2. A bug fix starts with a test that fails
3. Run the feature's tests, then all: artisan test` },
];

/** The project's folders, always in this order. The note says what a folder is for; more files make a branch look like the real one. */
const SHOWCASE_FOLDERS = { ai: 'your agent\'s desk', app: 'starts it all', config: 'every switch', core: 'the batteries', domain: 'shared promises', data: 'shared answers', feature: 'your screens' };
/** A screen is five files, in the order of one tap, and its test. `main` and `test` in a path are the module's src/main and src/test. */
const fiveFiles = (at) => ['Action', 'ViewModel', 'State', 'Event', 'Activity'].map((job) => at + job + '.kt').concat(at.replace('/main/', '/test/') + 'ViewModelTest.kt');
const sourceSet = (name) => /^(main|test)$/.test(name) ? 'src/' + name : name;
/** Only the order of the rows. A file is in the tree when it has code above. */
const SHOWCASE_ORDER = ['ai/skill/feature.md', 'ai/skill/testing.md', 'app/main/App.kt', 'app/main/boot/AppBoot.kt', 'app/main/boot/Providers.kt', 'app/main/navigation/routes.kt', 'config/main/app.kt', 'config/main/ads.kt', 'config/main/features.kt', 'config/main/splash.kt',
  'core/foundation/theme/main/AppTheme.kt', 'core/foundation/prefs/main/PrefStore.kt', 'core/integration/ads/main/Ads.kt', 'core/platform/base/main/BaseActivity.kt', 'domain/main/Container.kt', 'data/main/DataServiceProvider.kt',
  ...fiveFiles('feature/gallery/presentation/main/Gallery'), 'feature/gallery/domain/main/Photo.kt', 'feature/gallery/data/main/GalleryApi.kt', ...fiveFiles('feature/editor/main/Editor'), ...fiveFiles('feature/player/main/Player')];

/** Folder icons in the Material style: a solid colour and a small sign. [colour, sign]; other folders take the colour of the one they're in. */
const FOLDER_ICONS = {
  ai: ['#9575cd', 'M16 10l1.300 3.700L21 15l-3.700 1.300L16 20l-1.300-3.700L11 15l3.700-1.300z'],
  app: ['#66bb6a', 'M11.500 19a4.500 4.500 0 0 1 9 0zM12.500 12.500l1.200 2M19.500 12.500l-1.200 2'],
  config: ['#42a5f5', 'M11 13.500h10M11 17.500h10M14 12v3M18 16v3'],
  core: ['#ffa726', 'M16 11l5 2.500-5 2.500-5-2.500zM11 17l5 2.500 5-2.500'],
  domain: ['#ec407a', 'M16 19.500l-4.300-4.300a2.400 2.400 0 0 1 4.300-2.200 2.400 2.400 0 0 1 4.300 2.200z'],
  data: ['#ffca28', 'M12 12.500h8v2h-8zM12 17h8v2h-8z'],
  feature: ['#26a69a', 'M13 11h6v9h-6z'],
  presentation: ['#5c6bc0', 'M11 12h10v6H11zM14 20h4'],
  main: ['#42a5f5', 'M11 13l3 2.500-3 2.500M16 19h4'],
  test: ['#26c6da', 'M12 16l3 3 5-6'],
};
const FILE_ICONS = { // [colour, shape], drawn in order
  kt: [['#7f52ff', 'M4 4h16L4 20z'], ['#e2446f', 'M12 12l8 8H4z']],
  xml: [['#ff7043', 'M8.500 6L10 7.500 5.500 12l4.500 4.500L8.500 18l-6-6zM15.500 6L14 7.500l4.500 4.500-4.500 4.500 1.500 1.500 6-6z']],
  md: [['#42a5f5', 'M2 6h20v12H2zM5 15.500h2v-3.500l2 2.300 2-2.300v3.500h2v-7h-2l-2 2.500-2-2.500H5zM17.500 15.500l3-3.500h-2V8.500h-2V12h-2z']],
};

const CodeShowcase = {
  template: `
  <div class="show">
    <div class="show-bar">
    <button type="button" class="show-arrow" @click="slide(-1)" :disabled="!more.left" aria-label="Earlier tabs">‹</button>
    <div class="show-tabs" role="tablist" aria-label="The files of an app" ref="tabs" @keydown.right.prevent="pick(tabAt + 1)" @keydown.left.prevent="pick(tabAt - 1)" @keydown.home.prevent="pick(0)" @keydown.end.prevent="pick(-1)" @scroll.passive="look">
      <button v-for="(f, i) in tabs" :key="f.path" type="button" role="tab" :id="'show-tab-' + i" aria-controls="show-panel" :aria-selected="i === tabAt" :tabindex="i === tabAt ? 0 : -1" :style="{ '--c': colour(f) }" @click="pick(i)"><svg viewBox="0 0 24 24" aria-hidden="true"><path :d="f.icon || FILE"/></svg>{{ f.tab || f.path.split('/').pop() }}</button>
    </div>
    <button type="button" class="show-arrow" @click="slide(1)" :disabled="!more.right" aria-label="More tabs">›</button>
    </div>
    <div class="show-panel" role="tabpanel" id="show-panel" :aria-labelledby="'show-tab-' + tabAt">
      <nav class="show-tree" ref="tree" aria-label="Where the file sits">
        <p><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="1" y="1" width="22" height="22" rx="6" fill="#ab47bc"/><circle cx="16.500" cy="8" r="2" fill="#ffd54f"/><path d="M4 18l5.500-7.500 4 5 2-2.500L20 18z" fill="#fff"/></svg>PhotoCraft<small>Android</small></p>
        <button v-for="r in tree" :key="r.path" type="button" :class="{ folder: r.folder, open: r.open, test: r.test }" :aria-expanded="r.folder ? r.open : null" :style="{ '--d': r.depth, '--c': r.colour }" :aria-current="r.path === now.path ? 'true' : null" @click="r.holds ? fold(r) : go(r.tab)">
          <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path v-if="r.folder" d="M9 6l6 6-6 6"/></svg><svg viewBox="0 0 24 24" aria-hidden="true"><path v-for="[fill, d] in r.icon" :d="d" :fill="fill" fill-rule="evenodd"/><path v-if="r.sign" class="sign" :d="r.sign"/></svg>{{ r.name }}<small v-if="r.note">{{ r.note }}</small></button>
      </nav>
      <div class="show-code">
        <p class="show-crumb">{{ way }}<span><button v-for="r in beside" :key="r.path" type="button" :aria-current="r.path === now.path ? 'true' : null" @click="go(r.tab)">{{ r.name }}</button></span></p>
        <div class="show-body" :class="{ 'has-run': now.run }" :key="at">
          <div class="show-src" v-html="html" @click="$root.onArticleClick($event)"></div>
          <div v-if="now.run" class="show-run">
            <p class="show-run-bar"><span>Terminal</span><span v-if="now.run.fail" role="group" aria-label="The result of the test"><button type="button" :aria-pressed="!broken" @click="result(false)">Passes</button><button type="button" :aria-pressed="broken" @click="result(true)">Fails</button></span></p>
            <div class="show-run-out" ref="out" tabindex="0" aria-label="What artisan test prints" :key="broken"><p v-for="(l, i) in printed" :key="i" :style="{ '--i': i }"><span v-for="[text, look] in l" :class="look">{{ text }}</span></p></div>
          </div>
          <aside v-if="now.switches" class="show-try">
            <button v-for="w in now.switches" :key="w.name" type="button" role="switch" :aria-checked="on[w.name]" @click="flip(w)">{{ w.label }}<i></i></button>
            <div class="show-phone" aria-hidden="true">
              <b>PhotoCraft</b><span class="tiles"><i v-for="n in 4"></i></span>
              <Transition name="pop"><span v-if="on.EVENT_BOX" class="events"><em>Event box</em>editor_open<br>editor_save_click</span></Transition>
              <Transition name="pop"><span v-if="on.ADS_ENABLED" class="strip" :class="{ mine: on.LIVE_ADS }">{{ on.LIVE_ADS ? 'Your ad' : 'Test ad' }}</span></Transition>
            </div>
          </aside>
        </div>
        <p class="show-say" aria-live="polite"><span>{{ say }}</span> <a :href="link(now.to)">Read more</a></p>
      </div>
    </div>
  </div>`,
  data: () => ({ FILE: 'M14 3H7a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h10a1 1 0 0 0 1-1V7zM14 3v4h4', opened: [], folded: [], broken: false, files: [...SHOWCASE, ...SHOWCASE_FILES], at: 0, flipped: 0, more: { left: false, right: true },
    on: Object.fromEntries(SHOWCASE.flatMap((f) => f.switches || []).map((w) => [w.name, w.on])) }),
  computed: {
    now() { return this.files[this.at]; },
    /** What `artisan test` prints for this file, a list of [text, look] per line, as in testLines (Testing.kt). */
    printed() {
      const { cmd, title, time, tests, fail } = this.now.run, bad = this.broken, n = tests.length;
      const lines = [[['$ ', 'dim'], ['artisan ' + cmd, 'info']], [], [[' FEATURES', 'strong']], [],
        [['  '], bad ? [' FAIL ', 'badge bad'] : [' PASS ', 'badge good'], ['  ' + title, 'strong'], ['   viewmodel', 'dim']],
        ...tests.map(([name, took], i) => [bad && !i ? ['  ⨯ ', 'no'] : ['  ✓ ', 'yes'], [name, 'name'], [took, 'dim took']]), []];
      if (bad) {
        const code = this.now.code.trim().split('\n'), near = [fail.line - 2, fail.line - 1, fail.line, fail.line + 1].filter((l) => code[l - 1] !== undefined);
        lines.push([['  '], [' FAILED ', 'badge bad'], ['  ' + title + ' › '], [tests[0][0], 'strong']], [['  ' + fail.why, 'no']], [],
          [['  at ', 'dim'], [fail.file + ':' + fail.line, 'info']], ...near.map((l) => [[l === fail.line ? '  > ' : '    ', 'no'], [l + ' | ', 'dim'], [code[l - 1], l === fail.line ? '' : 'dim']]), [],
          [['  $ artisan prompt test:' + fail.cls, 'info']], []);
      }
      return [...lines, [['  Tests:  ', 'dim'], ...(bad ? [['1 failed', 'no'], [', ']] : []), [n - bad + ' passed', 'yes'], [' (' + n + ')', 'dim']], [['  Time:   ', 'dim'], [time]]];
    },
    /** The line to mark: the switch you flipped, or where the test broke. */
    marked() { return this.now.switches ? this.flipped : this.broken ? this.now.run.fail.line : 0; },
    say() { if (this.broken) return this.now.run.fail.say; return typeof this.now.say === 'function' ? this.now.say(this.on) : this.now.say; },
    /** The code with the switches as they are now, and the last one you flipped marked. */
    code() { return (this.now.switches || []).reduce((code, w) => code.replace(new RegExp(w.name + ' = \\w+'), w.name + ' = ' + this.on[w.name]), this.now.code.trim()); },
    /** The jobs, and after each one the files you opened from the tree. */
    tabs() { return SHOWCASE.flatMap((f) => [f, ...this.opened.filter((o) => o.under === f.tab)]); },
    tabAt() { return this.tabs.findIndex((f) => f.path === this.now.path); },
    way() { return this.now.path.split('/').slice(0, -1).map(sourceSet).join(' › '); },
    /** On a phone, instead of the tree: the files next to the open one that can be opened too. */
    beside() { const folder = this.now.path.replace(/[^/]+$/, ''); return this.tree.filter((r) => !r.folder && r.path.replace(/[^/]+$/, '') === folder); },
    /** The rows to draw: the seven folders, and inside them only the branch the open file is on. `tab`: the file a click opens, for a folder its first one. */
    tree() {
      const place = (path) => (SHOWCASE_ORDER.indexOf(path) + 1) || 999;
      const files = this.files.map((f) => f.path).sort((a, b) => place(a) - place(b)), rows = [];
      const list = (at, depth, above) => {
        const inside = files.filter((f) => f.startsWith(at)).map((f) => f.slice(at.length));
        const names = [...new Set(inside.map((f) => f.includes('/') ? f.split('/')[0] + '/' : f))];
        const rank = (n) => n === 'test/' ? 2 : n.endsWith('/') ? 0 : 1;
        if (at) names.sort((a, b) => rank(a) - rank(b));
        for (const n of names) {
          const path = at + n, folder = n.endsWith('/'), holds = folder && this.now.path.startsWith(path), open = holds && !this.folded.includes(path), name = n.replace('/', '');
          const [colour, sign] = (folder && FOLDER_ICONS[name]) || [above];
          const icon = folder ? [[colour, 'M2 6a2 2 0 0 1 2-2h5l2.500 2.500H20a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2z']] : FILE_ICONS[name.split('.').pop()];
          rows.push({ path, colour, folder, open, depth, name: folder ? sourceSet(name) : name, test: path.includes('/test/'), icon, sign: folder && sign, note: at ? '' : SHOWCASE_FOLDERS[name], holds, tab: this.files.findIndex((f) => folder ? f.path.startsWith(path) : f.path === path) });
          if (open) list(path, depth + 1, colour);
        }
      };
      list('', 0);
      return rows;
    },
    html() { return renderMarkdown('```' + (this.now.lang || 'kotlin') + ' title="' + this.now.path.split('/').pop() + '"' + (this.marked ? ' {' + this.marked + '}' : '') + '\n' + this.code + '\n```'); },
  },
  mounted() { this.look(); addEventListener('resize', this.look); document.fonts?.ready.then(() => this.look()); },
  beforeUnmount() { removeEventListener('resize', this.look); },
  methods: {
    link: (to) => href(to),
    /** A tab has the colour of its folder in the tree. */
    colour: (f) => FOLDER_ICONS[f.path.split('/')[0]][0],
    flip(w) { this.on[w.name] = !this.on[w.name]; this.flipped = w.line; },
    /** The test's other result. A failure is read from the end, like in a terminal. */
    async result(broken) { this.broken = broken; await this.$nextTick(); this.$refs.out.scrollTop = broken ? this.$refs.out.scrollHeight : 0; },
    /** Which arrows have something to show. */
    look() {
      const bar = this.$refs.tabs;
      if (bar) this.more = { left: bar.scrollLeft > 4, right: bar.scrollLeft + bar.clientWidth < bar.scrollWidth - 4 };
    },
    /** An arrow moves the row of tabs by most of its width; the open file stays. */
    slide(way) {
      const bar = this.$refs.tabs;
      bar.scrollBy({ left: way * bar.clientWidth * .7, behavior: STILL ? 'auto' : 'smooth' });
    },
    /** A tab by its place in the row; past the end it starts again. */
    pick(i) { this.go(this.files.findIndex((f) => f.path === this.tabs.at(i % this.tabs.length).path)); },
    /** The folder the open file is in: a click folds it, the next one unfolds it. */
    fold(r) { this.folded = this.folded.includes(r.path) ? this.folded.filter((p) => p !== r.path) : [...this.folded, r.path]; },
    /** Opens a file: its tab and its row in the tree both come into view, without moving the page. */
    async go(i) {
      this.at = i;
      this.folded = [];
      this.broken = false;
      if (!this.now.tab && !this.opened.some((f) => f.path === this.now.path)) this.opened.push(this.now);
      await this.$nextTick();
      const bar = this.$refs.tabs, tab = bar.children[this.tabAt];
      if (bar.contains(document.activeElement)) tab.focus({ preventScroll: true });
      bar.scrollTo({ left: tab.offsetLeft - (bar.clientWidth - tab.offsetWidth) / 2, behavior: STILL ? 'auto' : 'smooth' });
      this.look();
      const tree = this.$refs.tree, row = tree.querySelector('[aria-current]'), box = tree.getBoundingClientRect(), at = row?.getBoundingClientRect();
      if (at?.height && (at.top < box.top || at.bottom > box.bottom)) tree.scrollTop += at.top - box.top - (box.height - at.height) / 2;
    },
  },
};
