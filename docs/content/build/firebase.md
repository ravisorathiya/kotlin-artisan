# 4. Events and Remote Config

PhotoCraft counts the three taps that matter, and the editor's native gets a switch you flip from the Firebase
console. Step 4 of [Build PhotoCraft](#/build/).

::: demo What you'll see
Tap a photo, Save, Export: each tap shows in the event box as it fires. Set `showEditorNativeAd` to `no` in the
console and the editor's native is gone on its next show, with no new build.
:::

```story
Someone taps Save | One line says so. | firebaseEvent("editor_save_click")
You see it | In Firebase, and in the event box on the phone. | the event box
The list stays true | The code and `event.md` are compared, both ways. | artisan check:events
You turn an ad off, from your desk | No new version. | showEditorNativeAd = "no"
```

::: steps
### Log the three taps

One call where the user acts. The name is `<screen>_<thing>_<action>`:

```kotlin title="GalleryViewModel.kt"
is GalleryAction.Open -> {
    firebaseEvent("gallery_photo_click")
    _event.trySend(GalleryEvent.OpenEditor(action.photo.id))
}
```

Save is the same idea in the editor:

```kotlin title="EditorViewModel.kt" {2}
EditorAction.Save -> {
    firebaseEvent("editor_save_click")
    AppPrefs.brightness = _state.value.brightness
    _event.trySend(EditorEvent.Saved)
}
```

Export has no ViewModel work to do, so the Activity logs it where the work starts:

```kotlin title="PreviewActivity.kt" {2}
private fun export() {
    firebaseEvent("preview_export_click")
    Ads.noAppOpen()
    saveAs.launch("photocraft.png")
}
```

### Write them down

Each event gets a row in `ai/src/main/java/ai/event/event.md`, under its screen's table:

```markdown title="event.md"
| Event name             | Fired from    | When           |
|------------------------|---------------|----------------|
| `editor_save_click`    | editor_save   | Save tapped    |
```

### Check the two agree

You just wrote every name twice, so a typo is likely. Let artisan compare:

```sh
artisan check:events     # code vs event.md, both ways, and names that break the rules
```

Forgot one? It says which, and where it's fired:

```text
== event.md vs code ==
Problem          Event                 Where
not in event.md  preview_export_click  PreviewActivity
```

### Switch the native from the console

`showEditorNativeAd` from step 3 is already a Remote Config key: `AdPlacements.editor` reads it each time the ad
shows. Publish the keys once from `ai/src/main/java/ai/assets/remote_config.json` (or add them in the console), then
change the value there.
:::

## Check it

Tap a photo, Save, Export. All three names appear in the event box, in that order. In the Firebase console they take
longer: reports can be hours behind, so use DebugView there while you test.

## What it affects

An event changes nothing in the app, but its name is a promise: rename it after a release and its history in Firebase
starts again from zero. A Remote Config key is the opposite. It changes the app for everyone who has it, without a new
version, so try the value on your own phone first.

## From here

PhotoCraft works, earns and counts, in English. [Step 5](#/build/ship) gets it into the other eleven languages and out of the
door. Crashes, logging and the event box are on [Firebase](#/integrations/firebase).
