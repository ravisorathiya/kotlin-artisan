# 2. Gallery, Editor, Preview

PhotoCraft gets its three screens: two feature modules and one extra screen, opened from each other by route. Step 2
of [Build PhotoCraft](#/build/), and the longest one: this is the code that makes it *your* app.

::: demo What you'll see
Main → tap **Edit a photo** → the gallery grid → tap a photo → the editor with a brightness slider and Save →
**Export** opens the preview, and the preview saves the picture.
:::

```screens
Main:main --`open(Routes.GALLERY)`--> Gallery:grid --`open(Routes.EDITOR)`--> Editor:editor --`start<PreviewActivity>()`--> Preview:photo
```

::: steps
### Add the three screens

The gallery reads photos from the phone, so it gets a domain and a data module too (`--layers`). The editor doesn't need them,
and the preview belongs to the editor:

```sh
artisan make:feature gallery --layers    # :feature:gallery:presentation, :domain and :data
artisan make:feature editor              # :feature:editor
artisan make:screen preview --module :feature:editor
```

Sync Gradle. The app builds as it is: each screen is five files and a layout that shows its own name. `make:feature` also
added `Routes.GALLERY` and `Routes.EDITOR`, and said which screen each opens in `navigation/routes.kt`.

From here on, you replace that placeholder with PhotoCraft. Green lines are yours to add, red ones are artisan's
placeholder to remove. Android Studio offers the imports (Alt+Enter).

### Say what the gallery needs

Start with the question, not the answer. The gallery needs photos, and doesn't care where they come from:

```kotlin title="feature/gallery/domain/.../GalleryRepository.kt"
data class Photo(val id: Long, val uri: String)

interface GalleryRepository {
    suspend fun photos(): List<Photo>
}
```

`Photo` takes the place of artisan's sample, so delete `GalleryItem.kt` next to it.

### Read the phone's photos

Now the answer, in the `data` module. It's the only class that knows about Android's photo storage:

```kotlin title="feature/gallery/data/.../GalleryRepositoryImpl.kt" {6-8}
/** The phone's photos, newest first. */
internal class GalleryRepositoryImpl(private val context: Context) : GalleryRepository {

    override suspend fun photos(): List<Photo> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<Photo>()
        context.contentResolver.query(
            Media.EXTERNAL_CONTENT_URI, arrayOf(Media._ID), null, null, "${Media.DATE_ADDED} DESC",
        )?.use { rows ->
            while (rows.moveToNext()) {
                val id = rows.getLong(0)
                photos += Photo(id, ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id).toString())
            }
        }
        photos
    }
}
```

You don't have to connect the two. `make:feature` did, in `GalleryServiceProvider.kt` next to this file: whoever asks
[the container](#/architecture/container) for a `GalleryRepository` gets this class.

`Media` is `android.provider.MediaStore.Images.Media`: Android Studio offers a few others with that name.

Android only hands out photos when the user agrees, so the module says it will ask:

```xml title="feature/gallery/presentation/src/main/AndroidManifest.xml" diff
+ <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
+ <uses-permission
+     android:name="android.permission.READ_EXTERNAL_STORAGE"
+     android:maxSdkVersion="32" />
+
  <application>
```

### Decide what happens

What the gallery shows is its State, what the user can do is an Action, and opening the editor is an Event, because it
happens once. Each is one line in its own file:

```kotlin title="GalleryState.kt · GalleryAction.kt · GalleryEvent.kt" diff
  data class GalleryState(
      val loading: Boolean = false,
-     val message: String = "",
+     val photos: List<Photo> = emptyList(),
  )

  sealed interface GalleryAction {
      data object Refresh : GalleryAction
+     data class Open(val photo: Photo) : GalleryAction
  }

  sealed interface GalleryEvent {
      data class Toast(val text: String) : GalleryEvent
+     data class OpenEditor(val id: Long) : GalleryEvent
  }
```

The ViewModel joins them. It already loads something, so you change what it loads, and answer the new Action:

```kotlin title="GalleryViewModel.kt" diff
  override fun onAction(action: GalleryAction) {
      when (action) {
          GalleryAction.Refresh -> viewModelScope.launch { load() }
+         is GalleryAction.Open -> _event.trySend(GalleryEvent.OpenEditor(action.photo.id))
      }
  }

  private suspend fun load() {
      _state.update { it.copy(loading = true) }
-     val item = runCatching { repository.load() }.getOrNull()
-     _state.update { it.copy(loading = false, message = item?.title.orEmpty()) }
-     if (item == null) _event.trySend(GalleryEvent.Toast("Couldn't load"))
+     val photos = runCatching { repository.photos() }.getOrNull()
+     _state.update { it.copy(loading = false, photos = photos.orEmpty()) }
+     if (photos == null) _event.trySend(GalleryEvent.Toast("Couldn't load"))
  }
```

Nobody calls `load()` from the Activity. It runs from `onStart()`, when the screen shows, so there's no load call to forget.

### Draw the grid

Loading pictures into a list, off the main thread and without running out of memory, is hard work that somebody has
already done well. Take a library for it, in `feature/gallery/presentation` and in `feature/editor`:

```kotlin title="build.gradle.kts, in both modules"
implementation("io.coil-kt.coil3:coil:3.5.0")
```

::: warning Not the newest Coil
3.7.0 needs compileSdk 37.1, and `make:app` sets 36. The build says so, in a long message about "AAR metadata".
:::

The layout trades its text for a grid:

```xml title="activity_gallery.xml, inside gallery_content" diff
- <TextView android:id="@+id/gallery_message" ... />
+ <androidx.recyclerview.widget.RecyclerView
+     android:id="@+id/gallery_photos"
+     android:layout_width="match_parent"
+     android:layout_height="match_parent"
+     app:layoutManager="androidx.recyclerview.widget.GridLayoutManager"
+     app:spanCount="3" />
```

One photo in that grid is an image that knows how to be tapped. Two new files:

::: details PhotoAdapter.kt and item_photo.xml
```kotlin title="feature/gallery/presentation/.../PhotoAdapter.kt"
class PhotoAdapter(private val onPhoto: (Photo) -> Unit) : ListAdapter<Photo, PhotoAdapter.Holder>(SamePhoto) {

    class Holder(val item: ItemPhotoBinding) : RecyclerView.ViewHolder(item.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val photo = getItem(position)
        holder.item.photoImage.load(photo.uri)
        holder.item.root.onClick { onPhoto(photo) }
    }

    private object SamePhoto : DiffUtil.ItemCallback<Photo>() {
        override fun areItemsTheSame(old: Photo, new: Photo) = old.id == new.id
        override fun areContentsTheSame(old: Photo, new: Photo) = old == new
    }
}
```

```xml title="feature/gallery/presentation/src/main/res/layout/item_photo.xml"
<?xml version="1.0" encoding="utf-8"?>
<ImageView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/photo_image"
    android:layout_width="match_parent"
    android:layout_height="120dp"
    android:layout_margin="2dp"
    android:contentDescription="@string/gallery_photo"
    android:scaleType="centerCrop" />
```

```xml title="feature/gallery/presentation/src/main/res/values/strings.xml"
<string name="gallery_photo">Photo</string>
```
:::

The Activity has two jobs, as always: send what the user did, draw what comes back. It also asks for the photos, and
loads again once the user says yes:

```kotlin title="GalleryActivity.kt" diff
  private val viewModel by screenViewModel { handle -> GalleryViewModel(handle, Container.get()) }
+ private val adapter = PhotoAdapter { photo -> viewModel.onAction(GalleryAction.Open(photo)) }
+
+ private val photosPermission =
+     if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
+ private val askForPhotos = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
+     if (granted) viewModel.onAction(GalleryAction.Refresh)
+ }

  override fun onCreate(savedInstanceState: Bundle?) {
      ...
      setContentView(binding.root)
+     binding.galleryPhotos.adapter = adapter
+     if (checkSelfPermission(photosPermission) != PackageManager.PERMISSION_GRANTED) askForPhotos.launch(photosPermission)
```

Further down, the two places that listen to the ViewModel each change one line:

```kotlin title="GalleryActivity.kt" diff
  viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
-     binding.galleryMessage.text = state.message
+     adapter.submitList(state.photos)
  }.launchIn(lifecycleScope)
  ...
  when (event) {
      is GalleryEvent.Toast -> toast(event.text)
+     is GalleryEvent.OpenEditor -> open(Routes.EDITOR, "id" to event.id)
  }
```

### The editor

The editor is the same shape again, which is the point. It starts from the id the gallery sent, and from the last
brightness the user saved:

```kotlin title="feature/editor/.../EditorViewModel.kt" {2,8-11}
class EditorViewModel(private val handle: SavedStateHandle) : BaseViewModel<EditorState, EditorAction, EditorEvent>(
    EditorState(photoId = handle["id"] ?: 0L, brightness = AppPrefs.brightness)
) {
    override fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.Brightness -> _state.update { it.copy(brightness = action.value) }
            EditorAction.Save -> {
                AppPrefs.brightness = _state.value.brightness
                _event.trySend(EditorEvent.Saved)
            }
        }
    }
}
```

State, Action and Event are what that code reads like:

```kotlin title="EditorState.kt · EditorAction.kt · EditorEvent.kt"
data class EditorState(val photoId: Long = 0, val brightness: Float = 0f)

sealed interface EditorAction {
    data class Brightness(val value: Float) : EditorAction
    data object Save : EditorAction
}

sealed interface EditorEvent {
    data object Saved : EditorEvent
}
```

The saved brightness is one line in [`AppPrefs`](#/basics/preferences). No key to look up, no file to open:

```kotlin title="core/foundation/prefs/.../AppPrefs.kt"
var brightness by float("brightness", 0f)
```

And an editor without a photo makes no sense, so say that where the route is. Without an id, the screen now stays shut:

```kotlin title="app/.../navigation/routes.kt" diff
- Routes.EDITOR opens EditorActivity::class
+ Routes.EDITOR opens EditorActivity::class needs "id"
```

What's left is showing it: a photo, a slider and two buttons.

::: details The editor's layout, texts and helpers
Showing a photo and its brightness is the same work in the editor and the preview, so it's written once:

```kotlin title="feature/editor/.../Photos.kt"
/** Shows the photo [id]. A software bitmap, so the preview can draw it into the file it exports. */
fun ImageView.showPhoto(id: Long) =
    load(ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id).toString()) { allowHardware(false) }

/** -1 is black, 0 is the photo as it is, 1 is white. */
fun ImageView.showBrightness(value: Float) {
    val add = value * 255
    colorFilter = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, add,
                0f, 1f, 0f, 0f, add,
                0f, 0f, 1f, 0f, add,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    )
}
```

In the layout, the photo takes the place of the `TextView` inside `editor_content`:

```xml title="activity_editor.xml, inside editor_content"
<ImageView
    android:id="@+id/editor_photo"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:contentDescription="@string/editor_photo"
    android:scaleType="fitCenter" />
```

The slider and the buttons go below that `FrameLayout`:

```xml title="activity_editor.xml, after editor_content"
<com.google.android.material.slider.Slider
    android:id="@+id/editor_brightness"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginHorizontal="16dp"
    android:contentDescription="@string/editor_brightness"
    android:valueFrom="-1"
    android:valueTo="1" />

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:gravity="center"
    android:padding="16dp">

    <com.google.android.material.button.MaterialButton
        android:id="@+id/editor_save"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginEnd="16dp"
        android:text="@string/editor_save" />

    <com.google.android.material.button.MaterialButton
        android:id="@+id/editor_export"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="@string/editor_export" />
</LinearLayout>
```

```xml title="feature/editor/src/main/res/values/strings.xml"
<string name="editor_photo">Your photo</string>
<string name="editor_brightness">Brightness</string>
<string name="editor_save">Save</string>
<string name="editor_saved">Saved: the next photo starts with this brightness</string>
<string name="editor_export">Export</string>
<string name="preview_export">Export</string>
<string name="preview_exported">Your photo is saved</string>
```
:::

```kotlin title="EditorActivity.kt" diff
+ binding.editorPhoto.showPhoto(viewModel.state.value.photoId)
+ binding.editorBrightness.addOnChangeListener { _, value, fromUser ->
+     if (fromUser) viewModel.onAction(EditorAction.Brightness(value))
+ }
+ binding.editorSave.onClick { viewModel.onAction(EditorAction.Save) }
+ binding.editorExport.onClick { openPreview() }

  viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
-     binding.editorMessage.text = state.message
+     binding.editorBrightness.value = state.brightness
+     binding.editorPhoto.showBrightness(state.brightness)
  }.launchIn(lifecycleScope)
  ...
-     is EditorEvent.Toast -> toast(event.text)
+     EditorEvent.Saved -> toast(R.string.editor_saved)
```

The preview lives in the same module, so it needs no route. At the end of the class:

```kotlin title="EditorActivity.kt"
private fun openPreview() {
    val edit = viewModel.state.value
    start<PreviewActivity> { putExtra("id", edit.photoId); putExtra("brightness", edit.brightness) }
}
```

### The preview

Those two extras arrive in the preview's `handle`, and its State holds them:

```kotlin title="PreviewState.kt · PreviewViewModel.kt" diff
  data class PreviewState(
      val loading: Boolean = false,
-     val message: String = "",
+     val photoId: Long = 0,
+     val brightness: Float = 0f,
  )

  private suspend fun load() {
-     _state.update { it.copy(loading = true) }
-     // load what the screen shows here: a repository is a constructor parameter (Container.get() in the Activity)
-     _state.update { it.copy(loading = false, message = "Preview") }
+     _state.update { it.copy(photoId = handle["id"] ?: 0L, brightness = handle["brightness"] ?: 0f) }
  }
```

It draws them with the same two helpers, and Export hands the picture to the phone's own "save as" screen. That needs no
permission, on any Android version:

```kotlin title="PreviewActivity.kt" diff
+ binding.previewExport.onClick { export() }

  viewModel.state.flowWithLifecycle(lifecycle).onEach { state ->
-     binding.previewMessage.text = state.message
+     binding.previewPhoto.showPhoto(state.photoId)
+     binding.previewPhoto.showBrightness(state.brightness)
  }.launchIn(lifecycleScope)
```

::: details Export, and the preview's layout
At the end of the class:

```kotlin title="PreviewActivity.kt"
// The phone's own "save as" screen: no permission, on any Android version
private val saveAs = registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { place ->
    if (place != null) write(place)
}

private fun export() = saveAs.launch("photocraft.png")

private fun write(place: Uri) {
    contentResolver.openOutputStream(place)?.use { file ->
        binding.previewPhoto.drawToBitmap().compress(Bitmap.CompressFormat.PNG, 100, file)
    }
    toast(R.string.preview_exported)
}
```

The preview sits in a package of its own, so it imports the module's `R` and the two helpers:

```kotlin
import com.demo.photocraft.feature.editor.R
import com.demo.photocraft.feature.editor.showBrightness
import com.demo.photocraft.feature.editor.showPhoto
```

The photo replaces the `TextView` inside `preview_content`, and the button goes below that `FrameLayout`:

```xml title="activity_preview.xml"
<ImageView
    android:id="@+id/preview_photo"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:contentDescription="@string/editor_photo"
    android:scaleType="fitCenter" />

<com.google.android.material.button.MaterialButton
    android:id="@+id/preview_export"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center"
    android:layout_margin="16dp"
    android:text="@string/preview_export" />
```
:::

### Open the gallery from Main

Everything is there, and there's no way in yet. Main opens the gallery by its route:

```kotlin title="feature/main/.../MainActivity.kt"
binding.mainEdit.onClick { open(Routes.GALLERY) }
```

The button goes inside `main_content`, the `FrameLayout` that was waiting for it:

```xml title="feature/main/src/main/res/layout/activity_main.xml"
<com.google.android.material.button.MaterialButton
    android:id="@+id/main_edit"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center"
    android:text="@string/main_edit" />
```

```xml title="feature/main/src/main/res/values/strings.xml"
<string name="main_edit">Edit a photo</string>
```
:::

::: agent
You built this one by hand to see how a screen works. The next idea can go to your agent:

```sh
artisan prompt gallery "add a filter for this month"
```
:::

## Check it

```sh
artisan app:install
```

Tap **Edit a photo** and say yes to the permission. Drag the slider, save, go back and open another photo: it starts with
the brightness you saved. Something else happened?

| You see | It's usually |
|---|---|
| An empty grid | The permission was refused, or this phone has no photos. Reset it with `artisan app:clear` and try again |
| Tapping a photo does nothing | The route. Logcat says why: `Navigator: "editor" didn't open: it needs "id"` |
| `Unresolved reference 'galleryMessage'` | The placeholder's line is still in the Activity |
| `Unresolved reference 'R'` in the preview | The import of `com.demo.photocraft.feature.editor.R` |

## What it affects

You changed three modules, and the rest of the app noticed in three places. `artisan route:list` now shows
[two more screens](#/architecture/navigation), and the editor with `"id"` under Needs. `event.md` has each screen's
[events](#/integrations/events). And the texts you typed exist only in English, which [step 5](#/build/ship) fixes.

## From here

Three screens work, and none of them earns anything yet. That's [step 3, Ads](#/build/ads).

Want to know why the pieces look like this? [Screens](#/basics/screens) explains the base classes,
[The Screen Cycle](#/basics/screen-cycle) follows one tap through all five files, and
[Modules and Features](#/architecture/modules) says what goes in which module.
