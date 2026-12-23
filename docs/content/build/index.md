# Build PhotoCraft

Over the next five pages you build one real app, **PhotoCraft**: pick a photo, edit it, export it. Each step is a
command or two and a few lines of your own code. Every other page in these docs uses the same app, so what you read
there is what you built here.

::: demo PhotoCraft in one look
A photo editor in 12 languages, light and dark, with ads, events, Remote Config and a signed release. About thirty
lines of it are yours. artisan writes the rest.
:::

## The screens

```flow
# make:app writes these
SplashActivity --first launch--> LanguageActivity --Done--> MainActivity <--> SettingsActivity
# you add these
MainActivity --Edit a photo--> GalleryActivity --a photo--> EditorActivity --Export--> PreviewActivity
```

| Screen | What it shows | Ad | Event |
|---|---|---|---|
| Gallery | the phone's photos, in a grid | a banner | `gallery_photo_click` |
| Editor | the photo, a brightness slider, Save | a native, switched from Remote Config | `editor_save_click` |
| Preview | the result, Export and Share | an interstitial before it opens | `preview_export_click` |

## The project

```tree
PhotoCraft/
├── app/                      the launcher: App.kt (one line), boot/, Splash, Language, Settings, the update dialog
├── feature/
│   ├── main/                 the home screen, with "Edit a photo"
│   ├── gallery/              make:feature gallery --layers
│   │   ├── presentation/     GalleryActivity, ViewModel, State, Action, Event
│   │   ├── domain/           Photo, GalleryRepository
│   │   └── data/             GalleryRepositoryImpl: reads the phone's photos
│   └── editor/               make:feature editor, then make:screen preview
├── domain/                   shared models and interfaces (empty at first)
├── data/                     shared implementations (empty at first)
├── config/                   every switch: app.kt, ads.kt, splash.kt ...
├── core/                     the 11 core modules: theme, ads, Firebase, ...
└── ai/                       the agent workspace: skills, plans, event.md
```

## The steps

| Step | You run | You get |
|---|---|---|
| 1. [Create it](#/guide/first-app) | `artisan make:app --multi --color purple` | Splash → Language → Main ↔ Settings, running |
| 2. [Gallery, editor, preview](#/build/screens) | `make:feature`, `make:screen` | the three screens, wired by route |
| 3. [Ads](#/build/ads) | three keys, three lines, three calls | a banner, a native, an interstitial |
| 4. [Events and Remote Config](#/build/firebase) | `check:events` | every tap counted, the native switched from the console |
| 5. [Translate, test, ship](#/build/ship) | `make:lang`, `app:*`, `make:aab` | a signed AAB for the Play Console |

You need Android Studio, Java 17 and artisan ([Installation](#/guide/installation)). A phone helps from step 1 on.
