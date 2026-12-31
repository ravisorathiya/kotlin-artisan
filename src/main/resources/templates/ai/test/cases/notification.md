# Quick Action Notification

8 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-069 — Notification options show a correct ripple effect

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** On option click show perfect and matched ripple effects

**Preconditions:** Quick Action Notification is displayed with its options.

**Steps:**

1. Open the notification panel and tap each option.
2. Press and hold each option, then drag the finger away and release.
3. Repeat in the small and expanded views.
4. Repeat in light and dark system themes.

**Expected:**

- Each option shows an immediate, visible ripple when touched.
- The ripple matches the option's shape and stays within its boundary.
- All options use the same ripple style.
- Each tap opens its option once; dragging away before release does not open it.

**Evidence:** Result for each option, view, and theme; one screenshot only if a visual check is needed.

### TC-070 — Notification shows the correct real time

**Priority:** P2 | **Type:** Runtime

**Requirement:** Add real time for notification show

**Preconditions:** Notification permission is granted and the device date, time, and time zone are correct.

**Steps:**

1. Trigger the notification and note the device time when it is shown.
2. Open the notification panel and compare the notification time.
3. Wait at least five minutes and check it again.
4. Switch the device between 12-hour and 24-hour format, if the notification shows a clock time.
5. Dismiss the notification and trigger it again.

**Expected:**

- The notification displays the time when it was shown.
- The time is correct for the device time zone and is never missing, fixed, or an old date.
- If Android shows elapsed time, such as "5m", it matches the time since the notification was shown.
- A clock time follows the device's 12-hour or 24-hour format.
- A newly shown notification displays its new time.

**Evidence:** Device time when shown compared with the notification time; screenshot only if they differ.

### TC-071 — Notification option text matches the app language

**Priority:** P1 | **Type:** Runtime

**Requirement:** Quick Notification's option language match with app language

**Preconditions:** The app supports multiple languages and the notification is displayed.

**Steps:**

1. Set the app language to a language different from the device language.
2. Open the notification panel and check the text of every option.
3. Change the app language again while the notification is displayed.
4. Restart the app and then the device, and check the notification again when it is shown.
5. Repeat with a language with long text and an RTL language, if supported.

**Expected:**

- All option text and other notification text use the selected app language, not the device language.
- The text updates after an app language change without needing a reinstall.
- The language remains correct after an app or device restart.
- Text is not mixed between languages, and RTL layout is correct where Android supports it.

**Evidence:** App language, device language, and displayed text for each check; screenshot only if they do not match.

### TC-072 — Notification background follows the system theme

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Quick Notification's background followed System theme for better visual

**Preconditions:** The notification is displayed and the device supports light and dark system themes.

**Steps:**

1. Set the system theme to light and check the notification.
2. Change the system theme to dark while the notification is displayed.
3. Set the app theme to the opposite of the system theme and check again.
4. Repeat in the small and expanded views.

**Expected:**

- The notification background follows the system theme, not the app's own theme.
- Text and icons remain clearly readable in both themes.
- The background updates after a system theme change without leaving old colors.
- No mismatched box, border, or background color appears inside the notification.

**Evidence:** Result for each theme combination; screenshot only if the colors are incorrect.

### TC-073 — Small and expanded notification views are not cut off

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Quick Notification's remote view show Proper without any view cut (Small/Big)

**Preconditions:** The notification has small and expanded views, and devices or emulators with different screen sizes are available.

**Steps:**

1. Check the notification in its small view.
2. Expand it and check the expanded view.
3. Repeat on a small and a large screen, and on Android 11 and Android 12 or newer.
4. Repeat with the largest font and display size and with a language with long text.
5. Check the notification on the lock screen, if it is shown there.

**Expected:**

- All icons, text, and options are completely visible in both views.
- Nothing is cut off, overlapped, stretched, or outside the notification.
- Every visible option can be tapped.
- Expanding and collapsing does not show a blank or broken view.

**Evidence:** Device, Android version, font size, and result for each view; screenshot only if content is cut off.

### TC-074 — Notification icon displays correctly on all supported Android versions

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Quick Notification's favicon Icon show proper in every version device (SDK 26 to 37)

**Preconditions:** Devices or emulators covering SDK 26 to 37 are available. Record any version that cannot be tested as `BLOCKED`.

**Steps:**

1. Show the notification on each available Android version.
2. Check the icon in the status bar, notification panel, and lock screen.
3. Repeat in light and dark system themes.
4. Repeat on devices from different manufacturers, if available.

**Expected:**

- The correct app notification icon is displayed on every tested version.
- The status bar icon is a clear single-color shape, not a solid white or gray square.
- The icon is sharp, centered, not cut off, and visible in both themes.
- Showing the notification does not cause an icon-related crash.

**Evidence:** Tested SDK versions, devices, and result for each; screenshot only if the icon is incorrect.

### TC-075 — Notification is dismissed by swipe but not by Clear All

**Priority:** P1 | **Type:** Runtime

**Requirement:** Quick Notification's dismissed by swipe is ok but not dismiss on click "Clear All" from notification Pannal

**Preconditions:** Quick Action Notification is displayed together with at least one normal notification from another app.

**Steps:**

1. Tap "Clear All" in the notification panel and check the notification.
2. Swipe the notification away.
3. Reopen the app and check whether the notification is shown again as designed.
4. Repeat on Android 13 or lower and on Android 14 or higher.

**Expected:**

- "Clear All" removes the normal notifications, but Quick Action Notification remains.
- Swiping dismisses Quick Action Notification without opening an option or causing a crash.
- After a swipe, the notification does not return immediately; it is shown again only as documented.
- If an Android version does not allow both behaviors together, record the actual behavior and Android version as a platform limitation for owner approval instead of marking it `PASS`.

**Evidence:** Android version, device, and result of Clear All and swipe; one screenshot only if a visual check is needed.

### TC-189 — Notification option opens through Splash only when the app is not running

**Priority:** P1 | **Type:** Runtime

**Requirement:** Notification option opens through Splash only when the app is not running.

**Preconditions:** Quick Action Notification is displayed, onboarding is complete, and the notification has one or more options.

**Steps:**

1. Close the app so that it is not running in the background, keeping the notification displayed. If the notification disappears with the app, record this and use another supported way to stop the app process.
2. Tap an option in the notification and observe the first screen and the final screen.
3. Press Back from the opened option.
4. Open the app, press Home to send it to the background, and tap the same option.
5. Repeat with the app open on Home, on another screen, and already on the selected option's screen.
6. Repeat for every option in the notification.
7. Rapidly double-tap an option, both with the app not running and with it in the background.

**Expected:**

- When the app is not running, the Splash screen opens first and then continues to the selected option, not only to Home.
- When the app is in the background or already open, the selected option opens directly without showing Splash.
- Every option opens its own correct screen, never the previously selected option.
- Splash is shown at most once, and the option screen opens only once, even after a double tap.
- When the app was not running, Back from the opened option goes to Home, and never to Splash or out of the app.
- When the app was already running, Back follows normal navigation and does not return to Splash.
- No crash, blank screen, or duplicate screen occurs.

**Evidence:** App process state before each tap, opened screen sequence for each option, and filtered activity logs.
