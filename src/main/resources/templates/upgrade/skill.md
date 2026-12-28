# Skill: Move this project to a newer artisan

artisan generated the core modules of this app. When artisan gets a new version, those modules, the `:ai` workspace and
these skills move with it. artisan does the mechanical part; you do the part that needs reading.

{{STATE}}

## 1. Steps, in this order

1. **A clean start.** `git status` is empty, or the user agrees to go on. The update should be a diff of its own. The app
   builds before you begin: `./gradlew :app:assembleDebug`.
2. **Let artisan do its part, once:** `artisan project:update -y`. It refreshes every module it made, the workspace and
   the skills, builds the app, and lists what's left. If it already ran (`git status` shows it, or `.new` files are there),
   don't run it again: it would write the `.new` files you merged once more.
3. **Read this file again.** The refresh may have changed it. The notes below are for this project's own range.
4. **Merge each `.new` file.** The file next to it is one the app edited. Compare the two:
   - keep what the app added or changed on purpose (`git log -p <file>` shows it);
   - take the new code around it;
   - move the first `artisan:managed` line over from the `.new`, so artisan knows which version you merged;
   - delete the `.new`.
5. **The `By hand` steps** below, oldest version first. Each says what to look for. Nothing found: the step doesn't
   apply, go on.
6. **Check:** `./gradlew :app:assembleDebug`, then `artisan check:strings`, `artisan check:events` and
   `artisan config:show`. Run the unit tests if the project has any.
7. **Finish:** `artisan project:update --done`. It refuses while a `.new` is left. It writes the version in `artisan.json`,
   and this file goes back to "up to date".
8. **Report** what artisan updated, what you merged and how, which steps applied, and what needs a phone: splash, language,
   ads, Settings, back on each screen.

## 2. Rules

- Never replace an edited file with its `.new`. The edit is there for a reason; unsure which side is right, ask.
- Never change a value in `config/*.kt`, `AdsConstant.kt` or `AdPlacements.kt`. artisan adds the new switches itself.
- A new feature in the notes is an offer. Don't move the app to it unless a step says so or the user asks.
- The build breaks: look in the notes for the name in the error first. Fix it in the app's own files, not in a file with
  an `artisan:managed` line.
- AGP, Gradle, Kotlin and SDK levels are another job, with its own skill (`artisan-upgrade`). Don't mix the two.

## 3. What changed

{{NOTES}}
