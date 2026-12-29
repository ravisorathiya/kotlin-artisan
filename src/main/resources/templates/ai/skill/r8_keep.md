# Skill: Keep classes R8 must not touch (`@Keep`)

Use it when you write a class that something reads **by name** at run time: a JSON model parsed by Gson, an object
Firestore fills, an enum read with `valueOf`, a class loaded from a string. Also use it when a release build crashes
and debug doesn't. In a release build R8 renames and removes code it thinks nothing uses. Reflection reads names R8
can't see, so the class is gone or renamed and the app crashes (or the fields come back null).

## 1. The rule: `@Keep` on the class, at the class

Put `@Keep` on the class itself, in its own file, the moment you write it. Then the protection moves with the class.
A `-keep` line in a `.pro` file is easy to forget when the class is renamed or moved.

```kotlin
import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class FeedResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("data") val items: List<FeedItem> = emptyList(),
)

@Keep
data class FeedItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String = "",
)

@Keep
enum class Plan { FREE, PRO }          // read with Plan.valueOf(text) or by a JSON / Firestore value
```

- Every class in the parsed tree gets `@Keep` (the response **and** each nested model).
- `@SerializedName` on each field: the JSON name survives even if a field is renamed later.
- Give each field a default value. A missing JSON field is then the default, not a null in a non-null `val`.

| Needs `@Keep` | Doesn't |
|---|---|
| Gson / Moshi (reflection) / Jackson models | `org.json` (`JSONObject.optString("name")`): the names are strings in your code |
| Firestore / Realtime Database `toObject(...)` classes | Moshi or kotlinx.serialization with codegen (`@JsonClass(generateAdapter = true)`, `@Serializable`) |
| Retrofit request / response bodies converted by Gson | Activities, services, receivers in the manifest (AGP keeps them) |
| Enums read by name (`valueOf`, Gson, Firestore) | Views and classes named in XML layouts (kept for you) |
| Classes loaded by name (`Class.forName`, a name stored in prefs) | Room entities (Room generates code) |

The generated modules (`core/integration/firebase`, `core/integration/ads`) parse with `org.json` and literal key
names, so they need no keep rules. Their `consumer-rules.pro` only removes debug logs from release.

## 2. When a `.pro` rule is right instead

The app's own rules are in `app/proguard-rules.pro` (artisan wrote it; it's the app's now). It already keeps
Retrofit interfaces, Gson `@SerializedName` fields, enums and Lifecycle, and it obfuscates with the dictionary in
`ai/src/main/java/ai/release/obfuscation-dictionary.txt`. Add rules there, not a second file.


- A library's classes you can't annotate: its own consumer rules usually cover it. If they don't, add the rule the
  library's README gives in `app/proguard-rules.pro`.
- A whole package of generated models: `-keep class <package>.model.** { *; }` in the module's
  `consumer-rules.pro` (a library module) or `proguard-rules.pro` (the app).

## 3. A crash only in release

1. Get the trace: `artisan app:logcat crash` on a phone with the release build, or Crashlytics.
2. Names like `a.b.c` or `ClassNotFoundException`, `NoSuchFieldException`, `NoSuchMethodException`, or Gson's
   "Abstract classes can't be instantiated" / fields that are null: that's R8.
3. Read the real names: Crashlytics does it by itself when the mapping is uploaded (the Crashlytics Gradle plugin
   uploads it on release builds). By hand: `app/build/outputs/mapping/release/mapping.txt` with
   `retrace` (in the Android SDK's `cmdline-tools`).
4. Add `@Keep` to the class the trace points at (and its nested models). Build the release again and test.

**`IllegalAccessError: Class kotlin.text.k extended by class y70 is inaccessible`** on launch is a different cause:
the app's release block has `optimization { packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }` (a new
AGP 9 Studio project writes it). R8 optimizes only those packages and moves a package-private Kotlin class out of
its package, and code outside the scope can't reach it. The Firebase module's `consumer-rules.pro` has the fix
(`artisan make:firebase` refreshes it); without that module, put it in `app/proguard-rules.pro`:

```
-keep,allowshrinking,allowoptimization,allowobfuscation class kotlin.** { }
-keep,allowshrinking,allowoptimization,allowobfuscation class kotlinx.** { }
```

`@Keep` on your classes won't fix this one. `artisan make:apk --release` warns when the build has `packageScope`
and no rule.

## Checklist

1. A new class read by reflection gets `@Keep` on the class + `@SerializedName` on each field + defaults.
2. Each nested model and enum in the same tree too.
3. A release-only crash: trace → mapping → `@Keep` on that class → release build → test on a phone.
4. Never turn off minify to "fix" a crash.

## Gotchas

- `@Keep` on the outer class doesn't keep a nested class or a field's type: annotate each one.
- Gson + a Kotlin `data class` without defaults can leave a non-null `String` as null. It crashes later, far from
  the parse. Give every field a default.
- A Gson `TypeToken<List<Foo>>() {}` needs the generic signature: with R8 full mode keep `Foo` and use the
  library's current rules (Gson 2.11+ ships them).
- Minify is off in a new Studio project (`isMinifyEnabled = false`). Everything works until someone turns it on for
  a smaller APK. Add `@Keep` from the start anyway.

## Connected

| | |
|---|---|
| Start from | The stack trace of the release build |
| Commands | `artisan make:apk --release`, `artisan app:logcat crash` |
| Prove it | The release build, on the phone |
| Next to it | [release_build.md](release_build.md), [crash_hardening.md](crash_hardening.md) |
