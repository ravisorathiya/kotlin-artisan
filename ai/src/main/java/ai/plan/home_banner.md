# Docs home: three friends build an app

Version: 0.29.0
Workflow: v_0_17
Summary: An animated banner on the docs home: a developer, artisan and an AI agent build one feature together
Status: `[x]` (2026-12-29)

## What the user asked (2026-12-29)

An animation on the home page with artisan in the center, the developer on one side and the agent on the other, that tells what artisan does.
artisan is a friend who sits between them, helps both, and makes Android development smoother.

## Decisions (the user, 2026-12-29)

- The docs home, not the dashboard. The terminal that types `make:app` to `app:dashboard` stays on top; the friends are under it.
- The story: one feature, the whole cycle (ask, set up, hand over, build, check, run).
- Drawn characters, not windows or icons: the developer in a hoodie with headphones, artisan as a ninja robot, the agent as a floating AI with a spark and a cursor (no
  real person, no brand's logo).
- The message: artisan makes the base, the agent adds the toppings. artisan is the friend in between.
- One colour each (you green, artisan red, agent violet); whoever has the turn lights up.
- The section "Output that reads like a report" is gone from the home page.
- Dropped after a preview (2026-12-29): artisan as a dark power dial with a Ben 10 feel. The user prefers the three characters.

## How it fits

- `docs/home.js`: `FRIENDS` (the six beats), the scene as one inline SVG, and the Vue component `friends-banner` with its player.
- `docs/style.css`, `.fr-*`: where everything is on each beat. `site/pages.js` runs `home.js` too, and fixes its path in every page.
- It waits off screen and in a hidden tab. Reduced motion: no autoplay, it rests on the last beat, the steps still work.
