/* The home page's three friends: a developer, artisan (a ninja robot) and an AI agent at one desk, building one feature. Six beats, then again.
   The scene is one SVG. The player only sets data-beat and data-who and types the terminal line; style.css (.fr-*) does the moving. */

/** What happens, in order. `who` has the turn: their colour lights up. `cmd` is typed, `out` is what artisan prints (or `code`, what the agent writes), `ms` is how long to look at it. */
const FRIENDS = [
  { name: 'Ask', who: 'you', say: 'Say what you want.', cmd: 'artisan make:feature editor', out: '', ms: 900 },
  { name: 'Base', who: 'artisan', say: 'Makes the base. The same five files in every app.', cmd: 'artisan make:feature editor', out: '✓ Open it from any module: open(Routes.EDITOR)', typed: true, ms: 2800 },
  { name: 'Hand over', who: 'artisan', say: 'Writes the prompt: the files, the skills, the checks.', cmd: 'artisan prompt editor "save the photo"', out: '✓ Copied. Paste it in your agent.', ms: 2400 },
  { name: 'Toppings', who: 'agent', say: 'Adds the toppings: the part that is only your app.', code: 'binding.editorSave.onClick { save() }', out: '', ms: 2600 },
  { name: 'Check', who: 'artisan', say: 'Spots what\'s missing, and the agent fixes it.', cmd: 'artisan check:events', out: 'not in event.md: editor_save_click', ms: 3800 },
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
<svg viewBox="0 50 760 318" aria-hidden="true" focusable="false">
  <defs><linearGradient id="fr-red" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ff4a3d"/><stop offset="1" stop-color="#d81e10"/></linearGradient>
    <linearGradient id="fr-ai" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9b7bff"/><stop offset=".55" stop-color="#6d5cf0"/><stop offset="1" stop-color="#28b6e8"/></linearGradient>
    <linearGradient id="fr-hood" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#34b36b"/><stop offset="1" stop-color="#1f8a4c"/></linearGradient>
    <radialGradient id="fr-s-you"><stop offset="0" stop-color="#34b36b" stop-opacity=".38"/><stop offset="1" stop-color="#34b36b" stop-opacity="0"/></radialGradient>
    <radialGradient id="fr-s-artisan"><stop offset="0" stop-color="#ff4a3d" stop-opacity=".36"/><stop offset="1" stop-color="#ff4a3d" stop-opacity="0"/></radialGradient>
    <radialGradient id="fr-s-agent"><stop offset="0" stop-color="#7f6bff" stop-opacity=".42"/><stop offset="1" stop-color="#7f6bff" stop-opacity="0"/></radialGradient>
    <clipPath id="fr-glass"><rect x="219" y="184" width="66" height="124" rx="8"/></clipPath></defs>
  <ellipse class="fr-floor" cx="380" cy="356" rx="350" ry="12"/>

  <!-- whose turn it is -->
  <circle class="fr-spot you" cx="120" cy="215" r="150" fill="url(#fr-s-you)"/><circle class="fr-spot artisan" cx="380" cy="215" r="165" fill="url(#fr-s-artisan)"/><circle class="fr-spot agent" cx="640" cy="215" r="150" fill="url(#fr-s-agent)"/>

  <!-- the developer: a green hoodie, headphones, a microphone -->
  <g class="fr-dev fr-breath">
    <path class="fr-sleeve" d="M84 240Q60 268 76 306"/>
    <path class="fr-hoodback" d="M82 222q0-34 38-34t38 34q-6 14-38 14t-38-14z"/>
    <path class="fr-shirt" d="M74 322V246q0-32 32-32h28q32 0 32 32v76z"/>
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
    <g class="fr-devarm"><path class="fr-sleeve" d="M156 242L184 268"/><circle class="fr-skin" cx="188" cy="272" r="10"/><path class="fr-thumb" d="M190 270L205 268"/></g>
  </g>
  <g class="fr-mic"><path d="M34 316V262l22-24"/><rect x="50" y="214" width="17" height="30" rx="8.5" transform="rotate(38 58 229)"/></g>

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

  <!-- artisan, in the middle: a ninja robot -->
  <g class="fr-art">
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
  <g class="fr-laptop"><rect x="68" y="254" width="104" height="62" rx="8"/><path d="M58 316H182"/><g class="fr-droid"><path d="M106 292a14 14 0 0 1 28 0zM110 276l4 6M130 276l-4 6"/></g></g>
  <g class="fr-laptop"><rect x="588" y="254" width="104" height="62" rx="8"/><path d="M578 316H702"/><path class="fr-typing" d="M622 278H650M622 290H662"/></g>
  <g class="fr-phone"><rect class="fr-glow" x="207" y="172" width="90" height="148" rx="20"/><rect class="fr-case" x="213" y="178" width="78" height="138" rx="14"/>
    <g clip-path="url(#fr-glass)"><rect class="fr-glass" x="219" y="184" width="66" height="124"/>
      <g class="fr-screen"><rect class="fr-bar" x="219" y="184" width="66" height="20"/><text x="227" y="198">Editor</text><rect class="fr-empty" x="227" y="212" width="50" height="58" rx="5"/></g>
      <g class="fr-photo"><rect class="fr-sky" x="227" y="212" width="50" height="58" rx="5"/><circle class="fr-sun" cx="264" cy="226" r="6"/><path class="fr-hill" d="M227 270v-16l15-17 13 15 8-8 14 15v6a5 5 0 0 1-5 5h-40a5 5 0 0 1-5-5z"/>
        <rect class="fr-save" x="227" y="279" width="50" height="19" rx="9.5"/><text class="on" x="252" y="292.5">Save</text></g></g></g>

  <!-- what goes from hand to hand -->
  <g class="fr-cards">${FRIENDS_CARDS}</g>
  <g class="fr-map"><path class="slip" d="M-24-32H24V28l-8 6-8-6-8 6-8-6-8 6-8-6z"/><text y="-17">prompt</text><path class="way" d="M-15-7l3 3 5-6M-15 5l3 3 5-6M-15 17l3 3 5-6"/><path class="row" d="M0-6H15M0 6H11M0 18H14"/></g>
  <g class="fr-tops"><g style="--i:0"><path style="fill:#9b7bff" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:1"><path style="fill:#28b6e8" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:2"><path style="fill:#ffc93c" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:3"><path style="fill:#34b36b" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g><g style="--i:4"><path style="fill:#ff6b5e" d="M0-9L2.600-2.600 9 0 2.600 2.600 0 9-2.600 2.600-9 0-2.600-2.600z"/></g></g>
  <g class="fr-note"><rect x="-22" y="-26" width="44" height="52" rx="6"/><path d="M-12-13H12M-12-3H6"/><circle class="todo" cx="0" cy="12" r="7"/><g class="done"><circle cx="0" cy="12" r="9"/><path d="M-4 12l3 3 5-6"/></g></g>

  ${friendsBubble('b1', 92, 58, 212, 40, 'I need an editor screen')}
  ${friendsBubble('b3', 282, 100, 196, 98, 'It\'s all in the prompt')}
  ${friendsBubble('b4', 566, 54, 148, 74, 'I\'ll write Save!')}
  ${friendsBubble('b5', 268, 100, 224, 112, 'One event isn\'t noted yet')}
  ${friendsBubble('b6', 62, 58, 116, 58, 'It works!')}
  <g class="fr-cheer"><path d="M200 164l-8-14M252 158v-16M304 164l8-14"/></g>
  <g class="fr-tag you"><rect x="88" y="336" width="64" height="24" rx="12"/><text x="120" y="352.500">You</text></g>
  <g class="fr-tag artisan"><rect x="338" y="336" width="84" height="24" rx="12"/><text x="380" y="352.500">artisan</text></g>
  <g class="fr-tag agent"><rect x="592" y="336" width="96" height="24" rx="12"/><text x="640" y="352.500">Your agent</text></g>
</svg>`;

const FriendsBanner = {
  template: `
  <figure class="fr" :class="{ 'is-paused': !playing }" :data-beat="beat + 1" :data-who="now.who" ref="box">
    <figcaption class="sr-only">A developer, artisan and an AI agent build one feature together.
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
