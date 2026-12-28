# Build an APK or AAB

::: demo
A tester wants PhotoCraft today. One line builds it, signs it, names it and puts it on the phone.
:::

```sh
artisan make:apk --release     # for a tester or your own phone
artisan make:aab --release     # for the Play Console
```

Then look in one folder: **`ai/src/main/java/ai/release/`**. Your build is there, with a name you can read.

```live
make:apk --release
make:aab --release
```

## Android Studio can do this too

It can. *Build > Generate Signed App Bundle or APK* is a good wizard, and artisan runs the same Gradle build under it. Doing
it in the terminal just feels different:

- **You answer a few questions once.** Your name, and which key. The next release is arrow up, Enter.
- **You never go looking for the file.** It's always in `release/`, and the terminal prints the path as a link.
- **It doesn't stop at the file.** It asks "Install on this phone?", and Enter opens the app there.
- **Anyone can run it.** A teammate, a script or your agent types the same line.

## The first time: a short conversation

Your first release has no key yet, so artisan asks for what it needs:

```text
$ artisan make:apk --release

  Your name, for the build files
  Ravi makes Ravi_App_v_1.0_12_12_2026.apk. Enter = Dev
  > Ravi

== No release key yet ==
1  new        Create a new key (keytool) for this app
2  existing   Use a key you already have (.jks / .keystore): copied in here

Pick a number (Enter = cancel): 1

  Key alias
  The key's name inside its file. Enter = upload
  >

  Password
  6 characters or more, for the key and its file. It stays hidden while you type
  >

  Same password again
  >

  Your name or company
  Written on the certificate. Enter = Android Developer
  > Ravi
```

Is the app on the Play Store already? Pick `2` and give it the key you have: Play only takes updates signed with that one.

artisan keeps the answers in `release/` and teaches the app's build file to read the key from there.

## Every time after that

Nothing left to ask. It builds, and tells you where the file is (shortened here):

```text
$ artisan make:apk --release
Building :app:assembleRelease (versionName 1.2.0, versionCode 12)...
...
== make:apk: release ==
  APK  D:\apps\PhotoCraft\ai\...\apk\Ravi_PhotoCraft_v_1.2.0_12_12_2026.apk
  Install by hand:  adb install -r "D:\apps\PhotoCraft\ai\..."
Install on R5CT10XXXXX? [Y/n]
```

The last question comes when a phone is connected. Add `--install` and it doesn't ask. For a quick build without a key, there's
`artisan make:apk --debug`.

## The folder to look in

Everything about a release is in the [`:ai` workspace](#/workspace/ai), so there's one place to open and one place to back up:

```tree
ai/src/main/java/ai/release/
├── apk/
│   └── Ravi_PhotoCraft_v_1.2.0_12_12_2026.apk             Send this one to a tester
├── aab/
│   ├── Ravi_PhotoCraft_v_1.2.0_12_12_2026.aab             Upload this one to Play
│   └── Ravi_PhotoCraft_v_1.2.0_12_12_2026_universal.apk   The same bundle, to try on a phone
├── upload.jks                    Your key
├── signing.properties            Its alias and passwords
├── developer.properties          Your name
└── obfuscation-dictionary.txt    The names R8 gives your classes: commit this one
```

The name answers what a tester asks: who built it, which app, which version, which day. The app part is your project folder's
name. A debug build ends in `_debug`. Building twice on one day replaces the earlier file, so [bump](#/commands/tools) the
version when both matter.

A bundle can't be installed, so `make:aab` makes the universal APK next to it. Try that one before you upload.

## What it takes care of

| What | The default | Change it |
|---|---|---|
| Signing | A `signingConfigs` block that reads the key in `release/` | A build file that already signs its own way is left alone |
| Git | The key, passwords and builds are ignored | `release/.gitignore` |
| ProGuard (R8) rules | Written when the app has none | `app/proguard-rules.pro` is yours |
| Your name in the file | Asked once | `release/developer.properties` |
| The app is on the phone with another key | Offers to uninstall it first. That removes its data on the phone | Say no, and nothing is touched |

### ProGuard, handled

R8 (the tool that reads your ProGuard rules) shrinks the app by removing and renaming code. Some libraries break when it goes
too far, so a release needs a list of exceptions. artisan writes the usual ones: Retrofit, Gson, enums, Lifecycle, Glide,
Firebase. It also takes `Log.d` and its friends out of the release.

Do you have rules already? They stay. artisan's go next to them in `proguard-rules.pro.new`, to take what you want.

Two things stay with you:

- **Turning R8 on.** A new project can have `isMinifyEnabled = false`. artisan doesn't change it, but says so on every release.
  The rules work once you set it to `true`.
- **Your own models.** A class that Gson or Firestore fills by name needs `@Keep`, or its fields arrive empty.

So try the release build itself on a phone, not only the debug one.

::: warning Back up the key
Git ignores it on purpose, so git won't save it either. Copy the `.jks` and `signing.properties` somewhere safe: Play only takes
updates signed with that key.
:::

## From here

This page is the build. [Ship a Release](#/recipes/release) is what to check before it: live ads, the event box, the version.
Every option is under [make:apk](#/commands/tools#make-apk), and [QA on a Phone](#/recipes/qa) is what to do once it's installed.
