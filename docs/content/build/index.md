# Build PhotoCraft

You learn a tool fastest by finishing something with it. Over the next five pages you build one real app, **PhotoCraft**: pick a photo, edit it, export it. Each step is a
command or two and a few lines of your own code. Every other page in these docs uses the same app, so what you read
there is what you built here.

::: demo PhotoCraft in one look
A photo editor in 12 languages, light and dark, with ads, events, Remote Config and a signed release. About two hundred
lines of it are yours, half of them layouts. artisan writes the rest, and every line you type is on these pages.
:::

## The screens

```screens
Splash:splash --first launch--> Language:list --Done--> Main:main <--> Settings:settings
// These four come from one command, `make:app`.
Main:main --Edit a photo--> Gallery:grid --a photo--> Editor:editor --Export--> Preview:photo
// These three you add yourself, in step 2.
```

Three screens are the app itself, and each shows an ad and logs one tap that matters:

| Screen | What it shows | Ad | Event |
|---|---|---|---|
| Gallery | The phone's photos, in a grid | A banner | `gallery_photo_click` |
| Editor | The photo, a brightness slider, Save | A native, switched from Remote Config | `editor_save_click` |
| Preview | The result, and Export to save it | An interstitial before it opens | `preview_export_click` |

## The project

When you're done, the project looks like this. Don't learn it now. Come back when you wonder where something went:

```tree
PhotoCraft/
├── app/                      The launcher: App.kt (one line), boot/, Splash, Language, Settings, the update dialog
├── feature/
│   ├── main/                 The home screen, with "Edit a photo"
│   ├── gallery/              make:feature gallery --layers
│   │   ├── presentation/     GalleryActivity, ViewModel, State, Action, Event
│   │   ├── domain/           Photo, GalleryRepository
│   │   └── data/             GalleryRepositoryImpl: reads the phone's photos
│   └── editor/               make:feature editor, then make:screen preview
├── domain/                   Shared models and interfaces (empty at first)
├── data/                     Shared implementations (empty at first)
├── config/                   Every switch: app.kt, ads.kt, splash.kt ...
├── core/                     The 12 core modules: theme, ads, Firebase, ...
└── ai/                       The agent workspace: skills, plans, event.md
```

## The steps

Each step ends with something you can see on the phone:

| Step | You run | You get |
|---|---|---|
| 1. [Create it](#/guide/first-app) | `artisan make:app --multi --color purple` | Splash → Language → Main ↔ Settings, running |
| 2. [Gallery, editor, preview](#/build/screens) | `make:feature`, `make:screen` | The three screens, wired by route |
| 3. [Ads](#/build/ads) | Three keys, three lines, three calls | A banner, a native, an interstitial |
| 4. [Events and Remote Config](#/build/firebase) | `check:events` | Every tap counted, the native switched from the console |
| 5. [Translate, test, ship](#/build/ship) | `make:lang`, `app:*`, `make:aab` | A signed AAB for the Play Console |

You need Android Studio, Java 17 and artisan ([Installation](#/guide/installation)). A phone helps from step 1 on.
